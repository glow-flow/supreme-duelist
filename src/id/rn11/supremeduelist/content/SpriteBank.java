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
    public static final int VFX_ADAPT_PULSE   = 6;
    public static final int VFX_COUNT         = 7;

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
        "weapons/wpn_19_banana_cannon.webp"
    };

    private static final String[] PLAT_FILES = {
        "platforms/plat_wood_bridge.webp",     // 0
        "platforms/plat_stone_temple.webp",    // 1
        "platforms/plat_steel_hazard.webp",    // 2
        "platforms/plat_glacial_ice.webp",     // 3
        "platforms/plat_glass_iron.webp",      // 4
        "platforms/plat_obsidian_rune.webp"    // 5
    };

    private static final String[] VFX_FILES = {
        "vfx/vfx_slash_smear_cyan.webp",
        "vfx/vfx_slash_smear_crimson.webp",
        "vfx/vfx_wind_cannon.webp",
        "vfx/vfx_gravity_pulse.webp",
        "vfx/vfx_impact_hitstop.webp",
        "vfx/vfx_dust_sparks.webp",
        "vfx/vfx_adapt_pulse.webp"
    };

    private static AssetManager am;

    // Single active arena cache (keeps RAM low!)
    private static int cachedArenaId = Integer.MIN_VALUE;
    private static Bitmap cachedArenaBmp = null;

    private static final Bitmap[] weapons = new Bitmap[20];
    private static final boolean[] weaponTried = new boolean[20];

    private static final Bitmap[] helmets = new Bitmap[16];
    private static final boolean[] helmetTried = new boolean[16];

    private static final Bitmap[] platforms = new Bitmap[6];
    private static final boolean[] platTried = new boolean[6];

    private static final Bitmap[] vfx = new Bitmap[VFX_COUNT];
    private static final boolean[] vfxTried = new boolean[VFX_COUNT];

    private static Bitmap propSaw, propPortal, propChain, bmpDharmaWheel, bmpMahoragaHelm;
    private static boolean sawTried, portalTried, chainTried, dharmaWheelTried, mahoragaHelmTried;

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
            default: return 0;             // wood bridge (Werewolf, Airship, Survival)
        }
    }

    public static Bitmap getArena(int arenaId) {
        if (am == null) return null;
        if (cachedArenaId == arenaId) return cachedArenaBmp;
        if (cachedArenaBmp != null && !cachedArenaBmp.isRecycled()) {
            try { cachedArenaBmp.recycle(); } catch (Throwable ignored) {}
        }
        cachedArenaId = arenaId;
        cachedArenaBmp = decodeAsset(arenaFileForId(arenaId), Bitmap.Config.RGB_565, 2);
        return cachedArenaBmp;
    }

    public static Bitmap getPlatform(int arenaId, int platType) {
        if (am == null) return null;
        int idx = platIndexForArena(arenaId, platType);
        if (!platTried[idx]) {
            platTried[idx] = true;
            platforms[idx] = decodeAsset(PLAT_FILES[idx], Bitmap.Config.ARGB_8888, 1);
        }
        return platforms[idx];
    }

    public static Bitmap getSawblade() {
        if (am == null) return null;
        if (!sawTried) {
            sawTried = true;
            propSaw = decodeAsset("platforms/prop_sawblade_4f.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return propSaw;
    }

    public static Bitmap getPortalRing() {
        if (am == null) return null;
        if (!portalTried) {
            portalTried = true;
            propPortal = decodeAsset("platforms/prop_portal_ring_4f.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return propPortal;
    }

    public static Bitmap getChainLink() {
        if (am == null) return null;
        if (!chainTried) {
            chainTried = true;
            propChain = decodeAsset("platforms/prop_chain_link.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return propChain;
    }

    public static Bitmap getWeapon(int weaponId) {
        if (am == null || weaponId < 0 || weaponId >= WEAPON_FILES.length) return null;
        if (!weaponTried[weaponId]) {
            weaponTried[weaponId] = true;
            weapons[weaponId] = decodeAsset(WEAPON_FILES[weaponId], Bitmap.Config.ARGB_8888, 1);
        }
        return weapons[weaponId];
    }

    public static Bitmap getHelmet(int headId) {
        if (am == null) return null;
        int idx = ((headId % 16) + 16) % 16;
        if (!helmetTried[idx]) {
            helmetTried[idx] = true;
            String fname = String.format("helmets/helm_%02d.webp", idx);
            helmets[idx] = decodeAsset(fname, Bitmap.Config.ARGB_8888, 1);
        }
        return helmets[idx];
    }

    public static Bitmap getVfx(int vfxKind) {
        if (am == null || vfxKind < 0 || vfxKind >= VFX_COUNT) return null;
        if (!vfxTried[vfxKind]) {
            vfxTried[vfxKind] = true;
            vfx[vfxKind] = decodeAsset(VFX_FILES[vfxKind], Bitmap.Config.ARGB_8888, 1);
        }
        return vfx[vfxKind];
    }

    public static Bitmap getDharmaWheel() {
        if (am == null) return null;
        if (!dharmaWheelTried) {
            dharmaWheelTried = true;
            bmpDharmaWheel = decodeAsset("vfx/dharma_wheel.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpDharmaWheel;
    }

    public static Bitmap getMahoragaHelm() {
        if (am == null) return null;
        if (!mahoragaHelmTried) {
            mahoragaHelmTried = true;
            bmpMahoragaHelm = decodeAsset("helmets/mahoraga_helm.webp", Bitmap.Config.ARGB_8888, 1);
        }
        return bmpMahoragaHelm;
    }

    /** Draws Mahoraga's helmet snapped to stickman head (256x256 RGBA, head at (128,138) r=56). */
    public static boolean drawMahoragaHelm(Canvas c, Paint p, float cx, float cy, float headR, float facing) {
        Bitmap bmp = getMahoragaHelm();
        if (bmp == null || bmp.isRecycled()) return false;
        float size = headR * 4.55f;
        float offY = (138f - 128f) / 256f * size;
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

    /**
     * Draws the 8-frame 2D Side-View Horizontal Dharma Wheel floating above Mahoraga's head.
     * Sprite sheet: 2048x256 RGBA (8 cells x 256x256), each frame rotates 5.625 deg (45 deg full loop).
     */
    public static void drawDharmaWheel(Canvas c, Paint p, float cx, float cy,
                                       float size, float angleDeg, float adaptCharge) {
        Bitmap bmp = getDharmaWheel();
        c.save();
        c.translate(cx, cy);
        if (bmp != null && !bmp.isRecycled()) {
            int cell = bmp.getHeight();
            int nFrames = Math.max(1, bmp.getWidth() / Math.max(1, cell));
            int fIdx = ((int) Math.floor(angleDeg / 5.625f)) % nFrames;
            if (fIdx < 0) fIdx += nFrames;
            sSrc.set(fIdx * cell, 0, (fIdx + 1) * cell, cell);
            float half = size * 0.5f;
            sDst.set(-half, -half, half, half);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(bmp, sSrc, sDst, p);
        } else {
            // Procedural side-view golden ellipse fallback
            float rx = size * 0.44f, ry = size * 0.16f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2.5f, size * 0.06f));
            p.setColor(0xFFFACC15);
            sDst.set(-rx, -ry, rx, ry);
            c.drawOval(sDst, p);
        }
        if (adaptCharge > 0.72f) {
            int a = (int) (135f * Math.min(1f, (adaptCharge - 0.72f) / 0.28f));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.4f);
            p.setColor(0x00FFF176 | (a << 24));
            sDst.set(-size * 0.48f, -size * 0.19f, size * 0.48f, size * 0.19f);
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
        p.setAlpha(255);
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
        p.setAlpha(255);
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
}
