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
    public static final String[] AI_NAMES = { "easy", "normal", "hard", "boss", "m4hor4g4" };

    // Left-column toggle switches (matching real Supreme Game Settings!)
    public boolean energyShield = true;
    public boolean instantKo = true;
    public int gravityMode = GRAV_NORMAL;
    public boolean charPassives = true;
    public boolean showHealthNum = true;
    public boolean dynamicCamera = true;
    public boolean dynamicJoystick = true;
    public boolean sfxEnabled = true;
    public boolean dedicatedSkillBtn = false;
    public boolean bigHead = false;
    public boolean oneHitKo = false;
    public boolean suddenDeath = false;

    // Right-column sliders (matching real Supreme Game Settings!)
    public float damageMul = 1.0f;     // 0.5x .. 2.0x
    public float jumpMul = 1.0f;       // 0.7x .. 1.6x
    public float skillSpeedMul = 1.0f; // 0.5x .. 2.0x

    // Soccer toggles
    public boolean soccerGoalkeeper = true;
    public boolean soccerTurrets = false;
    public boolean soccerWeapons = true;

    public int battleMode = BM_CLASSIC;
    public int roundsToWin = 3;
    public int bestSurvivalWave = 0;
    public int winStreakHardCpu = 0;

    private final SharedPreferences sp;

    public Settings(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        load();
    }

    public void resetDefaults() {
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
        save();
    }

    public void load() {
        energyShield = sp.getBoolean("energyShield", true);
        instantKo = sp.getBoolean("instantKo", true);
        gravityMode = sp.getInt("gravityMode", GRAV_NORMAL);
        charPassives = sp.getBoolean("charPassives", true);
        showHealthNum = sp.getBoolean("showHealthNum", true);
        dynamicCamera = sp.getBoolean("dynamicCamera", true);
        dynamicJoystick = sp.getBoolean("dynamicJoystick", true);
        sfxEnabled = sp.getBoolean("sfxEnabled", true);
        dedicatedSkillBtn = sp.getBoolean("dedicatedSkillBtn", false);
        bigHead = sp.getBoolean("bigHead", false);
        oneHitKo = sp.getBoolean("oneHitKo", false);
        suddenDeath = sp.getBoolean("suddenDeath", false);
        damageMul = sp.getFloat("damageMul", 1.0f);
        jumpMul = sp.getFloat("jumpMul", 1.0f);
        skillSpeedMul = sp.getFloat("skillSpeedMul", 1.0f);
        soccerGoalkeeper = sp.getBoolean("soccerGoalkeeper", true);
        soccerTurrets = sp.getBoolean("soccerTurrets", false);
        soccerWeapons = sp.getBoolean("soccerWeapons", true);
        battleMode = sp.getInt("battleMode", BM_CLASSIC);
        roundsToWin = sp.getInt("roundsToWin", 3);
        bestSurvivalWave = sp.getInt("bestSurvivalWave", 0);
        winStreakHardCpu = sp.getInt("winStreakHardCpu", 0);
    }

    public void save() {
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
            .apply();
    }
}
