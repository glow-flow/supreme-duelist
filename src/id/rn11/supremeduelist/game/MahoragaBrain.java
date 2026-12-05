package id.rn11.supremeduelist.game;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.IOException;
import java.io.InputStream;

import id.rn11.supremeduelist.content.ArenaDef;
import id.rn11.supremeduelist.content.WeaponDef;

/**
 * Project MAHORAGA (m4hor4g4) — Pure Java 8, Zero-GC, 100% Fair RL Runtime.
 *
 * Contract: mahoraga_contract.h (MHRG v1, INT8 per-channel quantized weights).
 *  - Asset path: assets/overdrive/ai/m4hor4g4.bin (~14 KB, dequantized once at init)
 *  - Zero external dependencies, Android API 26+ & javac -source 1.8 -target 1.8
 *  - Zero heap allocations inside step() hot loop
 *  - 100% Fair: 4-tick (66.7ms @ 60Hz) human reaction delay on opponent & projectiles,
 *    20Hz decision rate (3-tick frame skip @ 60Hz), outputs ONLY f.inX, f.inY, f.inActive
 *    (natural outer-rim joystick release triggers skills via Fighter's own lastDirX/Y).
 */
public final class MahoragaBrain {

    // =========================================================================
    // SHARED CONTRACT CONSTANTS (must match mahoraga_contract.h)
    // =========================================================================
    public static final int MHRG_MAGIC      = 0x4752484D; // "MHRG" little-endian
    public static final int MHRG_VERSION    = 1;
    public static final int OBS_DIM         = 64;
    public static final int ADAPT_DIM       = 16;
    public static final int INPUT_DIM       = 80;         // 64 obs + 16 z_adapt
    public static final int HIDDEN_DIM      = 64;
    public static final int ACT_DIM         = 3;          // [mu_x, mu_y, logit_release]
    public static final int DELAY_TICKS     = 4;          // 66.7ms reaction floor @ 60Hz
    public static final int FRAME_SKIP      = 3;          // 20Hz AI decision rate @ 60Hz
    public static final float SIM_TICK_DT   = 1.0f / 60.0f;

    private static final String ASSET_PATH  = "overdrive/ai/m4hor4g4.bin";
    private static final float LN_EPS       = 1e-5f;
    private static final float EMA_ALPHA    = 0.025f;
    private static final float WHEEL_CD_SEC = 3.5f;

    // =========================================================================
    // STATIC SHARED MODEL WEIGHTS (dequantized once at init(Context), read-only)
    // =========================================================================
    private static volatile boolean sModelLoaded = false;
    private static int sTrainSteps = 0;
    private static int sEloRating  = 0;

    private static final float[] sW1   = new float[HIDDEN_DIM * INPUT_DIM];  // [64 x 80]
    private static final float[] sB1   = new float[HIDDEN_DIM];              // [64]
    private static final float[] sLn1W = new float[HIDDEN_DIM];              // [64]
    private static final float[] sLn1B = new float[HIDDEN_DIM];              // [64]

    private static final float[] sWfg  = new float[HIDDEN_DIM * ADAPT_DIM];  // [64 x 16]
    private static final float[] sBfg  = new float[HIDDEN_DIM];              // [64]

    private static final float[] sWfb  = new float[HIDDEN_DIM * ADAPT_DIM];  // [64 x 16]
    private static final float[] sBfb  = new float[HIDDEN_DIM];              // [64]

    private static final float[] sW2   = new float[HIDDEN_DIM * HIDDEN_DIM]; // [64 x 64]
    private static final float[] sB2   = new float[HIDDEN_DIM];              // [64]
    private static final float[] sLn2W = new float[HIDDEN_DIM];              // [64]
    private static final float[] sLn2B = new float[HIDDEN_DIM];              // [64]

    private static final float[] sW3   = new float[ACT_DIM * HIDDEN_DIM];    // [3 x 64]
    private static final float[] sB3   = new float[ACT_DIM];                 // [3]

    // =========================================================================
    // PER-INSTANCE RUNTIME STATE (all pre-allocated -> ZERO GC in hot loop)
    // =========================================================================

    // 4-Tick (66.7ms @ 60Hz) Delay Ring Buffer for Opponent State
    private final float[] dOppX          = new float[DELAY_TICKS];
    private final float[] dOppY          = new float[DELAY_TICKS];
    private final float[] dOppVx         = new float[DELAY_TICKS];
    private final float[] dOppVy         = new float[DELAY_TICKS];
    private final float[] dOppHpRatio    = new float[DELAY_TICKS];
    private final float[] dOppSkill      = new float[DELAY_TICKS];
    private final boolean[] dOppShield   = new boolean[DELAY_TICKS];
    private final boolean[] dOppParry    = new boolean[DELAY_TICKS];
    private final boolean[] dOppOnGround = new boolean[DELAY_TICKS];
    private final float[] dOppCosAim     = new float[DELAY_TICKS];
    private final float[] dOppSinAim     = new float[DELAY_TICKS];
    private final float[] dOppAngVel     = new float[DELAY_TICKS];
    private final float[] dOppReach      = new float[DELAY_TICKS];
    private final int[] dOppWpnId        = new int[DELAY_TICKS];
    private final boolean[] dOppStriking = new boolean[DELAY_TICKS];
    private final boolean[] dOppValid    = new boolean[DELAY_TICKS];

    // 4-Tick Delay Ring Buffer for Nearest 2 Enemy Projectiles (flat [DELAY_TICKS * 2])
    private final float[] dPrX    = new float[DELAY_TICKS * 2];
    private final float[] dPrY    = new float[DELAY_TICKS * 2];
    private final float[] dPrVx   = new float[DELAY_TICKS * 2];
    private final float[] dPrVy   = new float[DELAY_TICKS * 2];
    private final float[] dPrRad  = new float[DELAY_TICKS * 2];
    private final int[]   dPrType = new int[DELAY_TICKS * 2];
    private final boolean[] dPrValid = new boolean[DELAY_TICKS * 2];

    private int ringHead = 0;
    private boolean ringPrimed = false;

    // 60Hz / 20Hz timing accumulators
    private float simTickAcc = 0f;
    private int frameSkipCounter = 0;

    // Held action across 3-tick frame skip (50ms)
    private float curJx = 0f;
    private float curJy = 0f;
    private boolean curActive = true;
    private boolean pendingRelease = false;
    private float prevActJx = 0f;
    private float prevActJy = 0f;

    // Slow-Loop EMA Opponent Playstyle Encoder (16 float) + Latched FiLM vector
    private final float[] zAdaptEma     = new float[ADAPT_DIM];
    private final float[] zAdaptLatched = new float[ADAPT_DIM];
    private float prevSelfHpRatio = 1f;
    private float prevOppHpRatio  = 1f;
    private float prevOppSkill    = 0.65f;

    // Dharma Wheel Latch & Smooth Visual Rotation State
    private float adaptCharge         = 0f;
    private float wheelCooldown       = 0f;
    private int adaptCount            = 0;
    private float wheelAngleDeg       = 0f;
    private float targetWheelAngleDeg = 0f;

    // Fallback tactical phase (used only if m4hor4g4.bin is missing)
    private float fallbackOrbitPhase  = 0f;

    // Pre-allocated Forward Pass Scratch Buffers (Zero-GC)
    private final float[] obsBuf   = new float[OBS_DIM];
    private final float[] inBuf    = new float[INPUT_DIM];
    private final float[] h1Buf    = new float[HIDDEN_DIM];
    private final float[] gammaBuf = new float[HIDDEN_DIM];
    private final float[] betaBuf  = new float[HIDDEN_DIM];
    private final float[] h1mBuf   = new float[HIDDEN_DIM];
    private final float[] h2Buf    = new float[HIDDEN_DIM];
    private final float[] outBuf   = new float[ACT_DIM];

    public MahoragaBrain() {
        resetMatch(false);
    }

    // =========================================================================
    // MODEL INITIALIZATION (called once at app startup from GameView)
    // =========================================================================

    /**
     * Loads and dequantizes assets/overdrive/ai/m4hor4g4.bin once into static float[] arrays.
     * Safe to call multiple times; returns false gracefully (fallback mode) if asset is absent.
     */
    public static synchronized boolean init(Context ctx) {
        if (sModelLoaded) return true;
        if (ctx == null) return false;
        AssetManager am = ctx.getApplicationContext().getAssets();
        InputStream is = null;
        try {
            is = am.open(ASSET_PATH);
            return loadFromStream(is);
        } catch (Throwable ignored) {
            sModelLoaded = false;
            return false;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }

    /**
     * Loads MHRG v1 binary weights from any InputStream (useful for APK assets and offline tests).
     */
    public static synchronized boolean loadFromStream(InputStream is) {
        if (is == null) return false;
        try {
            byte[] raw = readAllBytes(is);
            if (raw == null || raw.length < 24) {
                sModelLoaded = false;
                return false;
            }
            BinReader br = new BinReader(raw);

            // 24-byte Header (Little-Endian)
            int magic      = br.readI32();
            int version    = br.readU16();
            int obsDim     = br.readU16();
            int adaptDim   = br.readU16();
            int hiddenDim  = br.readU16();
            int actDim     = br.readU16();
            int flags      = br.readU16();
            int trainSteps = br.readI32();
            int eloRating  = br.readI32();

            if (magic != MHRG_MAGIC || version != MHRG_VERSION
                    || obsDim != OBS_DIM || adaptDim != ADAPT_DIM
                    || hiddenDim != HIDDEN_DIM || actDim != ACT_DIM) {
                sModelLoaded = false;
                return false;
            }

            boolean int8Quant = (flags & 1) != 0;

            // Exact Layer Storage Order from mahoraga_contract.h:
            // 1. fc1 (64x80) + ln1 (64)
            readDense(br, sW1, sB1, HIDDEN_DIM, INPUT_DIM, int8Quant);
            readLayerNorm(br, sLn1W, sLn1B, HIDDEN_DIM);

            // 2. film_g (64x16)
            readDense(br, sWfg, sBfg, HIDDEN_DIM, ADAPT_DIM, int8Quant);

            // 3. film_b (64x16)
            readDense(br, sWfb, sBfb, HIDDEN_DIM, ADAPT_DIM, int8Quant);

            // 4. fc2 (64x64) + ln2 (64)
            readDense(br, sW2, sB2, HIDDEN_DIM, HIDDEN_DIM, int8Quant);
            readLayerNorm(br, sLn2W, sLn2B, HIDDEN_DIM);

            // 5. head (3x64)
            readDense(br, sW3, sB3, ACT_DIM, HIDDEN_DIM, int8Quant);

            sTrainSteps = trainSteps;
            sEloRating = eloRating;
            sModelLoaded = true;
            return true;
        } catch (Throwable ignored) {
            sModelLoaded = false;
            return false;
        }
    }

    public static boolean isModelLoaded() { return sModelLoaded; }
    public static int getTrainSteps()     { return sTrainSteps; }
    public static int getEloRating()      { return sEloRating; }

    // =========================================================================
    // MATCH & ROUND LIFECYCLE
    // =========================================================================

    /**
     * Resets ring buffers and round timers.
     * Pass keepAdapt=true between rounds of the same match so Mahoraga remembers
     * the opponent's playstyle (matching mahoraga_contract.h keep_adapt).
     */
    public void resetMatch(boolean keepAdapt) {
        ringHead = 0;
        ringPrimed = false;
        simTickAcc = 0f;
        frameSkipCounter = 0;
        curJx = 0f;
        curJy = 0f;
        curActive = true;
        pendingRelease = false;
        prevActJx = 0f;
        prevActJy = 0f;
        prevSelfHpRatio = 1f;
        prevOppHpRatio = 1f;
        prevOppSkill = 0.65f;
        fallbackOrbitPhase = 0f;

        for (int i = 0; i < DELAY_TICKS; i++) {
            dOppValid[i] = false;
            dPrValid[i * 2] = false;
            dPrValid[i * 2 + 1] = false;
        }

        if (!keepAdapt) {
            for (int i = 0; i < ADAPT_DIM; i++) {
                zAdaptEma[i] = 0f;
                zAdaptLatched[i] = 0f;
            }
            adaptCharge = 0f;
            wheelCooldown = 0f;
            adaptCount = 0;
            wheelAngleDeg = 0f;
            targetWheelAngleDeg = 0f;
        } else {
            // Keep learned z_adapt & wheel angle, clear short cooldown
            wheelCooldown = Math.min(wheelCooldown, 1.0f);
        }
    }

    public float getWheelAngleDeg() { return wheelAngleDeg; }
    public int   getAdaptCount()    { return adaptCount; }
    public float getAdaptCharge()   { return adaptCharge; }

    // =========================================================================
    // MAIN HOT-LOOP STEP (ZERO GC ALLOCATION!)
    // =========================================================================

    /**
     * Advances Mahoraga AI by dt seconds (supports 60Hz or 120Hz GameWorld fixed step).
     * Writes ONLY me.inX, me.inY, me.inActive (100% fair, 0% cheat).
     *
     * @return true if the Dharma Wheel turned (+45 deg) on this step (trigger KLANG SFX + VFX!)
     */
    public boolean step(GameWorld world, Fighter me, Fighter enemy, float dt,
                        boolean[] prActive, int[] prType, int[] prTeam,
                        float[] prX, float[] prY, float[] prVx, float[] prVy, float[] prRadius) {
        if (world == null || me == null || !me.active || !me.alive) {
            return false;
        }

        // Smooth visual Dharma Wheel rotation every physics tick
        float wheelDiff = targetWheelAngleDeg - wheelAngleDeg;
        if (Math.abs(wheelDiff) > 0.05f) {
            wheelAngleDeg += wheelDiff * Math.min(1f, dt * 11f);
        } else {
            wheelAngleDeg = targetWheelAngleDeg;
        }

        if (wheelCooldown > 0f) {
            wheelCooldown = Math.max(0f, wheelCooldown - dt);
        }

        boolean wheelTurnedThisStep = false;
        simTickAcc += dt;

        // Run observation delay buffer, EMA encoder, and 20Hz policy on 60Hz internal clock
        while (simTickAcc >= SIM_TICK_DT) {
            simTickAcc -= SIM_TICK_DT;

            // 1. Capture current world snapshot into 4-tick (66.7ms) delay ring buffer
            pushDelaySnapshot(me, enemy, prActive, prType, prTeam, prX, prY, prVx, prVy, prRadius);

            // 2. Read 66.7ms-delayed opponent & projectile state
            int dIdx = getDelayedSlotIndex();

            // 3. Update Slow-Loop EMA Opponent Playstyle Encoder & Dharma Wheel Latch
            if (updatePlaystyleAndWheel(me, dIdx, SIM_TICK_DT)) {
                wheelTurnedThisStep = true;
            }

            // 4. 20 Hz AI Decision Rate (every 3 ticks @ 60Hz)
            if (frameSkipCounter <= 0) {
                frameSkipCounter = FRAME_SKIP - 1;
                buildObservation(world, me, dIdx);

                if (sModelLoaded) {
                    runActorForwardPass();
                    float jx = tanhFast(outBuf[0]);
                    float jy = tanhFast(outBuf[1]);
                    float relProb = sigmoidFast(outBuf[2]);
                    decideFairJoystick(me, jx, jy, relProb > 0.5f);
                } else {
                    runFairFallbackPolicy(world, me, dIdx);
                }
            } else {
                frameSkipCounter--;
                // If we released joystick on the decision tick to cast skill, keep released cleanly
                if (pendingRelease) {
                    curActive = false;
                    curJx = 0f;
                    curJy = 0f;
                }
            }
        }

        // 5. Apply 100% Fair Joystick Output ONLY (never touch triggerSkillReq, vx, vy, hp, aimAngle)
        me.inActive = curActive;
        me.inX = curActive ? curJx : 0f;
        me.inY = curActive ? curJy : 0f;

        return wheelTurnedThisStep;
    }

    // =========================================================================
    // 4-TICK (66.7ms) FAIR DELAY RING BUFFER
    // =========================================================================

    private void pushDelaySnapshot(Fighter me, Fighter enemy,
                                   boolean[] prActive, int[] prType, int[] prTeam,
                                   float[] prX, float[] prY, float[] prVx, float[] prVy, float[] prRadius) {
        int slot = ringHead;

        if (enemy != null && enemy.active && enemy.alive) {
            dOppValid[slot]    = true;
            dOppX[slot]        = enemy.x;
            dOppY[slot]        = enemy.y;
            dOppVx[slot]       = enemy.vx;
            dOppVy[slot]       = enemy.vy;
            dOppHpRatio[slot]  = clamp01(enemy.hp / Math.max(1f, enemy.maxHp));
            dOppSkill[slot]    = clamp01(enemy.skillCharge);
            dOppShield[slot]   = enemy.shieldActive;
            dOppParry[slot]    = enemy.parryTimer > 0f;
            dOppOnGround[slot] = enemy.onGround;
            dOppCosAim[slot]   = (float) Math.cos(enemy.aimAngle);
            dOppSinAim[slot]   = (float) Math.sin(enemy.aimAngle);
            dOppAngVel[slot]   = enemy.weaponAngVel;
            dOppReach[slot]    = WeaponDef.get(enemy.weaponId).reach;
            dOppWpnId[slot]    = enemy.weaponId;
            dOppStriking[slot] = (enemy.activeStrikeTimer > 0f || Math.abs(enemy.weaponAngVel) > 6.5f);
        } else {
            dOppValid[slot] = false;
        }

        // Find 2 nearest enemy projectiles / hazard zones (zero-GC scan)
        int best1 = -1, best2 = -1;
        float bestD1 = 1e12f, bestD2 = 1e12f;
        if (prActive != null) {
            int n = prActive.length;
            for (int i = 0; i < n; i++) {
                if (!prActive[i]) continue;
                int t = prType[i];
                // Enemy projectiles + universal hazards (Black Hole / Banana)
                if (prTeam[i] == me.teamId && t != GameWorld.PR_BLACKHOLE && t != GameWorld.PR_BANANA) {
                    continue;
                }
                float dx = prX[i] - me.x;
                float dy = prY[i] - me.y;
                float d2 = dx * dx + dy * dy;
                if (d2 < bestD1) {
                    bestD2 = bestD1; best2 = best1;
                    bestD1 = d2;     best1 = i;
                } else if (d2 < bestD2) {
                    bestD2 = d2;     best2 = i;
                }
            }
        }

        int base = slot * 2;
        if (best1 >= 0) {
            dPrValid[base] = true;
            dPrX[base]     = prX[best1];
            dPrY[base]     = prY[best1];
            dPrVx[base]    = prVx[best1];
            dPrVy[base]    = prVy[best1];
            dPrRad[base]   = prRadius[best1];
            dPrType[base]  = prType[best1];
        } else {
            dPrValid[base] = false;
        }

        if (best2 >= 0) {
            dPrValid[base + 1] = true;
            dPrX[base + 1]     = prX[best2];
            dPrY[base + 1]     = prY[best2];
            dPrVx[base + 1]    = prVx[best2];
            dPrVy[base + 1]    = prVy[best2];
            dPrRad[base + 1]   = prRadius[best2];
            dPrType[base + 1]  = prType[best2];
        } else {
            dPrValid[base + 1] = false;
        }

        // Prime entire ring on tick 0 so initial delayed read has valid spawn state
        if (!ringPrimed) {
            ringPrimed = true;
            for (int k = 1; k < DELAY_TICKS; k++) {
                copyDelaySlot(slot, k);
            }
        }

        ringHead = (ringHead + 1) % DELAY_TICKS;
    }

    private void copyDelaySlot(int src, int dst) {
        dOppValid[dst]    = dOppValid[src];
        dOppX[dst]        = dOppX[src];
        dOppY[dst]        = dOppY[src];
        dOppVx[dst]       = dOppVx[src];
        dOppVy[dst]       = dOppVy[src];
        dOppHpRatio[dst]  = dOppHpRatio[src];
        dOppSkill[dst]    = dOppSkill[src];
        dOppShield[dst]   = dOppShield[src];
        dOppParry[dst]    = dOppParry[src];
        dOppOnGround[dst] = dOppOnGround[src];
        dOppCosAim[dst]   = dOppCosAim[src];
        dOppSinAim[dst]   = dOppSinAim[src];
        dOppAngVel[dst]   = dOppAngVel[src];
        dOppReach[dst]    = dOppReach[src];
        dOppWpnId[dst]    = dOppWpnId[src];
        dOppStriking[dst] = dOppStriking[src];

        for (int p = 0; p < 2; p++) {
            int s = src * 2 + p;
            int d = dst * 2 + p;
            dPrValid[d] = dPrValid[s];
            dPrX[d]     = dPrX[s];
            dPrY[d]     = dPrY[s];
            dPrVx[d]    = dPrVx[s];
            dPrVy[d]    = dPrVy[s];
            dPrRad[d]   = dPrRad[s];
            dPrType[d]  = dPrType[s];
        }
    }

    /** Returns the oldest slot in the 4-tick ring buffer (66.7ms delayed). */
    private int getDelayedSlotIndex() {
        // After ringHead advanced, ringHead points to the oldest slot (4 ticks ago)
        return ringHead;
    }

    // =========================================================================
    // SLOW-LOOP EMA OPPONENT PLAYSTYLE ENCODER (16 FLOAT) + DHARMA WHEEL LATCH
    // =========================================================================

    private boolean updatePlaystyleAndWheel(Fighter me, int dIdx, float tickDt) {
        if (!dOppValid[dIdx]) return false;

        float dx = dOppX[dIdx] - me.x;
        float dy = dOppY[dIdx] - me.y;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        float selfHpRatio = clamp01(me.hp / Math.max(1f, me.maxHp));
        float oppHpRatio  = dOppHpRatio[dIdx];
        float oppSkill    = dOppSkill[dIdx];

        float selfDmgDelta = Math.max(0f, prevSelfHpRatio - selfHpRatio);
        float oppDmgDelta  = Math.max(0f, prevOppHpRatio - oppHpRatio);
        boolean oppCastSkill = (prevOppSkill >= 0.88f && oppSkill < 0.25f);

        prevSelfHpRatio = selfHpRatio;
        prevOppHpRatio  = oppHpRatio;
        prevOppSkill    = oppSkill;

        // Instantaneous behavioral indicators in [-1, 1] or [0, 1]
        float sRush    = (dist < 220f) ? 1f : -1f;
        float sZone    = (dist > 480f) ? 1f : -1f;
        float sAir     = (!dOppOnGround[dIdx]) ? 1f : -1f;
        float sShield  = dOppShield[dIdx] ? 1f : -1f;
        float sParry   = dOppParry[dIdx] ? 1f : -1f;
        float sSwing   = (Math.abs(dOppAngVel[dIdx]) > 6.0f) ? 1f : -1f;
        float sSkill   = oppCastSkill ? 1f : -0.05f;
        float sProj    = (dPrValid[dIdx * 2] || dPrValid[dIdx * 2 + 1]) ? 1f : -1f;
        float sEdge    = ((me.x < 340f || me.x > ArenaDef.WORLD_W - 340f) && dist < 340f) ? 1f : -1f;
        float sDash    = clamp(Math.abs(dOppVx[dIdx]) / 650f, 0f, 1f) * 2f - 1f;
        float sDive    = (dy < -90f && dOppVy[dIdx] > 220f) ? 1f : -1f;
        float sSide    = (dx >= 0f) ? 1f : -1f;
        float sTookDmg = clamp(selfDmgDelta * 12f, 0f, 1f) * 2f - 1f;
        float sDealt   = clamp(oppDmgDelta * 12f, 0f, 1f) * 2f - 1f;

        zAdaptEma[0]  = ema(zAdaptEma[0],  sRush,    EMA_ALPHA);
        zAdaptEma[1]  = ema(zAdaptEma[1],  sZone,    EMA_ALPHA);
        zAdaptEma[2]  = ema(zAdaptEma[2],  sAir,     EMA_ALPHA);
        zAdaptEma[3]  = ema(zAdaptEma[3],  sShield,  EMA_ALPHA);
        zAdaptEma[4]  = ema(zAdaptEma[4],  sParry,   EMA_ALPHA);
        zAdaptEma[5]  = ema(zAdaptEma[5],  sSwing,   EMA_ALPHA);
        zAdaptEma[6]  = ema(zAdaptEma[6],  sSkill,   oppCastSkill ? 0.35f : 0.015f);
        zAdaptEma[7]  = ema(zAdaptEma[7],  sProj,    EMA_ALPHA);
        zAdaptEma[8]  = ema(zAdaptEma[8],  sEdge,    EMA_ALPHA);
        zAdaptEma[9]  = ema(zAdaptEma[9],  sDash,    EMA_ALPHA);
        zAdaptEma[10] = ema(zAdaptEma[10], sDive,    EMA_ALPHA);
        zAdaptEma[11] = ema(zAdaptEma[11], sSide,    EMA_ALPHA);
        zAdaptEma[12] = ema(zAdaptEma[12], sTookDmg, selfDmgDelta > 0.01f ? 0.40f : 0.02f);
        zAdaptEma[13] = ema(zAdaptEma[13], sDealt,   oppDmgDelta > 0.01f ? 0.40f : 0.02f);
        zAdaptEma[14] = clamp(adaptCount / 8.0f, 0f, 1f) * 2f - 1f;
        zAdaptEma[15] = clamp(adaptCharge, 0f, 1f) * 2f - 1f;

        // Accumulate Dharma Wheel adaptation charge (adapting to every phenomenon!)
        adaptCharge += 0.09f * tickDt;
        if (selfDmgDelta > 0.005f) {
            // Taking damage accelerates adaptation dramatically!
            adaptCharge += Math.min(0.45f, 0.18f + selfDmgDelta * 1.4f);
        }
        if (oppCastSkill) {
            adaptCharge += 0.16f;
        }
        if (dOppShield[dIdx] || dOppParry[dIdx]) {
            adaptCharge += 0.12f * tickDt;
        }
        if (adaptCharge > 1.25f) adaptCharge = 1.25f;

        // Dharma Wheel Latch Trigger
        if (adaptCharge >= 1.0f && wheelCooldown <= 0f) {
            adaptCharge = 0f;
            wheelCooldown = WHEEL_CD_SEC;
            adaptCount++;
            targetWheelAngleDeg += 45.0f;

            // Latch EMA playstyle vector into FiLM conditioning input
            for (int i = 0; i < ADAPT_DIM; i++) {
                zAdaptLatched[i] = clamp(zAdaptEma[i], -1f, 1f);
            }
            zAdaptLatched[14] = clamp(adaptCount / 8.0f, 0f, 1f) * 2f - 1f;
            zAdaptLatched[15] = 1.0f;
            return true;
        }

        return false;
    }

    // =========================================================================
    // 100% FAIR OBSERVATION BUILDER (64 FLOAT IN [-1, 1])
    // =========================================================================

    private void buildObservation(GameWorld world, Fighter me, int dIdx) {
        final float[] o = obsBuf;

        // --- [0..15] Self State (Proprioception) ---
        float selfHpRatio = clamp01(me.hp / Math.max(1f, me.maxHp));
        WeaponDef myWpn = WeaponDef.get(me.weaponId);

        o[0]  = clamp((me.x / ArenaDef.WORLD_W) * 2f - 1f, -1f, 1f);
        o[1]  = clamp((me.y / ArenaDef.WORLD_H) * 2f - 1f, -1f, 1f);
        o[2]  = clamp(me.vx / 900f, -1f, 1f);
        o[3]  = clamp(me.vy / 900f, -1f, 1f);
        o[4]  = selfHpRatio * 2f - 1f;
        o[5]  = clamp01(me.skillCharge) * 2f - 1f;
        o[6]  = clamp01(me.shieldEnergy) * 2f - 1f;
        o[7]  = me.onGround ? 1f : -1f;
        o[8]  = (me.airJumpsLeft > 0) ? 1f : -1f;
        o[9]  = (me.facing >= 0f) ? 1f : -1f;
        o[10] = (float) Math.cos(me.aimAngle);
        o[11] = (float) Math.sin(me.aimAngle);
        o[12] = clamp(me.weaponAngVel / 18f, -1f, 1f);
        o[13] = (me.freezeTimer > 0f || me.stunTimer > 0f || me.slipTimer > 0f) ? 1f : -1f;
        o[14] = clamp((myWpn.reach - 90f) / 40f, -1f, 1f);
        o[15] = clamp((me.weaponId / 19f) * 2f - 1f, -1f, 1f);

        // --- [16..31] Delayed Opponent State (66.7ms reaction floor) ---
        float oppHpRatio = 0f;
        float oppY = me.y;
        if (dOppValid[dIdx]) {
            float dx = dOppX[dIdx] - me.x;
            float dy = dOppY[dIdx] - me.y;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            oppHpRatio = dOppHpRatio[dIdx];
            oppY = dOppY[dIdx];

            o[16] = clamp(dx / 800f, -1f, 1f);
            o[17] = clamp(dy / 450f, -1f, 1f);
            o[18] = clamp(dist / 1000f, 0f, 1f) * 2f - 1f;
            o[19] = clamp(dOppVx[dIdx] / 900f, -1f, 1f);
            o[20] = clamp(dOppVy[dIdx] / 900f, -1f, 1f);
            o[21] = oppHpRatio * 2f - 1f;
            o[22] = dOppSkill[dIdx] * 2f - 1f;
            o[23] = dOppShield[dIdx] ? 1f : -1f;
            o[24] = dOppParry[dIdx] ? 1f : -1f;
            o[25] = dOppOnGround[dIdx] ? 1f : -1f;
            o[26] = dOppCosAim[dIdx];
            o[27] = dOppSinAim[dIdx];
            o[28] = clamp(dOppAngVel[dIdx] / 18f, -1f, 1f);
            o[29] = clamp((dOppReach[dIdx] - 90f) / 40f, -1f, 1f);
            o[30] = clamp((dOppWpnId[dIdx] / 19f) * 2f - 1f, -1f, 1f);
            o[31] = dOppStriking[dIdx] ? 1f : -1f;
        } else {
            for (int i = 16; i <= 31; i++) o[i] = 0f;
        }

        // --- [32..47] Arena, Platform & Hazard Geometry ---
        ArenaDef arena = world.arena;
        o[32] = clamp((me.x - 40f) / 800f, 0f, 1f) * 2f - 1f;
        o[33] = clamp((ArenaDef.WORLD_W - 40f - me.x) / 800f, 0f, 1f) * 2f - 1f;
        o[34] = clamp((world.hazardY - me.y) / 500f, -1f, 1f);
        o[35] = clamp((world.hazardY - oppY) / 500f, -1f, 1f);

        boolean hasGroundBelow = false;
        float nearestSafeDx = (ArenaDef.WORLD_W * 0.5f) - me.x;
        float nearestSafeDy = 520f - me.y;
        float nearestSafeScore = 1e12f;
        float edgeLeftDist = 0f;
        float edgeRightDist = 0f;
        float platHazardFlag = -1f;

        if (arena != null && arena.platforms != null) {
            ArenaDef.Platform[] plats = arena.platforms;
            for (int i = 0; i < plats.length; i++) {
                ArenaDef.Platform pl = plats[i];
                if (pl.broken) continue;

                // Check ground directly beneath fighter
                if (me.x >= pl.x - 16f && me.x <= pl.x + pl.w + 16f) {
                    float dyBelow = pl.y - (me.y + 44f * me.bodyScale);
                    if (dyBelow >= -28f && dyBelow <= 360f) {
                        hasGroundBelow = true;
                        edgeLeftDist = me.x - pl.x;
                        edgeRightDist = (pl.x + pl.w) - me.x;
                        if (pl.type == ArenaDef.PLAT_ICE || pl.type == ArenaDef.PLAT_CONVEYOR
                                || (pl.type == ArenaDef.PLAT_GLASS && pl.crackTimer > 0f)) {
                            platHazardFlag = 1f;
                        }
                    }
                }

                // Nearest safe platform center for recovery
                float pcx = pl.x + pl.w * 0.5f;
                float pcy = pl.y - 44f;
                float pdx = pcx - me.x;
                float pdy = pcy - me.y;
                float score = pdx * pdx + pdy * pdy * 1.4f;
                if (pl.type == ArenaDef.PLAT_GLASS && pl.crackTimer > 0f) score *= 3.0f;
                if (score < nearestSafeScore) {
                    nearestSafeScore = score;
                    nearestSafeDx = pdx;
                    nearestSafeDy = pdy;
                }
            }
        }

        o[36] = hasGroundBelow ? 1f : -1f;
        o[37] = clamp(edgeLeftDist / 400f, -1f, 1f);
        o[38] = clamp(edgeRightDist / 400f, -1f, 1f);
        o[39] = clamp(nearestSafeDx / 800f, -1f, 1f);
        o[40] = clamp(nearestSafeDy / 450f, -1f, 1f);
        o[41] = platHazardFlag;

        // Nearest sawblade threat
        float sawDx = 0f, sawDy = 0f, sawThreat = -1f;
        if (arena != null && arena.saws != null && arena.saws.length > 0) {
            float bestSawD2 = 1e12f;
            ArenaDef.Saw[] saws = arena.saws;
            for (int i = 0; i < saws.length; i++) {
                ArenaDef.Saw sw = saws[i];
                float sdx = sw.x - me.x;
                float sdy = sw.y - me.y;
                float sd2 = sdx * sdx + sdy * sdy;
                if (sd2 < bestSawD2) {
                    bestSawD2 = sd2;
                    sawDx = sdx;
                    sawDy = sdy;
                }
            }
            float sd = (float) Math.sqrt(bestSawD2);
            sawThreat = clamp(1f - sd / 350f, 0f, 1f) * 2f - 1f;
        }
        o[42] = clamp(sawDx / 600f, -1f, 1f);
        o[43] = clamp(sawDy / 450f, -1f, 1f);
        o[44] = sawThreat;
        o[45] = (arena != null) ? clamp(arena.gravityMul, 0f, 2f) - 1f : 0f;
        o[46] = (arena != null && arena.hasPortals) ? 1f : -1f;
        o[47] = (world.settings.instantKo || (arena != null && arena.hazardType == ArenaDef.HAZ_VOID)) ? 1f : -1f;

        // --- [48..59] Delayed Nearest 2 Enemy Projectiles ---
        for (int p = 0; p < 2; p++) {
            int pIdx = dIdx * 2 + p;
            int off = 48 + p * 6;
            if (dPrValid[pIdx]) {
                o[off]     = clamp((dPrX[pIdx] - me.x) / 600f, -1f, 1f);
                o[off + 1] = clamp((dPrY[pIdx] - me.y) / 450f, -1f, 1f);
                o[off + 2] = clamp(dPrVx[pIdx] / 900f, -1f, 1f);
                o[off + 3] = clamp(dPrVy[pIdx] / 900f, -1f, 1f);
                o[off + 4] = clamp(dPrRad[pIdx] / 200f, 0f, 1f) * 2f - 1f;
                o[off + 5] = clamp((dPrType[pIdx] / 7f) * 2f - 1f, -1f, 1f);
            } else {
                o[off] = 0f; o[off + 1] = 0f; o[off + 2] = 0f;
                o[off + 3] = 0f; o[off + 4] = -1f; o[off + 5] = -1f;
            }
        }

        // --- [60..63] Match & Action Context ---
        o[60] = clamp(world.roundTimer / 60f, 0f, 1f) * 2f - 1f;
        o[61] = clamp(selfHpRatio - oppHpRatio, -1f, 1f);
        o[62] = prevActJx;
        o[63] = prevActJy;
    }

    // =========================================================================
    // EXACT ACTOR FORWARD PASS (mahoraga_contract.h, ZERO-GC)
    // fc1 -> LN -> SiLU -> FiLM(z_adapt) -> fc2 -> LN -> SiLU + residual -> head
    // =========================================================================

    private void runActorForwardPass() {
        // Concat x[80] = obs[64] + z_adapt[16]
        System.arraycopy(obsBuf, 0, inBuf, 0, OBS_DIM);
        System.arraycopy(zAdaptLatched, 0, inBuf, OBS_DIM, ADAPT_DIM);

        // 1) fc1: h1[64] = SiLU(LayerNorm(W1[64x80] * x + b1[64]))
        matVecAdd(sW1, sB1, inBuf, h1Buf, HIDDEN_DIM, INPUT_DIM);
        layerNormInPlace(h1Buf, sLn1W, sLn1B, HIDDEN_DIM);
        for (int i = 0; i < HIDDEN_DIM; i++) {
            h1Buf[i] = siluFast(h1Buf[i]);
        }

        // 2) FiLM conditioning by z_adapt[16]
        //    gamma[64] = 1.0 + 0.5 * tanh(W_fg[64x16] * z_adapt + b_fg[64])
        //    beta[64]  = 0.5 * tanh(W_fb[64x16] * z_adapt + b_fb[64])
        //    h1m[64]   = gamma * h1 + beta
        matVecAdd(sWfg, sBfg, zAdaptLatched, gammaBuf, HIDDEN_DIM, ADAPT_DIM);
        matVecAdd(sWfb, sBfb, zAdaptLatched, betaBuf, HIDDEN_DIM, ADAPT_DIM);
        for (int i = 0; i < HIDDEN_DIM; i++) {
            float g = 1.0f + 0.5f * tanhFast(gammaBuf[i]);
            float b = 0.5f * tanhFast(betaBuf[i]);
            h1mBuf[i] = g * h1Buf[i] + b;
        }

        // 3) fc2: h2[64] = SiLU(LayerNorm(W2[64x64] * h1m + b2[64])) + h1 (residual)
        matVecAdd(sW2, sB2, h1mBuf, h2Buf, HIDDEN_DIM, HIDDEN_DIM);
        layerNormInPlace(h2Buf, sLn2W, sLn2B, HIDDEN_DIM);
        for (int i = 0; i < HIDDEN_DIM; i++) {
            h2Buf[i] = siluFast(h2Buf[i]) + h1Buf[i];
        }

        // 4) head: out[3] = W3[3x64] * h2 + b3[3]
        matVecAdd(sW3, sB3, h2Buf, outBuf, ACT_DIM, HIDDEN_DIM);
    }

    private void decideFairJoystick(Fighter me, float jx, float jy, boolean wantRelease) {
        // Clamp joystick vector to unit circle like a real thumbstick
        float mag = (float) Math.sqrt(jx * jx + jy * jy);
        if (mag > 1.0f) {
            jx /= mag;
            jy /= mag;
        }

        // Release joystick ONLY to naturally fire a charged skill after holding outer rim
        if (wantRelease && me.skillCharge >= 1.0f && curActive && me.peakMag > 0.72f) {
            curActive = false;
            curJx = 0f;
            curJy = 0f;
            pendingRelease = true;
        } else {
            curActive = true;
            curJx = jx;
            curJy = jy;
            pendingRelease = false;
        }

        prevActJx = jx;
        prevActJy = jy;
    }

    // =========================================================================
    // SAFE ZERO-GC FALLBACK CONTROLLER (if m4hor4g4.bin is absent)
    // Uses the exact same 66.7ms delayed state + z_adapt + fair joystick release!
    // =========================================================================

    private void runFairFallbackPolicy(GameWorld world, Fighter me, int dIdx) {
        fallbackOrbitPhase += SIM_TICK_DT * FRAME_SKIP * 8.5f;

        // 1. Edge / Hazard Recovery
        if (me.y > world.hazardY - 195f || me.x < 230f || me.x > ArenaDef.WORLD_W - 230f) {
            float toCenter = (ArenaDef.WORLD_W * 0.5f) - me.x;
            float jx = clamp(toCenter / 180f, -1f, 1f);
            float jy = -0.95f;
            decideFairJoystick(me, jx, jy, me.y > world.hazardY - 135f && me.skillCharge >= 1.0f);
            return;
        }

        // 2. Projectile Defense (shield pull-down if projectile incoming fast)
        int p0 = dIdx * 2;
        if (dPrValid[p0]) {
            float pdx = dPrX[p0] - me.x;
            float pdy = dPrY[p0] - me.y;
            float pd = (float) Math.sqrt(pdx * pdx + pdy * pdy);
            float approaching = -(pdx * dPrVx[p0] + pdy * dPrVy[p0]);
            if (pd < 190f && approaching > 0f && me.shieldEnergy > 0.30f) {
                // Pull joystick straight down to activate fair Energy Shield
                decideFairJoystick(me, 0f, 0.92f, false);
                return;
            }
        }

        if (!dOppValid[dIdx]) {
            decideFairJoystick(me, 0f, 0f, false);
            return;
        }

        float dx = dOppX[dIdx] - me.x;
        float dy = dOppY[dIdx] - me.y;
        float dist = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));

        // Adaptation-driven aggression shift from latched z_adapt
        float rushAdapt = zAdaptLatched[0];   // +1 if opponent rushes
        float shieldAdapt = zAdaptLatched[3]; // +1 if opponent camps shield

        if (dist < 160f) {
            // If opponent camps shield, jump over & strike from above; else fast orbital whip
            if (shieldAdapt > 0.35f && me.onGround) {
                decideFairJoystick(me, dx / dist, -0.92f, false);
            } else {
                float dirSign = (rushAdapt > 0.25f) ? -1f : 1f;
                float ox = (float) Math.cos(fallbackOrbitPhase * dirSign);
                float oy = (float) Math.sin(fallbackOrbitPhase * dirSign);
                boolean cast = (me.skillCharge >= 1.0f && !dOppParry[dIdx] && me.peakMag > 0.72f);
                decideFairJoystick(me, ox, oy, cast);
            }
        } else {
            // Approach with outer-rim aim toward opponent so skill release aims accurately
            float ax = dx / dist;
            float ay = (dy < -85f) ? -0.88f : clamp(dy / dist, -0.65f, 0.45f);
            boolean cast = (me.skillCharge >= 1.0f && dist < 440f && !dOppParry[dIdx] && me.peakMag > 0.72f);
            decideFairJoystick(me, ax, ay, cast);
        }
    }

    // =========================================================================
    // ZERO-GC MATH KERNELS
    // =========================================================================

    private static void matVecAdd(float[] w, float[] b, float[] x, float[] y, int outDim, int inDim) {
        for (int o = 0; o < outDim; o++) {
            float sum = b[o];
            int row = o * inDim;
            for (int i = 0; i < inDim; i++) {
                sum += w[row + i] * x[i];
            }
            y[o] = sum;
        }
    }

    private static void layerNormInPlace(float[] v, float[] lnW, float[] lnB, int dim) {
        float mean = 0f;
        for (int i = 0; i < dim; i++) mean += v[i];
        mean /= dim;

        float var = 0f;
        for (int i = 0; i < dim; i++) {
            float d = v[i] - mean;
            var += d * d;
        }
        var /= dim;

        float invStd = 1.0f / (float) Math.sqrt(var + LN_EPS);
        for (int i = 0; i < dim; i++) {
            v[i] = (v[i] - mean) * invStd * lnW[i] + lnB[i];
        }
    }

    private static float siluFast(float x) {
        if (x < -16f) return 0f;
        if (x > 16f) return x;
        return x / (1.0f + (float) Math.exp(-x));
    }

    private static float sigmoidFast(float x) {
        if (x < -16f) return 0f;
        if (x > 16f) return 1f;
        return 1.0f / (1.0f + (float) Math.exp(-x));
    }

    private static float tanhFast(float x) {
        if (x < -8f) return -1f;
        if (x > 8f) return 1f;
        return (float) Math.tanh(x);
    }

    private static float ema(float prev, float sample, float alpha) {
        return prev + (sample - prev) * alpha;
    }

    private static float clamp(float v, float lo, float hi) {
        return (v < lo) ? lo : ((v > hi) ? hi : v);
    }

    private static float clamp01(float v) {
        return (v < 0f) ? 0f : ((v > 1f) ? 1f : v);
    }

    // =========================================================================
    // BINARY LOADER HELPERS (only used once during init, Java 8 / API 26 safe)
    // =========================================================================

    private static void readDense(BinReader br, float[] dstW, float[] dstB,
                                  int outDim, int inDim, boolean int8Quant) {
        if (int8Quant) {
            float[] scales = new float[outDim];
            for (int o = 0; o < outDim; o++) {
                scales[o] = br.readF32();
            }
            int count = outDim * inDim;
            for (int o = 0; o < outDim; o++) {
                float sc = scales[o];
                int row = o * inDim;
                for (int i = 0; i < inDim; i++) {
                    dstW[row + i] = br.readI8() * sc;
                }
            }
            int pad = (4 - (count & 3)) & 3;
            br.skip(pad);
        } else {
            int count = outDim * inDim;
            for (int i = 0; i < count; i++) {
                dstW[i] = br.readF32();
            }
        }
        for (int o = 0; o < outDim; o++) {
            dstB[o] = br.readF32();
        }
    }

    private static void readLayerNorm(BinReader br, float[] dstW, float[] dstB, int dim) {
        for (int i = 0; i < dim; i++) dstW[i] = br.readF32();
        for (int i = 0; i < dim; i++) dstB[i] = br.readF32();
    }

    private static byte[] readAllBytes(InputStream is) throws IOException {
        byte[] buf = new byte[16384];
        int total = 0;
        int n;
        while ((n = is.read(buf, total, buf.length - total)) >= 0) {
            total += n;
            if (total == buf.length) {
                byte[] grown = new byte[buf.length * 2];
                System.arraycopy(buf, 0, grown, 0, total);
                buf = grown;
            }
        }
        byte[] out = new byte[total];
        System.arraycopy(buf, 0, out, 0, total);
        return out;
    }

    private static final class BinReader {
        private final byte[] data;
        private int pos = 0;

        BinReader(byte[] data) {
            this.data = data;
        }

        byte readI8() {
            return data[pos++];
        }

        int readU16() {
            int b0 = data[pos++] & 0xFF;
            int b1 = data[pos++] & 0xFF;
            return b0 | (b1 << 8);
        }

        int readI32() {
            int b0 = data[pos++] & 0xFF;
            int b1 = data[pos++] & 0xFF;
            int b2 = data[pos++] & 0xFF;
            int b3 = data[pos++] & 0xFF;
            return b0 | (b1 << 8) | (b2 << 16) | (b3 << 24);
        }

        float readF32() {
            return Float.intBitsToFloat(readI32());
        }

        void skip(int n) {
            pos += n;
        }
    }
}
