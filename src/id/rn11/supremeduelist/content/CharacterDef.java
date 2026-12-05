package id.rn11.supremeduelist.content;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * 16 Iconic Procedural Characters (0 KB PNGs) with 3-Part Mix & Match (Head, Body, Cape)
 * and optional balanced passives (toggled via Settings.charPassives).
 */
public final class CharacterDef {
    public final int id;
    public final String name;
    public final String passiveDesc;
    public final int defaultColor;
    public final int accentColor;
    public final boolean hasCape;
    public final int capeColor;

    public CharacterDef(int id, String name, String passiveDesc,
                        int defaultColor, int accentColor, boolean hasCape, int capeColor) {
        this.id = id;
        this.name = name;
        this.passiveDesc = passiveDesc;
        this.defaultColor = defaultColor;
        this.accentColor = accentColor;
        this.hasCape = hasCape;
        this.capeColor = capeColor;
    }

    public static final CharacterDef[] ALL = {
        new CharacterDef(0,  "Goku",           "Auto SSJ/UI + Dash 15%",   0xFFFF7A00, 0xFFFACC15, false, 0xFF38BDF8),
        new CharacterDef(1,  "Saitama",        "Serious KB +18%",          0xFFFACC15, 0xFFEF4444, true,  0xFFF8FAFC),
        new CharacterDef(2,  "Gojo Satoru",    "Mini-Infinity 7s",         0xFF1E293B, 0xFF00E5FF, false, 0xFF00E5FF),
        new CharacterDef(3,  "Luffy Gear 5",   "Rubber Bounce +20%",       0xFFF8FAFC, 0xFFE2E8F0, true,  0xFFE0F2FE),
        new CharacterDef(4,  "Naruto Kyuubi",  "Chakra Regen +2%",         0xFFFF9800, 0xFFFDE047, true,  0xFFFFB703),
        new CharacterDef(5,  "Sukuna",         "Cleave Bleed +5%",         0xFFF472B6, 0xFFEF4444, false, 0xFF991B1B),
        new CharacterDef(6,  "Vergil",         "Quick Sheathe +15%",       0xFF3B82F6, 0xFFCBD5E1, true,  0xFF1D4ED8),
        new CharacterDef(7,  "JoJo",           "Menacing Poise +20%",      0xFF8B5CF6, 0xFFFACC15, true,  0xFF6D28D9),
        new CharacterDef(8,  "Shadow Ninja",   "Shadow Air-Jump +12%",     0xFF334155, 0xFFEF4444, true,  0xFFEF4444),
        new CharacterDef(9,  "Cyber Mecha",    "Nano Armor -10%",          0xFF06B6D4, 0xFF22D3EE, false, 0xFF0891B2),
        new CharacterDef(10, "Skeleton King",  "Undying 1HP 1.2s",         0xFFE2E8F0, 0xFFFACC15, true,  0xFF7C3AED),
        new CharacterDef(11, "Astronaut",      "Low Gravity -12%",         0xFFF1F5F9, 0xFFF59E0B, false, 0xFF94A3B8),
        new CharacterDef(12, "Void Knight",    "Soul Parry +4% HP",        0xFF6366F1, 0xFFFFFFFF, true,  0xFF312E81),
        new CharacterDef(13, "Spartan",        "Blood Fury +18% LowHP",    0xFFDC2626, 0xFFF59E0B, true,  0xFFB91C1C),
        new CharacterDef(14, "Demon Hunter",   "Breathing CD -12%",        0xFF10B981, 0xFF111827, true,  0xFF059669),
        new CharacterDef(15, "Glitch OG",      "Phase Flicker 10%",        0xFF00E5FF, 0xFFFF2E93, false, 0xFFFF2E93)
    };

    public static CharacterDef get(int id) {
        if (id < 0 || id >= ALL.length) return ALL[0];
        return ALL[id];
    }

    /**
     * Draws procedural Head + Hair/Mask/Helmet/Eyes for a given headId (supports Mix & Match).
     */
    public static void drawHead(Canvas c, Paint p, Path path, int headId,
                                float hx, float hy, float r, float facing,
                                float hpRatio, float timeSec, int baseColor) {
        int skinFill = baseColor;
        if (headId == 1) skinFill = 0xFFFFE0B2; // Saitama bald
        else if (headId == 10) skinFill = 0xFFF1F5F9; // Skeleton
        else if (headId == 12) skinFill = 0xFFF8FAFC; // Void mask

        // Glitch OG RGB ghost offset
        if (headId == 15) {
            float off = (float) Math.sin(timeSec * 30f) * 3.5f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x88FF2E93);
            c.drawCircle(hx - off, hy, r, p);
            p.setColor(0x8800E5FF);
            c.drawCircle(hx + off, hy, r, p);
        }

        // Base head circle
        p.setStyle(Paint.Style.FILL);
        p.setColor(skinFill);
        c.drawCircle(hx, hy, r, p);

        // Character-specific head silhouette
        switch (headId) {
            case 0: { // Goku: Auto-transform Base (>65%) -> SSJ Gold (30-65%) -> UI Silver (<30%)
                int hairCol = (hpRatio < 0.30f) ? 0xFFE2E8F0 : (hpRatio < 0.65f ? 0xFFFACC15 : 0xFF0F172A);
                if (hpRatio < 0.65f) {
                    // Super Saiyan / UI Aura glow
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(3f);
                    p.setColor((hairCol & 0x00FFFFFF) | 0x88000000);
                    c.drawCircle(hx, hy, r * (1.35f + 0.1f * (float) Math.sin(timeSec * 16f)), p);
                }
                p.setStyle(Paint.Style.FILL);
                p.setColor(hairCol);
                path.reset();
                path.moveTo(hx - r * 0.9f, hy - r * 0.2f);
                path.lineTo(hx - r * 1.45f, hy - r * 0.9f);
                path.lineTo(hx - r * 0.55f, hy - r * 0.85f);
                path.lineTo(hx - r * 0.2f, hy - r * 1.85f);
                path.lineTo(hx + r * 0.3f, hy - r * 0.95f);
                path.lineTo(hx + r * 1.35f, hy - r * 1.25f);
                path.lineTo(hx + r * 0.9f, hy - r * 0.2f);
                path.close();
                c.drawPath(path, p);
                break;
            }
            case 1: { // Saitama shiny bald specular + blank eyes
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.6f);
                p.setColor(0xFFFFFFFF);
                c.drawArc(hx - r * 0.65f, hy - r * 0.7f, hx + r * 0.65f, hy + r * 0.4f, -135f, 55f, false, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF0F172A);
                c.drawCircle(hx + facing * r * 0.35f, hy - r * 0.05f, r * 0.14f, p);
                break;
            }
            case 2: { // Gojo white spikes + blindfold + glowing cyan eye
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFF8FAFC);
                path.reset();
                path.moveTo(hx - r, hy - r * 0.2f);
                path.lineTo(hx - r * 1.1f, hy - r * 1.35f);
                path.lineTo(hx - r * 0.3f, hy - r * 1.0f);
                path.lineTo(hx + r * 0.1f, hy - r * 1.65f);
                path.lineTo(hx + r * 0.55f, hy - r * 1.0f);
                path.lineTo(hx + r * 1.2f, hy - r * 1.2f);
                path.lineTo(hx + r, hy - r * 0.2f);
                path.close();
                c.drawPath(path, p);
                // Blindfold
                p.setColor(0xFF0F172A);
                c.drawRect(hx - r * 1.02f, hy - r * 0.35f, hx + r * 1.02f, hy + r * 0.15f, p);
                // Neon Six Eyes glint
                p.setColor(0xFF00E5FF);
                c.drawCircle(hx + facing * r * 0.38f, hy - r * 0.1f, r * 0.22f, p);
                break;
            }
            case 3: { // Luffy Gear 5 cloud hair
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(hx - r * 0.6f, hy - r * 0.85f, r * 0.5f, p);
                c.drawCircle(hx, hy - r * 1.05f, r * 0.58f, p);
                c.drawCircle(hx + r * 0.65f, hy - r * 0.8f, r * 0.48f, p);
                p.setColor(0xFFEF4444);
                c.drawCircle(hx + facing * r * 0.35f, hy - r * 0.05f, r * 0.18f, p);
                break;
            }
            case 4: { // Naruto Kyuubi fox ears + glowing eyes
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFB703);
                path.reset();
                path.moveTo(hx - r * 0.85f, hy - r * 0.5f);
                path.lineTo(hx - r * 1.0f, hy - r * 1.6f);
                path.lineTo(hx - r * 0.15f, hy - r * 0.85f);
                path.moveTo(hx + r * 0.15f, hy - r * 0.85f);
                path.lineTo(hx + r * 1.0f, hy - r * 1.6f);
                path.lineTo(hx + r * 0.85f, hy - r * 0.5f);
                c.drawPath(path, p);
                p.setColor(0xFFDC2626);
                c.drawCircle(hx + facing * r * 0.35f, hy - r * 0.05f, r * 0.18f, p);
                break;
            }
            case 5: { // Sukuna pink hair + 4 red eyes
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFF472B6);
                c.drawArc(hx - r * 1.15f, hy - r * 1.35f, hx + r * 1.15f, hy + r * 0.2f, 180f, 180f, true, p);
                p.setColor(0xFFEF4444);
                c.drawCircle(hx + facing * r * 0.35f, hy - r * 0.12f, r * 0.15f, p);
                c.drawCircle(hx + facing * r * 0.35f, hy + r * 0.25f, r * 0.12f, p);
                break;
            }
            case 7: { // JoJo visor cap
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF1E1B4B);
                c.drawRect(hx - r * 1.0f, hy - r * 1.15f, hx + r * 1.0f, hy - r * 0.35f, p);
                c.drawRect(hx, hy - r * 0.55f, hx + facing * r * 1.55f, hy - r * 0.25f, p);
                p.setColor(0xFFFACC15);
                c.drawCircle(hx + facing * r * 0.4f, hy - r * 0.72f, r * 0.18f, p);
                break;
            }
            case 8: { // Shadow Ninja red headband
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFEF4444);
                c.drawRect(hx - r * 1.02f, hy - r * 0.55f, hx + r * 1.02f, hy - r * 0.15f, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(hx + facing * r * 0.4f, hy - r * 0.02f, r * 0.16f, p);
                break;
            }
            case 9: { // Cyber Mecha cyan visor
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF00E5FF);
                c.drawRect(hx - r * 0.3f, hy - r * 0.3f, hx + facing * r * 1.1f, hy + r * 0.15f, p);
                break;
            }
            case 10: { // Skeleton King crown
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFACC15);
                path.reset();
                path.moveTo(hx - r * 0.8f, hy - r * 0.75f);
                path.lineTo(hx - r * 0.8f, hy - r * 1.55f);
                path.lineTo(hx - r * 0.3f, hy - r * 1.1f);
                path.lineTo(hx, hy - r * 1.65f);
                path.lineTo(hx + r * 0.3f, hy - r * 1.1f);
                path.lineTo(hx + r * 0.8f, hy - r * 1.55f);
                path.lineTo(hx + r * 0.8f, hy - r * 0.75f);
                path.close();
                c.drawPath(path, p);
                p.setColor(0xFF0F172A);
                c.drawCircle(hx + facing * r * 0.35f, hy - r * 0.05f, r * 0.24f, p);
                break;
            }
            case 11: { // Astronaut gold visor
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFF59E0B);
                c.drawOval(hx - r * 0.2f + facing * r * 0.25f, hy - r * 0.55f,
                           hx + r * 0.85f + facing * r * 0.15f, hy + r * 0.45f, p);
                break;
            }
            case 12: { // Void Knight horns
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(4f);
                p.setColor(0xFFFFFFFF);
                c.drawLine(hx - r * 0.5f, hy - r * 0.7f, hx - r * 0.8f, hy - r * 1.7f, p);
                c.drawLine(hx + r * 0.5f, hy - r * 0.7f, hx + r * 0.8f, hy - r * 1.7f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF0F172A);
                c.drawCircle(hx + facing * r * 0.35f, hy, r * 0.24f, p);
                break;
            }
            case 13: { // Spartan red eye stripe
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3.5f);
                p.setColor(0xFFEF4444);
                c.drawLine(hx + facing * r * 0.2f, hy - r * 0.85f, hx + facing * r * 0.45f, hy + r * 0.7f, p);
                break;
            }
            default: { // Clean expressive eye glint
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(hx + facing * r * 0.35f, hy - r * 0.1f, r * 0.2f, p);
                break;
            }
        }
    }
}
