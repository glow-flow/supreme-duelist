package id.rn11.supremeduelist.content;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * 20 Unique Weapons (10 Classic/Melee + 10 Anime, Sci-Fi & Meme Chaos).
 * Every weapon features Supreme Duelist-style Multi-Color Ability Rotation
 * (RED = Burst/Damage, PURPLE = Dash/Teleport/Pull, GREEN = Shield/Control/Recovery, BLUE = Zone/Freeze).
 */
public final class WeaponDef {
    public static final int AB_RED = 0xFFFF3B5C;
    public static final int AB_PURPLE = 0xFFBB44FF;
    public static final int AB_GREEN = 0xFF00E676;
    public static final int AB_BLUE = 0xFF00D4FF;

    public static final int CAT_MELEE = 0;
    public static final int CAT_ANIME = 1;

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
    public final int[] abilityColors; // Multi-color rotation like classic Supreme!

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
        // === 10 CLASSIC & MELEE ===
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

        // === 10 ANIME, SCI-FI & MEME CHAOS ===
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
            16f, 84f, 540f, 3.8f, 0xFFFACC15, 0xFFA16207, new int[]{AB_GREEN, AB_RED})
    };

    public static WeaponDef get(int id) {
        if (id < 0 || id >= ALL.length) return ALL[0];
        return ALL[id];
    }

    public static void drawWeapon(Canvas c, Paint p, WeaponDef w,
                                  float hx, float hy, float tx, float ty,
                                  float scale, boolean skillReady, int abColor) {
        float dx = tx - hx;
        float dy = ty - hy;
        float len = (float) Math.hypot(dx, dy);
        if (len < 1f) { dx = 1f; dy = 0f; len = 1f; }
        float nx = dx / len;
        float ny = dy / len;
        float px = -ny;
        float py = nx;

        if (skillReady) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(11f * scale);
            p.setColor((abColor & 0x00FFFFFF) | 0x55000000);
            c.drawLine(hx, hy, tx, ty, p);
        }

        p.setStrokeCap(Paint.Cap.ROUND);
        switch (w.id) {
            case 0: // Dual Katana
            case 13: { // Domain Katana
                p.setStyle(Paint.Style.STROKE);
                p.setColor(w.accentColor);
                p.setStrokeWidth(6.5f * scale);
                c.drawLine(hx, hy, tx, ty, p);
                p.setColor(w.primaryColor);
                p.setStrokeWidth(3.5f * scale);
                c.drawLine(hx + nx * 12f * scale, hy + ny * 12f * scale, tx, ty, p);
                // Guard
                p.setColor(0xFFFACC15);
                p.setStrokeWidth(4f * scale);
                float gx = hx + nx * 12f * scale, gy = hy + ny * 12f * scale;
                c.drawLine(gx - px * 9f * scale, gy - py * 9f * scale,
                           gx + px * 9f * scale, gy + py * 9f * scale, p);
                break;
            }
            case 1: // Gravity Hammer
            case 18: { // Nokia 3310 Hammer
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFF94A3B8);
                p.setStrokeWidth(5f * scale);
                c.drawLine(hx, hy, tx - nx * 12f * scale, ty - ny * 12f * scale, p);
                // Heavy head
                float bx = tx - nx * 10f * scale, by = ty - ny * 10f * scale;
                p.setColor(w.primaryColor);
                p.setStrokeWidth(22f * scale);
                c.drawLine(bx - px * 16f * scale, by - py * 16f * scale,
                           bx + px * 16f * scale, by + py * 16f * scale, p);
                p.setColor(w.accentColor);
                p.setStrokeWidth(8f * scale);
                c.drawLine(bx - px * 10f * scale, by - py * 10f * scale,
                           bx + px * 10f * scale, by + py * 10f * scale, p);
                break;
            }
            case 2: { // Chain Scythe
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFF64748B);
                p.setStrokeWidth(4.5f * scale);
                c.drawLine(hx, hy, tx, ty, p);
                p.setColor(w.accentColor);
                p.setStrokeWidth(7f * scale);
                c.drawLine(tx, ty, tx + px * 30f * scale - nx * 18f * scale,
                           ty + py * 30f * scale - ny * 18f * scale, p);
                break;
            }
            case 4: { // Power Pole (Nyoibo)
                p.setStyle(Paint.Style.STROKE);
                p.setColor(w.primaryColor);
                p.setStrokeWidth(7.5f * scale);
                c.drawLine(hx - nx * 24f * scale, hy - ny * 24f * scale, tx, ty, p);
                p.setColor(w.accentColor);
                p.setStrokeWidth(8f * scale);
                c.drawPoint(tx, ty, p);
                c.drawPoint(hx - nx * 24f * scale, hy - ny * 24f * scale, p);
                break;
            }
            case 5: { // Twin Lightsaber
                float mx = hx + nx * 18f * scale, my = hy + ny * 18f * scale;
                p.setStyle(Paint.Style.STROKE);
                p.setColor(w.primaryColor);
                p.setStrokeWidth(7f * scale);
                c.drawLine(mx, my, tx, ty, p);
                p.setColor(w.accentColor);
                c.drawLine(hx, hy, hx - nx * 42f * scale, hy - ny * 42f * scale, p);
                p.setColor(0xFFFFFFFF);
                p.setStrokeWidth(2.5f * scale);
                c.drawLine(mx, my, tx, ty, p);
                p.setColor(0xFF64748B);
                p.setStrokeWidth(7f * scale);
                c.drawLine(hx, hy, mx, my, p);
                break;
            }
            case 7: { // Yo-Yo Sawblade
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFF94A3B8);
                p.setStrokeWidth(2.5f * scale);
                c.drawLine(hx, hy, tx, ty, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(w.primaryColor);
                c.drawCircle(tx, ty, 15f * scale, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(w.accentColor);
                p.setStrokeWidth(3.5f * scale);
                c.drawCircle(tx, ty, 15f * scale, p);
                break;
            }
            case 10: // Serious Punch Gloves
            case 11: { // Kame Gauntlets
                p.setStyle(Paint.Style.FILL);
                p.setColor(w.primaryColor);
                c.drawCircle(hx + nx * 14f * scale, hy + ny * 14f * scale, 14f * scale, p);
                p.setColor(w.accentColor);
                c.drawCircle(tx - nx * 6f * scale, ty - ny * 6f * scale, 10f * scale, p);
                break;
            }
            case 12: { // Hollow Void Orb
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF38BDF8);
                c.drawCircle(tx + px * 11f * scale, ty + py * 11f * scale, 9f * scale, p);
                p.setColor(0xFFFF3B5C);
                c.drawCircle(tx - px * 11f * scale, ty - py * 11f * scale, 9f * scale, p);
                p.setColor(w.primaryColor);
                c.drawCircle(tx, ty, 12f * scale, p);
                break;
            }
            case 17: { // Uno Reverse Shield
                p.setStyle(Paint.Style.STROKE);
                p.setColor(w.primaryColor);
                p.setStrokeWidth(14f * scale);
                c.drawLine(tx - px * 18f * scale, ty - py * 18f * scale,
                           tx + px * 18f * scale, ty + py * 18f * scale, p);
                p.setColor(w.accentColor);
                p.setStrokeWidth(4f * scale);
                c.drawLine(tx - px * 12f * scale, ty - py * 12f * scale,
                           tx + px * 12f * scale, ty + py * 12f * scale, p);
                break;
            }
            default: { // Generic stylized blade/gun/lance/whip
                p.setStyle(Paint.Style.STROKE);
                p.setColor(w.primaryColor);
                p.setStrokeWidth(7f * scale);
                c.drawLine(hx, hy, tx, ty, p);
                p.setColor(w.accentColor);
                p.setStrokeWidth(3.5f * scale);
                c.drawLine(hx + nx * len * 0.35f, hy + ny * len * 0.35f, tx, ty, p);
                break;
            }
        }
    }
}
