package id.rn11.supremeduelist.content;

/**
 * 10 Dynamic Arenas + Soccer Pitch + Survival Arena.
 * World coordinate system: 1600 x 900 logical units.
 */
public final class ArenaDef {
    public static final float WORLD_W = 1600f;
    public static final float WORLD_H = 900f;

    public static final int PLAT_NORMAL = 0;
    public static final int PLAT_MOVING = 1;
    public static final int PLAT_ICE = 2;
    public static final int PLAT_BOUNCE = 3;
    public static final int PLAT_CONVEYOR = 4;
    public static final int PLAT_GLASS = 5;
    public static final int PLAT_WALL = 6;

    public static final int HAZ_LAVA = 0;
    public static final int HAZ_ACID = 1;
    public static final int HAZ_WATER = 2;
    public static final int HAZ_VOID = 3;
    public static final int HAZ_NONE = 4;

    public static final float[][] SURVIVAL_ZOMBIE_SPAWNS = {
        {240f, 1180f}, {640f, 940f}, {1080f, 680f}, {1600f, 400f},
        {2120f, 680f}, {2560f, 940f}, {2960f, 1180f}, {1600f, 1180f}
    };

    public static final class Platform {
        public final float bx, by, w, h;
        public final int type;
        public final float moveAmpX, moveAmpY, moveFreq;
        public float x, y, vx, vy;
        public float crackTimer = 0f;
        public float respawnTimer = 0f;
        public boolean broken = false;

        public Platform(float x, float y, float w, float h, int type,
                        float ampX, float ampY, float freq) {
            this.bx = x; this.by = y; this.x = x; this.y = y;
            this.w = w; this.h = h; this.type = type;
            this.moveAmpX = ampX; this.moveAmpY = ampY; this.moveFreq = freq;
        }
    }

    public static final class Saw {
        public final float cx, cy, r, ampX, freq;
        public float x, y, angle;
        public Saw(float cx, float cy, float r, float ampX, float freq) {
            this.cx = cx; this.cy = cy; this.x = cx; this.y = cy;
            this.r = r; this.ampX = ampX; this.freq = freq;
        }
    }

    public static final String[] NAMES = {
        "Lava Pit Classic",
        "Sky Platforms",
        "Ice Slippery Rink",
        "Low-G Moon",
        "Sawblade Factory",
        "Glass Bridge",
        "Rising Acid Lab",
        "Trampoline Chaos",
        "Conveyor Belt",
        "Portal Arena",
        "Werewolf Village"
    };

    public final int id;
    public final String name;
    public final int bgTop, bgBottom;
    public final int platColor, platBorder;
    public final int hazardType;
    public final float baseHazardY;
    public final float gravityMul;
    public final boolean hasPortals;
    public final float portalAx, portalAy, portalBx, portalBy;
    public final Platform[] platforms;
    public final Saw[] saws;
    public final float[][] spawns; // up to 4 spawns
    public final float worldW;
    public final float worldH;
    public final boolean closedArena;
    public final float wallThickness;

    private ArenaDef(int id, String name, int bgTop, int bgBottom, int platColor, int platBorder,
                     int hazardType, float baseHazardY, float gravityMul,
                     boolean hasPortals, float pAx, float pAy, float pBx, float pBy,
                     Platform[] platforms, Saw[] saws, float[][] spawns) {
        this(id, name, bgTop, bgBottom, platColor, platBorder,
             hazardType, baseHazardY, gravityMul,
             hasPortals, pAx, pAy, pBx, pBy,
             platforms, saws, spawns, WORLD_W, WORLD_H, false, 0f);
    }

    private ArenaDef(int id, String name, int bgTop, int bgBottom, int platColor, int platBorder,
                     int hazardType, float baseHazardY, float gravityMul,
                     boolean hasPortals, float pAx, float pAy, float pBx, float pBy,
                     Platform[] platforms, Saw[] saws, float[][] spawns,
                     float worldW, float worldH, boolean closedArena, float wallThickness) {
        this.id = id; this.name = name;
        this.bgTop = bgTop; this.bgBottom = bgBottom;
        this.platColor = platColor; this.platBorder = platBorder;
        this.hazardType = hazardType; this.baseHazardY = baseHazardY;
        this.gravityMul = gravityMul;
        this.hasPortals = hasPortals;
        this.portalAx = pAx; this.portalAy = pAy; this.portalBx = pBx; this.portalBy = pBy;
        this.platforms = platforms; this.saws = saws; this.spawns = spawns;
        this.worldW = worldW; this.worldH = worldH;
        this.closedArena = closedArena; this.wallThickness = wallThickness;
    }

    public float minPlayX() { return closedArena ? wallThickness + 28f : 40f; }
    public float maxPlayX() { return closedArena ? worldW - wallThickness - 28f : worldW - 40f; }
    public float minPlayY() { return closedArena ? wallThickness + 62f : 55f; }
    public float maxPlayY(float hazardY) {
        if (closedArena) return worldH - 80f - 50f;
        return Math.min(worldH - 40f, hazardY - 60f);
    }

    public static ArenaDef create(int id) {
        int idx = ((id % NAMES.length) + NAMES.length) % NAMES.length;
        float[][] stdSpawns = {
            {480f, 430f}, {1120f, 430f}, {680f, 320f}, {920f, 320f}
        };
        switch (idx) {
            case 0: // Lava Pit Classic
                return new ArenaDef(0, NAMES[0], 0xFF0A0404, 0xFF2B0A06, 0xFF1F2937, 0xFFF97316,
                    HAZ_LAVA, 790f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(340, 610, 920, 44, PLAT_NORMAL, 0,0,0),
                        new Platform(210, 440, 220, 26, PLAT_NORMAL, 0,0,0),
                        new Platform(1170, 440, 220, 26, PLAT_NORMAL, 0,0,0)
                    }, new Saw[0], stdSpawns);
            case 1: // Moving Sky Platforms
                return new ArenaDef(1, NAMES[1], 0xFF030712, 0xFF0C1F38, 0xFF1E3A5F, 0xFF38BDF8,
                    HAZ_VOID, 860f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(600, 620, 400, 34, PLAT_MOVING, 170f, 0f, 0.9f),
                        new Platform(250, 460, 260, 28, PLAT_MOVING, 0f, 80f, 1.1f),
                        new Platform(1090, 460, 260, 28, PLAT_MOVING, 0f, -80f, 1.1f),
                        new Platform(670, 310, 260, 24, PLAT_MOVING, 140f, 0f, 1.4f)
                    }, new Saw[0], stdSpawns);
            case 2: // Ice Slippery Rink
                return new ArenaDef(2, NAMES[2], 0xFF04101A, 0xFF0B253A, 0xFF7DD3FC, 0xFFE0F2FE,
                    HAZ_WATER, 790f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(280, 620, 1040, 40, PLAT_ICE, 0,0,0),
                        new Platform(560, 430, 480, 26, PLAT_ICE, 0,0,0)
                    }, new Saw[0], stdSpawns);
            case 3: // Low-G Moon
                return new ArenaDef(3, NAMES[3], 0xFF020208, 0xFF111124, 0xFF374151, 0xFFC084FC,
                    HAZ_VOID, 860f, 0.45f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(360, 640, 880, 42, PLAT_NORMAL, 0,0,0),
                        new Platform(200, 420, 240, 26, PLAT_NORMAL, 0,0,0),
                        new Platform(1160, 420, 240, 26, PLAT_NORMAL, 0,0,0),
                        new Platform(680, 280, 240, 24, PLAT_NORMAL, 0,0,0)
                    }, new Saw[0], stdSpawns);
            case 4: // Sawblade Factory
                return new ArenaDef(4, NAMES[4], 0xFF0B0A0A, 0xFF1F1614, 0xFF27272A, 0xFFEF4444,
                    HAZ_LAVA, 800f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(260, 620, 1080, 42, PLAT_NORMAL, 0,0,0),
                        new Platform(550, 430, 500, 26, PLAT_NORMAL, 0,0,0)
                    },
                    new Saw[]{
                        new Saw(800, 610, 38, 280, 1.4f),
                        new Saw(800, 420, 30, 180, -1.9f)
                    }, stdSpawns);
            case 5: // Breakable Glass Bridge
                return new ArenaDef(5, NAMES[5], 0xFF050A14, 0xFF102030, 0xFF38BDF8, 0xFFBAE6FD,
                    HAZ_LAVA, 795f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(240, 600, 220, 36, PLAT_NORMAL, 0,0,0),
                        new Platform(470, 600, 210, 26, PLAT_GLASS, 0,0,0),
                        new Platform(690, 600, 220, 26, PLAT_GLASS, 0,0,0),
                        new Platform(920, 600, 210, 26, PLAT_GLASS, 0,0,0),
                        new Platform(1140, 600, 220, 36, PLAT_NORMAL, 0,0,0),
                        new Platform(650, 410, 300, 24, PLAT_GLASS, 0,0,0)
                    }, new Saw[0], new float[][]{{340,460},{1240,460},{580,460},{1020,460}});
            case 6: // Rising Acid Lab
                return new ArenaDef(6, NAMES[6], 0xFF031208, 0xFF0B2E16, 0xFF1E293B, 0xFF22C55E,
                    HAZ_ACID, 785f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(340, 640, 920, 36, PLAT_NORMAL, 0,0,0),
                        new Platform(250, 470, 320, 26, PLAT_NORMAL, 0,0,0),
                        new Platform(1030, 470, 320, 26, PLAT_NORMAL, 0,0,0),
                        new Platform(620, 300, 360, 26, PLAT_NORMAL, 0,0,0)
                    }, new Saw[0], stdSpawns);
            case 7: // Trampoline Chaos
                return new ArenaDef(7, NAMES[7], 0xFF0E041A, 0xFF230B38, 0xFFA855F7, 0xFFF0ABFC,
                    HAZ_LAVA, 815f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(280, 640, 340, 36, PLAT_BOUNCE, 0,0,0),
                        new Platform(630, 640, 340, 36, PLAT_BOUNCE, 0,0,0),
                        new Platform(980, 640, 340, 36, PLAT_BOUNCE, 0,0,0),
                        new Platform(580, 380, 440, 24, PLAT_BOUNCE, 0,0,0)
                    }, new Saw[0], stdSpawns);
            case 8: // Conveyor Belt
                return new ArenaDef(8, NAMES[8], 0xFF0F0B04, 0xFF261A08, 0xFF3F3F46, 0xFFFACC15,
                    HAZ_LAVA, 795f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(280, 610, 1040, 42, PLAT_CONVEYOR, 0,0,0),
                        new Platform(520, 420, 560, 28, PLAT_CONVEYOR, 0,0,0)
                    }, new Saw[0], stdSpawns);
            case 9: // Portal Arena
                return new ArenaDef(9, NAMES[9], 0xFF050816, 0xFF14102E, 0xFF1E293B, 0xFF00E5FF,
                    HAZ_VOID, 845f, 1f, true, 280f, 440f, 1320f, 440f,
                    new Platform[]{
                        new Platform(360, 620, 880, 40, PLAT_NORMAL, 0,0,0),
                        new Platform(190, 520, 200, 24, PLAT_NORMAL, 0,0,0),
                        new Platform(1210, 520, 200, 24, PLAT_NORMAL, 0,0,0),
                        new Platform(650, 370, 300, 24, PLAT_NORMAL, 0,0,0)
                    }, new Saw[0], stdSpawns);
            default: // 10: Werewolf Village (Wide 5-platform gothic arena over lethal abyss!)
                return new ArenaDef(10, NAMES[10], 0xFF121820, 0xFF3D3E2B, 0xFF5D4632, 0xFF140E09,
                    HAZ_VOID, 855f, 1f, false, 0,0,0,0,
                    new Platform[]{
                        new Platform(80, 650, 415, 48, PLAT_NORMAL, 0,0,0),
                        new Platform(575, 700, 450, 50, PLAT_NORMAL, 0,0,0),
                        new Platform(1105, 650, 415, 48, PLAT_NORMAL, 0,0,0),
                        new Platform(255, 450, 330, 38, PLAT_NORMAL, 0,0,0),
                        new Platform(1015, 450, 330, 38, PLAT_NORMAL, 0,0,0)
                    }, new Saw[0], new float[][]{{280, 540}, {1310, 540}, {420, 360}, {1180, 360}});
        }
    }

    public static ArenaDef createSoccer() {
        return new ArenaDef(100, "Soccer Stadium", 0xFF04140B, 0xFF0A2A18, 0xFF14532D, 0xFF4ADE80,
            HAZ_NONE, 980f, 1f, false, 0,0,0,0,
            new Platform[]{
                new Platform(0, 740, 1600, 50, PLAT_NORMAL, 0,0,0),
                new Platform(80, 120, 1440, 30, PLAT_WALL, 0,0,0), // solid ceiling
                new Platform(80, 120, 34, 330, PLAT_WALL, 0,0,0),  // solid left upper wall
                new Platform(1486, 120, 34, 330, PLAT_WALL, 0,0,0) // solid right upper wall
            }, new Saw[0],
            new float[][]{{430, 580}, {1170, 580}, {590, 580}, {1010, 580}});
    }

    public static ArenaDef createSurvival() {
        // Super-wide 3200x1400 CLOSED ARENA: solid floor, sealed left/right walls & ceiling, ZERO lava/kill-block!
        return new ArenaDef(101, "Bloodmoon Citadel", 0xFF08040C, 0xFF1D0D26, 0xFF1E293B, 0xFFA855F7,
            HAZ_NONE, 9999f, 1f, false, 0,0,0,0,
            new Platform[]{
                // Sealed perimeter (solid floor, ceiling, left & right walls)
                new Platform(0, 1320, 3200, 80, PLAT_NORMAL, 0,0,0), // full-width solid floor
                new Platform(0, 0, 3200, 60, PLAT_WALL, 0,0,0),      // sealed ceiling
                new Platform(0, 60, 60, 1260, PLAT_WALL, 0,0,0),     // sealed left wall
                new Platform(3140, 60, 60, 1260, PLAT_WALL, 0,0,0),  // sealed right wall
                // Tier 1 tactical platforms
                new Platform(260, 1070, 420, 30, PLAT_NORMAL, 0,0,0),
                new Platform(1020, 1050, 460, 30, PLAT_NORMAL, 0,0,0),
                new Platform(1720, 1050, 460, 30, PLAT_NORMAL, 0,0,0),
                new Platform(2520, 1070, 420, 30, PLAT_NORMAL, 0,0,0),
                // Tier 2 mid platforms
                new Platform(600, 810, 380, 28, PLAT_NORMAL, 0,0,0),
                new Platform(1360, 770, 480, 28, PLAT_NORMAL, 0,0,0),
                new Platform(2220, 810, 380, 28, PLAT_NORMAL, 0,0,0),
                // Tier 3 high platforms
                new Platform(920, 530, 360, 26, PLAT_NORMAL, 0,0,0),
                new Platform(1920, 530, 360, 26, PLAT_NORMAL, 0,0,0),
                // Tier 4 apex perch
                new Platform(1420, 330, 360, 24, PLAT_NORMAL, 0,0,0)
            }, new Saw[0],
            new float[][]{{1460, 1180}, {1740, 1180}, {1220, 1180}, {1980, 1180}},
            3200f, 1400f, true, 60f);
    }

    public static ArenaDef createBossShibuya() {
        // Exclusive Boss Arena: Shibuya Ruin (1600x900 CLOSED, ZERO lava / ZERO pit!)
        return new ArenaDef(12, "Shibuya Ruin", 0xFF0A0614, 0xFF240B1F, 0xFF334155, 0xFF080E18,
            HAZ_NONE, 9999f, 1f, false, 0,0,0,0,
            new Platform[]{
                new Platform(0, 830, 1600, 70, PLAT_NORMAL, 0,0,0),   // solid street floor
                new Platform(0, 0, 1600, 40, PLAT_WALL, 0,0,0),       // sealed ceiling
                new Platform(0, 40, 44, 790, PLAT_WALL, 0,0,0),       // sealed left wall
                new Platform(1556, 40, 44, 790, PLAT_WALL, 0,0,0),    // sealed right wall
                new Platform(340, 620, 920, 40, PLAT_NORMAL, 0,0,0),  // center main concrete
                new Platform(110, 430, 390, 32, PLAT_NORMAL, 0,0,0),  // left high concrete
                new Platform(1100, 430, 390, 32, PLAT_NORMAL, 0,0,0)  // right high concrete
            }, new Saw[0],
            new float[][]{{480, 520}, {1120, 520}, {320, 340}, {1280, 340}},
            1600f, 900f, true, 44f);
    }
}
