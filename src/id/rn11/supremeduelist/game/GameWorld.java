package id.rn11.supremeduelist.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import id.rn11.supremeduelist.audio.SoundSynth;
import id.rn11.supremeduelist.content.ArenaDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;

/**
 * 120 Hz Fixed-Timestep Simulation & Combat Engine.
 * Zero-GC object pooling for particles, projectiles, beams, black holes, peels, and combat text.
 * Supports 1P, 2P, 3P/4P (FFA & 2v2), Survival/Zombie (1P & 2P Co-op + Upgrades),
 * Soccer (1v1/2v2 + Goalkeeper/Turrets/Weapons), and Double Trouble.
 */
public final class GameWorld {
    public static final int MODE_1P = 0;
    public static final int MODE_2P = 1;
    public static final int MODE_4P = 2;
    public static final int MODE_SURVIVAL = 3;
    public static final int MODE_SOCCER = 4;
    public static final int MODE_DOUBLE_TROUBLE = 5;
    public static final int MODE_BOSS_FIGHT = 6;

    public static final int MAX_FIGHTERS = 12; // 0..3 players, 4..11 zombies
    public static final int MAX_PARTICLES = 256;
    public static final int MAX_PROJ = 48;
    public static final int MAX_TEXTS = 24;

    // Projectile / Effect types
    public static final int PR_BOLT = 0;
    public static final int PR_BOOMERANG = 1;
    public static final int PR_BLACKHOLE = 2;
    public static final int PR_BANANA = 3;
    public static final int PR_DELAY_SLASH = 4;
    public static final int PR_BEAM = 5;
    public static final int PR_SHOCKWAVE = 6;
    public static final int PR_CHRONO = 7;

    public final Settings settings;
    public final SoundSynth sfx;

    public int gameMode = MODE_1P;
    public boolean team2v2 = false;
    public int arenaId = 0;
    public ArenaDef arena;

    public final Fighter[] fighters = new Fighter[MAX_FIGHTERS];
    public int activePlayerCount = 2;
    public int bossPhase = 1;
    public float bossIntroTimer = 0f;
    public float bossPhaseBannerTimer = 0f;
    public String bossPhaseBannerText = "";
    public volatile boolean bossPhaseGongEvent = false;
    public float bossTotalElapsed = 0f;
    private final MahoragaBrain[] mahoragaBrains = new MahoragaBrain[4];
    public final BossController bossController = new BossController();
    private final android.graphics.RectF bossRingDst = new android.graphics.RectF();

    // Match state
    public float timeSec = 0f;
    public float roundTimer = 0f;
    public float hazardY = 800f;
    public float conveyorDir = 1f;
    public float randomGravSign = 1f;
    public float mutateTimer = 0f;

    public float hitstopTimer = 0f;
    public float slowMoTimer = 0f;
    public float shakeMag = 0f;
    public float shakeX = 0f, shakeY = 0f;

    public boolean roundOver = false;
    public String winnerText = "";
    public int winnerColor = 0xFFFFFFFF;
    public float roundEndTimer = 0f;

    // Survival state
    public int survivalWave = 1;
    public int zombiesRemaining = 0;
    public float zombieSpawnTimer = 0f;
    public boolean waitingUpgrade = false;
    public float upgradeLockTimer = 0f;
    public float upgradeAnim = 0f;
    public final int[] upgradeChoices = new int[3];
    public static final String[] UPGRADE_NAMES = {
        "+25% Damage", "+35 Max HP & Heal", "Skill CD -20%", "Vampiric +6 HP/Hit", "Giant Weapon"
    };
    public static final String[] UPGRADE_TITLES = {
        "OVERDRIVE ATK", "TITAN VITALITY", "TURBO CHARGE", "CRIMSON LEECH", "COLOSSUS REACH"
    };
    public static final String[] UPGRADE_STATS = {
        "+25% DMG", "+35 MAX HP", "-20% SKILL CD", "+6 HP / HIT", "+35% WEAPON"
    };
    public static final String[] UPGRADE_DESCS = {
        "Boosts all melee & skill hits", "Full heal + raises max HP",
        "Faster ability recharge", "Lifesteal on every strike", "Bigger hitbox & knockback"
    };
    public static final int[] UPGRADE_COLORS = {
        0xFFEF4444, 0xFF22C55E, 0xFF00E5FF, 0xFFFF2E93, 0xFFFFCA28
    };

    // Soccer state
    public float ballX = 800f, ballY = 450f, ballVx = 0f, ballVy = 0f;
    public int ballHolder = -1;
    public int soccerScoreL = 0, soccerScoreR = 0;
    public float turretCdL = 2f, turretCdR = 2f;

    // Camera
    public float camX = 800f, camY = 450f, camZoom = 1f;

    // Zero-GC Particle Pool
    private final float[] ptX = new float[MAX_PARTICLES];
    private final float[] ptY = new float[MAX_PARTICLES];
    private final float[] ptVx = new float[MAX_PARTICLES];
    private final float[] ptVy = new float[MAX_PARTICLES];
    private final float[] ptLife = new float[MAX_PARTICLES];
    private final float[] ptMaxLife = new float[MAX_PARTICLES];
    private final float[] ptSize = new float[MAX_PARTICLES];
    private final int[] ptCol = new int[MAX_PARTICLES];
    private int ptCursor = 0;

    // Zero-GC Projectile / Zone Pool
    private final boolean[] prActive = new boolean[MAX_PROJ];
    private final int[] prType = new int[MAX_PROJ];
    private final int[] prOwner = new int[MAX_PROJ];
    private final int[] prTeam = new int[MAX_PROJ];
    private final float[] prX = new float[MAX_PROJ];
    private final float[] prY = new float[MAX_PROJ];
    private final float[] prVx = new float[MAX_PROJ];
    private final float[] prVy = new float[MAX_PROJ];
    private final float[] prRadius = new float[MAX_PROJ];
    private final float[] prDmg = new float[MAX_PROJ];
    private final float[] prLife = new float[MAX_PROJ];
    private final int[] prCol = new int[MAX_PROJ];

    // Zero-GC Floating Combat Text Pool (de-overlapping + priority lanes)
    private final float[] txX = new float[MAX_TEXTS];
    private final float[] txY = new float[MAX_TEXTS];
    private final float[] txVx = new float[MAX_TEXTS];
    private final float[] txVy = new float[MAX_TEXTS];
    private final float[] txLife = new float[MAX_TEXTS];
    private final float[] txMaxLife = new float[MAX_TEXTS];
    private final int[] txCol = new int[MAX_TEXTS];
    private final int[] txPrio = new int[MAX_TEXTS];
    private final String[] txStr = new String[MAX_TEXTS];
    private int txCursor = 0;

    private int rng = 0x1337C0DE;
    private final Path sharedPath = new Path();
    private final Rect tmpSrc = new Rect();
    private final RectF tmpDst = new RectF();
    private final float[] overheadLagHp = new float[MAX_FIGHTERS];
    private float lastRenderTimeSec = 0f;

    // Zero-GC Angle-Aware Sprite VFX Ring Buffer (Smears, Wind Cannon, 360 Gravity Pulse, Hitstop, Dust)
    private static final int MAX_SVFX = 24;
    private final int[] svKind = new int[MAX_SVFX];
    private final float[] svX = new float[MAX_SVFX];
    private final float[] svY = new float[MAX_SVFX];
    private final float[] svAngle = new float[MAX_SVFX];
    private final float[] svSize = new float[MAX_SVFX];
    private final float[] svTimer = new float[MAX_SVFX];
    private final float[] svDur = new float[MAX_SVFX];
    private int svHead = 0;

    private void spawnSpriteVfx(int kind, float x, float y, float angleRad, float size, float dur) {
        int i = svHead;
        svHead = (svHead + 1) % MAX_SVFX;
        svKind[i] = kind; svX[i] = x; svY[i] = y;
        svAngle[i] = angleRad; svSize[i] = size;
        svTimer[i] = dur; svDur[i] = Math.max(0.05f, dur);
    }

    public static final int[] CLASSIC_COLORS = {
        0xFF00E5FF, // P1 Cyan
        0xFFFF2E93, // P2 Magenta/Red
        0xFF22C55E, // P3 Green
        0xFFA855F7  // P4 Purple
    };

    public GameWorld(Settings settings, SoundSynth sfx) {
        this.settings = settings;
        this.sfx = sfx;
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            fighters[i] = new Fighter(i);
            fighters[i].color = CLASSIC_COLORS[i % 4];
            fighters[i].charId = i % CharacterDef.ALL.length;
            fighters[i].headId = fighters[i].charId;
            fighters[i].bodyId = fighters[i].charId;
            fighters[i].capeId = fighters[i].charId;
            fighters[i].weaponId = (i * 3) % WeaponDef.PLAYER_WEAPON_COUNT;
        }
        for (int i = 0; i < 4; i++) mahoragaBrains[i] = new MahoragaBrain();
        fighters[0].isCpu = false;
        fighters[1].isCpu = true;
        fighters[2].isCpu = true;
        fighters[3].isCpu = true;
        arena = ArenaDef.create(0);
    }

    private float rand01() {
        rng ^= (rng << 13);
        rng ^= (rng >>> 17);
        rng ^= (rng << 5);
        return (rng & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
    }

    public int randInt(int bound) {
        return (int) (rand01() * bound) % bound;
    }

    public void startMatch(int mode) {
        this.gameMode = mode;
        for (int i = 0; i < 4; i++) {
            fighters[i].wins = 0;
            fighters[i].streak = 0;
            fighters[i].dmgMul = 1f;
            fighters[i].cdMul = 1f;
            fighters[i].vampiric = false;
            fighters[i].bodyScale = 1f;
            fighters[i].weaponScale = 1f;
            mahoragaBrains[i].resetMatch(false);
        }
        soccerScoreL = 0;
        soccerScoreR = 0;
        turretCdL = 2f;
        turretCdR = 2f;
        survivalWave = 1;
        zombiesRemaining = 0;
        zombieSpawnTimer = 0f;
        waitingUpgrade = false;
        upgradeLockTimer = 0f;
        upgradeAnim = 0f;
        resetRound();
    }

    public void rematch() {
        if (gameMode == MODE_SURVIVAL) {
            // Full fresh Survival run: reset BOTH wave AND upgrades in sync!
            survivalWave = 1;
            zombiesRemaining = 0;
            zombieSpawnTimer = 0f;
            waitingUpgrade = false;
            upgradeLockTimer = 0f;
            upgradeAnim = 0f;
            for (int i = 0; i < 4; i++) {
                fighters[i].dmgMul = 1f;
                fighters[i].cdMul = 1f;
                fighters[i].vampiric = false;
                fighters[i].bodyScale = 1f;
                fighters[i].weaponScale = 1f;
            }
        } else if (gameMode == MODE_SOCCER) {
            soccerScoreL = 0;
            soccerScoreR = 0;
            turretCdL = 2f;
            turretCdR = 2f;
        } else if (gameMode == MODE_BOSS_FIGHT) {
            // Reset Mahoraga Dharma Wheel adaptation cleanly on Boss rematch!
            for (int i = 0; i < 4; i++) {
                mahoragaBrains[i].resetMatch(false);
            }
        }
        resetRound();
    }

    public void resetRound() {
        roundOver = true; // Guard until all fighters & wave are initialized!
        timeSec = 0f;
        roundTimer = 0f;
        hitstopTimer = 0f;
        slowMoTimer = 0f;
        shakeMag = 0f;
        roundEndTimer = 0f;
        winnerText = "";
        waitingUpgrade = false;
        upgradeLockTimer = 0f;
        upgradeAnim = 0f;
        conveyorDir = 1f;
        randomGravSign = 1f;
        mutateTimer = 0f;
        lastRenderTimeSec = 0f;
        clearPools();
        for (int i = 0; i < MAX_FIGHTERS; i++) overheadLagHp[i] = 0f;

        if (gameMode == MODE_SOCCER) {
            arena = ArenaDef.createSoccer();
        } else if (gameMode == MODE_SURVIVAL) {
            arena = ArenaDef.createSurvival();
        } else if (gameMode == MODE_BOSS_FIGHT) {
            arena = ArenaDef.createBossShibuya();
        } else {
            arena = ArenaDef.create(arenaId);
        }
        hazardY = arena.baseHazardY;

        // Configure active players
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            fighters[i].active = false;
            fighters[i].alive = false;
            fighters[i].isZombie = false;
        }

        int pCount;
        if (gameMode == MODE_1P || gameMode == MODE_2P || gameMode == MODE_BOSS_FIGHT) {
            pCount = 2;
        } else if (gameMode == MODE_SURVIVAL) {
            pCount = (activePlayerCount >= 2 && !fighters[1].isCpu) ? 2 : 1;
        } else if (gameMode == MODE_DOUBLE_TROUBLE) {
            pCount = 4;
        } else if (gameMode == MODE_SOCCER) {
            pCount = Math.max(2, Math.min(4, activePlayerCount));
        } else {
            pCount = Math.max(2, Math.min(4, activePlayerCount));
        }

        if (gameMode == MODE_BOSS_FIGHT) {
            bossPhase = 1;
            bossTotalElapsed = 0f;
        }

        int sameWeaponId = fighters[0].weaponId;
        if (sameWeaponId < 0 || sameWeaponId >= WeaponDef.PLAYER_WEAPON_COUNT) {
            sameWeaponId = 0;
            fighters[0].weaponId = 0;
        }
        for (int i = 0; i < pCount; i++) {
            Fighter f = fighters[i];
            f.active = true;
            if (gameMode == MODE_1P || gameMode == MODE_BOSS_FIGHT) f.isCpu = (i > 0);
            else if (gameMode == MODE_2P) f.isCpu = false;

            // Never leak exclusive Boss weapon ID 40 into non-boss modes!
            if (gameMode != MODE_BOSS_FIGHT && (f.weaponId < 0 || f.weaponId >= WeaponDef.PLAYER_WEAPON_COUNT)) {
                f.weaponId = (i * 3) % WeaponDef.PLAYER_WEAPON_COUNT;
            }

            if (gameMode == MODE_SURVIVAL) {
                f.teamId = 0; // Co-op!
            } else if (team2v2 || gameMode == MODE_SOCCER || gameMode == MODE_DOUBLE_TROUBLE) {
                f.teamId = (i % 2 == 0) ? 0 : 1;
            } else {
                f.teamId = i; // FFA
            }

            if (settings.battleMode == Settings.BM_SAME_WEAPON && gameMode != MODE_BOSS_FIGHT) {
                f.weaponId = sameWeaponId;
            }

            float[] sp = arena.spawns[i % arena.spawns.length];
            float face = (sp[0] < arena.worldW * 0.5f) ? 1f : -1f;
            boolean fairBoss = (gameMode == MODE_BOSS_FIGHT);
            float baseHp = (!fairBoss && settings.oneHitKo) ? 1f : (gameMode == MODE_SURVIVAL ? 140f : 100f);
            if (settings.charPassives && (fairBoss || !settings.oneHitKo) && !f.isZombie && f.charId == 29) baseHp += 10f; // Knight +10 MaxHP
            f.weaponScale = (!fairBoss && settings.battleMode == Settings.BM_GIANT_WEAPON) ? 1.85f : 1f;
            f.bodyScale = 1f;
            if (gameMode == MODE_BOSS_FIGHT && i == 1) {
                f.isCpu = true;
                f.aiLevel = Settings.AI_MAHORAGA;
                f.weaponId = WeaponDef.ID_SWORD_OF_EXTERMINATION;
                f.color = 0xFFE2E8F0;
                f.bodyScale = 1.65f;
                f.weaponScale = 0.88f; // Compact forearm/fist-mounted Sword of Extermination
                f.bossPhase = 1;
                baseHp = 70f; // Rebalanced fair 3-phase total: 70 + 75 + 75 = 220 HP
            } else {
                f.bossPhase = 1;
            }
            f.reset(sp[0], sp[1], face, baseHp);
            if (gameMode == MODE_BOSS_FIGHT && i == 1) {
                f.cdMul = 1.15f; // Fair Phase 1 cadence
            }
            overheadLagHp[i] = f.hp;
            if (i < 4) {
                mahoragaBrains[i].resetMatch(true);
                f.mahoragaWheelDeg = mahoragaBrains[i].getWheelAngleDeg();
                f.mahoragaAdaptCharge = mahoragaBrains[i].getAdaptCharge();
            }
        }

        if (gameMode == MODE_SOCCER) {
            resetBall();
        } else if (gameMode == MODE_SURVIVAL) {
            startSurvivalWave(survivalWave);
        }

        camX = arena.worldW * 0.5f;
        camY = (gameMode == MODE_SURVIVAL) ? 1020f : arena.worldH * 0.5f;
        camZoom = (gameMode == MODE_SURVIVAL) ? 0.86f : 1f;
        if (gameMode == MODE_BOSS_FIGHT) {
            bossPhase = 1;
            bossIntroTimer = 0.90f;
            bossPhaseBannerTimer = 1.15f;
            bossController.resetMatch(1);
            bossPhaseBannerText = "DIVINE GENERAL MAHORAGA";
            bossPhaseGongEvent = true;
            bossTotalElapsed = 0f;
        } else {
            bossPhase = 1;
            bossIntroTimer = 0f;
            bossPhaseBannerTimer = 0f;
            bossPhaseBannerText = "";
        }
        roundOver = false;
    }

    private void resetBall() {
        ballX = ArenaDef.WORLD_W * 0.5f;
        ballY = 420f;
        ballVx = 0f;
        ballVy = 0f;
        ballHolder = -1;
    }

    private void startSurvivalWave(int wave) {
        zombiesRemaining = 3 + wave * 2;
        zombieSpawnTimer = 0.5f;
        float tx = fighters[0].active ? fighters[0].x : arena.worldW * 0.5f;
        float ty = fighters[0].active ? Math.max(180f, fighters[0].y - 140f) : 400f;
        spawnText(tx, ty, "WAVE " + wave, 0xFFC084FC, 2);
    }

    public void applySurvivalUpgrade(int choiceIdx) {
        if (!waitingUpgrade) return;
        int safeIdx = ((choiceIdx % 3) + 3) % 3;
        int upg = upgradeChoices[safeIdx];
        // Clear any leftover enemy projectiles between waves
        for (int i = 0; i < MAX_PROJ; i++) prActive[i] = false;

        for (int i = 0; i < 4; i++) {
            Fighter f = fighters[i];
            if (!f.active) continue;
            boolean wasDead = !f.alive;
            switch (upg) {
                case 0: f.dmgMul += 0.25f; break;
                case 1: f.maxHp += 35f; f.hp = f.maxHp; break;
                case 2: f.cdMul = Math.max(0.35f, f.cdMul * 0.80f); break;
                case 3: f.vampiric = true; break;
                case 4: f.weaponScale = Math.min(2.0f, f.weaponScale + 0.35f); break;
            }
            if (wasDead) {
                float[] sp = arena.spawns[i % arena.spawns.length];
                float targetMax = f.maxHp;
                f.reset(sp[0], sp[1], 1f, targetMax);
                f.hp = (upg == 1) ? targetMax : targetMax * 0.7f;
                f.hitCooldown = 1.0f;
            }
            overheadLagHp[i] = f.hp;
        }
        waitingUpgrade = false;
        upgradeLockTimer = 0f;
        upgradeAnim = 0f;
        survivalWave++;
        if (survivalWave > settings.bestSurvivalWave) {
            settings.bestSurvivalWave = survivalWave;
            settings.save();
        }
        startSurvivalWave(survivalWave);
    }

    private void clearPools() {
        for (int i = 0; i < MAX_PARTICLES; i++) ptLife[i] = 0f;
        for (int i = 0; i < MAX_SVFX; i++) svTimer[i] = 0f;
        for (int i = 0; i < MAX_PROJ; i++) prActive[i] = false;
        for (int i = 0; i < MAX_TEXTS; i++) txLife[i] = 0f;
    }

    public void step(float rawDt) {
        rawDt = Math.max(0f, Math.min(0.033f, rawDt));
        if (waitingUpgrade) {
            if (upgradeLockTimer > 0f) upgradeLockTimer = Math.max(0f, upgradeLockTimer - rawDt);
            upgradeAnim = Math.min(1f, upgradeAnim + rawDt * 4.5f);
            updateParticles(rawDt * 0.35f);
            updateTexts(rawDt * 0.5f);
            updateShake(rawDt);
            return;
        }

        if (hitstopTimer > 0f) {
            hitstopTimer -= rawDt;
            updateShake(rawDt);
            return;
        }

        float dt = rawDt;
        if (slowMoTimer > 0f) {
            slowMoTimer -= rawDt;
            dt *= 0.25f;
        }

        timeSec += dt;
        if (bossPhaseBannerTimer > 0f) bossPhaseBannerTimer = Math.max(0f, bossPhaseBannerTimer - dt);
        if (bossIntroTimer > 0f) {
            bossIntroTimer = Math.max(0f, bossIntroTimer - dt);
            if (gameMode == MODE_BOSS_FIGHT && fighters[1].active) {
                fighters[1].mahoragaWheelDeg += dt * 160f;
            }
            if (bossIntroTimer > 0.25f) return;
        }
        if (!roundOver) {
            roundTimer += dt;
            if (gameMode == MODE_BOSS_FIGHT && bossIntroTimer <= 0f) bossTotalElapsed += dt;
        }

        // Battle Mode special global timers
        if (settings.battleMode == Settings.BM_RANDOM_GRAVITY && gameMode != MODE_BOSS_FIGHT) {
            randomGravSign = (((int) (roundTimer / 5f)) % 2 == 0) ? 1f : -0.55f;
        } else {
            randomGravSign = 1f;
        }
        if (settings.battleMode == Settings.BM_MUTATE && gameMode != MODE_BOSS_FIGHT && gameMode != MODE_SURVIVAL) {
            mutateTimer += dt;
            if (mutateTimer > 4.5f) {
                mutateTimer = 0f;
                for (int i = 0; i < 4; i++) {
                    if (!fighters[i].active) continue;
                    fighters[i].bodyScale = 0.75f + rand01() * 0.75f;
                    fighters[i].weaponScale = 0.8f + rand01() * 1.1f;
                }
                spawnText(arena.worldW * 0.5f, arena.worldH * 0.25f, "MUTATE!", 0xFF22C55E, 2);
            }
        }

        // Conveyor direction flip every 7s
        conveyorDir = (((int) (roundTimer / 7f)) % 2 == 0) ? 1f : -1f;

        // Rising Acid / Sudden Death (NEVER in Survival or closed arenas!)
        if (arena.hazardType == ArenaDef.HAZ_ACID && roundTimer > 8f) {
            hazardY = Math.max(410f, arena.baseHazardY - (roundTimer - 8f) * 14f);
        } else if (settings.suddenDeath && roundTimer > 22f && gameMode != MODE_SOCCER
                   && gameMode != MODE_SURVIVAL && !arena.closedArena && arena.hazardType != ArenaDef.HAZ_NONE) {
            hazardY = Math.max(430f, arena.baseHazardY - (roundTimer - 22f) * 18f);
        }

        updateArena(dt);
        updateAi(dt);

        boolean bootsFight = (settings.battleMode == Settings.BM_BOOTS_FIGHT);
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (!f.active) continue;
            updateFighter(f, dt, bootsFight);
        }

        if (!roundOver) {
            resolveMeleeCombat(bootsFight);
            updateProjectiles(dt);
            if (gameMode == MODE_SOCCER) updateSoccer(dt);
            else if (gameMode == MODE_SURVIVAL) updateSurvival(dt);
            else checkStandardRoundEnd();
        } else {
            roundEndTimer += rawDt;
            updateProjectiles(dt);
        }

        updateParticles(dt);
        for (int i = 0; i < MAX_SVFX; i++) if (svTimer[i] > 0f) svTimer[i] = Math.max(0f, svTimer[i] - dt);
        updateTexts(dt);
        updateShake(rawDt);
        updateCamera(rawDt);
    }

    private void updateArena(float dt) {
        for (ArenaDef.Platform pl : arena.platforms) {
            if (pl.type == ArenaDef.PLAT_MOVING) {
                float nx = pl.bx + (float) Math.sin(timeSec * pl.moveFreq) * pl.moveAmpX;
                float ny = pl.by + (float) Math.cos(timeSec * pl.moveFreq) * pl.moveAmpY;
                pl.vx = (nx - pl.x) / Math.max(0.001f, dt);
                pl.vy = (ny - pl.y) / Math.max(0.001f, dt);
                pl.x = nx; pl.y = ny;
            } else if (pl.type == ArenaDef.PLAT_GLASS) {
                if (pl.broken) {
                    pl.respawnTimer -= dt;
                    if (pl.respawnTimer <= 0f) {
                        pl.broken = false;
                        pl.crackTimer = 0f;
                    }
                } else if (pl.crackTimer > 0f) {
                    pl.crackTimer += dt;
                    if (pl.crackTimer >= 1.4f) {
                        pl.broken = true;
                        pl.respawnTimer = 4.5f;
                        spawnBurst(pl.x + pl.w * 0.5f, pl.y, 14, 0xFF7DD3FC, 260f);
                        sfx.play(SoundSynth.SFX_FREEZE, 0.7f);
                    }
                }
            }
        }
        for (ArenaDef.Saw s : arena.saws) {
            s.x = s.cx + (float) Math.sin(timeSec * s.freq) * s.ampX;
            s.angle += dt * 11f;
        }
    }

    private void updateFighter(Fighter f, float dt, boolean bootsFight) {
        float localDt = (f.timeSlowTimer > 0f) ? dt * 0.08f : dt;
        if (f.timeSlowTimer > 0f) {
            f.timeSlowTimer -= dt;
            if (f.timeSlowTimer <= 0f) {
                // Release banked Chrono Watch knockback!
                f.vx += f.timeBankVx;
                f.vy += f.timeBankVy;
                f.timeBankVx = 0f; f.timeBankVy = 0f;
            }
        }

        if (f.hitFlash > 0f) f.hitFlash -= dt;
        if (f.hitCooldown > 0f) f.hitCooldown -= dt;
        if (f.portalCooldown > 0f) f.portalCooldown -= dt;
        if (f.jumpCooldown > 0f) f.jumpCooldown -= dt;
        if (f.parryTimer > 0f) f.parryTimer -= dt;
        boolean wasCc = (f.freezeTimer > 0f || f.stunTimer > 0f);
        if (f.freezeTimer > 0f) f.freezeTimer = Math.max(0f, f.freezeTimer - dt);
        if (f.stunTimer > 0f) f.stunTimer = Math.max(0f, f.stunTimer - dt);
        if (wasCc && f.freezeTimer <= 0f && f.stunTimer <= 0f) {
            f.ccImmuneTimer = Math.max(f.ccImmuneTimer, 1.4f);
        }
        if (f.ccImmuneTimer > 0f) f.ccImmuneTimer = Math.max(0f, f.ccImmuneTimer - dt);
        if (f.slipTimer > 0f) f.slipTimer -= dt;
        if (f.gojoInfinityCd > 0f) f.gojoInfinityCd -= dt;
        if (f.vampireIcd > 0f) f.vampireIcd -= dt;
        if (f.undyingTimer > 0f) f.undyingTimer -= dt;

        // Character Passives (when enabled)
        if (settings.charPassives && f.alive && !f.isZombie) {
            if (f.charId == 4) { // Naruto Chakra Regen
                f.regenTimer += dt;
                if (f.regenTimer >= 4f) {
                    f.regenTimer = 0f;
                    f.hp = Math.min(f.maxHp, f.hp + f.maxHp * 0.02f);
                }
            } else if (f.charId == 34 && f.hp < f.maxHp * 0.70f) { // Sun Mask Solar Regen +1.5/s
                f.hp = Math.min(f.maxHp * 0.70f, f.hp + 1.5f * dt);
            }
        }
        if (f.bleedTimer > 0f && f.alive) {
            f.bleedTimer -= dt;
            f.hp -= 4f * dt;
            if (f.hp <= 0f) {
                if (settings.charPassives && !f.isZombie && f.charId == 10 && !f.undyingUsed) {
                    f.undyingUsed = true;
                    f.undyingTimer = 1.2f;
                    f.hp = 1f;
                    spawnText(f.x, f.y - 88f, "UNDYING!", 0xFFFACC15, 2);
                } else if (f.undyingTimer > 0f) {
                    f.hp = 1f;
                } else if (!tryTriggerBossPhaseTransition(f)) {
                    killFighter(f, -1);
                }
            }
        }

        // Auto-charge weapon skill
        WeaponDef w = WeaponDef.get(f.weaponId);
        float passiveCd = 1f;
        if (settings.charPassives && !f.isZombie) {
            if (f.charId == 14) passiveCd = 0.88f;      // Demon Hunter -12% CD
            else if (f.charId == 24) passiveCd = 0.90f; // Wizard -10% CD
            else if (f.charId == 35) passiveCd = 0.94f; // Jester -6% CD
        }
        float cd = Math.max(1.0f, (w.cooldown * f.cdMul * passiveCd) / Math.max(0.4f, settings.skillSpeedMul));
        if (f.skillCharge < 1f) {
            f.skillCharge = Math.min(1f, f.skillCharge + dt / cd);
        }

        // Movement & Classic Supreme Controls
        boolean canAct = f.alive && f.freezeTimer <= 0f && f.stunTimer <= 0f;
        float mag = (float) Math.hypot(f.inX, f.inY);

        // Energy Shield vs Bend Down (pull joystick straight down!)
        f.shieldActive = false;
        f.bendingDown = false;
        if (canAct && f.inActive && f.inY > 0.68f && Math.abs(f.inX) < 0.55f) {
            if (settings.energyShield && f.shieldEnergy > 0.15f) {
                f.shieldActive = true;
                f.shieldEnergy = Math.max(0f, f.shieldEnergy - dt * 0.45f);
            } else {
                f.bendingDown = true;
            }
        } else {
            float shieldRegen = (settings.charPassives && !f.isZombie && f.charId == 25) ? 0.44f : 0.35f; // Robo Visor +25%
            f.shieldEnergy = Math.min(1f, f.shieldEnergy + dt * shieldRegen);
        }

        // Trigger skill on classic outer-rim release (0.682 scaled == exact 72% visual ring!)
        if (canAct && f.skillCharge >= 1f) {
            boolean releasedOuter = (!f.inActive && f.prevInActive && f.peakMag > 0.682f && (!settings.dedicatedSkillBtn || f.isCpu));
            if (f.triggerSkillReq || releasedOuter) {
                f.triggerSkillReq = false;
                castWeaponSkill(f, f.lastDirX, f.lastDirY);
            }
        }
        f.triggerSkillReq = false;

        if (f.inActive && mag > 0.04f) {
            f.lastDirX = f.inX / mag;
            f.lastDirY = f.inY / mag;
            if (mag > f.peakMag) f.peakMag = mag;
        } else if (!f.inActive) {
            f.peakMag = 0f;
        }
        f.prevInActive = f.inActive;

        // Gravity calculation
        float grav = 1480f * arena.gravityMul * randomGravSign;
        if (settings.gravityMode == Settings.GRAV_LOW) grav *= 0.45f;
        else if (settings.gravityMode == Settings.GRAV_ZERO) grav = 0f;
        if (settings.charPassives && !f.isZombie && f.charId == 11) grav *= 0.88f; // Astronaut
        if (settings.charPassives && !f.isZombie && f.charId == 26) grav *= 0.90f; // Angel Halo

        if (canAct && mag > 0.12f) {
            float speed = f.isZombie ? (260f + survivalWave * 14f) : 450f;
            if (settings.charPassives && !f.isZombie) {
                if (f.charId == 0) speed *= 1.15f;       // Goku Instant Dash
                else if (f.charId == 22) speed *= 1.10f; // Kitsune Swift Fox
                else if (f.charId == 35) speed *= 1.06f; // Jester Trickster
            }
            float accel = (f.slipTimer > 0f) ? 350f : 2600f;
            float targetVx = f.inX * speed;
            f.vx += (targetVx - f.vx) * Math.min(1f, accel * localDt / Math.max(1f, speed));

            if (Math.abs(f.inX) > 0.15f) f.facing = f.inX > 0 ? 1f : -1f;

            // Aim weapon toward joystick
            float targetAngle = (float) Math.atan2(f.inY, f.inX);
            float diff = wrapAngle(targetAngle - f.aimAngle);
            f.prevAimAngle = f.aimAngle;
            f.aimAngle += diff * Math.min(1f, localDt * 18f);
            f.weaponAngVel = wrapAngle(f.aimAngle - f.prevAimAngle) / Math.max(0.004f, localDt);

            // Jump when pushing joystick up (or free flight in Zero-G)
            if (settings.gravityMode == Settings.GRAV_ZERO) {
                f.vy += (f.inY * 420f - f.vy) * Math.min(1f, localDt * 6f);
            } else if (f.inY < -0.55f && f.jumpCooldown <= 0f && (f.onGround || f.airJumpsLeft > 0)) {
                float jumpV = ((settings.battleMode == Settings.BM_SUPER_JUMP) ? -980f : -690f) * settings.jumpMul;
                if (settings.charPassives && !f.isZombie) {
                    if (f.charId == 8) jumpV *= 1.12f;       // Shadow Ninja
                    else if (f.charId == 30) jumpV *= 1.10f; // Frog Hood
                    else if (f.charId == 35) jumpV *= 1.06f; // Jester
                }
                if (!f.onGround) f.airJumpsLeft--;
                f.vy = jumpV;
                f.onGround = false;
                f.jumpCooldown = 0.28f;
                spawnBurst(f.x, f.y + 40f, 5, 0xFF94A3B8, 120f);
            }
        } else {
            f.weaponAngVel *= 0.85f;
        }

        // Apply gravity, velocity clamping & air/ground drag
        f.vy += grav * localDt;
        float drag = (f.slipTimer > 0f) ? 0.996f : (f.onGround ? 0.88f : 0.988f);
        f.vx *= (float) Math.pow(drag, localDt * 60f);
        if (settings.gravityMode == Settings.GRAV_ZERO) {
            f.vy *= (float) Math.pow(0.95f, localDt * 60f);
        }
        if (!Float.isFinite(f.vx)) f.vx = 0f;
        if (!Float.isFinite(f.vy)) f.vy = 0f;
        f.vx = Math.max(-1450f, Math.min(1450f, f.vx));
        f.vy = Math.max(-1650f, Math.min(1650f, f.vy));

        float prevX = f.x;
        float prevY = f.y;
        f.x += f.vx * localDt;
        f.y += f.vy * localDt;
        if (!Float.isFinite(f.x)) f.x = arena.worldW * 0.5f;
        if (!Float.isFinite(f.y)) f.y = arena.worldH * 0.5f;

        // Platform & Solid Wall collisions
        f.onGround = false;
        float footOffset = 44f * f.bodyScale;
        float headOffset = 46f * f.bodyScale;
        float halfW = 20f * f.bodyScale;

        for (ArenaDef.Platform pl : arena.platforms) {
            if (pl.broken) continue;
            if (pl.type == ArenaDef.PLAT_WALL) {
                // Full 4-side solid AABB collision
                if (f.x + halfW > pl.x && f.x - halfW < pl.x + pl.w
                        && f.y + footOffset > pl.y && f.y - headOffset < pl.y + pl.h) {
                    float ovL = (f.x + halfW) - pl.x;
                    float ovR = (pl.x + pl.w) - (f.x - halfW);
                    float ovT = (f.y + footOffset) - pl.y;
                    float ovB = (pl.y + pl.h) - (f.y - headOffset);
                    float minOv = Math.min(Math.min(ovL, ovR), Math.min(ovT, ovB));
                    if (minOv == ovT) {
                        f.y = pl.y - footOffset;
                        f.vy = 0f; f.onGround = true; f.airJumpsLeft = 1;
                    } else if (minOv == ovB) {
                        f.y = pl.y + pl.h + headOffset;
                        if (f.vy < 0f) f.vy = -f.vy * 0.25f;
                    } else if (minOv == ovL) {
                        f.x = pl.x - halfW;
                        if (f.vx > 0f) f.vx = -f.vx * 0.35f;
                    } else if (minOv == ovR) {
                        f.x = pl.x + pl.w + halfW;
                        if (f.vx < 0f) f.vx = -f.vx * 0.35f;
                    }
                }
                continue;
            }
            if (f.x + halfW > pl.x && f.x - halfW < pl.x + pl.w) {
                float prevPlY = pl.y - pl.vy * localDt;
                if (f.vy >= 0f && prevY + footOffset <= prevPlY + 20f && f.y + footOffset >= pl.y) {
                    f.y = pl.y - footOffset;
                    if (pl.type == ArenaDef.PLAT_BOUNCE) {
                        f.vy = Math.max(-920f, -Math.abs(f.vy) * 1.25f - 460f);
                        f.onGround = false;
                        sfx.play(SoundSynth.SFX_BOUNCE, 0.7f);
                        spawnBurst(f.x, pl.y, 8, 0xFFF0ABFC, 180f);
                    } else if (settings.charPassives && !f.isZombie && (f.charId == 3 || f.charId == 32) && Math.abs(f.vy) > 480f) {
                        f.vy = -f.vy * (f.charId == 32 ? 0.62f : 0.55f); // Luffy / Slime Crown bounce
                        f.onGround = false;
                        f.airJumpsLeft = 1;
                    } else {
                        f.vy = 0f;
                        f.onGround = true;
                        f.airJumpsLeft = 1;
                    }
                    if (pl.type == ArenaDef.PLAT_MOVING) {
                        f.x += pl.vx * localDt;
                    } else if (pl.type == ArenaDef.PLAT_ICE) {
                        f.slipTimer = Math.max(f.slipTimer, 0.25f);
                    } else if (pl.type == ArenaDef.PLAT_CONVEYOR) {
                        f.vx += conveyorDir * 680f * localDt;
                    } else if (pl.type == ArenaDef.PLAT_GLASS && pl.crackTimer == 0f) {
                        pl.crackTimer = 0.01f;
                    }
                }
            }
        }

        // World walls & Closed Arena interior lock (applied AFTER platform carry!)
        float minX = arena.minPlayX();
        float maxX = arena.maxPlayX();
        float minY = arena.minPlayY();
        if (f.x < minX) { f.x = minX; f.vx = Math.abs(f.vx) * 0.45f; }
        if (f.x > maxX) { f.x = maxX; f.vx = -Math.abs(f.vx) * 0.45f; }
        if (f.y < minY) { f.y = minY; f.vy = Math.abs(f.vy) * 0.35f; }
        if (arena.closedArena) {
            float floorThick = (arena.id == 12) ? 70f : 80f;
            float floorY = arena.worldH - floorThick - footOffset;
            if (f.y > floorY) {
                f.y = floorY;
                if (f.vy > 0f) f.vy = 0f;
                f.onGround = true;
                f.airJumpsLeft = 1;
            }
        }

        // Portal Arena teleport
        if (arena.hasPortals && f.portalCooldown <= 0f) {
            if (Math.hypot(f.x - arena.portalAx, f.y - arena.portalAy) < 48f) {
                f.x = arena.portalBx; f.y = arena.portalBy;
                f.portalCooldown = 1.2f;
                spawnBurst(f.x, f.y, 12, 0xFFFF8C00, 200f);
            } else if (Math.hypot(f.x - arena.portalBx, f.y - arena.portalBy) < 48f) {
                f.x = arena.portalAx; f.y = arena.portalAy;
                f.portalCooldown = 1.2f;
                spawnBurst(f.x, f.y, 12, 0xFF00E5FF, 200f);
            }
        }

        // Sawblade hazard
        for (ArenaDef.Saw s : arena.saws) {
            if (f.alive && f.hitCooldown <= 0f && Math.hypot(f.x - s.x, f.y - s.y) < s.r + 24f) {
                applyDamage(f, -1, 28f, (f.x - s.x) * 14f, -480f, 0xFFEF4444);
            }
        }

        // Lava / Acid / Water / Void hazard (COMPLETELY DISABLED in closed / HAZ_NONE arenas!)
        if (arena.hazardType != ArenaDef.HAZ_NONE && !arena.closedArena && f.alive && f.y + footOffset > hazardY) {
            if (settings.instantKo || arena.hazardType == ArenaDef.HAZ_VOID) {
                spawnBurst(f.x, hazardY, 24, 0xFFF97316, 360f);
                killFighter(f, -1);
            } else {
                f.y = hazardY - footOffset;
                f.airJumpsLeft = 1;
                f.hazardTick += dt;
                if (f.hazardTick >= 0.35f && f.hitCooldown <= 0f) {
                    f.hazardTick = 0f;
                    f.vy = -520f;
                    applyDamage(f, -1, 18f, 0f, -120f, 0xFFF97316);
                    spawnBurst(f.x, hazardY, 10, 0xFFF97316, 200f);
                } else {
                    f.vy = Math.min(f.vy, -360f);
                }
            }
        } else {
            f.hazardTick = 0f;
        }

        f.updateRagdollPose(localDt, timeSec, bootsFight);
    }

    private void castWeaponSkill(Fighter f, float dx, float dy) {
        float dLen = (float) Math.hypot(dx, dy);
        if (dLen < 0.1f) { dx = f.facing; dy = 0f; }
        else { dx /= dLen; dy /= dLen; }
        WeaponDef w = WeaponDef.get(f.weaponId);
        int abCol = f.currentAbilityColor();
        f.skillCharge = 0f;
        f.activeStrikeTimer = 0.24f;
        f.recoilTimer = 0.52f;

        // Every weapon gives a subtle recovery boost when aiming opposite fall!
        if (!f.onGround && dy > 0.3f) {
            f.vy = Math.min(f.vy, -460f);
        }

        switch (w.id) {
            case 0: // Dual Katana: Flash Cross-Slash dash
            case 13: { // Domain Katana: Dash + Delayed Cut Zone
                f.vx = dx * 880f;
                f.vy = dy * 640f - 120f;
                spawnProj(PR_DELAY_SLASH, f.slot, f.teamId, f.x + dx * 70f, f.y + dy * 40f,
                    0, 0, 88f, 24f * f.dmgMul, 0.7f, abCol);
                spawnSpriteVfx(w.id == 13 ? SpriteBank.VFX_SLASH_CRIMSON : SpriteBank.VFX_SLASH_CYAN,
                    f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND], f.aimAngle, 210f * f.bodyScale, 0.24f);
                sfx.play(SoundSynth.SFX_SLASH, 1f);
                spawnBurst(f.x, f.y, 14, abCol, 280f);
                break;
            }
            case 1: // Gravity Hammer: 360-degree Singularity Pulse at Hammer Head!
            case 18: { // Nokia 3310 Hammer: Concrete Cracker
                float hx = f.nx[Fighter.N_WTIP], hy = f.ny[Fighter.N_WTIP];
                if (dy > 0.35f) f.vy = Math.max(f.vy, 460f);
                spawnProj(PR_SHOCKWAVE, f.slot, f.teamId, hx, hy,
                    0, 0, 175f, 26f * f.dmgMul, 0.35f, abCol);
                spawnSpriteVfx(SpriteBank.VFX_GRAVITY_PULSE, hx, hy, 0f, 290f * f.bodyScale, 0.32f);
                shakeMag = Math.max(shakeMag, 16f);
                sfx.play(w.id == 18 ? SoundSynth.SFX_NOKIA : SoundSynth.SFX_HEAVY, 1f);
                spawnBurst(hx, hy, 20, abCol, 340f);
                break;
            }
            case 2: // Chain Scythe: Reaper Hook pull
            case 16: { // Polarity Magnet Claws: Pull / Push
                Fighter t = findNearestEnemy(f);
                if (t != null) {
                    float pdx = f.x - t.x, pdy = f.y - t.y;
                    float dist = Math.max(1f, (float) Math.hypot(pdx, pdy));
                    float sign = (abCol == WeaponDef.AB_RED) ? -1.35f : 1.0f; // Red = Catapult Push, Purple/Green = Pull
                    t.vx = (pdx / dist) * 760f * sign;
                    t.vy = (pdy / dist) * 520f * sign - 180f;
                    spawnBurst(t.x, t.y, 14, abCol, 240f);
                    sfx.play(SoundSynth.SFX_SLASH, 0.9f);
                }
                break;
            }
            case 3: { // Portal Blade: Blink Rift teleport preserving momentum
                spawnBurst(f.x, f.y, 12, 0xFF38BDF8, 220f);
                f.x = Math.max(arena.minPlayX(), Math.min(arena.maxPlayX(), f.x + dx * 280f));
                f.y = Math.max(arena.minPlayY(), Math.min(arena.maxPlayY(hazardY), f.y + dy * 220f));
                f.airJumpsLeft = 1;
                spawnBurst(f.x, f.y, 14, 0xFFFF8C00, 240f);
                sfx.play(SoundSynth.SFX_SHIELD, 0.9f);
                break;
            }
            case 4: { // Power Pole: Extend 3x + Pole-Vault
                f.weaponExtend = 2.8f;
                f.vx += dx * 420f;
                f.vy = Math.min(f.vy, -560f);
                sfx.play(SoundSynth.SFX_SLASH, 1f);
                spawnBurst(f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP], 12, 0xFFFACC15, 220f);
                break;
            }
            case 5: // Twin Lightsaber Boomerang
            case 6: // Boomerang Axe
            case 7: { // Yo-Yo Sawblade
                spawnProj(PR_BOOMERANG, f.slot, f.teamId, f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND],
                    dx * 760f, dy * 760f, 24f, 22f * f.dmgMul, 1.5f, abCol);
                sfx.play(SoundSynth.SFX_SLASH, 0.95f);
                break;
            }
            case 8: { // Ice Lance: Glacier Freeze bolt
                spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    dx * 820f, dy * 820f, 20f, 18f * f.dmgMul, 1.3f, 0xFF7DD3FC);
                sfx.play(SoundSynth.SFX_FREEZE, 1f);
                break;
            }
            case 9: { // Lightning Whip: Thunder Bolt + Stun
                spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    dx * 980f, dy * 980f, 18f, 20f * f.dmgMul, 1.0f, 0xFFFDE047);
                sfx.play(SoundSynth.SFX_CLASH, 1f);
                break;
            }
            case 10: { // Serious Punch Gloves: Serious Wind Cannon (Glove stays visible + Wind Cone spawns in front!)
                spawnSpriteVfx(SpriteBank.VFX_WIND_CANNON,
                    f.nx[Fighter.N_R_HAND] + dx * 28f, f.ny[Fighter.N_R_HAND] + dy * 28f,
                    f.aimAngle, 260f * f.bodyScale, 0.28f);
                f.vx -= dx * 280f;
                spawnProj(PR_SHOCKWAVE, f.slot, f.teamId, f.x + dx * 95f, f.y + dy * 55f,
                    dx * 420f, dy * 220f, 145f, 34f * f.dmgMul, 0.35f, 0xFFEF4444);
                hitstopTimer = 0.06f;
                shakeMag = Math.max(shakeMag, 18f);
                sfx.play(SoundSynth.SFX_HEAVY, 1f);
                spawnText(f.x, f.y - 60f, "SERIOUS!", 0xFFFACC15);
                break;
            }
            case 11: { // Kame-Wave Gauntlets: Hyper Beam!
                f.vx -= dx * 360f;
                f.vy -= dy * 240f;
                spawnProj(PR_BEAM, f.slot, f.teamId, f.x + dx * 45f, f.y + dy * 45f,
                    dx, dy, 34f, 28f * f.dmgMul, 0.55f, abCol);
                shakeMag = Math.max(shakeMag, 14f);
                sfx.play(SoundSynth.SFX_BEAM, 1f);
                break;
            }
            case 12: { // Hollow Void Orb (Blue pull / Red push / Purple void)
                int pType = (abCol == WeaponDef.AB_PURPLE) ? PR_BLACKHOLE : PR_BOLT;
                spawnProj(pType, f.slot, f.teamId, f.x + dx * 55f, f.y + dy * 55f,
                    dx * 460f, dy * 460f, 34f, 25f * f.dmgMul, 1.8f, abCol);
                sfx.play(SoundSynth.SFX_BEAM, 0.9f);
                break;
            }
            case 14: { // Black Hole Gun: Singularity pulling BOTH players!
                spawnProj(PR_BLACKHOLE, f.slot, f.teamId, f.x + dx * 120f, f.y + dy * 80f,
                    dx * 160f, dy * 160f, 44f, 14f * f.dmgMul, 2.8f, 0xFFC084FC);
                sfx.play(SoundSynth.SFX_BEAM, 0.85f);
                break;
            }
            case 15: { // Chrono Watch: Time-Stop Field
                spawnProj(PR_CHRONO, f.slot, f.teamId, f.x, f.y, 0, 0, 290f, 0f, 2.0f, 0xFF22D3EE);
                sfx.play(SoundSynth.SFX_FREEZE, 0.9f);
                spawnText(f.x, f.y - 60f, "TIME STOP!", 0xFF22D3EE);
                break;
            }
            case 17: { // Uno Reverse Shield: 0.7s NO U! Parry window
                f.parryTimer = 0.75f;
                sfx.play(SoundSynth.SFX_SHIELD, 1f);
                spawnText(f.x, f.y - 60f, "NO U!", 0xFF22C55E);
                break;
            }
            case 19: { // Banana Cannon: Drop 5 slippery peels!
                for (int k = -2; k <= 2; k++) {
                    spawnProj(PR_BANANA, f.slot, -1, f.x + dx * 40f, f.y - 20f,
                        dx * 360f + k * 110f, -260f - Math.abs(k) * 40f, 16f, 6f, 6.0f, 0xFFFACC15);
                }
                sfx.play(SoundSynth.SFX_BOUNCE, 0.9f);
                break;
            }
            // === 20 NEW BALANCED WEAPON SKILLS (ID 20..39) ===
            case 20: { // Vampire Fang: Crimson Bite Dash + Blood Bat Bolt (Lifesteal!)
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                f.vx = dx * 780f;
                f.vy = dy * 540f - 110f;
                spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    dx * 820f, dy * 820f, 22f, 20f * f.dmgMul * skMul, 1.1f, 0xFFFF1744);
                spawnSpriteVfx(SpriteBank.VFX_SLASH_CRIMSON,
                    f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND], f.aimAngle, 210f * f.bodyScale, 0.24f);
                f.hp = Math.min(f.maxHp, f.hp + 5f);
                spawnText(f.x, f.y - 60f, "BLOOD BITE!", 0xFFFF1744);
                sfx.play(SoundSynth.SFX_SLASH, 1f);
                spawnBurst(f.x, f.y, 16, 0xFFFF1744, 280f);
                break;
            }
            case 21: { // Crimson Halberd: Sky Cleave
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                f.vx += dx * 640f; f.vy = Math.min(f.vy, -460f);
                spawnProj(PR_DELAY_SLASH, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    0, 0, 96f, 23f * f.dmgMul * skMul, 0.55f, 0xFFEF4444);
                spawnSpriteVfx(SpriteBank.VFX_SLASH_CRIMSON, f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND], f.aimAngle, 230f * f.bodyScale, 0.25f);
                sfx.play(SoundSynth.SFX_SLASH, 1f);
                break;
            }
            case 22: { // Dual Sai: Twin Deflect Lunge + Brief Parry
                f.vx = dx * 760f; f.vy = dy * 480f - 90f;
                f.parryTimer = Math.max(f.parryTimer, 0.45f);
                spawnSpriteVfx(SpriteBank.VFX_SLASH_CYAN, f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND], f.aimAngle, 180f * f.bodyScale, 0.20f);
                sfx.play(SoundSynth.SFX_SHIELD, 0.95f);
                break;
            }
            case 23: { // Dragon Spear: Flame Thrust + Fire Bolt
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                f.vx = dx * 740f; f.vy = dy * 460f - 100f;
                spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    dx * 880f, dy * 880f, 22f, 21f * f.dmgMul * skMul, 1.1f, 0xFFF97316);
                sfx.play(SoundSynth.SFX_SLASH, 1f);
                spawnBurst(f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP], 14, 0xFFF97316, 260f);
                break;
            }
            case 24: { // Saw Cleaver: Rending Lunge
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                f.weaponExtend = 1.65f;
                f.vx = dx * 720f; f.vy = dy * 460f - 100f;
                spawnProj(PR_DELAY_SLASH, f.slot, f.teamId, f.x + dx * 80f, f.y + dy * 45f,
                    0, 0, 86f, 22f * f.dmgMul * skMul, 0.50f, 0xFFF97316);
                sfx.play(SoundSynth.SFX_HEAVY, 0.9f);
                break;
            }
            case 25: // Morning Star: Crushing Flail Shockwave
            case 27: // Bone Club: Primal Quake
            case 38: { // Frying Pan: CLANG! Crit Shockwave
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                float hx = f.nx[Fighter.N_WTIP], hy = f.ny[Fighter.N_WTIP];
                spawnProj(PR_SHOCKWAVE, f.slot, f.teamId, hx, hy,
                    0, 0, 162f, 24f * f.dmgMul * skMul, 0.32f, abCol);
                spawnSpriteVfx(SpriteBank.VFX_GRAVITY_PULSE, hx, hy, 0f, 260f * f.bodyScale, 0.28f);
                shakeMag = Math.max(shakeMag, 14f);
                sfx.play(w.id == 38 ? SoundSynth.SFX_NOKIA : SoundSynth.SFX_HEAVY, 1f);
                if (w.id == 38) spawnText(hx, hy - 50f, "CLANG!", 0xFFFACC15);
                spawnBurst(hx, hy, 18, abCol, 310f);
                break;
            }
            case 26: { // Shuriken Fan: 3-Way Gale Spread
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                float baseAng = (float) Math.atan2(dy, dx);
                for (int k = -1; k <= 1; k++) {
                    float a = baseAng + k * 0.22f;
                    spawnProj(PR_BOOMERANG, f.slot, f.teamId, f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND],
                        (float) Math.cos(a) * 740f, (float) Math.sin(a) * 740f, 18f, 13f * f.dmgMul * skMul, 1.2f, 0xFF38BDF8);
                }
                sfx.play(SoundSynth.SFX_SLASH, 0.95f);
                break;
            }
            case 28: { // Plasma Katana: Ion Blink-Slash
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                spawnBurst(f.x, f.y, 10, 0xFF22D3EE, 200f);
                f.x = Math.max(arena.minPlayX(), Math.min(arena.maxPlayX(), f.x + dx * 210f));
                f.y = Math.max(arena.minPlayY(), Math.min(arena.maxPlayY(hazardY), f.y + dy * 170f));
                spawnProj(PR_DELAY_SLASH, f.slot, f.teamId, f.x, f.y, 0, 0, 84f, 21f * f.dmgMul * skMul, 0.55f, 0xFF22D3EE);
                spawnSpriteVfx(SpriteBank.VFX_SLASH_CYAN, f.x, f.y, f.aimAngle, 215f * f.bodyScale, 0.24f);
                sfx.play(SoundSynth.SFX_SLASH, 1f);
                break;
            }
            case 29: // War Trident: Tidal Wave Bolt
            case 30: // Phoenix Bow: Solar Arrow
            case 37: { // Tesla Coil Rod: Arc Surge Bolt
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                float spd = (w.id == 30) ? 1040f : (w.id == 37 ? 960f : 820f);
                float dmgS = (w.id == 29 ? 23f : 20f) * f.dmgMul * skMul;
                spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    dx * spd, dy * spd, w.id == 29 ? 28f : 19f, dmgS, 1.2f, w.accentColor);
                sfx.play(w.id == 37 ? SoundSynth.SFX_CLASH : SoundSynth.SFX_BEAM, 0.95f);
                spawnBurst(f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP], 12, w.accentColor, 240f);
                break;
            }
            case 31: { // Railgun MK-II: Hyper Rail Beam
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                f.vx -= dx * 340f; f.vy -= dy * 210f;
                spawnProj(PR_BEAM, f.slot, f.teamId, f.x + dx * 48f, f.y + dy * 48f,
                    dx, dy, 28f, 26f * f.dmgMul * skMul, 0.48f, 0xFF38BDF8);
                shakeMag = Math.max(shakeMag, 13f);
                sfx.play(SoundSynth.SFX_BEAM, 1f);
                break;
            }
            case 32: { // Frost Chakram: Cryo Orbit Boomerang
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                spawnProj(PR_BOOMERANG, f.slot, f.teamId, f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND],
                    dx * 780f, dy * 780f, 25f, 20f * f.dmgMul * skMul, 1.45f, 0xFF7DD3FC);
                sfx.play(SoundSynth.SFX_FREEZE, 0.95f);
                break;
            }
            case 33: { // Venom Blowgun: 2-Dart Toxic Volley
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                float baseAng = (float) Math.atan2(dy, dx);
                for (int k = -1; k <= 1; k += 2) {
                    float a = baseAng + k * 0.08f;
                    spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                        (float) Math.cos(a) * 920f, (float) Math.sin(a) * 920f, 15f, 12f * f.dmgMul * skMul, 1.1f, 0xFF22C55E);
                }
                sfx.play(SoundSynth.SFX_SLASH, 0.85f);
                break;
            }
            case 34: { // Meteor Staff: Starfall Gravity Orb
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                spawnProj(PR_BLACKHOLE, f.slot, f.teamId, f.x + dx * 90f, f.y + dy * 70f,
                    dx * 340f, dy * 340f, 36f, 20f * f.dmgMul * skMul, 2.0f, 0xFFF97316);
                sfx.play(SoundSynth.SFX_BEAM, 0.9f);
                break;
            }
            case 35: { // Soul Lantern: Wisp Tether Pull + Spirit Bolt
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                Fighter t = findNearestEnemy(f);
                if (t != null) {
                    float pdx = f.x - t.x, pdy = f.y - t.y;
                    float dist = Math.max(1f, (float) Math.hypot(pdx, pdy));
                    t.vx += (pdx / dist) * 520f;
                    t.vy += (pdy / dist) * 340f - 120f;
                    spawnBurst(t.x, t.y, 12, 0xFF2DD4BF, 220f);
                }
                spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    dx * 640f, dy * 640f, 22f, 17f * f.dmgMul * skMul, 1.3f, 0xFF2DD4BF);
                sfx.play(SoundSynth.SFX_SHIELD, 0.9f);
                break;
            }
            case 36: { // Cyber Saw-Sword: Overdrive Rev Dash
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                f.vx = dx * 840f; f.vy = dy * 580f - 100f;
                spawnProj(PR_DELAY_SLASH, f.slot, f.teamId, f.x + dx * 65f, f.y + dy * 35f,
                    0, 0, 88f, 24f * f.dmgMul * skMul, 0.45f, 0xFF84CC16);
                spawnSpriteVfx(SpriteBank.VFX_SLASH_CYAN, f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND], f.aimAngle, 210f * f.bodyScale, 0.24f);
                sfx.play(SoundSynth.SFX_HEAVY, 0.95f);
                break;
            }
            case 39: { // Rubber Chicken: Sonic Honk Wind Blast
                float skMul = (settings.charPassives && !f.isZombie && f.charId == 23) ? 1.10f : 1f;
                spawnSpriteVfx(SpriteBank.VFX_WIND_CANNON,
                    f.nx[Fighter.N_R_HAND] + dx * 28f, f.ny[Fighter.N_R_HAND] + dy * 28f,
                    f.aimAngle, 230f * f.bodyScale, 0.26f);
                f.vx -= dx * 220f;
                spawnProj(PR_SHOCKWAVE, f.slot, f.teamId, f.x + dx * 90f, f.y + dy * 50f,
                    dx * 460f, dy * 240f, 132f, 20f * f.dmgMul * skMul, 0.34f, 0xFFFACC15);
                spawnText(f.x, f.y - 60f, "HONK!!", 0xFFFDE047);
                sfx.play(SoundSynth.SFX_BOUNCE, 1f);
                break;
            }
            case 40: { // Sword of Extermination (Compact Forearm/Fist-Blade Positive Cleave — Rebalanced)
                f.vx = dx * 640f;
                f.vy = dy * 420f - 85f;
                spawnSpriteVfx(SpriteBank.VFX_EXTERMINATION_SLASH,
                    f.nx[Fighter.N_R_HAND] + dx * 26f, f.ny[Fighter.N_R_HAND] + dy * 26f,
                    f.aimAngle, 195f * f.bodyScale, 0.28f);
                float slashDmg = (f.bossPhase >= 3 ? 16f : 13f) * f.dmgMul;
                spawnProj(PR_DELAY_SLASH, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                    0, 0, 76f, slashDmg, 0.42f, 0xFFFFD54F);
                if (f.bossPhase >= 2) {
                    float spd = (f.bossPhase >= 3) ? 740f : 620f;
                    spawnProj(PR_BOLT, f.slot, f.teamId, f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP],
                        dx * spd, dy * spd, 22f, slashDmg * 0.78f, 0.90f, 0xFFFF3B5C);
                }
                sfx.play(SoundSynth.SFX_HEAVY, 1f);
                spawnBurst(f.nx[Fighter.N_WTIP], f.ny[Fighter.N_WTIP], 14, 0xFFFFD54F, 260f);
                break;
            }
        }
        f.advanceAbilityColor();
    }

    private void resolveMeleeCombat(boolean bootsFight) {
        if (gameMode == MODE_SOCCER && !settings.soccerWeapons) return;

        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter a = fighters[i];
            if (!a.active || !a.alive) continue;

            float ax1 = bootsFight ? a.nx[Fighter.N_PELVIS] : a.nx[Fighter.N_R_HAND];
            float ay1 = bootsFight ? a.ny[Fighter.N_PELVIS] : a.ny[Fighter.N_R_HAND];
            float ax2 = bootsFight ? a.nx[Fighter.N_R_FOOT] : a.nx[Fighter.N_WTIP];
            float ay2 = bootsFight ? a.ny[Fighter.N_R_FOOT] : a.ny[Fighter.N_WTIP];
            float swingSpeed = Math.abs(a.weaponAngVel) + (float) Math.hypot(a.vx, a.vy) * 0.015f;
            if (swingSpeed < 2.2f && !a.isZombie) continue;

            for (int j = 0; j < MAX_FIGHTERS; j++) {
                if (i == j) continue;
                Fighter b = fighters[j];
                if (!b.active || !b.alive || b.teamId == a.teamId || b.hitCooldown > 0f) continue;

                // Weapon Clash Check (weapon-to-weapon)
                if (!bootsFight && !b.isZombie) {
                    float dClash = segDist(ax1, ay1, ax2, ay2,
                        b.nx[Fighter.N_R_HAND], b.ny[Fighter.N_R_HAND], b.nx[Fighter.N_WTIP], b.ny[Fighter.N_WTIP]);
                    if (dClash < 18f && a.hitCooldown <= 0f) {
                        float mx = (ax2 + b.nx[Fighter.N_WTIP]) * 0.5f;
                        float my = (ay2 + b.ny[Fighter.N_WTIP]) * 0.5f;
                        spawnBurst(mx, my, 12, 0xFFFACC15, 290f);
                        sfx.play(SoundSynth.SFX_CLASH, 0.95f);
                        hitstopTimer = Math.max(hitstopTimer, 0.03f);
                        shakeMag = Math.max(shakeMag, 6f);
                        float push = (a.x < b.x) ? -280f : 280f;
                        a.vx += push; b.vx -= push;
                        a.hitCooldown = 0.22f; b.hitCooldown = 0.22f;
                        if (settings.charPassives && !a.isZombie && a.charId == 12) a.hp = Math.min(a.maxHp, a.hp + a.maxHp * 0.04f);
                        if (settings.charPassives && !b.isZombie && b.charId == 12) b.hp = Math.min(b.maxHp, b.hp + b.maxHp * 0.04f);
                        continue;
                    }
                }

                // Weapon vs Head (1.5x Crit!) or Body (Boots Fight checks both feet!)
                float dHead = pointSegDist(b.nx[Fighter.N_HEAD], b.ny[Fighter.N_HEAD], ax1, ay1, ax2, ay2);
                float dBody = pointSegDist(b.nx[Fighter.N_PELVIS], b.ny[Fighter.N_PELVIS], ax1, ay1, ax2, ay2);
                if (bootsFight) {
                    dHead = Math.min(dHead, pointSegDist(b.nx[Fighter.N_HEAD], b.ny[Fighter.N_HEAD], ax1, ay1, a.nx[Fighter.N_L_FOOT], a.ny[Fighter.N_L_FOOT]));
                    dBody = Math.min(dBody, pointSegDist(b.nx[Fighter.N_PELVIS], b.ny[Fighter.N_PELVIS], ax1, ay1, a.nx[Fighter.N_L_FOOT], a.ny[Fighter.N_L_FOOT]));
                }
                float headR = (settings.bigHead ? 30f : 19f) * b.bodyScale;
                boolean isCrit = dHead < headR + 10f;
                if (isCrit || dBody < 32f * b.bodyScale) {
                    WeaponDef w = WeaponDef.get(a.weaponId);
                    float baseDmg = a.isZombie ? 12f : (bootsFight ? 16f : w.damage);
                    float dmg = baseDmg * a.dmgMul * (isCrit ? 1.5f : 1f);
                    if (settings.charPassives) {
                        if (!a.isZombie && a.charId == 13) dmg *= (1f + 0.18f * (1f - a.hp / Math.max(1f, a.maxHp))); // Spartan
                        if (!a.isZombie && a.charId == 6 && a.skillCharge >= 1f) dmg *= 1.15f; // Vergil
                        if (!a.isZombie && a.charId == 17 && a.hp < a.maxHp * 0.50f) dmg *= 1.12f; // Oni Mask Rage
                        if (!a.isZombie && a.charId == 27 && isCrit) dmg *= 1.10f; // Demon Horns Crit
                        if (!a.isZombie && a.charId == 28) dmg *= 1.06f; // Cowboy Quick Draw
                        if (!b.isZombie && b.charId == 9) dmg *= 0.90f;  // Cyber Mecha
                        if (!b.isZombie && b.charId == 21) dmg *= 0.92f; // Pharaoh Sand Guard
                        if (!b.isZombie && b.charId == 31 && rand01() < 0.08f) { // Cat Ears 8% Graze
                            dmg *= 0.50f;
                            spawnText(b.x, b.y - 68f, "GRAZE!", 0xFFF472B6);
                        }
                    }

                    float kb = (bootsFight ? 780f : w.knockback) * (isCrit ? 1.25f : 1f);
                    if (settings.charPassives && !a.isZombie && a.charId == 1) kb *= 1.18f;  // Saitama
                    if (settings.charPassives && !a.isZombie && a.charId == 18) kb *= 1.12f; // Samurai
                    if (settings.charPassives && !b.isZombie && b.charId == 7) kb *= 0.80f;  // JoJo poise
                    if (settings.charPassives && !b.isZombie && b.charId == 20) kb *= 0.85f; // Viking Iron Poise

                    float dirX = (b.x >= a.x) ? 1f : -1f;
                    // Uno Reverse Parry!
                    if (b.parryTimer > 0f) {
                        b.parryTimer = 0f;
                        applyDamage(a, b.slot, dmg * 1.4f, -dirX * kb * 1.3f, -340f, 0xFF22C55E);
                        spawnText(b.x, b.y - 60f, "NO U! 1.4x", 0xFF22C55E);
                        sfx.play(SoundSynth.SFX_CLASH, 1f);
                        continue;
                    }

                    // Energy Shield block
                    if (b.shieldActive) {
                        b.vx += dirX * kb * 0.35f;
                        b.shieldEnergy = Math.max(0f, b.shieldEnergy - 0.3f);
                        b.hitCooldown = 0.22f;
                        sfx.play(SoundSynth.SFX_SHIELD, 0.9f);
                        spawnBurst(b.x, b.y, 8, 0xFF00E5FF, 180f);
                        continue;
                    }

                    // Gojo Mini-Infinity passive
                    if (settings.charPassives && b.charId == 2 && b.gojoInfinityCd <= 0f) {
                        b.gojoInfinityCd = 7f;
                        a.vx -= dirX * 420f;
                        b.hitCooldown = 0.25f;
                        spawnText(b.x, b.y - 60f, "INFINITY!", 0xFF00E5FF);
                        sfx.play(SoundSynth.SFX_SHIELD, 1f);
                        continue;
                    }

                    applyDamage(b, a.slot, dmg, dirX * kb, -260f - kb * 0.22f, isCrit ? 0xFFFACC15 : w.accentColor);
                    if (a.vampiric) a.hp = Math.min(a.maxHp, a.hp + 6f);
                    if (w.id == 20 && !a.isZombie) { // Vampire Fang: Blood Drain 35% (fair cap +8 HP/hit)
                        float drain = Math.min(8f, dmg * 0.35f);
                        a.hp = Math.min(a.maxHp, a.hp + drain);
                        spawnText(a.x, a.y - 54f, "+" + (int) Math.max(1, drain), 0xFFFF1744);
                    }
                    if (settings.charPassives && !a.isZombie && a.charId == 16 && a.vampireIcd <= 0f) { // Dracula Bite Heal
                        a.vampireIcd = 1.2f;
                        a.hp = Math.min(a.maxHp, a.hp + 4f);
                        spawnText(a.x, a.y - 68f, "+4", 0xFFFF1744);
                    }
                    if (settings.charPassives && !a.isZombie && a.charId == 5) b.bleedTimer = Math.max(b.bleedTimer, 2.5f); // Sukuna bleed
                    if (settings.charPassives && !a.isZombie && a.charId == 19 && isCrit) b.bleedTimer = Math.max(b.bleedTimer, 1.8f); // Plague Doc
                    if (b.ccImmuneTimer <= 0f) {
                        if (settings.charPassives && !a.isZombie && a.charId == 33 && isCrit) b.freezeTimer = Math.max(b.freezeTimer, 0.45f); // Frost Crown
                        if (w.id == 8) b.freezeTimer = Math.max(b.freezeTimer, 0.55f); // Ice Lance
                        if (w.id == 32) b.freezeTimer = Math.max(b.freezeTimer, 0.40f); // Frost Chakram
                        if (w.id == 9) b.stunTimer = Math.max(b.stunTimer, 0.35f); // Lightning Whip
                        if (w.id == 37) b.stunTimer = Math.max(b.stunTimer, 0.32f); // Tesla Coil Rod
                    }
                    if (w.id == 24 || w.id == 33) b.bleedTimer = Math.max(b.bleedTimer, 2.0f); // Saw Cleaver / Venom Blowgun
                    if (isCrit) {
                        hitstopTimer = Math.max(hitstopTimer, 0.055f);
                        spawnText(b.x, b.y - 75f, "CRIT!", 0xFFFACC15);
                    } else {
                        hitstopTimer = Math.max(hitstopTimer, 0.025f);
                    }
                    sfx.play(kb > 700f ? SoundSynth.SFX_HEAVY : SoundSynth.SFX_SLASH, 1f);
                }
            }
        }
    }

    private boolean tryTriggerBossPhaseTransition(Fighter target) {
        if (target.hp <= 0f && gameMode == MODE_BOSS_FIGHT && target.slot == 1 && bossPhase < 3) {
            bossPhase++;
            target.bossPhase = bossPhase;
            float nextHp = 75f; // Rebalanced fair 3-phase total: 70 + 75 + 75 = 220 HP
            target.maxHp = nextHp;
            target.hp = nextHp;
            target.cdMul = (bossPhase == 2) ? 1.05f : 0.96f; // Fair phase cadence
            target.mahoragaWheelDeg += 45f;
            target.hitCooldown = 0.45f;
            target.skillCharge = 0f;
            // Cleanse negative statuses on Phase Break
            target.freezeTimer = 0f;
            target.stunTimer = 0f;
            target.bleedTimer = 0f;
            target.slipTimer = 0f;
            target.timeSlowTimer = 0f;
            target.timeBankVx = 0f;
            target.timeBankVy = 0f;
            hitstopTimer = 0.14f;
            shakeMag = 18f;
            bossPhaseBannerTimer = 1.6f;
            bossPhaseBannerText = (bossPhase == 2) ? "PHASE 2: ADAPTATION" : "PHASE 3: DIVINE GENERAL";
            bossPhaseGongEvent = true;
            bossController.onPhaseBreak(bossPhase);
            spawnSpriteVfx(SpriteBank.VFX_ADAPT_PULSE, target.x, target.y - 30f, 0f, 340f, 0.45f);
            spawnText(target.x, target.y - 96f, bossPhaseBannerText, 0xFFFACC15, 2);
            Fighter pl = fighters[0];
            if (pl.active && pl.alive) {
                // Phase-Break Reward: heal player +20 HP so 3-phase fight is fair & rewarding!
                pl.hp = Math.min(pl.maxHp, pl.hp + 20f);
                spawnText(pl.x, pl.y - 78f, "+20 HP PHASE BREAK!", 0xFF4ADE80, 1);
                float pdx = pl.x - target.x;
                float pdist = (float) Math.hypot(pdx, pl.y - target.y);
                if (pdist < 280f) {
                    float dir = (pdx >= 0f) ? 1f : -1f;
                    pl.vx = dir * 420f;
                    pl.vy = -200f;
                }
            }
            return true;
        }
        return false;
    }

    private void applyDamage(Fighter target, int attackerSlot, float dmg, float kvx, float kvy, int burstCol) {
        if (!target.alive || roundOver) return;
        if (gameMode != MODE_BOSS_FIGHT) {
            dmg *= settings.damageMul;
        }
        if (gameMode == MODE_BOSS_FIGHT && target.slot == 1) {
            if (bossController.isStaggered()) {
                dmg *= 1.35f;
            } else {
                kvx *= 0.35f; kvy *= 0.35f;
                if (bossPhase >= 3) dmg *= 0.92f;
                if (bossController.addPosture(dmg * 0.55f, false)) {
                    hitstopTimer = 0.12f; shakeMag = Math.max(shakeMag, 12f);
                    spawnText(target.x, target.y - 105f, "POSTURE BROKEN!", 0xFFFDE047, 2);
                }
            }
        } else if (settings.oneHitKo && !target.isZombie && gameMode != MODE_BOSS_FIGHT) {
            dmg = target.maxHp + 10f;
        }

        if (target.timeSlowTimer > 0f) {
            target.timeBankVx += kvx;
            target.timeBankVy += kvy;
        } else {
            target.vx += kvx;
            target.vy += kvy;
        }

        target.hp -= dmg;
        target.hitFlash = 0.12f;
        target.hitCooldown = 0.24f;
        shakeMag = Math.max(shakeMag, Math.min(18f, dmg * 0.45f));
        spawnBurst(target.x, target.y, 12, burstCol, 280f);
        spawnSpriteVfx(SpriteBank.VFX_IMPACT_HITSTOP, target.x, target.y, rand01() * 6.28f, Math.min(200f, 110f + dmg * 2.2f), 0.20f);
        spawnText(target.x, target.y - 46f, "-" + (int) Math.max(1, dmg), burstCol, dmg >= 26f ? 1 : 0);

        // Skeleton King Undying Will (players/heroes only, never Survival zombies!)
        if (target.hp <= 0f && settings.charPassives && !target.isZombie && target.charId == 10 && !target.undyingUsed) {
            target.undyingUsed = true;
            target.undyingTimer = 1.2f;
            target.hp = 1f;
            spawnText(target.x, target.y - 88f, "UNDYING!", 0xFFFACC15, 2);
            return;
        }
        if (target.undyingTimer > 0f && target.hp < 1f) {
            target.hp = 1f;
            return;
        }

        if (tryTriggerBossPhaseTransition(target)) return;
        if (target.hp <= 0f) {
            killFighter(target, attackerSlot);
        }
    }

    private void killFighter(Fighter f, int killerSlot) {
        if (!f.alive) return;
        f.hp = 0f;
        f.alive = false;
        spawnBurst(f.x, f.y, 32, f.color, 440f);
        sfx.play(SoundSynth.SFX_KO, 1f);
        shakeMag = Math.max(shakeMag, 20f);
        if (!f.isZombie) {
            slowMoTimer = 0.75f;
        } else {
            f.active = false;
        }
    }

    private void updateProjectiles(float dt) {
        for (int i = 0; i < MAX_PROJ; i++) {
            if (!prActive[i]) continue;
            prLife[i] -= dt;
            if (prLife[i] <= 0f) {
                if (prType[i] == PR_DELAY_SLASH) {
                    // Explode Domain Slash (respects i-frames, shield, parry, and Gojo Infinity!)
                    spawnBurst(prX[i], prY[i], 20, prCol[i], 360f);
                    sfx.play(SoundSynth.SFX_SLASH, 1f);
                    for (int j = 0; j < MAX_FIGHTERS; j++) {
                        Fighter f = fighters[j];
                        if (!f.active || !f.alive || f.teamId == prTeam[i] || f.hitCooldown > 0f) continue;
                        if (Math.hypot(f.x - prX[i], f.y - prY[i]) < prRadius[i]) {
                            if (f.parryTimer > 0f) {
                                f.parryTimer = 0f;
                                f.hitCooldown = 0.28f;
                                spawnText(f.x, f.y - 55f, "PARRY!", 0xFF22C55E, 2);
                                sfx.play(SoundSynth.SFX_CLASH, 1f);
                                continue;
                            }
                            if (f.shieldActive) {
                                float sDir = (f.x >= prX[i]) ? 1f : -1f;
                                f.vx += sDir * 240f;
                                f.shieldEnergy = Math.max(0f, f.shieldEnergy - 0.30f);
                                f.hitCooldown = 0.30f;
                                sfx.play(SoundSynth.SFX_SHIELD, 0.9f);
                                spawnBurst(f.x, f.y, 8, 0xFF00E5FF, 180f);
                                continue;
                            }
                            if (settings.charPassives && !f.isZombie && f.charId == 2 && f.gojoInfinityCd <= 0f) {
                                f.gojoInfinityCd = 7f;
                                f.hitCooldown = 0.30f;
                                spawnText(f.x, f.y - 60f, "INFINITY!", 0xFF00E5FF, 2);
                                sfx.play(SoundSynth.SFX_SHIELD, 1f);
                                continue;
                            }
                            applyDamage(f, prOwner[i], prDmg[i], (f.x - prX[i]) * 6f, -340f, prCol[i]);
                        }
                    }
                }
                prActive[i] = false;
                continue;
            }

            int type = prType[i];
            if (type == PR_BOOMERANG) {
                // Curve back toward owner
                Fighter owner = (prOwner[i] >= 0 && prOwner[i] < MAX_FIGHTERS) ? fighters[prOwner[i]] : null;
                if (owner != null && prLife[i] < 0.85f) {
                    prVx[i] += (owner.x - prX[i]) * 6f * dt;
                    prVy[i] += (owner.y - prY[i]) * 6f * dt;
                }
                prX[i] += prVx[i] * dt;
                prY[i] += prVy[i] * dt;
            } else if (type == PR_BANANA) {
                float prevPy = prY[i];
                prVy[i] += 1100f * dt;
                prX[i] += prVx[i] * dt;
                prY[i] += prVy[i] * dt;
                if (arena.closedArena) {
                    if (prX[i] < arena.minPlayX()) { prX[i] = arena.minPlayX(); prVx[i] = Math.abs(prVx[i]) * 0.6f; }
                    if (prX[i] > arena.maxPlayX()) { prX[i] = arena.maxPlayX(); prVx[i] = -Math.abs(prVx[i]) * 0.6f; }
                }
                for (ArenaDef.Platform pl : arena.platforms) {
                    if (!pl.broken && pl.type != ArenaDef.PLAT_WALL && prX[i] > pl.x && prX[i] < pl.x + pl.w
                            && prevPy <= pl.y + 8f && prY[i] >= pl.y - 10f) {
                        prY[i] = pl.y - 10f;
                        prVy[i] = 0f; prVx[i] *= 0.82f;
                    }
                }
            } else if (type == PR_BOLT || type == PR_BLACKHOLE || type == PR_SHOCKWAVE) {
                prX[i] += prVx[i] * dt;
                prY[i] += prVy[i] * dt;
            }

            // Interactions with fighters
            for (int j = 0; j < MAX_FIGHTERS; j++) {
                Fighter f = fighters[j];
                if (!f.active || !f.alive) continue;

                if (type == PR_BLACKHOLE) {
                    // Pulls BOTH players + deals core tick damage to enemies!
                    float dx = prX[i] - f.x, dy = prY[i] - f.y;
                    float d = (float) Math.hypot(dx, dy);
                    if (d > 10f && d < 360f) {
                        f.vx += (dx / d) * 920f * dt;
                        f.vy += (dy / d) * 920f * dt;
                    }
                    if (d < prRadius[i] + 22f && f.teamId != prTeam[i] && f.hitCooldown <= 0f && prDmg[i] > 0f) {
                        applyDamage(f, prOwner[i], Math.max(6f, prDmg[i] * 0.45f), (dx / Math.max(1f, d)) * 180f, -140f, prCol[i]);
                        f.hitCooldown = 0.40f;
                    }
                    continue;
                }
                if (type == PR_CHRONO) {
                    if (f.teamId != prTeam[i] && Math.hypot(f.x - prX[i], f.y - prY[i]) < prRadius[i]) {
                        f.timeSlowTimer = Math.max(f.timeSlowTimer, 0.25f);
                    }
                    continue;
                }
                if (type == PR_BANANA) {
                    // Friendly-fire banana peels (respects i-frame & shield)!
                    if (prLife[i] < 5.5f && f.hitCooldown <= 0f && !f.shieldActive
                            && Math.hypot(f.x - prX[i], (f.y + 34f) - prY[i]) < 32f) {
                        f.slipTimer = 2.0f;
                        if (f.ccImmuneTimer <= 0f) f.stunTimer = 0.55f;
                        f.hitCooldown = 0.35f;
                        f.vx += (f.vx >= 0 ? 480f : -480f);
                        f.vy = -240f;
                        spawnText(f.x, f.y - 50f, "SLIP!", 0xFFFACC15, 2);
                        sfx.play(SoundSynth.SFX_BOUNCE, 0.85f);
                        prActive[i] = false;
                        break;
                    }
                    continue;
                }

                if (f.teamId == prTeam[i] || f.hitCooldown > 0f) continue;

                if (type == PR_BEAM) {
                    float bx2 = prX[i] + prVx[i] * 950f;
                    float by2 = prY[i] + prVy[i] * 950f;
                    float dPelvis = pointSegDist(f.x, f.y, prX[i], prY[i], bx2, by2);
                    float dHead = pointSegDist(f.nx[Fighter.N_HEAD], f.ny[Fighter.N_HEAD], prX[i], prY[i], bx2, by2);
                    if (Math.min(dPelvis, dHead) < prRadius[i] + 24f) {
                        if (f.parryTimer > 0f) {
                            f.parryTimer = 0f;
                            f.hitCooldown = Math.max(0.45f, prLife[i] + 0.05f);
                            spawnText(f.x, f.y - 55f, "PARRY!", 0xFF22C55E, 2);
                            sfx.play(SoundSynth.SFX_CLASH, 1f);
                            continue;
                        }
                        if (f.shieldActive) {
                            f.vx += prVx[i] * 260f;
                            f.shieldEnergy = Math.max(0f, f.shieldEnergy - 0.35f);
                            f.hitCooldown = Math.max(0.42f, prLife[i] + 0.05f);
                            sfx.play(SoundSynth.SFX_SHIELD, 0.9f);
                            spawnBurst(f.x, f.y, 10, 0xFF00E5FF, 200f);
                            continue;
                        }
                        if (settings.charPassives && !f.isZombie && f.charId == 2 && f.gojoInfinityCd <= 0f) {
                            f.gojoInfinityCd = 7f;
                            f.hitCooldown = Math.max(0.45f, prLife[i] + 0.05f);
                            spawnText(f.x, f.y - 60f, "INFINITY!", 0xFF00E5FF, 2);
                            sfx.play(SoundSynth.SFX_SHIELD, 1f);
                            continue;
                        }
                        if (settings.charPassives && !f.isZombie && f.charId == 15 && rand01() < 0.10f) {
                            f.hitCooldown = Math.max(0.42f, prLife[i] + 0.05f);
                            spawnText(f.x, f.y - 55f, "GLITCH!", 0xFF00E5FF, 2);
                            continue;
                        }
                        applyDamage(f, prOwner[i], prDmg[i], prVx[i] * 780f, prVy[i] * 480f - 180f, prCol[i]);
                        f.hitCooldown = Math.max(f.hitCooldown, prLife[i] + 0.05f); // Strictly 1 hit per beam!
                    }
                } else if (type != PR_DELAY_SLASH) {
                    if (Math.hypot(f.x - prX[i], f.y - prY[i]) < prRadius[i] + 28f) {
                        if (f.parryTimer > 0f && type != PR_SHOCKWAVE) {
                            prTeam[i] = f.teamId;
                            prOwner[i] = f.slot;
                            prVx[i] = Math.max(-1350f, Math.min(1350f, -prVx[i] * 1.3f));
                            prVy[i] = Math.max(-1350f, Math.min(1350f, -prVy[i] * 1.3f));
                            prDmg[i] = Math.min(65f, prDmg[i] * 1.4f);
                            f.parryTimer = 0f;
                            spawnText(f.x, f.y - 55f, "REFLECT!", 0xFF22C55E, 2);
                            sfx.play(SoundSynth.SFX_CLASH, 1f);
                            continue;
                        }
                        if (f.shieldActive) {
                            float sDir = (f.x >= prX[i]) ? 1f : -1f;
                            f.vx += sDir * 240f;
                            f.shieldEnergy = Math.max(0f, f.shieldEnergy - 0.30f);
                            f.hitCooldown = 0.30f;
                            sfx.play(SoundSynth.SFX_SHIELD, 0.9f);
                            spawnBurst(f.x, f.y, 8, 0xFF00E5FF, 180f);
                            if (type == PR_BOLT) { prActive[i] = false; break; }
                            continue;
                        }
                        if (settings.charPassives && !f.isZombie && f.charId == 2 && f.gojoInfinityCd <= 0f) {
                            f.gojoInfinityCd = 7f;
                            f.hitCooldown = 0.30f;
                            spawnText(f.x, f.y - 60f, "INFINITY!", 0xFF00E5FF, 2);
                            sfx.play(SoundSynth.SFX_SHIELD, 1f);
                            if (type == PR_BOLT) { prActive[i] = false; break; }
                            continue;
                        }
                        if (settings.charPassives && !f.isZombie && f.charId == 15 && rand01() < 0.10f) {
                            f.hitCooldown = 0.25f;
                            spawnText(f.x, f.y - 55f, "GLITCH!", 0xFF00E5FF, 2);
                            continue;
                        }
                        float dir = (type == PR_SHOCKWAVE) ? ((f.x >= prX[i]) ? 1f : -1f) : ((prVx[i] >= 0f) ? 1f : -1f);
                        applyDamage(f, prOwner[i], prDmg[i], dir * 560f, -280f, prCol[i]);
                        if (type == PR_SHOCKWAVE) f.hitCooldown = 0.38f;
                        if (f.ccImmuneTimer <= 0f) {
                            if (prCol[i] == 0xFF7DD3FC) f.freezeTimer = Math.max(f.freezeTimer, 0.75f);
                            if (prCol[i] == 0xFFFDE047 || prCol[i] == 0xFF38BDF8) f.stunTimer = Math.max(f.stunTimer, 0.45f);
                        }
                        if (prCol[i] == 0xFF22C55E) f.bleedTimer = Math.max(f.bleedTimer, 2.2f);
                        if (type == PR_BOLT) { prActive[i] = false; break; }
                    }
                }
            }
        }
    }

    private void updateSoccer(float dt) {
        if (ballHolder >= 0 && ballHolder < 4) {
            Fighter h = fighters[ballHolder];
            if (h.active && h.alive && h.inActive) {
                ballX = h.x + h.facing * 36f;
                ballY = h.y + 24f;
                ballVx = h.vx;
                ballVy = h.vy;
            } else {
                // Release joystick = SHOOT!
                ballVx = h.lastDirX * 860f + h.vx * 0.5f;
                ballVy = h.lastDirY * 720f - 220f;
                ballHolder = -1;
                sfx.play(SoundSynth.SFX_BOUNCE, 1f);
            }
        } else {
            float prevBallX = ballX;
            ballVy += 1120f * dt;
            ballX += ballVx * dt;
            ballY += ballVy * dt;
            ballVx *= (float) Math.pow(0.99f, dt * 60f);

            // Floor & ceiling
            if (ballY > 714f) { ballY = 714f; ballVy = -Math.abs(ballVy) * 0.78f; }
            if (ballY < 176f) { ballY = 176f; ballVy = Math.abs(ballVy) * 0.78f; }
            // Upper side walls (goal opening is y = 450..740)
            if (ballY < 450f) {
                if (prevBallX >= 140f && ballX < 140f) { ballX = 140f; ballVx = Math.abs(ballVx) * 0.85f; }
                if (prevBallX <= 1460f && ballX > 1460f) { ballX = 1460f; ballVx = -Math.abs(ballVx) * 0.85f; }
            }

            // Optional Goalkeeper Bumpers
            if (settings.soccerGoalkeeper) {
                float gy = 580f + (float) Math.sin(timeSec * 3.1f) * 95f;
                bounceBallOffCircle(138f, gy, 28f);
                bounceBallOffCircle(1462f, gy, 28f);
            }
            // Optional Auto-Turrets
            if (settings.soccerTurrets) {
                turretCdL -= dt; turretCdR -= dt;
                if (turretCdL <= 0f && ballX < 620f) {
                    turretCdL = 2.8f;
                    ballVx += 520f; ballVy -= 180f;
                    spawnBurst(140f, 380f, 8, 0xFF00E5FF, 200f);
                }
                if (turretCdR <= 0f && ballX > 980f) {
                    turretCdR = 2.8f;
                    ballVx -= 520f; ballVy -= 180f;
                    spawnBurst(1460f, 380f, 8, 0xFFFF2E93, 200f);
                }
            }

            // Stick to player's foot on contact (classic Supreme Soccer!)
            for (int i = 0; i < 4; i++) {
                Fighter f = fighters[i];
                if (!f.active || !f.alive) continue;
                if (Math.hypot(ballX - f.x, ballY - (f.y + 18f)) < 54f) {
                    if (f.inActive) {
                        ballHolder = i;
                    } else {
                        ballVx = (ballX - f.x) * 14f;
                        ballVy = -320f;
                    }
                    break;
                }
            }
        }

        // Goal check (works whether shot OR dribbled across the goal line!)
        if (ballX < 70f) {
            ballHolder = -1;
            soccerScoreR++;
            sfx.play(SoundSynth.SFX_GOAL, 1f);
            spawnBurst(110f, ballY, 28, 0xFFFF2E93, 400f);
            spawnText(800f, 260f, "GOAL! RED " + soccerScoreL + " - " + soccerScoreR, 0xFFFF2E93);
            if (soccerScoreR >= settings.roundsToWin) {
                roundOver = true;
                winnerText = "TEAM RED WINS SOCCER!";
                winnerColor = 0xFFFF2E93;
            } else {
                resetBall();
            }
        } else if (ballX > 1530f) {
            ballHolder = -1;
            soccerScoreL++;
            sfx.play(SoundSynth.SFX_GOAL, 1f);
            spawnBurst(1490f, ballY, 28, 0xFF00E5FF, 400f);
            spawnText(800f, 260f, "GOAL! CYAN " + soccerScoreL + " - " + soccerScoreR, 0xFF00E5FF);
            if (soccerScoreL >= settings.roundsToWin) {
                roundOver = true;
                winnerText = "TEAM CYAN WINS SOCCER!";
                winnerColor = 0xFF00E5FF;
            } else {
                resetBall();
            }
        }
    }

    private void bounceBallOffCircle(float cx, float cy, float r) {
        float dx = ballX - cx, dy = ballY - cy;
        float d = (float) Math.hypot(dx, dy);
        if (d < r + 24f && d > 0.1f) {
            float nx = dx / d, ny = dy / d;
            ballX = cx + nx * (r + 24.5f);
            ballY = cy + ny * (r + 24.5f);
            ballVx = nx * 620f;
            ballVy = ny * 520f - 140f;
            sfx.play(SoundSynth.SFX_BOUNCE, 0.8f);
        }
    }

    private void updateSurvival(float dt) {
        // Count alive players & zombies
        int alivePlayers = 0;
        for (int i = 0; i < 4; i++) {
            if (fighters[i].active && fighters[i].alive) alivePlayers++;
        }
        if (alivePlayers == 0) {
            roundOver = true;
            winnerText = "SURVIVED TO WAVE " + survivalWave + "!";
            winnerColor = 0xFFC084FC;
            if (survivalWave > settings.bestSurvivalWave) {
                settings.bestSurvivalWave = survivalWave;
                settings.save();
            }
            return;
        }

        int aliveZombies = 0;
        for (int i = 4; i < MAX_FIGHTERS; i++) {
            if (fighters[i].active && fighters[i].alive) aliveZombies++;
        }

        if (zombiesRemaining > 0 && aliveZombies < 6) {
            zombieSpawnTimer -= dt;
            if (zombieSpawnTimer <= 0f) {
                zombieSpawnTimer = Math.max(0.60f, 1.75f - survivalWave * 0.09f);
                for (int i = 4; i < MAX_FIGHTERS; i++) {
                    if (!fighters[i].active) {
                        Fighter z = fighters[i];
                        z.active = true;
                        z.isCpu = true;
                        z.isZombie = true;
                        z.teamId = 99;
                        z.zombieType = randInt(3);
                        int candChar = (z.zombieType == 1) ? 10 : (z.zombieType == 2 ? 12 : 8);
                        // Avoid wearing identical helmet to human players
                        for (int pIdx = 0; pIdx < 2; pIdx++) {
                            if (fighters[pIdx].active && !fighters[pIdx].isCpu && fighters[pIdx].charId == candChar) {
                                candChar = (candChar + 5) % CharacterDef.ALL.length;
                            }
                        }
                        z.charId = candChar;
                        z.headId = z.charId; z.bodyId = z.charId; z.capeId = z.charId;
                        z.color = (z.zombieType == 0) ? 0xFF4ADE80 : (z.zombieType == 1 ? 0xFFE2E8F0 : 0xFFF97316);
                        z.weaponId = (z.zombieType == 0) ? 0 : (z.zombieType == 1 ? 6 : 11);
                        z.aiLevel = Math.min(3, survivalWave / 3);
                        // Pick wide closed-arena spawn point >= 420px from human players
                        float[][] pts = ArenaDef.SURVIVAL_ZOMBIE_SPAWNS;
                        int startIdx = randInt(pts.length);
                        float sx = pts[startIdx][0], sy = pts[startIdx][1];
                        for (int k = 0; k < pts.length; k++) {
                            float[] cand = pts[(startIdx + k) % pts.length];
                            boolean safe = true;
                            for (int pIdx = 0; pIdx < 4; pIdx++) {
                                Fighter pf = fighters[pIdx];
                                if (pf.active && pf.alive) {
                                    float ddx = cand[0] - pf.x, ddy = cand[1] - pf.y;
                                    if (ddx * ddx + ddy * ddy < 420f * 420f) { safe = false; break; }
                                }
                            }
                            if (safe) { sx = cand[0]; sy = cand[1]; break; }
                        }
                        z.reset(sx, sy, sx < arena.worldW * 0.5f ? 1f : -1f, 45f + survivalWave * 14f);
                        overheadLagHp[i] = z.hp;
                        zombiesRemaining--;
                        break;
                    }
                }
            }
        } else if (zombiesRemaining == 0 && aliveZombies == 0) {
            // Wave Clear -> Roguelike Upgrade Picker with 0.65s anti-accidental-tap shield!
            waitingUpgrade = true;
            upgradeLockTimer = 0.65f;
            upgradeAnim = 0f;
            upgradeChoices[0] = randInt(UPGRADE_NAMES.length);
            upgradeChoices[1] = (upgradeChoices[0] + 1 + randInt(2)) % UPGRADE_NAMES.length;
            upgradeChoices[2] = (upgradeChoices[1] + 1 + randInt(2)) % UPGRADE_NAMES.length;
            sfx.play(SoundSynth.SFX_GOAL, 0.9f);
        }
    }

    private void checkStandardRoundEnd() {
        int teamMask = 0;
        int winnerSlot = -1;
        for (int i = 0; i < 4; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive) continue;
            teamMask |= (1 << (f.teamId & 7));
            winnerSlot = i;
        }
        int teamsAlive = Integer.bitCount(teamMask);
        if (teamsAlive <= 1) {
            roundOver = true;
            if (teamsAlive == 0) {
                winnerText = "DOUBLE KO!";
                winnerColor = 0xFFFACC15;
                if (gameMode == MODE_BOSS_FIGHT) {
                    settings.bossMahoragaLosses++;
                    settings.save();
                }
            } else {
                Fighter w = fighters[winnerSlot];
                int winTeam = w.teamId;
                for (int i = 0; i < 4; i++) {
                    Fighter f = fighters[i];
                    if (!f.active) continue;
                    if (f.teamId == winTeam) {
                        f.wins++;
                        f.streak++;
                    } else {
                        f.streak = 0;
                    }
                }
                if (gameMode == MODE_BOSS_FIGHT) {
                    if (winnerSlot == 0) {
                        settings.bossMahoragaCleared = true;
                        settings.bossMahoragaWins++;
                        int ms = Math.max(100, (int) (bossTotalElapsed * 1000f));
                        if (settings.bossMahoragaBestMs == 0 || ms < settings.bossMahoragaBestMs) {
                            settings.bossMahoragaBestMs = ms;
                        }
                    } else {
                        settings.bossMahoragaLosses++;
                    }
                    settings.save();
                } else if (gameMode == MODE_1P && winnerSlot == 0 && fighters[1].aiLevel >= 2) {
                    settings.winStreakHardCpu++;
                    settings.save();
                }
                if (gameMode == MODE_BOSS_FIGHT) {
                    winnerText = (winnerSlot == 0) ? "MAHORAGA DEFEATED!" : "DEFEAT — PHASE " + bossPhase;
                    winnerColor = (winnerSlot == 0) ? 0xFFFACC15 : 0xFFEF4444;
                } else if (team2v2 || gameMode == MODE_DOUBLE_TROUBLE) {
                    winnerText = (winTeam == 0) ? "TEAM CYAN WINS!" : "TEAM GOLD WINS!";
                    winnerColor = (winTeam == 0) ? 0xFF00E5FF : 0xFFFFD43B;
                } else {
                    winnerText = (w.isCpu ? "CPU " : "P") + (winnerSlot + 1) + " (" + CharacterDef.get(w.charId).name + ") WINS!";
                    winnerColor = w.color;
                }
            }
            boolean logHasMhrg = false, logMhrgWon = false, logSelfKo = false;
            int logWheel = 0, logGen = MahoragaBrain.getLocalGen();
            for (int i = 0; i < 4; i++) {
                Fighter mf = fighters[i];
                if (mf.active && mf.isCpu && mf.aiLevel == Settings.AI_MAHORAGA && gameMode != MODE_SOCCER) {
                    boolean won = (teamsAlive == 1 && mf.teamId == fighters[winnerSlot].teamId);
                    boolean selfKo = (!won && mf.y + 44f * mf.bodyScale >= hazardY - 30f && mf.hitCooldown <= 0f);
                    logHasMhrg = true;
                    logMhrgWon = won;
                    logSelfKo = selfKo;
                    logWheel = mahoragaBrains[i].getAdaptCount();
                    // Keep Boss Gauntlet curated (no on-device RL overfitting when player loses!)
                    if (gameMode != MODE_BOSS_FIGHT) {
                        int gen = mahoragaBrains[i].onRoundEnd(won, selfKo);
                        if (gen > 0) {
                            logGen = gen;
                            spawnText(arena.worldW * 0.5f, 220f, "MAHORAGA EVOLVED (GEN " + gen + ")", 0xFFFACC15, 2);
                        }
                    }
                }
            }
            Fighter lf0 = fighters[0];
            Fighter lf1 = fighters[1];
            MahoragaBrain.logMatchResult(
                gameMode, arenaId, (arena != null ? arena.name : "Unknown"), roundTimer, winnerText,
                CharacterDef.get(lf0.charId).name, WeaponDef.get(lf0.weaponId).name, Math.round(lf0.hp), lf0.wins,
                CharacterDef.get(lf1.charId).name, WeaponDef.get(lf1.weaponId).name, Math.round(lf1.hp), lf1.wins,
                logHasMhrg, logMhrgWon, logSelfKo, logWheel, logGen);
        }
    }

    private void updateAi(float dt) {
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive || !f.isCpu) continue;
            if (gameMode == MODE_BOSS_FIGHT && f.slot == 1) {
                Fighter enemy = findNearestEnemy(f);
                bossController.step(this, f, enemy, dt, bossPhase);
                continue;
            }
            if (f.aiLevel == Settings.AI_MAHORAGA && f.slot < 4 && gameMode != MODE_SOCCER) {
                Fighter enemy = findNearestEnemy(f);
                MahoragaBrain brain = mahoragaBrains[f.slot];
                // Fair Boss-Mode AI cadence throttling so Gen-5 (1889 ELO) is challenging yet beatable!
                float aiDt = (gameMode == MODE_BOSS_FIGHT)
                    ? dt * (bossPhase == 1 ? 0.72f : (bossPhase == 2 ? 0.82f : 0.90f))
                    : dt;
                boolean wheelTurned = brain.step(this, f, enemy, aiDt,
                    prActive, prType, prTeam, prX, prY, prVx, prVy, prRadius);
                f.mahoragaWheelDeg = brain.getWheelAngleDeg();
                f.mahoragaAdaptCharge = brain.getAdaptCharge();
                if (wheelTurned) {
                    sfx.play(SoundSynth.SFX_MAHORAGA_WHEEL, 1.0f);
                    spawnSpriteVfx(SpriteBank.VFX_ADAPT_PULSE,
                        f.nx[Fighter.N_NECK], f.ny[Fighter.N_NECK],
                        0f, 250f * f.bodyScale, 0.42f);
                    spawnBurst(f.nx[Fighter.N_HEAD], f.ny[Fighter.N_HEAD] - 30f * f.bodyScale,
                        14, 0xFFFACC15, 240f);
                    spawnText(f.x, f.y - 82f, "ADAPTED!", 0xFFFACC15);
                    shakeMag = Math.max(shakeMag, 7f);
                }
                continue;
            }
            f.aiThinkTimer -= dt;
            f.aiOrbitPhase += dt * (4.5f + f.aiLevel * 1.4f);
            if (f.aiThinkTimer > 0f) continue;

            float thinkInterval = (f.aiLevel == 0) ? 0.24f : (f.aiLevel == 1 ? 0.14f : (f.aiLevel == 2 ? 0.08f : 0.05f));
            f.aiThinkTimer = thinkInterval;
            f.inActive = true;

            // Priority 1: Edge / Hazard Avoidance (only on open hazard arenas, never closed/soccer!)
            if (gameMode != MODE_SOCCER && !arena.closedArena && arena.hazardType != ArenaDef.HAZ_NONE) {
                if (f.y > hazardY - 190f || f.x < 240f || f.x > arena.worldW - 240f) {
                    float toCenter = (arena.worldW * 0.5f - f.x);
                    f.inX = Math.max(-1f, Math.min(1f, toCenter / 180f));
                    f.inY = -0.92f; // Jump back to safety!
                    if (f.skillCharge >= 1f && f.y > hazardY - 140f) f.triggerSkillReq = true;
                    continue;
                }
            }

            // Soccer AI
            if (gameMode == MODE_SOCCER) {
                float goalX = (f.teamId == 0) ? 1520f : 80f;
                if (ballHolder == f.slot) {
                    f.inX = (goalX > f.x) ? 1f : -1f;
                    f.inY = -0.25f;
                    if (Math.abs(goalX - f.x) < 420f) f.inActive = false; // Shoot!
                } else {
                    f.inX = Math.max(-1f, Math.min(1f, (ballX - f.x) / 90f));
                    f.inY = (ballY < f.y - 60f) ? -0.85f : 0f;
                }
                continue;
            }

            // Combat AI
            Fighter enemy = findNearestEnemy(f);
            if (enemy == null) { f.inX = 0f; f.inY = 0f; continue; }

            float dx = enemy.x - f.x;
            float dy = enemy.y - f.y;
            float dist = (float) Math.hypot(dx, dy);

            if (dist < 145f) {
                // Orbital weapon whip!
                f.inX = (float) Math.cos(f.aiOrbitPhase);
                f.inY = (float) Math.sin(f.aiOrbitPhase);
                if (f.skillCharge >= 1f && rand01() < (0.25f + f.aiLevel * 0.18f)) {
                    f.lastDirX = dx / Math.max(1f, dist);
                    f.lastDirY = dy / Math.max(1f, dist);
                    f.triggerSkillReq = true;
                }
            } else {
                // Approach enemy
                f.inX = Math.max(-1f, Math.min(1f, dx / 120f));
                f.inY = (dy < -80f) ? -0.85f : (float) Math.sin(f.aiOrbitPhase) * 0.35f;
                if (f.skillCharge >= 1f && dist < 440f && f.aiLevel >= 1 && rand01() < 0.22f) {
                    f.lastDirX = dx / Math.max(1f, dist);
                    f.lastDirY = dy / Math.max(1f, dist);
                    f.triggerSkillReq = true;
                }
            }
        }
    }

    private Fighter findNearestEnemy(Fighter me) {
        Fighter best = null;
        float bestD2 = Float.MAX_VALUE;
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter o = fighters[i];
            if (!o.active || !o.alive || o.teamId == me.teamId) continue;
            float dx = o.x - me.x, dy = o.y - me.y;
            float d2 = dx * dx + dy * dy;
            if (d2 < bestD2) { bestD2 = d2; best = o; }
        }
        return best;
    }

    private void spawnProj(int type, int owner, int team, float x, float y,
                           float vx, float vy, float r, float dmg, float life, int col) {
        for (int i = 0; i < MAX_PROJ; i++) {
            if (!prActive[i]) {
                prActive[i] = true; prType[i] = type; prOwner[i] = owner; prTeam[i] = team;
                prX[i] = x; prY[i] = y; prVx[i] = vx; prVy[i] = vy;
                prRadius[i] = r; prDmg[i] = dmg; prLife[i] = life; prCol[i] = col;
                return;
            }
        }
    }

    public void spawnBurst(float x, float y, int count, int col, float speed) {
        for (int i = 0; i < count; i++) {
            int idx = ptCursor;
            ptCursor = (ptCursor + 1) % MAX_PARTICLES;
            float ang = rand01() * 6.28318f;
            float spd = speed * (0.3f + rand01() * 0.8f);
            ptX[idx] = x; ptY[idx] = y;
            ptVx[idx] = (float) Math.cos(ang) * spd;
            ptVy[idx] = (float) Math.sin(ang) * spd - 60f;
            ptMaxLife[idx] = 0.25f + rand01() * 0.35f;
            ptLife[idx] = ptMaxLife[idx];
            ptSize[idx] = 4f + rand01() * 6f;
            ptCol[idx] = col;
        }
    }

    private void spawnText(float x, float y, String s, int col) {
        int prio = (s != null && !s.startsWith("-")) ? 2 : 0;
        spawnText(x, y, s, col, prio);
    }

    private void spawnText(float x, float y, String s, int col, int prio) {
        float sx = x, sy = y;
        for (int i = 0; i < MAX_TEXTS; i++) {
            if (txLife[i] <= 0.15f) continue;
            if (Math.abs(txX[i] - sx) < 74f && Math.abs(txY[i] - sy) < 34f) {
                if (prio >= 2) {
                    sy -= 32f;
                } else {
                    sx += ((txCursor & 1) == 0 ? 28f : -28f);
                    sy -= 22f;
                }
            }
        }
        int idx = txCursor;
        txCursor = (txCursor + 1) % MAX_TEXTS;
        txX[idx] = sx; txY[idx] = sy;
        txVx[idx] = (prio >= 2) ? 0f : (((idx & 1) == 0 ? 1f : -1f) * 26f);
        txVy[idx] = (prio >= 2) ? -68f : -125f;
        txMaxLife[idx] = (prio >= 2) ? 1.05f : 0.82f;
        txLife[idx] = txMaxLife[idx];
        txCol[idx] = col;
        txPrio[idx] = prio;
        txStr[idx] = s;
    }

    private void updateParticles(float dt) {
        for (int i = 0; i < MAX_PARTICLES; i++) {
            if (ptLife[i] <= 0f) continue;
            ptLife[i] -= dt;
            ptVy[i] += 540f * dt;
            ptX[i] += ptVx[i] * dt;
            ptY[i] += ptVy[i] * dt;
        }
    }

    private void updateTexts(float dt) {
        for (int i = 0; i < MAX_TEXTS; i++) {
            if (txLife[i] <= 0f) continue;
            txLife[i] -= dt;
            txX[i] += txVx[i] * dt;
            txY[i] += txVy[i] * dt;
            float damp = (float) Math.pow(0.88f, dt * 60f);
            txVx[i] *= damp;
            txVy[i] *= damp;
        }
    }

    private void updateShake(float dt) {
        if (shakeMag > 0.2f) {
            shakeX = (rand01() * 2f - 1f) * shakeMag;
            shakeY = (rand01() * 2f - 1f) * shakeMag;
            shakeMag *= (float) Math.pow(0.75f, dt * 60f);
        } else {
            shakeX = 0f; shakeY = 0f; shakeMag = 0f;
        }
    }

    private void updateCamera(float dt) {
        if (gameMode == MODE_SURVIVAL || arena.worldW > ArenaDef.WORLD_W) {
            // Super-wide closed-arena camera (Bloodmoon 3200x1400): follows players + nearby threats, clamped inside walls!
            float minX = 99999f, maxX = -99999f, minY = 99999f, maxY = -99999f;
            float sumVx = 0f;
            int cnt = 0;
            for (int i = 0; i < 4; i++) {
                Fighter f = fighters[i];
                if (!f.active || !f.alive) continue;
                if (f.x < minX) minX = f.x;
                if (f.x > maxX) maxX = f.x;
                if (f.y < minY) minY = f.y;
                if (f.y > maxY) maxY = f.y;
                sumVx += f.vx;
                cnt++;
            }
            if (cnt == 0) return;
            float pCx = (minX + maxX) * 0.5f;
            float pCy = (minY + maxY) * 0.5f;
            float lookAheadX = Math.max(-120f, Math.min(120f, (sumVx / cnt) * 0.15f));

            // Include up to 3 nearby zombies within 760px for natural threat framing
            float fMinX = minX, fMaxX = maxX, fMinY = minY, fMaxY = maxY;
            int threats = 0;
            for (int i = 4; i < MAX_FIGHTERS && threats < 3; i++) {
                Fighter z = fighters[i];
                if (!z.active || !z.alive) continue;
                float dx = z.x - pCx, dy = z.y - pCy;
                if (dx * dx + dy * dy < 760f * 760f) {
                    if (z.x < fMinX) fMinX = z.x;
                    if (z.x > fMaxX) fMaxX = z.x;
                    if (z.y < fMinY) fMinY = z.y;
                    if (z.y > fMaxY) fMaxY = z.y;
                    threats++;
                }
            }
            float tx = pCx * 0.72f + ((fMinX + fMaxX) * 0.5f) * 0.28f + lookAheadX;
            float ty = pCy * 0.78f + ((fMinY + fMaxY) * 0.5f) * 0.22f - 40f;
            float spanX = Math.max(920f, (fMaxX - fMinX) + 640f);
            float spanY = Math.max(540f, (fMaxY - fMinY) + 420f);
            float tZoom = Math.min(ArenaDef.WORLD_W / spanX, ArenaDef.WORLD_H / spanY);
            tZoom = Math.max(0.56f, Math.min(slowMoTimer > 0f ? 1.18f : 0.98f, tZoom));

            float halfVisW = (ArenaDef.WORLD_W * 0.5f) / tZoom;
            float halfVisH = (ArenaDef.WORLD_H * 0.5f) / tZoom;
            if (arena.worldW > halfVisW * 2f) {
                tx = Math.max(halfVisW, Math.min(arena.worldW - halfVisW, tx));
            } else {
                tx = arena.worldW * 0.5f;
            }
            if (arena.worldH > halfVisH * 2f) {
                ty = Math.max(halfVisH, Math.min(arena.worldH - halfVisH, ty));
            } else {
                ty = arena.worldH * 0.5f;
            }
            float zRate = (tZoom < camZoom) ? 6.8f : 2.6f;
            camX += (tx - camX) * Math.min(1f, dt * 5.6f);
            camY += (ty - camY) * Math.min(1f, dt * 5.6f);
            camZoom += (tZoom - camZoom) * Math.min(1f, dt * zRate);
            return;
        }

        if (!settings.dynamicCamera || gameMode == MODE_SOCCER) {
            camX += (arena.worldW * 0.5f - camX) * Math.min(1f, dt * 6f);
            camY += (arena.worldH * 0.5f - camY) * Math.min(1f, dt * 6f);
            camZoom += (1.0f - camZoom) * Math.min(1f, dt * 6f);
            return;
        }
        float minX = 9999f, maxX = -9999f, minY = 9999f, maxY = -9999f;
        int cnt = 0;
        for (int i = 0; i < 4; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive) continue;
            float fx = Math.max(0f, Math.min(arena.worldW, f.x));
            float fy = Math.max(-80f, Math.min(arena.worldH, f.y));
            if (fx < minX) minX = fx;
            if (fx > maxX) maxX = fx;
            if (fy < minY) minY = fy;
            if (fy > maxY) maxY = fy;
            cnt++;
        }
        if (cnt == 0) return;
        float tx = (minX + maxX) * 0.5f;
        float ty = (minY + maxY) * 0.5f;
        float spanX = Math.max(580f, (maxX - minX) + 460f);
        float spanY = Math.max(380f, (maxY - minY) + 340f);
        float tZoom = Math.min(ArenaDef.WORLD_W / spanX, ArenaDef.WORLD_H / spanY);
        float minZ = arena.closedArena ? 1.0f : 0.80f;
        tZoom = Math.max(minZ, Math.min(slowMoTimer > 0f ? 1.42f : 1.25f, tZoom));
        if (arena.closedArena) {
            float halfVisW = (ArenaDef.WORLD_W * 0.5f) / tZoom;
            float halfVisH = (ArenaDef.WORLD_H * 0.5f) / tZoom;
            tx = (arena.worldW > halfVisW * 2f) ? Math.max(halfVisW, Math.min(arena.worldW - halfVisW, tx)) : (arena.worldW * 0.5f);
            ty = (arena.worldH > halfVisH * 2f) ? Math.max(halfVisH, Math.min(arena.worldH - halfVisH, ty)) : (arena.worldH * 0.5f);
        }
        float rate = (tZoom < camZoom) ? 8.5f : 3.4f; // Fast zoom-out, smooth zoom-in
        camX += (tx - camX) * Math.min(1f, dt * 6f);
        camY += (ty - camY) * Math.min(1f, dt * 6f);
        camZoom += (tZoom - camZoom) * Math.min(1f, dt * rate);
    }

    public void render(Canvas c, Paint p, int viewW, int viewH) {
        // 100% Non-AI Code-Baked Arena Backdrop with Smooth 0.25x Parallax
        Bitmap arenaBg = SpriteBank.getArena(arena.id);
        if (arenaBg != null && !arenaBg.isRecycled()) {
            float bgScale = Math.max(viewW / (float) arenaBg.getWidth(), viewH / (float) arenaBg.getHeight()) * 1.18f;
            float dw = arenaBg.getWidth() * bgScale;
            float dh = arenaBg.getHeight() * bgScale;
            float maxParX = Math.max(0f, (dw - viewW) * 0.48f);
            float maxParY = Math.max(0f, (dh - viewH) * 0.48f);
            float parX = Math.max(-maxParX, Math.min(maxParX, (arena.worldW * 0.5f - camX) * 0.12f));
            float parY = Math.max(-maxParY, Math.min(maxParY, (arena.worldH * 0.5f - camY) * 0.08f));
            float ox = (viewW - dw) * 0.5f + parX;
            float oy = (viewH - dh) * 0.5f + parY;
            tmpDst.set(ox, oy, ox + dw, oy + dh);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(arenaBg, null, tmpDst, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(arena.bgTop);
            c.drawRect(0, 0, viewW, viewH, p);
        }

        c.save();
        float baseScale = Math.min(viewW / ArenaDef.WORLD_W, viewH / ArenaDef.WORLD_H);
        float s = baseScale * camZoom;
        c.translate(viewW * 0.5f + shakeX, viewH * 0.5f + shakeY);
        c.scale(s, s);
        c.translate(-camX, -camY);

        // Portals
        if (arena.hasPortals) {
            drawPortal(c, p, arena.portalAx, arena.portalAy, 0xFF00E5FF);
            drawPortal(c, p, arena.portalBx, arena.portalBy, 0xFFFF8C00);
        }

        // Soccer goals & midfield
        if (gameMode == MODE_SOCCER) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4f);
            p.setColor(0x33FFFFFF);
            c.drawLine(800, 150, 800, 740, p);
            c.drawCircle(800, 450, 90f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x3300E5FF);
            c.drawRect(30, 450, 114, 740, p);
            p.setColor(0x33FF2E93);
            c.drawRect(1486, 450, 1570, 740, p);
            if (settings.soccerGoalkeeper) {
                float gy = 580f + (float) Math.sin(timeSec * 3.1f) * 95f;
                p.setColor(0xFF00E5FF); c.drawCircle(138f, gy, 28f, p);
                p.setColor(0xFFFF2E93); c.drawCircle(1462f, gy, 28f, p);
            }
        }

        // Decorative bridge chains on Werewolf Village
        if (arena.id == 10) {
            Bitmap chainBmp = SpriteBank.getChainLink();
            if (chainBmp != null && !chainBmp.isRecycled()) {
                tmpDst.set(485, 672, 585, 704); c.drawBitmap(chainBmp, null, tmpDst, p);
                tmpDst.set(1015, 672, 1115, 704); c.drawBitmap(chainBmp, null, tmpDst, p);
            }
        }

        // Platforms (Textured 100% Non-AI Beams + Procedural Sealed Stone/Steel Perimeter Walls)
        for (ArenaDef.Platform pl : arena.platforms) {
            if (pl.broken) continue;
            if (pl.type == ArenaDef.PLAT_WALL) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF131B2E);
                c.drawRect(pl.x, pl.y, pl.x + pl.w, pl.y + pl.h, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4.5f);
                p.setColor(arena.platBorder);
                c.drawRect(pl.x, pl.y, pl.x + pl.w, pl.y + pl.h, p);
                continue;
            }
            if (!SpriteBank.drawPlatformSprite(c, p, arena.id, pl.type, pl.x, pl.y, pl.w, pl.h)) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(pl.type == ArenaDef.PLAT_GLASS ? 0x667DD3FC : arena.platColor);
                c.drawRoundRect(pl.x, pl.y, pl.x + pl.w, pl.y + pl.h, 8f, 8f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3.5f);
                p.setColor(pl.type == ArenaDef.PLAT_BOUNCE ? 0xFFF0ABFC : arena.platBorder);
                c.drawRoundRect(pl.x, pl.y, pl.x + pl.w, pl.y + pl.h, 8f, 8f, p);
            }
            if (pl.type == ArenaDef.PLAT_GLASS && pl.crackTimer > 0f) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f); p.setColor(0xFFFFFFFF);
                c.drawLine(pl.x + pl.w * 0.3f, pl.y, pl.x + pl.w * 0.5f, pl.y + pl.h, p);
                c.drawLine(pl.x + pl.w * 0.7f, pl.y, pl.x + pl.w * 0.55f, pl.y + pl.h, p);
            }
        }

        // Sawblades (4-Frame Animated WebP Prop)
        Bitmap sawBmp = SpriteBank.getSawblade();
        int sawFrame = ((int) (timeSec * 18f)) & 3;
        for (ArenaDef.Saw sw : arena.saws) {
            if (sawBmp != null && !sawBmp.isRecycled()) {
                int cell = sawBmp.getHeight();
                tmpSrc.set(sawFrame * cell, 0, (sawFrame + 1) * cell, cell);
                tmpDst.set(sw.x - sw.r * 1.25f, sw.y - sw.r * 1.25f, sw.x + sw.r * 1.25f, sw.y + sw.r * 1.25f);
                c.drawBitmap(sawBmp, tmpSrc, tmpDst, p);
            } else {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFCBD5E1);
                c.drawCircle(sw.x, sw.y, sw.r, p);
            }
        }

        // Lava / Acid / Water Hazard (never drawn in HAZ_NONE / closed Survival arena!)
        if (arena.hazardType != ArenaDef.HAZ_VOID && arena.hazardType != ArenaDef.HAZ_NONE && !arena.closedArena) {
            int hc = (arena.hazardType == ArenaDef.HAZ_LAVA) ? 0xDDFF4500
                   : (arena.hazardType == ArenaDef.HAZ_ACID ? 0xDD22C55E : 0xCC0284C7);
            p.setStyle(Paint.Style.FILL);
            p.setColor(hc);
            c.drawRect(-400, hazardY, arena.worldW + 400f, arena.worldH + 400f, p);
            p.setColor(0xFFFFFFFF);
            p.setStrokeWidth(3f);
            c.drawLine(-400, hazardY, arena.worldW + 400f, hazardY, p);
        }

        // Projectiles & Special Zones (4-layer pulsing Kame-Beam + dynamic glow)
        for (int i = 0; i < MAX_PROJ; i++) {
            if (!prActive[i]) continue;
            int t = prType[i];
            if (t == PR_BEAM) {
                float bx2 = prX[i] + prVx[i] * 950f;
                float by2 = prY[i] + prVy[i] * 950f;
                float fade = Math.min(1f, prLife[i] / 0.22f);
                float pulse = 1f + 0.14f * (float) Math.sin(timeSec * 52f + i);
                int rgb = prCol[i] & 0x00FFFFFF;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(prRadius[i] * 2.4f * fade);
                p.setColor(rgb | 0x2E000000);
                c.drawLine(prX[i], prY[i], bx2, by2, p);
                p.setStrokeWidth(prRadius[i] * 1.45f * pulse * fade);
                p.setColor(rgb | 0x88000000);
                c.drawLine(prX[i], prY[i], bx2, by2, p);
                p.setStrokeWidth(prRadius[i] * 0.85f * fade);
                p.setColor(rgb | 0xDD000000);
                c.drawLine(prX[i], prY[i], bx2, by2, p);
                p.setStrokeWidth(prRadius[i] * 0.42f * pulse * fade);
                p.setColor(0xFFFFFFFF);
                c.drawLine(prX[i], prY[i], bx2, by2, p);
                // Muzzle flare & traveling energy rings
                p.setStyle(Paint.Style.FILL);
                p.setColor(rgb | 0x66000000);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 1.35f * fade, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 0.58f * fade, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4f);
                p.setColor(0xCCFFFFFF);
                for (int k = 0; k < 3; k++) {
                    float tp = (timeSec * 4.5f + k * 0.33f) % 1f;
                    float rx = prX[i] + prVx[i] * 950f * tp;
                    float ry = prY[i] + prVy[i] * 950f * tp;
                    c.drawCircle(rx, ry, prRadius[i] * 0.72f * fade, p);
                }
            } else if (t == PR_SHOCKWAVE && gameMode == MODE_BOSS_FIGHT) {
                int sf = ((int) (timeSec * 14f)) & 3;
                SpriteBank.drawBossShockwaveFrame(c, p, sf, prX[i], prY[i] + 24f, prRadius[i] * 2.6f, 240);
            } else if (t == PR_CHRONO || t == PR_DELAY_SLASH || t == PR_SHOCKWAVE) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(5f);
                p.setColor(prCol[i]);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
                p.setStrokeWidth(2.5f);
                p.setColor(0x88FFFFFF);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 0.76f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor((prCol[i] & 0x00FFFFFF) | 0x22000000);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
            } else if (t == PR_BLACKHOLE) {
                p.setStyle(Paint.Style.FILL);
                p.setColor((prCol[i] & 0x00FFFFFF) | 0x33000000);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 1.35f, p);
                p.setColor(0xFF000000);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 0.7f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(6f);
                p.setColor(prCol[i]);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor((prCol[i] & 0x00FFFFFF) | 0x44000000);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 1.45f, p);
                p.setColor(prCol[i]);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
                p.setColor(0xCCFFFFFF);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 0.45f, p);
            }
        }

        if (gameMode == MODE_BOSS_FIGHT && bossController.telegraphActive) {
            android.graphics.Bitmap ringBmp = SpriteBank.getBossTelegraphRing();
            if (ringBmp != null && !ringBmp.isRecycled()) {
                float rx = 115f * (0.85f + 0.25f * bossController.telegraphProgress);
                float ry = rx * 0.28f;
                c.save(); c.translate(bossController.telegraphX, bossController.telegraphY);
                p.setAlpha(210); p.setFilterBitmap(true);
                bossRingDst.set(-rx, -ry, rx, ry);
                c.drawBitmap(ringBmp, null, bossRingDst, p);
                p.setAlpha(255); c.restore();
            }
        }
        // Background-Layer Adaptation Pulse VFX (strictly behind Mahoraga character at 50% opacity!)
        for (int i = 0; i < MAX_SVFX; i++) {
            if (svTimer[i] <= 0f || svKind[i] != SpriteBank.VFX_ADAPT_PULSE) continue;
            float prog = 1f - (svTimer[i] / svDur[i]);
            int fIdx = Math.min(3, (int) (prog * 4f));
            int alpha = (int) (128f * Math.min(1f, (1f - prog) * 1.8f));
            SpriteBank.drawVfxFrame(c, p, svKind[i], fIdx, svX[i], svY[i], svAngle[i], svSize[i], alpha);
        }

        // Fighters + Crowded-Mode Player Highlight (Ground Spotlight Ring & Silhouette Rim-Glow)
        float rdt = timeSec - lastRenderTimeSec;
        if (rdt < 0f || rdt > 0.25f) rdt = 0.016f;
        lastRenderTimeSec = timeSec;
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive) overheadLagHp[i] = 0f;
            else if (overheadLagHp[i] <= 0f || f.hp > overheadLagHp[i]) overheadLagHp[i] = f.hp;
            else if (overheadLagHp[i] > f.hp) overheadLagHp[i] = Math.max(f.hp, overheadLagHp[i] - Math.max(28f, f.maxHp * 0.70f) * rdt);
        }
        boolean bootsFight = (settings.battleMode == Settings.BM_BOOTS_FIGHT);
        boolean crowdedHighlight = isCrowdedHighlightMode();
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (f.active && f.alive) {
                if (crowdedHighlight) drawFighterGroundAuraAndRim(c, p, f);
                f.draw(c, p, sharedPath, timeSec, settings.bigHead, bootsFight);
            }
        }

        // Soccer Ball
        if (gameMode == MODE_SOCCER) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(ballX, ballY, 24f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4f);
            p.setColor(0xFF0F172A);
            c.drawCircle(ballX, ballY, 24f, p);
        }

        // Angle-Aware 4-Frame Sprite VFX (Smears, Wind Cannon, 360 Gravity Pulse, Hitstop, Dust)
        for (int i = 0; i < MAX_SVFX; i++) {
            if (svTimer[i] <= 0f || svKind[i] == SpriteBank.VFX_ADAPT_PULSE) continue;
            float prog = 1f - (svTimer[i] / svDur[i]);
            int fIdx = Math.min(3, (int) (prog * 4f));
            int alpha = (int) (255f * Math.min(1f, (1f - prog) * 1.8f));
            SpriteBank.drawVfxFrame(c, p, svKind[i], fIdx, svX[i], svY[i], svAngle[i], svSize[i], alpha);
        }

        // Particles (tapered radius + hot core)
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < MAX_PARTICLES; i++) {
            if (ptLife[i] <= 0f) continue;
            float lr = ptLife[i] / Math.max(0.01f, ptMaxLife[i]);
            int a = (int) (255f * lr);
            float rad = ptSize[i] * (0.35f + 0.65f * lr);
            p.setColor((ptCol[i] & 0x00FFFFFF) | (a << 24));
            c.drawCircle(ptX[i], ptY[i], rad, p);
        }

        // Overhead HP Bars & Floating YOU/P1 Chevron Indicators (drawn above VFX for 100% clarity!)
        drawFighterReadabilityOverlays(c, p);

        // Floating Combat Texts (punch-in scale + crisp dark outline + priority sizing)
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 0; i < MAX_TEXTS; i++) {
            if (txLife[i] <= 0f || txStr[i] == null) continue;
            float prog = 1f - (txLife[i] / Math.max(0.05f, txMaxLife[i]));
            float sc = (prog < 0.18f) ? (1.38f - 0.38f * (prog / 0.18f)) : 1f;
            float baseSz = (txPrio[i] >= 2) ? 35f : (txPrio[i] == 1 ? 33f : 27f);
            p.setTextSize(baseSz * sc);
            int a = (int) (255f * Math.min(1f, txLife[i] * 1.6f));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6f);
            p.setColor(0x00080E18 | (a << 24));
            c.drawText(txStr[i], txX[i], txY[i], p);
            p.setStyle(Paint.Style.FILL);
            p.setColor((txCol[i] & 0x00FFFFFF) | (a << 24));
            c.drawText(txStr[i], txX[i], txY[i], p);
        }

        c.restore();
    }

    public boolean isCrowdedHighlightMode() {
        return gameMode == MODE_SURVIVAL || gameMode == MODE_DOUBLE_TROUBLE
            || gameMode == MODE_4P || (gameMode == MODE_SOCCER && activePlayerCount > 2);
    }

    public int getHumanCount() {
        int n = 0;
        for (int i = 0; i < 4; i++) if (fighters[i].active && !fighters[i].isCpu && !fighters[i].isZombie) n++;
        return n;
    }

    public int getAliveEnemiesCount() {
        int n = 0;
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive) continue;
            boolean isHuman = (!f.isCpu && !f.isZombie && f.slot < 4);
            if (!isHuman && !isAllyOfHuman(f)) n++;
        }
        return n;
    }

    public static int getPlayerHighlightColor(int slot) {
        switch (slot) {
            case 0: return 0xFF00F0FF;
            case 1: return 0xFFFFD43B;
            case 2: return 0xFF22C55E;
            default: return 0xFFF472B6;
        }
    }

    public static String getPlayerBadgeLabel(int slot, int humanCount) {
        return (humanCount <= 1) ? "YOU" : ("P" + (slot + 1));
    }

    public float worldToScreenX(float wx, int viewW, int viewH) {
        float s = Math.min(viewW / ArenaDef.WORLD_W, viewH / ArenaDef.WORLD_H) * camZoom;
        return viewW * 0.5f + shakeX + (wx - camX) * s;
    }

    public float worldToScreenY(float wy, int viewW, int viewH) {
        float s = Math.min(viewW / ArenaDef.WORLD_W, viewH / ArenaDef.WORLD_H) * camZoom;
        return viewH * 0.5f + shakeY + (wy - camY) * s;
    }

    public boolean isAllyOfHuman(Fighter f) {
        if (f.isZombie || (!f.isCpu && f.slot < 4)) return false;
        for (int i = 0; i < 4; i++) {
            Fighter h = fighters[i];
            if (h.active && !h.isCpu && !h.isZombie && h.teamId == f.teamId) return true;
        }
        return false;
    }

    private void drawFighterGroundAuraAndRim(Canvas c, Paint p, Fighter f) {
        boolean isHuman = (!f.isCpu && !f.isZombie && f.slot < 4);
        boolean isAlly = !isHuman && isAllyOfHuman(f);
        if (!isHuman && !isAlly) return;
        float s = f.bodyScale;
        float pulse = 1f + 0.06f * (float) Math.sin(timeSec * 5.2f + f.slot * 1.4f);
        float fx = f.nx[Fighter.N_PELVIS];
        float fy = Math.max(f.ny[Fighter.N_L_FOOT], f.ny[Fighter.N_R_FOOT]) + 5f * s;
        if (isAlly) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * s); p.setColor(0x6622C55E);
            tmpDst.set(fx - 24f * s, fy - 6.5f * s, fx + 24f * s, fy + 6.5f * s);
            c.drawOval(tmpDst, p);
            return;
        }
        int rgb = getPlayerHighlightColor(f.slot) & 0x00FFFFFF;
        p.setStyle(Paint.Style.FILL);
        p.setColor(rgb | 0x2A000000);
        tmpDst.set(fx - 38f * s * pulse, fy - 11f * s * pulse, fx + 38f * s * pulse, fy + 11f * s * pulse);
        c.drawOval(tmpDst, p);
        p.setColor(rgb | 0x22000000);
        tmpDst.set(fx - 22f * s, fy - 6f * s, fx + 22f * s, fy + 6f * s);
        c.drawOval(tmpDst, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.0f * s); p.setColor(rgb | 0xD8000000);
        tmpDst.set(fx - 30f * s * pulse, fy - 8.5f * s * pulse, fx + 30f * s * pulse, fy + 8.5f * s * pulse);
        c.drawOval(tmpDst, p);

        p.setStrokeCap(Paint.Cap.ROUND);
        int rimA = (int) (145f + 45f * (float) Math.sin(timeSec * 5.2f + f.slot));
        float headR = (settings.bigHead ? 27f : 16.5f) * s;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(25f * s); p.setColor(rgb | 0x28000000);
        drawLimbSkeleton(c, p, f);
        p.setStyle(Paint.Style.FILL); c.drawCircle(f.nx[Fighter.N_HEAD], f.ny[Fighter.N_HEAD], headR + 9.5f * s, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(19.5f * s); p.setColor(rgb | (rimA << 24));
        drawLimbSkeleton(c, p, f);
        p.setStyle(Paint.Style.FILL); c.drawCircle(f.nx[Fighter.N_HEAD], f.ny[Fighter.N_HEAD], headR + 6.2f * s, p);
    }

    private static void drawLimbSkeleton(Canvas c, Paint p, Fighter f) {
        c.drawLine(f.nx[Fighter.N_NECK], f.ny[Fighter.N_NECK], f.nx[Fighter.N_PELVIS], f.ny[Fighter.N_PELVIS], p);
        c.drawLine(f.nx[Fighter.N_PELVIS], f.ny[Fighter.N_PELVIS], f.nx[Fighter.N_L_KNEE], f.ny[Fighter.N_L_KNEE], p);
        c.drawLine(f.nx[Fighter.N_L_KNEE], f.ny[Fighter.N_L_KNEE], f.nx[Fighter.N_L_FOOT], f.ny[Fighter.N_L_FOOT], p);
        c.drawLine(f.nx[Fighter.N_PELVIS], f.ny[Fighter.N_PELVIS], f.nx[Fighter.N_R_KNEE], f.ny[Fighter.N_R_KNEE], p);
        c.drawLine(f.nx[Fighter.N_R_KNEE], f.ny[Fighter.N_R_KNEE], f.nx[Fighter.N_R_FOOT], f.ny[Fighter.N_R_FOOT], p);
        c.drawLine(f.nx[Fighter.N_NECK], f.ny[Fighter.N_NECK], f.nx[Fighter.N_L_ELBOW], f.ny[Fighter.N_L_ELBOW], p);
        c.drawLine(f.nx[Fighter.N_L_ELBOW], f.ny[Fighter.N_L_ELBOW], f.nx[Fighter.N_L_HAND], f.ny[Fighter.N_L_HAND], p);
        c.drawLine(f.nx[Fighter.N_NECK], f.ny[Fighter.N_NECK], f.nx[Fighter.N_R_ELBOW], f.ny[Fighter.N_R_ELBOW], p);
        c.drawLine(f.nx[Fighter.N_R_ELBOW], f.ny[Fighter.N_R_ELBOW], f.nx[Fighter.N_R_HAND], f.ny[Fighter.N_R_HAND], p);
    }

    private void drawFighterReadabilityOverlays(Canvas c, Paint p) {
        boolean showBars = (settings.battleMode != Settings.BM_NO_HEALTH_BAR);
        int humanCount = getHumanCount();
        float uiScale = Math.max(0.85f, Math.min(1.40f, 1f / Math.max(0.55f, camZoom)));
        for (int pass = 0; pass < 2; pass++) {
            boolean wantHuman = (pass == 1);
            for (int i = 0; i < MAX_FIGHTERS; i++) {
                Fighter f = fighters[i];
                if (!f.active || !f.alive) continue;
                boolean isHuman = (!f.isCpu && !f.isZombie && f.slot < 4);
                if (isHuman != wantHuman) continue;
                float headR = (settings.bigHead ? 27f : 16.5f) * f.bodyScale;
                float cx = f.nx[Fighter.N_HEAD];
                float topY = f.ny[Fighter.N_HEAD] - headR - 12f * uiScale;
                if (f.isCpu && f.aiLevel == Settings.AI_MAHORAGA) topY -= headR * 1.45f;
                if (showBars) topY = drawOverheadHpBar(c, p, f, i, isHuman, cx, topY, uiScale);
                if (isHuman && (isCrowdedHighlightMode() || humanCount > 1)) {
                    drawPlayerChevronBadge(c, p, f, humanCount, cx, topY - 4f * uiScale, uiScale);
                }
            }
        }
        p.setAlpha(255);
    }

    private float drawOverheadHpBar(Canvas c, Paint p, Fighter f, int idx, boolean isHuman, float cx, float bottomY, float uiScale) {
        float barW = (isHuman ? 64f : (f.isZombie ? 44f : 52f)) * uiScale;
        float barH = (isHuman ? 8.5f : (f.isZombie ? 5.8f : 6.8f)) * uiScale;
        float rad = barH * 0.45f, l = cx - barW * 0.5f, t = bottomY - barH;
        float maxHp = Math.max(1f, f.maxHp);
        float curR = Math.max(0f, Math.min(1f, f.hp / maxHp));
        float lagR = Math.max(curR, Math.min(1f, overheadLagHp[idx] / maxHp));
        int fillCol = isHuman
            ? (curR <= 0.25f ? ((((int) (timeSec * 10f)) & 1) == 0 ? 0xFFFF3B5C : 0xFFFF8A80)
                : (curR <= 0.50f ? 0xFFFFD43B : getPlayerHighlightColor(f.slot)))
            : (isAllyOfHuman(f) ? 0xFF22C55E : ((f.isZombie && f.zombieType == 2) ? 0xFFFF6D00 : 0xFFFF3B5C));
        p.setStyle(Paint.Style.FILL); p.setColor(0xE0080E18);
        tmpDst.set(l, t, l + barW, bottomY); c.drawRoundRect(tmpDst, rad, rad, p);
        float pad = 1.6f * uiScale, innerW = barW - pad * 2f;
        if (lagR > curR + 0.006f) {
            p.setColor(0xFFFFE082); tmpDst.set(l + pad, t + pad, l + pad + innerW * lagR, bottomY - pad);
            c.drawRoundRect(tmpDst, rad * 0.7f, rad * 0.7f, p);
        }
        if (curR > 0.002f) {
            float fw = innerW * curR;
            p.setColor(fillCol); tmpDst.set(l + pad, t + pad, l + pad + fw, bottomY - pad);
            c.drawRoundRect(tmpDst, rad * 0.7f, rad * 0.7f, p);
            p.setColor(0x48FFFFFF); tmpDst.set(l + pad + 1f, t + pad, l + pad + fw - 1f, t + barH * 0.45f);
            if (tmpDst.right > tmpDst.left) c.drawRoundRect(tmpDst, rad * 0.5f, rad * 0.5f, p);
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth((isHuman ? 2.2f : 1.7f) * uiScale);
        p.setColor(isHuman ? 0xFFFFFFFF : 0xFF080E18); tmpDst.set(l, t, l + barW, bottomY);
        c.drawRoundRect(tmpDst, rad, rad, p);
        float nextY = t;
        if (settings.showHealthNum) {
            String num = Integer.toString((int) Math.ceil(Math.max(0f, f.hp)));
            float ts = (isHuman ? 13.5f : 11f) * uiScale, ty = t - 3.5f * uiScale;
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(ts); p.setFakeBoldText(true);
            p.setStrokeJoin(Paint.Join.ROUND); p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.2f * uiScale); p.setColor(0xFF080E18); c.drawText(num, cx, ty, p);
            p.setStyle(Paint.Style.FILL); p.setColor(isHuman ? 0xFFFFFFFF : 0xFFE2E8F0); c.drawText(num, cx, ty, p);
            nextY = ty - ts * 0.92f;
        }
        return nextY;
    }

    private void drawPlayerChevronBadge(Canvas c, Paint p, Fighter f, int humanCount, float cx, float baseY, float uiScale) {
        int accent = getPlayerHighlightColor(f.slot);
        float tipY = baseY + (float) Math.sin(timeSec * 6.5f + f.slot * 1.3f) * 4.2f * uiScale;
        float cw = 9.5f * uiScale, ch = 9.0f * uiScale;
        sharedPath.reset();
        sharedPath.moveTo(cx, tipY);
        sharedPath.lineTo(cx - cw, tipY - ch);
        sharedPath.lineTo(cx, tipY - ch * 0.62f);
        sharedPath.lineTo(cx + cw, tipY - ch);
        sharedPath.close();
        p.setStrokeJoin(Paint.Join.ROUND); p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.0f * uiScale); p.setColor(0xFF080E18); c.drawPath(sharedPath, p);
        p.setStyle(Paint.Style.FILL); p.setColor(accent); c.drawPath(sharedPath, p);
        String tag = getPlayerBadgeLabel(f.slot, humanCount);
        float ts = 14.5f * uiScale;
        p.setTextSize(ts); p.setFakeBoldText(true); p.setTextAlign(Paint.Align.CENTER);
        float pillW = Math.max(36f * uiScale, p.measureText(tag) + 14f * uiScale), pillH = 20f * uiScale;
        float pillB = tipY - ch - 3f * uiScale, pillT = pillB - pillH, pillR = pillH * 0.5f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xEB071426);
        tmpDst.set(cx - pillW * 0.5f, pillT, cx + pillW * 0.5f, pillB); c.drawRoundRect(tmpDst, pillR, pillR, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * uiScale); p.setColor(accent); c.drawRoundRect(tmpDst, pillR, pillR, p);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        c.drawText(tag, cx, (pillT + pillB) * 0.5f - (p.ascent() + p.descent()) * 0.5f, p);
    }

    private void drawPortal(Canvas c, Paint p, float x, float y, int col) {
        Bitmap pBmp = SpriteBank.getPortalRing();
        if (pBmp != null && !pBmp.isRecycled()) {
            int cell = pBmp.getHeight();
            int fIdx = ((int) (timeSec * 12f)) & 3;
            tmpSrc.set(fIdx * cell, 0, (fIdx + 1) * cell, cell);
            tmpDst.set(x - 42f, y - 62f, x + 42f, y + 62f);
            c.drawBitmap(pBmp, tmpSrc, tmpDst, p);
            return;
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7f); p.setColor(col);
        c.drawOval(x - 24f, y - 48f, x + 24f, y + 48f, p);
    }

    private static float wrapAngle(float a) {
        if (!Float.isFinite(a)) return 0f;
        float twoPi = (float) (2.0 * Math.PI);
        a = a % twoPi;
        if (a > (float) Math.PI) a -= twoPi;
        if (a < -(float) Math.PI) a += twoPi;
        return a;
    }

    private static float pointSegDist(float px, float py, float x1, float y1, float x2, float y2) {
        float dx = x2 - x1, dy = y2 - y1;
        float len2 = dx * dx + dy * dy;
        if (len2 < 0.001f) return (float) Math.hypot(px - x1, py - y1);
        float t = Math.max(0f, Math.min(1f, ((px - x1) * dx + (py - y1) * dy) / len2));
        return (float) Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    private static float segDist(float ax1, float ay1, float ax2, float ay2,
                                 float bx1, float by1, float bx2, float by2) {
        float d1 = pointSegDist(ax1, ay1, bx1, by1, bx2, by2);
        float d2 = pointSegDist(ax2, ay2, bx1, by1, bx2, by2);
        float d3 = pointSegDist(bx1, by1, ax1, ay1, ax2, ay2);
        float d4 = pointSegDist(bx2, by2, ax1, ay1, ax2, ay2);
        return Math.min(Math.min(d1, d2), Math.min(d3, d4));
    }

    public void onBossFootstep(float fx, float fy) {
        sfx.play(SoundSynth.SFX_HEAVY, 0.42f);
        shakeMag = Math.max(shakeMag, 2.8f);
        spawnBurst(fx, fy, 7, 0xFFCBD5E1, 130f);
        spawnSpriteVfx(SpriteBank.VFX_DUST_SPARKS, fx, fy, 0f, 118f, 0.28f);
    }
    public void executeBossCleaveHit(Fighter boss, Fighter target, int phase) {
        sfx.play(SoundSynth.SFX_HEAVY, 1.0f); shakeMag = Math.max(shakeMag, 10f);
        spawnSpriteVfx(SpriteBank.VFX_EXTERMINATION_SLASH, boss.x + boss.facing * 85f, boss.y - 18f, boss.facing >= 0f ? 0f : 3.1416f, 250f, 0.28f);
        if (target == null || !target.alive) return;
        float dx = target.x - boss.x, dy = target.y - boss.y;
        if (Math.abs(dx) < 195f && Math.abs(dy) < 130f && dx * boss.facing >= -40f) {
            if (target.parryTimer > 0f) {
                bossController.addPosture(0f, true); hitstopTimer = 0.14f; shakeMag = Math.max(shakeMag, 14f);
                sfx.play(SoundSynth.SFX_CLASH, 1.0f); spawnText(boss.x, boss.y - 115f, "PARRIED! STAGGER!", 0xFF4ADE80, 2);
                return;
            }
            applyDamage(target, boss.slot, (phase <= 1) ? 18f : (phase == 2 ? 21f : 24f), boss.facing * 520f, -240f, 0xFFEF4444);
        }
    }
    public void executeBossGroundSlam(Fighter boss, int phase) {
        sfx.play(SoundSynth.SFX_HEAVY, 1.0f); shakeMag = Math.max(shakeMag, 13f);
        float dmg = (phase <= 1) ? 15f : (phase == 2 ? 18f : 21f);
        float spd = (phase >= 3) ? 620f : 540f;
        float groundY = boss.y + 34f * boss.bodyScale;
        spawnProj(PR_SHOCKWAVE, boss.slot, boss.teamId, boss.x - 45f, groundY, -spd, 0f, 52f, dmg, 1.15f, 0xFFF59E0B);
        spawnProj(PR_SHOCKWAVE, boss.slot, boss.teamId, boss.x + 45f, groundY,  spd, 0f, 52f, dmg, 1.15f, 0xFFF59E0B);
        spawnBurst(boss.x, groundY, 18, 0xFFF59E0B, 340f);
    }
    public void executeBossLungeHit(Fighter boss, Fighter target, int phase) {
        sfx.play(SoundSynth.SFX_SLASH, 1.0f); shakeMag = Math.max(shakeMag, 9f);
        if (target == null || !target.alive) return;
        if (target.parryTimer > 0f) {
            bossController.addPosture(0f, true); sfx.play(SoundSynth.SFX_CLASH, 1.0f);
            spawnText(boss.x, boss.y - 115f, "LUNGE PARRIED!", 0xFF4ADE80, 2); return;
        }
        applyDamage(target, boss.slot, (phase >= 3) ? 20f : 16f, boss.facing * 560f, -210f, 0xFFDC2626);
    }
    public void executeBossAdaptRoar(Fighter boss, Fighter target, int phase) {
        sfx.play(SoundSynth.SFX_MAHORAGA_WHEEL, 1.0f); shakeMag = Math.max(shakeMag, 9f);
        spawnSpriteVfx(SpriteBank.VFX_ADAPT_PULSE, boss.x, boss.y - 30f, 0f, 300f, 0.42f);
        spawnText(boss.x, boss.y - 110f, "ADAPTATION!", 0xFFFDE047, 1);
        if (target != null && target.alive) {
            float dmg = (phase >= 3) ? 19f : 15f;
            spawnProj(PR_DELAY_SLASH, boss.slot, boss.teamId, target.x - 55f, target.y, 0f, 0f, 76f, dmg, 0.85f, 0xFFDC2626);
            spawnProj(PR_DELAY_SLASH, boss.slot, boss.teamId, target.x + 75f, target.y, 0f, 0f, 76f, dmg, 0.85f, 0xFFF59E0B);
        }
    }
}
