package id.rn11.supremeduelist.core;

import android.content.Context;
import android.content.SharedPreferences;

public final class Settings {
    private static final String PREF = "sd_lite_prefs";

    public static final int GRAV_NORMAL = 0;
    public static final int GRAV_LOW = 1;
    public static final int GRAV_ZERO = 2;

    public static final int BM_CLASSIC = 0;
    public static final int BM_GIANT_WEAPON = 1;
    public static final int BM_MUTATE = 2;
    public static final int BM_RANDOM_GRAVITY = 3;
    public static final int BM_SUPER_JUMP = 4;
    public static final int BM_NO_HEALTH_BAR = 5;
    public static final int BM_SAME_WEAPON = 6;
    public static final int BM_BOOTS_FIGHT = 7;

    public static final String[] BATTLE_MODE_NAMES = {
        "Classic", "Giant Weapon", "Mutate", "Random Gravity",
        "Super Jump", "No Health Bar", "Same Weapon", "Boots Fight"
    };

    public static final String[] GRAVITY_NAMES = { "Normal", "Low-G", "Zero-G" };
    public static final int AI_MAHORAGA = 4;
    public static final int AI_VERSUS_COUNT = 4;
    public static final String[] AI_NAMES = { "easy", "normal", "hard", "X-HARD", "m4hor4g4" };

    // Left-column toggle switches (matching real Supreme Game Settings!)
    public volatile boolean energyShield = true;
    public volatile boolean instantKo = true;
    public volatile int gravityMode = GRAV_NORMAL;
    public volatile boolean charPassives = true;
    public volatile boolean showHealthNum = true;
    public volatile boolean dynamicCamera = true;
    public volatile boolean dynamicJoystick = true;
    public volatile boolean sfxEnabled = true;
    public volatile boolean dedicatedSkillBtn = false;
    public volatile boolean bigHead = false;
    public volatile boolean oneHitKo = false;
    public volatile boolean suddenDeath = false;

    // Right-column sliders (matching real Supreme Game Settings!)
    public volatile float damageMul = 1.0f;     // 0.5x .. 2.0x
    public volatile float jumpMul = 1.0f;       // 0.7x .. 1.6x
    public volatile float skillSpeedMul = 1.0f; // 0.5x .. 2.0x

    // Soccer toggles
    public volatile boolean soccerGoalkeeper = true;
    public volatile boolean soccerTurrets = false;
    public volatile boolean soccerWeapons = true;

    public volatile int battleMode = BM_CLASSIC;
    public volatile int roundsToWin = 3;
    public volatile int bestSurvivalWave = 0;
    public volatile int winStreakHardCpu = 0;
    public volatile boolean bossMahoragaCleared = false;
    public volatile int bossMahoragaBestMs = 0;
    public volatile int bossMahoragaWins = 0;
    public volatile int bossMahoragaLosses = 0;

    private final SharedPreferences sp;

    public Settings(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
        load();
    }

    private boolean safeBool(String k, boolean def) {
        try { return sp.getBoolean(k, def); } catch (ClassCastException e) { return def; }
    }

    private int safeInt(String k, int def) {
        try { return sp.getInt(k, def); } catch (ClassCastException e) { return def; }
    }

    private float safeFloat(String k, float def) {
        try { return sp.getFloat(k, def); } catch (ClassCastException e) { return def; }
    }

    public synchronized void resetDefaults() {
        energyShield = true;
        instantKo = true;
        gravityMode = GRAV_NORMAL;
        charPassives = true;
        showHealthNum = true;
        dynamicCamera = true;
        dynamicJoystick = true;
        sfxEnabled = true;
        dedicatedSkillBtn = false;
        bigHead = false;
        oneHitKo = false;
        suddenDeath = false;
        damageMul = 1.0f;
        jumpMul = 1.0f;
        skillSpeedMul = 1.0f;
        soccerGoalkeeper = true;
        soccerTurrets = false;
        soccerWeapons = true;
        battleMode = BM_CLASSIC;
        roundsToWin = 3;
        save();
    }

    public synchronized void load() {
        energyShield = safeBool("energyShield", true);
        instantKo = safeBool("instantKo", true);
        gravityMode = safeInt("gravityMode", GRAV_NORMAL);
        charPassives = safeBool("charPassives", true);
        showHealthNum = safeBool("showHealthNum", true);
        dynamicCamera = safeBool("dynamicCamera", true);
        dynamicJoystick = safeBool("dynamicJoystick", true);
        sfxEnabled = safeBool("sfxEnabled", true);
        dedicatedSkillBtn = safeBool("dedicatedSkillBtn", false);
        bigHead = safeBool("bigHead", false);
        oneHitKo = safeBool("oneHitKo", false);
        suddenDeath = safeBool("suddenDeath", false);
        damageMul = safeFloat("damageMul", 1.0f);
        jumpMul = safeFloat("jumpMul", 1.0f);
        skillSpeedMul = safeFloat("skillSpeedMul", 1.0f);
        soccerGoalkeeper = safeBool("soccerGoalkeeper", true);
        soccerTurrets = safeBool("soccerTurrets", false);
        soccerWeapons = safeBool("soccerWeapons", true);
        battleMode = safeInt("battleMode", BM_CLASSIC);
        roundsToWin = safeInt("roundsToWin", 3);
        bestSurvivalWave = Math.max(0, safeInt("bestSurvivalWave", 0));
        winStreakHardCpu = Math.max(0, safeInt("winStreakHardCpu", 0));
        bossMahoragaCleared = safeBool("bossMahoragaCleared", false);
        bossMahoragaBestMs = Math.max(0, safeInt("bossMahoragaBestMs", 0));
        bossMahoragaWins = Math.max(0, safeInt("bossMahoragaWins", 0));
        bossMahoragaLosses = Math.max(0, safeInt("bossMahoragaLosses", 0));
        if (bossMahoragaWins > 0) bossMahoragaCleared = true;
        gravityMode = Math.max(GRAV_NORMAL, Math.min(GRAV_ZERO, gravityMode));
        battleMode = Math.max(BM_CLASSIC, Math.min(BM_BOOTS_FIGHT, battleMode));
        roundsToWin = Math.max(1, Math.min(10, roundsToWin));
        damageMul = Math.max(0.5f, Math.min(2.0f, Float.isFinite(damageMul) ? damageMul : 1.0f));
        jumpMul = Math.max(0.7f, Math.min(1.6f, Float.isFinite(jumpMul) ? jumpMul : 1.0f));
        skillSpeedMul = Math.max(0.5f, Math.min(2.0f, Float.isFinite(skillSpeedMul) ? skillSpeedMul : 1.0f));
    }

    public synchronized void save() {
        sp.edit()
            .putBoolean("energyShield", energyShield)
            .putBoolean("instantKo", instantKo)
            .putInt("gravityMode", gravityMode)
            .putBoolean("charPassives", charPassives)
            .putBoolean("showHealthNum", showHealthNum)
            .putBoolean("dynamicCamera", dynamicCamera)
            .putBoolean("dynamicJoystick", dynamicJoystick)
            .putBoolean("sfxEnabled", sfxEnabled)
            .putBoolean("dedicatedSkillBtn", dedicatedSkillBtn)
            .putBoolean("bigHead", bigHead)
            .putBoolean("oneHitKo", oneHitKo)
            .putBoolean("suddenDeath", suddenDeath)
            .putFloat("damageMul", damageMul)
            .putFloat("jumpMul", jumpMul)
            .putFloat("skillSpeedMul", skillSpeedMul)
            .putBoolean("soccerGoalkeeper", soccerGoalkeeper)
            .putBoolean("soccerTurrets", soccerTurrets)
            .putBoolean("soccerWeapons", soccerWeapons)
            .putInt("battleMode", battleMode)
            .putInt("roundsToWin", roundsToWin)
            .putInt("bestSurvivalWave", bestSurvivalWave)
            .putInt("winStreakHardCpu", winStreakHardCpu)
            .putBoolean("bossMahoragaCleared", bossMahoragaCleared)
            .putInt("bossMahoragaBestMs", bossMahoragaBestMs)
            .putInt("bossMahoragaWins", bossMahoragaWins)
            .putInt("bossMahoragaLosses", bossMahoragaLosses)
            .apply();
    }
}
