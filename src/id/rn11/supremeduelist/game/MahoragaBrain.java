package id.rn11.supremeduelist.game;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;
import java.io.FileWriter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import id.rn11.supremeduelist.content.ArenaDef;
import id.rn11.supremeduelist.content.WeaponDef;

/**
 * Project MAHORAGA (m4hor4g4) — Pure Java 8, Zero-GC, 100% Fair RL Runtime
 * with Exact sim_overdrive.c Observation/Adaptation/Action Parity + Real On-Device Local RL.
 *
 * Contract: mahoraga_contract.h (MHRG v1, INT8 per-channel quantized weights).
 *  - Asset path: assets/overdrive/ai/m4hor4g4.bin (~14.5 KB, dequantized once at init)
 *  - Local persistence: ctx.getFilesDir()/m4hor4g4_local.bin (updated on round end)
 *  - Pure Java 8 (-source 1.8 -target 1.8), Android API 26+, 0 external dependencies
 *  - Zero heap allocations inside step() and onRoundEnd() hot paths
 *  - 100% Fair: 4-tick (66.7ms @ 60Hz) human reaction delay on opponent & projectiles,
 *    20Hz decision rate (3-tick frame skip @ 60Hz), 3-subtick outer-rim flick-and-release.
 */
public final class MahoragaBrain {

    // =========================================================================
    // SHARED CONTRACT CONSTANTS (must match mahoraga_contract.h & sim_overdrive.c)
    // =========================================================================
    public static final int MHRG_MAGIC      = 0x4752484D; // "MHRG" little-endian
    public static final int MHRG_VERSION    = 1;
    public static final int OBS_DIM         = 64;
    public static final int ADAPT_DIM       = 16;
    public static final int INPUT_DIM       = 80;         // 64 obs + 16 z_adapt
    public static final int HIDDEN_DIM      = 64;
    public static final int ACT_DIM         = 3;          // [mu_x, mu_y, logit_release]
    public static final int NUM_WEAPONS     = 41;
    public static final int DELAY_TICKS     = 4;          // 66.7ms reaction floor @ 60Hz
    public static final int FRAME_SKIP      = 3;          // 20Hz AI decision rate @ 60Hz
    public static final float SIM_TICK_DT   = 1.0f / 60.0f;

    private static final int RING_SIZE      = 8;
    private static final int RING_MASK      = 7;
    private static final int MAX_DELAY_PROJ = 8;

    private static final String ASSET_PATH      = "overdrive/ai/m4hor4g4.bin";
    private static final String LOCAL_FILE_NAME = "m4hor4g4_local.bin";
    private static final int LGEN_MAGIC         = 0x4E45474C; // "LGEN" optional trailer

    private static final float PI_F         = 3.14159265358979323846f;
    private static final float TWO_PI_F     = 6.28318530717958647692f;
    private static final float LN_EPS       = 1e-5f;

    // On-device RL hyperparameters (conservative & stable)
    private static final int   MAX_TRAJ     = 512;
    private static final float GAMMA        = 0.985f;
    private static final float LR_LOSS      = 0.00025f;
    private static final float LR_WIN       = 0.00015f;
    private static final float GRAD_CLIP    = 0.5f;
    private static final float EXPLORE_STD  = 0.02f;
    private static final float WEIGHT_CLAMP = 4.0f;

    // Exact WEAPONS[20] functional descriptors from sim_overdrive.c (lines 117-138)
    private static final float[] WPN_RANGED = {
        0.0f, // 0  Dual Katana
        0.0f, // 1  Gravity Hammer
        0.5f, // 2  Chain Scythe
        0.0f, // 3  Portal Blade
        0.0f, // 4  Power Pole
        1.0f, // 5  Twin Lightsaber
        1.0f, // 6  Boomerang Axe
        1.0f, // 7  Yo-Yo Sawblade
        1.0f, // 8  Ice Lance
        1.0f, // 9  Lightning Whip
        0.5f, // 10 Serious Gloves
        1.0f, // 11 Kame Gauntlets
        1.0f, // 12 Hollow Void Orb
        0.0f, // 13 Domain Katana
        1.0f, // 14 Black Hole Gun
        0.0f, // 15 Chrono Watch
        0.5f, // 16 Magnet Claws
        0.0f, // 17 Uno Reverse
        0.0f, // 18 Nokia 3310
        1.0f, // 19 Banana Cannon
        // Extended 20..39 functional descriptors (0..19 & OBS_DIM=64 untouched!)
        0.5f, // 20 Vampire Fang
        0.0f, // 21 Crimson Halberd
        0.0f, // 22 Dual Sai
        0.5f, // 23 Dragon Spear
        0.0f, // 24 Saw Cleaver
        0.0f, // 25 Morning Star
        1.0f, // 26 Shuriken Fan
        0.0f, // 27 Bone Club
        0.0f, // 28 Plasma Katana
        1.0f, // 29 War Trident
        1.0f, // 30 Phoenix Bow
        1.0f, // 31 Railgun MK-II
        1.0f, // 32 Frost Chakram
        1.0f, // 33 Venom Blowgun
        1.0f, // 34 Meteor Staff
        0.5f, // 35 Soul Lantern
        0.0f, // 36 Cyber Saw-Sword
        1.0f, // 37 Tesla Coil Rod
        0.0f, // 38 Frying Pan
        0.5f, // 39 Rubber Chicken
        0.5f  // 40 Sword of Extermination
    };

    private static final float[] WPN_ROLE = {
         1.0f, // 0  Dual Katana
         0.0f, // 1  Gravity Hammer
        -1.0f, // 2  Chain Scythe
         1.0f, // 3  Portal Blade
         1.0f, // 4  Power Pole
         0.0f, // 5  Twin Lightsaber
         0.0f, // 6  Boomerang Axe
         0.0f, // 7  Yo-Yo Sawblade
        -1.0f, // 8  Ice Lance
        -1.0f, // 9  Lightning Whip
         0.0f, // 10 Serious Gloves
         0.0f, // 11 Kame Gauntlets
         0.0f, // 12 Hollow Void Orb
         1.0f, // 13 Domain Katana
        -0.5f, // 14 Black Hole Gun
        -1.0f, // 15 Chrono Watch
        -1.0f, // 16 Magnet Claws
        -1.0f, // 17 Uno Reverse
         0.0f, // 18 Nokia 3310
        -0.5f, // 19 Banana Cannon
         1.0f, // 20 Vampire Fang
         1.0f, // 21 Crimson Halberd
        -1.0f, // 22 Dual Sai
         1.0f, // 23 Dragon Spear
         1.0f, // 24 Saw Cleaver
         0.0f, // 25 Morning Star
         0.0f, // 26 Shuriken Fan
         0.0f, // 27 Bone Club
         1.0f, // 28 Plasma Katana
         0.0f, // 29 War Trident
         0.0f, // 30 Phoenix Bow
         0.0f, // 31 Railgun MK-II
        -1.0f, // 32 Frost Chakram
        -0.5f, // 33 Venom Blowgun
        -0.5f, // 34 Meteor Staff
        -1.0f, // 35 Soul Lantern
         1.0f, // 36 Cyber Saw-Sword
        -1.0f, // 37 Tesla Coil Rod
         0.0f, // 38 Frying Pan
        -0.5f, // 39 Rubber Chicken
        0.5f  // 40 Sword of Extermination
    };

    // =========================================================================
    // STATIC SHARED MODEL WEIGHTS & LOCAL TRAINING STATE
    // =========================================================================
    private static Context sAppCtx = null;
    private static volatile boolean sModelLoaded = false;
    private static int sTrainSteps = 0;
    private static int sEloRating  = 0;
    private static int sLocalGen   = 0;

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

    // Immutable base pretrained weights for Anti-Lobotomy KL/L2 drift protection
    private static final float[] sBaseW3  = new float[ACT_DIM * HIDDEN_DIM];
    private static final float[] sBaseB3  = new float[ACT_DIM];
    private static final float[] sBaseWfg = new float[HIDDEN_DIM * ADAPT_DIM];
    private static final float[] sBaseBfg = new float[HIDDEN_DIM];
    private static final float[] sBaseWfb = new float[HIDDEN_DIM * ADAPT_DIM];
    private static final float[] sBaseBfb = new float[HIDDEN_DIM];
    private static final float   MAX_BASE_DRIFT = 0.15f;
    private static final String  MATCH_LOG_FILE = "mahoraga_match_log.jsonl";

    // Pre-allocated static gradient scratch buffers (Zero-GC in onRoundEnd, synchronized)
    private static final float[] sGradW3  = new float[ACT_DIM * HIDDEN_DIM];
    private static final float[] sGradB3  = new float[ACT_DIM];
    private static final float[] sGradWfg = new float[HIDDEN_DIM * ADAPT_DIM];
    private static final float[] sGradBfg = new float[HIDDEN_DIM];
    private static final float[] sGradWfb = new float[HIDDEN_DIM * ADAPT_DIM];
    private static final float[] sGradBfb = new float[HIDDEN_DIM];
    private static final float[] sGradH2  = new float[HIDDEN_DIM];
    private static final float[] sGradH1m = new float[HIDDEN_DIM];
    private static final byte[]  sSaveBuf = new byte[14584]; // 14576 MHRG v1 + 8 LGEN trailer

    // =========================================================================
    // PER-INSTANCE RUNTIME STATE (all pre-allocated -> ZERO GC in hot loop)
    // =========================================================================

    // 4-Tick (66.7ms @ 60Hz) Delay Ring Buffer (RING_SIZE=8, exact sim_overdrive.c parity)
    private final boolean[] dOppValid        = new boolean[RING_SIZE];
    private final float[]   dOppX            = new float[RING_SIZE];
    private final float[]   dOppY            = new float[RING_SIZE];
    private final float[]   dOppVx           = new float[RING_SIZE];
    private final float[]   dOppVy           = new float[RING_SIZE];
    private final float[]   dOppAimAngle     = new float[RING_SIZE];
    private final float[]   dOppWeaponAngVel = new float[RING_SIZE];
    private final float[]   dOppWtipX        = new float[RING_SIZE];
    private final float[]   dOppWtipY        = new float[RING_SIZE];
    private final float[]   dOppHp           = new float[RING_SIZE];
    private final float[]   dOppSkillCharge  = new float[RING_SIZE];
    private final boolean[] dOppOnGround     = new boolean[RING_SIZE];
    private final int[]     dOppAirJumpsLeft = new int[RING_SIZE];
    private final boolean[] dOppShieldActive = new boolean[RING_SIZE];
    private final float[]   dOppParryTimer   = new float[RING_SIZE];
    private final float[]   dOppFreezeTimer  = new float[RING_SIZE];
    private final float[]   dOppStunTimer    = new float[RING_SIZE];
    private final float[]   dOppTimeSlow     = new float[RING_SIZE];
    private final boolean[] dOppSkillCast    = new boolean[RING_SIZE];
    private final int[]     dOppWpnId        = new int[RING_SIZE];

    // Delayed Projectiles (up to 8 per delay frame, flat [RING_SIZE * MAX_DELAY_PROJ])
    private final int[]     dPrCount   = new int[RING_SIZE];
    private final int[]     dPrType    = new int[RING_SIZE * MAX_DELAY_PROJ];
    private final boolean[] dPrHostile = new boolean[RING_SIZE * MAX_DELAY_PROJ];
    private final float[]   dPrX       = new float[RING_SIZE * MAX_DELAY_PROJ];
    private final float[]   dPrY       = new float[RING_SIZE * MAX_DELAY_PROJ];
    private final float[]   dPrVx      = new float[RING_SIZE * MAX_DELAY_PROJ];
    private final float[]   dPrVy      = new float[RING_SIZE * MAX_DELAY_PROJ];

    private int ringHead = 0;
    private boolean ringPrimed = false;

    // 60Hz / 20Hz timing accumulators & 3-subtick action state
    private float simTickAcc = 0f;
    private int subtickIdx = 0; // 0, 1, 2 within each 3-tick (50ms) decision window

    private float curActJx = 0f;
    private float curActJy = 0f;
    private boolean curActRelease = false;
    private float prevActJx = 0f;
    private float prevActJy = 0f;

    // Exact sim_overdrive.c Slow-Loop EMA & Dharma Wheel Adaptation State
    private final float[] zOpp     = new float[ADAPT_DIM];
    private final float[] zAdapt   = new float[ADAPT_DIM];
    private final float[] styleBuf = new float[ADAPT_DIM];
    private float adaptCharge = 0f;
    private float adaptCd     = 0f;
    private int   wheelTurns  = 0;

    // 30-tick (0.5s @ 60Hz) window accumulators
    private int   winTicks     = 0;
    private float accClosing   = 0f;
    private float accDist      = 0f;
    private float accAir       = 0f;
    private float accHigh      = 0f;
    private float accLedge     = 0f;
    private float accSkills    = 0f;
    private float accShield    = 0f;
    private float accSpin      = 0f;
    private float accVx        = 0f;
    private float accVy        = 0f;
    private float accHitsTaken = 0f;
    private float accProj      = 0f;
    private float accAimAlign  = 0f;
    private float accCenter    = 0f;
    private float prevOppDist  = 0f;

    // Trackers for damage spikes, skill cast detection & visual Dharma Wheel
    private float prevSelfHp       = 100f;
    private float prevOppSkillRaw  = 0.65f;
    private int   ticksSinceHit    = 999;
    private float wheelAngleDeg       = 0f;
    private float targetWheelAngleDeg = 0f;
    private float fallbackOrbitPhase  = 0f;

    // Fast Zero-GC Xorshift32 RNG for subtle exploration noise
    private int rngState = 0x1337C0DE;

    // Pre-allocated Forward Pass Scratch Buffers (Zero-GC)
    private final float[] obsBuf      = new float[OBS_DIM];
    private final float[] inBuf       = new float[INPUT_DIM];
    private final float[] h1Buf       = new float[HIDDEN_DIM];
    private final float[] gammaPreBuf = new float[HIDDEN_DIM];
    private final float[] betaPreBuf  = new float[HIDDEN_DIM];
    private final float[] h1mBuf      = new float[HIDDEN_DIM];
    private final float[] h2Buf       = new float[HIDDEN_DIM];
    private final float[] outBuf      = new float[ACT_DIM];

    // Pre-allocated Zero-GC On-Device RL Trajectory Buffer (MAX_TRAJ = 512 steps)
    private final float[] trajH1     = new float[MAX_TRAJ * HIDDEN_DIM];
    private final float[] trajH2     = new float[MAX_TRAJ * HIDDEN_DIM];
    private final float[] trajZ      = new float[MAX_TRAJ * ADAPT_DIM];
    private final float[] trajFgPre  = new float[MAX_TRAJ * HIDDEN_DIM];
    private final float[] trajFbPre  = new float[MAX_TRAJ * HIDDEN_DIM];
    private final float[] trajOut    = new float[MAX_TRAJ * ACT_DIM];
    private final float[] trajRawJx  = new float[MAX_TRAJ];
    private final float[] trajRawJy  = new float[MAX_TRAJ];
    private final float[] trajActJx  = new float[MAX_TRAJ];
    private final float[] trajActJy  = new float[MAX_TRAJ];
    private final byte[]  trajActRel = new byte[MAX_TRAJ];
    private final float[] trajRew    = new float[MAX_TRAJ];
    private final float[] trajRet    = new float[MAX_TRAJ];
    private int trajLen = 0;
    private float lastStepSelfHp = 100f;
    private float lastStepOppHp  = 100f;

    public MahoragaBrain() {
        resetMatch(false);
    }

    // =========================================================================
    // MODEL INITIALIZATION & PERSISTENCE (m4hor4g4_local.bin <-> assets)
    // =========================================================================

    /**
     * Initializes Mahoraga model weights.
     * Checks ctx.getFilesDir()/m4hor4g4_local.bin first: if valid and its train_steps >=
     * the bundled asset's train_steps, loads the locally evolved weights; otherwise loads
     * assets/overdrive/ai/m4hor4g4.bin.
     */
    public static synchronized boolean init(Context ctx) {
        if (ctx != null) {
            sAppCtx = ctx.getApplicationContext();
        }
        if (sModelLoaded) return true;
        if (sAppCtx == null) return false;

        byte[] assetBytes = readAssetBytes(sAppCtx);
        int baseTrainSteps = parseHeaderTrainSteps(assetBytes);

        // 1. Always load bundled base asset first so immutable Anti-Lobotomy anchors (sBase*) stay pinned!
        boolean baseLoaded = (assetBytes != null && loadFromBytes(assetBytes, true));

        // 2. Overlay locally evolved weights if valid & at least as new as base asset (preserving sBase*!)
        File localFile = new File(sAppCtx.getFilesDir(), LOCAL_FILE_NAME);
        if (localFile.exists() && localFile.isFile() && localFile.length() >= 14576L) {
            byte[] localBytes = readFileBytes(localFile);
            int localTrainSteps = parseHeaderTrainSteps(localBytes);
            if (localBytes != null && localTrainSteps >= 0
                    && (baseTrainSteps < 0 || localTrainSteps >= baseTrainSteps)) {
                if (loadFromBytes(localBytes, !baseLoaded)) {
                    if (sLocalGen <= 0) {
                        sLocalGen = 1;
                    }
                    return true;
                }
            }
        }

        if (baseLoaded) {
            sLocalGen = 0;
            return true;
        }

        sModelLoaded = false;
        return false;
    }

    /**
     * Loads MHRG v1 binary weights from any InputStream (useful for APK assets and offline tests).
     */
    public static synchronized boolean loadFromStream(InputStream is) {
        if (is == null) return false;
        try {
            byte[] raw = readAllBytes(is);
            return loadFromBytes(raw, true);
        } catch (Throwable ignored) {
            sModelLoaded = false;
            return false;
        }
    }

    private static synchronized boolean loadFromBytes(byte[] raw, boolean updateBaseAnchors) {
        if (raw == null || raw.length < 14576) {
            sModelLoaded = false;
            return false;
        }
        try {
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

            // Optional 8-byte LGEN trailer for local on-device generation counter
            int loadedGen = 0;
            if (br.remaining() >= 8) {
                int tMagic = br.readI32();
                int tGen   = br.readI32();
                if (tMagic == LGEN_MAGIC && tGen >= 0) {
                    loadedGen = tGen;
                }
            }

            if (updateBaseAnchors) {
                System.arraycopy(sW3,  0, sBaseW3,  0, sW3.length);
                System.arraycopy(sB3,  0, sBaseB3,  0, sB3.length);
                System.arraycopy(sWfg, 0, sBaseWfg, 0, sWfg.length);
                System.arraycopy(sBfg, 0, sBaseBfg, 0, sBfg.length);
                System.arraycopy(sWfb, 0, sBaseWfb, 0, sWfb.length);
                System.arraycopy(sBfb, 0, sBaseBfb, 0, sBfb.length);
            }
            sTrainSteps = trainSteps;
            sEloRating  = eloRating;
            sLocalGen   = loadedGen;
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
    public static int getLocalGen()       { return sLocalGen; }

    /**
     * Deletes locally evolved weights and reloads the base bundled m4hor4g4.bin asset.
     */
    public static synchronized void resetLocalTraining() {
        sLocalGen = 0;
        if (sAppCtx != null) {
            try {
                File localFile = new File(sAppCtx.getFilesDir(), LOCAL_FILE_NAME);
                if (localFile.exists()) {
                    localFile.delete();
                }
            } catch (Throwable ignored) {}
            sModelLoaded = false;
            init(sAppCtx);
        }
    }

    // =========================================================================
    // MATCH & ROUND LIFECYCLE
    // =========================================================================

    /**
     * Resets ring buffers, trajectory buffer, and round timers.
     * Pass keepAdapt=true between rounds of the same match so Mahoraga retains
     * z_opp and z_adapt (exact sim_overdrive.c sim_reset keep_adapt parity).
     */
    public void resetMatch(boolean keepAdapt) {
        ringHead = 0;
        ringPrimed = false;
        simTickAcc = 0f;
        subtickIdx = 0;
        curActJx = 0f;
        curActJy = 0f;
        curActRelease = false;
        prevActJx = 0f;
        prevActJy = 0f;
        prevSelfHp = 100f;
        prevOppSkillRaw = 0.65f;
        ticksSinceHit = 999;
        fallbackOrbitPhase = 0f;
        trajLen = 0;
        lastStepSelfHp = 100f;
        lastStepOppHp = 100f;

        // Mix instance seed slightly so multiple Mahoraga instances diverge naturally
        rngState ^= (System.identityHashCode(this) * 0x9E3779B9);
        if (rngState == 0) rngState = 0x1337C0DE;

        for (int i = 0; i < RING_SIZE; i++) {
            dOppValid[i] = false;
            dPrCount[i] = 0;
        }

        // Window accumulators always reset on round start
        winTicks = 0;
        accClosing = accDist = accAir = accHigh = 0f;
        accLedge = accSkills = accShield = accSpin = 0f;
        accVx = accVy = accHitsTaken = accProj = 0f;
        accAimAlign = accCenter = 0f;
        prevOppDist = 0f;

        if (!keepAdapt) {
            for (int i = 0; i < ADAPT_DIM; i++) {
                zOpp[i] = 0f;
                zAdapt[i] = 0f;
            }
            adaptCharge = 0f;
            adaptCd = 0f;
            wheelTurns = 0;
            wheelAngleDeg = 0f;
            targetWheelAngleDeg = 0f;
        } else {
            adaptCharge = 0f;
            adaptCd = Math.min(adaptCd, 1.0f);
        }
    }

    public float getWheelAngleDeg() { return wheelAngleDeg; }
    public int   getAdaptCount()    { return wheelTurns; }
    public float getAdaptCharge()   { return adaptCharge; }

    // =========================================================================
    // MAIN HOT-LOOP STEP (ZERO GC ALLOCATION!)
    // =========================================================================

    /**
     * Advances Mahoraga AI by dt seconds (supports 60Hz or 120Hz GameWorld fixed step).
     * Writes ONLY fair joystick inputs (me.inX, me.inY, me.inActive, and me.lastDirX/Y on
     * outer-rim release — exact parity with sim_overdrive.c apply_agent_action).
     *
     * @return true if the Dharma Wheel turned (+45 deg) on this step (trigger KLANG SFX + VFX!)
     */
    public boolean step(GameWorld world, Fighter me, Fighter enemy, float dt,
                        boolean[] prActive, int[] prType, int[] prTeam,
                        float[] prX, float[] prY, float[] prVx, float[] prVy, float[] prRadius) {
        if (world == null || me == null || !me.active || !me.alive) {
            return false;
        }

        // Smooth visual Dharma Wheel rotation every frame
        float wheelDiff = targetWheelAngleDeg - wheelAngleDeg;
        if (Math.abs(wheelDiff) > 0.05f) {
            wheelAngleDeg += wheelDiff * Math.min(1f, dt * 11f);
        } else {
            wheelAngleDeg = targetWheelAngleDeg;
        }

        boolean wheelTurnedThisStep = false;
        simTickAcc += dt;

        // Run observation delay buffer, 30-tick adaptation, and 20Hz policy on 60Hz internal clock
        while (simTickAcc >= SIM_TICK_DT) {
            simTickAcc -= SIM_TICK_DT;

            // 1. Capture current world snapshot into 4-tick (66.7ms) delay ring buffer
            pushDelaySnapshot(me, enemy, prActive, prType, prTeam, prX, prY, prVx, prVy);

            // 2. Read 66.7ms-delayed opponent & projectile state
            int dIdx = (ringHead - DELAY_TICKS) & RING_MASK;

            // 3. Update Slow-Loop EMA Opponent Playstyle Encoder & Dharma Wheel Latch
            if (updateAdaptation(me, dIdx, SIM_TICK_DT)) {
                wheelTurnedThisStep = true;
            }

            // 4. 20 Hz AI Decision Rate (every 3 ticks @ 60Hz, subtickIdx cycles 0 -> 1 -> 2)
            if (subtickIdx == 0) {
                buildObservation(world, me, enemy, dIdx);

                // Close previous step's dense reward before recording the new decision
                float curSelfHp = scaleHp100(me);
                float curOppHp  = (enemy != null && enemy.active && enemy.alive) ? scaleHp100(enemy) : 0f;
                if (trajLen > 0) {
                    float dealt = Math.max(0f, lastStepOppHp - curOppHp);
                    float taken = Math.max(0f, lastStepSelfHp - curSelfHp);
                    trajRew[trajLen - 1] += (dealt - taken) * 0.015f + 0.001f;
                }
                lastStepSelfHp = curSelfHp;
                lastStepOppHp  = curOppHp;

                if (sModelLoaded) {
                    runActorForwardPass();
                    // Subtle exploration noise enables real on-device policy gradient learning
                    float rawJx = outBuf[0] + nextGaussian() * EXPLORE_STD;
                    float rawJy = outBuf[1] + nextGaussian() * EXPLORE_STD;
                    float jx = tanhFast(rawJx);
                    float jy = tanhFast(rawJy);
                    float relProb = sigmoidFast(outBuf[2]);
                    boolean rel;
                    if (relProb > 0.92f) {
                        rel = true;
                    } else if (relProb < 0.08f) {
                        rel = false;
                    } else {
                        rel = (nextRand01() < relProb);
                    }
                    curActJx = jx;
                    curActJy = jy;
                    curActRelease = rel;

                    // Record transition into pre-allocated Zero-GC trajectory buffer
                    if (trajLen < MAX_TRAJ) {
                        int t = trajLen;
                        System.arraycopy(h1Buf,       0, trajH1,    t * HIDDEN_DIM, HIDDEN_DIM);
                        System.arraycopy(h2Buf,       0, trajH2,    t * HIDDEN_DIM, HIDDEN_DIM);
                        System.arraycopy(zAdapt,      0, trajZ,     t * ADAPT_DIM,  ADAPT_DIM);
                        System.arraycopy(gammaPreBuf, 0, trajFgPre, t * HIDDEN_DIM, HIDDEN_DIM);
                        System.arraycopy(betaPreBuf,  0, trajFbPre, t * HIDDEN_DIM, HIDDEN_DIM);
                        System.arraycopy(outBuf,      0, trajOut,   t * ACT_DIM,    ACT_DIM);
                        trajRawJx[t]  = rawJx;
                        trajRawJy[t]  = rawJy;
                        trajActJx[t]  = jx;
                        trajActJy[t]  = jy;
                        trajActRel[t] = rel ? (byte) 1 : (byte) 0;
                        trajRew[t]    = 0f;
                        trajLen = t + 1;
                    }
                } else {
                    runFairFallbackPolicy(world, me, dIdx);
                }
            }

            // 5. Apply exact 3-subtick outer-rim flick-and-release action (sim_overdrive.c parity)
            applyAction(me, curActJx, curActJy, curActRelease, subtickIdx);

            subtickIdx++;
            if (subtickIdx >= FRAME_SKIP) {
                subtickIdx = 0;
            }
        }

        return wheelTurnedThisStep;
    }

    // =========================================================================
    // REAL ON-DEVICE LOCAL RL TRAINING (<2ms, ZERO-GC, PERSISTENT)
    // =========================================================================

    /**
     * Runs 1 conservative Advantage Policy Gradient (REINFORCE) step on the output head
     * (W3, b3) and FiLM adapter (W_fg, b_fg, W_fb, b_fb) in-place using the round's
     * trajectory, then persists updated INT8 weights to m4hor4g4_local.bin.
     *
     * @param won    true if Mahoraga's team won the round
     * @param selfKo true if Mahoraga fell into hazard/pit without recent enemy hit
     * @return updated localGen (> 0 if weights were updated & saved), or 0 if skipped
     */
    public int onRoundEnd(boolean won, boolean selfKo) {
        if (!sModelLoaded || trajLen < 6) {
            trajLen = 0;
            return 0;
        }

        boolean effectiveSelfKo = (!won) && (selfKo || ticksSinceHit > 150);
        float terminalRew = won ? 1.0f : (effectiveSelfKo ? -1.4f : -1.0f);
        int T = trajLen;
        trajRew[T - 1] += terminalRew;

        // 1. Compute discounted returns G_t (gamma = 0.985)
        float running = 0f;
        for (int t = T - 1; t >= 0; t--) {
            running = trajRew[t] + GAMMA * running;
            trajRet[t] = running;
        }

        // 2. Normalize advantages A_t = (G_t - mean) / (std + 1e-5)
        float mean = 0f;
        for (int t = 0; t < T; t++) mean += trajRet[t];
        mean /= T;

        float var = 0f;
        for (int t = 0; t < T; t++) {
            float d = trajRet[t] - mean;
            var += d * d;
        }
        var /= T;
        float invStd = 1.0f / ((float) Math.sqrt(var) + 1e-5f);

        for (int t = 0; t < T; t++) {
            float adv = (trajRet[t] - mean) * invStd;
            trajRet[t] = clamp(adv, -2.5f, 2.5f);
        }

        float lr = won ? LR_WIN : LR_LOSS;
        float invVarAct = 1.0f / (EXPLORE_STD * EXPLORE_STD);
        float invT = 1.0f / (float) T;

        int newGen;
        synchronized (MahoragaBrain.class) {
            // Zero static gradient accumulators (Zero-GC)
            zeroArray(sGradW3);
            zeroArray(sGradB3);
            zeroArray(sGradWfg);
            zeroArray(sGradBfg);
            zeroArray(sGradWfb);
            zeroArray(sGradBfb);

            // 3. Accumulate Policy Gradients for Head (W3, b3) & FiLM Adapter (W_fg, b_fg, W_fb, b_fb)
            for (int t = 0; t < T; t++) {
                float adv = trajRet[t];
                int outOff = t * ACT_DIM;
                int hOff   = t * HIDDEN_DIM;
                int zOff   = t * ADAPT_DIM;

                // Score function d(log pi)/d(out) * A_t (clamped for numerical safety)
                float dOut0 = clamp((trajRawJx[t] - trajOut[outOff])     * invVarAct, -8f, 8f) * adv;
                float dOut1 = clamp((trajRawJy[t] - trajOut[outOff + 1]) * invVarAct, -8f, 8f) * adv;
                float relProb = sigmoidFast(trajOut[outOff + 2]);
                float dOut2 = ((trajActRel[t] != 0 ? 1.0f : 0.0f) - relProb) * adv;

                // Head bias gradients
                sGradB3[0] += dOut0;
                sGradB3[1] += dOut1;
                sGradB3[2] += dOut2;

                // Head weight gradients & backprop into h2
                for (int j = 0; j < HIDDEN_DIM; j++) {
                    float h2j = trajH2[hOff + j];
                    sGradW3[j]                  += dOut0 * h2j;
                    sGradW3[HIDDEN_DIM + j]     += dOut1 * h2j;
                    sGradW3[HIDDEN_DIM * 2 + j] += dOut2 * h2j;

                    sGradH2[j] = dOut0 * sW3[j]
                               + dOut1 * sW3[HIDDEN_DIM + j]
                               + dOut2 * sW3[HIDDEN_DIM * 2 + j];
                }

                // Backprop dH2 -> dH1m through W2^T (damped 0.5x for SiLU/LN stability)
                for (int k = 0; k < HIDDEN_DIM; k++) {
                    sGradH1m[k] = 0f;
                }
                for (int j = 0; j < HIDDEN_DIM; j++) {
                    float gh = sGradH2[j] * 0.5f;
                    if (gh == 0f) continue;
                    int row = j * HIDDEN_DIM;
                    for (int k = 0; k < HIDDEN_DIM; k++) {
                        sGradH1m[k] += gh * sW2[row + k];
                    }
                }

                // FiLM adapter gradients:
                //   gamma_k = 1.0 + 0.5 * tanh(fgPre_k)
                //   beta_k  = 0.5 * tanh(fbPre_k)
                //   h1m_k   = gamma_k * h1_k + beta_k
                for (int k = 0; k < HIDDEN_DIM; k++) {
                    float dH1mk = sGradH1m[k];
                    float thG = tanhFast(trajFgPre[hOff + k]);
                    float thB = tanhFast(trajFbPre[hOff + k]);
                    float dFg = dH1mk * trajH1[hOff + k] * 0.5f * (1.0f - thG * thG);
                    float dFb = dH1mk * 0.5f * (1.0f - thB * thB);

                    sGradBfg[k] += dFg;
                    sGradBfb[k] += dFb;

                    int fRow = k * ADAPT_DIM;
                    for (int m = 0; m < ADAPT_DIM; m++) {
                        float zm = trajZ[zOff + m];
                        sGradWfg[fRow + m] += dFg * zm;
                        sGradWfb[fRow + m] += dFb * zm;
                    }
                }
            }

            // 4. Average, clip gradients (0.5f), and apply in-place ascent to W3, b3, W_fg, b_fg, W_fb, b_fb
            applyClippedAscent(sW3,  sGradW3,  invT, lr);
            applyClippedAscent(sB3,  sGradB3,  invT, lr);
            applyClippedAscent(sWfg, sGradWfg, invT, lr * 0.65f);
            applyClippedAscent(sBfg, sGradBfg, invT, lr * 0.65f);
            applyClippedAscent(sWfb, sGradWfb, invT, lr * 0.65f);
            applyClippedAscent(sBfb, sGradBfb, invT, lr * 0.65f);

            // Anti-Lobotomy: soft L2 pullback & hard ±0.15f trust-region around pretrained base
            anchorTowardBase(sW3,  sBaseW3,  0.03f, MAX_BASE_DRIFT);
            anchorTowardBase(sB3,  sBaseB3,  0.03f, MAX_BASE_DRIFT);
            anchorTowardBase(sWfg, sBaseWfg, 0.03f, MAX_BASE_DRIFT);
            anchorTowardBase(sBfg, sBaseBfg, 0.03f, MAX_BASE_DRIFT);
            anchorTowardBase(sWfb, sBaseWfb, 0.03f, MAX_BASE_DRIFT);
            anchorTowardBase(sBfb, sBaseBfb, 0.03f, MAX_BASE_DRIFT);

            sTrainSteps += T;
            sLocalGen++;
            newGen = sLocalGen;

            // 5. Persist locally evolved INT8 weights to ctx.getFilesDir()/m4hor4g4_local.bin
            saveLocalModelLocked();
        }

        trajLen = 0;
        return newGen;
    }

    // =========================================================================
    // 4-TICK (66.7ms) FAIR DELAY RING BUFFER (sim_overdrive.c push_delay_snapshot)
    // =========================================================================

    private void pushDelaySnapshot(Fighter me, Fighter enemy,
                                   boolean[] prActive, int[] prType, int[] prTeam,
                                   float[] prX, float[] prY, float[] prVx, float[] prVy) {
        ringHead = (ringHead + 1) & RING_MASK;
        int slot = ringHead;

        if (enemy != null && enemy.active && enemy.alive) {
            boolean skillCast = (prevOppSkillRaw >= 0.85f && enemy.skillCharge < 0.25f);
            prevOppSkillRaw = enemy.skillCharge;

            dOppValid[slot]        = true;
            dOppX[slot]            = enemy.x;
            dOppY[slot]            = enemy.y;
            dOppVx[slot]           = enemy.vx;
            dOppVy[slot]           = enemy.vy;
            dOppAimAngle[slot]     = enemy.aimAngle;
            dOppWeaponAngVel[slot] = enemy.weaponAngVel;
            dOppWtipX[slot]        = enemy.nx[Fighter.N_WTIP];
            dOppWtipY[slot]        = enemy.ny[Fighter.N_WTIP];
            dOppHp[slot]           = scaleHp100(enemy);
            dOppSkillCharge[slot]  = enemy.skillCharge;
            dOppOnGround[slot]     = enemy.onGround;
            dOppAirJumpsLeft[slot] = enemy.airJumpsLeft;
            dOppShieldActive[slot] = enemy.shieldActive;
            dOppParryTimer[slot]   = enemy.parryTimer;
            dOppFreezeTimer[slot]  = enemy.freezeTimer;
            dOppStunTimer[slot]    = enemy.stunTimer;
            dOppTimeSlow[slot]     = enemy.timeSlowTimer;
            dOppSkillCast[slot]    = skillCast;
            dOppWpnId[slot]        = enemy.weaponId;
        } else {
            dOppValid[slot] = false;
        }

        // Capture up to 8 active projectiles (exact sim_overdrive.c push_delay_snapshot)
        int n = 0;
        int base = slot * MAX_DELAY_PROJ;
        if (prActive != null) {
            int len = prActive.length;
            for (int i = 0; i < len && n < MAX_DELAY_PROJ; i++) {
                if (prActive[i]) {
                    int idx = base + n;
                    int t = prType[i];
                    dPrType[idx]    = t;
                    dPrHostile[idx] = (prTeam[i] != me.teamId
                            || t == GameWorld.PR_BLACKHOLE
                            || t == GameWorld.PR_BANANA);
                    dPrX[idx]       = prX[i];
                    dPrY[idx]       = prY[i];
                    dPrVx[idx]      = prVx[i];
                    dPrVy[idx]      = prVy[i];
                    n++;
                }
            }
        }
        dPrCount[slot] = n;

        // Prime entire ring on tick 0 so initial delayed read has valid spawn state
        if (!ringPrimed) {
            ringPrimed = true;
            for (int k = 0; k < RING_SIZE; k++) {
                if (k != slot) {
                    copyDelaySlot(slot, k);
                }
            }
        }
    }

    private void copyDelaySlot(int src, int dst) {
        dOppValid[dst]        = dOppValid[src];
        dOppX[dst]            = dOppX[src];
        dOppY[dst]            = dOppY[src];
        dOppVx[dst]           = dOppVx[src];
        dOppVy[dst]           = dOppVy[src];
        dOppAimAngle[dst]     = dOppAimAngle[src];
        dOppWeaponAngVel[dst] = dOppWeaponAngVel[src];
        dOppWtipX[dst]        = dOppWtipX[src];
        dOppWtipY[dst]        = dOppWtipY[src];
        dOppHp[dst]           = dOppHp[src];
        dOppSkillCharge[dst]  = dOppSkillCharge[src];
        dOppOnGround[dst]     = dOppOnGround[src];
        dOppAirJumpsLeft[dst] = dOppAirJumpsLeft[src];
        dOppShieldActive[dst] = dOppShieldActive[src];
        dOppParryTimer[dst]   = dOppParryTimer[src];
        dOppFreezeTimer[dst]  = dOppFreezeTimer[src];
        dOppStunTimer[dst]    = dOppStunTimer[src];
        dOppTimeSlow[dst]     = dOppTimeSlow[src];
        dOppSkillCast[dst]    = dOppSkillCast[src];
        dOppWpnId[dst]        = dOppWpnId[src];

        int count = dPrCount[src];
        dPrCount[dst] = count;
        int sBase = src * MAX_DELAY_PROJ;
        int dBase = dst * MAX_DELAY_PROJ;
        for (int p = 0; p < count; p++) {
            dPrType[dBase + p]    = dPrType[sBase + p];
            dPrHostile[dBase + p] = dPrHostile[sBase + p];
            dPrX[dBase + p]       = dPrX[sBase + p];
            dPrY[dBase + p]       = dPrY[sBase + p];
            dPrVx[dBase + p]      = dPrVx[sBase + p];
            dPrVy[dBase + p]      = dPrVy[sBase + p];
        }
    }

    // =========================================================================
    // SLOW-LOOP EMA OPPONENT PLAYSTYLE ENCODER + DHARMA WHEEL LATCH
    // Exact 1-to-1 parity with sim_overdrive.c update_adaptation (lines 1341-1428)
    // =========================================================================

    private boolean updateAdaptation(Fighter ego, int dIdx, float dt) {
        if (adaptCd > 0.0f) {
            adaptCd -= dt;
        }

        // Spike adapt_charge on taking damage (sim_overdrive.c lines 620-624)
        float curSelfHp = scaleHp100(ego);
        float dmgTaken = prevSelfHp - curSelfHp;
        if (dmgTaken > 0.01f) {
            adaptCharge += 0.35f + dmgTaken * 0.015f;
            accHitsTaken += 1.0f;
            ticksSinceHit = 0;
        } else {
            if (ticksSinceHit < 10000) ticksSinceHit++;
        }
        prevSelfHp = curSelfHp;

        if (!dOppValid[dIdx]) return false;

        float oppX = dOppX[dIdx];
        float oppY = dOppY[dIdx];
        float dx = ego.x - oppX;
        float dy = ego.y - oppY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        if (winTicks == 0) prevOppDist = dist;
        float closing = clamp((prevOppDist - dist) * 0.08f, -1.0f, 1.0f);
        prevOppDist = dist;

        accClosing += closing;
        accDist    += dist;
        accAir     += dOppOnGround[dIdx] ? 0.0f : 1.0f;
        accHigh    += (oppY < ego.y - 60.0f) ? 1.0f : 0.0f;
        accLedge   += (Math.abs(oppX - 800.0f) > 420.0f) ? 1.0f : 0.0f;
        accSkills  += dOppSkillCast[dIdx] ? 1.0f : 0.0f;
        accShield  += (dOppShieldActive[dIdx] || dOppParryTimer[dIdx] > 0.0f) ? 1.0f : 0.0f;
        accSpin    += Math.abs(dOppWeaponAngVel[dIdx]);
        accVx      += Math.abs(dOppVx[dIdx]);
        accVy      += Math.abs(dOppVy[dIdx]);
        accCenter  += (Math.abs(oppX - 800.0f) < 250.0f) ? 1.0f : 0.0f;

        float angToEgo = (float) Math.atan2(dy, dx);
        accAimAlign += (float) Math.cos(wrapAngle(angToEgo - dOppAimAngle[dIdx]));

        boolean hasHostileProj = false;
        int pCount = dPrCount[dIdx];
        int pBase = dIdx * MAX_DELAY_PROJ;
        for (int p = 0; p < pCount; p++) {
            if (dPrHostile[pBase + p]) {
                hasHostileProj = true;
                break;
            }
        }
        accProj += hasHostileProj ? 1.0f : 0.0f;
        winTicks++;

        // Slow-loop update every 30 ticks (0.5s @ 60Hz)
        if (winTicks >= 30) {
            float invN = 1.0f / (float) winTicks;
            styleBuf[0]  = clamp(accClosing * invN * 3.0f, -1.0f, 1.0f);
            styleBuf[1]  = clamp((accDist * invN) / 500.0f - 1.0f, -1.0f, 1.0f);
            styleBuf[2]  = clamp(2.0f * (accAir * invN) - 1.0f, -1.0f, 1.0f);
            styleBuf[3]  = clamp(2.0f * (accHigh * invN) - 1.0f, -1.0f, 1.0f);
            styleBuf[4]  = clamp(2.0f * (accLedge * invN) - 1.0f, -1.0f, 1.0f);
            styleBuf[5]  = clamp(accSkills * 0.5f, -1.0f, 1.0f);
            styleBuf[6]  = clamp(2.0f * (accShield * invN) - 1.0f, -1.0f, 1.0f);
            styleBuf[7]  = clamp((accSpin * invN) / 10.0f - 1.0f, -1.0f, 1.0f);
            styleBuf[8]  = clamp((accVx * invN) / 300.0f - 1.0f, -1.0f, 1.0f);
            styleBuf[9]  = clamp((accVy * invN) / 300.0f - 1.0f, -1.0f, 1.0f);
            styleBuf[10] = clamp(accHitsTaken * 0.5f, -1.0f, 1.0f);
            styleBuf[11] = clamp(2.0f * (accProj * invN) - 1.0f, -1.0f, 1.0f);
            styleBuf[12] = clamp(accAimAlign * invN, -1.0f, 1.0f);
            styleBuf[13] = clamp(2.0f * (accCenter * invN) - 1.0f, -1.0f, 1.0f);
            styleBuf[14] = clamp((dOppHp[dIdx] - curSelfHp) / 100.0f, -1.0f, 1.0f);
            styleBuf[15] = clamp((float) wheelTurns / 5.0f, 0.0f, 1.0f);

            for (int k = 0; k < ADAPT_DIM; k++) {
                zOpp[k] = 0.70f * zOpp[k] + 0.30f * styleBuf[k];
            }

            // Passive Dharma Wheel charge
            adaptCharge += 0.18f;

            // Reset window accumulators
            winTicks = 0;
            accClosing = accDist = accAir = accHigh = 0.0f;
            accLedge = accSkills = accShield = accSpin = 0.0f;
            accVx = accVy = accHitsTaken = accProj = 0.0f;
            accAimAlign = accCenter = 0.0f;
        }

        // Dharma Wheel Latch Trigger
        if (adaptCharge >= 1.0f && adaptCd <= 0.0f) {
            for (int k = 0; k < ADAPT_DIM; k++) {
                zAdapt[k] = 0.75f * zOpp[k] + 0.25f * zAdapt[k];
            }
            adaptCharge = 0.0f;
            adaptCd = 1.5f;
            wheelTurns++;
            zAdapt[15] = clamp((float) wheelTurns / 5.0f, 0.0f, 1.0f);
            targetWheelAngleDeg += 45.0f;
            return true;
        }

        return false;
    }

    // =========================================================================
    // 100% EXACT OBSERVATION BUILDER (64 FLOAT, 1-to-1 with sim_get_obs)
    // =========================================================================

    private void buildObservation(GameWorld world, Fighter ego, Fighter enemy, int dIdx) {
        final float[] o = obsBuf;

        // --- [0..15] Ego State (immediate) ---
        o[0]  = clamp((ego.x - 800.0f) / 800.0f, -1.0f, 1.0f);
        o[1]  = clamp((ego.y - 450.0f) / 450.0f, -1.0f, 1.0f);
        o[2]  = clamp(ego.vx / 900.0f, -1.0f, 1.0f);
        o[3]  = clamp(ego.vy / 900.0f, -1.0f, 1.0f);
        o[4]  = (float) Math.cos(ego.aimAngle);
        o[5]  = (float) Math.sin(ego.aimAngle);
        o[6]  = clamp(ego.weaponAngVel / 20.0f, -1.0f, 1.0f);
        o[7]  = clamp(scaleHp100(ego) / 100.0f, 0.0f, 1.0f);
        o[8]  = clamp(ego.skillCharge, 0.0f, 1.0f);
        o[9]  = clamp(ego.shieldEnergy, 0.0f, 1.0f);
        o[10] = ego.onGround ? 1.0f : -1.0f;
        o[11] = (ego.airJumpsLeft > 0) ? 1.0f : -1.0f;
        o[12] = (ego.parryTimer > 0.0f) ? 1.0f : (ego.shieldActive ? 0.5f : 0.0f);
        o[13] = clamp((ego.freezeTimer + ego.stunTimer + ego.timeSlowTimer) * 0.5f
                + (ego.slipTimer > 0.0f ? 0.25f : 0.0f), 0.0f, 1.0f);
        o[14] = clamp(prevActJx, -1.0f, 1.0f);
        o[15] = clamp(prevActJy, -1.0f, 1.0f);

        // --- [16..31] Delayed Opponent State (4 ticks = 66.7ms delay) ---
        boolean oppValid = dOppValid[dIdx];
        float oppX = oppValid ? dOppX[dIdx] : ego.x;
        float oppY = oppValid ? dOppY[dIdx] : ego.y;

        if (oppValid) {
            float rdx = oppX - ego.x;
            float rdy = oppY - ego.y;
            float dist = (float) Math.sqrt(rdx * rdx + rdy * rdy);
            o[16] = clamp(rdx / 800.0f, -1.0f, 1.0f);
            o[17] = clamp(rdy / 450.0f, -1.0f, 1.0f);
            o[18] = clamp(dist / 1000.0f, 0.0f, 1.0f);
            o[19] = clamp(dOppVx[dIdx] / 900.0f, -1.0f, 1.0f);
            o[20] = clamp(dOppVy[dIdx] / 900.0f, -1.0f, 1.0f);
            o[21] = (float) Math.cos(dOppAimAngle[dIdx]);
            o[22] = (float) Math.sin(dOppAimAngle[dIdx]);
            o[23] = clamp(dOppWeaponAngVel[dIdx] / 20.0f, -1.0f, 1.0f);
            o[24] = clamp((dOppWtipX[dIdx] - ego.x) / 400.0f, -1.0f, 1.0f);
            o[25] = clamp((dOppWtipY[dIdx] - ego.y) / 400.0f, -1.0f, 1.0f);
            o[26] = clamp(dOppHp[dIdx] / 100.0f, 0.0f, 1.0f);
            o[27] = clamp(dOppSkillCharge[dIdx], 0.0f, 1.0f);
            o[28] = dOppOnGround[dIdx] ? 1.0f : -1.0f;
            o[29] = (dOppAirJumpsLeft[dIdx] > 0) ? 1.0f : -1.0f;
            o[30] = (dOppParryTimer[dIdx] > 0.0f) ? 1.0f : (dOppShieldActive[dIdx] ? 0.5f : 0.0f);
            o[31] = clamp((dOppFreezeTimer[dIdx] + dOppStunTimer[dIdx] + dOppTimeSlow[dIdx]) * 0.5f, 0.0f, 1.0f);
        } else {
            for (int i = 16; i <= 31; i++) o[i] = 0.0f;
        }

        // --- [32..45] Terrain / Pit / Edge / Platforms / Hazards / Physics ---
        // Exact 1-to-1 parity with sim_overdrive.c lines 1580-1663
        ArenaDef ar = world.arena;
        boolean groundBelow = false;
        float dyBelow = world.hazardY - (ego.y + 44.0f);
        float distLeft = -400.0f;
        float distRight = -400.0f;
        float surfaceCue = 0.0f;

        float nearSafeD = 9999.0f, nearSafeCx = 800.0f, nearSafeY = 600.0f;
        float aboveD = 9999.0f, aboveCx = ego.x, aboveY = ego.y - 400.0f;
        boolean hasAbove = false;
        boolean oppHasGround = false;

        if (ar != null && ar.platforms != null) {
            ArenaDef.Platform[] plats = ar.platforms;
            for (int i = 0; i < plats.length; i++) {
                ArenaDef.Platform pl = plats[i];
                if (pl.broken || pl.type == ArenaDef.PLAT_WALL) continue;

                // Ground directly below ego
                if (ego.x >= pl.x - 18.0f && ego.x <= pl.x + pl.w + 18.0f && pl.y >= ego.y + 20.0f) {
                    float dy = pl.y - (ego.y + 44.0f);
                    if (!groundBelow || dy < dyBelow) {
                        groundBelow = true;
                        dyBelow = dy;
                        distLeft  = ego.x - pl.x;
                        distRight = (pl.x + pl.w) - ego.x;
                        if (pl.type == ArenaDef.PLAT_ICE)           surfaceCue = -1.0f;
                        else if (pl.type == ArenaDef.PLAT_BOUNCE)   surfaceCue =  1.0f;
                        else if (pl.type == ArenaDef.PLAT_CONVEYOR) surfaceCue =  0.5f * world.conveyorDir;
                        else if (pl.type == ArenaDef.PLAT_GLASS)    surfaceCue = (pl.crackTimer > 0.0f) ? -0.8f : -0.4f;
                        else                                        surfaceCue =  0.0f;
                    }
                }

                // Nearest safe platform
                float pcx = pl.x + pl.w * 0.5f;
                float pdx = pcx - ego.x;
                float pdy = pl.y - ego.y;
                float d = (float) Math.sqrt(pdx * pdx + pdy * pdy);
                if (d < nearSafeD) {
                    nearSafeD = d;
                    nearSafeCx = pcx;
                    nearSafeY = pl.y;
                }

                // Platform above ego
                if (pl.y < ego.y - 30.0f) {
                    if (d < aboveD) {
                        aboveD = d;
                        aboveCx = pcx;
                        aboveY = pl.y;
                        hasAbove = true;
                    }
                }

                // Ground below delayed opponent
                if (oppValid && oppX >= pl.x - 18.0f && oppX <= pl.x + pl.w + 18.0f && pl.y >= oppY + 20.0f) {
                    oppHasGround = true;
                }
            }
        }

        if (ego.slipTimer > 0.0f && surfaceCue == 0.0f) {
            surfaceCue = -0.8f;
        }

        float hazDx = 0.0f, hazDy = 0.0f;
        if (ar != null && ar.saws != null && ar.saws.length > 0) {
            float bestSd = 9999.0f;
            ArenaDef.Saw[] saws = ar.saws;
            for (int i = 0; i < saws.length; i++) {
                float sdx = saws[i].x - ego.x;
                float sdy = saws[i].y - ego.y;
                float sd = (float) Math.sqrt(sdx * sdx + sdy * sdy);
                if (sd < bestSd) {
                    bestSd = sd;
                    hazDx = sdx;
                    hazDy = sdy;
                }
            }
        } else if (ar != null && ar.hasPortals) {
            float dax = ar.portalAx - ego.x, day = ar.portalAy - ego.y;
            float dbx = ar.portalBx - ego.x, dby = ar.portalBy - ego.y;
            float da = (float) Math.sqrt(dax * dax + day * day);
            float db = (float) Math.sqrt(dbx * dbx + dby * dby);
            if (da <= db) {
                hazDx = dax; hazDy = day;
            } else {
                hazDx = dbx; hazDy = dby;
            }
        }

        o[32] = groundBelow ? 1.0f : -1.0f;
        o[33] = clamp(dyBelow / 400.0f, -1.0f, 1.0f);
        o[34] = clamp(distLeft / 400.0f, -1.0f, 1.0f);
        o[35] = clamp(distRight / 400.0f, -1.0f, 1.0f);
        o[36] = clamp((nearSafeCx - ego.x) / 600.0f, -1.0f, 1.0f);
        o[37] = clamp((nearSafeY - ego.y) / 400.0f, -1.0f, 1.0f);
        o[38] = hasAbove ? clamp((aboveCx - ego.x) / 600.0f, -1.0f, 1.0f) : 0.0f;
        o[39] = hasAbove ? clamp((aboveY - ego.y) / 400.0f, -1.0f, 1.0f) : 1.0f;
        o[40] = clamp((world.hazardY - (ego.y + 44.0f)) / 500.0f, -1.0f, 1.0f);
        o[41] = clamp(hazDx / 600.0f, -1.0f, 1.0f);
        o[42] = clamp(hazDy / 400.0f, -1.0f, 1.0f);
        o[43] = clamp((ar != null) ? ar.gravityMul : 1.0f, 0.0f, 1.0f);
        o[44] = clamp(surfaceCue, -1.0f, 1.0f);
        o[45] = oppHasGround ? -1.0f : 1.0f;

        // --- [46..55] Top-2 Delayed Projectiles (sim_overdrive.c lines 1666-1699) ---
        int bestIdx0 = -1, bestIdx1 = -1;
        float bestDist0 = 99999.0f, bestDist1 = 99999.0f;
        int pCount = dPrCount[dIdx];
        int pBase = dIdx * MAX_DELAY_PROJ;

        for (int i = 0; i < pCount; i++) {
            int idx = pBase + i;
            float pdx = dPrX[idx] - ego.x;
            float pdy = dPrY[idx] - ego.y;
            float pd = (float) Math.sqrt(pdx * pdx + pdy * pdy);
            float score = dPrHostile[idx] ? pd : (pd + 400.0f);
            if (score < bestDist0) {
                bestDist1 = bestDist0; bestIdx1 = bestIdx0;
                bestDist0 = score;     bestIdx0 = i;
            } else if (score < bestDist1) {
                bestDist1 = score;     bestIdx1 = i;
            }
        }

        for (int k = 0; k < 2; k++) {
            int outBase = 46 + k * 5;
            int pi = (k == 0) ? bestIdx0 : bestIdx1;
            if (pi >= 0) {
                int idx = pBase + pi;
                boolean hostile = dPrHostile[idx];
                o[outBase + 0] = clamp((dPrX[idx] - ego.x) / 600.0f, -1.0f, 1.0f);
                o[outBase + 1] = clamp((dPrY[idx] - ego.y) / 400.0f, -1.0f, 1.0f);
                if (dPrType[idx] == GameWorld.PR_BEAM) {
                    o[outBase + 2] = clamp(dPrVx[idx], -1.0f, 1.0f);
                    o[outBase + 3] = clamp(dPrVy[idx], -1.0f, 1.0f);
                } else {
                    o[outBase + 2] = clamp(dPrVx[idx] / 900.0f, -1.0f, 1.0f);
                    o[outBase + 3] = clamp(dPrVy[idx] / 900.0f, -1.0f, 1.0f);
                }
                o[outBase + 4] = clamp((hostile ? 1.0f : -1.0f) * (0.2f + 0.1f * (float) dPrType[idx]), -1.0f, 1.0f);
            } else {
                o[outBase + 0] = 0.0f;
                o[outBase + 1] = 0.0f;
                o[outBase + 2] = 0.0f;
                o[outBase + 3] = 0.0f;
                o[outBase + 4] = 0.0f;
            }
        }

        // --- [56..63] Weapon Functional Descriptors (Self & Opp) ---
        int swId = clampWeaponId(ego.weaponId);
        int owId = clampWeaponId((enemy != null) ? enemy.weaponId : (oppValid ? dOppWpnId[dIdx] : 0));
        WeaponDef sw = WeaponDef.get(swId);
        WeaponDef ow = WeaponDef.get(owId);

        o[56] = clamp((sw.reach - 70.0f) / 50.0f, 0.0f, 1.0f);
        o[57] = clamp((sw.damage / 30.0f + sw.knockback / 980.0f) * 0.5f, 0.0f, 1.0f);
        o[58] = WPN_RANGED[swId];
        o[59] = WPN_ROLE[swId];

        o[60] = clamp((ow.reach - 70.0f) / 50.0f, 0.0f, 1.0f);
        o[61] = clamp((ow.damage / 30.0f + ow.knockback / 980.0f) * 0.5f, 0.0f, 1.0f);
        o[62] = WPN_RANGED[owId];
        o[63] = WPN_ROLE[owId];
    }

    // =========================================================================
    // EXACT ACTOR FORWARD PASS (mahoraga_contract.h, ZERO-GC)
    // fc1 -> LN -> SiLU -> FiLM(z_adapt) -> fc2 -> LN -> SiLU + residual -> head
    // =========================================================================

    private void runActorForwardPass() {
        // Concat x[80] = obs[64] + z_adapt[16]
        System.arraycopy(obsBuf, 0, inBuf, 0, OBS_DIM);
        System.arraycopy(zAdapt, 0, inBuf, OBS_DIM, ADAPT_DIM);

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
        matVecAdd(sWfg, sBfg, zAdapt, gammaPreBuf, HIDDEN_DIM, ADAPT_DIM);
        matVecAdd(sWfb, sBfb, zAdapt, betaPreBuf, HIDDEN_DIM, ADAPT_DIM);
        for (int i = 0; i < HIDDEN_DIM; i++) {
            float g = 1.0f + 0.5f * tanhFast(gammaPreBuf[i]);
            float b = 0.5f * tanhFast(betaPreBuf[i]);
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

    // =========================================================================
    // EXACT 3-SUBTICK ACTION APPLICATION (sim_overdrive.c apply_agent_action)
    // =========================================================================

    private void applyAction(Fighter f, float rawJx, float rawJy, boolean release, int subtick) {
        float jx = clamp(rawJx, -1.0f, 1.0f);
        float jy = clamp(rawJy, -1.0f, 1.0f);
        float mag = (float) Math.sqrt(jx * jx + jy * jy);
        if (mag > 1.0f) {
            jx /= mag;
            jy /= mag;
            mag = 1.0f;
        }

        prevActJx = jx;
        prevActJy = jy;

        if (release) {
            // 100% fair outer-rim flick-and-release within the 50ms (3-tick) decision window
            if (subtick == 0) {
                if (f.prevInActive && f.peakMag > 0.72f) {
                    if (mag > 0.18f) {
                        f.lastDirX = jx / mag;
                        f.lastDirY = jy / mag;
                    }
                    f.inActive = false;
                    f.inX = 0.0f;
                    f.inY = 0.0f;
                } else {
                    // Prime outer rim on tick 0 so tick 1 can legally release
                    float sx = (mag > 0.18f) ? (jx / mag) : f.facing;
                    float sy = (mag > 0.18f) ? (jy / mag) : 0.0f;
                    f.inActive = true;
                    f.inX = sx * 0.90f;
                    f.inY = sy * 0.90f;
                }
            } else if (subtick == 1) {
                if (f.prevInActive && f.peakMag > 0.72f) {
                    f.inActive = false;
                    f.inX = 0.0f;
                    f.inY = 0.0f;
                } else {
                    f.inActive = (mag > 0.10f);
                    f.inX = jx;
                    f.inY = jy;
                }
            } else {
                f.inActive = (mag > 0.10f);
                f.inX = jx;
                f.inY = jy;
            }
        } else {
            f.inActive = (mag > 0.10f);
            f.inX = jx;
            f.inY = jy;
        }
    }

    // =========================================================================
    // SAFE ZERO-GC FALLBACK CONTROLLER (only if m4hor4g4.bin is missing)
    // =========================================================================

    private void runFairFallbackPolicy(GameWorld world, Fighter me, int dIdx) {
        fallbackOrbitPhase += SIM_TICK_DT * FRAME_SKIP * 8.5f;

        // 1. Edge / Hazard Recovery
        if (me.y > world.hazardY - 195f || me.x < 230f || me.x > ArenaDef.WORLD_W - 230f) {
            float toCenter = (ArenaDef.WORLD_W * 0.5f) - me.x;
            curActJx = clamp(toCenter / 180f, -1f, 1f);
            curActJy = -0.95f;
            curActRelease = (me.y > world.hazardY - 135f && me.skillCharge >= 1.0f);
            return;
        }

        // 2. Projectile Defense (shield pull-down if hostile projectile incoming)
        int pCount = dPrCount[dIdx];
        int pBase = dIdx * MAX_DELAY_PROJ;
        for (int i = 0; i < pCount; i++) {
            int idx = pBase + i;
            if (!dPrHostile[idx]) continue;
            float pdx = dPrX[idx] - me.x;
            float pdy = dPrY[idx] - me.y;
            float pd = (float) Math.sqrt(pdx * pdx + pdy * pdy);
            float approaching = -(pdx * dPrVx[idx] + pdy * dPrVy[idx]);
            if (pd < 190f && approaching > 0f && me.shieldEnergy > 0.30f) {
                curActJx = 0f;
                curActJy = 0.92f;
                curActRelease = false;
                return;
            }
        }

        if (!dOppValid[dIdx]) {
            curActJx = 0f;
            curActJy = 0f;
            curActRelease = false;
            return;
        }

        float dx = dOppX[dIdx] - me.x;
        float dy = dOppY[dIdx] - me.y;
        float dist = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));

        float rushAdapt   = zAdapt[0]; // aggression
        float shieldAdapt = zAdapt[6]; // shield_rate

        if (dist < 160f) {
            if (shieldAdapt > 0.35f && me.onGround) {
                curActJx = dx / dist;
                curActJy = -0.92f;
                curActRelease = false;
            } else {
                float dirSign = (rushAdapt > 0.25f) ? -1f : 1f;
                curActJx = (float) Math.cos(fallbackOrbitPhase * dirSign);
                curActJy = (float) Math.sin(fallbackOrbitPhase * dirSign);
                curActRelease = (me.skillCharge >= 1.0f && dOppParryTimer[dIdx] <= 0f);
            }
        } else {
            curActJx = dx / dist;
            curActJy = (dy < -85f) ? -0.88f : clamp(dy / dist, -0.65f, 0.45f);
            curActRelease = (me.skillCharge >= 1.0f && dist < 440f && dOppParryTimer[dIdx] <= 0f);
        }
    }

    // =========================================================================
    // ZERO-GC MATH & RNG KERNELS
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

    private static void zeroArray(float[] arr) {
        for (int i = 0; i < arr.length; i++) {
            arr[i] = 0f;
        }
    }

    private static void applyClippedAscent(float[] param, float[] grad, float invT, float lr) {
        // Compute global L2 norm of averaged gradient for clean clipping at GRAD_CLIP
        float sumSq = 0f;
        for (int i = 0; i < grad.length; i++) {
            float g = grad[i] * invT;
            if (Float.isNaN(g) || Float.isInfinite(g)) return;
            sumSq += g * g;
        }
        float norm = (float) Math.sqrt(sumSq);
        float scale = (norm > GRAD_CLIP) ? (GRAD_CLIP / norm) : 1.0f;
        float step = lr * invT * scale;

        for (int i = 0; i < param.length; i++) {
            float updated = param[i] + step * grad[i];
            if (!Float.isNaN(updated) && !Float.isInfinite(updated)) {
                param[i] = clamp(updated, -WEIGHT_CLAMP, WEIGHT_CLAMP);
            }
        }
    }

    private static void anchorTowardBase(float[] param, float[] base, float pull, float maxDrift) {
        for (int i = 0; i < param.length; i++) {
            float b = base[i];
            float v = param[i] + (b - param[i]) * pull;
            float lo = b - maxDrift;
            float hi = b + maxDrift;
            if (v < lo) v = lo;
            else if (v > hi) v = hi;
            param[i] = v;
        }
    }

    /**
     * Appends one JSONL round record to app external files dir
     * (/sdcard/Android/data/id.rn11.supremeduelist/files/mahoraga_match_log.jsonl)
     * and Android Logcat (tag MAHORAGA) so match telemetry is always inspectable.
     */
    public static synchronized void logMatchResult(
            int mode, int arenaId, String arenaName, float durationSec,
            String winner, String p1Char, String p1Wpn, int p1Hp, int p1Wins,
            String cpuChar, String cpuWpn, int cpuHp, int cpuWins,
            boolean hasMahoraga, boolean mahoragaWon, boolean selfKo, int wheelTurns, int localGen) {
        String safeArena = (arenaName != null) ? arenaName.replace("\"", "'") : "unknown";
        String safeWin   = (winner != null) ? winner.replace("\"", "'") : "unknown";
        String safeP1C   = (p1Char != null) ? p1Char.replace("\"", "'") : "?";
        String safeP1W   = (p1Wpn != null) ? p1Wpn.replace("\"", "'") : "?";
        String safeCpuC  = (cpuChar != null) ? cpuChar.replace("\"", "'") : "?";
        String safeCpuW  = (cpuWpn != null) ? cpuWpn.replace("\"", "'") : "?";
        String line = "{\"ts\":" + System.currentTimeMillis()
                + ",\"mode\":" + mode
                + ",\"arena_id\":" + arenaId
                + ",\"arena\":\"" + safeArena + "\""
                + ",\"dur_s\":" + String.format(java.util.Locale.US, "%.2f", durationSec)
                + ",\"winner\":\"" + safeWin + "\""
                + ",\"p1\":{\"char\":\"" + safeP1C + "\",\"wpn\":\"" + safeP1W + "\",\"hp\":" + p1Hp + ",\"wins\":" + p1Wins + "}"
                + ",\"cpu\":{\"char\":\"" + safeCpuC + "\",\"wpn\":\"" + safeCpuW + "\",\"hp\":" + cpuHp + ",\"wins\":" + cpuWins + "}"
                + ",\"mhrg\":" + hasMahoraga
                + ",\"mhrg_won\":" + mahoragaWon
                + ",\"self_ko\":" + selfKo
                + ",\"wheel\":" + wheelTurns
                + ",\"steps\":" + sTrainSteps
                + ",\"gen\":" + localGen + "}";
        try {
            Log.i("MAHORAGA", line);
        } catch (Throwable ignored) {}
        if (sAppCtx == null || !hasMahoraga) return;
        final Context ctx = sAppCtx;
        final String logLine = line;
        sIoExec.execute(() -> {
            FileWriter fw = null;
            try {
                File extDir = ctx.getExternalFilesDir(null);
                if (extDir == null) extDir = ctx.getFilesDir();
                if (!extDir.exists()) extDir.mkdirs();
                File logFile = new File(extDir, MATCH_LOG_FILE);
                boolean append = !(logFile.exists() && logFile.length() > 512L * 1024L);
                fw = new FileWriter(logFile, append);
                fw.write(logLine);
                fw.write('\n');
                fw.flush();
            } catch (Throwable ignored) {
            } finally {
                if (fw != null) {
                    try { fw.close(); } catch (Throwable ignored) {}
                }
            }
        });
    }

    private static final java.util.concurrent.ExecutorService sIoExec =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "SD-MahoragaIO");
            t.setDaemon(true);
            return t;
        });

    private float nextRand01() {
        int x = rngState;
        x ^= (x << 13);
        x ^= (x >>> 17);
        x ^= (x << 5);
        if (x == 0) x = 0x1337C0DE;
        rngState = x;
        return (x & 0x7FFFFFFF) / 2147483647.0f;
    }

    /** Fast Zero-GC approximate standard normal via Irwin-Hall (sum of 4 uniforms - 2) * sqrt(3). */
    private float nextGaussian() {
        float u = nextRand01() + nextRand01() + nextRand01() + nextRand01() - 2.0f;
        return u * 1.7320508f;
    }

    private static float scaleHp100(Fighter f) {
        float maxHp = (f.maxHp > 1.0f) ? f.maxHp : 100.0f;
        return (maxHp == 100.0f) ? f.hp : (f.hp * (100.0f / maxHp));
    }

    private static int clampWeaponId(int id) {
        if (id < 0) return 0;
        if (id >= NUM_WEAPONS) return 0;
        return id;
    }

    private static float wrapAngle(float a) {
        while (a > PI_F)  a -= TWO_PI_F;
        while (a < -PI_F) a += TWO_PI_F;
        return a;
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
        if (!Float.isFinite(x)) return 0f;
        if (x < -8f) return -1f;
        if (x > 8f) return 1f;
        return (float) Math.tanh(x);
    }

    private static float clamp(float v, float lo, float hi) {
        if (!Float.isFinite(v)) return 0f;
        return (v < lo) ? lo : ((v > hi) ? hi : v);
    }

    // =========================================================================
    // BINARY LOADER & INT8 SERIALIZER (100% MHRG v1 Compatible, Java 8 / API 26)
    // =========================================================================

    private static void saveLocalModelLocked() {
        if (sAppCtx == null) return;
        try {
            int pos = 0;
            // 24-byte MHRG v1 Header (Little-Endian)
            pos = writeI32(sSaveBuf, pos, MHRG_MAGIC);
            pos = writeU16(sSaveBuf, pos, MHRG_VERSION);
            pos = writeU16(sSaveBuf, pos, OBS_DIM);
            pos = writeU16(sSaveBuf, pos, ADAPT_DIM);
            pos = writeU16(sSaveBuf, pos, HIDDEN_DIM);
            pos = writeU16(sSaveBuf, pos, ACT_DIM);
            pos = writeU16(sSaveBuf, pos, 1); // bit0: int8_quantized = 1
            pos = writeI32(sSaveBuf, pos, sTrainSteps);
            pos = writeI32(sSaveBuf, pos, sEloRating);

            // Exact Layer Storage Order from mahoraga_contract.h
            pos = writeDenseInt8(sSaveBuf, pos, sW1, sB1, HIDDEN_DIM, INPUT_DIM);
            pos = writeLayerNorm(sSaveBuf, pos, sLn1W, sLn1B, HIDDEN_DIM);

            pos = writeDenseInt8(sSaveBuf, pos, sWfg, sBfg, HIDDEN_DIM, ADAPT_DIM);
            pos = writeDenseInt8(sSaveBuf, pos, sWfb, sBfb, HIDDEN_DIM, ADAPT_DIM);

            pos = writeDenseInt8(sSaveBuf, pos, sW2, sB2, HIDDEN_DIM, HIDDEN_DIM);
            pos = writeLayerNorm(sSaveBuf, pos, sLn2W, sLn2B, HIDDEN_DIM);

            pos = writeDenseInt8(sSaveBuf, pos, sW3, sB3, ACT_DIM, HIDDEN_DIM);

            // Optional 8-byte LGEN trailer
            pos = writeI32(sSaveBuf, pos, LGEN_MAGIC);
            pos = writeI32(sSaveBuf, pos, sLocalGen);

            final byte[] snapshot = new byte[pos];
            System.arraycopy(sSaveBuf, 0, snapshot, 0, pos);
            final Context ctx = sAppCtx;
            sIoExec.execute(() -> {
                FileOutputStream fos = null;
                try {
                    File dir = ctx.getFilesDir();
                    File tmp = new File(dir, LOCAL_FILE_NAME + ".tmp");
                    File dst = new File(dir, LOCAL_FILE_NAME);
                    fos = new FileOutputStream(tmp);
                    fos.write(snapshot);
                    fos.flush();
                    fos.close();
                    fos = null;
                    if (!tmp.renameTo(dst)) {
                        fos = new FileOutputStream(dst);
                        fos.write(snapshot);
                        fos.flush();
                        fos.close();
                        fos = null;
                        tmp.delete();
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (fos != null) {
                        try { fos.close(); } catch (Throwable ignored) {}
                    }
                }
            });
        } catch (Throwable ignored) {
            // Never crash gameplay if storage is full or unavailable
        }
    }

    private static int writeDenseInt8(byte[] buf, int pos, float[] w, float[] b, int outDim, int inDim) {
        // 1. Write per-channel scales (absmax / 127.0f)
        int scalesPos = pos;
        pos += outDim * 4;

        // 2. Write quantized INT8 weights row by row
        for (int o = 0; o < outDim; o++) {
            int row = o * inDim;
            float absMax = 0f;
            for (int i = 0; i < inDim; i++) {
                float a = Math.abs(w[row + i]);
                if (a > absMax) absMax = a;
            }
            float scale = (absMax > 1e-8f) ? (absMax / 127.0f) : 1.0f;
            float invScale = 1.0f / scale;
            writeF32(buf, scalesPos + o * 4, scale);

            for (int i = 0; i < inDim; i++) {
                int q = Math.round(w[row + i] * invScale);
                if (q > 127) q = 127;
                else if (q < -127) q = -127;
                buf[pos++] = (byte) q;
            }
        }

        // 3. Pad to 4-byte boundary
        int pad = (4 - ((outDim * inDim) & 3)) & 3;
        for (int p = 0; p < pad; p++) {
            buf[pos++] = 0;
        }

        // 4. Write float32 bias
        for (int o = 0; o < outDim; o++) {
            pos = writeF32(buf, pos, b[o]);
        }
        return pos;
    }

    private static int writeLayerNorm(byte[] buf, int pos, float[] lnW, float[] lnB, int dim) {
        for (int i = 0; i < dim; i++) pos = writeF32(buf, pos, lnW[i]);
        for (int i = 0; i < dim; i++) pos = writeF32(buf, pos, lnB[i]);
        return pos;
    }

    private static int writeU16(byte[] buf, int pos, int v) {
        buf[pos++] = (byte) (v & 0xFF);
        buf[pos++] = (byte) ((v >>> 8) & 0xFF);
        return pos;
    }

    private static int writeI32(byte[] buf, int pos, int v) {
        buf[pos++] = (byte) (v & 0xFF);
        buf[pos++] = (byte) ((v >>> 8) & 0xFF);
        buf[pos++] = (byte) ((v >>> 16) & 0xFF);
        buf[pos++] = (byte) ((v >>> 24) & 0xFF);
        return pos;
    }

    private static int writeF32(byte[] buf, int pos, float v) {
        return writeI32(buf, pos, Float.floatToRawIntBits(v));
    }

    private static int parseHeaderTrainSteps(byte[] raw) {
        if (raw == null || raw.length < 24) return -1;
        BinReader br = new BinReader(raw);
        int magic     = br.readI32();
        int version   = br.readU16();
        int obsDim    = br.readU16();
        int adaptDim  = br.readU16();
        int hiddenDim = br.readU16();
        int actDim    = br.readU16();
        br.readU16(); // flags
        int trainSteps = br.readI32();
        if (magic != MHRG_MAGIC || version != MHRG_VERSION
                || obsDim != OBS_DIM || adaptDim != ADAPT_DIM
                || hiddenDim != HIDDEN_DIM || actDim != ACT_DIM) {
            return -1;
        }
        return trainSteps;
    }

    private static byte[] readAssetBytes(Context ctx) {
        InputStream is = null;
        try {
            AssetManager am = ctx.getAssets();
            is = am.open(ASSET_PATH);
            return readAllBytes(is);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static byte[] readFileBytes(File f) {
        InputStream is = null;
        try {
            is = new FileInputStream(f);
            return readAllBytes(is);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }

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

        int remaining() {
            return data.length - pos;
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
