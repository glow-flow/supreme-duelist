package id.rn11.supremeduelist.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import id.rn11.supremeduelist.core.Settings;

/**
 * Pixel-faithful Supreme Duelist v4.0.7 Game Settings Screen (Screenshot #10)
 * with ice-white rounded cards, 12 custom vector icons, orange pill switches,
 * and continuous draggable orange sliders.
 */
public final class SettingsRenderer {

    public static final int ID_BACK = 112;
    public static final int ID_DEFAULT_SETTINGS = 123;
    public static final int ID_SET_TOGGLE = 200; // 200..210
    public static final int ID_SET_SLIDER = 220; // 220..222

    private static final Typeface TF_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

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

        // Dark Navy Header Bar (#0B284C)
        float hdrH = h * 0.145f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0B284C);
        c.drawRect(0f, 0f, w, hdrH, p);
        p.setColor(0x44000000);
        c.drawRect(0f, hdrH, w, hdrH + 5f, p);

        // Top-left Purple-Slate Beveled Back Tab (Screenshot #10)
        float backW = w * 0.082f;
        sink.add(ID_BACK, 0f, 0f, backW, hdrH);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, 4f, 4f, backW, hdrH - 4f,
            "", UiTheme.BTN_PURPLE_TOP, UiTheme.BTN_PURPLE_HI, UiTheme.BTN_PURPLE_DARK,
            0xFFFFFFFF, h * 0.045f, pressedBtnId == ID_BACK ? 0.92f : 1f);
        // White left triangle arrow inside back tab
        float triCx = backW * 0.50f, triCy = hdrH * 0.48f, ts = hdrH * 0.24f;
        path.reset();
        path.moveTo(triCx - ts * 0.65f, triCy);
        path.lineTo(triCx + ts * 0.55f, triCy - ts * 0.80f);
        path.lineTo(triCx + ts * 0.55f, triCy + ts * 0.80f);
        path.close();
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        c.drawPath(path, p);

        UiPrimitives.drawOutlinedText(c, p, "Game Settings", w * 0.5f, hdrH * 0.66f,
            h * 0.052f, 0xFFFFFFFF, UiTheme.INK_DARK, 5f, Paint.Align.CENTER);

        // 2-Column Ice-White Cards (7 rows x 2 cols)
        float cardW = w * 0.39f;
        float cardH = h * 0.088f;
        float gapY = h * 0.017f;
        float lx = w * 0.055f;
        float rx = w * 0.555f;
        float sy = hdrH + h * 0.022f;

        String[] leftNames = { "Energy Shield", "Instant K.O", "Hero Passives", "Health Number", "One-Hit KO", "Sound FX" };
        boolean[] leftVals = { settings.energyShield, settings.instantKo, settings.charPassives,
                               settings.showHealthNum, settings.oneHitKo, settings.sfxEnabled };
        for (int i = 0; i < leftNames.length; i++) {
            float t = sy + i * (cardH + gapY);
            drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + i, lx, t, lx + cardW, t + cardH,
                leftNames[i], leftVals[i], i, sink, pressedBtnId == ID_SET_TOGGLE + i);
        }
        // Row 7 Left: Joystick Mode (DYNAMIC vs FIXED)
        float jt = sy + 6 * (cardH + gapY);
        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 9, lx, jt, lx + cardW, jt + cardH,
            "Joystick Mode", settings.dynamicJoystick, "DYNAMIC", "FIXED", 12, sink, pressedBtnId == ID_SET_TOGGLE + 9);

        // Right Column: 3 Orange Sliders + 4 Toggles
        drawSliderCard(c, p, path, tmp, ID_SET_SLIDER + 0, rx, sy + 0 * (cardH + gapY), rx + cardW, sy + 0 * (cardH + gapY) + cardH,
            "Damage", String.format("x%.1f", settings.damageMul), (settings.damageMul - 0.5f) / 1.5f,
            6, sink, pressedBtnId == ID_SET_SLIDER + 0);

        drawSliderCard(c, p, path, tmp, ID_SET_SLIDER + 1, rx, sy + 1 * (cardH + gapY), rx + cardW, sy + 1 * (cardH + gapY) + cardH,
            "Jump Height", String.valueOf((int) (settings.jumpMul * 100f)) + "%", (settings.jumpMul - 0.7f) / 0.9f,
            7, sink, pressedBtnId == ID_SET_SLIDER + 1);

        drawSliderCard(c, p, path, tmp, ID_SET_SLIDER + 2, rx, sy + 2 * (cardH + gapY), rx + cardW, sy + 2 * (cardH + gapY) + cardH,
            "Skill Speed", String.format("x%.1f", settings.skillSpeedMul), (settings.skillSpeedMul - 0.5f) / 1.5f,
            8, sink, pressedBtnId == ID_SET_SLIDER + 2);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 6, rx, sy + 3 * (cardH + gapY), rx + cardW, sy + 3 * (cardH + gapY) + cardH,
            "Gravity: " + Settings.GRAVITY_NAMES[settings.gravityMode], settings.gravityMode != 0,
            9, sink, pressedBtnId == ID_SET_TOGGLE + 6);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 7, rx, sy + 4 * (cardH + gapY), rx + cardW, sy + 4 * (cardH + gapY) + cardH,
            "Big Head", settings.bigHead, 10, sink, pressedBtnId == ID_SET_TOGGLE + 7);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 8, rx, sy + 5 * (cardH + gapY), rx + cardW, sy + 5 * (cardH + gapY) + cardH,
            "Soccer Weapons", settings.soccerWeapons, 11, sink, pressedBtnId == ID_SET_TOGGLE + 8);

        drawToggleCard(c, p, path, tmp, ID_SET_TOGGLE + 10, rx, sy + 6 * (cardH + gapY), rx + cardW, sy + 6 * (cardH + gapY) + cardH,
            "Dynamic Camera", settings.dynamicCamera, 13, sink, pressedBtnId == ID_SET_TOGGLE + 10);

        // Bottom Center "Default Settings" Beveled Button
        float defL = w * 0.40f, defR = w * 0.60f, defT = h * 0.895f, defB = h * 0.978f;
        sink.add(ID_DEFAULT_SETTINGS, defL, defT, defR, defB);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, defL, defT, defR, defB,
            "Default Settings", UiTheme.BTN_PURPLE_TOP, UiTheme.BTN_PURPLE_HI, UiTheme.BTN_PURPLE_DARK,
            0xFFFFFFFF, h * 0.027f, pressedBtnId == ID_DEFAULT_SETTINGS ? 0.93f : 1f);
    }

    private static void drawCardShell(Canvas c, Paint p, Path path, RectF tmp,
                                      float l, float t, float r, float b, int iconKind, boolean pressed) {
        float h = b - t;
        // Drop shadow
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x44041022);
        tmp.set(l, t + 4f, r, b + 4f);
        c.drawRoundRect(tmp, 10f, 10f, p);

        // Ice-White card body
        p.setColor(pressed ? UiTheme.CARD_ICE_PRESS : UiTheme.CARD_ICE_WHITE);
        tmp.set(l, t, r, b);
        c.drawRoundRect(tmp, 10f, 10f, p);

        // Dark-navy square icon badge on left
        float pad = 6f;
        float bSz = h - pad * 2f;
        p.setColor(UiTheme.CARD_ICON_NAVY);
        tmp.set(l + pad, t + pad, l + pad + bSz, b - pad);
        c.drawRoundRect(tmp, 7f, 7f, p);

        // Custom crisp vector icon inside badge
        UiPrimitives.drawSettingsBadgeIcon(c, p, path, tmp, l + pad + bSz * 0.5f, t + h * 0.5f, bSz * 0.84f, iconKind);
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

        p.setStyle(Paint.Style.FILL);
        p.setTypeface(TF_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(h * 0.30f);
        p.setColor(UiTheme.CARD_TITLE_NAVY);
        c.drawText(title, l + h + 12f, t + h * 0.45f, p);

        p.setTextSize(h * 0.25f);
        p.setColor(on ? 0xFFE65100 : 0xFF335C81);
        c.drawText(on ? onLabel : offLabel, l + h + 12f, t + h * 0.80f, p);

        // Authentic Pill Toggle Switch (Orange ON, Slate OFF)
        float swW = h * 1.18f, swH = h * 0.46f;
        float swR = r - 20f, swL = swR - swW, swT = t + (h - swH) * 0.5f;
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

    private static void drawSliderCard(Canvas c, Paint p, Path path, RectF tmp, int id,
                                       float l, float t, float r, float b,
                                       String title, String valStr, float frac, int iconKind,
                                       UiPrimitives.BtnSink sink, boolean pressed) {
        sink.add(id, l, t, r, b);
        drawCardShell(c, p, path, tmp, l, t, r, b, iconKind, false);
        float h = b - t;
        frac = Math.max(0f, Math.min(1f, frac));

        p.setStyle(Paint.Style.FILL);
        p.setTypeface(TF_BOLD);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(h * 0.28f);
        p.setColor(UiTheme.CARD_TITLE_NAVY);
        c.drawText(title, l + h + 12f, t + h * 0.44f, p);

        p.setTextSize(h * 0.26f);
        p.setColor(0xFF1565C0);
        c.drawText(valStr, l + h + 12f, t + h * 0.80f, p);

        // Thick Rounded Orange Slider Track + Vertical White Thumb (Screenshot #10)
        float slL = l + (r - l) * 0.48f, slR = r - 22f;
        float slH = h * 0.34f, slT = t + (h - slH) * 0.5f;
        p.setColor(0xFF667892);
        tmp.set(slL, slT, slR, slT + slH);
        c.drawRoundRect(tmp, slH * 0.5f, slH * 0.5f, p);

        float fillX = slL + (slR - slL) * frac;
        p.setColor(0xFFFF9800);
        tmp.set(slL, slT, Math.max(slL + slH, fillX), slT + slH);
        c.drawRoundRect(tmp, slH * 0.5f, slH * 0.5f, p);

        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(UiTheme.BORDER_NAVY);
        tmp.set(slL, slT, slR, slT + slH);
        c.drawRoundRect(tmp, slH * 0.5f, slH * 0.5f, p);

        // Chunky White Vertical Thumb
        float thumbW = pressed ? 10f : 8f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        tmp.set(fillX - thumbW, slT - 6f, fillX + thumbW, slT + slH + 6f);
        c.drawRoundRect(tmp, 5f, 5f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(UiTheme.BORDER_NAVY);
        c.drawRoundRect(tmp, 5f, 5f, p);
    }
}
