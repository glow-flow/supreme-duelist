package id.rn11.supremeduelist.content;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * 16 Iconic Procedural Characters with bold #080E18 cartoon ink outlines,
 * flat cel-shaded headgear/hair/masks, and drawHeroCardPortrait for the Hero Picker Drawer.
 */
public final class CharacterDef {
    private static final int INK = 0xFF080E18;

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
        new CharacterDef(15, "Glitch OG",      "Phase Flicker 10%",        0xFF00E5FF, 0xFFFF2E93, false, 0xFFFF2E93),
        // === 20 NEW FAIR HATS / CHARACTERS (ID 16..35) ===
        new CharacterDef(16, "Dracula",        "Bite Heal +4 HP/Hit",      0xFF991B1B, 0xFFFF1744, true,  0xFF450A0A),
        new CharacterDef(17, "Oni Mask",       "Rage +12% DMG <50%HP",     0xFFDC2626, 0xFFFACC15, false, 0xFF991B1B),
        new CharacterDef(18, "Samurai",        "Blade Clash +12% KB",      0xFF334155, 0xFFFACC15, true,  0xFF1E293B),
        new CharacterDef(19, "Plague Doc",     "Crit Venom 1.8s Bleed",    0xFF27272A, 0xFF22C55E, true,  0xFF18181B),
        new CharacterDef(20, "Viking",         "Iron Poise -15% KB",       0xFF64748B, 0xFFFEF3C7, true,  0xFF475569),
        new CharacterDef(21, "Pharaoh",        "Sand Guard -8% DMG",       0xFFFACC15, 0xFF1D4ED8, true,  0xFFB45309),
        new CharacterDef(22, "Kitsune",        "Swift Fox +10% Spd",       0xFFF8FAFC, 0xFFEF4444, true,  0xFFFCA5A5),
        new CharacterDef(23, "Pirate Capt",    "Broadside +10% Skill",     0xFF1E293B, 0xFFFACC15, true,  0xFF0F172A),
        new CharacterDef(24, "Wizard",         "Arcane CD -10%",           0xFF4338CA, 0xFFFACC15, true,  0xFF312E81),
        new CharacterDef(25, "Robo Visor",     "Shield Regen +25%",        0xFF475569, 0xFF22C55E, false, 0xFF334155),
        new CharacterDef(26, "Angel Halo",     "Feather Fall -10% G",      0xFFF8FAFC, 0xFFFACC15, true,  0xFFE0F2FE),
        new CharacterDef(27, "Demon Horns",    "Hellfire +10% Crit",       0xFF991B1B, 0xFFF97316, true,  0xFF450A0A),
        new CharacterDef(28, "Cowboy",         "Quick Draw +6% DMG",       0xFF92400E, 0xFFFACC15, true,  0xFF78350F),
        new CharacterDef(29, "Knight",         "Steel Guard +10 MaxHP",    0xFFCBD5E1, 0xFF3B82F6, true,  0xFF1D4ED8),
        new CharacterDef(30, "Frog Hood",      "Frog Leap +10% Jump",      0xFF22C55E, 0xFFFFFFFF, false, 0xFF16A34A),
        new CharacterDef(31, "Cat Ears",       "9-Lives Graze 8%",         0xFF334155, 0xFFF472B6, false, 0xFFEC4899),
        new CharacterDef(32, "Slime Crown",    "Gel Bounce +15% Recov",    0xFF38BDF8, 0xFFFACC15, false, 0xFF0284C7),
        new CharacterDef(33, "Frost Crown",    "Crit Chill 0.5s",          0xFF7DD3FC, 0xFFE0F2FE, true,  0xFF0369A1),
        new CharacterDef(34, "Sun Mask",       "Solar Regen +1.5/s",       0xFFF59E0B, 0xFFEF4444, true,  0xFFB45309),
        new CharacterDef(35, "Jester",         "Trickster +6% Spd/CD",     0xFF7C3AED, 0xFFFACC15, false, 0xFFEF4444)
    };

    public static CharacterDef get(int id) {
        if (id < 0 || id >= ALL.length) return ALL[0];
        return ALL[id];
    }

    /** Crisp 2D cartoon bust portrait for the 3-column Hero Picker Drawer. */
    public static void drawHeroCardPortrait(Canvas c, Paint p, Path path, int charId,
                                            float cx, float cy, float size, float timeSec) {
        CharacterDef def = get(charId);
        float headR = size * 0.28f;
        float hy = cy - size * 0.06f;
        float sw = Math.max(2.2f, headR * 0.16f);

        // Cape hint
        if (def.hasCape) {
            path.reset();
            path.moveTo(cx - headR * 0.8f, hy + headR * 0.8f);
            path.lineTo(cx - headR * 1.45f, cy + size * 0.44f);
            path.lineTo(cx + headR * 1.45f, cy + size * 0.44f);
            path.lineTo(cx + headR * 0.8f, hy + headR * 0.8f);
            path.close();
            fillInkPath(c, p, path, def.capeColor, sw);
        }

        // Stickman shoulders
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(headR * 0.82f + sw * 2f);
        p.setColor(INK);
        c.drawLine(cx, hy + headR * 0.85f, cx, cy + size * 0.42f, p);
        c.drawLine(cx - headR * 0.95f, cy + size * 0.42f, cx, hy + headR * 1.05f, p);
        c.drawLine(cx + headR * 0.95f, cy + size * 0.42f, cx, hy + headR * 1.05f, p);

        p.setStrokeWidth(headR * 0.82f);
        p.setColor(def.defaultColor);
        c.drawLine(cx, hy + headR * 0.85f, cx, cy + size * 0.42f, p);
        c.drawLine(cx - headR * 0.95f, cy + size * 0.42f, cx, hy + headR * 1.05f, p);
        c.drawLine(cx + headR * 0.95f, cy + size * 0.42f, cx, hy + headR * 1.05f, p);

        drawHead(c, p, path, charId, cx, hy, headR, 1f, 0.5f, timeSec, def.defaultColor);
    }

    /** Draws bold black-outlined cel-shaded head/hair/helmet/mask for all 16 heroes. */
    public static void drawHead(Canvas c, Paint p, Path path, int headId,
                                float hx, float hy, float r, float facing,
                                float hpRatio, float timeSec, int baseColor) {
        float dir = (facing < 0f) ? -1f : 1f;
        float sw = Math.max(2.0f, r * 0.16f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);

        int skinFill = baseColor;
        if (headId == 1) skinFill = 0xFFFFDFC0;      // Saitama
        else if (headId == 10) skinFill = 0xFFF1F5F9; // Skeleton King
        else if (headId == 12) skinFill = 0xFFF8FAFC; // Void Knight
        else if (headId == 13) skinFill = 0xFFD49B38; // Spartan bronze helmet!

        c.save();
        c.translate(hx, hy);
        c.scale(dir, 1f);

        // Glitch OG RGB ghost offset
        if (headId == 15) {
            float off = (float) Math.sin(timeSec * 30f) * r * 0.14f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x99FF2E93); c.drawCircle(-off, 0f, r, p);
            p.setColor(0x9900E5FF); c.drawCircle(off, 0f, r, p);
        }

        // Base outlined head sphere
        p.setStyle(Paint.Style.FILL);
        p.setColor(skinFill);
        c.drawCircle(0f, 0f, r, p);
        // Subtle top-right cel highlight
        p.setColor(0x28FFFFFF);
        c.drawCircle(r * 0.22f, -r * 0.26f, r * 0.42f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(INK);
        c.drawCircle(0f, 0f, r, p);

        switch (headId) {
            case 0: { // Goku (Auto Base -> SSJ Gold -> UI Silver)
                int hairCol = (hpRatio < 0.30f) ? 0xFFE2E8F0 : (hpRatio < 0.65f ? 0xFFFACC15 : 0xFF0F172A);
                if (hpRatio < 0.65f) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw * 0.8f);
                    p.setColor((hairCol & 0x00FFFFFF) | 0x88000000);
                    c.drawCircle(0f, 0f, r * (1.35f + 0.08f * (float) Math.sin(timeSec * 14f)), p);
                }
                path.reset();
                path.moveTo(-r * 0.92f, -r * 0.15f);
                path.lineTo(-r * 1.45f, -r * 0.85f);
                path.lineTo(-r * 0.58f, -r * 0.82f);
                path.lineTo(-r * 0.18f, -r * 1.82f);
                path.lineTo(r * 0.32f, -r * 0.95f);
                path.lineTo(r * 1.32f, -r * 1.25f);
                path.lineTo(r * 0.90f, -r * 0.18f);
                path.close();
                fillInkPath(c, p, path, hairCol, sw);
                break;
            }
            case 1: { // Saitama glossy dome + deadpan eye
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                c.drawOval(r * 0.08f, -r * 0.72f, r * 0.56f, -r * 0.40f, p);
                p.setColor(INK);
                c.drawCircle(r * 0.38f, -r * 0.04f, r * 0.14f, p);
                break;
            }
            case 2: { // Gojo white spikes + blindfold + glowing cyan Six Eyes
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF0F172A);
                c.drawRect(-r * 1.02f, -r * 0.36f, r * 1.02f, r * 0.18f, p);
                p.setColor(0xFF00E5FF);
                c.drawCircle(r * 0.40f, -r * 0.08f, r * 0.22f, p);
                path.reset();
                path.moveTo(-r, -r * 0.22f);
                path.lineTo(-r * 1.15f, -r * 1.32f);
                path.lineTo(-r * 0.32f, -r * 0.98f);
                path.lineTo(r * 0.12f, -r * 1.64f);
                path.lineTo(r * 0.58f, -r * 0.98f);
                path.lineTo(r * 1.20f, -r * 1.18f);
                path.lineTo(r, -r * 0.22f);
                path.close();
                fillInkPath(c, p, path, 0xFFF8FAFC, sw);
                break;
            }
            case 3: { // Luffy Gear 5 cloud hair
                fillInkCircle(c, p, -r * 0.62f, -r * 0.82f, r * 0.48f, 0xFFFFFFFF, sw);
                fillInkCircle(c, p, r * 0.62f, -r * 0.78f, r * 0.46f, 0xFFFFFFFF, sw);
                fillInkCircle(c, p, 0f, -r * 1.04f, r * 0.56f, 0xFFFFFFFF, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFEF4444);
                c.drawCircle(r * 0.38f, -r * 0.04f, r * 0.18f, p);
                break;
            }
            case 4: { // Naruto Kyuubi fox ears + red eyes
                path.reset();
                path.moveTo(-r * 0.85f, -r * 0.48f); path.lineTo(-r * 1.02f, -r * 1.62f); path.lineTo(-r * 0.15f, -r * 0.85f); path.close();
                fillInkPath(c, p, path, 0xFFFFB703, sw);
                path.reset();
                path.moveTo(r * 0.15f, -r * 0.85f); path.lineTo(r * 1.02f, -r * 1.62f); path.lineTo(r * 0.85f, -r * 0.48f); path.close();
                fillInkPath(c, p, path, 0xFFFFB703, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFDC2626);
                c.drawCircle(r * 0.36f, -r * 0.04f, r * 0.18f, p);
                break;
            }
            case 5: { // Sukuna pink hair + 4 red eyes
                path.reset();
                path.moveTo(-r * 1.05f, -r * 0.10f);
                path.quadTo(0f, -r * 1.65f, r * 1.05f, -r * 0.10f);
                path.close();
                fillInkPath(c, p, path, 0xFFF472B6, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFEF4444);
                c.drawCircle(r * 0.36f, -r * 0.14f, r * 0.15f, p);
                c.drawCircle(r * 0.36f, r * 0.24f, r * 0.12f, p);
                break;
            }
            case 6: { // Vergil slicked-back silver hair
                path.reset();
                path.moveTo(-r * 0.95f, -r * 0.10f);
                path.lineTo(-r * 1.38f, -r * 0.95f);
                path.lineTo(-r * 0.55f, -r * 1.15f);
                path.lineTo(r * 0.05f, -r * 1.35f);
                path.lineTo(r * 0.85f, -r * 0.95f);
                path.lineTo(r * 0.95f, -r * 0.25f);
                path.close();
                fillInkPath(c, p, path, 0xFFE2E8F0, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF38BDF8);
                c.drawCircle(r * 0.42f, -r * 0.04f, r * 0.16f, p);
                break;
            }
            case 7: { // JoJo visor cap + gold emblem
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF1E1B4B);
                c.drawRect(-r * 1.02f, -r * 1.15f, r * 1.02f, -r * 0.35f, p);
                c.drawRect(0f, -r * 0.55f, r * 1.55f, -r * 0.24f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(INK);
                c.drawRect(-r * 1.02f, -r * 1.15f, r * 1.02f, -r * 0.35f, p);
                fillInkCircle(c, p, r * 0.42f, -r * 0.72f, r * 0.18f, 0xFFFACC15, sw * 0.7f);
                break;
            }
            case 8: { // Shadow Ninja red headband + trailing tail
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFEF4444);
                c.drawRect(-r * 1.02f, -r * 0.55f, r * 1.02f, -r * 0.14f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(INK);
                c.drawRect(-r * 1.02f, -r * 0.55f, r * 1.02f, -r * 0.14f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                c.drawCircle(r * 0.40f, 0f, r * 0.16f, p);
                break;
            }
            case 9: { // Cyber Mecha glowing cyan visor
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF00E5FF);
                c.drawRoundRect(-r * 0.28f, -r * 0.32f, r * 1.12f, r * 0.16f, r * 0.16f, r * 0.16f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(INK);
                c.drawRoundRect(-r * 0.28f, -r * 0.32f, r * 1.12f, r * 0.16f, r * 0.16f, r * 0.16f, p);
                break;
            }
            case 10: { // Skeleton King gold crown
                path.reset();
                path.moveTo(-r * 0.82f, -r * 0.72f);
                path.lineTo(-r * 0.85f, -r * 1.58f);
                path.lineTo(-r * 0.30f, -r * 1.10f);
                path.lineTo(0f, -r * 1.68f);
                path.lineTo(r * 0.30f, -r * 1.10f);
                path.lineTo(r * 0.85f, -r * 1.58f);
                path.lineTo(r * 0.82f, -r * 0.72f);
                path.close();
                fillInkPath(c, p, path, 0xFFFACC15, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(INK);
                c.drawCircle(r * 0.36f, -r * 0.04f, r * 0.24f, p);
                break;
            }
            case 11: { // Astronaut reflective gold visor
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFF59E0B);
                c.drawOval(-r * 0.18f, -r * 0.56f, r * 0.96f, r * 0.44f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(INK);
                c.drawOval(-r * 0.18f, -r * 0.56f, r * 0.96f, r * 0.44f, p);
                p.setStyle(Paint.Style.FILL); p.setColor(0x88FFFFFF);
                c.drawOval(r * 0.12f, -r * 0.40f, r * 0.62f, -r * 0.12f, p);
                break;
            }
            case 12: { // Void Knight curved horns
                path.reset();
                path.moveTo(-r * 0.50f, -r * 0.70f); path.lineTo(-r * 0.90f, -r * 1.72f); path.lineTo(-r * 0.12f, -r * 0.90f); path.close();
                fillInkPath(c, p, path, 0xFFFFFFFF, sw);
                path.reset();
                path.moveTo(r * 0.50f, -r * 0.70f); path.lineTo(r * 0.90f, -r * 1.72f); path.lineTo(r * 0.12f, -r * 0.90f); path.close();
                fillInkPath(c, p, path, 0xFFFFFFFF, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(INK);
                c.drawCircle(r * 0.36f, 0f, r * 0.24f, p);
                break;
            }
            case 13: { // Spartan bronze helmet + iconic flowing crimson crest plume (Screenshot #4!)
                path.reset();
                path.moveTo(-r * 0.45f, -r * 0.92f);
                path.quadTo(r * 0.20f, -r * 1.95f, r * 1.25f, -r * 1.25f);
                path.quadTo(r * 1.45f, -r * 0.30f, r * 1.15f, r * 0.45f);
                path.quadTo(r * 0.90f, -r * 0.35f, r * 0.68f, -r * 0.85f);
                path.close();
                fillInkPath(c, p, path, 0xFFDC2626, sw);
                // Dark T-visor slit
                p.setStyle(Paint.Style.FILL); p.setColor(INK);
                c.drawRect(r * 0.12f, -r * 0.24f, r * 0.92f, r * 0.08f, p);
                c.drawRect(r * 0.46f, -r * 0.24f, r * 0.72f, r * 0.72f, p);
                break;
            }
            case 14: { // Demon Hunter spiky burgundy hair + checkered ear ornament
                path.reset();
                path.moveTo(-r * 0.95f, -r * 0.10f);
                path.lineTo(-r * 1.25f, -r * 0.85f);
                path.lineTo(-r * 0.45f, -r * 1.45f);
                path.lineTo(r * 0.25f, -r * 1.15f);
                path.lineTo(r * 0.95f, -r * 1.25f);
                path.lineTo(r * 0.92f, -r * 0.22f);
                path.close();
                fillInkPath(c, p, path, 0xFF7F1D1D, sw);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF10B981);
                c.drawRect(-r * 0.45f, r * 0.30f, -r * 0.12f, r * 0.95f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw * 0.7f); p.setColor(INK);
                c.drawRect(-r * 0.45f, r * 0.30f, -r * 0.12f, r * 0.95f, p);
                break;
            }
            default: { // Glitch OG expressive eye
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                c.drawCircle(r * 0.38f, -r * 0.08f, r * 0.20f, p);
                break;
            }
        }
        c.restore();
    }

    private static void fillInkPath(Canvas c, Paint p, Path path, int col, float sw) {
        p.setStyle(Paint.Style.FILL); p.setColor(col); c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(INK); c.drawPath(path, p);
    }

    private static void fillInkCircle(Canvas c, Paint p, float cx, float cy, float r, int col, float sw) {
        p.setStyle(Paint.Style.FILL); p.setColor(col); c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(INK); c.drawCircle(cx, cy, r, p);
    }
}
