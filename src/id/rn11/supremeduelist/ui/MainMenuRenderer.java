package id.rn11.supremeduelist.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

import id.rn11.supremeduelist.core.Settings;

/**
 * Renders Splash Screen (Screenshot #1) & Main Menu (Screenshot #2) with protruding
 * illustrated sword/helmet/skull/glove/soccer icons and animated kung-fu silhouettes.
 */
public final class MainMenuRenderer {

    public static final int ID_MODE_1P = 100;
    public static final int ID_MODE_2P = 101;
    public static final int ID_MODE_3P = 102;
    public static final int ID_MODE_4P = 103;
    public static final int ID_MODE_BOSS = 104;
    public static final int ID_MODE_SURVIVAL = 105;
    public static final int ID_OPEN_BATTLEMODE = 106;
    public static final int ID_OPEN_MINIGAMES = 107;
    public static final int ID_SETTINGS = 111;

    private static final String[] LOAD_STR = new String[101];
    static {
        for (int i = 0; i <= 100; i++) LOAD_STR[i] = "Loading Assets: " + i + "%";
    }

    private static final Rect S_SRC = new Rect();
    private static final RectF S_DST = new RectF();

    private MainMenuRenderer() {}

    public static void drawSplash(Canvas c, Paint p, Path path, RectF tmp,
                                  int w, int h, float progress, Bitmap splashArt) {
        if (splashArt != null && !splashArt.isRecycled() && splashArt.getWidth() > 0) {
            int bw = splashArt.getWidth(), bh = splashArt.getHeight();
            float sc = Math.max((float) w / bw, (float) h / bh);
            int cw = (int) (w / sc), ch = (int) (h / sc);
            int sx = (bw - cw) / 2, sy = (bh - ch) / 2;
            S_SRC.set(sx, sy, sx + cw, sy + ch);
            S_DST.set(0f, 0f, w, h);
            p.setFilterBitmap(true);
            c.drawBitmap(splashArt, S_SRC, S_DST, p);
        } else {
            UiPrimitives.drawSteelBackground(c, p, w, h, false);
        }

        // Top-left iconic crown + SUPREME DUELIST / STICKMAN emblem (Screenshot #1)
        float logoX = w * 0.095f;
        UiPrimitives.drawCrownIcon(c, p, path, logoX, h * 0.088f, h * 0.105f);
        UiPrimitives.drawOutlinedText(c, p, "SUPREME", logoX, h * 0.165f, h * 0.056f,
            0xFFFFE135, UiTheme.INK_DARK, h * 0.011f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, "DUELIST", logoX, h * 0.222f, h * 0.062f,
            0xFFFFE135, UiTheme.INK_DARK, h * 0.011f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, "STICKMAN LITE", logoX, h * 0.258f, h * 0.026f,
            0xFFFFFFFF, UiTheme.INK_DARK, h * 0.006f, Paint.Align.CENTER);

        // Bottom-center Loading Assets bar
        float pr = Math.max(0f, Math.min(1f, progress));
        int pct = Math.min(100, Math.max(0, (int) (pr * 100f + 0.5f)));
        float barW = w * 0.34f, barH = h * 0.036f;
        float barL = (w - barW) * 0.5f, barT = h * 0.885f;
        float rad = barH * 0.45f;

        UiPrimitives.drawOutlinedText(c, p, LOAD_STR[pct], w * 0.5f, barT - h * 0.022f,
            h * 0.040f, 0xFFFFFFFF, UiTheme.INK_DARK, h * 0.008f, Paint.Align.CENTER);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0A2042);
        tmp.set(barL, barT, barL + barW, barT + barH);
        c.drawRoundRect(tmp, rad, rad, p);

        if (pr > 0.01f) {
            p.setColor(0xFFFFCA28);
            tmp.set(barL + 3f, barT + 3f, barL + 3f + (barW - 6f) * pr, barT + barH - 3f);
            c.drawRoundRect(tmp, rad * 0.8f, rad * 0.8f, p);
        }

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(UiTheme.INK_DARK);
        tmp.set(barL, barT, barL + barW, barT + barH);
        c.drawRoundRect(tmp, rad, rad, p);
    }

    public static void drawMainMenu(Canvas c, Paint p, Path path, RectF tmp,
                                    int w, int h, float animTime, Settings settings,
                                    UiPrimitives.BtnSink sink, int pressedBtnId) {
        UiPrimitives.drawSteelBackground(c, p, w, h, false);

        // 1. Dark-navy top header bar (#0E3B68) + shadow
        float hdrH = h * 0.145f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.HEADER_NAVY);
        c.drawRect(0f, 0f, w, hdrH, p);
        p.setColor(0x44000000);
        c.drawRect(0f, hdrH, w, hdrH + 5f, p);

        // Top-Left Player Avatar + Name + XP bar
        float avS = hdrH * 0.72f;
        float avX = w * 0.025f, avY = hdrH * 0.14f;
        p.setColor(UiTheme.HEADER_NAVY_DK);
        tmp.set(avX, avY, avX + avS, avY + avS);
        c.drawRoundRect(tmp, 8f, 8f, p);
        // Cyan cartoon stickman bust inside avatar
        p.setColor(UiTheme.ACCENT_CYAN);
        c.drawCircle(avX + avS * 0.5f, avY + avS * 0.35f, avS * 0.18f, p);
        c.drawArc(avX + avS * 0.16f, avY + avS * 0.55f, avX + avS * 0.84f, avY + avS * 1.15f, 180f, 180f, true, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(UiTheme.ACCENT_CYAN);
        c.drawRoundRect(tmp, 8f, 8f, p);

        UiPrimitives.drawOutlinedText(c, p, "Duelist Lite", avX + avS + 14f, avY + avS * 0.42f,
            h * 0.030f, 0xFFFFFFFF, UiTheme.INK_DARK, 3.5f, Paint.Align.LEFT);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF071A33);
        tmp.set(avX + avS + 14f, avY + avS * 0.56f, avX + avS + w * 0.125f, avY + avS * 0.84f);
        c.drawRoundRect(tmp, 6f, 6f, p);
        p.setColor(0xFF38BDF8);
        tmp.set(avX + avS + 16f, avY + avS * 0.58f, avX + avS + w * 0.088f, avY + avS * 0.82f);
        c.drawRoundRect(tmp, 5f, 5f, p);

        // Top-Center SUPREME DUELIST / STICKMAN Bracketed Logo (Screenshot #2)
        UiPrimitives.drawOutlinedText(c, p, "SUPREME DUELIST", w * 0.5f, hdrH * 0.62f,
            h * 0.056f, 0xFFEAF4FF, 0xFF0A1D38, 8f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, "STICKMAN", w * 0.5f, hdrH * 0.91f,
            h * 0.028f, 0xFFFF9800, 0xFF0A1D38, 4.5f, Paint.Align.CENTER);

        // Top-Right Best Wave / 90FPS badge + Settings Gear
        float gearCx = w * 0.955f, gearCy = hdrH * 0.5f, gearR = hdrH * 0.30f;
        sink.add(ID_SETTINGS, gearCx - gearR * 1.6f, gearCy - gearR * 1.6f, gearCx + gearR * 1.6f, gearCy + gearR * 1.6f);
        c.save();
        if (pressedBtnId == ID_SETTINGS) c.scale(0.90f, 0.90f, gearCx, gearCy);
        UiPrimitives.drawGearIcon(c, p, gearCx, gearCy, gearR);
        c.restore();

        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.HEADER_NAVY_DK);
        tmp.set(w * 0.785f, hdrH * 0.22f, w * 0.912f, hdrH * 0.78f);
        c.drawRoundRect(tmp, 10f, 10f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0xFF2D6CA8);
        c.drawRoundRect(tmp, 10f, 10f, p);
        UiPrimitives.drawOutlinedText(c, p, "W" + settings.bestSurvivalWave + "  •  90FPS",
            w * 0.848f, hdrH * 0.59f, h * 0.025f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);

        // 2. Center-Top Golden Crown + Best Streak Box (Screenshot #2)
        float bxL = w * 0.425f, bxR = w * 0.575f, bxT = h * 0.215f, bxB = h * 0.315f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF1A4378);
        tmp.set(bxL, bxT, bxR, bxB);
        c.drawRoundRect(tmp, 10f, 10f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(0x66FFFFFF);
        c.drawRoundRect(tmp, 10f, 10f, p);
        UiPrimitives.drawCrownIcon(c, p, path, bxL + (bxR - bxL) * 0.22f, (bxT + bxB) * 0.5f, h * 0.068f);
        UiPrimitives.drawOutlinedText(c, p, "Best score", bxL + (bxR - bxL) * 0.64f, bxT + (bxB - bxT) * 0.40f,
            h * 0.022f, 0xFFCBD5E1, UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, String.valueOf(settings.winStreakHardCpu),
            bxL + (bxR - bxL) * 0.64f, bxT + (bxB - bxT) * 0.82f,
            h * 0.036f, 0xFFFFFFFF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);

        // 3. Two Iconic Dark-Navy Kung-Fu Silhouettes Left & Right
        drawMenuSilhouette(c, p, w * 0.29f, h * 0.48f, h * 0.00148f, 1f, animTime);
        drawMenuSilhouette(c, p, w * 0.71f, h * 0.48f, h * 0.00148f, -1f, animTime);

        // 4. Right Vertical Stack: 1P (Blue), 2P (Green), 3P (Gold), 4P (Red) with PROTRUDING SWORD ICONS!
        float tileW = w * 0.118f;
        float tileH = h * 0.132f;
        float rx = w * 0.858f;
        float ry = h * 0.235f;
        float rgap = h * 0.044f;
        float iconSz = h * 0.095f;

        drawModeCard(c, p, path, tmp, sink, ID_MODE_1P, rx, ry, rx + tileW, ry + tileH,
            "1 player", UiTheme.BTN_BLUE_TOP, UiTheme.BTN_BLUE_HI, UiTheme.BTN_BLUE_DARK,
            pressedBtnId, 1, iconSz, h);

        ry += tileH + rgap;
        drawModeCard(c, p, path, tmp, sink, ID_MODE_2P, rx, ry, rx + tileW, ry + tileH,
            "2 player", UiTheme.BTN_GREEN_TOP, UiTheme.BTN_GREEN_HI, UiTheme.BTN_GREEN_DARK,
            pressedBtnId, 2, iconSz, h);

        ry += tileH + rgap;
        drawModeCard(c, p, path, tmp, sink, ID_MODE_3P, rx, ry, rx + tileW, ry + tileH,
            "3 player", UiTheme.BTN_GOLD_TOP, UiTheme.BTN_GOLD_HI, UiTheme.BTN_GOLD_DARK,
            pressedBtnId, 3, iconSz, h);

        ry += tileH + rgap;
        drawModeCard(c, p, path, tmp, sink, ID_MODE_4P, rx, ry, rx + tileW, ry + tileH,
            "4 player", UiTheme.BTN_RED_TOP, UiTheme.BTN_RED_HI, UiTheme.BTN_RED_DARK,
            pressedBtnId, 4, iconSz, h);

        // 5. Bottom-Right Row next to 4P: Boss Fight + Survival (with protruding helmet & skull!)
        float botY = ry;
        float gapX = w * 0.014f;
        float survL = rx - tileW - gapX;
        sink.add(ID_MODE_SURVIVAL, survL, botY, survL + tileW, botY + tileH);
        float psSurv = (pressedBtnId == ID_MODE_SURVIVAL) ? 0.93f : 1f;
        UiPrimitives.drawBevelButton(c, p, tmp, survL, botY, survL + tileW, botY + tileH,
            "survival", UiTheme.BTN_SLATE_TOP, UiTheme.BTN_SLATE_HI, UiTheme.BTN_SLATE_DARK,
            0xFFFFFFFF, h * 0.028f, psSurv);
        UiPrimitives.drawSkullIcon(c, p, path, survL + tileW * 0.5f, botY + tileH * 0.08f, iconSz * 0.95f);

        float bossL = survL - tileW - gapX;
        sink.add(ID_MODE_BOSS, bossL, botY, bossL + tileW, botY + tileH);
        float psBoss = (pressedBtnId == ID_MODE_BOSS) ? 0.93f : 1f;
        UiPrimitives.drawBevelButton(c, p, tmp, bossL, botY, bossL + tileW, botY + tileH,
            "Boss Fight", UiTheme.BTN_CRIMSON_TOP, UiTheme.BTN_CRIMSON_HI, UiTheme.BTN_CRIMSON_DARK,
            0xFFFFFFFF, h * 0.026f, psBoss);
        UiPrimitives.drawBossHelmetIcon(c, p, path, bossL + tileW * 0.5f, botY + tileH * 0.06f, iconSz * 0.95f);

        // 6. Bottom-Left Row: battle mode (boxing gloves) + mini-game (soccer ball)
        float lx = w * 0.028f;
        sink.add(ID_OPEN_BATTLEMODE, lx, botY, lx + tileW, botY + tileH);
        float psBm = (pressedBtnId == ID_OPEN_BATTLEMODE) ? 0.93f : 1f;
        UiPrimitives.drawBevelButton(c, p, tmp, lx, botY, lx + tileW, botY + tileH,
            "battle mode", UiTheme.BTN_NAVY_TOP, UiTheme.BTN_NAVY_HI, UiTheme.BTN_NAVY_DARK,
            0xFFFFFFFF, h * 0.025f, psBm);
        UiPrimitives.drawBoxingGlovesIcon(c, p, path, lx + tileW * 0.5f, botY + tileH * 0.06f, iconSz * 0.95f);

        float mgL = lx + tileW + gapX;
        sink.add(ID_OPEN_MINIGAMES, mgL, botY, mgL + tileW, botY + tileH);
        float psMg = (pressedBtnId == ID_OPEN_MINIGAMES) ? 0.93f : 1f;
        UiPrimitives.drawBevelButton(c, p, tmp, mgL, botY, mgL + tileW, botY + tileH,
            "mini-game", UiTheme.BTN_SLATE_TOP, UiTheme.BTN_SLATE_HI, UiTheme.BTN_SLATE_DARK,
            0xFFFFFFFF, h * 0.027f, psMg);
        UiPrimitives.drawSoccerBallIcon(c, p, path, mgL + tileW * 0.5f, botY + tileH * 0.06f, iconSz * 0.92f);

        // Active Battle Mode gold pill badge above battle mode tile
        if (settings.battleMode != Settings.BM_CLASSIC) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(UiTheme.HEADER_NAVY_DK);
            tmp.set(lx, botY - h * 0.092f, lx + tileW * 2.15f, botY - h * 0.040f);
            c.drawRoundRect(tmp, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(UiTheme.ACCENT_GOLD);
            c.drawRoundRect(tmp, 10f, 10f, p);
            UiPrimitives.drawOutlinedText(c, p, "MODE: " + Settings.BATTLE_MODE_NAMES[settings.battleMode],
                lx + tileW * 1.075f, botY - h * 0.057f, h * 0.023f,
                UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        }
    }

    private static void drawModeCard(Canvas c, Paint p, Path path, RectF tmp, UiPrimitives.BtnSink sink,
                                     int id, float l, float t, float r, float b, String label,
                                     int topCol, int hiCol, int darkCol, int pressedId, int swords,
                                     float iconSz, int h) {
        sink.add(id, l, t, r, b);
        float ps = (pressedId == id) ? 0.93f : 1f;
        UiPrimitives.drawBevelButton(c, p, tmp, l, t, r, b, label, topCol, hiCol, darkCol,
            0xFFFFFFFF, h * 0.028f, ps);
        c.save();
        if (ps < 0.999f) c.scale(ps, ps, (l + r) * 0.5f, (t + b) * 0.5f);
        UiPrimitives.drawSwordStackIcon(c, p, path, (l + r) * 0.5f, t + (b - t) * 0.04f, iconSz, swords);
        c.restore();
    }

    private static void drawMenuSilhouette(Canvas c, Paint p, float cx, float cy, float sc, float dir, float t) {
        float bob = (float) Math.sin(t * 2.8f + (dir > 0 ? 0f : 1.5f)) * 7f * sc;
        float sway = (float) Math.cos(t * 2.2f + (dir > 0 ? 0f : 1.0f)) * 6f * sc;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x58000E1A);
        c.drawOval(cx - 98f * sc, cy + 124f * sc, cx + 98f * sc, cy + 148f * sc, p);

        p.setColor(0xFF0B2547);
        c.drawCircle(cx, cy - 86f * sc + bob, 31f * sc, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(23f * sc);
        c.drawLine(cx, cy - 54f * sc + bob, cx, cy + 28f * sc + bob, p);
        c.drawLine(cx, cy + 28f * sc + bob, cx - 44f * sc, cy + 82f * sc, p);
        c.drawLine(cx - 44f * sc, cy + 82f * sc, cx - 58f * sc, cy + 132f * sc, p);
        c.drawLine(cx, cy + 28f * sc + bob, cx + 44f * sc, cy + 80f * sc, p);
        c.drawLine(cx + 44f * sc, cy + 80f * sc, cx + 58f * sc, cy + 132f * sc, p);
        c.drawLine(cx, cy - 36f * sc + bob, cx - dir * 56f * sc, cy - 56f * sc + bob + sway, p);
        c.drawLine(cx - dir * 56f * sc, cy - 56f * sc + bob + sway, cx - dir * 70f * sc, cy - 110f * sc + bob + sway, p);
        c.drawLine(cx, cy - 36f * sc + bob, cx + dir * 72f * sc, cy - 40f * sc + bob - sway, p);
    }
}
