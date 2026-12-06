package id.rn11.supremeduelist.game;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;

/**
 * 12-Node Active Ragdoll Stickman + 3-Node Verlet Cape/Scarf + 14-point Slash Trail.
 * Supports Energy Shield vs Bend Down, Multi-Color Ability Rotation, and 3-Part Mix & Match.
 */
public final class Fighter {
    // 12 Ragdoll Nodes
    public static final int N_HEAD = 0;
    public static final int N_NECK = 1;
    public static final int N_PELVIS = 2;
    public static final int N_L_ELBOW = 3;
    public static final int N_L_HAND = 4;
    public static final int N_R_ELBOW = 5;
    public static final int N_R_HAND = 6;
    public static final int N_L_KNEE = 7;
    public static final int N_L_FOOT = 8;
    public static final int N_R_KNEE = 9;
    public static final int N_R_FOOT = 10;
    public static final int N_WTIP = 11;
    public static final int NODE_COUNT = 12;

    public static final int TRAIL_LEN = 12;

    public final int slot;       // 0..3 (or 4..11 for survival zombies)
    public int teamId;           // 0..3 (same teamId = allies)
    public boolean active;
    public boolean alive;
    public boolean isCpu;
    public boolean isZombie;
    public int zombieType;       // 0=Zombie, 1=Skeleton, 2=Pumpkin Ghost
    public int aiLevel = 1;      // 0=easy, 1=normal, 2=hard, 3=boss, 4=m4hor4g4

    // Loadout (3-part Mix & Match)
    public int charId;
    public int headId;
    public int bodyId;
    public int capeId;
    public int weaponId;
    public int color;

    // Core Physics Body (Pelvis CoM + Active Ragdoll Nodes)
    public float x, y, vx, vy;
    public float facing = 1f;
    public boolean onGround;
    public float jumpCooldown;
    public int airJumpsLeft = 1;

    // Ragdoll node positions (world space)
    public final float[] nx = new float[NODE_COUNT];
    public final float[] ny = new float[NODE_COUNT];
    public final float[] ox = new float[NODE_COUNT];
    public final float[] oy = new float[NODE_COUNT];

    // 3-node Verlet cape / headband
    public final float[] cx = new float[3];
    public final float[] cy = new float[3];

    // Weapon swing & slash trail
    public float aimAngle = 0f;
    public float prevAimAngle = 0f;
    public float weaponAngVel = 0f;
    public float weaponExtend = 1f;
    public final float[] trailX = new float[TRAIL_LEN];
    public final float[] trailY = new float[TRAIL_LEN];
    public int trailHead = 0;

    // Combat stats
    public float hp = 100f;
    public float maxHp = 100f;
    public float dmgMul = 1f;
    public float cdMul = 1f;
    public float bodyScale = 1f;
    public float weaponScale = 1f;
    public boolean vampiric = false;

    // Classic Supreme States
    public boolean shieldActive = false;
    public float shieldEnergy = 1f;
    public boolean bendingDown = false;
    public float skillCharge = 1f;    // 0..1
    public int abilityIndex = 0;      // Rotates through WeaponDef.abilityColors
    public float parryTimer = 0f;     // Uno Reverse / Soul Parry window
    public float freezeTimer = 0f;
    public float stunTimer = 0f;
    public float ccImmuneTimer = 0f;
    public float slipTimer = 0f;
    public float bleedTimer = 0f;
    public float hitFlash = 0f;
    public float hitCooldown = 0f;
    public float activeStrikeTimer = 0f;
    public float recoilTimer = 0f;
    public float portalCooldown = 0f;
    public float gojoInfinityCd = 0f;
    public float vampireIcd = 0f;
    public float undyingTimer = 0f;
    public boolean undyingUsed = false;
    public float regenTimer = 0f;
    public float hazardTick = 0f;
    public float timeBankVx = 0f, timeBankVy = 0f;
    public float timeSlowTimer = 0f;

    // Input (shared by Human multi-touch & AI)
    public float inX = 0f, inY = 0f;
    public boolean inActive = false;
    public boolean prevInActive = false;
    public float peakMag = 0f;
    public float lastDirX = 1f, lastDirY = 0f;
    public boolean triggerSkillReq = false;

    // AI internal timers
    public float aiThinkTimer = 0f;
    public float aiOrbitPhase = 0f;
    public float aiTargetX = 0f, aiTargetY = 0f;
    public float mahoragaWheelDeg = 0f;
    public float mahoragaAdaptCharge = 0f;
    public int bossPhase = 1;
    public int bossAnimId = -1;
    public int bossAnimFrame = 0;
    public float bossPosture = 0f;
    public float bossMaxPosture = 55f;
    public boolean bossStaggered = false;
    public boolean bossTelegraphActive = false;
    public float bossTelegraphX = 0f;
    public float bossTelegraphY = 0f;
    public String bossStateName = "";

    public int wins = 0;
    public int streak = 0;

    public Fighter(int slot) {
        this.slot = slot;
    }

    public void reset(float sx, float sy, float faceDir, float maxHealth) {
        this.x = sx;
        this.y = sy;
        this.vx = 0f;
        this.vy = 0f;
        this.facing = faceDir;
        this.aimAngle = faceDir >= 0 ? 0f : (float) Math.PI;
        this.prevAimAngle = this.aimAngle;
        this.weaponAngVel = 0f;
        this.weaponExtend = 1f;
        this.maxHp = maxHealth;
        this.hp = maxHealth;
        this.alive = true;
        this.onGround = false;
        this.jumpCooldown = 0f;
        this.airJumpsLeft = 1;
        this.shieldActive = false;
        this.shieldEnergy = 1f;
        this.bendingDown = false;
        this.skillCharge = 0.65f;
        this.abilityIndex = 0;
        this.parryTimer = 0f;
        this.freezeTimer = 0f;
        this.stunTimer = 0f;
        this.ccImmuneTimer = 0f;
        this.slipTimer = 0f;
        this.bleedTimer = 0f;
        this.bossAnimId = -1;
        this.bossAnimFrame = 0;
        this.bossPosture = 0f;
        this.bossStaggered = false;
        this.bossTelegraphActive = false;
        this.hitFlash = 0f;
        this.hitCooldown = 0f;
        this.activeStrikeTimer = 0f;
        this.recoilTimer = 0f;
        this.portalCooldown = 0f;
        this.gojoInfinityCd = 0f;
        this.vampireIcd = 0f;
        this.undyingTimer = 0f;
        this.undyingUsed = false;
        this.regenTimer = 0f;
        this.hazardTick = 0f;
        this.timeBankVx = 0f;
        this.timeBankVy = 0f;
        this.timeSlowTimer = 0f;
        this.inX = 0f;
        this.inY = 0f;
        this.inActive = false;
        this.prevInActive = false;
        this.peakMag = 0f;
        this.triggerSkillReq = false;
        initNodes(sx, sy);
    }

    private void initNodes(float sx, float sy) {
        for (int i = 0; i < NODE_COUNT; i++) {
            nx[i] = sx; ny[i] = sy;
            ox[i] = sx; oy[i] = sy;
        }
        for (int i = 0; i < 3; i++) {
            cx[i] = sx - facing * (12f * (i + 1));
            cy[i] = sy - 20f + i * 14f;
        }
        for (int i = 0; i < TRAIL_LEN; i++) {
            trailX[i] = sx;
            trailY[i] = sy;
        }
    }

    public int currentAbilityColor() {
        WeaponDef w = WeaponDef.get(weaponId);
        return w.abilityColors[abilityIndex % w.abilityColors.length];
    }

    public void advanceAbilityColor() {
        WeaponDef w = WeaponDef.get(weaponId);
        abilityIndex = (abilityIndex + 1) % w.abilityColors.length;
    }

    public void updateRagdollPose(float dt, float timeSec, boolean bootsFight) {
        if (!Float.isFinite(x)) x = 800f;
        if (!Float.isFinite(y)) y = 450f;
        if (!Float.isFinite(vx)) vx = 0f;
        if (!Float.isFinite(vy)) vy = 0f;
        if (!Float.isFinite(aimAngle)) aimAngle = 0f;
        float s = bodyScale;
        float crouch = bendingDown ? 18f * s : 0f;
        float limp = (stunTimer > 0f || !alive) ? 1f : 0f;

        // Pelvis tracks physics body
        nx[N_PELVIS] = x;
        ny[N_PELVIS] = y + crouch * 0.4f;

        // Neck & Head with slight spring lag
        float lean = Math.max(-18f, Math.min(18f, vx * 0.03f));
        float targetNeckX = nx[N_PELVIS] + lean * s;
        float targetNeckY = ny[N_PELVIS] - (36f * s - crouch * 0.7f);
        float targetHeadX = targetNeckX + lean * 0.4f * s;
        float targetHeadY = targetNeckY - 18f * s;

        float follow = limp > 0.5f ? 0.14f : 0.45f;
        nx[N_NECK] += (targetNeckX - nx[N_NECK]) * follow;
        ny[N_NECK] += (targetNeckY - ny[N_NECK]) * follow;
        nx[N_HEAD] += (targetHeadX - nx[N_HEAD]) * follow;
        ny[N_HEAD] += (targetHeadY - ny[N_HEAD]) * follow;

        // Legs (procedural walk cycle or air pose)
        float walk = onGround ? (float) Math.sin(timeSec * 14f + slot) * Math.min(1f, Math.abs(vx) / 220f) : 0.4f;
        float legSpread = 16f * s;
        float lFootTx = nx[N_PELVIS] - legSpread + walk * 22f * s;
        float lFootTy = ny[N_PELVIS] + (42f * s - crouch * 0.4f) - Math.max(0f, walk) * 10f * s;
        float rFootTx = nx[N_PELVIS] + legSpread - walk * 22f * s;
        float rFootTy = ny[N_PELVIS] + (42f * s - crouch * 0.4f) - Math.max(0f, -walk) * 10f * s;

        nx[N_L_FOOT] += (lFootTx - nx[N_L_FOOT]) * 0.35f;
        ny[N_L_FOOT] += (lFootTy - ny[N_L_FOOT]) * 0.35f;
        nx[N_R_FOOT] += (rFootTx - nx[N_R_FOOT]) * 0.35f;
        ny[N_R_FOOT] += (rFootTy - ny[N_R_FOOT]) * 0.35f;

        nx[N_L_KNEE] = (nx[N_PELVIS] + nx[N_L_FOOT]) * 0.5f + facing * 6f * s;
        ny[N_L_KNEE] = (ny[N_PELVIS] + ny[N_L_FOOT]) * 0.5f;
        nx[N_R_KNEE] = (nx[N_PELVIS] + nx[N_R_FOOT]) * 0.5f + facing * 6f * s;
        ny[N_R_KNEE] = (ny[N_PELVIS] + ny[N_R_FOOT]) * 0.5f;

        // Weapon arm smoothly swings toward aimAngle
        float armLen = 34f * s;
        float cosA = (float) Math.cos(aimAngle);
        float sinA = (float) Math.sin(aimAngle);
        float rHandTx = nx[N_NECK] + cosA * armLen;
        float rHandTy = ny[N_NECK] + sinA * armLen;
        nx[N_R_HAND] += (rHandTx - nx[N_R_HAND]) * 0.55f;
        ny[N_R_HAND] += (rHandTy - ny[N_R_HAND]) * 0.55f;
        nx[N_R_ELBOW] = (nx[N_NECK] + nx[N_R_HAND]) * 0.5f - sinA * 6f * s;
        ny[N_R_ELBOW] = (ny[N_NECK] + ny[N_R_HAND]) * 0.5f + cosA * 6f * s;

        // Off-hand balances opposite
        float lHandTx = nx[N_NECK] - cosA * 22f * s;
        float lHandTy = ny[N_NECK] + 18f * s;
        nx[N_L_HAND] += (lHandTx - nx[N_L_HAND]) * 0.35f;
        ny[N_L_HAND] += (lHandTy - ny[N_L_HAND]) * 0.35f;
        nx[N_L_ELBOW] = (nx[N_NECK] + nx[N_L_HAND]) * 0.5f;
        ny[N_L_ELBOW] = (ny[N_NECK] + ny[N_L_HAND]) * 0.5f + 5f * s;

        // Weapon tip
        WeaponDef w = WeaponDef.get(weaponId);
        float reach = (bootsFight ? 38f : w.reach * weaponScale * weaponExtend) * s;
        ox[N_WTIP] = nx[N_WTIP];
        oy[N_WTIP] = ny[N_WTIP];
        nx[N_WTIP] = nx[N_R_HAND] + cosA * reach;
        ny[N_WTIP] = ny[N_R_HAND] + sinA * reach;

        // Decay temporary weapon extend & 4-state sprite timers
        if (weaponExtend > 1f) {
            weaponExtend = Math.max(1f, weaponExtend - dt * 2.8f);
        }
        if (activeStrikeTimer > 0f) activeStrikeTimer = Math.max(0f, activeStrikeTimer - dt);
        if (recoilTimer > 0f) recoilTimer = Math.max(0f, recoilTimer - dt);

        // Update 3-node Verlet cape/headband
        cx[0] = nx[N_NECK] - facing * 8f * s;
        cy[0] = ny[N_NECK] + 2f * s;
        for (int i = 1; i < 3; i++) {
            float dx = cx[i] - cx[i - 1];
            float dy = cy[i] - cy[i - 1] + 260f * dt * dt * 10f;
            float dist = (float) Math.hypot(dx, dy);
            float seg = 18f * s;
            if (dist > 0.001f) {
                cx[i] = cx[i - 1] + (dx / dist) * seg - vx * dt * 0.22f;
                cy[i] = cy[i - 1] + (dy / dist) * seg;
            }
        }

        // Record weapon tip trail
        trailHead = (trailHead + 1) % TRAIL_LEN;
        trailX[trailHead] = nx[N_WTIP];
        trailY[trailHead] = ny[N_WTIP];
    }

    public void draw(Canvas c, Paint p, Path path, float timeSec, boolean bigHead, boolean bootsFight) {
        if (isCpu && aiLevel == Settings.AI_MAHORAGA && bossAnimId >= 0) {
            float s = bodyScale;
            float footY = Math.max(ny[N_L_FOOT], ny[N_R_FOOT]);
            float drawSz = 165f * s;
            if (bossPhase >= 2) {
                float pulse = 1f + 0.12f * (float) Math.sin(timeSec * 11f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(bossPhase >= 3 ? 0x38EF4444 : 0x2CF59E0B);
                c.drawCircle(x, y - 22f * s, 72f * s * pulse, p);
            }
            if (SpriteBank.drawBossAnimFrame(c, p, bossAnimId, bossAnimFrame, x, footY + 6f, drawSz, facing)) {
                if (hitFlash > 0f) { p.setStyle(Paint.Style.FILL); p.setColor(0x55FFFFFF); c.drawCircle(x, y - 16f * s, 54f * s, p); }
                if (bossTelegraphActive) {
                    float exY = y - 118f * s;
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFDC2626); c.drawCircle(x, exY, 17f, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFFFEF08A); c.drawCircle(x, exY, 17f, p);
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(22f);
                    c.drawText("!", x, exY + 8f, p);
                }
                if (bossStaggered) {
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFFDE047); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(18f);
                    c.drawText("STAGGERED!", x, y - 92f * s, p);
                }
                return;
            }
        }

        if (!active) return;
        float s = bodyScale;
        CharacterDef capeDef = CharacterDef.get(capeId);
        int drawColor = (hitFlash > 0f) ? 0xFFFFFFFF : (freezeTimer > 0f ? 0xFF7DD3FC : color);

        // 1. Cape / Scarf / Chakra Tails (behind stickman)
        if (capeDef.hasCape) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(11f * s);
            p.setColor((capeDef.capeColor & 0x00FFFFFF) | 0xDD000000);
            path.reset();
            path.moveTo(cx[0], cy[0]);
            path.lineTo(cx[1], cy[1]);
            path.lineTo(cx[2], cy[2]);
            c.drawPath(path, p);
        }

        // 2. Weapon Slash Ribbon Trail (when swinging fast)
        if (!bootsFight && Math.abs(weaponAngVel) > 4.5f) {
            int abCol = currentAbilityColor();
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < TRAIL_LEN - 1; i++) {
                int i0 = (trailHead - i + TRAIL_LEN) % TRAIL_LEN;
                int i1 = (trailHead - i - 1 + TRAIL_LEN) % TRAIL_LEN;
                int alpha = (int) (170f * (1f - i / (float) TRAIL_LEN));
                p.setColor((abCol & 0x00FFFFFF) | (alpha << 24));
                p.setStrokeWidth((9f - i * 0.65f) * s);
                c.drawLine(trailX[i0], trailY[i0], trailX[i1], trailY[i1], p);
            }
        }

        // 3. Stickman Limbs (Iconic Supreme Duelist Thick Black Cartoon Outline + Bright Fill!)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        // Outer black cartoon outline
        p.setStrokeWidth(14.5f * s);
        p.setColor(0xFF0A0E17);
        c.drawLine(nx[N_NECK], ny[N_NECK], nx[N_PELVIS], ny[N_PELVIS], p);
        c.drawLine(nx[N_PELVIS], ny[N_PELVIS], nx[N_L_KNEE], ny[N_L_KNEE], p);
        c.drawLine(nx[N_L_KNEE], ny[N_L_KNEE], nx[N_L_FOOT], ny[N_L_FOOT], p);
        c.drawLine(nx[N_PELVIS], ny[N_PELVIS], nx[N_R_KNEE], ny[N_R_KNEE], p);
        c.drawLine(nx[N_R_KNEE], ny[N_R_KNEE], nx[N_R_FOOT], ny[N_R_FOOT], p);
        c.drawLine(nx[N_NECK], ny[N_NECK], nx[N_L_ELBOW], ny[N_L_ELBOW], p);
        c.drawLine(nx[N_L_ELBOW], ny[N_L_ELBOW], nx[N_L_HAND], ny[N_L_HAND], p);
        c.drawLine(nx[N_NECK], ny[N_NECK], nx[N_R_ELBOW], ny[N_R_ELBOW], p);
        c.drawLine(nx[N_R_ELBOW], ny[N_R_ELBOW], nx[N_R_HAND], ny[N_R_HAND], p);

        // Inner bright stickman fill
        p.setStrokeWidth(8.5f * s);
        p.setColor(drawColor);
        c.drawLine(nx[N_NECK], ny[N_NECK], nx[N_PELVIS], ny[N_PELVIS], p);
        c.drawLine(nx[N_PELVIS], ny[N_PELVIS], nx[N_L_KNEE], ny[N_L_KNEE], p);
        c.drawLine(nx[N_L_KNEE], ny[N_L_KNEE], nx[N_L_FOOT], ny[N_L_FOOT], p);
        c.drawLine(nx[N_PELVIS], ny[N_PELVIS], nx[N_R_KNEE], ny[N_R_KNEE], p);
        c.drawLine(nx[N_R_KNEE], ny[N_R_KNEE], nx[N_R_FOOT], ny[N_R_FOOT], p);
        c.drawLine(nx[N_NECK], ny[N_NECK], nx[N_L_ELBOW], ny[N_L_ELBOW], p);
        c.drawLine(nx[N_L_ELBOW], ny[N_L_ELBOW], nx[N_L_HAND], ny[N_L_HAND], p);
        c.drawLine(nx[N_NECK], ny[N_NECK], nx[N_R_ELBOW], ny[N_R_ELBOW], p);
        c.drawLine(nx[N_R_ELBOW], ny[N_R_ELBOW], nx[N_R_HAND], ny[N_R_HAND], p);

        // Head black cartoon outline halo
        float headR = (bigHead ? 27f : 16.5f) * s;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0A0E17);
        c.drawCircle(nx[N_HEAD], ny[N_HEAD], headR + 3.2f * s, p);

        // Boots Fight big glowing boots
        if (bootsFight) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFACC15);
            c.drawCircle(nx[N_L_FOOT], ny[N_L_FOOT], 13f * s, p);
            c.drawCircle(nx[N_R_FOOT], ny[N_R_FOOT], 13f * s, p);
        }

        // Body accent stripe from bodyId (Mix & Match)
        CharacterDef bodyDef = CharacterDef.get(bodyId);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f * s);
        p.setColor(bodyDef.accentColor);
        c.drawLine(nx[N_NECK], ny[N_NECK] + 6f * s, nx[N_PELVIS], ny[N_PELVIS] - 4f * s, p);

        // 4. Stickman Base Head + Custom Boss Mahoraga Muscular Divine General Rig
        boolean isMahoraga = (isCpu && aiLevel == Settings.AI_MAHORAGA);
        if (isMahoraga) {
            // Divine General aura flames in Phase 2/3
            if (bossPhase >= 2) {
                float pulse = 1f + 0.12f * (float) Math.sin(timeSec * 12f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(bossPhase >= 3 ? 0x44EF4444 : 0x33F59E0B);
                c.drawCircle(nx[N_PELVIS], ny[N_PELVIS] - 18f * s, 68f * s * pulse, p);
                p.setColor(bossPhase >= 3 ? 0x33FACC15 : 0x22EF4444);
                c.drawCircle(nx[N_PELVIS], ny[N_PELVIS] - 24f * s, 50f * s * pulse, p);
            }
            // Studio-grade cel-shaded Mahoraga Boss Rig sprite (muscular torso + chest beads + dark hakama)
            float tx = (nx[N_NECK] + nx[N_PELVIS]) * 0.5f;
            float ty = (ny[N_NECK] + ny[N_PELVIS]) * 0.5f;
            if (!SpriteBank.drawMahoragaBossRig(c, p, tx, ty, s, facing)) {
                float tw = 26f * s;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFF1F5F9);
                c.drawOval(tx - tw, ny[N_NECK] - 4f * s, tx + tw, ny[N_PELVIS] + 4f * s, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4.5f * s);
                p.setColor(0xFF080E18);
                c.drawOval(tx - tw, ny[N_NECK] - 4f * s, tx + tw, ny[N_PELVIS] + 4f * s, p);
            }
            // Head base
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFF1F5F9);
            c.drawCircle(nx[N_HEAD], ny[N_HEAD], headR, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(drawColor);
            c.drawCircle(nx[N_HEAD], ny[N_HEAD], headR, p);
        }
        if (isMahoraga) {
            if (!SpriteBank.drawMahoragaHelm(c, p, nx[N_HEAD], ny[N_HEAD], headR, facing)) {
                if (!SpriteBank.drawHelmetSprite(c, p, headId, nx[N_HEAD], ny[N_HEAD], headR, facing)) {
                    CharacterDef.drawHead(c, p, path, headId, nx[N_HEAD], ny[N_HEAD], headR,
                        facing, Math.max(0f, hp / Math.max(1f, maxHp)), timeSec, drawColor);
                }
            }
            // Compact 2D Side-View Dharma Wheel floating directly above Mahoraga's head
            SpriteBank.drawDharmaWheel(c, p,
                nx[N_HEAD], ny[N_HEAD] - headR * 1.92f,
                Math.max(46f, headR * 2.75f), mahoragaWheelDeg, mahoragaAdaptCharge);
        } else if (!SpriteBank.drawHelmetSprite(c, p, headId, nx[N_HEAD], ny[N_HEAD], headR, facing)) {
            CharacterDef.drawHead(c, p, path, headId, nx[N_HEAD], ny[N_HEAD], headR,
                facing, Math.max(0f, hp / Math.max(1f, maxHp)), timeSec, drawColor);
        }

        // 5. Pivot-Locked 4-State Weapon Sprite (Idle -> Charge -> Active Strike -> Recoil)
        if (!bootsFight) {
            if (skillCharge >= 1f && !isZombie) {
                float spPulse = 1f + 0.18f * (float) Math.sin(timeSec * 10f + slot);
                int abCol = currentAbilityColor();
                p.setStyle(Paint.Style.FILL);
                p.setColor((abCol & 0x00FFFFFF) | 0x44000000);
                c.drawCircle(nx[N_R_HAND], ny[N_R_HAND], 16f * s * spPulse, p);
                p.setColor((abCol & 0x00FFFFFF) | 0xBB000000);
                c.drawCircle(nx[N_R_HAND], ny[N_R_HAND], 7.5f * s * spPulse, p);
            }
            WeaponDef wDef = WeaponDef.get(weaponId);
            int wFrame = 0;
            if (activeStrikeTimer > 0f || Math.abs(weaponAngVel) > 6.5f) wFrame = 2;
            else if (recoilTimer > 0f) wFrame = 3;
            else if (skillCharge >= 1f || (inActive && peakMag > 0.65f)) wFrame = 1;
            float reachWorld = wDef.reach * weaponScale * weaponExtend * s;
            if (!SpriteBank.drawWeaponSprite(c, p, weaponId, wFrame,
                    nx[N_R_HAND], ny[N_R_HAND], aimAngle, reachWorld)) {
                WeaponDef.drawWeapon(c, p, wDef,
                    nx[N_R_HAND], ny[N_R_HAND], nx[N_WTIP], ny[N_WTIP],
                    s * weaponScale, skillCharge >= 1f, currentAbilityColor());
            }
        }

        // 6. Energy Shield Bubble or Parry Aura
        if (shieldActive) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x3300E5FF);
            c.drawCircle(nx[N_PELVIS], ny[N_PELVIS] - 10f * s, 54f * s, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4f * s);
            p.setColor(0xDD00E5FF);
            c.drawCircle(nx[N_PELVIS], ny[N_PELVIS] - 10f * s, 54f * s, p);
        } else if (parryTimer > 0f) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(5f * s);
            p.setColor(0xFF22C55E);
            c.drawCircle(nx[N_PELVIS], ny[N_PELVIS] - 10f * s, 58f * s, p);
        }

        // 7. Frozen ice block tint
        if (freezeTimer > 0f) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3f);
            p.setColor(0xAA7DD3FC);
            c.drawRect(nx[N_PELVIS] - 28f * s, ny[N_HEAD] - 20f * s,
                       nx[N_PELVIS] + 28f * s, ny[N_PELVIS] + 46f * s, p);
        }
    }
}
