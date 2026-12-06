package id.rn11.supremeduelist.game;

import id.rn11.supremeduelist.audio.SoundSynth;
import id.rn11.supremeduelist.content.SpriteBank;

/**
 * Wave 2 Real Boss Controller for Divine General Mahoraga (MODE_BOSS_FIGHT).
 * Replaces erratic normal-CPU movement with heavy 1.65x presence, slow intimidating
 * stalking gait (165/185/205 px/s), 65% super-armor, synced footstep thuds & dust,
 * 6 telegraphed attack states, and a Posture/Parry Stagger system.
 */
public final class BossController {
    public static final int ST_STALK           = 0;
    public static final int ST_OVERHEAD_CLEAVE = 1;
    public static final int ST_GROUND_SLAM     = 2;
    public static final int ST_PREDATORY_LUNGE = 3;
    public static final int ST_ADAPT_ROAR      = 4;
    public static final int ST_STAGGERED       = 5;

    public int state = ST_STALK;
    public float stateTimer = 0f;
    public float attackCooldown = 0.9f;
    public boolean hitDealtInState = false;
    public int lastWalkFootFrame = -1;
    public int patternCounter = 0;

    public float posture = 0f;
    public float maxPosture = 55f;

    public boolean telegraphActive = false;
    public float telegraphX = 0f;
    public float telegraphY = 0f;
    public float telegraphProgress = 0f;

    public int animId = SpriteBank.BOSS_ANIM_IDLE;
    public int animFrame = 0;
    private float walkCycle = 0f;
    private float idleCycle = 0f;

    public void resetMatch(int phase) {
        state = ST_STALK;
        stateTimer = 0f;
        attackCooldown = 1.0f;
        hitDealtInState = false;
        lastWalkFootFrame = -1;
        patternCounter = 0;
        posture = 0f;
        maxPosture = maxPostureForPhase(phase);
        telegraphActive = false;
        telegraphProgress = 0f;
        animId = SpriteBank.BOSS_ANIM_IDLE;
        animFrame = 0;
        walkCycle = 0f;
        idleCycle = 0f;
    }

    public static float maxPostureForPhase(int phase) {
        return (phase <= 1) ? 55f : (phase == 2 ? 65f : 75f);
    }

    public void onPhaseBreak(int newPhase) {
        maxPosture = maxPostureForPhase(newPhase);
        posture = 0f;
        enterState(ST_ADAPT_ROAR);
    }

    public boolean addPosture(float amount, boolean instantParry) {
        if (state == ST_STAGGERED) return false;
        if (instantParry) {
            posture = maxPosture;
            enterState(ST_STAGGERED);
            return true;
        }
        posture = Math.min(maxPosture, posture + amount);
        if (posture >= maxPosture) {
            enterState(ST_STAGGERED);
            return true;
        }
        return false;
    }

    public boolean isStaggered() {
        return state == ST_STAGGERED;
    }

    public String getStateLabel() {
        switch (state) {
            case ST_OVERHEAD_CLEAVE: return "OVERHEAD CLEAVE";
            case ST_GROUND_SLAM:     return "GROUND SLAM";
            case ST_PREDATORY_LUNGE: return "PREDATORY LUNGE";
            case ST_ADAPT_ROAR:      return "ADAPTATION ROAR";
            case ST_STAGGERED:       return "STAGGERED";
            default:                 return "STALKING";
        }
    }

    private void enterState(int next) {
        state = next;
        stateTimer = 0f;
        hitDealtInState = false;
        telegraphActive = false;
        telegraphProgress = 0f;
        lastWalkFootFrame = -1;
    }

    public void step(GameWorld world, Fighter boss, Fighter target, float dt, int phase) {
        maxPosture = maxPostureForPhase(phase);
        boss.inX = 0f;
        boss.inY = 0f;
        boss.inActive = false;
        boss.triggerSkillReq = false;
        boss.shieldActive = false;
        boss.bendingDown = false;

        if (target == null || !target.alive) {
            idleCycle += dt * 4f;
            animId = SpriteBank.BOSS_ANIM_IDLE;
            animFrame = ((int) idleCycle) % 4;
            syncToFighter(boss);
            return;
        }

        stateTimer += dt;
        float dx = target.x - boss.x;
        float dist = Math.abs(dx);
        float dirToTarget = (dx >= 0f) ? 1f : -1f;

        if (state == ST_STALK && posture > 0f) {
            posture = Math.max(0f, posture - dt * 3.5f);
        }

        switch (state) {
            case ST_STALK: {
                boss.facing = dirToTarget;
                boss.aimAngle = (boss.facing >= 0f) ? 0f : (float) Math.PI;
                attackCooldown -= dt;

                float walkSpeed = (phase <= 1) ? 165f : (phase == 2 ? 185f : 205f);
                if (dist > 132f) {
                    boss.vx = dirToTarget * walkSpeed;
                    walkCycle += dt * (phase >= 3 ? 7.2f : 6.2f);
                    int wf = ((int) walkCycle) % 6;
                    animId = SpriteBank.BOSS_ANIM_WALK;
                    animFrame = wf;
                    if ((wf == 1 || wf == 4) && wf != lastWalkFootFrame && boss.onGround) {
                        lastWalkFootFrame = wf;
                        world.onBossFootstep(boss.x, boss.y + 44f * boss.bodyScale);
                    }
                } else {
                    boss.vx *= 0.82f;
                    idleCycle += dt * 4.5f;
                    animId = SpriteBank.BOSS_ANIM_IDLE;
                    animFrame = ((int) idleCycle) % 4;
                }

                if (attackCooldown <= 0f) {
                    patternCounter++;
                    if (dist < 210f) {
                        if (patternCounter % 3 == 0) enterState(ST_GROUND_SLAM);
                        else enterState(ST_OVERHEAD_CLEAVE);
                    } else if (dist < 430f && phase >= 2 && patternCounter % 2 == 0) {
                        enterState(ST_PREDATORY_LUNGE);
                    } else if (phase >= 2 && patternCounter % 5 == 0) {
                        enterState(ST_ADAPT_ROAR);
                    } else if (dist < 320f) {
                        enterState(ST_GROUND_SLAM);
                    }
                }
                break;
            }

            case ST_OVERHEAD_CLEAVE: {
                animId = SpriteBank.BOSS_ANIM_CLEAVE;
                boss.vx *= 0.78f;
                if (stateTimer < 0.55f) {
                    boss.facing = dirToTarget;
                    animFrame = (stateTimer < 0.28f) ? 0 : 1;
                    telegraphActive = true;
                    telegraphX = boss.x + boss.facing * 95f;
                    telegraphY = boss.y + 42f * boss.bodyScale;
                    telegraphProgress = stateTimer / 0.55f;
                } else if (stateTimer < 0.73f) {
                    animFrame = (stateTimer < 0.64f) ? 2 : 3;
                    telegraphActive = false;
                    if (!hitDealtInState) {
                        hitDealtInState = true;
                        boss.vx = boss.facing * 240f;
                        world.executeBossCleaveHit(boss, target, phase);
                    }
                } else if (stateTimer < 1.28f) {
                    animFrame = (stateTimer < 1.00f) ? 4 : 5;
                    telegraphActive = false;
                } else {
                    attackCooldown = (phase >= 3) ? 0.62f : 0.85f;
                    enterState(ST_STALK);
                }
                break;
            }

            case ST_GROUND_SLAM: {
                animId = SpriteBank.BOSS_ANIM_SLAM;
                boss.vx *= 0.75f;
                if (stateTimer < 0.65f) {
                    animFrame = (stateTimer < 0.32f) ? 0 : 1;
                    telegraphActive = true;
                    telegraphX = boss.x;
                    telegraphY = boss.y + 42f * boss.bodyScale;
                    telegraphProgress = stateTimer / 0.65f;
                } else if (stateTimer < 0.90f) {
                    animFrame = 2;
                    telegraphActive = false;
                    if (!hitDealtInState) {
                        hitDealtInState = true;
                        world.executeBossGroundSlam(boss, phase);
                    }
                } else if (stateTimer < 1.50f) {
                    animFrame = 3;
                } else {
                    attackCooldown = (phase >= 3) ? 0.75f : 1.05f;
                    enterState(ST_STALK);
                }
                break;
            }

            case ST_PREDATORY_LUNGE: {
                animId = SpriteBank.BOSS_ANIM_LUNGE;
                if (stateTimer < 0.50f) {
                    boss.facing = dirToTarget;
                    boss.vx *= 0.72f;
                    animFrame = 0;
                    telegraphActive = true;
                    telegraphX = target.x;
                    telegraphY = target.y + 34f;
                    telegraphProgress = stateTimer / 0.50f;
                } else if (stateTimer < 0.74f) {
                    animFrame = (stateTimer < 0.62f) ? 1 : 2;
                    telegraphActive = false;
                    float lungeSpd = (phase >= 3) ? 1040f : 940f;
                    boss.vx = boss.facing * lungeSpd;
                    if (!hitDealtInState && Math.abs(target.x - boss.x) < 120f && Math.abs(target.y - boss.y) < 110f) {
                        hitDealtInState = true;
                        world.executeBossLungeHit(boss, target, phase);
                    }
                } else if (stateTimer < 1.29f) {
                    animFrame = 3;
                    boss.vx *= 0.84f;
                } else {
                    attackCooldown = 0.80f;
                    enterState(ST_STALK);
                }
                break;
            }

            case ST_ADAPT_ROAR: {
                animId = SpriteBank.BOSS_ANIM_ADAPT_STAGGER;
                boss.vx *= 0.75f;
                boss.mahoragaWheelDeg += dt * 260f;
                animFrame = (stateTimer < 0.35f) ? 0 : 1;
                if (!hitDealtInState && stateTimer >= 0.25f) {
                    hitDealtInState = true;
                    world.executeBossAdaptRoar(boss, target, phase);
                }
                if (stateTimer >= 0.78f) {
                    attackCooldown = 0.75f;
                    enterState(ST_STALK);
                }
                break;
            }

            case ST_STAGGERED: {
                animId = SpriteBank.BOSS_ANIM_ADAPT_STAGGER;
                animFrame = (stateTimer < 0.45f) ? 2 : 3;
                boss.vx *= 0.80f;
                telegraphActive = false;
                if (stateTimer >= 0.95f) {
                    posture = 0f;
                    attackCooldown = 0.55f;
                    enterState(ST_STALK);
                }
                break;
            }
        }

        boss.mahoragaWheelDeg += dt * (state == ST_ADAPT_ROAR ? 220f : 38f);
        syncToFighter(boss);
    }

    private void syncToFighter(Fighter boss) {
        boss.bossAnimId = animId;
        boss.bossAnimFrame = animFrame;
        boss.bossPosture = posture;
        boss.bossMaxPosture = maxPosture;
        boss.bossStaggered = (state == ST_STAGGERED);
        boss.bossTelegraphActive = telegraphActive;
        boss.bossTelegraphX = telegraphX;
        boss.bossTelegraphY = telegraphY;
        boss.bossStateName = getStateLabel();
    }
}
