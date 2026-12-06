package id.rn11.supremeduelist.content;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * 20 Unique Weapons (10 Classic/Melee + 10 Anime, Sci-Fi & Meme Chaos)
 * with thick #080E18 cartoon ink outlines, flat 2D cel-shading, and centered
 * 45-degree card illustrations for the 3-column Weapon Picker Drawer.
 */
public final class WeaponDef {
    public static final int AB_RED    = 0xFFFF3B5C;
    public static final int AB_PURPLE = 0xFFBB44FF;
    public static final int AB_GREEN  = 0xFF00E676;
    public static final int AB_BLUE   = 0xFF00D4FF;

    public static final int CAT_MELEE = 0;
    public static final int CAT_ANIME = 1;
    public static final int PLAYER_WEAPON_COUNT = 40;
    public static final int ID_SWORD_OF_EXTERMINATION = 40;

    private static final int INK = 0xFF080E18;
    private static final Path S_PATH = new Path();
    private static final RectF S_RECT = new RectF();

    public final int id;
    public final String name;
    public final String tag;
    public final int category;
    public final float damage;
    public final float reach;
    public final float knockback;
    public final float cooldown;
    public final int primaryColor;
    public final int accentColor;
    public final int[] abilityColors;

    public WeaponDef(int id, String name, String tag, int category,
                     float damage, float reach, float knockback, float cooldown,
                     int primaryColor, int accentColor, int[] abilityColors) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.category = category;
        this.damage = damage;
        this.reach = reach;
        this.knockback = knockback;
        this.cooldown = cooldown;
        this.primaryColor = primaryColor;
        this.accentColor = accentColor;
        this.abilityColors = abilityColors;
    }

    public static final WeaponDef[] ALL = {
        new WeaponDef(0, "Dual Katana", "Flash Cross-Slash", CAT_MELEE,
            18f, 92f, 520f, 3.6f, 0xFFE2E8F0, 0xFF00E5FF, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(1, "Gravity Hammer", "Singularity Slam", CAT_MELEE,
            28f, 98f, 860f, 4.8f, 0xFF94A3B8, 0xFFA855F7, new int[]{AB_PURPLE, AB_RED}),
        new WeaponDef(2, "Chain Scythe", "Reaper Hook", CAT_MELEE,
            20f, 108f, 560f, 4.0f, 0xFFCBD5E1, 0xFFEF4444, new int[]{AB_PURPLE, AB_GREEN}),
        new WeaponDef(3, "Portal Blade", "Blink Rift", CAT_MELEE,
            17f, 88f, 480f, 4.2f, 0xFF38BDF8, 0xFFFF8C00, new int[]{AB_BLUE, AB_PURPLE}),
        new WeaponDef(4, "Power Pole", "Nyoibo Extend 3x", CAT_MELEE,
            19f, 118f, 640f, 3.2f, 0xFFDC2626, 0xFFFACC15, new int[]{AB_RED, AB_GREEN}),
        new WeaponDef(5, "Twin Lightsaber", "Saber Boomerang", CAT_MELEE,
            21f, 96f, 540f, 3.8f, 0xFF22D3EE, 0xFFEC4899, new int[]{AB_BLUE, AB_RED}),
        new WeaponDef(6, "Boomerang Axe", "Orbit Cleave", CAT_MELEE,
            23f, 90f, 680f, 4.0f, 0xFFF59E0B, 0xFF78350F, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(7, "Yo-Yo Sawblade", "Grinder Lock", CAT_MELEE,
            19f, 95f, 520f, 4.1f, 0xFFE5E7EB, 0xFFFF3D00, new int[]{AB_RED, AB_GREEN}),
        new WeaponDef(8, "Ice Lance", "Glacier Freeze", CAT_MELEE,
            20f, 112f, 560f, 4.5f, 0xFF7DD3FC, 0xFFE0F2FE, new int[]{AB_BLUE, AB_PURPLE}),
        new WeaponDef(9, "Lightning Whip", "Thunder Snap", CAT_MELEE,
            18f, 115f, 500f, 3.9f, 0xFFFDE047, 0xFF38BDF8, new int[]{AB_BLUE, AB_GREEN}),
        new WeaponDef(10, "Serious Gloves", "Wind Cannon", CAT_ANIME,
            30f, 70f, 980f, 4.6f, 0xFFEF4444, 0xFFFDE047, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(11, "Kame Gauntlets", "Hyper Beam Clash", CAT_ANIME,
            22f, 74f, 680f, 4.8f, 0xFF3B82F6, 0xFF00E5FF, new int[]{AB_BLUE, AB_RED}),
        new WeaponDef(12, "Hollow Void Orb", "Blue/Red/Purple", CAT_ANIME,
            21f, 84f, 720f, 4.5f, 0xFFA855F7, 0xFF38BDF8, new int[]{AB_BLUE, AB_RED, AB_PURPLE}),
        new WeaponDef(13, "Domain Katana", "Delayed Cut Zone", CAT_ANIME,
            22f, 98f, 600f, 4.4f, 0xFF1E1B4B, 0xFFFF2E63, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(14, "Black Hole Gun", "Singularity Pull", CAT_ANIME,
            16f, 80f, 520f, 5.2f, 0xFF312E81, 0xFFC084FC, new int[]{AB_PURPLE, AB_BLUE}),
        new WeaponDef(15, "Chrono Watch", "Time-Stop Field", CAT_ANIME,
            18f, 76f, 560f, 5.5f, 0xFFFACC15, 0xFF22D3EE, new int[]{AB_BLUE, AB_GREEN}),
        new WeaponDef(16, "Magnet Claws", "Pull & Catapult", CAT_ANIME,
            19f, 82f, 690f, 3.8f, 0xFFEF4444, 0xFF3B82F6, new int[]{AB_PURPLE, AB_RED}),
        new WeaponDef(17, "Uno Reverse", "NO U! Parry 1.4x", CAT_ANIME,
            15f, 78f, 740f, 3.5f, 0xFF22C55E, 0xFFFACC15, new int[]{AB_GREEN, AB_RED}),
        new WeaponDef(18, "Nokia 3310", "Concrete Cracker", CAT_ANIME,
            29f, 88f, 920f, 4.6f, 0xFF1E3A8A, 0xFF86EFAC, new int[]{AB_RED, AB_BLUE}),
        new WeaponDef(19, "Banana Cannon", "Slip-ocalypse", CAT_ANIME,
            16f, 84f, 540f, 3.8f, 0xFFFACC15, 0xFFA16207, new int[]{AB_GREEN, AB_RED}),
        // === 20 NEW BALANCED WEAPONS (ID 20..39 — Mahoraga 0..19 untouched) ===
        new WeaponDef(20, "Vampire Fang", "Blood Drain 35%", CAT_ANIME,
            19f, 94f, 520f, 4.2f, 0xFF991B1B, 0xFFFF1744, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(21, "Crimson Halberd", "Sky Cleave", CAT_MELEE,
            24f, 116f, 700f, 4.3f, 0xFFCBD5E1, 0xFFEF4444, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(22, "Dual Sai", "Twin Deflect", CAT_MELEE,
            17f, 82f, 500f, 3.4f, 0xFFE2E8F0, 0xFF10B981, new int[]{AB_GREEN, AB_BLUE}),
        new WeaponDef(23, "Dragon Spear", "Flame Thrust", CAT_MELEE,
            21f, 118f, 620f, 4.0f, 0xFFF59E0B, 0xFFF97316, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(24, "Saw Cleaver", "Rending Lunge", CAT_MELEE,
            23f, 96f, 640f, 4.1f, 0xFF78716C, 0xFFF97316, new int[]{AB_RED, AB_GREEN}),
        new WeaponDef(25, "Morning Star", "Crushing Flail", CAT_MELEE,
            26f, 102f, 800f, 4.6f, 0xFF475569, 0xFFF59E0B, new int[]{AB_PURPLE, AB_RED}),
        new WeaponDef(26, "Shuriken Fan", "3-Way Gale", CAT_MELEE,
            16f, 86f, 510f, 3.7f, 0xFF312E81, 0xFF38BDF8, new int[]{AB_BLUE, AB_GREEN}),
        new WeaponDef(27, "Bone Club", "Primal Quake", CAT_MELEE,
            27f, 92f, 840f, 4.7f, 0xFFFEF3C7, 0xFFFDE047, new int[]{AB_RED, AB_PURPLE}),
        new WeaponDef(28, "Plasma Katana", "Ion Blink", CAT_MELEE,
            20f, 96f, 540f, 3.9f, 0xFF1E293B, 0xFF22D3EE, new int[]{AB_BLUE, AB_PURPLE}),
        new WeaponDef(29, "War Trident", "Tidal Wave", CAT_MELEE,
            22f, 114f, 680f, 4.3f, 0xFF0E7490, 0xFF67E8F9, new int[]{AB_BLUE, AB_GREEN}),
        new WeaponDef(30, "Phoenix Bow", "Solar Arrow", CAT_ANIME,
            18f, 84f, 560f, 3.6f, 0xFFEA580C, 0xFFFACC15, new int[]{AB_RED, AB_BLUE}),
        new WeaponDef(31, "Railgun MK-II", "Hyper Rail", CAT_ANIME,
            23f, 88f, 740f, 4.9f, 0xFF1D4ED8, 0xFF38BDF8, new int[]{AB_BLUE, AB_RED}),
        new WeaponDef(32, "Frost Chakram", "Cryo Orbit", CAT_ANIME,
            18f, 88f, 520f, 4.1f, 0xFF7DD3FC, 0xFFE0F2FE, new int[]{AB_BLUE, AB_PURPLE}),
        new WeaponDef(33, "Venom Blowgun", "Toxic Dart", CAT_ANIME,
            16f, 90f, 480f, 3.5f, 0xFF14532D, 0xFF22C55E, new int[]{AB_GREEN, AB_PURPLE}),
        new WeaponDef(34, "Meteor Staff", "Starfall", CAT_ANIME,
            22f, 104f, 700f, 4.8f, 0xFF581C87, 0xFFF97316, new int[]{AB_PURPLE, AB_RED}),
        new WeaponDef(35, "Soul Lantern", "Wisp Tether", CAT_ANIME,
            17f, 86f, 540f, 4.2f, 0xFF134E4A, 0xFF2DD4BF, new int[]{AB_PURPLE, AB_BLUE}),
        new WeaponDef(36, "Cyber Saw-Sword", "Overdrive Rev", CAT_ANIME,
            24f, 100f, 660f, 4.2f, 0xFF27272A, 0xFF84CC16, new int[]{AB_GREEN, AB_RED}),
        new WeaponDef(37, "Tesla Coil Rod", "Arc Surge", CAT_ANIME,
            19f, 106f, 560f, 4.3f, 0xFFD97706, 0xFF38BDF8, new int[]{AB_BLUE, AB_GREEN}),
        new WeaponDef(38, "Frying Pan", "CLANG! Crit", CAT_ANIME,
            25f, 80f, 860f, 4.1f, 0xFF334155, 0xFFFACC15, new int[]{AB_RED, AB_BLUE}),
        new WeaponDef(39, "Rubber Chicken", "Sonic Honk", CAT_ANIME,
            16f, 86f, 760f, 3.6f, 0xFFFDE047, 0xFFEF4444, new int[]{AB_GREEN, AB_RED}),
        new WeaponDef(40, "Sword of Extermination", "Positive Cleave", CAT_ANIME,
            16f, 76f, 560f, 3.8f, 0xFFF1F5F9, 0xFFFFD54F, new int[]{AB_RED, AB_PURPLE})
    };

    public static WeaponDef get(int id) {
        if (id < 0 || id >= ALL.length) return ALL[0];
        return ALL[id];
    }

    public static void drawWeapon(Canvas c, Paint p, WeaponDef w,
                                  float hx, float hy, float tx, float ty,
                                  float scale, boolean skillReady, int abColor) {
        float dx = tx - hx, dy = ty - hy;
        float len = (float) Math.hypot(dx, dy);
        if (len < 6f) len = 6f;
        float deg = (float) Math.toDegrees(Math.atan2(dy, dx));
        float s = Math.max(0.25f, scale);

        c.save();
        c.translate(hx, hy);
        c.rotate(deg);
        drawLocal(c, p, S_PATH, w, len, s, skillReady, abColor, false);
        c.restore();
    }

    /** Crisp 45-degree tilted 2D cartoon weapon icon for the 3-column Weapon Picker Drawer. */
    public static void drawWeaponCardIcon(Canvas c, Paint p, Path path, WeaponDef w,
                                          float cx, float cy, float size) {
        Path wp = (path != null) ? path : S_PATH;
        float len = size * 0.92f;
        float s = size / 78f;
        c.save();
        c.translate(cx, cy);
        c.rotate(-42f);
        c.translate(-len * 0.48f, 0f);
        drawLocal(c, p, wp, w, len, s, false, w.accentColor, true);
        c.restore();
    }

    private static void drawLocal(Canvas c, Paint p, Path path, WeaponDef w,
                                  float len, float s, boolean skillReady, int abColor, boolean isCard) {
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        float inkW = Math.max(2.0f, 2.8f * s);

        if (skillReady) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(12f * s);
            p.setColor((abColor & 0x00FFFFFF) | 0x55000000);
            c.drawLine(len * 0.05f, 0f, len * 0.96f, 0f, p);
        }

        switch (w.id) {
            case 0: // Dual Katana
            case 13: { // Domain Katana
                float gx = len * 0.22f;
                path.reset();
                path.moveTo(gx, -4.2f * s);
                path.quadTo(len * 0.68f, -4.8f * s, len, -5.8f * s);
                path.lineTo(len * 0.92f, 3.2f * s);
                path.quadTo(len * 0.62f, 3.6f * s, gx, 3.8f * s);
                path.close();
                fillInkPath(c, p, path, w.primaryColor, inkW);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * s); p.setColor(w.accentColor);
                c.drawLine(gx + 3f * s, -1.8f * s, len * 0.92f, -3.2f * s, p);
                fillInkRect(c, p, -4f * s, -3.2f * s, gx, 3.2f * s, 2f * s, w.id == 13 ? 0xFFFF2E63 : 0xFF334155, inkW);
                fillInkRect(c, p, gx - 2.5f * s, -8.5f * s, gx + 2.8f * s, 8.5f * s, 2f * s, 0xFFFFCA28, inkW);
                break;
            }
            case 1: { // Gravity Hammer
                fillInkRect(c, p, -4f * s, -3.5f * s, len * 0.72f, 3.5f * s, 2f * s, 0xFF475569, inkW);
                fillInkRect(c, p, len * 0.62f, -18f * s, len * 0.98f, 18f * s, 4f * s, w.primaryColor, inkW);
                fillInkCircle(c, p, len * 0.80f, 0f, 7.5f * s, w.accentColor, inkW * 0.85f);
                break;
            }
            case 2: { // Chain Scythe
                fillInkRect(c, p, -4f * s, -3f * s, len * 0.84f, 3f * s, 2f * s, 0xFF334155, inkW);
                path.reset();
                path.moveTo(len * 0.76f, -5f * s);
                path.quadTo(len * 1.02f, -3f * s, len * 0.98f, 10f * s);
                path.quadTo(len * 0.88f, 24f * s, len * 0.56f, 26f * s);
                path.quadTo(len * 0.78f, 14f * s, len * 0.78f, 3f * s);
                path.close();
                fillInkPath(c, p, path, w.accentColor, inkW);
                fillInkCircle(c, p, len * 0.80f, 0f, 4.5f * s, w.primaryColor, inkW * 0.8f);
                break;
            }
            case 3: { // Portal Blade
                float gx = len * 0.22f;
                path.reset();
                path.moveTo(gx, -5f * s); path.lineTo(len * 0.86f, -4.5f * s); path.lineTo(len, 0f);
                path.lineTo(len * 0.86f, 4.5f * s); path.lineTo(gx, 5f * s); path.close();
                fillInkPath(c, p, path, w.primaryColor, inkW);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f * s); p.setColor(w.accentColor);
                S_RECT.set(len * 0.52f, -12f * s, len * 0.64f, 12f * s);
                c.drawOval(S_RECT, p);
                fillInkRect(c, p, -4f * s, -3f * s, gx, 3f * s, 2f * s, 0xFF334155, inkW);
                fillInkRect(c, p, gx - 2f * s, -9f * s, gx + 3f * s, 9f * s, 2f * s, 0xFFE2E8F0, inkW);
                break;
            }
            case 4: { // Power Pole
                float x0 = isCard ? 0f : -len * 0.22f;
                fillInkRect(c, p, x0, -4.5f * s, len, 4.5f * s, 3f * s, w.primaryColor, inkW);
                fillInkRect(c, p, x0, -5.2f * s, x0 + 8f * s, 5.2f * s, 2f * s, w.accentColor, inkW);
                fillInkRect(c, p, len - 8f * s, -5.2f * s, len, 5.2f * s, 2f * s, w.accentColor, inkW);
                break;
            }
            case 5: { // Twin Lightsaber
                float hc = isCard ? len * 0.50f : len * 0.34f;
                float hh = len * 0.14f;
                float rear = isCard ? 0f : -len * 0.26f;
                fillInkRect(c, p, rear, -4f * s, hc - hh, 4f * s, 3f * s, w.accentColor, inkW);
                fillInkRect(c, p, hc + hh, -4f * s, len, 4f * s, 3f * s, w.primaryColor, inkW);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f * s); p.setColor(0xFFFFFFFF);
                c.drawLine(hc + hh + 3f * s, 0f, len - 3f * s, 0f, p);
                c.drawLine(rear + 3f * s, 0f, hc - hh - 3f * s, 0f, p);
                fillInkRect(c, p, hc - hh, -4.8f * s, hc + hh, 4.8f * s, 2f * s, 0xFF475569, inkW);
                break;
            }
            case 6: { // Boomerang Axe
                fillInkRect(c, p, -4f * s, -3.2f * s, len * 0.85f, 3.2f * s, 2f * s, w.accentColor, inkW);
                path.reset();
                path.moveTo(len * 0.58f, -4f * s);
                path.quadTo(len * 0.78f, -20f * s, len * 0.96f, -15f * s);
                path.quadTo(len * 0.92f, 0f, len * 0.96f, 15f * s);
                path.quadTo(len * 0.78f, 20f * s, len * 0.58f, 4f * s);
                path.close();
                fillInkPath(c, p, path, w.primaryColor, inkW);
                break;
            }
            case 7: { // Yo-Yo Sawblade
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.2f * s); p.setColor(0xFF94A3B8);
                c.drawLine(0f, 0f, len * 0.78f, 0f, p);
                float cx = len * 0.78f, r = 15f * s;
                path.reset();
                for (int i = 0; i < 16; i++) {
                    float a = (float) (i * Math.PI / 8.0);
                    float rr = (i % 2 == 0) ? r : r * 0.68f;
                    float px = cx + (float) Math.cos(a) * rr, py = (float) Math.sin(a) * rr;
                    if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                }
                path.close();
                fillInkPath(c, p, path, w.primaryColor, inkW);
                fillInkCircle(c, p, cx, 0f, 6f * s, w.accentColor, inkW * 0.8f);
                break;
            }
            case 8: { // Ice Lance
                fillInkRect(c, p, -4f * s, -3f * s, len * 0.45f, 3f * s, 2f * s, 0xFF0284C7, inkW);
                path.reset();
                path.moveTo(len * 0.40f, -9f * s);
                path.lineTo(len, 0f);
                path.lineTo(len * 0.40f, 9f * s);
                path.lineTo(len * 0.48f, 0f);
                path.close();
                fillInkPath(c, p, path, w.primaryColor, inkW);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f * s); p.setColor(0xFFFFFFFF);
                c.drawLine(len * 0.48f, 0f, len * 0.92f, 0f, p);
                break;
            }
            case 9: { // Lightning Whip
                fillInkRect(c, p, -4f * s, -3.5f * s, len * 0.22f, 3.5f * s, 2f * s, 0xFF334155, inkW);
                path.reset();
                path.moveTo(len * 0.20f, 0f);
                path.lineTo(len * 0.38f, -10f * s);
                path.lineTo(len * 0.56f, 9f * s);
                path.lineTo(len * 0.76f, -9f * s);
                path.lineTo(len, 2f * s);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(inkW * 2.3f); p.setColor(INK); c.drawPath(path, p);
                p.setStrokeWidth(inkW * 1.25f); p.setColor(w.primaryColor); c.drawPath(path, p);
                break;
            }
            case 10: // Serious Gloves
            case 11: { // Kame Gauntlets
                float gx = len * 0.55f;
                fillInkRect(c, p, len * 0.12f, -11f * s, gx, 11f * s, 5f * s, w.accentColor, inkW);
                fillInkCircle(c, p, gx + 10f * s, 0f, 15f * s, w.primaryColor, inkW);
                fillInkCircle(c, p, gx + 6f * s, -12f * s, 6.5f * s, w.primaryColor, inkW * 0.85f);
                break;
            }
            case 12: { // Hollow Void Orb
                float cx = len * 0.56f;
                fillInkCircle(c, p, cx - 10f * s, -9f * s, 9f * s, 0xFF38BDF8, inkW * 0.85f);
                fillInkCircle(c, p, cx + 10f * s, 9f * s, 9f * s, 0xFFFF3B5C, inkW * 0.85f);
                fillInkCircle(c, p, cx, 0f, 13f * s, w.primaryColor, inkW);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                c.drawCircle(cx - 3f * s, -3f * s, 4f * s, p);
                break;
            }
            case 14: { // Black Hole Gun
                fillInkRect(c, p, len * 0.08f, -7f * s, len * 0.88f, 7f * s, 4f * s, w.primaryColor, inkW);
                fillInkRect(c, p, len * 0.14f, 5f * s, len * 0.32f, 16f * s, 3f * s, 0xFF1E293B, inkW);
                fillInkCircle(c, p, len * 0.90f, 0f, 9f * s, w.accentColor, inkW);
                p.setStyle(Paint.Style.FILL); p.setColor(INK);
                c.drawCircle(len * 0.90f, 0f, 4.5f * s, p);
                break;
            }
            case 15: { // Chrono Watch
                float cx = len * 0.52f;
                fillInkRect(c, p, cx - 22f * s, -6f * s, cx + 22f * s, 6f * s, 3f * s, 0xFF334155, inkW);
                fillInkCircle(c, p, cx, 0f, 15f * s, w.primaryColor, inkW);
                fillInkCircle(c, p, cx, 0f, 11f * s, 0xFFE0F2FE, inkW * 0.7f);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * s); p.setColor(INK);
                c.drawLine(cx, 0f, cx, -7f * s, p);
                c.drawLine(cx, 0f, cx + 6f * s, 2f * s, p);
                break;
            }
            case 16: { // Magnet Claws
                float cx = len * 0.58f;
                p.setStyle(Paint.Style.STROKE);
                S_RECT.set(cx - 16f * s, -15f * s, cx + 16f * s, 15f * s);
                p.setStrokeWidth(11f * s); p.setColor(INK); c.drawArc(S_RECT, 90f, 180f, false, p);
                p.setStrokeWidth(6.5f * s); p.setColor(w.primaryColor); c.drawArc(S_RECT, 90f, 90f, false, p);
                p.setColor(w.accentColor); c.drawArc(S_RECT, 180f, 90f, false, p);
                fillInkRect(c, p, cx, -18f * s, cx + 12f * s, -11f * s, 2f * s, 0xFFE2E8F0, inkW * 0.8f);
                fillInkRect(c, p, cx, 11f * s, cx + 12f * s, 18f * s, 2f * s, 0xFFE2E8F0, inkW * 0.8f);
                break;
            }
            case 17: { // Uno Reverse Card
                float cx = len * 0.54f;
                fillInkRect(c, p, cx - 13f * s, -19f * s, cx + 13f * s, 19f * s, 4f * s, w.primaryColor, inkW);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                S_RECT.set(cx - 9f * s, -13f * s, cx + 9f * s, 13f * s);
                c.drawOval(S_RECT, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.2f * s); p.setColor(w.accentColor);
                c.drawLine(cx - 5f * s, -5f * s, cx + 5f * s, 5f * s, p);
                c.drawLine(cx + 5f * s, -5f * s, cx - 5f * s, 5f * s, p);
                break;
            }
            case 18: { // Nokia 3310 Brick
                float cx = len * 0.56f;
                fillInkRect(c, p, cx - 12f * s, -20f * s, cx + 12f * s, 20f * s, 6f * s, w.primaryColor, inkW);
                fillInkRect(c, p, cx - 8f * s, -14f * s, cx + 8f * s, -2f * s, 2f * s, w.accentColor, inkW * 0.7f);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFCBD5E1);
                for (int r = 0; r < 3; r++) {
                    for (int col = -1; col <= 1; col++) {
                        c.drawCircle(cx + col * 5f * s, (4f + r * 5f) * s, 1.8f * s, p);
                    }
                }
                break;
            }
            default: { // 19: Banana Cannon
                path.reset();
                path.moveTo(len * 0.12f, -10f * s);
                path.quadTo(len * 0.54f, 6f * s, len * 0.96f, -8f * s);
                path.lineTo(len * 0.92f, 6f * s);
                path.quadTo(len * 0.50f, 18f * s, len * 0.08f, 4f * s);
                path.close();
                fillInkPath(c, p, path, w.primaryColor, inkW);
                fillInkCircle(c, p, len * 0.94f, -1f * s, 5.5f * s, w.accentColor, inkW * 0.8f);
                break;
            }
        }
    }

    private static void fillInkPath(Canvas c, Paint p, Path path, int col, float inkW) {
        p.setStyle(Paint.Style.FILL); p.setColor(col); c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(INK); c.drawPath(path, p);
    }

    private static void fillInkRect(Canvas c, Paint p, float l, float t, float r, float b, float rad, int col, float inkW) {
        S_RECT.set(l, t, r, b);
        p.setStyle(Paint.Style.FILL); p.setColor(col); c.drawRoundRect(S_RECT, rad, rad, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(INK); c.drawRoundRect(S_RECT, rad, rad, p);
    }

    private static void fillInkCircle(Canvas c, Paint p, float cx, float cy, float r, int col, float inkW) {
        p.setStyle(Paint.Style.FILL); p.setColor(col); c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(inkW); p.setColor(INK); c.drawCircle(cx, cy, r, p);
    }
}
