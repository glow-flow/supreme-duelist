package id.rn11.supremeduelist.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.core.Settings;

/**
 * 10x Arcade-Polished Splash Screen & Main Menu (Zero-GC at 90fps).
 * Synchronized press physics for buttons + protruding icons, uniform ALL-CAPS labels,
 * dynamic rank/XP bar, beveled Settings gear, and rim-lit dojo silhouettes.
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
        for (int i = 0; i <= 100; i++) LOAD_STR[i] = "LOADING ASSETS: " + i + "%";
    }

    private static final Rect S_SRC = new Rect();
    private static final RectF S_DST = new RectF();

    // Cached dynamic strings (zero per-frame allocation)
    private static int sLastWave = -1, sLastStreak = -1, sLastBm = -1;
    private static String sWaveBadge = "BEST W0";
    private static String sWaveShort = "";
    private static String sStreakStr = "0";
    private static String sBmStr = "";
    private static String sRankLabel = "LV.1 DUELIST";
    private static String sXpLabel = "0/50 XP";
    private static float sXpFrac = 0f;

    private static void syncCachedStrings(Settings s) {
        if (s.bestSurvivalWave != sLastWave || s.winStreakHardCpu != sLastStreak || s.battleMode != sLastBm) {
            sLastWave = s.bestSurvivalWave;
            sLastStreak = s.winStreakHardCpu;
            sLastBm = s.battleMode;
            sWaveBadge = "BEST W" + sLastWave;
            sWaveShort = sLastWave > 0 ? ("W" + sLastWave) : "";
            sStreakStr = String.valueOf(sLastStreak);
            int bm = Math.max(0, Math.min(Settings.BATTLE_MODE_NAMES.length - 1, sLastBm));
            sBmStr = Settings.BATTLE_MODE_NAMES[bm].toUpperCase(java.util.Locale.US);
            int xp = Math.max(0, sLastWave * 10 + sLastStreak * 15);
            int lv = 1 + xp / 50;
            int rem = xp % 50;
            sRankLabel = "LV." + lv + " DUELIST";
            sXpLabel = rem + "/50 XP";
            sXpFrac = rem / 50f;
        }
    }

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

        // Subtle scrim behind top-left emblem
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55041022);
        tmp.set(w * 0.015f, h * 0.02f, w * 0.185f, h * 0.28f);
        c.drawRoundRect(tmp, 18f, 18f, p);

        float logoX = w * 0.10f;
        UiPrimitives.drawCrownIcon(c, p, path, logoX, h * 0.088f, h * 0.105f);
        UiPrimitives.drawOutlinedText(c, p, "OVERDRIVE", logoX, h * 0.165f, h * 0.054f,
            0xFFFFE135, UiTheme.INK_DARK, h * 0.011f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, "DUELIST", logoX, h * 0.220f, h * 0.060f,
            0xFFFFE135, UiTheme.INK_DARK, h * 0.011f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, "STICKMAN", logoX, h * 0.256f, h * 0.025f,
            0xFFFFFFFF, UiTheme.INK_DARK, h * 0.006f, Paint.Align.CENTER);

        // Bottom-center glossy loading bar
        float pr = Math.max(0f, Math.min(1f, progress));
        int pct = Math.min(100, Math.max(0, (int) (pr * 100f + 0.5f)));
        float barW = w * 0.34f, barH = h * 0.036f;
        float barL = (w - barW) * 0.5f, barT = h * 0.885f;
        float rad = barH * 0.45f;

        UiPrimitives.drawOutlinedText(c, p, LOAD_STR[pct], w * 0.5f, barT - h * 0.022f,
            h * 0.036f, 0xFFFFFFFF, UiTheme.INK_DARK, h * 0.008f, Paint.Align.CENTER);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0A2042);
        tmp.set(barL, barT, barL + barW, barT + barH);
        c.drawRoundRect(tmp, rad, rad, p);

        if (pr > 0.01f) {
            float fillR = barL + 3f + (barW - 6f) * pr;
            p.setColor(0xFFFFCA28);
            tmp.set(barL + 3f, barT + 3f, fillR, barT + barH - 3f);
            c.drawRoundRect(tmp, rad * 0.8f, rad * 0.8f, p);
            p.setColor(0x66FFFFFF);
            tmp.set(barL + 5f, barT + 4f, fillR - 2f, barT + barH * 0.46f);
            if (tmp.right > tmp.left) c.drawRoundRect(tmp, rad * 0.5f, rad * 0.5f, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(fillR - 2f, barT + barH * 0.5f, barH * 0.28f, p);
        }

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(UiTheme.INK_DARK);
        tmp.set(barL, barT, barL + barW, barT + barH);
        c.drawRoundRect(tmp, rad, rad, p);

        drawCreatorCreditBadge(c, p, tmp, w * 0.5f, h * 0.955f, h);
    }

    private static final String CREATOR_CREDIT = "Developed by a 14-year-old Indonesian indie dev";

    public static void drawCreatorCreditBadge(Canvas c, Paint p, RectF tmp, float cx, float cy, int h) {
        float ts = Math.max(13f, h * 0.020f);
        p.setTextSize(ts);
        float tw = p.measureText(CREATOR_CREDIT);
        float flagW = ts * 1.25f, flagH = ts * 0.80f;
        float padX = ts * 0.75f, gap = ts * 0.45f;
        float pillW = padX * 2f + flagW + gap + tw;
        float pillH = ts * 1.72f;
        float l = cx - pillW * 0.5f, t = cy - pillH * 0.5f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC071830);
        tmp.set(l, t, l + pillW, t + pillH);
        c.drawRoundRect(tmp, pillH * 0.5f, pillH * 0.5f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setColor(0xAA38BDF8);
        c.drawRoundRect(tmp, pillH * 0.5f, pillH * 0.5f, p);

        // Crisp mini Indonesian Red-White flag
        float fl = l + padX, ft = cy - flagH * 0.5f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFEF4444);
        c.drawRect(fl, ft, fl + flagW, ft + flagH * 0.5f, p);
        p.setColor(0xFFF8FAFC);
        c.drawRect(fl, ft + flagH * 0.5f, fl + flagW, ft + flagH, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.4f);
        p.setColor(UiTheme.INK_DARK);
        c.drawRect(fl, ft, fl + flagW, ft + flagH, p);

        UiPrimitives.drawOutlinedText(c, p, CREATOR_CREDIT, fl + flagW + gap, cy + ts * 0.34f,
            ts, 0xFFF1F5F9, UiTheme.INK_DARK, 2.2f, Paint.Align.LEFT);
    }

    public static void drawMainMenu(Canvas c, Paint p, Path path, RectF tmp,
                                    int w, int h, float animTime, Settings settings,
                                    UiPrimitives.BtnSink sink, int pressedBtnId) {
        syncCachedStrings(settings);
        Bitmap menuBg = SpriteBank.getMenuBackdrop();
        if (menuBg != null && !menuBg.isRecycled() && menuBg.getWidth() > 0) {
            int bw = menuBg.getWidth(), bh = menuBg.getHeight();
            float sc = Math.max((float) w / bw, (float) h / bh);
            int cw = (int) (w / sc), ch = (int) (h / sc);
            int sx = (bw - cw) / 2, sy = (bh - ch) / 2;
            S_SRC.set(sx, sy, sx + cw, sy + ch);
            S_DST.set(0f, 0f, w, h);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(menuBg, S_SRC, S_DST, p);
        } else {
            UiPrimitives.drawSteelBackground(c, p, w, h, false);
        }

        // 1. Dark-navy top header bar + sheen + cyan trim
        float hdrH = h * 0.145f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.HEADER_NAVY);
        c.drawRect(0f, 0f, w, hdrH, p);
        p.setColor(UiTheme.HEADER_SHEEN);
        c.drawRect(0f, 0f, w, hdrH * 0.38f, p);
        p.setColor(UiTheme.HEADER_TRIM_CYAN);
        c.drawRect(0f, hdrH - 2.5f, w, hdrH, p);
        p.setColor(0x44000000);
        c.drawRect(0f, hdrH, w, hdrH + 5f, p);

        // Top-Left Player Avatar + Dynamic LV Rank + XP Bar
        float avS = hdrH * 0.72f;
        float avX = w * 0.025f, avY = hdrH * 0.14f;
        p.setColor(UiTheme.HEADER_NAVY_DK);
        tmp.set(avX, avY, avX + avS, avY + avS);
        c.drawRoundRect(tmp, 8f, 8f, p);
        p.setColor(UiTheme.ACCENT_CYAN);
        c.drawCircle(avX + avS * 0.5f, avY + avS * 0.35f, avS * 0.18f, p);
        c.drawArc(avX + avS * 0.16f, avY + avS * 0.55f, avX + avS * 0.84f, avY + avS * 1.15f, 180f, 180f, true, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(UiTheme.ACCENT_CYAN);
        c.drawRoundRect(tmp, 8f, 8f, p);

        UiPrimitives.drawOutlinedText(c, p, sRankLabel, avX + avS + 14f, avY + avS * 0.40f,
            h * 0.025f, 0xFFFFFFFF, UiTheme.INK_DARK, 3.5f, Paint.Align.LEFT);
        float xpL = avX + avS + 14f, xpR = avX + avS + w * 0.140f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF071A33);
        tmp.set(xpL, avY + avS * 0.56f, xpR, avY + avS * 0.86f);
        c.drawRoundRect(tmp, 6f, 6f, p);
        if (sXpFrac > 0.01f) {
            p.setColor(0xFF38BDF8);
            tmp.set(xpL + 2f, avY + avS * 0.58f, xpL + 2f + (xpR - xpL - 4f) * sXpFrac, avY + avS * 0.84f);
            c.drawRoundRect(tmp, 5f, 5f, p);
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setColor(0x8838BDF8);
        tmp.set(xpL, avY + avS * 0.56f, xpR, avY + avS * 0.86f);
        c.drawRoundRect(tmp, 6f, 6f, p);
        UiPrimitives.drawOutlinedText(c, p, sXpLabel, xpR + 8f, avY + avS * 0.80f,
            h * 0.018f, 0xFF93C5FD, UiTheme.INK_DARK, 2.2f, Paint.Align.LEFT);

        // Top-Center OVERDRIVE DUELIST Forged Emblem Logo (Non-AI WebP! Top-clamped so crown never clips)
        Bitmap logoBmp = SpriteBank.getLogoEmblem();
        if (logoBmp != null && !logoBmp.isRecycled() && logoBmp.getWidth() > 0) {
            float logoH = hdrH * 1.24f;
            float logoW = logoH * ((float) logoBmp.getWidth() / logoBmp.getHeight());
            float maxLogoW = w * 0.42f;
            if (logoW > maxLogoW) { logoW = maxLogoW; logoH = logoW * ((float) logoBmp.getHeight() / logoBmp.getWidth()); }
            float logoTop = Math.max(h * 0.008f, hdrH * 0.58f - logoH * 0.5f);
            S_DST.set(w * 0.5f - logoW * 0.5f, logoTop,
                      w * 0.5f + logoW * 0.5f, logoTop + logoH);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(logoBmp, null, S_DST, p);
        } else {
            UiPrimitives.drawOutlinedText(c, p, "OVERDRIVE DUELIST", w * 0.5f, hdrH * 0.60f,
                h * 0.056f, 0xFFEAF4FF, 0xFF0A1D38, 8f, Paint.Align.CENTER);
            p.setStyle(Paint.Style.FILL); p.setColor(UiTheme.ACCENT_ORANGE);
            c.drawRect(w * 0.415f, hdrH * 0.80f, w * 0.452f, hdrH * 0.835f, p);
            c.drawRect(w * 0.548f, hdrH * 0.80f, w * 0.585f, hdrH * 0.835f, p);
            UiPrimitives.drawOutlinedText(c, p, "STICKMAN", w * 0.5f, hdrH * 0.91f,
                h * 0.027f, 0xFFFF9800, 0xFF0A1D38, 4.5f, Paint.Align.CENTER);
        }

        // Top-Right Best Wave Badge + Beveled Settings Gear Button
        float gearR = hdrH * 0.34f;
        float gearCx = Math.min(w * 0.955f, w - gearR * 1.55f), gearCy = hdrH * 0.5f;
        sink.add(ID_SETTINGS, gearCx - gearR * 1.35f, gearCy - gearR * 1.35f, Math.min(w, gearCx + gearR * 1.35f), gearCy + gearR * 1.35f);
        c.save();
        if (pressedBtnId == ID_SETTINGS) c.scale(0.90f, 0.90f, gearCx, gearCy);
        p.setStyle(Paint.Style.FILL); p.setColor(UiTheme.BADGE_BG);
        c.drawCircle(gearCx, gearCy, gearR * 1.15f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setColor(UiTheme.BADGE_BORDER);
        c.drawCircle(gearCx, gearCy, gearR * 1.15f, p);
        c.rotate(animTime * 16f, gearCx, gearCy);
        if (!SpriteBank.drawUiIcon(c, p, SpriteBank.ICON_SETTINGS, gearCx, gearCy, gearR * 1.48f)) UiPrimitives.drawGearIcon(c, p, gearCx, gearCy, gearR * 0.78f);
        c.restore();

        float wbR = gearCx - gearR * 1.55f;
        float wbL = wbR - w * 0.105f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.BADGE_BG);
        tmp.set(wbL, hdrH * 0.22f, wbR, hdrH * 0.78f);
        c.drawRoundRect(tmp, 10f, 10f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(UiTheme.BADGE_BORDER);
        c.drawRoundRect(tmp, 10f, 10f, p);
        UiPrimitives.drawOutlinedText(c, p, sWaveBadge,
            (wbL + wbR) * 0.5f, hdrH * 0.59f, h * 0.023f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);

        // 2. Center-Top Trophy Plaque (Best Streak — below logo emblem)
        float bxL = w * 0.405f, bxR = w * 0.595f, bxT = h * 0.192f, bxB = h * 0.246f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC0A1628); tmp.set(bxL, bxT, bxR, bxB); c.drawRoundRect(tmp, 10f, 10f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f);
        p.setColor(settings.winStreakHardCpu > 0 ? UiTheme.ACCENT_GOLD : 0x66FFFFFF);
        c.drawRoundRect(tmp, 10f, 10f, p);
        float cPulse = 1f + 0.04f * (float) Math.sin(animTime * 3.5f);
        UiPrimitives.drawCrownIcon(c, p, path, bxL + (bxR - bxL) * 0.13f, (bxT + bxB) * 0.5f, h * 0.034f * cPulse);
        UiPrimitives.drawOutlinedText(c, p, "BEST STREAK", bxL + (bxR - bxL) * 0.46f, bxT + (bxB - bxT) * 0.67f,
            h * 0.018f, 0xFFCBD5E1, UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, sStreakStr, bxL + (bxR - bxL) * 0.83f, bxT + (bxB - bxT) * 0.72f,
            h * 0.027f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 3.5f, Paint.Align.CENTER);

        // 3. Center Dojo Showcase: Glossy Cel-Shaded Clashing Duelists (Cyan Crown vs Golden Wheel Rival!)
        Bitmap heroClash = SpriteBank.getHeroClash();
        if (heroClash != null && !heroClash.isRecycled() && heroClash.getWidth() > 0) {
            float hcH = h * 0.395f;
            float hcW = hcH * ((float) heroClash.getWidth() / heroClash.getHeight());
            if (hcW > w * 0.78f) { hcW = w * 0.78f; hcH = hcW * ((float) heroClash.getHeight() / heroClash.getWidth()); }
            float breath = (float) Math.sin(animTime * 2.5f) * h * 0.008f;
            float hcCy = h * 0.445f + breath;
            S_DST.set(w * 0.5f - hcW * 0.5f, hcCy - hcH * 0.5f, w * 0.5f + hcW * 0.5f, hcCy + hcH * 0.5f);
            p.setFilterBitmap(true); p.setAlpha(255); c.drawBitmap(heroClash, null, S_DST, p);
        } else {
            drawClashingHeroDuelists(c, p, path, w, h, animTime);
        }

        // 4. Bottom Arcade Dock — Row 1: [1P DUEL / 2P / 3P / 4P] Tray (Left) + HERO [BOSS] Button (Right)
        float dockL = w * 0.10f, dockR = w * 0.90f;
        float row1T = h * 0.652f, row1B = h * 0.774f;
        float row1H = row1B - row1T;
        float trayR = w * 0.610f;
        float bossL = w * 0.626f;

        // Dark beveled recessed tray behind PLAY + 2P..4P
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xDD071222);
        tmp.set(dockL - 8f, row1T - 6f, trayR + 8f, row1B + 6f);
        c.drawRoundRect(tmp, 18f, 18f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFF1E3A5F);
        c.drawRoundRect(tmp, 18f, 18f, p);

        // Unified centered arcade buttons: big [PLAY 1P] CTA + distinct [2P] [3P] [4P] buttons (no duplicate ID!)
        float playW = (trayR - dockL) * 0.43f;
        float gap1 = w * 0.009f;
        float pcW = (trayR - dockL - playW - gap1 * 3f) / 3f;
        drawInlineArcadeBtn(c, p, tmp, sink, ID_MODE_1P, dockL, row1T, dockL + playW, row1B,
            "PLAY 1P", 0xFF0EA5E9, 0xFF7DD3FC, 0xFF0369A1, 0xFFFFFFFF, h * 0.036f, pressedBtnId == ID_MODE_1P, true);

        float cx2 = dockL + playW + gap1;
        drawInlineArcadeBtn(c, p, tmp, sink, ID_MODE_2P, cx2, row1T, cx2 + pcW, row1B,
            "2P", 0xFF22C55E, 0xFF86EFAC, 0xFF15803D, 0xFFFFFFFF, h * 0.032f, pressedBtnId == ID_MODE_2P, false);
        float cx3 = cx2 + pcW + gap1;
        drawInlineArcadeBtn(c, p, tmp, sink, ID_MODE_3P, cx3, row1T, cx3 + pcW, row1B,
            "3P", 0xFFF59E0B, 0xFFFDE047, 0xFFB45309, 0xFFFFFFFF, h * 0.032f, pressedBtnId == ID_MODE_3P, false);
        float cx4 = cx3 + pcW + gap1;
        drawInlineArcadeBtn(c, p, tmp, sink, ID_MODE_4P, cx4, row1T, cx4 + pcW, row1B,
            "4P", 0xFFEF4444, 0xFFFCA5A5, 0xFFB91C1C, 0xFFFFFFFF, h * 0.032f, pressedBtnId == ID_MODE_4P, false);

        // Fiery Crimson-Gold BOSS Hero Button (aligned height with Row 1)
        sink.add(ID_MODE_BOSS, bossL, row1T, dockR, row1B);
        boolean bossPressed = (pressedBtnId == ID_MODE_BOSS);
        c.save();
        if (bossPressed) c.scale(0.95f, 0.95f, (bossL + dockR) * 0.5f, (row1T + row1B) * 0.5f);
        int bossGlowA = (int) (40f + 22f * (float) Math.sin(animTime * 4.2f));
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x00EF4444 | (bossGlowA << 24));
        tmp.set(bossL - 5f, row1T - 5f, dockR + 5f, row1B + 5f);
        c.drawRoundRect(tmp, 18f, 18f, p);
        UiPrimitives.drawBevelButton(c, p, tmp, bossL, row1T, dockR, row1B, "",
            0xFFDC2626, 0xFFF97316, 0xFF7F1D1D, 0xFFFACC15, h * 0.045f, 1f);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFFFACC15);
        tmp.set(bossL + 2f, row1T + 2f, dockR - 2f, row1B - 2f);
        c.drawRoundRect(tmp, 14f, 14f, p);
        Bitmap bossBmp = SpriteBank.getModeBadge(3);
        float bossIconSz = row1H * 0.86f;
        float bossIconCx = bossL + (dockR - bossL) * 0.25f;
        float bossIconCy = (row1T + row1B) * 0.5f;
        if (bossBmp != null && !bossBmp.isRecycled()) {
            S_DST.set(bossIconCx - bossIconSz * 0.5f, bossIconCy - bossIconSz * 0.5f,
                      bossIconCx + bossIconSz * 0.5f, bossIconCy + bossIconSz * 0.5f);
            p.setFilterBitmap(true); p.setAlpha(255);
            c.drawBitmap(bossBmp, null, S_DST, p);
        } else {
            UiPrimitives.drawBossHelmetIcon(c, p, path, bossIconCx, bossIconCy, bossIconSz * 0.7f);
        }
        UiPrimitives.drawOutlinedText(c, p, "BOSS", bossL + (dockR - bossL) * 0.66f, bossIconCy + h * 0.018f,
            h * 0.048f, 0xFFFDE047, UiTheme.INK_DARK, 6f, Paint.Align.CENTER);
        c.restore();

        // 5. Bottom Arcade Dock — Row 2: [SURVIVAL]  [BATTLE MODE]  [MINI-GAME]
        float row2T = h * 0.798f, row2B = h * 0.880f;
        float gap2 = w * 0.016f;
        float btn2W = (dockR - dockL - gap2 * 2f) / 3f;

        // SURVIVAL (Orange + Flame Badge + Wave Pill)
        boolean survPressed = (pressedBtnId == ID_MODE_SURVIVAL);
        drawWideModeBtn(c, p, path, tmp, sink, ID_MODE_SURVIVAL, dockL, row2T, dockL + btn2W, row2B,
            "SURVIVAL", 0xFFEA580C, 0xFFFB923C, 0xFF9A3412, SpriteBank.getModeBadge(4), 10,
            survPressed, h);
        if (sWaveShort.length() > 0) {
            c.save();
            if (survPressed) c.scale(0.95f, 0.95f, dockL + btn2W * 0.5f, (row2T + row2B) * 0.5f);
            p.setStyle(Paint.Style.FILL); p.setColor(0xDD0A1628);
            tmp.set(dockL + btn2W - h * 0.068f, row2T + 5f, dockL + btn2W - 6f, row2T + h * 0.036f);
            c.drawRoundRect(tmp, 6f, 6f, p);
            UiPrimitives.drawOutlinedText(c, p, sWaveShort, (tmp.left + tmp.right) * 0.5f, tmp.bottom - 5f,
                h * 0.018f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);
            c.restore();
        }

        // BATTLE MODE (Indigo-Blue + Boxing Gloves Badge + Active Mode Pill inside top-right)
        float bmL = dockL + btn2W + gap2;
        boolean bmPressed = (pressedBtnId == ID_OPEN_BATTLEMODE);
        drawWideModeBtn(c, p, path, tmp, sink, ID_OPEN_BATTLEMODE, bmL, row2T, bmL + btn2W, row2B,
            "BATTLE MODE", 0xFF4F46E5, 0xFF818CF8, 0xFF312E81, SpriteBank.getBattleModeBadge(), 12,
            bmPressed, h);
        if (settings.battleMode != Settings.BM_CLASSIC) {
            c.save();
            if (bmPressed) c.scale(0.95f, 0.95f, bmL + btn2W * 0.5f, (row2T + row2B) * 0.5f);
            p.setStyle(Paint.Style.FILL); p.setColor(0xDD0A1628);
            tmp.set(bmL + btn2W - h * 0.145f, row2T + 5f, bmL + btn2W - 6f, row2T + h * 0.034f);
            c.drawRoundRect(tmp, 6f, 6f, p);
            UiPrimitives.drawOutlinedText(c, p, sBmStr, (tmp.left + tmp.right) * 0.5f, tmp.bottom - 5f,
                h * 0.014f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 2f, Paint.Align.CENTER);
            c.restore();
        }

        // MINI-GAME (Vivid Teal + Soccer Badge)
        float mgL = bmL + btn2W + gap2;
        drawWideModeBtn(c, p, path, tmp, sink, ID_OPEN_MINIGAMES, mgL, row2T, mgL + btn2W, row2B,
            "MINI-GAME", 0xFF0D9488, 0xFF2DD4BF, 0xFF115E59, SpriteBank.getModeBadge(5), 13,
            pressedBtnId == ID_OPEN_MINIGAMES, h);

        // Bottom-Center Proud Creator Credit Pill (safe margin above Android gesture bar)
        drawCreatorCreditBadge(c, p, tmp, w * 0.50f, h * 0.935f, h);
    }

    private static void drawInlineArcadeBtn(Canvas c, Paint p, RectF tmp, UiPrimitives.BtnSink sink,
                                            int id, float l, float t, float r, float b, String label,
                                            int topCol, int hiCol, int darkCol, int textCol,
                                            float textSz, boolean pressed, boolean glow) {
        sink.add(id, l, t, r, b);
        float ps = pressed ? 0.94f : 1f;
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, l, t, r, b, label, topCol, hiCol, darkCol, textCol, textSz, ps);
        if (glow) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.6f);
            p.setColor(0xAA7DD3FC);
            tmp.set(l + 2f, t + 2f, r - 2f, b - 2f);
            c.drawRoundRect(tmp, 12f, 12f, p);
        }
    }

    private static void drawWideModeBtn(Canvas c, Paint p, Path path, RectF tmp, UiPrimitives.BtnSink sink,
                                        int id, float l, float t, float r, float b, String label,
                                        int topCol, int hiCol, int darkCol, Bitmap badgeBmp, int fallbackKind,
                                        boolean pressed, int h) {
        sink.add(id, l, t, r, b);
        float ps = pressed ? 0.95f : 1f;
        float cx = (l + r) * 0.5f, cy = (t + b) * 0.5f;
        c.save();
        if (pressed) c.scale(ps, ps, cx, cy);
        UiPrimitives.drawBevelButton(c, p, tmp, l, t, r, b, "", topCol, hiCol, darkCol, 0xFFFFFFFF, h * 0.028f, 1f);
        float bh = b - t;
        float iconSz = bh * 0.72f;
        float iconCx = l + (r - l) * 0.20f;
        if (badgeBmp != null && !badgeBmp.isRecycled()) {
            S_DST.set(iconCx - iconSz * 0.5f, cy - iconSz * 0.5f, iconCx + iconSz * 0.5f, cy + iconSz * 0.5f);
            p.setFilterBitmap(true); p.setAlpha(255);
            c.drawBitmap(badgeBmp, null, S_DST, p);
        } else if (fallbackKind == 10) {
            UiPrimitives.drawSkullIcon(c, p, path, iconCx, cy, iconSz * 0.78f);
        } else if (fallbackKind == 12) {
            UiPrimitives.drawBoxingGlovesIcon(c, p, path, iconCx, cy, iconSz * 0.78f);
        } else {
            UiPrimitives.drawSoccerBallIcon(c, p, path, iconCx, cy, iconSz * 0.78f);
        }
        UiPrimitives.drawOutlinedText(c, p, label, l + (r - l) * 0.58f, cy + h * 0.011f,
            h * 0.028f, 0xFFFFFFFF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);
        c.restore();
    }

    /** Glossy, chunky, bold-inked clashing Cyan Crown Duelist vs Golden Dharma-Wheel Rival! */
    private static void drawClashingHeroDuelists(Canvas c, Paint p, Path path, int w, int h, float t) {
        float sc = h / 720f;
        float bobL = (float) Math.sin(t * 3.1f) * 5f * sc;
        float bobR = (float) Math.sin(t * 3.1f + 1.4f) * 5f * sc;
        float clashX = w * 0.50f, clashY = h * 0.365f + (bobL + bobR) * 0.35f;

        // Left Cyan King Crown Duelist
        float lx = w * 0.355f, ly = h * 0.455f + bobL;
        drawGlossyHeroStickman(c, p, lx, ly, sc, 1f, 0xFF22D3EE, 0xFFA5F3FC, clashX, clashY);
        UiPrimitives.drawCrownIcon(c, p, path, lx, ly - 98f * sc, 56f * sc);

        // Right Golden Mahoraga-Wheel Rival
        float rx = w * 0.645f, ry = h * 0.455f + bobR;
        drawGlossyHeroStickman(c, p, rx, ry, sc, -1f, 0xFFFACC15, 0xFFFEF08A, clashX, clashY);
        SpriteBank.drawDharmaWheel(c, p, rx, ry - 102f * sc, 64f * sc, t * 28f, 0.4f);

        // Animated Starburst Impact Clash between blades
        float pulse = 0.88f + 0.18f * (float) Math.sin(t * 14f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x4438BDF8);
        c.drawCircle(clashX, clashY, 44f * sc * pulse, p);
        p.setColor(0x66FEF08A);
        c.drawCircle(clashX, clashY, 24f * sc * pulse, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int k = 0; k < 10; k++) {
            double ang = (k * Math.PI / 5.0) + t * 1.4;
            float r1 = 10f * sc * pulse;
            float r2 = ((k % 2 == 0) ? 46f : 28f) * sc * pulse;
            p.setStrokeWidth((k % 2 == 0) ? 3.5f * sc : 2.2f * sc);
            p.setColor((k % 2 == 0) ? 0xFFFFFFFF : 0xFF7DD3FC);
            c.drawLine(clashX + (float) Math.cos(ang) * r1, clashY + (float) Math.sin(ang) * r1,
                       clashX + (float) Math.cos(ang) * r2, clashY + (float) Math.sin(ang) * r2, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(clashX, clashY, 11f * sc * pulse, p);
    }

    private static void drawGlossyHeroStickman(Canvas c, Paint p, float cx, float cy, float sc,
                                               float dir, int bodyCol, int hiCol, float bladeTipX, float bladeTipY) {
        float neckY = cy - 42f * sc, pelvY = cy + 28f * sc;
        float headY = neckY - 26f * sc, headR = 25f * sc;
        float handX = cx + dir * 56f * sc, handY = cy - 16f * sc;
        float backHandX = cx - dir * 48f * sc, backHandY = cy + 16f * sc;
        float lFootX = cx - 44f * sc, rFootX = cx + 44f * sc, footY = cy + 98f * sc;

        // Ground shadow
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55000E1A);
        c.drawOval(cx - 64f * sc, footY - 8f * sc, cx + 64f * sc, footY + 12f * sc, p);

        // Glowing clashing blade
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(15f * sc); p.setColor(0xFF080E18);
        c.drawLine(handX, handY, bladeTipX, bladeTipY, p);
        p.setStrokeWidth(8f * sc); p.setColor(bodyCol);
        c.drawLine(handX, handY, bladeTipX, bladeTipY, p);
        p.setStrokeWidth(3.5f * sc); p.setColor(0xFFFFFFFF);
        c.drawLine(handX, handY, bladeTipX, bladeTipY, p);

        // Thick #080E18 Comic Ink Outline Pass
        p.setStrokeWidth(27f * sc); p.setColor(0xFF080E18);
        c.drawLine(cx, neckY, cx, pelvY, p);
        c.drawLine(cx, neckY + 8f * sc, handX, handY, p);
        c.drawLine(cx, neckY + 8f * sc, backHandX, backHandY, p);
        c.drawLine(cx, pelvY, lFootX, footY, p);
        c.drawLine(cx, pelvY, rFootX, footY, p);

        // Vibrant Core Body Pass
        p.setStrokeWidth(18f * sc); p.setColor(bodyCol);
        c.drawLine(cx, neckY, cx, pelvY, p);
        c.drawLine(cx, neckY + 8f * sc, handX, handY, p);
        c.drawLine(cx, neckY + 8f * sc, backHandX, backHandY, p);
        c.drawLine(cx, pelvY, lFootX, footY, p);
        c.drawLine(cx, pelvY, rFootX, footY, p);

        // Glossy Cel Highlight Pass
        p.setStrokeWidth(5f * sc); p.setColor(hiCol);
        c.drawLine(cx - 3f * sc, neckY + 2f * sc, cx - 3f * sc, pelvY - 4f * sc, p);

        // Glossy Head with Ink Contour
        p.setStyle(Paint.Style.FILL); p.setColor(bodyCol);
        c.drawCircle(cx, headY, headR, p);
        p.setColor(hiCol);
        c.drawCircle(cx - 6f * sc, headY - 7f * sc, headR * 0.42f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5.5f * sc); p.setColor(0xFF080E18);
        c.drawCircle(cx, headY, headR, p);
    }
}
