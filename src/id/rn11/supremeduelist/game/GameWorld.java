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
    private final MahoragaBrain[] mahoragaBrains = new MahoragaBrain[4];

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
    public final int[] upgradeChoices = new int[3];
    public static final String[] UPGRADE_NAMES = {
        "+25% Damage", "+35 Max HP & Heal", "Skill CD -20%", "Vampiric +6 HP/Hit", "Giant Weapon"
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

    // Zero-GC Floating Combat Text Pool
    private final float[] txX = new float[MAX_TEXTS];
    private final float[] txY = new float[MAX_TEXTS];
    private final float[] txLife = new float[MAX_TEXTS];
    private final int[] txCol = new int[MAX_TEXTS];
    private final String[] txStr = new String[MAX_TEXTS];
    private int txCursor = 0;

    private int rng = 0x1337C0DE;
    private final Path sharedPath = new Path();
    private final Rect tmpSrc = new Rect();
    private final RectF tmpDst = new RectF();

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
            fighters[i].weaponId = (i * 3) % WeaponDef.ALL.length;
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
            fighters[i].dmgMul = 1f;
            fighters[i].cdMul = 1f;
            fighters[i].vampiric = false;
            fighters[i].bodyScale = 1f;
            fighters[i].weaponScale = 1f;
            mahoragaBrains[i].resetMatch(false);
        }
        soccerScoreL = 0;
        soccerScoreR = 0;
        survivalWave = 1;
        waitingUpgrade = false;
        resetRound();
    }

    public void resetRound() {
        timeSec = 0f;
        roundTimer = 0f;
        hitstopTimer = 0f;
        slowMoTimer = 0f;
        shakeMag = 0f;
        roundOver = false;
        roundEndTimer = 0f;
        winnerText = "";
        conveyorDir = 1f;
        randomGravSign = 1f;
        mutateTimer = 0f;
        clearPools();

        if (gameMode == MODE_SOCCER) {
            arena = ArenaDef.createSoccer();
        } else if (gameMode == MODE_SURVIVAL) {
            arena = ArenaDef.createSurvival();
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
        if (gameMode == MODE_1P || gameMode == MODE_2P) {
            pCount = 2;
        } else if (gameMode == MODE_SURVIVAL) {
            pCount = (activePlayerCount >= 2 && !fighters[1].isCpu) ? 2 : 1;
        } else if (gameMode == MODE_DOUBLE_TROUBLE) {
            pCount = 4;
            team2v2 = true;
        } else if (gameMode == MODE_SOCCER) {
            pCount = Math.max(2, Math.min(4, activePlayerCount));
        } else {
            pCount = Math.max(2, Math.min(4, activePlayerCount));
        }

        int sameWeaponId = fighters[0].weaponId;
        for (int i = 0; i < pCount; i++) {
            Fighter f = fighters[i];
            f.active = true;
            if (gameMode == MODE_1P) f.isCpu = (i > 0);
            else if (gameMode == MODE_2P) f.isCpu = false;

            if (gameMode == MODE_SURVIVAL) {
                f.teamId = 0; // Co-op!
            } else if (team2v2 || gameMode == MODE_SOCCER || gameMode == MODE_DOUBLE_TROUBLE) {
                f.teamId = (i % 2 == 0) ? 0 : 1;
            } else {
                f.teamId = i; // FFA
            }

            if (settings.battleMode == Settings.BM_SAME_WEAPON) {
                f.weaponId = sameWeaponId;
            }

            float[] sp = arena.spawns[i % arena.spawns.length];
            float face = (sp[0] < ArenaDef.WORLD_W * 0.5f) ? 1f : -1f;
            float baseHp = settings.oneHitKo ? 1f : (gameMode == MODE_SURVIVAL ? 140f : 100f);
            f.weaponScale = (settings.battleMode == Settings.BM_GIANT_WEAPON) ? 1.85f : 1f;
            f.bodyScale = 1f;
            f.reset(sp[0], sp[1], face, baseHp);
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

        camX = ArenaDef.WORLD_W * 0.5f;
        camY = ArenaDef.WORLD_H * 0.5f;
        camZoom = 1f;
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
        spawnText(800f, 260f, "WAVE " + wave, 0xFFC084FC);
    }

    public void applySurvivalUpgrade(int choiceIdx) {
        int upg = upgradeChoices[choiceIdx % 3];
        for (int i = 0; i < 4; i++) {
            Fighter f = fighters[i];
            if (!f.active) continue;
            switch (upg) {
                case 0: f.dmgMul += 0.25f; break;
                case 1: f.maxHp += 35f; f.hp = f.maxHp; break;
                case 2: f.cdMul *= 0.80f; break;
                case 3: f.vampiric = true; break;
                case 4: f.weaponScale = Math.min(2.0f, f.weaponScale + 0.35f); break;
            }
            if (!f.alive) {
                f.alive = true;
                f.hp = f.maxHp * 0.7f;
                f.x = 800f; f.y = 400f; f.vx = 0; f.vy = 0;
            }
        }
        waitingUpgrade = false;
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
        if (waitingUpgrade) return;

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
        roundTimer += dt;

        // Battle Mode special global timers
        if (settings.battleMode == Settings.BM_RANDOM_GRAVITY) {
            randomGravSign = (((int) (roundTimer / 5f)) % 2 == 0) ? 1f : -0.55f;
        } else {
            randomGravSign = 1f;
        }
        if (settings.battleMode == Settings.BM_MUTATE) {
            mutateTimer += dt;
            if (mutateTimer > 4.5f) {
                mutateTimer = 0f;
                for (int i = 0; i < 4; i++) {
                    if (!fighters[i].active) continue;
                    fighters[i].bodyScale = 0.75f + rand01() * 0.75f;
                    fighters[i].weaponScale = 0.8f + rand01() * 1.1f;
                }
                spawnText(800f, 220f, "MUTATE!", 0xFF22C55E);
            }
        }

        // Conveyor direction flip every 7s
        conveyorDir = (((int) (roundTimer / 7f)) % 2 == 0) ? 1f : -1f;

        // Rising Acid / Sudden Death
        if (arena.hazardType == ArenaDef.HAZ_ACID && roundTimer > 8f) {
            hazardY = Math.max(410f, arena.baseHazardY - (roundTimer - 8f) * 14f);
        } else if (settings.suddenDeath && roundTimer > 22f && gameMode != MODE_SOCCER) {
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
        if (f.freezeTimer > 0f) f.freezeTimer -= dt;
        if (f.stunTimer > 0f) f.stunTimer -= dt;
        if (f.slipTimer > 0f) f.slipTimer -= dt;
        if (f.gojoInfinityCd > 0f) f.gojoInfinityCd -= dt;
        if (f.undyingTimer > 0f) f.undyingTimer -= dt;

        // Character Passives (when enabled)
        if (settings.charPassives && f.alive && !f.isZombie) {
            if (f.charId == 4) { // Naruto Chakra Regen
                f.regenTimer += dt;
                if (f.regenTimer >= 4f) {
                    f.regenTimer = 0f;
                    f.hp = Math.min(f.maxHp, f.hp + f.maxHp * 0.02f);
                }
            }
        }
        if (f.bleedTimer > 0f && f.alive) {
            f.bleedTimer -= dt;
            f.hp -= 4f * dt;
            if (f.hp <= 0f) killFighter(f, -1);
        }

        // Auto-charge weapon skill
        WeaponDef w = WeaponDef.get(f.weaponId);
        float passiveCd = (settings.charPassives && f.charId == 14) ? 0.88f : 1f;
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
            f.shieldEnergy = Math.min(1f, f.shieldEnergy + dt * 0.35f);
        }

        // Trigger skill on classic outer-rim release or dedicated button
        if (canAct && f.skillCharge >= 1f) {
            boolean releasedOuter = (!f.inActive && f.prevInActive && f.peakMag > 0.72f && (!settings.dedicatedSkillBtn || f.isCpu));
            if (f.triggerSkillReq || releasedOuter) {
                f.triggerSkillReq = false;
                castWeaponSkill(f, f.lastDirX, f.lastDirY);
            }
        }
        f.triggerSkillReq = false;

        if (f.inActive && mag > 0.18f) {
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
        if (settings.charPassives && f.charId == 11) grav *= 0.88f; // Astronaut

        if (canAct && mag > 0.12f) {
            float speed = f.isZombie ? (260f + survivalWave * 14f) : 450f;
            if (settings.charPassives && f.charId == 0) speed *= 1.15f; // Goku Instant Dash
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
                if (settings.charPassives && f.charId == 8) jumpV *= 1.12f; // Shadow Ninja
                if (!f.onGround) f.airJumpsLeft--;
                f.vy = jumpV;
                f.onGround = false;
                f.jumpCooldown = 0.28f;
                spawnBurst(f.x, f.y + 40f, 5, 0xFF94A3B8, 120f);
            }
        } else {
            f.weaponAngVel *= 0.85f;
        }

        // Apply gravity & air/ground drag
        f.vy += grav * localDt;
        float drag = (f.slipTimer > 0f) ? 0.996f : (f.onGround ? 0.88f : 0.988f);
        f.vx *= (float) Math.pow(drag, localDt * 60f);
        if (settings.gravityMode == Settings.GRAV_ZERO) {
            f.vy *= (float) Math.pow(0.95f, localDt * 60f);
        }

        float prevY = f.y;
        f.x += f.vx * localDt;
        f.y += f.vy * localDt;

        // World walls
        if (f.x < 40f) { f.x = 40f; f.vx = Math.abs(f.vx) * 0.5f; }
        if (f.x > ArenaDef.WORLD_W - 40f) { f.x = ArenaDef.WORLD_W - 40f; f.vx = -Math.abs(f.vx) * 0.5f; }
        if (f.y < 40f) { f.y = 40f; f.vy = Math.abs(f.vy) * 0.4f; }

        // Platform collisions
        f.onGround = false;
        float footOffset = 44f * f.bodyScale;
        for (ArenaDef.Platform pl : arena.platforms) {
            if (pl.broken) continue;
            if (f.x + 18f > pl.x && f.x - 18f < pl.x + pl.w) {
                // Landing on top
                if (f.vy >= 0f && prevY + footOffset <= pl.y + 22f && f.y + footOffset >= pl.y) {
                    f.y = pl.y - footOffset;
                    if (pl.type == ArenaDef.PLAT_BOUNCE) {
                        f.vy = Math.max(-920f, -Math.abs(f.vy) * 1.25f - 460f);
                        f.onGround = false;
                        sfx.play(SoundSynth.SFX_BOUNCE, 0.7f);
                        spawnBurst(f.x, pl.y, 8, 0xFFF0ABFC, 180f);
                    } else if (settings.charPassives && f.charId == 3 && Math.abs(f.vy) > 480f) {
                        // Luffy Gear 5 rubber bounce
                        f.vy = -f.vy * 0.55f;
                        f.onGround = false;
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

        // Lava / Acid / Water / Void hazard
        if (f.alive && f.y + footOffset > hazardY) {
            if (settings.instantKo || arena.hazardType == ArenaDef.HAZ_VOID) {
                spawnBurst(f.x, hazardY, 24, 0xFFF97316, 360f);
                killFighter(f, -1);
            } else {
                // Classic Supreme Instant KO OFF: bounce + DoT so player can clutch recover!
                f.vy = -520f;
                f.airJumpsLeft = 1;
                f.hazardTick += dt;
                applyDamage(f, -1, 18f, 0f, -460f, 0xFFF97316);
                spawnBurst(f.x, hazardY, 10, 0xFFF97316, 200f);
            }
        }

        f.updateRagdollPose(localDt, timeSec, bootsFight);
    }

    private void castWeaponSkill(Fighter f, float dx, float dy) {
        if (Math.hypot(dx, dy) < 0.1f) { dx = f.facing; dy = 0f; }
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
                f.x = Math.max(80f, Math.min(ArenaDef.WORLD_W - 80f, f.x + dx * 280f));
                f.y = Math.max(80f, Math.min(hazardY - 70f, f.y + dy * 220f));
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
                        if (settings.charPassives && b.charId == 12) b.hp = Math.min(b.maxHp, b.hp + b.maxHp * 0.04f);
                        continue;
                    }
                }

                // Weapon vs Head (1.5x Crit!) or Body
                float dHead = pointSegDist(b.nx[Fighter.N_HEAD], b.ny[Fighter.N_HEAD], ax1, ay1, ax2, ay2);
                float dBody = pointSegDist(b.nx[Fighter.N_PELVIS], b.ny[Fighter.N_PELVIS], ax1, ay1, ax2, ay2);
                float headR = (settings.bigHead ? 30f : 19f) * b.bodyScale;
                boolean isCrit = dHead < headR + 10f;
                if (isCrit || dBody < 32f * b.bodyScale) {
                    WeaponDef w = WeaponDef.get(a.weaponId);
                    float baseDmg = a.isZombie ? 12f : (bootsFight ? 16f : w.damage);
                    float dmg = baseDmg * a.dmgMul * (isCrit ? 1.5f : 1f);
                    if (settings.charPassives) {
                        if (a.charId == 13) dmg *= (1f + 0.18f * (1f - a.hp / Math.max(1f, a.maxHp))); // Spartan
                        if (a.charId == 6 && a.skillCharge >= 1f) dmg *= 1.15f; // Vergil
                        if (b.charId == 9) dmg *= 0.90f; // Cyber Mecha
                    }

                    float kb = (bootsFight ? 780f : w.knockback) * (isCrit ? 1.25f : 1f);
                    if (settings.charPassives && a.charId == 1) kb *= 1.18f; // Saitama
                    if (settings.charPassives && b.charId == 7) kb *= 0.80f; // JoJo poise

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
                    if (settings.charPassives && a.charId == 5) b.bleedTimer = 2.5f; // Sukuna bleed
                    if (w.id == 8) b.freezeTimer = Math.max(b.freezeTimer, 1.1f); // Ice Lance
                    if (w.id == 9) b.stunTimer = Math.max(b.stunTimer, 0.45f); // Lightning Whip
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

    private void applyDamage(Fighter target, int attackerSlot, float dmg, float kvx, float kvy, int burstCol) {
        if (!target.alive) return;
        dmg *= settings.damageMul;
        if (settings.oneHitKo && !target.isZombie) dmg = target.maxHp + 10f;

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
        spawnText(target.x, target.y - 48f, "-" + (int) Math.max(1, dmg), burstCol);

        // Skeleton King Undying Will
        if (target.hp <= 0f && settings.charPassives && target.charId == 10 && !target.undyingUsed) {
            target.undyingUsed = true;
            target.undyingTimer = 1.2f;
            target.hp = 1f;
            spawnText(target.x, target.y - 70f, "UNDYING!", 0xFFFACC15);
            return;
        }
        if (target.undyingTimer > 0f && target.hp < 1f) {
            target.hp = 1f;
            return;
        }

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
                    // Explode Domain Slash!
                    spawnBurst(prX[i], prY[i], 20, prCol[i], 360f);
                    sfx.play(SoundSynth.SFX_SLASH, 1f);
                    for (int j = 0; j < MAX_FIGHTERS; j++) {
                        Fighter f = fighters[j];
                        if (!f.active || !f.alive || f.teamId == prTeam[i]) continue;
                        if (Math.hypot(f.x - prX[i], f.y - prY[i]) < prRadius[i]) {
                            applyDamage(f, prOwner[i], prDmg[i], (f.x - prX[i]) * 7f, -380f, prCol[i]);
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
                prVy[i] += 1100f * dt;
                prX[i] += prVx[i] * dt;
                prY[i] += prVy[i] * dt;
                for (ArenaDef.Platform pl : arena.platforms) {
                    if (!pl.broken && prX[i] > pl.x && prX[i] < pl.x + pl.w && prY[i] >= pl.y - 10f && prY[i] <= pl.y + 18f) {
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
                    // Pulls BOTH players (chaos!)
                    float dx = prX[i] - f.x, dy = prY[i] - f.y;
                    float d = (float) Math.hypot(dx, dy);
                    if (d > 10f && d < 360f) {
                        f.vx += (dx / d) * 920f * dt;
                        f.vy += (dy / d) * 920f * dt;
                    }
                    continue;
                }
                if (type == PR_CHRONO) {
                    if (f.slot != prOwner[i] && Math.hypot(f.x - prX[i], f.y - prY[i]) < prRadius[i]) {
                        f.timeSlowTimer = Math.max(f.timeSlowTimer, 0.25f);
                    }
                    continue;
                }
                if (type == PR_BANANA) {
                    // Friendly-fire banana peels!
                    if (prLife[i] < 5.5f && Math.hypot(f.x - prX[i], (f.y + 34f) - prY[i]) < 32f) {
                        f.slipTimer = 2.0f;
                        f.stunTimer = 0.65f;
                        f.vx += (f.vx >= 0 ? 520f : -520f);
                        f.vy = -260f;
                        spawnText(f.x, f.y - 50f, "SLIP!", 0xFFFACC15);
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
                    if (pointSegDist(f.x, f.y, prX[i], prY[i], bx2, by2) < prRadius[i] + 24f) {
                        applyDamage(f, prOwner[i], prDmg[i], prVx[i] * 780f, prVy[i] * 480f - 180f, prCol[i]);
                    }
                } else if (type != PR_DELAY_SLASH) {
                    if (Math.hypot(f.x - prX[i], f.y - prY[i]) < prRadius[i] + 28f) {
                        if (f.parryTimer > 0f) {
                            // Uno Reverse reflects projectile!
                            prTeam[i] = f.teamId;
                            prOwner[i] = f.slot;
                            prVx[i] = -prVx[i] * 1.3f;
                            prVy[i] = -prVy[i] * 1.3f;
                            prDmg[i] *= 1.4f;
                            f.parryTimer = 0f;
                            spawnText(f.x, f.y - 55f, "REFLECT!", 0xFF22C55E);
                            sfx.play(SoundSynth.SFX_CLASH, 1f);
                            continue;
                        }
                        if (settings.charPassives && f.charId == 15 && rand01() < 0.12f) {
                            spawnText(f.x, f.y - 55f, "GLITCH!", 0xFF00E5FF);
                            continue;
                        }
                        float dir = (prVx[i] >= 0) ? 1f : -1f;
                        applyDamage(f, prOwner[i], prDmg[i], dir * 560f, -280f, prCol[i]);
                        if (prCol[i] == 0xFF7DD3FC) f.freezeTimer = 1.4f;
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
            ballVy += 1120f * dt;
            ballX += ballVx * dt;
            ballY += ballVy * dt;
            ballVx *= (float) Math.pow(0.99f, dt * 60f);

            // Floor & ceiling
            if (ballY > 714f) { ballY = 714f; ballVy = -Math.abs(ballVy) * 0.78f; }
            if (ballY < 176f) { ballY = 176f; ballVy = Math.abs(ballVy) * 0.78f; }
            // Upper side walls (goal opening is y = 450..740)
            if (ballY < 450f) {
                if (ballX < 140f) { ballX = 140f; ballVx = Math.abs(ballVx) * 0.85f; }
                if (ballX > 1460f) { ballX = 1460f; ballVx = -Math.abs(ballVx) * 0.85f; }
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

            // Goal check!
            if (ballX < 70f) {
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
    }

    private void bounceBallOffCircle(float cx, float cy, float r) {
        float dx = ballX - cx, dy = ballY - cy;
        float d = (float) Math.hypot(dx, dy);
        if (d < r + 24f && d > 0.1f) {
            ballVx = (dx / d) * 620f;
            ballVy = (dy / d) * 520f - 140f;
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

        if (zombiesRemaining > 0 && aliveZombies < 5) {
            zombieSpawnTimer -= dt;
            if (zombieSpawnTimer <= 0f) {
                zombieSpawnTimer = Math.max(0.65f, 1.8f - survivalWave * 0.1f);
                for (int i = 4; i < MAX_FIGHTERS; i++) {
                    if (!fighters[i].active) {
                        Fighter z = fighters[i];
                        z.active = true;
                        z.isCpu = true;
                        z.isZombie = true;
                        z.teamId = 99;
                        z.zombieType = randInt(3);
                        z.charId = (z.zombieType == 1) ? 10 : (z.zombieType == 2 ? 12 : 8);
                        z.headId = z.charId; z.bodyId = z.charId; z.capeId = z.charId;
                        z.color = (z.zombieType == 0) ? 0xFF4ADE80 : (z.zombieType == 1 ? 0xFFE2E8F0 : 0xFFF97316);
                        z.weaponId = (z.zombieType == 0) ? 0 : (z.zombieType == 1 ? 6 : 11);
                        z.aiLevel = Math.min(3, survivalWave / 3);
                        float sx = (rand01() < 0.5f) ? 310f : 1290f;
                        z.reset(sx, 360f, sx < 800f ? 1f : -1f, 45f + survivalWave * 14f);
                        zombiesRemaining--;
                        break;
                    }
                }
            }
        } else if (zombiesRemaining == 0 && aliveZombies == 0) {
            // Wave Clear -> Roguelike Upgrade Picker!
            waitingUpgrade = true;
            upgradeChoices[0] = randInt(UPGRADE_NAMES.length);
            upgradeChoices[1] = (upgradeChoices[0] + 1 + randInt(2)) % UPGRADE_NAMES.length;
            upgradeChoices[2] = (upgradeChoices[1] + 1 + randInt(2)) % UPGRADE_NAMES.length;
            sfx.play(SoundSynth.SFX_GOAL, 0.9f);
        }
    }

    private void checkStandardRoundEnd() {
        int lastTeam = -1;
        int teamsAlive = 0;
        int winnerSlot = -1;
        for (int i = 0; i < 4; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive) continue;
            if (f.teamId != lastTeam) {
                teamsAlive++;
                lastTeam = f.teamId;
                winnerSlot = i;
            }
        }
        if (teamsAlive <= 1) {
            roundOver = true;
            if (teamsAlive == 0) {
                winnerText = "DOUBLE KO!";
                winnerColor = 0xFFFACC15;
            } else {
                Fighter w = fighters[winnerSlot];
                w.wins++;
                w.streak++;
                for (int i = 0; i < 4; i++) if (i != winnerSlot && fighters[i].teamId != w.teamId) fighters[i].streak = 0;
                if (gameMode == MODE_1P && winnerSlot == 0 && fighters[1].aiLevel >= 2) {
                    settings.winStreakHardCpu++;
                    settings.save();
                }
                if (team2v2 || gameMode == MODE_DOUBLE_TROUBLE) {
                    winnerText = (w.teamId == 0) ? "TEAM CYAN WINS!" : "TEAM RED WINS!";
                    winnerColor = (w.teamId == 0) ? 0xFF00E5FF : 0xFFFF2E93;
                } else {
                    winnerText = (w.isCpu ? "CPU " : "P") + (winnerSlot + 1) + " (" + CharacterDef.get(w.charId).name + ") WINS!";
                    winnerColor = w.color;
                }
            }
            for (int i = 0; i < 4; i++) {
                Fighter mf = fighters[i];
                if (mf.active && mf.isCpu && mf.aiLevel == Settings.AI_MAHORAGA && gameMode != MODE_SOCCER) {
                    boolean won = (teamsAlive == 1 && mf.teamId == fighters[winnerSlot].teamId);
                    boolean selfKo = (!won && mf.y + 44f * mf.bodyScale >= hazardY - 30f && mf.hitCooldown <= 0f);
                    int gen = mahoragaBrains[i].onRoundEnd(won, selfKo);
                    if (gen > 0) {
                        spawnText(ArenaDef.WORLD_W * 0.5f, 220f, "MAHORAGA EVOLVED (GEN " + gen + ")", 0xFFFACC15);
                    }
                }
            }
        }
    }

    private void updateAi(float dt) {
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive || !f.isCpu) continue;
            if (f.aiLevel == Settings.AI_MAHORAGA && f.slot < 4 && gameMode != MODE_SOCCER) {
                Fighter enemy = findNearestEnemy(f);
                MahoragaBrain brain = mahoragaBrains[f.slot];
                boolean wheelTurned = brain.step(this, f, enemy, dt,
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

            // Priority 1: Edge / Hazard Avoidance!
            if (f.y > hazardY - 190f || f.x < 240f || f.x > ArenaDef.WORLD_W - 240f) {
                float toCenter = (ArenaDef.WORLD_W * 0.5f - f.x);
                f.inX = Math.max(-1f, Math.min(1f, toCenter / 180f));
                f.inY = -0.92f; // Jump back to safety!
                if (f.skillCharge >= 1f && f.y > hazardY - 140f) f.triggerSkillReq = true;
                continue;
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
        float bestD = 999999f;
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter o = fighters[i];
            if (!o.active || !o.alive || o.teamId == me.teamId) continue;
            float d = (float) Math.hypot(o.x - me.x, o.y - me.y);
            if (d < bestD) { bestD = d; best = o; }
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
        int idx = txCursor;
        txCursor = (txCursor + 1) % MAX_TEXTS;
        txX[idx] = x; txY[idx] = y;
        txLife[idx] = 0.85f;
        txCol[idx] = col;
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
            txY[i] -= 52f * dt;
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
        if (!settings.dynamicCamera || gameMode == MODE_SOCCER) {
            camX += (ArenaDef.WORLD_W * 0.5f - camX) * Math.min(1f, dt * 6f);
            camY += (ArenaDef.WORLD_H * 0.5f - camY) * Math.min(1f, dt * 6f);
            camZoom += (1.0f - camZoom) * Math.min(1f, dt * 6f);
            return;
        }
        float minX = 9999f, maxX = -9999f, minY = 9999f, maxY = -9999f;
        int cnt = 0;
        for (int i = 0; i < 4; i++) {
            Fighter f = fighters[i];
            if (!f.active || !f.alive) continue;
            if (f.x < minX) minX = f.x;
            if (f.x > maxX) maxX = f.x;
            if (f.y < minY) minY = f.y;
            if (f.y > maxY) maxY = f.y;
            cnt++;
        }
        if (cnt == 0) return;
        float tx = (minX + maxX) * 0.5f;
        float ty = (minY + maxY) * 0.5f;
        float spanX = Math.max(580f, (maxX - minX) + 460f);
        float spanY = Math.max(380f, (maxY - minY) + 340f);
        float tZoom = Math.min(ArenaDef.WORLD_W / spanX, ArenaDef.WORLD_H / spanY);
        tZoom = Math.max(0.88f, Math.min(slowMoTimer > 0f ? 1.42f : 1.25f, tZoom));
        float rate = (tZoom < camZoom) ? 8.5f : 3.4f; // Fast zoom-out, smooth zoom-in
        camX += (tx - camX) * Math.min(1f, dt * 6f);
        camY += (ty - camY) * Math.min(1f, dt * 6f);
        camZoom += (tZoom - camZoom) * Math.min(1f, dt * rate);
    }

    public void render(Canvas c, Paint p, int viewW, int viewH) {
        // 100% Non-AI Code-Baked Arena Backdrop with Smooth 0.25x Parallax
        Bitmap arenaBg = SpriteBank.getArena(arena.id);
        if (arenaBg != null && !arenaBg.isRecycled()) {
            float bgScale = Math.max(viewW / (float) arenaBg.getWidth(), viewH / (float) arenaBg.getHeight()) * 1.12f;
            float dw = arenaBg.getWidth() * bgScale;
            float dh = arenaBg.getHeight() * bgScale;
            float parX = (ArenaDef.WORLD_W * 0.5f - camX) * 0.12f;
            float parY = (ArenaDef.WORLD_H * 0.5f - camY) * 0.08f;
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

        // Platforms (Textured 100% Non-AI Beams with Procedural Fallback)
        for (ArenaDef.Platform pl : arena.platforms) {
            if (pl.broken) continue;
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

        // Lava / Acid / Water Hazard
        if (arena.hazardType != ArenaDef.HAZ_VOID) {
            int hc = (arena.hazardType == ArenaDef.HAZ_LAVA) ? 0xDDFF4500
                   : (arena.hazardType == ArenaDef.HAZ_ACID ? 0xDD22C55E : 0xCC0284C7);
            p.setStyle(Paint.Style.FILL);
            p.setColor(hc);
            c.drawRect(-400, hazardY, 2000, 1200, p);
            p.setColor(0xFFFFFFFF);
            p.setStrokeWidth(3f);
            c.drawLine(-400, hazardY, 2000, hazardY, p);
        }

        // Projectiles & Special Zones
        for (int i = 0; i < MAX_PROJ; i++) {
            if (!prActive[i]) continue;
            int t = prType[i];
            if (t == PR_BEAM) {
                float bx2 = prX[i] + prVx[i] * 950f;
                float by2 = prY[i] + prVy[i] * 950f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(prRadius[i] * 1.5f);
                p.setColor((prCol[i] & 0x00FFFFFF) | 0x77000000);
                c.drawLine(prX[i], prY[i], bx2, by2, p);
                p.setStrokeWidth(prRadius[i] * 0.6f);
                p.setColor(0xFFFFFFFF);
                c.drawLine(prX[i], prY[i], bx2, by2, p);
            } else if (t == PR_CHRONO || t == PR_DELAY_SLASH || t == PR_SHOCKWAVE) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(5f);
                p.setColor(prCol[i]);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
                p.setStyle(Paint.Style.FILL);
                p.setColor((prCol[i] & 0x00FFFFFF) | 0x22000000);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
            } else if (t == PR_BLACKHOLE) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF000000);
                c.drawCircle(prX[i], prY[i], prRadius[i] * 0.7f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(6f);
                p.setColor(prCol[i]);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(prCol[i]);
                c.drawCircle(prX[i], prY[i], prRadius[i], p);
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

        // Fighters
        boolean bootsFight = (settings.battleMode == Settings.BM_BOOTS_FIGHT);
        for (int i = 0; i < MAX_FIGHTERS; i++) {
            Fighter f = fighters[i];
            if (f.active && f.alive) {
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

        // Particles
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < MAX_PARTICLES; i++) {
            if (ptLife[i] <= 0f) continue;
            int a = (int) (255f * (ptLife[i] / Math.max(0.01f, ptMaxLife[i])));
            p.setColor((ptCol[i] & 0x00FFFFFF) | (a << 24));
            c.drawCircle(ptX[i], ptY[i], ptSize[i], p);
        }

        // Floating Combat Texts
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(30f);
        p.setFakeBoldText(true);
        for (int i = 0; i < MAX_TEXTS; i++) {
            if (txLife[i] <= 0f || txStr[i] == null) continue;
            int a = (int) (255f * Math.min(1f, txLife[i] * 1.4f));
            p.setColor((txCol[i] & 0x00FFFFFF) | (a << 24));
            c.drawText(txStr[i], txX[i], txY[i], p);
        }

        c.restore();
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
        while (a > Math.PI) a -= (float) (2 * Math.PI);
        while (a < -Math.PI) a += (float) (2 * Math.PI);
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
}
