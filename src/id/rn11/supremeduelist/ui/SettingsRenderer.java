package id.rn11.supremeduelist.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Locale;

import id.rn11.supremeduelist.core.Settings;

/**
 * 10x Polished Game Settings Screen:
 * - Clean vertical spacing (zero overlap with Default Settings button)
 * - Auto-scaled titles preventing slider/switch collision
 * - Dedicated 3-state Gravity cycle indicator (Normal / Low-G / Zero-G)
 * - Active slider highlight + 1.0x default tick notch
 */
public final class SettingsRenderer {

    public static final int ID_BACK = 112;
    public static final int ID_DEFAULT_SETTINGS = 123;
    public static final int ID_SET_TOGGLE = 200; // 200..210
    public static final int ID_SET_SLIDER = 220; // 220..222

    private static final Typeface TF_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    private static final String[] LEFT_NAMES = {
        "Energy Shield", "Instant K.O", "Hero Passives", "Health Number", "One-Hit KO", "Sound FX"
    };

    private SettingsRenderer() {}

    /** Writes horizontal slider track bounds into out[0]=slL, out[1]=slR (zero allocation). */
    public static void getSliderTrackBounds(int w, int h, float[] out) {
        float cardW = w * 0.39f;
        float rx = w * 0.555f;
        out[0] = rx + cardW * 0.48f;
        out[1] = rx + cardW - 22f;
    }

    public static void drawSettings(Canvas c, Paint p, Path path, RectF tmp,
                                    int w, int h, Settings settings,
                                    UiPrimitives.BtnSink sink, int pressedBtnId) {
        UiPrimitives.drawSteelBackground(c, p, w, h, true);

        // Compact Dark Navy Header Bar
        float hdrH = h * 0.122f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0B284C);
        c.drawRect(0f, 0f, w, hdrH, p);
        p.setColor(UiTheme.HEADER_TRIM_CYAN);
        c.drawRect(0f, hdrH - 2f, w, hdrH, p);
        p.setColor(0x44000000);
        c.drawRect(0f, hdrH, w, hdrH + 5f, p);

        // Top-left Purple-Slate Beveled Back Tab
        float backW = w * 0.082f;
        sink.add(ID_BACK, 0f, 0f, backW, hdrH);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, 4f, 4f, backW, hdrH - 4f,
            "", UiTheme.BTN_PURPLE_TOP, UiTheme.BTN_PURPLE_HI, UiTheme.BTN_PURPLE_DARK,
            0xFFFFFFFF, h * 0.042f, pressedBtnId == ID_BACK ? 0.92f : 1f);
        float triCx = backW * 0.50f, triCy = hdrH * 0.48f, ts = hdrH * 0.24f;
        path.reset();
        path.moveTo(triCx - ts * 0.65f, triCy);
        path.lineTo(triCx + ts * 0.55f, triCy - ts * 0.80f);
        path.lineTo(triCx + ts * 0.55f, triCy + ts * 0.80f);
        path.close();
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        c.drawPath(path, p);

        UiPrimitives.drawOutlinedText(c, p, "GAME SETTINGS", w * 0.5f, hdrH * 0.68f,
            h * 0.048f, 0xFFFFFFFF, UiTheme.INK_DARK, 5f, Paint.Align.CENTER);

        // Section micro-headers
        float cardW = w * 0.39f;
        float cardH = h * 0.084f;
        float gapY = h * 0.013f;
        float lx = w * 0.055f;
        float rx = w * 0.555f;
        float sy = h * 0.162f;

        UiPrimitives.drawOutlinedText(c, p, "COMBAT & CONTROLS", lx + 6f, h * 0.149f,
            h * 0.020f, 0xFF93C5FD, UiTheme.INK_DARK, 2.5f, Paint.Align.LEFT);
        UiPrimitives.drawOutlinedText(c, p, "PHYSICS & MATCH", rx + 6f, h * 0.149f,
            h * 0.020f, 0xFF93C5FD, UiTheme.INK_DARK, 2.5f, Paint.Align.LEFT);

        S_LEFT_VALS[0] = settings.energyShield;
        S_LEFT_VALS[1] = settings.instantKo;
        S_LEFT_VALS[2] = settings.charPassives;
        S_LEFT_VALS[3] = settings.showHealthNum;
        S_LEFT_VALS[4] = settings.oneHitKo;
        S_LEFT_VALS[5] = settings.sfxEnabled;
        if (settings.damageMul != sLastDmg) { sLastDmg = settings.damageMul; sDmgStr = String.format(Locale.US, "x%.1f", sLastDmg); }
        if (settings.jumpMul != sLastJmp) { sLastJmp = settings.jumpMul; sJmpStr = Math.round(sLastJmp * 100f) + "%"; }
        if (settings.skillSpeedMul != sLastSpd) { sLastSpd = settings.skillSpeedMul; sSpdStr = String.format(Locale.US, "x%.1f", sLastSpd); }
        for (int i = 0; i < LEFT_NAMES.length; i++) {
            float t = sy + i * (cardH + gapY);
            drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + i, lx, t, lx + cardW, t + cardH,
                LEFT_NAMES[i], S_LEFT_VALS[i], i, sink, pressedBtnId == ID_SET_TOGGLE + i);
        }
        float jt = sy + 6 * (cardH + gapY);
        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 9, lx, jt, lx + cardW, jt + cardH,
            "Joystick Mode", settings.dynamicJoystick, "DYNAMIC", "FIXED", 12, sink, pressedBtnId == ID_SET_TOGGLE + 9);

        // Right Column: 3 Sliders + 3-state Gravity Cycle + 3 Toggles
        drawSliderCard(c, p, path, tmp, ID_SET_SLIDER + 0, rx, sy + 0 * (cardH + gapY), rx + cardW, sy + 0 * (cardH + gapY) + cardH,
            "Damage", sDmgStr, (settings.damageMul - 0.5f) / 1.5f, 0.333f,
            6, sink, pressedBtnId == ID_SET_SLIDER + 0);

        drawSliderCard(c, p, path, tmp, ID_SET_SLIDER + 1, rx, sy + 1 * (cardH + gapY), rx + cardW, sy + 1 * (cardH + gapY) + cardH,
            "Jump Height", sJmpStr, (settings.jumpMul - 0.7f) / 0.9f, 0.333f,
            7, sink, pressedBtnId == ID_SET_SLIDER + 1);

        drawSliderCard(c, p, path, tmp, ID_SET_SLIDER + 2, rx, sy + 2 * (cardH + gapY), rx + cardW, sy + 2 * (cardH + gapY) + cardH,
            "Skill Speed", sSpdStr, (settings.skillSpeedMul - 0.5f) / 1.5f, 0.333f,
            8, sink, pressedBtnId == ID_SET_SLIDER + 2);

        drawCycleCard(c, p, path, tmp, ID_SET_TOGGLE + 6, rx, sy + 3 * (cardH + gapY), rx + cardW, sy + 3 * (cardH + gapY) + cardH,
            "Gravity", Settings.GRAVITY_NAMES[settings.gravityMode], settings.gravityMode, 3,
            9, sink, pressedBtnId == ID_SET_TOGGLE + 6);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 7, rx, sy + 4 * (cardH + gapY), rx + cardW, sy + 4 * (cardH + gapY) + cardH,
            "Big Head", settings.bigHead, 10, sink, pressedBtnId == ID_SET_TOGGLE + 7);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 8, rx, sy + 5 * (cardH + gapY), rx + cardW, sy + 5 * (cardH + gapY) + cardH,
            "Soccer Weapons", settings.soccerWeapons, 11, sink, pressedBtnId == ID_SET_TOGGLE + 8);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 10, rx, sy + 6 * (cardH + gapY), rx + cardW, sy + 6 * (cardH + gapY) + cardH,
            "Dynamic Camera", settings.dynamicCamera, 13, sink, pressedBtnId == ID_SET_TOGGLE + 10);

        // Bottom Center "Default Settings" Button + Creator Credit Footer
        float defL = w * 0.40f, defR = w * 0.60f, defT = h * 0.852f, defB = h * 0.922f;
        sink.add(ID_DEFAULT_SETTINGS, defL, defT, defR, defB);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, defL, defT, defR, defB,
            "DEFAULT SETTINGS", UiTheme.BTN_PURPLE_TOP, UiTheme.BTN_PURPLE_HI, UiTheme.BTN_PURPLE_DARK,
            0xFFFFFFFF, h * 0.024f, pressedBtnId == ID_DEFAULT_SETTINGS ? 0.93f : 1f);
        MainMenuRenderer.drawCreatorCreditBadge(c, p, tmp, w * 0.50f, h * 0.962f, h);
    }

    private static void drawCardShell(Canvas c, Paint p, Path path, RectF tmp,
                                      float l, float t, float r, float b, int iconKind, boolean pressed) {
        float h = b - t;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x44041022);
        tmp.set(l, t + 4f, r, b + 4f);
        c.drawRoundRect(tmp, 10f, 10f, p);

        p.setColor(pressed ? UiTheme.CARD_ICE_PRESS : UiTheme.CARD_ICE_WHITE);
        tmp.set(l, t, r, b);
        c.drawRoundRect(tmp, 10f, 10f, p);

        if (pressed) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setColor(UiTheme.ACCENT_ORANGE);
            c.drawRoundRect(tmp, 10f, 10f, p);
            p.setStyle(Paint.Style.FILL);
        }

        float pad = 6f;
        float bSz = h - pad * 2f;
        p.setColor(UiTheme.CARD_ICON_NAVY);
        tmp.set(l + pad, t + pad, l + pad + bSz, b - pad);
        c.drawRoundRect(tmp, 7f, 7f, p);

        UiPrimitives.drawSettingsBadgeIcon(c, p, path, tmp, l + pad + bSz * 0.5f, t + h * 0.5f, bSz * 0.84f, iconKind);
    }

    private static void drawFitText(Canvas c, Paint p, String text, float x, float y, float baseSz, float maxW, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(TF_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(baseSz);
        float tw = p.measureText(text);
        if (tw > maxW && tw > 1f) p.setTextSize(baseSz * (maxW / tw));
        p.setColor(col);
        c.drawText(text, x, y, p);
    }

    private static void drawToggleCard(Canvas c, Paint p, Path path, RectF tmp, int id,
                                       float l, float t, float r, float b,
                                       String title, boolean on, int iconKind,
                                       UiPrimitives.BtnSink sink, boolean pressed) {
        drawToggleCard(c, p, path, tmp, id, l, t, r, b, title, on, "ON", "OFF", iconKind, sink, pressed);
    }

    private static void drawToggleCard(Canvas c, Paint p, Path path, RectF tmp, int id,
                                       float l, float t, float r, float b,
                                       String title, boolean on, String onLabel, String offLabel, int iconKind,
                                       UiPrimitives.BtnSink sink, boolean pressed) {
        sink.add(id, l, t, r, b);
        drawCardShell(c, p, path, tmp, l, t, r, b, iconKind, pressed);
        float h = b - t;
        float swW = h * 1.18f, swH = h * 0.46f;
        float swR = r - 18f, swL = swR - swW, swT = t + (h - swH) * 0.5f;
        float textX = l + h + 10f;
        float maxW = Math.max(40f, swL - textX - 10f);

        drawFitText(c, p, title, textX, t + h * 0.45f, h * 0.29f, maxW, UiTheme.CARD_TITLE_NAVY);
        drawFitText(c, p, on ? onLabel : offLabel, textX, t + h * 0.80f, h * 0.24f, maxW, on ? 0xFFE65100 : 0xFF335C81);

        p.setColor(on ? 0xFFFFA726 : 0xFF78899E);
        tmp.set(swL, swT, swR, swT + swH);
        c.drawRoundRect(tmp, swH * 0.5f, swH * 0.5f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(UiTheme.BORDER_NAVY);
        c.drawRoundRect(tmp, swH * 0.5f, swH * 0.5f, p);

        float knobX = on ? (swR - swH * 0.5f) : (swL + swH * 0.5f);
        float knobY = swT + swH * 0.5f;
        p.setStyle(Paint.Style.FILL); p.setColor(0x33000000);
        c.drawCircle(knobX, knobY + 2f, swH * 0.40f, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(knobX, knobY, swH * 0.40f, p);
    }

    private static void drawCycleCard(Canvas c, Paint p, Path path, RectF tmp, int id,
                                      float l, float t, float r, float b,
                                      String title, String valLabel, int step, int totalSteps, int iconKind,
                                      UiPrimitives.BtnSink sink, boolean pressed) {
        sink.add(id, l, t, r, b);
        drawCardShell(c, p, path, tmp, l, t, r, b, iconKind, pressed);
        float h = b - t;
        float segAreaW = h * 1.32f;
        float segR = r - 18f, segL = segR - segAreaW;
        float textX = l + h + 10f;
        float maxW = Math.max(40f, segL - textX - 10f);

        drawFitText(c, p, title, textX, t + h * 0.45f, h * 0.29f, maxW, UiTheme.CARD_TITLE_NAVY);
        drawFitText(c, p, valLabel, textX, t + h * 0.80f, h * 0.24f, maxW, step == 0 ? 0xFF1565C0 : 0xFFE65100);

        // 3-segment glowing cycle indicator
        float gap = 5f;
        float sw = (segAreaW - gap * (totalSteps - 1)) / totalSteps;
        float sh = h * 0.32f, st = t + (h - sh) * 0.5f;
        for (int k = 0; k < totalSteps; k++) {
            float xl = segL + k * (sw + gap);
            p.setStyle(Paint.Style.FILL);
            p.setColor(k == step ? 0xFFFF9800 : 0xFF94A3B8);
            tmp.set(xl, st, xl + sw, st + sh);
            c.drawRoundRect(tmp, 5f, 5f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setColor(UiTheme.BORDER_NAVY);
            c.drawRoundRect(tmp, 5f, 5f, p);
        }
    }

    private static final boolean[] S_LEFT_VALS = new boolean[6];
    private static float sLastDmg = -1f, sLastJmp = -1f, sLastSpd = -1f;
    private static String sDmgStr = "x1.0", sJmpStr = "100%", sSpdStr = "x1.0";

    private static void drawSliderCard(Canvas c, Paint p, Path path, RectF tmp, int id,
                                       float l, float t, float r, float b,
                                       String title, String valStr, float frac, float defaultFrac, int iconKind,
                                       UiPrimitives.BtnSink sink, boolean pressed) {
        drawCardShell(c, p, path, tmp, l, t, r, b, iconKind, pressed);
        float h = b - t;
        frac = Math.max(0f, Math.min(1f, frac));

        float slL = l + (r - l) * 0.48f, slR = r - 22f;
        // Register hitbox only on slider track + generous finger padding (tapping label never slams to 0!)
        sink.add(id, slL - h * 0.25f, t, r, b);
        float textX = l + h + 10f;
        float maxW = Math.max(40f, slL - textX - 8f);

        drawFitText(c, p, title, textX, t + h * 0.44f, h * 0.27f, maxW, UiTheme.CARD_TITLE_NAVY);
        drawFitText(c, p, valStr, textX, t + h * 0.80f, h * 0.25f, maxW, pressed ? 0xFFE65100 : 0xFF1565C0);

        float slH = h * 0.34f, slT = t + (h - slH) * 0.5f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF667892);
        tmp.set(slL, slT, slR, slT + slH);
        c.drawRoundRect(tmp, slH * 0.5f, slH * 0.5f, p);

        // 1.0x default tick notch
        float defX = slL + (slR - slL) * defaultFrac;
        p.setColor(0x88FFFFFF);
        c.drawRect(defX - 1.5f, slT - 4f, defX + 1.5f, slT + slH + 4f, p);

        float fillX = slL + (slR - slL) * frac;
        if (fillX > slL + 1f) {
            p.setColor(0xFFFF9800);
            tmp.set(slL, slT, Math.min(slR, Math.max(slL + slH * 0.5f, fillX)), slT + slH);
            c.drawRoundRect(tmp, slH * 0.5f, slH * 0.5f, p);
        }

        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(UiTheme.BORDER_NAVY);
        tmp.set(slL, slT, slR, slT + slH);
        c.drawRoundRect(tmp, slH * 0.5f, slH * 0.5f, p);

        // Chunky White Vertical Thumb (with active glow when dragging)
        float thumbW = pressed ? 10f : 8f;
        if (pressed) {
            p.setStyle(Paint.Style.FILL); p.setColor(0x55FF9800);
            tmp.set(fillX - thumbW - 4f, slT - 9f, fillX + thumbW + 4f, slT + slH + 9f);
            c.drawRoundRect(tmp, 7f, 7f, p);
        }
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        tmp.set(fillX - thumbW, slT - 6f, fillX + thumbW, slT + slH + 6f);
        c.drawRoundRect(tmp, 5f, 5f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(UiTheme.BORDER_NAVY);
        c.drawRoundRect(tmp, 5f, 5f, p);
    }
}
