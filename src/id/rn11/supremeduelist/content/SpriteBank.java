package id.rn11.supremeduelist.content;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

import java.io.InputStream;
import java.util.Locale;

/**
 * Lazy-loading, zero-GC-during-render WebP SpriteBank for Overdrive Duelist.
 * Serves 100% non-AI code-baked 2D procedural assets from APK assets/overdrive/:
 *  - 12 Wide 2560x1080 Arenas (only 1 active arena decoded in RGB_565 at a time!)
 *  - 6 Foreground Platform Beams (1024x140 RGBA) + 3 Hazard Props
 *  - 20 Pivot-Locked 4-State Weapons (1024x256 RGBA, grip locked at local (64,128))
 *  - 6 Angle-Aware 4-Frame VFX Sprite Sheets (1024x256 RGBA)
 *  - 16 Transparent Stickman-Fit Helmets (256x256 RGBA)
 */
public final class SpriteBank {
    public static final int VFX_SLASH_CYAN    = 0;
    public static final int VFX_SLASH_CRIMSON = 1;
    public static final int VFX_WIND_CANNON   = 2;
    public static final int VFX_GRAVITY_PULSE = 3;
    public static final int VFX_IMPACT_HITSTOP = 4;
    public static final int VFX_DUST_SPARKS   = 5;
    public static final int VFX_ADAPT_PULSE         = 6;
    public static final int VFX_EXTERMINATION_SLASH = 7;
    public static final int VFX_COUNT               = 8;

    private static final String BASE = "overdrive/";

    private static final String[] WEAPON_FILES = {
        "weapons/wpn_00_dual_katana.webp",
        "weapons/wpn_01_gravity_hammer.webp",
        "weapons/wpn_02_chain_scythe.webp",
        "weapons/wpn_03_portal_blade.webp",
        "weapons/wpn_04_power_pole.webp",
        "weapons/wpn_05_twin_lightsaber.webp",
        "weapons/wpn_06_boomerang_axe.webp",
        "weapons/wpn_07_yoyo_sawblade.webp",
        "weapons/wpn_08_ice_lance.webp",
        "weapons/wpn_09_lightning_whip.webp",
        "weapons/wpn_10_serious_gloves.webp",
        "weapons/wpn_11_kame_gauntlets.webp",
        "weapons/wpn_12_hollow_void_orb.webp",
        "weapons/wpn_13_domain_katana.webp",
        "weapons/wpn_14_black_hole_gun.webp",
        "weapons/wpn_15_chrono_watch.webp",
        "weapons/wpn_16_magnet_claws.webp",
        "weapons/wpn_17_uno_reverse.webp",
        "weapons/wpn_18_nokia_3310.webp",
        "weapons/wpn_19_banana_cannon.webp",
        "weapons/wpn_20_vampire_fang.webp",
        "weapons/wpn_21_crimson_halberd.webp",
        "weapons/wpn_22_dual_sai.webp",
        "weapons/wpn_23_dragon_spear.webp",
        "weapons/wpn_24_saw_cleaver.webp",
        "weapons/wpn_25_morning_star.webp",
        "weapons/wpn_26_shuriken_fan.webp",
        "weapons/wpn_27_bone_club.webp",
        "weapons/wpn_28_plasma_katana.webp",
        "weapons/wpn_29_war_trident.webp",
        "weapons/wpn_30_phoenix_bow.webp",
        "weapons/wpn_31_railgun.webp",
        "weapons/wpn_32_frost_chakram.webp",
        "weapons/wpn_33_venom_blowgun.webp",
        "weapons/wpn_34_meteor_staff.webp",
        "weapons/wpn_35_soul_lantern.webp",
        "weapons/wpn_36_cyber_sawsword.webp",
        "weapons/wpn_37_tesla_rod.webp",
        "weapons/wpn_38_frying_pan.webp",
        "weapons/wpn_39_rubber_chicken.webp",
        "weapons/wpn_40_sword_of_extermination.webp"
    };

    private static final String[] PLAT_FILES = {
        "platforms/plat_wood_bridge.webp",     // 0
        "platforms/plat_stone_temple.webp",    // 1
        "platforms/plat_steel_hazard.webp",    // 2
        "platforms/plat_glacial_ice.webp",     // 3
        "platforms/plat_glass_iron.webp",      // 4
        "platforms/plat_obsidian_rune.webp",   // 5
        "platforms/plat_shibuya_concrete.webp" // 6
    };

    private static final String[] VFX_FILES = {
        "vfx/vfx_slash_smear_cyan.webp",
        "vfx/vfx_slash_smear_crimson.webp",
        "vfx/vfx_wind_cannon.webp",
        "vfx/vfx_gravity_pulse.webp",
        "vfx/vfx_impact_hitstop.webp",
        "vfx/vfx_dust_sparks.webp",
        "vfx/vfx_adapt_pulse.webp",
        "vfx/vfx_extermination_slash.webp"
    };

    private static final String[] HELMET_FILES = new String[36];
    static {
        for (int i = 0; i < 36; i++) {
            HELMET_FILES[i] = (i < 10 ? "helmets/helm_0" : "helmets/helm_") + i + ".webp";
        }
    }

    private static final String[] MODE_BADGE_FILES = {
        "ui/badge_1p_duel.webp",
        "ui/badge_2p_versus.webp",
        "ui/badge_4p_chaos.webp",
        "ui/badge_boss_mahoraga.webp",
        "ui/badge_survival.webp",
        "ui/badge_minigames.webp"
    };

    private static volatile AssetManager am;

    // Single active arena cache (keeps RAM low!)
    private static int cachedArenaId = Integer.MIN_VALUE;
    private static Bitmap cachedArenaBmp = null;

    private static final Bitmap[] weapons = new Bitmap[41];
    private static final boolean[] weaponTried = new boolean[41];

    private static final Bitmap[] helmets = new Bitmap[36];
    private static final boolean[] helmetTried = new boolean[36];

    private static final Bitmap[] platforms = new Bitmap[7];
    private static final boolean[] platTried = new boolean[7];

    private static final Bitmap[] vfx = new Bitmap[VFX_COUNT];
    private static final boolean[] vfxTried = new boolean[VFX_COUNT];

    private static Bitmap propSaw, propPortal, propChain, bmpDharmaWheel, bmpMahoragaHelm, bmpMahoragaPortrait, bmpBossBtnIcon, bmpShibuyaThumb;
    private static boolean sawTried, portalTried, chainTried, dharmaWheelTried, mahoragaHelmTried, portraitTried, bossBtnTried, shibuyaThumbTried;

    private static Bitmap bmpBossGauntletBg, bmpBossGauntletWheel, bmpBossMedallionLocked;
    private static Bitmap bmpMahoragaSelectorBust, bmpMahoragaSelectorAnim4f, bmpMahoragaBossRig;
    private static Bitmap bmpPrepareDojoBg, bmpVersusSetupBg, bmpBattleModeBadge;
    private static boolean bossBgTried, bossWheelTried, bossLockedTried;
    private static boolean mhrgBustTried, mhrgAnimTried, mhrgRigTried;
    private static boolean prepBgTried, vsBgTried, battleBadgeTried;

    private static Bitmap bmpMenuBackdrop, bmpLogoEmblem;
    private static boolean menuBgTried, logoTried;
    private static final Bitmap[] modeBadges = new Bitmap[6];
    private static final boolean[] modeBadgeTried = new boolean[6];

    public static final int BOSS_ANIM_IDLE  = 0;
    public static final int BOSS_ANIM_WALK  = 1;
    public static final int BOSS_ANIM_CLEAVE = 2;
    public static final int BOSS_ANIM_SLAM  = 3;
    public static final int BOSS_ANIM_LUNGE = 4;
    public static final int BOSS_ANIM_ADAPT_STAGGER = 5;
    private static final String[] BOSS_ANIM_FILES = {
        "boss/mahoraga_anim_idle_4f.webp",
        "boss/mahoraga_anim_walk_6f.webp",
        "boss/mahoraga_anim_cleave_6f.webp",
        "boss/mahoraga_anim_slam_4f.webp",
        "boss/mahoraga_anim_lunge_4f.webp",
        "boss/mahoraga_anim_adapt_stagger_4f.webp"
    };
    private static final int[] BOSS_ANIM_FRAMES = { 4, 6, 6, 4, 4, 4 };
    private static final Bitmap[] bossAnims = new Bitmap[6];
    private static final boolean[] bossAnimTried = new boolean[6];

    public static final int ICON_SETTINGS = 0;
    public static final int ICON_PAUSE    = 1;
    public static final int ICON_LOADOUT  = 2;
    public static final int ICON_HOME     = 3;
    public static final int ICON_VICTORY  = 4;
    public static final int ICON_DEFEAT   = 5;
    private static final String[] UI_ICON_FILES = {
        "ui/icon_settings_gear.webp",
        "ui/icon_pause.webp",
        "ui/icon_loadout_swords.webp",
        "ui/icon_home.webp",
        "ui/icon_victory_crown.webp",
        "ui/icon_defeat_skull.webp"
    };
    private static final Bitmap[] uiIcons = new Bitmap[6];
    private static final boolean[] uiIconTried = new boolean[6];

    private static Bitmap bmpBossTelegraphRing, bmpBossShockwave4f, bmpBossFootstepDust4f;
    private static boolean bossRingTried, bossShockTried, bossDustTried;
    private static Bitmap bmpHeroClash, bmpPanelObsidianGold, bmpBtnCrimsonSculpt;
    private static boolean heroClashTried, panelObsTried, btnCrimTried;

    // Pre-allocated scratch rects (single render thread, zero per-frame GC!)
    private static final Rect sSrc = new Rect();
    private static final RectF sDst = new RectF();

    private SpriteBank() {}

    public static synchronized void init(Context ctx) {
        if (ctx != null && am == null) {
            am = ctx.getApplicationContext().getAssets();
        }
    }

    private static String arenaFileForId(int arenaId) {
        switch (arenaId) {
            case 0: return "arenas/arena_00_lava_pit.webp";
            case 1: return "arenas/arena_01_sky_temple.webp";
            case 2: return "arenas/arena_03_ice_rink.webp";
            case 3: return "arenas/arena_04_low_g_moon.webp";
            case 4: return "arenas/arena_05_sawblade_factory.webp";
            case 5: return "arenas/arena_06_glass_bridge.webp";
            case 6: return "arenas/arena_07_acid_lab.webp";
            case 7: return "arenas/arena_08_trampoline_airship.webp";
            case 8: return "arenas/arena_05_sawblade_factory.webp";
            case 9: return "arenas/arena_09_portal_sanctuary.webp";
            case 10: return "arenas/arena_02_halloween_werewolf.webp";
            case 100: return "arenas/arena_10_soccer_stadium.webp";
            case 12: return "arenas/arena_12_shibuya_ruin.webp";
            case 101: return "arenas/arena_11_survival_bloodmoon.webp";
            default: return "arenas/arena_02_halloween_werewolf.webp";
        }
    }

    private static int platIndexForArena(int arenaId, int platType) {
        if (platType == ArenaDef.PLAT_GLASS) return 4;
        if (platType == ArenaDef.PLAT_ICE) return 3;
        if (platType == ArenaDef.PLAT_CONVEYOR) return 2;
        switch (arenaId) {
            case 0: case 1: return 1;      // stone temple
            case 2: return 3;              // glacial ice
            case 3: case 9: return 5;      // obsidian rune
            case 4: case 6: case 8: case 100: return 2; // steel hazard
            case 5: return 4;              // glass iron
            case 12: return 6;             // shibuya concrete
            default: return 0;             // wood bridge (Werewolf, Airship, Survival)
        }
    }

    public static synchronized Bitmap getArena(int arenaId) {
        if (am == null) return null;
        if (cachedArenaId == arenaId && cachedArenaBmp != null && !cachedArenaBmp.isRecycled()) return cachedArenaBmp;
        cachedArenaId = arenaId;
        cachedArenaBmp = decodeAsset(arenaFileForId(arenaId), Bitmap.Config.RGB_565, 2);
        return cachedArenaBmp;
    }

    public static synchronized void trimMemory() {
        cachedArenaId = Integer.MIN_VALUE;
        cachedArenaBmp = null;
    }

    public static synchronized void releaseMenuUi() {
        bmpMenuBackdrop = null; menuBgTried = false;
        bmpLogoEmblem = null; logoTried = false;
        bmpBossGauntletBg = null; bossBgTried = false;
        bmpBossGauntletWheel = null; bossWheelTried = false;
        bmpBossMedallionLocked = null; bossLockedTried = false;
        bmpMahoragaSelectorBust = null; mhrgBustTried = false;
        bmpMahoragaSelectorAnim4f = null; mhrgAnimTried = false;
        bmpPrepareDojoBg = null; prepBgTried = false;
        bmpVersusSetupBg = null; vsBgTried = false;
        bmpBattleModeBadge = null; battleBadgeTried = false;
        for (int i = 0; i < modeBadges.length; i++) { modeBadges[i] = null; modeBadgeTried[i] = false; }
        bmpHeroClash = null; heroClashTried = false;
    }

    /** Frees Menu UI bitmaps + all unequipped weapon/helmet bitmaps when entering a match (60-90fps low RAM). */
    public static synchronized void trimForMatch(int[] activeWeapons, int[] activeHelmets, int count) {
        releaseMenuUi();
        for (int i = 0; i < weapons.length; i++) {
            boolean keep = false;
            for (int k = 0; k < count; k++) { if (activeWeapons[k] == i) { keep = true; break; } }
            if (!keep) { weapons[i] = null; weaponTried[i] = false; }
        }
        for (int i = 0; i < helmets.length; i++) {
            boolean keep = false;
            for (int k = 0; k < count; k++) { if (activeHelmets[k] == i) { keep = true; break; } }
            if (!keep) { helmets[i] = null; helmetTried[i] = false; }
        }
    }

    public static synchronized Bitmap getMenuBackdrop() {
        if (am == null) return null;
        if (!menuBgTried) {
            menuBgTried = true;
            bmpMenuBackdrop = decodeAsset("ui/menu_backdrop.webp", Bitmap.Config.RGB_565, 1);
        }
        return bmpMenuBackdrop;
    }

    public static synchronized Bitmap getLogoEmblem() {
        if (am == null) return null;
        if (!logoTried) {
            logoTried = true;
            bmpLogoEmblem = decodeAsset("ui/logo_overdrive_emblem.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpLogoEmblem;
    }

    public static synchronized Bitmap getModeBadge(int idx) {
        if (am == null || idx < 0 || idx >= MODE_BADGE_FILES.length) return null;
        if (!modeBadgeTried[idx]) {
            modeBadgeTried[idx] = true;
            modeBadges[idx] = decodeAsset(MODE_BADGE_FILES[idx], Bitmap.Config.ARGB_8888, 1);
        }
        return modeBadges[idx];
    }

    public static synchronized void releaseAll() {
        releaseMenuUi();
        cachedArenaId = Integer.MIN_VALUE;
        cachedArenaBmp = null;
        for (int i = 0; i < weapons.length; i++) { weapons[i] = null; weaponTried[i] = false; }
        for (int i = 0; i < helmets.length; i++) { helmets[i] = null; helmetTried[i] = false; }
        for (int i = 0; i < platforms.length; i++) { platforms[i] = null; platTried[i] = false; }
        for (int i = 0; i < vfx.length; i++) { vfx[i] = null; vfxTried[i] = false; }
        propSaw = null; sawTried = false;
        propPortal = null; portalTried = false;
        propChain = null; chainTried = false;
        bmpDharmaWheel = null; dharmaWheelTried = false;
        bmpMahoragaHelm = null; mahoragaHelmTried = false;
        bmpMahoragaPortrait = null; portraitTried = false;
        bmpBossBtnIcon = null; bossBtnTried = false;
        bmpShibuyaThumb = null; shibuyaThumbTried = false;
        bmpMahoragaBossRig = null; mhrgRigTried = false;
    }

    public static synchronized Bitmap getPlatform(int arenaId, int platType) {
        if (am == null) return null;
        int idx = platIndexForArena(arenaId, platType);
        if (!platTried[idx]) {
            platTried[idx] = true;
            platforms[idx] = decodeAsset(PLAT_FILES[idx], Bitmap.Config.ARGB_8888, 1);
        }
        return platforms[idx];
    }

    public static synchronized Bitmap getSawblade() {
        if (am == null) return null;
        if (!sawTried) {
            sawTried = true;
            propSaw = decodeAsset("platforms/prop_sawblade_4f.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return propSaw;
    }

    public static synchronized Bitmap getPortalRing() {
        if (am == null) return null;
        if (!portalTried) {
            portalTried = true;
            propPortal = decodeAsset("platforms/prop_portal_ring_4f.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return propPortal;
    }

    public static synchronized Bitmap getChainLink() {
        if (am == null) return null;
        if (!chainTried) {
            chainTried = true;
            propChain = decodeAsset("platforms/prop_chain_link.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return propChain;
    }

    public static synchronized Bitmap getWeapon(int weaponId) {
        if (am == null || weaponId < 0 || weaponId >= WEAPON_FILES.length) return null;
        if (!weaponTried[weaponId]) {
            weaponTried[weaponId] = true;
            weapons[weaponId] = decodeAsset(WEAPON_FILES[weaponId], Bitmap.Config.ARGB_8888, 1);
        }
        return weapons[weaponId];
    }

    public static synchronized Bitmap getHelmet(int headId) {
        if (am == null || headId < 0 || headId >= HELMET_FILES.length) return null;
        if (!helmetTried[headId]) {
            helmets[headId] = decodeAsset(HELMET_FILES[headId], Bitmap.Config.ARGB_8888, 1);
            helmetTried[headId] = true;
        }
        return helmets[headId];
    }

    public static synchronized Bitmap getVfx(int vfxKind) {
        if (am == null || vfxKind < 0 || vfxKind >= VFX_COUNT) return null;
        if (!vfxTried[vfxKind]) {
            vfxTried[vfxKind] = true;
            vfx[vfxKind] = decodeAsset(VFX_FILES[vfxKind], Bitmap.Config.ARGB_8888, 1);
        }
        return vfx[vfxKind];
    }

    public static synchronized Bitmap getDharmaWheel() {
        if (am == null) return null;
        if (!dharmaWheelTried) {
            dharmaWheelTried = true;
            bmpDharmaWheel = decodeAsset("boss/mahoraga_wheel_256.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpDharmaWheel;
    }

    public static synchronized Bitmap getMahoragaHelm() {
        if (am == null) return null;
        if (!mahoragaHelmTried) {
            mahoragaHelmTried = true;
            bmpMahoragaHelm = decodeAsset("boss/mahoraga_head_256.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpMahoragaHelm;
    }

    /** Draws Mahoraga's helmet snapped to stickman head (256x256 RGBA, HAT_ANCHOR (128,152) r=44). */
    public static boolean drawMahoragaHelm(Canvas c, Paint p, float cx, float cy, float headR, float facing) {
        Bitmap bmp = getMahoragaHelm();
        if (bmp == null || bmp.isRecycled()) return false;
        float size = headR * 5.20f;
        float offY = (152f - 128f) / 256f * size;
        c.save();
        c.translate(cx, cy);
        if (facing < 0f) c.scale(-1f, 1f);
        sDst.set(-size * 0.5f, -size * 0.5f - offY, size * 0.5f, size * 0.5f - offY);
        p.setFilterBitmap(true);
        p.setAlpha(255);
        c.drawBitmap(bmp, null, sDst, p);
        c.restore();
        return true;
    }

    /** Draws Mahoraga's Studio Grade v3 full muscular torso + chest beads + dark hakama rig. */
    public static boolean drawMahoragaBossRig(Canvas c, Paint p, float cx, float cy, float bodyScale, float facing) {
        Bitmap bmp = getMahoragaBossRig();
        if (bmp == null || bmp.isRecycled()) return false;
        float size = 148f * bodyScale;
        c.save();
        c.translate(cx, cy + 8f * bodyScale);
        if (facing < 0f) c.scale(-1f, 1f);
        sDst.set(-size * 0.5f, -size * 0.54f, size * 0.5f, size * 0.46f);
        p.setFilterBitmap(true);
        p.setAlpha(255);
        c.drawBitmap(bmp, null, sDst, p);
        c.restore();
        return true;
    }

    /**
     * Draws the forged golden 8-handled Dharma Wheel floating above Mahoraga's head.
     * Supports both single 512x512 rotatable WebP and multi-frame sprite sheets.
     */
    public static void drawDharmaWheel(Canvas c, Paint p, float cx, float cy,
                                       float size, float angleDeg, float adaptCharge) {
        Bitmap bmp = getDharmaWheel();
        c.save();
        c.translate(cx, cy);
        if (bmp != null && !bmp.isRecycled()) {
            int cell = bmp.getHeight();
            int nFrames = Math.max(1, bmp.getWidth() / Math.max(1, cell));
            if (nFrames == 1) {
                c.rotate(angleDeg);
                sSrc.set(0, 0, bmp.getWidth(), bmp.getHeight());
            } else {
                int fIdx = ((int) Math.floor(angleDeg / 5.625f)) % nFrames;
                if (fIdx < 0) fIdx += nFrames;
                sSrc.set(fIdx * cell, 0, (fIdx + 1) * cell, cell);
            }
            float half = size * 0.5f;
            sDst.set(-half, -half, half, half);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(bmp, sSrc, sDst, p);
        } else {
            float rx = size * 0.44f, ry = size * 0.44f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2.5f, size * 0.06f));
            p.setColor(0xFFFACC15);
            sDst.set(-rx, -ry, rx, ry);
            c.drawOval(sDst, p);
        }
        if (adaptCharge > 0.72f) {
            int a = (int) (135f * Math.min(1f, (adaptCharge - 0.72f) / 0.28f));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.8f);
            p.setColor(0x00FFF176 | (a << 24));
            sDst.set(-size * 0.52f, -size * 0.52f, size * 0.52f, size * 0.52f);
            c.drawOval(sDst, p);
        }
        c.restore();
    }

    /**
     * Draws a pivot-locked 4-state weapon sprite centered at hand (hx, hy), rotated by aimAngleRad.
     * Contract: 1024x256 sheet (4 x 256x256), grip strictly at local (64, 128), facing 0 deg right.
     * Returns true if drawn via sprite, false if caller should fall back to procedural draw.
     */
    public static boolean drawWeaponSprite(Canvas c, Paint p, int weaponId, int frameIdx,
                                           float hx, float hy, float aimAngleRad, float reachWorld) {
        Bitmap bmp = getWeapon(weaponId);
        if (bmp == null || bmp.isRecycled()) return false;
        int f = Math.max(0, Math.min(3, frameIdx));
        int cell = bmp.getHeight(); // 256
        sSrc.set(f * cell, 0, (f + 1) * cell, cell);

        // Scale so the 192px weapon span (from grip x=64 to tip x=256) matches world reach cleanly
        float spriteSize = Math.max(82f, reachWorld * 1.48f);
        float pivotX = spriteSize * 0.25f; // 64 / 256
        float pivotY = spriteSize * 0.50f; // 128 / 256

        c.save();
        c.translate(hx, hy);
        c.rotate((float) Math.toDegrees(aimAngleRad));
        // Flip vertically when aiming left so hammers/guns/watches never appear upside-down
        if (Math.cos(aimAngleRad) < 0f) {
            c.scale(1f, -1f);
        }
        sDst.set(-pivotX, -pivotY, spriteSize - pivotX, spriteSize - pivotY);
        p.setFilterBitmap(true);
        c.drawBitmap(bmp, sSrc, sDst, p);
        c.restore();
        return true;
    }

    /**
     * Draws a transparent stickman helmet/hairpiece snapped onto head circle (cx, cy, headR).
     * Contract: 256x256 RGBA with stickman head centered at (128, 138), radius 56.
     */
    public static boolean drawHelmetSprite(Canvas c, Paint p, int headId,
                                           float cx, float cy, float headR, float facing) {
        Bitmap bmp = getHelmet(headId);
        if (bmp == null || bmp.isRecycled()) return false;
        // Scale: 56px head radius in 256px sprite -> spriteSize = headR * (256 / 56) = headR * 4.57f
        float size = headR * 4.45f;
        float offY = (138f - 128f) / 256f * size;

        c.save();
        c.translate(cx, cy);
        if (facing < 0f) c.scale(-1f, 1f);
        sDst.set(-size * 0.5f, -size * 0.5f - offY, size * 0.5f, size * 0.5f - offY);
        p.setFilterBitmap(true);
        c.drawBitmap(bmp, null, sDst, p);
        c.restore();
        return true;
    }

    /**
     * Draws a single frame (0..3) of an angle-aware 1024x256 VFX sprite sheet.
     */
    public static void drawVfxFrame(Canvas c, Paint p, int vfxKind, int frameIdx,
                                    float x, float y, float angleRad, float size, int alpha) {
        Bitmap bmp = getVfx(vfxKind);
        if (bmp == null || bmp.isRecycled()) return;
        int f = Math.max(0, Math.min(3, frameIdx));
        int cell = bmp.getHeight();
        sSrc.set(f * cell, 0, (f + 1) * cell, cell);

        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(angleRad));
        if (vfxKind == VFX_WIND_CANNON) {
            // Origin at left (24, 128) in 256x256 cell so cone shoots forward from fist!
            float ox = size * (24f / 256f);
            sDst.set(-ox, -size * 0.5f, size - ox, size * 0.5f);
        } else if (vfxKind == VFX_DUST_SPARKS) {
            // Ground pivot at (128, 204)
            float oy = size * (204f / 256f);
            sDst.set(-size * 0.5f, -oy, size * 0.5f, size - oy);
        } else {
            // Centered pivot at (128, 128)
            sDst.set(-size * 0.5f, -size * 0.5f, size * 0.5f, size * 0.5f);
        }
        p.setFilterBitmap(true);
        p.setAlpha(Math.max(0, Math.min(255, alpha)));
        c.drawBitmap(bmp, sSrc, sDst, p);
        p.setAlpha(255);
        c.restore();
    }

    /** Draws a textured foreground platform beam with subtle overhang for visual polish. */
    public static boolean drawPlatformSprite(Canvas c, Paint p, int arenaId, int platType,
                                             float x, float y, float w, float h) {
        Bitmap bmp = getPlatform(arenaId, platType);
        if (bmp == null || bmp.isRecycled()) return false;
        float padY = (platType == ArenaDef.PLAT_ICE || arenaId == 2) ? h * 0.30f : h * 0.14f;
        sDst.set(x - 4f, y - padY * 0.45f, x + w + 4f, y + h + padY);
        p.setFilterBitmap(true);
        p.setAlpha(255);
        c.drawBitmap(bmp, null, sDst, p);
        return true;
    }

    private static Bitmap decodeAsset(String relPath, Bitmap.Config cfg, int sampleSize) {
        if (am == null) return null;
        InputStream is = null;
        try {
            is = am.open(BASE + relPath);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = cfg;
            opts.inScaled = false;
            if (sampleSize > 1) opts.inSampleSize = sampleSize;
            return BitmapFactory.decodeStream(is, null, opts);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (is != null) {
                try { is.close(); } catch (Throwable ignored) {}
            }
        }
    }

    public static synchronized Bitmap getMahoragaPortrait() {
        if (am == null) return null;
        if (!portraitTried) {
            portraitTried = true;
            bmpMahoragaPortrait = decodeAsset("boss/mahoraga_portrait_512.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpMahoragaPortrait;
    }

    public static synchronized Bitmap getBossBtnIcon() {
        if (am == null) return null;
        if (!bossBtnTried) {
            bossBtnTried = true;
            bmpBossBtnIcon = decodeAsset("boss/mahoraga_boss_btn_icon_256.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpBossBtnIcon;
    }

    public static synchronized Bitmap getShibuyaThumb() {
        if (am == null) return null;
        if (!shibuyaThumbTried) {
            shibuyaThumbTried = true;
            bmpShibuyaThumb = decodeAsset("boss/thumb_shibuya_ruin.webp", Bitmap.Config.RGB_565, 1);
        }
        return bmpShibuyaThumb;
    }

    public static synchronized Bitmap getBossGauntletBg() {
        if (am == null) return null;
        if (!bossBgTried) {
            bossBgTried = true;
            bmpBossGauntletBg = decodeAsset("boss/bg_boss_gauntlet_shrine.webp", Bitmap.Config.RGB_565, 1);
        }
        return bmpBossGauntletBg;
    }

    public static synchronized Bitmap getBossGauntletWheel() {
        if (am == null) return null;
        if (!bossWheelTried) {
            bossWheelTried = true;
            bmpBossGauntletWheel = decodeAsset("boss/boss_gauntlet_wheel.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpBossGauntletWheel;
    }

    public static synchronized Bitmap getBossMedallionLocked() {
        if (am == null) return null;
        if (!bossLockedTried) {
            bossLockedTried = true;
            bmpBossMedallionLocked = decodeAsset("boss/boss_medallion_locked.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpBossMedallionLocked;
    }

    public static synchronized Bitmap getMahoragaSelectorBust() {
        if (am == null) return null;
        if (!mhrgBustTried) {
            mhrgBustTried = true;
            bmpMahoragaSelectorBust = decodeAsset("boss/mahoraga_selector_bust.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpMahoragaSelectorBust;
    }

    public static synchronized Bitmap getMahoragaSelectorAnim4f() {
        if (am == null) return null;
        if (!mhrgAnimTried) {
            mhrgAnimTried = true;
            bmpMahoragaSelectorAnim4f = decodeAsset("boss/mahoraga_selector_anim_4f.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpMahoragaSelectorAnim4f;
    }

    public static synchronized Bitmap getMahoragaBossRig() {
        if (am == null) return null;
        if (!mhrgRigTried) {
            mhrgRigTried = true;
            bmpMahoragaBossRig = decodeAsset("boss/mahoraga_boss_rig.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpMahoragaBossRig;
    }

    public static synchronized Bitmap getPrepareDojoBg() {
        if (am == null) return null;
        if (!prepBgTried) {
            prepBgTried = true;
            bmpPrepareDojoBg = decodeAsset("ui/bg_prepare_dojo.webp", Bitmap.Config.RGB_565, 1);
        }
        return bmpPrepareDojoBg;
    }

    public static synchronized Bitmap getVersusSetupBg() {
        if (am == null) return null;
        if (!vsBgTried) {
            vsBgTried = true;
            bmpVersusSetupBg = decodeAsset("ui/bg_versus_setup.webp", Bitmap.Config.RGB_565, 1);
        }
        return bmpVersusSetupBg;
    }

    public static synchronized Bitmap getBattleModeBadge() {
        if (am == null) return null;
        if (!battleBadgeTried) {
            battleBadgeTried = true;
            bmpBattleModeBadge = decodeAsset("ui/badge_battle_mode.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpBattleModeBadge;
    }

    public static synchronized Bitmap getBossAnimSheet(int animId) {
        if (am == null || animId < 0 || animId >= bossAnims.length) return null;
        if (!bossAnimTried[animId]) {
            bossAnimTried[animId] = true;
            bossAnims[animId] = decodeAsset(BOSS_ANIM_FILES[animId], Bitmap.Config.ARGB_8888, 1);
        }
        return bossAnims[animId];
    }

    public static int getBossAnimFrameCount(int animId) {
        if (animId < 0 || animId >= BOSS_ANIM_FRAMES.length) return 4;
        return BOSS_ANIM_FRAMES[animId];
    }

    public static boolean drawBossAnimFrame(Canvas c, Paint p, int animId, int frameIdx,
                                            float footX, float footY, float drawSize, float facing) {
        Bitmap bmp = getBossAnimSheet(animId);
        if (bmp == null || bmp.isRecycled()) return false;
        int count = getBossAnimFrameCount(animId);
        int f = ((frameIdx % count) + count) % count;
        int cell = bmp.getHeight();
        sSrc.set(f * cell, 0, (f + 1) * cell, cell);
        float footRatio = 232f / 256f;
        c.save();
        c.translate(footX, footY);
        if (facing < 0f) c.scale(-1f, 1f);
        sDst.set(-drawSize * 0.5f, -drawSize * footRatio, drawSize * 0.5f, drawSize * (1f - footRatio));
        p.setFilterBitmap(true);
        c.drawBitmap(bmp, sSrc, sDst, p);
        c.restore();
        return true;
    }

    public static synchronized Bitmap getBossTelegraphRing() {
        if (am == null) return null;
        if (!bossRingTried) { bossRingTried = true; bmpBossTelegraphRing = decodeAsset("vfx/vfx_boss_telegraph_ring.webp", Bitmap.Config.ARGB_8888, 1); }
        return bmpBossTelegraphRing;
    }

    public static synchronized Bitmap getBossShockwave4f() {
        if (am == null) return null;
        if (!bossShockTried) { bossShockTried = true; bmpBossShockwave4f = decodeAsset("vfx/vfx_boss_shockwave_4f.webp", Bitmap.Config.ARGB_8888, 1); }
        return bmpBossShockwave4f;
    }

    public static synchronized Bitmap getBossFootstepDust4f() {
        if (am == null) return null;
        if (!bossDustTried) { bossDustTried = true; bmpBossFootstepDust4f = decodeAsset("vfx/vfx_boss_footstep_dust_4f.webp", Bitmap.Config.ARGB_8888, 1); }
        return bmpBossFootstepDust4f;
    }

    public static void drawBossShockwaveFrame(Canvas c, Paint p, int frameIdx, float footX, float footY, float size, int alpha) {
        Bitmap bmp = getBossShockwave4f();
        if (bmp == null || bmp.isRecycled()) return;
        int f = Math.max(0, Math.min(3, frameIdx));
        int cell = bmp.getHeight();
        sSrc.set(f * cell, 0, (f + 1) * cell, cell);
        float oy = size * (232f / 256f);
        sDst.set(footX - size * 0.5f, footY - oy, footX + size * 0.5f, footY + (size - oy));
        p.setFilterBitmap(true); p.setAlpha(Math.max(0, Math.min(255, alpha)));
        c.drawBitmap(bmp, sSrc, sDst, p); p.setAlpha(255);
    }

    public static synchronized Bitmap getHeroClash() {
        if (am == null) return null;
        if (!heroClashTried) { heroClashTried = true; bmpHeroClash = decodeAsset("ui/ui_main_hero_clash.webp", Bitmap.Config.ARGB_8888, 1); }
        return bmpHeroClash;
    }

    public static synchronized Bitmap getPanelObsidianGold() {
        if (am == null) return null;
        if (!panelObsTried) { panelObsTried = true; bmpPanelObsidianGold = decodeAsset("ui/ui_panel_obsidian_gold.webp", Bitmap.Config.ARGB_8888, 1); }
        return bmpPanelObsidianGold;
    }

    public static synchronized Bitmap getBtnCrimsonSculpt() {
        if (am == null) return null;
        if (!btnCrimTried) { btnCrimTried = true; bmpBtnCrimsonSculpt = decodeAsset("ui/ui_btn_crimson_sculpt.webp", Bitmap.Config.ARGB_8888, 1); }
        return bmpBtnCrimsonSculpt;
    }

    public static synchronized Bitmap getUiIcon(int iconId) {
        if (am == null || iconId < 0 || iconId >= uiIcons.length) return null;
        if (!uiIconTried[iconId]) { uiIconTried[iconId] = true; uiIcons[iconId] = decodeAsset(UI_ICON_FILES[iconId], Bitmap.Config.ARGB_8888, 1); }
        return uiIcons[iconId];
    }

    public static boolean drawUiIcon(Canvas c, Paint p, int iconId, float cx, float cy, float size) {
        Bitmap bmp = getUiIcon(iconId);
        if (bmp == null || bmp.isRecycled()) return false;
        sDst.set(cx - size * 0.5f, cy - size * 0.5f, cx + size * 0.5f, cy + size * 0.5f);
        p.setFilterBitmap(true); p.setAlpha(255);
        c.drawBitmap(bmp, null, sDst, p);
        return true;
    }

    public static boolean drawNineSlice(Canvas c, Paint p, Bitmap bmp, float x, float y, float w, float h, int borderPx) {
        if (bmp == null || bmp.isRecycled() || w <= 2f || h <= 2f) return false;
        int bw = bmp.getWidth(), bh = bmp.getHeight();
        int b = Math.min(borderPx, Math.min(bw / 3, bh / 3));
        float db = Math.min((float) b * 0.65f, Math.min(w * 0.3f, h * 0.3f));
        p.setFilterBitmap(true); p.setAlpha(255);
        int[] sx = { 0, b, bw - b, bw };
        int[] sy = { 0, b, bh - b, bh };
        float[] dx = { x, x + db, x + w - db, x + w };
        float[] dy = { y, y + db, y + h - db, y + h };
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                sSrc.set(sx[col], sy[row], sx[col + 1], sy[row + 1]);
                sDst.set(dx[col], dy[row], dx[col + 1], dy[row + 1]);
                c.drawBitmap(bmp, sSrc, sDst, p);
            }
        }
        return true;
    }
}
