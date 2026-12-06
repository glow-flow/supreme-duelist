package id.rn11.supremeduelist.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;

/**
 * Epic Circular Dharma Wheel Boss Selector (6 slots: MAHORAGA + 5 ??? SEALED)
 * with looming shadowed Mahoraga in the dark background (predatory claw + raised-fist idle),
 * plus Dark Solo Boss Prep Screen (spotlight ONLY on chunky player stickman).
 * 100% Zero-GC, bold #080E18 comic ink outlines, ZERO AI-slop SaaS cards.
 */
public final class BossSelectorRenderer {
    public static final int NUM_SLOTS       = 6;
    public static final int ID_BOSS_BACK    = 170;
    public static final int ID_BOSS_NEXT    = 171;
    public static final int ID_BOSS_PREV    = 172;
    public static final int ID_BOSS_ENTER   = 173; // Enter Dark Solo Boss Prep
    public static final int ID_BOSS_FIGHT   = 174; // Launch 3-Phase Boss Fight!
    public static final int ID_BOSS_SLOT_0  = 180; // 180..185

    private static final Rect  S_SRC = new Rect();
    private static final RectF S_DST = new RectF();
    private static int sBgW = -1, sBgH = -1;
    private static LinearGradient sBossBgGrad;
    private static RadialGradient sSpotGrad;

    private static int sLastBestMs = -1, sLastWins = -1, sLastLosses = -1;
    private static String sBestStr = "--:--.--";
    private static String sWlStr = "0W - 0L";

    private BossSelectorRenderer() {}

    public static float getWheelCx(int w) { return w * 0.215f; }
    public static float getWheelCy(int h) { return h * 0.495f; }
    public static float getWheelR(int h)  { return h * 0.265f; }

    private static void ensureGradients(int w, int h) {
        if (sBgW == w && sBgH == h && sBossBgGrad != null) return;
        sBgW = w; sBgH = h;
        sBossBgGrad = new LinearGradient(0f, 0f, 0f, h,
            new int[]{ 0xFF0A0612, 0xFF190A16, 0xFF0D060C },
            new float[]{ 0f, 0.55f, 1f }, Shader.TileMode.CLAMP);
        sSpotGrad = new RadialGradient(w * 0.50f, h * 0.44f, h * 0.52f,
            new int[]{ 0x5538BDF8, 0x221E3A5F, 0x00000000 },
            new float[]{ 0f, 0.52f, 1f }, Shader.TileMode.CLAMP);
    }

    public static void drawBossSelect(Canvas c, Paint p, Path path, RectF tmp,
                                      int w, int h, float animTime,
                                      float wheelAngleDeg, int selectedIdx,
                                      Settings settings,
                                      UiPrimitives.BtnSink sink, int pressedBtnId) {
        ensureGradients(w, h);

        // 1. Studio Grade v3 Shinto Shrine Backdrop
        Bitmap shrineBg = SpriteBank.getBossGauntletBg();
        if (shrineBg != null && !shrineBg.isRecycled() && shrineBg.getWidth() > 0) {
            int bw = shrineBg.getWidth(), bh = shrineBg.getHeight();
            float sc = Math.max((float) w / bw, (float) h / bh);
            int cw = (int) (w / sc), ch = (int) (h / sc);
            int sx = (bw - cw) / 2, sy = (bh - ch) / 2;
            S_SRC.set(sx, sy, sx + cw, sy + ch);
            S_DST.set(0f, 0f, w, h);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(shrineBg, S_SRC, S_DST, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setShader(sBossBgGrad);
            c.drawRect(0f, 0f, w, h, p);
            p.setShader(null);
        }

        // Drifting fiery crimson-gold embers
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 20; i++) {
            float ex = ((i * 197.3f + animTime * (14f + (i % 5) * 6f)) % w);
            float ey = h - ((i * 93.7f + animTime * (22f + (i % 4) * 9f)) % h);
            p.setColor((i % 2 == 0) ? 0x88F59E0B : 0x77EF4444);
            c.drawCircle(ex, ey, 2.4f + (i % 3) * 1.4f, p);
        }

        // 2. LOOMING DARK BACKGROUND MAHORAGA (when Slot 0 selected — hunched predatory claw + raised fist!)
        if (selectedIdx == 0) {
            drawLoomingMahoragaBackdrop(c, p, path, w, h, animTime);
        } else {
            // Mysterious dark sealed silhouette for locked bosses
            float sx = w * 0.51f, sy = h * 0.54f;
            float breath = (float) Math.sin(animTime * 1.8f) * h * 0.012f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xAA08050D);
            c.drawCircle(sx, sy - h * 0.14f + breath, h * 0.10f, p);
            c.drawOval(sx - h * 0.17f, sy - h * 0.04f + breath, sx + h * 0.17f, sy + h * 0.36f + breath, p);
            UiPrimitives.drawOutlinedText(c, p, "???", sx, sy - h * 0.10f + breath,
                h * 0.085f, 0xFF475569, 0xFF080E18, 5f, Paint.Align.CENTER);
        }

        // 3. Top Header Bar (BACK + BOSS GAUNTLET + UNLOCKED 1/6)
        float backW = w * 0.11f, backH = h * 0.068f;
        float backX = w * 0.028f, backY = h * 0.036f;
        sink.add(ID_BOSS_BACK, backX, backY, backX + backW, backY + backH);
        drawChunkyButton(c, p, tmp, backX, backY, backX + backW, backY + backH,
            0xFF334155, 0xFF1E293B, "BACK", h * 0.026f, 0xFFFFFFFF, pressedBtnId == ID_BOSS_BACK);

        float hdrW = w * 0.25f, hdrH = h * 0.068f;
        float hdrX = (w - hdrW) * 0.5f, hdrY = h * 0.032f;
        drawChunkyPlate(c, p, tmp, hdrX, hdrY, hdrX + hdrW, hdrY + hdrH, 0xFF1C1018, 0xFFF59E0B, 4f);
        UiPrimitives.drawOutlinedText(c, p, "BOSS GAUNTLET", w * 0.5f, hdrY + hdrH * 0.68f,
            h * 0.032f, 0xFFFACC15, 0xFF080E18, 4.5f, Paint.Align.CENTER);

        float cntW = w * 0.095f, cntH = h * 0.062f;
        float cntX = w - cntW - w * 0.028f, cntY = h * 0.036f;
        drawChunkyPlate(c, p, tmp, cntX, cntY, cntX + cntW, cntY + cntH, 0xFF1C1018, 0xFF475569, 3.5f);
        UiPrimitives.drawOutlinedText(c, p, "1 / 6", cntX + cntW * 0.5f, cntY + cntH * 0.68f,
            h * 0.027f, 0xFFFACC15, 0xFF080E18, 3.5f, Paint.Align.CENTER);

        // 4. LEFT SIDE: SCULPTED GEARED BRONZE-GOLD 6-SLOT BOSS GAUNTLET WHEEL (Studio Grade v3 WebP!)
        float wCx = getWheelCx(w), wCy = getWheelCy(h), wR = getWheelR(h);
        Bitmap wheelBmp = SpriteBank.getBossGauntletWheel();
        if (wheelBmp != null && !wheelBmp.isRecycled()) {
            c.save();
            c.rotate(wheelAngleDeg, wCx, wCy);
            float wDrawR = wR * 1.38f;
            S_DST.set(wCx - wDrawR, wCy - wDrawR, wCx + wDrawR, wCy + wDrawR);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(wheelBmp, null, S_DST, p);
            c.restore();
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(wR * 0.21f); p.setColor(0xFFB45309);
            c.drawCircle(wCx, wCy, wR, p);
        }

        // 6 Medallion Sockets around the wheel
        Bitmap lockedBmp = SpriteBank.getBossMedallionLocked();
        for (int i = 0; i < NUM_SLOTS; i++) {
            float angDeg = -90f + i * 60f + wheelAngleDeg;
            double rad = Math.toRadians(angDeg);
            float mx = wCx + (float) Math.cos(rad) * wR;
            float my = wCy + (float) Math.sin(rad) * wR;
            boolean isSel = (i == selectedIdx);
            float mR = isSel ? wR * 0.34f : wR * 0.245f;

            sink.add(ID_BOSS_SLOT_0 + i, mx - mR * 1.15f, my - mR * 1.15f, mx + mR * 1.15f, my + mR * 1.15f);

            if (isSel) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(i == 0 ? 0x66F59E0B : 0x4464748B);
                c.drawCircle(mx, my, mR * 1.24f, p);
            }

            if (i == 0) {
                Bitmap port = SpriteBank.getMahoragaPortrait();
                if (port != null && !port.isRecycled()) {
                    S_SRC.set(0, 0, port.getWidth(), port.getHeight());
                    S_DST.set(mx - mR, my - mR, mx + mR, my + mR);
                    p.setFilterBitmap(true); p.setAlpha(255);
                    c.drawBitmap(port, S_SRC, S_DST, p);
                }
                if (isSel) {
                    // Crisp MAHORAGA crimson-gold ribbon plate right under active medallion
                    float tagW = mR * 1.65f, tagH = h * 0.040f;
                    drawChunkyPlate(c, p, tmp, mx - tagW * 0.5f, my + mR * 0.82f, mx + tagW * 0.5f, my + mR * 0.82f + tagH,
                        0xFF991B1B, 0xFFFACC15, 2.5f);
                    UiPrimitives.drawOutlinedText(c, p, "MAHORAGA", mx, my + mR * 0.82f + tagH * 0.72f,
                        h * 0.020f, 0xFFFDE047, 0xFF080E18, 2.5f, Paint.Align.CENTER);
                }
            } else {
                if (lockedBmp != null && !lockedBmp.isRecycled()) {
                    S_DST.set(mx - mR, my - mR, mx + mR, my + mR);
                    p.setFilterBitmap(true); p.setAlpha(255);
                    c.drawBitmap(lockedBmp, null, S_DST, p);
                } else {
                    UiPrimitives.drawOutlinedText(c, p, "???", mx, my + mR * 0.25f, mR * 0.56f,
                        0xFF94A3B8, 0xFF080E18, 4f, Paint.Align.CENTER);
                }
            }
        }

        // Top Pointer Triangle + Quick Prev/Next Arrows & Hint
        float ptrY = wCy - wR - wR * 0.36f;
        path.reset();
        path.moveTo(wCx, ptrY + 18f);
        path.lineTo(wCx - 14f, ptrY - 6f);
        path.lineTo(wCx + 14f, ptrY - 6f);
        path.close();
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFACC15); c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f); p.setColor(0xFF080E18); c.drawPath(path, p);

        // Quick spin arrows below wheel
        float arrY = h * 0.905f, arrW = w * 0.055f, arrH = h * 0.062f;
        sink.add(ID_BOSS_PREV, wCx - wR * 0.92f, arrY, wCx - wR * 0.92f + arrW, arrY + arrH);
        drawChunkyButton(c, p, tmp, wCx - wR * 0.92f, arrY, wCx - wR * 0.92f + arrW, arrY + arrH,
            0xFFD97706, 0xFF92400E, "<", h * 0.032f, 0xFFFFFFFF, pressedBtnId == ID_BOSS_PREV);

        sink.add(ID_BOSS_NEXT, wCx + wR * 0.92f - arrW, arrY, wCx + wR * 0.92f, arrY + arrH);
        drawChunkyButton(c, p, tmp, wCx + wR * 0.92f - arrW, arrY, wCx + wR * 0.92f, arrY + arrH,
            0xFFD97706, 0xFF92400E, ">", h * 0.032f, 0xFFFFFFFF, pressedBtnId == ID_BOSS_NEXT);

        UiPrimitives.drawOutlinedText(c, p, "SLIDE WHEEL", wCx, arrY + arrH * 0.68f,
            h * 0.022f, 0xFFCBD5E1, 0xFF080E18, 3f, Paint.Align.CENTER);

        // 5. RIGHT SIDE: CHUNKY COMIC-INKED BOSS PLAQUE
        float cardL = w * 0.635f, cardR = w * 0.968f;
        float cardT = h * 0.155f, cardB = h * 0.745f;
        float pad = h * 0.022f;
        drawChunkyPlate(c, p, tmp, cardL, cardT, cardR, cardB, 0xE6160B14,
            selectedIdx == 0 ? 0xFFF59E0B : 0xFF475569, 5f);

        if (selectedIdx == 0) {
            if (settings.bossMahoragaBestMs != sLastBestMs) {
                sLastBestMs = settings.bossMahoragaBestMs;
                sBestStr = formatMs(sLastBestMs);
            }
            if (settings.bossMahoragaWins != sLastWins || settings.bossMahoragaLosses != sLastLosses) {
                sLastWins = settings.bossMahoragaWins;
                sLastLosses = settings.bossMahoragaLosses;
                sWlStr = sLastWins + "W - " + sLastLosses + "L";
            }

            // Subtitle Pill (perfectly centered text)
            float pillL = cardL + pad, pillR = cardL + w * 0.148f;
            float pillT = cardT + h * 0.018f, pillB = cardT + h * 0.056f;
            drawChunkyPlate(c, p, tmp, pillL, pillT, pillR, pillB, 0xFFB91C1C, 0xFF080E18, 3f);
            UiPrimitives.drawOutlinedText(c, p, "DIVINE GENERAL", (pillL + pillR) * 0.5f, pillT + (pillB - pillT) * 0.72f,
                h * 0.020f, 0xFFFFFFFF, 0xFF080E18, 2.5f, Paint.Align.CENTER);

            // CLEARED Stamp Badge
            if (settings.bossMahoragaCleared) {
                float clL = cardR - w * 0.112f, clR = cardR - pad;
                drawChunkyPlate(c, p, tmp, clL, pillT, clR, pillB, 0xFF15803D, 0xFFFACC15, 3f);
                UiPrimitives.drawOutlinedText(c, p, "CLEARED", (clL + clR) * 0.5f, pillT + (pillB - pillT) * 0.72f,
                    h * 0.020f, 0xFFFACC15, 0xFF080E18, 2.5f, Paint.Align.CENTER);
            }

            // Big Boss Title
            UiPrimitives.drawOutlinedText(c, p, "MAHORAGA", cardL + pad, cardT + h * 0.145f,
                h * 0.060f, 0xFFFACC15, 0xFF080E18, 6f, Paint.Align.LEFT);

            UiPrimitives.drawOutlinedText(c, p, "3 Phases • 220 HP • Shibuya Ruin", cardL + pad, cardT + h * 0.195f,
                h * 0.022f, 0xFFFCA5A5, 0xFF080E18, 3f, Paint.Align.LEFT);
            UiPrimitives.drawOutlinedText(c, p, "Turns the Dharma Wheel to adapt mid-fight.", cardL + pad, cardT + h * 0.232f,
                h * 0.020f, 0xFFE2E8F0, 0xFF080E18, 2.5f, Paint.Align.LEFT);

            // Compact Best Time & W/L Record boxes
            float statT = cardT + h * 0.268f, statB = cardT + h * 0.435f;
            float midX = (cardL + cardR) * 0.5f;
            float b1L = cardL + pad, b1R = midX - h * 0.008f;
            float b2L = midX + h * 0.008f, b2R = cardR - pad;
            drawChunkyPlate(c, p, tmp, b1L, statT, b1R, statB, 0xFF0E0812, 0xFFF59E0B, 3f);
            drawChunkyPlate(c, p, tmp, b2L, statT, b2R, statB, 0xFF0E0812, 0xFF38BDF8, 3f);

            UiPrimitives.drawOutlinedText(c, p, "BEST TIME", (b1L + b1R) * 0.5f, statT + h * 0.038f,
                h * 0.019f, 0xFFFACC15, 0xFF080E18, 2.5f, Paint.Align.CENTER);
            UiPrimitives.drawOutlinedText(c, p, sBestStr, (b1L + b1R) * 0.5f, statT + h * 0.105f,
                h * 0.040f, settings.bossMahoragaBestMs > 0 ? 0xFF4ADE80 : 0xFFCBD5E1, 0xFF080E18, 4f, Paint.Align.CENTER);
            if (settings.bossMahoragaBestMs == 0) {
                UiPrimitives.drawOutlinedText(c, p, "CLEAR TO RECORD", (b1L + b1R) * 0.5f, statB - h * 0.016f,
                    h * 0.015f, 0xFF64748B, 0xFF080E18, 2f, Paint.Align.CENTER);
            }

            UiPrimitives.drawOutlinedText(c, p, "W / L RECORD", (b2L + b2R) * 0.5f, statT + h * 0.038f,
                h * 0.019f, 0xFF38BDF8, 0xFF080E18, 2.5f, Paint.Align.CENTER);
            int wlCol = (settings.bossMahoragaWins > 0) ? 0xFF4ADE80 : (settings.bossMahoragaLosses > 0 ? 0xFFF87171 : 0xFFFFFFFF);
            UiPrimitives.drawOutlinedText(c, p, sWlStr, (b2L + b2R) * 0.5f, statT + h * 0.105f,
                h * 0.040f, wlCol, 0xFF080E18, 4f, Paint.Align.CENTER);

            // Phase Intel & Loadout Prep Hint strip (fills freed space cleanly)
            float intelT = statB + h * 0.016f, intelB = cardB - h * 0.018f;
            drawChunkyPlate(c, p, tmp, b1L, intelT, b2R, intelB, 0xCC110918, 0xFF334155, 2.5f);
            UiPrimitives.drawOutlinedText(c, p, "P1: 70 HP  •  P2: 75 HP  •  P3: 75 HP (+20 HP Phase Break)",
                (b1L + b2R) * 0.5f, intelT + (intelB - intelT) * 0.42f,
                h * 0.017f, 0xFFFDE047, 0xFF080E18, 2.2f, Paint.Align.CENTER);
            UiPrimitives.drawOutlinedText(c, p, "Customize Weapon & Hat in next Prep screen",
                (b1L + b2R) * 0.5f, intelT + (intelB - intelT) * 0.80f,
                h * 0.016f, 0xFF94A3B8, 0xFF080E18, 2f, Paint.Align.CENTER);

            if (settings.bossMahoragaBestMs > 0) {
                String rank = settings.bossMahoragaBestMs <= 45000 ? "S" : (settings.bossMahoragaBestMs <= 75000 ? "A" : "B");
                float rkSz = h * 0.082f, rkR = cardR - pad, rkL = rkR - rkSz, rkT = cardT + h * 0.068f, rkB = rkT + rkSz;
                drawChunkyPlate(c, p, tmp, rkL, rkT, rkR, rkB, 0xCC1E1008, 0xFFF59E0B, 3f);
                UiPrimitives.drawOutlinedText(c, p, rank, (rkL + rkR) * 0.5f, rkT + rkSz * 0.74f, h * 0.052f, 0xFFFDE047, 0xFF080E18, 4f, Paint.Align.CENTER);
            }
            float btnT = h * 0.775f, btnB = h * 0.905f, btnGap = w * 0.010f;
            float editR = cardL + (cardR - cardL - btnGap) * 0.42f, fightL = editR + btnGap;
            sink.add(ID_BOSS_ENTER, cardL, btnT, editR, btnB);
            drawChunkyButton(c, p, tmp, cardL, btnT, editR, btnB, 0xFF1E293B, 0xFF0F172A, "EDIT LOADOUT", h * 0.025f, 0xFF38BDF8, pressedBtnId == ID_BOSS_ENTER);
            sink.add(ID_BOSS_FIGHT, fightL, btnT, cardR, btnB);
            Bitmap crimBtn = SpriteBank.getBtnCrimsonSculpt();
            if (crimBtn != null && !crimBtn.isRecycled()) {
                c.save();
                if (pressedBtnId == ID_BOSS_FIGHT) c.scale(0.95f, 0.95f, (fightL + cardR) * 0.5f, (btnT + btnB) * 0.5f);
                SpriteBank.drawNineSlice(c, p, crimBtn, fightL, btnT, cardR - fightL, btnB - btnT, 44);
                UiPrimitives.drawOutlinedText(c, p, "FIGHT BOSS >>", (fightL + cardR) * 0.5f, (btnT + btnB) * 0.5f + h * 0.012f, h * 0.032f, 0xFFFFFFFF, 0xFF080E18, 4.5f, Paint.Align.CENTER);
                c.restore();
            } else {
                drawChunkyButton(c, p, tmp, fightL, btnT, cardR, btnB, 0xFFDC2626, 0xFF7F1D1D, "FIGHT BOSS >>", h * 0.032f, 0xFFFFFFFF, pressedBtnId == ID_BOSS_FIGHT);
            }
        } else {
            UiPrimitives.drawOutlinedText(c, p, "SEALED BOSS", cardL + pad, cardT + h * 0.14f,
                h * 0.056f, 0xFF94A3B8, 0xFF080E18, 5f, Paint.Align.LEFT);
            UiPrimitives.drawOutlinedText(c, p, "Slot #" + (selectedIdx + 1) + " — Coming Soon", cardL + pad, cardT + h * 0.21f,
                h * 0.026f, 0xFF64748B, 0xFF080E18, 3f, Paint.Align.LEFT);
            UiPrimitives.drawOutlinedText(c, p, "Rotate the Dharma Wheel back to MAHORAGA.", cardL + pad, cardT + h * 0.28f,
                h * 0.022f, 0xFFCBD5E1, 0xFF080E18, 2.5f, Paint.Align.LEFT);

            float btnT = h * 0.775f, btnB = h * 0.905f;
            drawChunkyButton(c, p, tmp, cardL, btnT, cardR, btnB,
                0xFF334155, 0xFF1E293B, "LOCKED", h * 0.040f, 0xFF94A3B8, false);
        }
    }

    /**
     * Draws Studio Grade v3 animated Mahoraga looming in the Boss Selector background
     * in Raka's exact video pose (leaning forward, wide grin, splayed clawed hand + raised fist-blade,
     * rotating golden 8-handled Dharma Wheel behind head, smooth breathing & subtle menace pulse).
     */
    private static void drawLoomingMahoragaBackdrop(Canvas c, Paint p, Path path, int w, int h, float t) {
        float cx = w * 0.480f;
        float cy = h * 0.545f;
        float breathY = (float) Math.sin(t * 2.2f) * h * 0.015f;
        float leanScale = 1.0f + 0.026f * (float) Math.sin(t * 2.2f - 0.5f);
        float swayX = (float) Math.sin(t * 1.1f) * w * 0.004f;

        c.save();
        // Towering rotating Golden Dharma Wheel behind Mahoraga's head
        Bitmap wheel = SpriteBank.getDharmaWheel();
        if (wheel != null && !wheel.isRecycled()) {
            c.save();
            float wy = cy - h * 0.24f + breathY * 0.65f;
            float wr = h * 0.21f;
            c.rotate(t * 18f, cx + swayX, wy);
            p.setFilterBitmap(true);
            p.setAlpha(220);
            S_DST.set(cx + swayX - wr, wy - wr, cx + swayX + wr, wy + wr);
            c.drawBitmap(wheel, null, S_DST, p);
            p.setAlpha(255);
            c.restore();
        }

        // Animated 4-Frame Mahoraga Looming Bust (Studio Grade v3 WebP!)
        Bitmap animSheet = SpriteBank.getMahoragaSelectorAnim4f();
        float bustSz = h * 0.78f * leanScale;
        if (animSheet != null && !animSheet.isRecycled() && animSheet.getHeight() > 0) {
            int cell = animSheet.getHeight();
            int nFrames = Math.max(1, animSheet.getWidth() / cell);
            int fIdx = ((int) Math.floor(t * 4.5f)) % nFrames;
            if (fIdx < 0) fIdx += nFrames;
            S_SRC.set(fIdx * cell, 0, (fIdx + 1) * cell, cell);
            S_DST.set(cx + swayX - bustSz * 0.5f, cy - bustSz * 0.46f + breathY,
                      cx + swayX + bustSz * 0.5f, cy + bustSz * 0.54f + breathY);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(animSheet, S_SRC, S_DST, p);
        } else {
            Bitmap heroBust = SpriteBank.getMahoragaSelectorBust();
            if (heroBust != null && !heroBust.isRecycled()) {
                S_DST.set(cx + swayX - bustSz * 0.5f, cy - bustSz * 0.46f + breathY,
                          cx + swayX + bustSz * 0.5f, cy + bustSz * 0.54f + breathY);
                p.setFilterBitmap(true);
                p.setAlpha(255);
                c.drawBitmap(heroBust, null, S_DST, p);
            }
        }
        c.restore();
    }

    /**
     * DARK SOLO BOSS PREP SCREEN:
     * Pitch-dark stone shrine chamber with dramatic overhead spotlight shining ONLY on the chunky player stickman.
     * ZERO boss preview on the right!
     */
    public static void drawBossPrep(Canvas c, Paint p, Path path, RectF tmp,
                                    int w, int h, float animTime,
                                    GameWorld world,
                                    UiPrimitives.BtnSink sink, int pressedBtnId) {
        ensureGradients(w, h);

        // 1. Studio Grade v3 Stone-Brick Dojo Backdrop with Overhead Cyan Spotlight & Rune Ring
        Bitmap prepBg = SpriteBank.getPrepareDojoBg();
        if (prepBg != null && !prepBg.isRecycled() && prepBg.getWidth() > 0) {
            int bw = prepBg.getWidth(), bh = prepBg.getHeight();
            float sc = Math.max((float) w / bw, (float) h / bh);
            int cw = (int) (w / sc), ch = (int) (h / sc);
            int sx = (bw - cw) / 2, sy = (bh - ch) / 2;
            S_SRC.set(sx, sy, sx + cw, sy + ch);
            S_DST.set(0f, 0f, w, h);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(prepBg, S_SRC, S_DST, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF080B12);
            c.drawRect(0f, 0f, w, h, p);
        }
        float px = w * 0.50f, py = h * 0.56f;

        // 3. CHUNKY SOLO PLAYER STICKMAN (exact Overdrive thick proportions, NO boss preview!)
        Fighter pf = world.fighters[0];
        float s = (h / 1080f) * 2.15f;
        float bob = (float) Math.sin(animTime * 3.0f) * 5f;
        drawChunkyPreviewStickman(c, p, path, pf, px, py + bob, s, animTime);

        // 4. Top-Left Back Button + Top-Center Title & Threat Sub-Pill
        float backW = w * 0.10f, backH = h * 0.068f;
        sink.add(ID_BOSS_BACK, w * 0.028f, h * 0.036f, w * 0.028f + backW, h * 0.036f + backH);
        drawChunkyButton(c, p, tmp, w * 0.028f, h * 0.036f, w * 0.028f + backW, h * 0.036f + backH,
            0xFF334155, 0xFF1E293B, "BACK", h * 0.026f, 0xFFFFFFFF, pressedBtnId == ID_BOSS_BACK);

        float hdrW = w * 0.36f, hdrH = h * 0.066f;
        drawChunkyPlate(c, p, tmp, w * 0.50f - hdrW * 0.5f, h * 0.028f, w * 0.50f + hdrW * 0.5f, h * 0.028f + hdrH,
            0xE60E1524, 0xFFF59E0B, 3.2f);
        UiPrimitives.drawOutlinedText(c, p, "PREPARE FOR MAHORAGA", w * 0.50f, h * 0.028f + hdrH * 0.68f,
            h * 0.031f, 0xFFFACC15, 0xFF080E18, 4f, Paint.Align.CENTER);
        drawChunkyPlate(c, p, tmp, w * 0.36f, h * 0.106f, w * 0.64f, h * 0.146f, 0xCC7F1D1D, 0xFFEF4444, 2f);
        UiPrimitives.drawOutlinedText(c, p, "DIVINE GENERAL • 3 PHASES • 220 HP", w * 0.50f, h * 0.134f,
            h * 0.019f, 0xFFFEE2E2, 0xFF080E18, 2.5f, Paint.Align.CENTER);

        // 5. Left Side: High-Contrast WEAPON / HAT / COLOR Selector Buttons
        float dockL = w * 0.032f, dockR = w * 0.275f;
        float btnH = h * 0.138f, gap = h * 0.035f;
        float y0 = h * 0.24f;
        WeaponDef wd = WeaponDef.get(pf.weaponId);
        CharacterDef cd = CharacterDef.get(pf.charId);

        int idWpn = LoadoutRenderer.ID_P_BASE + LoadoutRenderer.ACT_WEAPON;
        sink.add(idWpn, dockL, y0, dockR, y0 + btnH);
        drawPrepDockItem(c, p, tmp, dockL, y0, dockR, y0 + btnH, 0xFF38BDF8, 0xFF38BDF8, "WEAPON", wd.name, false, pressedBtnId == idWpn);

        float y1 = y0 + btnH + gap;
        int idHat = LoadoutRenderer.ID_P_BASE + LoadoutRenderer.ACT_SKIN;
        sink.add(idHat, dockL, y1, dockR, y1 + btnH);
        drawPrepDockItem(c, p, tmp, dockL, y1, dockR, y1 + btnH, 0xFFFACC15, 0xFFFACC15, "HAT", cd.name, false, pressedBtnId == idHat);

        float y2 = y1 + btnH + gap;
        int idCol = LoadoutRenderer.ID_P_BASE + LoadoutRenderer.ACT_COLOR;
        sink.add(idCol, dockL, y2, dockR, y2 + btnH);
        drawPrepDockItem(c, p, tmp, dockL, y2, dockR, y2 + btnH, 0xFF38BDF8, pf.color, "COLOR", "Tap to Change", true, pressedBtnId == idCol);

        // 6. Bottom-Right: Heavy Crimson-Gold FIGHT! Button
        float fL = w * 0.72f, fR = w * 0.96f, fT = h * 0.77f, fB = h * 0.92f;
        sink.add(ID_BOSS_FIGHT, fL, fT, fR, fB);
        drawChunkyButton(c, p, tmp, fL, fT, fR, fB,
            0xFFEF4444, 0xFF991B1B, "FIGHT!", h * 0.056f, 0xFFFACC15, pressedBtnId == ID_BOSS_FIGHT);
    }

    private static void drawChunkyPreviewStickman(Canvas c, Paint p, Path path, Fighter f,
                                                  float cx, float cy, float s, float t) {
        float headR = 23f * s;
        float neckY = cy - 30f * s, pelvY = cy + 20f * s;
        float lFootX = cx - 22f * s, rFootX = cx + 22f * s, footY = cy + 72f * s;
        float lHandX = cx - 44f * s, lHandY = cy + 12f * s;
        float rHandX = cx + 44f * s, rHandY = cy + 4f * s;
        float limbW = 13.5f * s;

        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        // Thick #080E18 Ink Outline Pass
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(limbW + 7.5f * s);
        p.setColor(0xFF080E18);
        c.drawLine(cx, neckY, cx, pelvY, p);
        c.drawLine(cx, neckY + 4f * s, lHandX, lHandY, p);
        c.drawLine(cx, neckY + 4f * s, rHandX, rHandY, p);
        c.drawLine(cx, pelvY, lFootX, footY, p);
        c.drawLine(cx, pelvY, rFootX, footY, p);

        // Solid Chunky Color Fill Pass
        p.setStrokeWidth(limbW);
        p.setColor(f.color);
        c.drawLine(cx, neckY, cx, pelvY, p);
        c.drawLine(cx, neckY + 4f * s, lHandX, lHandY, p);
        c.drawLine(cx, neckY + 4f * s, rHandX, rHandY, p);
        c.drawLine(cx, pelvY, lFootX, footY, p);
        c.drawLine(cx, pelvY, rFootX, footY, p);

        // Head + Helmet
        float headY = neckY - headR * 0.92f;
        p.setStyle(Paint.Style.FILL); p.setColor(f.color); c.drawCircle(cx, headY, headR, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4.5f * s); p.setColor(0xFF080E18); c.drawCircle(cx, headY, headR, p);
        if (!SpriteBank.drawHelmetSprite(c, p, f.headId, cx, headY, headR, 1f)) {
            CharacterDef.drawHead(c, p, path, f.headId, cx, headY, headR, 1f, 1f, t, f.color);
        }

        // Equipped Weapon
        WeaponDef wd = WeaponDef.get(f.weaponId);
        float reach = wd.reach * s * 0.92f;
        if (!SpriteBank.drawWeaponSprite(c, p, f.weaponId, 0, rHandX, rHandY, -0.45f, reach)) {
            WeaponDef.drawWeapon(c, p, wd, rHandX, rHandY,
                rHandX + (float) Math.cos(-0.45f) * reach, rHandY + (float) Math.sin(-0.45f) * reach,
                s, false, wd.accentColor);
        }
    }

    private static void drawPrepDockItem(Canvas c, Paint p, RectF tmp,
                                         float l, float t, float r, float b,
                                         int accent, int swatchCol, String label, String value,
                                         boolean showSwatch, boolean pressed) {
        c.save();
        if (pressed) c.scale(0.96f, 0.96f, (l + r) * 0.5f, (t + b) * 0.5f);
        drawChunkyPlate(c, p, tmp, l, t, r, b, 0xE6151E30, 0xFF334155, 3.5f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(accent);
        tmp.set(l + 4f, t + 6f, l + 13f, b - 6f);
        c.drawRoundRect(tmp, 4f, 4f, p);
        float h = b - t;
        float textX = l + 28f;
        UiPrimitives.drawOutlinedText(c, p, label, textX, t + h * 0.40f,
            h * 0.24f, 0xFFFFFFFF, 0xFF080E18, 3f, Paint.Align.LEFT);
        if (showSwatch) {
            float swL = textX, swT = t + h * 0.55f, swR = textX + h * 0.34f, swB = t + h * 0.82f;
            p.setStyle(Paint.Style.FILL); p.setColor(swatchCol);
            tmp.set(swL, swT, swR, swB); c.drawRoundRect(tmp, 6f, 6f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0xFFFFFFFF);
            c.drawRoundRect(tmp, 6f, 6f, p);
            UiPrimitives.drawOutlinedText(c, p, value, swR + 10f, t + h * 0.77f,
                h * 0.21f, 0xFF7DD3FC, 0xFF080E18, 2.5f, Paint.Align.LEFT);
        } else {
            UiPrimitives.drawOutlinedText(c, p, value, textX, t + h * 0.78f,
                h * 0.22f, accent, 0xFF080E18, 2.5f, Paint.Align.LEFT);
        }
        UiPrimitives.drawOutlinedText(c, p, ">", r - 24f, t + h * 0.62f,
            h * 0.32f, 0xFFCBD5E1, 0xFF080E18, 2.5f, Paint.Align.CENTER);
        c.restore();
    }

    private static void drawChunkyPlate(Canvas c, Paint p, RectF tmp,
                                        float l, float t, float r, float b,
                                        int fill, int border, float strokeW) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        tmp.set(l + 4f, t + 6f, r + 4f, b + 6f);
        c.drawRoundRect(tmp, 14f, 14f, p);
        p.setColor(fill);
        tmp.set(l, t, r, b);
        c.drawRoundRect(tmp, 14f, 14f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(strokeW);
        p.setColor(border);
        c.drawRoundRect(tmp, 14f, 14f, p);
    }

    private static void drawChunkyButton(Canvas c, Paint p, RectF tmp,
                                         float l, float t, float r, float b,
                                         int topCol, int lipCol, String text, float textSz,
                                         int textCol, boolean pressed) {
        c.save();
        if (pressed) c.translate(0f, 4f);
        // 3D bottom lip
        p.setStyle(Paint.Style.FILL);
        p.setColor(lipCol);
        tmp.set(l, t + 6f, r, b + 6f);
        c.drawRoundRect(tmp, 14f, 14f, p);
        p.setColor(topCol);
        tmp.set(l, t, r, b);
        c.drawRoundRect(tmp, 14f, 14f, p);
        // Top highlight strip
        p.setColor(0x33FFFFFF);
        tmp.set(l + 6f, t + 4f, r - 6f, t + (b - t) * 0.36f);
        c.drawRoundRect(tmp, 10f, 10f, p);
        // Thick ink border
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.5f);
        p.setColor(0xFF080E18);
        tmp.set(l, t, r, b);
        c.drawRoundRect(tmp, 14f, 14f, p);
        UiPrimitives.drawOutlinedText(c, p, text, (l + r) * 0.5f, (t + b) * 0.5f + textSz * 0.34f,
            textSz, textCol, 0xFF080E18, 4.5f, Paint.Align.CENTER);
        c.restore();
    }

    private static String formatMs(int ms) {
        if (ms <= 0) return "--:--.--";
        int totalSec = ms / 1000;
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        int cs = (ms % 1000) / 10;
        return String.format("%02d:%02d.%02d", mins, secs, cs);
    }
}
