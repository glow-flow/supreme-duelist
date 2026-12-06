package id.rn11.supremeduelist.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

import id.rn11.supremeduelist.content.ArenaDef;
import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;

/**
 * Renders the Supreme Duelist v4.0.7 Loadout Screen (Screenshots #4, #6, #7, #8, #9)
 * with illustrated mode thumbnails, procedural 2D arena miniature previews, 3D white dice,
 * floating side icon strip, 3P/4P tabs + partner silhouette, and glossy golden GO! button.
 */
public final class LoadoutRenderer {

    public static final int ID_SETTINGS = 111;
    public static final int ID_BACK     = 112;
    public static final int ID_PLAY     = 113;
    public static final int ID_MAP_PREV = 114;
    public static final int ID_MAP_NEXT = 115;
    public static final int ID_TEAM_YES = 116;
    public static final int ID_TEAM_FFA = 117;
    public static final int ID_TAB_S1   = 124;
    public static final int ID_TAB_S2   = 125;
    public static final int ID_TAB_S3   = 126;
    public static final int ID_TAB_S4   = 127;

    public static final int ID_P_BASE   = 300;
    public static final int ACT_WEAPON  = 0;
    public static final int ACT_SKIN    = 1;
    public static final int ACT_COLOR   = 2;
    public static final int ACT_MIX     = 3;
    public static final int ACT_RANDOM  = 4;
    public static final int ACT_ROLE    = 5;

    private static final Rect S_SRC = new Rect();
    private static final RectF S_INNER = new RectF();
    private static final Path S_CLIP = new Path();

    private static int sCachedArenaId = -1;
    private static ArenaDef sCachedArena = null;

    private LoadoutRenderer() {}

    public static void drawLoadout(Canvas c, Paint p, Path path, RectF tmp,
                                   int w, int h, float animTime,
                                   GameWorld world, Settings settings,
                                   int selectedMode, int leftTabSlot, int rightTabSlot,
                                   Bitmap thumbZombie, Bitmap thumbDouble, Bitmap thumbSoccer,
                                   UiPrimitives.BtnSink sink, int pressedBtnId) {
        // Studio Grade v3 Split Cyan-vs-Crimson Versus Setup Backdrop
        Bitmap vsBg = SpriteBank.getVersusSetupBg();
        if (vsBg != null && !vsBg.isRecycled() && vsBg.getWidth() > 0) {
            int bw = vsBg.getWidth(), bh = vsBg.getHeight();
            float sc = Math.max((float) w / bw, (float) h / bh);
            int cw = (int) (w / sc), ch = (int) (h / sc);
            int sx = (bw - cw) / 2, sy = (bh - ch) / 2;
            S_SRC.set(sx, sy, sx + cw, sy + ch);
            tmp.set(0f, 0f, w, h);
            p.setFilterBitmap(true);
            p.setAlpha(255);
            c.drawBitmap(vsBg, S_SRC, tmp, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0B1220);
            c.drawRect(0f, 0f, w, h, p);
            p.setColor(0x2800D4FF);
            c.drawCircle(w * 0.24f, h * 0.48f, h * 0.44f, p);
            p.setColor(0x28EF4444);
            c.drawCircle(w * 0.76f, h * 0.48f, h * 0.44f, p);
            p.setColor(0xFF101829);
            c.drawRect(0f, h * 0.72f, w, h, p);
        }

        // Center Hexagonal VS Emblem between left & right fighters
        {
            float vsX = w * 0.50f, vsY = h * 0.51f, vsR = h * 0.068f;
            path.reset();
            for (int k = 0; k < 6; k++) {
                double a = Math.toRadians(-90.0 + k * 60.0);
                float hx = vsX + (float) Math.cos(a) * vsR;
                float hy = vsY + (float) Math.sin(a) * vsR;
                if (k == 0) path.moveTo(hx, hy); else path.lineTo(hx, hy);
            }
            path.close();
            p.setStyle(Paint.Style.FILL); p.setColor(0xE60B1220); c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFFF59E0B); c.drawPath(path, p);
            UiPrimitives.drawOutlinedText(c, p, "VS", vsX, vsY + vsR * 0.34f,
                h * 0.044f, 0xFFFACC15, 0xFF080E18, 5f, Paint.Align.CENTER);
        }

        // Top-Left Home Icon & Top-Right Gear Icon
        float homeCx = w * 0.046f, homeCy = h * 0.075f, iconR = h * 0.044f;
        sink.add(ID_BACK, homeCx - iconR * 1.5f, homeCy - iconR * 1.5f, homeCx + iconR * 1.5f, homeCy + iconR * 1.5f);
        c.save();
        if (pressedBtnId == ID_BACK) c.scale(0.90f, 0.90f, homeCx, homeCy);
        UiPrimitives.drawHomeIcon(c, p, path, homeCx, homeCy, iconR);
        c.restore();

        float gearCx = w * 0.954f, gearCy = h * 0.075f;
        sink.add(ID_SETTINGS, gearCx - iconR * 1.5f, gearCy - iconR * 1.5f, gearCx + iconR * 1.5f, gearCy + iconR * 1.5f);
        c.save();
        if (pressedBtnId == ID_SETTINGS) c.scale(0.90f, 0.90f, gearCx, gearCy);
        UiPrimitives.drawGearIcon(c, p, gearCx, gearCy, iconR * 0.85f);
        c.restore();

        boolean multi34 = (selectedMode == GameWorld.MODE_4P || selectedMode == GameWorld.MODE_DOUBLE_TROUBLE);
        int lSlot = multi34 ? leftTabSlot : 0;
        int rSlot = multi34 ? rightTabSlot : 1;

        // Draw Left & Right Player Sides
        drawLoadoutSide(c, p, path, tmp, w, h, animTime, world, selectedMode, true, lSlot, multi34, sink, pressedBtnId);
        if (selectedMode != GameWorld.MODE_SURVIVAL || !world.fighters[1].isCpu) {
            drawLoadoutSide(c, p, path, tmp, w, h, animTime, world, selectedMode, false, rSlot, multi34, sink, pressedBtnId);
        } else {
            // Solo Survival right side: centered "None (Tap 2P)" header + dashed "+ 2P CO-OP" card
            float cxR = w * 0.745f, hw = w * 0.21f;
            float hx = cxR - hw * 0.5f;
            int roleId = ID_P_BASE + 20 + ACT_ROLE;
            boolean pr = (pressedBtnId == roleId);
            sink.add(roleId, hx, h * 0.048f, hx + hw, h * 0.74f);
            c.save();
            if (pr) c.scale(0.95f, 0.95f, cxR, h * 0.40f);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF0A2244);
            tmp.set(hx, h * 0.048f, hx + hw, h * 0.122f);
            c.drawRoundRect(tmp, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f); p.setColor(0xFF38BDF8);
            c.drawRoundRect(tmp, 10f, 10f, p);
            UiPrimitives.drawOutlinedText(c, p, "None (Tap 2P)", cxR, h * 0.096f,
                h * 0.029f, 0xFF60A5FA, UiTheme.INK_DARK, 3.5f, Paint.Align.CENTER);

            // Co-op Join Card
            p.setStyle(Paint.Style.FILL); p.setColor(0x550A2042);
            tmp.set(hx, h * 0.24f, hx + hw, h * 0.74f);
            c.drawRoundRect(tmp, 18f, 18f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0x8838BDF8);
            c.drawRoundRect(tmp, 18f, 18f, p);
            UiPrimitives.drawOutlinedText(c, p, "+", cxR, h * 0.47f, h * 0.12f, 0xFF38BDF8, UiTheme.INK_DARK, 6f, Paint.Align.CENTER);
            UiPrimitives.drawOutlinedText(c, p, "2P CO-OP", cxR, h * 0.57f, h * 0.036f, 0xFFFFFFFF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);
            UiPrimitives.drawOutlinedText(c, p, "Tap to Join", cxR, h * 0.635f, h * 0.024f, 0xFF93C5FD, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
            c.restore();
        }

        // === CENTER WHITE-BORDERED MAP / MODE PREVIEW BOX ===
        float boxW = w * 0.215f;
        float boxH = h * 0.255f;
        float boxX = (w - boxW) * 0.5f;
        float boxY = h * 0.032f;

        // Drop shadow
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.SHADOW_DEEP);
        tmp.set(boxX + 4f, boxY + 8f, boxX + boxW + 4f, boxY + boxH + 8f);
        c.drawRoundRect(tmp, 10f, 10f, p);

        // White outer frame + dark ink border
        p.setColor(0xFFFFFFFF);
        tmp.set(boxX, boxY, boxX + boxW, boxY + boxH);
        c.drawRoundRect(tmp, 8f, 8f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(UiTheme.INK_DARK);
        c.drawRoundRect(tmp, 8f, 8f, p);

        // Clipped interior
        float pad = 6f;
        S_INNER.set(boxX + pad, boxY + pad, boxX + boxW - pad, boxY + boxH - pad);
        c.save();
        S_CLIP.reset();
        S_CLIP.addRoundRect(S_INNER, 4f, 4f, Path.Direction.CW);
        c.clipPath(S_CLIP);

        String mapLabel;
        float capH = boxH * 0.21f;
        int safeArena = Math.max(0, Math.min(ArenaDef.NAMES.length - 1, world.arenaId));
        if (selectedMode == GameWorld.MODE_SURVIVAL) {
            mapLabel = "Closed Arena";
            drawSurvivalClosedMiniature(c, p, S_INNER, capH);
        } else if (selectedMode == GameWorld.MODE_SOCCER) {
            mapLabel = "Soccer";
            drawThumbOrFallback(c, p, thumbSoccer, S_INNER, 0xFF14532D);
        } else {
            mapLabel = (selectedMode == GameWorld.MODE_DOUBLE_TROUBLE)
                ? ("2v2 • " + ArenaDef.NAMES[safeArena])
                : ArenaDef.NAMES[safeArena];
            drawArenaMiniature(c, p, S_INNER, capH, safeArena, animTime);
        }

        // Bottom caption strip inside map box
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xDD0A1E3A);
        c.drawRect(S_INNER.left, S_INNER.bottom - capH, S_INNER.right, S_INNER.bottom, p);
        p.setColor(0x55FFFFFF);
        c.drawRect(S_INNER.left, S_INNER.bottom - capH, S_INNER.right, S_INNER.bottom - capH + 1.5f, p);
        float mapSz = h * 0.028f;
        p.setTextSize(mapSz);
        float mw = p.measureText(mapLabel);
        if (mw > S_INNER.width() * 0.90f && mw > 1f) mapSz *= (S_INNER.width() * 0.90f) / mw;
        UiPrimitives.drawOutlinedText(c, p, mapLabel, w * 0.5f, S_INNER.bottom - capH * 0.28f,
            mapSz, 0xFFFFFFFF, UiTheme.INK_DARK, 3.5f, Paint.Align.CENTER);
        c.restore();

        // Orange triangle arrows OUTSIDE map box so they never cover arena platforms
        if (selectedMode != GameWorld.MODE_SOCCER && selectedMode != GameWorld.MODE_SURVIVAL) {
            float ay = boxY + boxH * 0.46f;
            float arrSz = boxH * 0.105f;
            sink.add(ID_MAP_PREV, boxX - 42f, boxY + boxH * 0.18f, boxX + 8f, boxY + boxH * 0.74f);
            sink.add(ID_MAP_NEXT, boxX + boxW - 8f, boxY + boxH * 0.18f, boxX + boxW + 42f, boxY + boxH * 0.74f);

            drawOrangeArrow(c, p, path, boxX - 24f, ay, arrSz, true, pressedBtnId == ID_MAP_PREV);
            drawOrangeArrow(c, p, path, boxX + boxW + 24f, ay, arrSz, false, pressedBtnId == ID_MAP_NEXT);
        }

        // Below Map Box: Team | FFA toggle for 3P/4P only (Double Trouble is always 2v2!)
        if (multi34 && selectedMode != GameWorld.MODE_DOUBLE_TROUBLE) {
            float iconY = boxY + boxH + h * 0.068f;
            drawMiniTeamIcons(c, p, w * 0.5f, iconY, h * 0.048f, world.team2v2);

            float ty = boxY + boxH + h * 0.115f;
            float tw = boxW * 0.47f, th = h * 0.068f;
            sink.add(ID_TEAM_YES, boxX, ty, boxX + tw, ty + th);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, boxX, ty, boxX + tw, ty + th, "Team",
                world.team2v2 ? UiTheme.BTN_BLUE_TOP : 0xFF143C66,
                world.team2v2 ? UiTheme.BTN_BLUE_HI : 0xFF23568D,
                0xFF081D38, 0xFFFFFFFF, h * 0.026f, pressedBtnId == ID_TEAM_YES ? 0.93f : 1f);

            sink.add(ID_TEAM_FFA, boxX + boxW - tw, ty, boxX + boxW, ty + th);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, boxX + boxW - tw, ty, boxX + boxW, ty + th, "FFA",
                !world.team2v2 ? UiTheme.BTN_ORANGE_TOP : 0xFF143C66,
                !world.team2v2 ? UiTheme.BTN_ORANGE_HI : 0xFF23568D,
                0xFF081D38, 0xFFFFFFFF, h * 0.026f, pressedBtnId == ID_TEAM_FFA ? 0.93f : 1f);
        } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
            float by = boxY + boxH + h * 0.055f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF0A2042);
            tmp.set(boxX + 16f, by, boxX + boxW - 16f, by + h * 0.105f);
            c.drawRoundRect(tmp, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(UiTheme.ACCENT_GOLD);
            c.drawRoundRect(tmp, 10f, 10f, p);
            UiPrimitives.drawCrownIcon(c, p, path, w * 0.5f, by - 4f, h * 0.055f);
            UiPrimitives.drawOutlinedText(c, p, "BEST WAVE: " + settings.bestSurvivalWave,
                w * 0.5f, by + h * 0.068f, h * 0.026f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        }

        // Active Battle Mode reminder pill above GO!
        if (settings.battleMode != Settings.BM_CLASSIC) {
            float rpW = w * 0.19f, rpH = h * 0.046f;
            float rpL = (w - rpW) * 0.5f, rpT = h * 0.742f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xEE0A2042);
            tmp.set(rpL, rpT, rpL + rpW, rpT + rpH); c.drawRoundRect(tmp, rpH * 0.5f, rpH * 0.5f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(UiTheme.ACCENT_GOLD);
            c.drawRoundRect(tmp, rpH * 0.5f, rpH * 0.5f, p);
            UiPrimitives.drawOutlinedText(c, p, "RULE: " + Settings.BATTLE_MODE_NAMES[settings.battleMode],
                w * 0.5f, rpT + rpH * 0.70f, h * 0.020f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);
        }

        // === BOTTOM CENTER: ICONIC GLOSSY GOLDEN-YELLOW "GO!" BUTTON ===
        float pulse = 1.0f + 0.032f * (float) Math.sin(animTime * 4.8f);
        float goW = w * 0.192f;
        float goH = h * 0.142f;
        float goX = (w - goW) * 0.5f;
        float goY = h * 0.802f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x38FFD43B);
        tmp.set(goX - 7f, goY - 5f, goX + goW + 7f, goY + goH + 7f);
        c.drawRoundRect(tmp, 18f, 18f, p);
        sink.add(ID_PLAY, goX, goY, goX + goW, goY + goH);
        float goScale = (pressedBtnId == ID_PLAY) ? 0.92f : pulse;
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, goX, goY, goX + goW, goY + goH,
            "GO!", UiTheme.BTN_GOLD_TOP, UiTheme.BTN_GOLD_HI, UiTheme.BTN_GOLD_DARK,
            0xFFFFFFFF, h * 0.072f, goScale);
    }

    private static void drawSurvivalClosedMiniature(Canvas c, Paint p, RectF dst, float capH) {
        float w = dst.width(), h = dst.height() - capH;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF1A091E);
        c.drawRect(dst.left, dst.top, dst.right, dst.bottom, p);
        // Bloodmoon glow
        p.setColor(0x66DC2626);
        c.drawCircle(dst.left + w * 0.5f, dst.top + h * 0.42f, h * 0.30f, p);
        p.setColor(0x99EF4444);
        c.drawCircle(dst.left + w * 0.5f, dst.top + h * 0.42f, h * 0.20f, p);
        // Sealed perimeter walls, ceiling & solid ground floor
        float wt = Math.max(4f, w * 0.032f);
        p.setColor(0xFF1E293B);
        c.drawRect(dst.left, dst.top, dst.right, dst.top + wt, p);
        c.drawRect(dst.left, dst.top, dst.left + wt, dst.top + h, p);
        c.drawRect(dst.right - wt, dst.top, dst.right, dst.top + h, p);
        c.drawRect(dst.left, dst.top + h - wt * 1.4f, dst.right, dst.top + h, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0xFFA855F7);
        c.drawRect(dst.left + wt * 0.5f, dst.top + wt * 0.5f, dst.right - wt * 0.5f, dst.top + h - wt * 0.5f, p);
        // Wide multi-tier tactical platforms
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF475569);
        c.drawRect(dst.left + w * 0.10f, dst.top + h * 0.72f, dst.left + w * 0.32f, dst.top + h * 0.76f, p);
        c.drawRect(dst.left + w * 0.68f, dst.top + h * 0.72f, dst.left + w * 0.90f, dst.top + h * 0.76f, p);
        c.drawRect(dst.left + w * 0.36f, dst.top + h * 0.52f, dst.left + w * 0.64f, dst.top + h * 0.56f, p);
        // "NO LAVA • SEALED" top badge
        p.setColor(0xCC064E3B);
        c.drawRoundRect(dst.left + 8f, dst.top + 8f, dst.right - 8f, dst.top + 28f, 6f, 6f, p);
        UiPrimitives.drawOutlinedText(c, p, "NO LAVA • SEALED 3200", dst.centerX(), dst.top + 23f,
            13f, 0xFF4ADE80, UiTheme.INK_DARK, 2f, Paint.Align.CENTER);
    }

    private static void drawThumbOrFallback(Canvas c, Paint p, Bitmap bmp, RectF dst, int fallbackCol) {
        if (bmp != null && !bmp.isRecycled() && bmp.getWidth() > 0) {
            int bw = bmp.getWidth(), bh = bmp.getHeight();
            float da = dst.width() / Math.max(1f, dst.height());
            float ba = (float) bw / Math.max(1f, bh);
            int sl = 0, st = 0, sr = bw, sb = bh;
            if (ba > da) {
                int tw = (int) (bh * da);
                sl = (bw - tw) / 2; sr = sl + tw;
            } else {
                int th = (int) (bw / da);
                st = (bh - th) / 2; sb = st + th;
            }
            S_SRC.set(sl, st, sr, sb);
            p.setFilterBitmap(true);
            c.drawBitmap(bmp, S_SRC, dst, p);
        } else {
            p.setStyle(Paint.Style.FILL);
            p.setColor(fallbackCol);
            c.drawRect(dst, p);
        }
    }

    /** Procedural 2D cartoon miniature of the real selected ArenaDef (platforms, hazard, saws, portals!) */
    private static void drawArenaMiniature(Canvas c, Paint p, RectF dst, float capH, int arenaId, float animTime) {
        if (sCachedArena == null || sCachedArenaId != arenaId) {
            sCachedArena = ArenaDef.create(arenaId);
            sCachedArenaId = arenaId;
        }
        ArenaDef a = sCachedArena;
        float l = dst.left, t = dst.top, w = dst.width(), h = Math.max(40f, dst.height() - capH);
        float sx = w / ArenaDef.WORLD_W;
        float sy = h / ArenaDef.WORLD_H;

        // Two-tone sky
        p.setStyle(Paint.Style.FILL);
        p.setColor(a.bgTop);
        c.drawRect(l, t, l + w, t + h * 0.55f, p);
        p.setColor(a.bgBottom);
        c.drawRect(l, t + h * 0.55f, l + w, t + h, p);

        // Hazard pool at bottom (visible ABOVE caption strip!)
        int hazCol = (a.hazardType == ArenaDef.HAZ_LAVA) ? 0xFFFF5722
            : (a.hazardType == ArenaDef.HAZ_ACID ? 0xFF22C55E
            : (a.hazardType == ArenaDef.HAZ_WATER ? 0xFF0EA5E9 : 0xFF090D16));
        float hy = t + a.baseHazardY * sy;
        p.setColor(hazCol);
        c.drawRect(l, hy, l + w, t + h, p);

        // Platforms
        for (int i = 0; i < a.platforms.length; i++) {
            ArenaDef.Platform pl = a.platforms[i];
            float px = l + pl.bx * sx;
            float py = t + pl.by * sy;
            float pw = pl.w * sx;
            float ph = Math.max(4f, pl.h * sy);
            p.setStyle(Paint.Style.FILL);
            p.setColor(a.platColor);
            c.drawRect(px, py, px + pw, py + ph, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.8f);
            p.setColor(a.platBorder);
            c.drawRect(px, py, px + pw, py + ph, p);
        }

        // Saws
        for (int i = 0; i < a.saws.length; i++) {
            ArenaDef.Saw s = a.saws[i];
            float swX = l + (s.cx + (float) Math.sin(animTime * s.freq) * s.ampX * 0.4f) * sx;
            float swY = t + s.cy * sy;
            float sr = Math.max(4f, s.r * sx);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFEF4444);
            c.drawCircle(swX, swY, sr, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(0xFFFFFFFF);
            c.drawCircle(swX, swY, sr, p);
        }

        // Portals
        if (a.hasPortals) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f);
            p.setColor(0xFF00E5FF);
            c.drawCircle(l + a.portalAx * sx, t + a.portalAy * sy, 7f, p);
            p.setColor(0xFFFF8C00);
            c.drawCircle(l + a.portalBx * sx, t + a.portalBy * sy, 7f, p);
        }

        // Top-left map index badge & Top-right hazard badge
        p.setStyle(Paint.Style.FILL); p.setColor(0xBB081B36);
        c.drawRoundRect(l + 6f, t + 6f, l + 54f, t + 26f, 6f, 6f, p);
        UiPrimitives.drawOutlinedText(c, p, (arenaId + 1) + "/" + ArenaDef.NAMES.length, l + 30f, t + 21f,
            13f, 0xFFE2E8F0, UiTheme.INK_DARK, 2f, Paint.Align.CENTER);

        String hazTxt = (a.hazardType == ArenaDef.HAZ_LAVA) ? "LAVA"
            : (a.hazardType == ArenaDef.HAZ_ACID ? "ACID"
            : (a.hazardType == ArenaDef.HAZ_WATER ? "WATER" : "VOID"));
        p.setStyle(Paint.Style.FILL); p.setColor(0xCC081B36);
        c.drawRoundRect(l + w - 62f, t + 6f, l + w - 6f, t + 26f, 6f, 6f, p);
        UiPrimitives.drawOutlinedText(c, p, hazTxt, l + w - 34f, t + 21f,
            12.5f, hazCol == 0xFF090D16 ? 0xFF94A3B8 : hazCol, UiTheme.INK_DARK, 2f, Paint.Align.CENTER);
    }

    private static void drawOrangeArrow(Canvas c, Paint p, Path path, float tipX, float cy,
                                        float sz, boolean left, boolean pressed) {
        c.save();
        if (pressed) c.scale(0.86f, 0.86f, tipX, cy);
        float dir = left ? 1f : -1f;
        path.reset();
        path.moveTo(tipX, cy);
        path.lineTo(tipX + dir * sz * 1.15f, cy - sz * 0.92f);
        path.lineTo(tipX + dir * sz * 1.15f, cy + sz * 0.92f);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(pressed ? 0xFFFFCA28 : UiTheme.ACCENT_ORANGE);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.6f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(UiTheme.INK_DARK);
        c.drawPath(path, p);
        c.restore();
    }

    private static void drawMiniTeamIcons(Canvas c, Paint p, float cx, float cy, float sz, boolean team2v2) {
        p.setStyle(Paint.Style.FILL);
        int[] cols = team2v2 ? new int[]{0xFF38BDF8, 0xFF38BDF8, 0xFFFFEA00, 0xFFFFEA00}
                             : new int[]{0xFF00E5FF, 0xFFFFEA00, 0xFFFF3B5C, 0xFF22C55E};
        float sp = sz * 0.56f;
        for (int i = 0; i < 4; i++) {
            float sx = cx + (i - 1.5f) * sp + (team2v2 && i >= 2 ? sz * 0.25f : 0f) - (team2v2 && i < 2 ? sz * 0.25f : 0f);
            p.setColor(cols[i]);
            c.drawCircle(sx, cy - sz * 0.30f, sz * 0.14f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sz * 0.10f); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(sx, cy - sz * 0.14f, sx, cy + sz * 0.22f, p);
            c.drawLine(sx, cy + sz * 0.22f, sx - sz * 0.14f, cy + sz * 0.45f, p);
            c.drawLine(sx, cy + sz * 0.22f, sx + sz * 0.14f, cy + sz * 0.45f, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    private static void drawLoadoutSide(Canvas c, Paint p, Path path, RectF tmp,
                                        int w, int h, float animTime,
                                        GameWorld world, int selectedMode,
                                        boolean left, int slot, boolean multi34,
                                        UiPrimitives.BtnSink sink, int pressedBtnId) {
        Fighter f = world.fighters[slot];
        int baseId = ID_P_BASE + slot * 20;
        float cx = left ? w * 0.255f : w * 0.745f;
        float hdrW = w * 0.180f;
        float hdrX = cx - hdrW * 0.5f;

        // Top Header Bar (Single Role pill or Stick 1|2 / Stick 3|4 tabs)
        if (multi34) {
            int tabA = left ? 0 : 1;
            int tabB = left ? 2 : 3;
            int idA = left ? ID_TAB_S1 : ID_TAB_S3;
            int idB = left ? ID_TAB_S2 : ID_TAB_S4;
            float hw = hdrW * 0.485f;
            sink.add(idA, hdrX, h * 0.036f, hdrX + hw, h * 0.106f);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, hdrX, h * 0.036f, hdrX + hw, h * 0.106f,
                "Stick " + (tabA + 1),
                slot == tabA ? UiTheme.BTN_BLUE_TOP : 0xFF0A2244,
                slot == tabA ? UiTheme.BTN_BLUE_HI : 0xFF1A3A63,
                0xFF06152B, 0xFFFFFFFF, h * 0.025f, pressedBtnId == idA ? 0.93f : 1f);

            sink.add(idB, hdrX + hdrW - hw, h * 0.036f, hdrX + hdrW, h * 0.106f);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, hdrX + hdrW - hw, h * 0.036f, hdrX + hdrW, h * 0.106f,
                "Stick " + (tabB + 1),
                slot == tabB ? UiTheme.BTN_BLUE_TOP : 0xFF0A2244,
                slot == tabB ? UiTheme.BTN_BLUE_HI : 0xFF1A3A63,
                0xFF06152B, 0xFFFFFFFF, h * 0.025f, pressedBtnId == idB ? 0.93f : 1f);

            int aiIdx = Math.max(0, Math.min(Settings.AI_NAMES.length - 1, f.aiLevel));
            boolean isMhrg = (slot < world.activePlayerCount && f.isCpu && f.aiLevel == Settings.AI_MAHORAGA);
            String rLbl = (slot >= world.activePlayerCount) ? "OFF"
                : (f.isCpu ? "CPU-" + Settings.AI_NAMES[aiIdx] : "Player");
            int roleId = baseId + ACT_ROLE;
            sink.add(roleId, hdrX, h * 0.114f, hdrX + hdrW, h * 0.172f);
            p.setStyle(Paint.Style.FILL); p.setColor(isMhrg ? 0xFF2B0A18 : 0xFF0A2244);
            tmp.set(hdrX, h * 0.114f, hdrX + hdrW, h * 0.172f);
            c.drawRoundRect(tmp, 8f, 8f, p);
            UiPrimitives.drawOutlinedText(c, p, rLbl, cx, h * 0.153f, h * 0.026f,
                isMhrg ? 0xFFFDE047 : 0xFFFFEA00, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        } else {
            int aiIdx = Math.max(0, Math.min(Settings.AI_NAMES.length - 1, f.aiLevel));
            boolean isMhrg = (slot != 0 && selectedMode == GameWorld.MODE_1P && f.aiLevel == Settings.AI_MAHORAGA);
            String rLbl = (slot == 0) ? "Player"
                : (selectedMode == GameWorld.MODE_2P ? "Player"
                : (selectedMode == GameWorld.MODE_SOCCER ? (f.isCpu ? "CPU-" + Settings.AI_NAMES[aiIdx] : "Player")
                : (selectedMode == GameWorld.MODE_SURVIVAL ? "P2 Co-op" : "CPU-" + Settings.AI_NAMES[aiIdx])));
            int roleId = baseId + ACT_ROLE;
            sink.add(roleId, hdrX, h * 0.046f, hdrX + hdrW, h * 0.120f);
            p.setStyle(Paint.Style.FILL); p.setColor(isMhrg ? 0xFF2B0A18 : 0xFF0A2244);
            tmp.set(hdrX, h * 0.046f, hdrX + hdrW, h * 0.120f);
            c.drawRoundRect(tmp, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(isMhrg ? 0xFFFACC15 : 0xFF2D6CA8);
            c.drawRoundRect(tmp, 10f, 10f, p);
            UiPrimitives.drawOutlinedText(c, p, rLbl, cx, h * 0.095f, h * 0.032f,
                isMhrg ? 0xFFFDE047 : 0xFFFFEA00, UiTheme.INK_DARK, 3.5f, Paint.Align.CENTER);
        }

        // Translucent partner stickman behind in 3P/4P mode (Screenshot #7)
        if (multi34) {
            int partner = left ? (slot == 0 ? 2 : 0) : (slot == 1 ? 3 : 1);
            if (partner < world.activePlayerCount) {
                p.setAlpha(95);
                drawBigPreviewStickman(c, p, path, world.fighters[partner],
                    cx + (left ? -58f : 58f), h * 0.49f, h * 0.0019f, left ? 1f : -1f, animTime);
                p.setAlpha(255);
            }
        }

        // Ground shadow oval + HUGE crisp black-outlined Stickman preview
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x44041022);
        c.drawOval(cx - h * 0.11f, h * 0.775f, cx + h * 0.11f, h * 0.815f, p);
        drawBigPreviewStickman(c, p, path, f, cx, h * 0.50f, h * 0.00215f, left ? 1f : -1f, animTime);

        // Bottom Dark-Navy Weapon Name Pill (tappable -> opens Weapon Picker!) + 3D Dice
        float botY = h * 0.855f;
        float botH = h * 0.078f;
        int wpnPillId = baseId + ACT_WEAPON;
        sink.add(wpnPillId, hdrX, botY, hdrX + hdrW * 0.78f, botY + botH);
        c.save();
        if (pressedBtnId == wpnPillId) c.scale(0.95f, 0.95f, hdrX + hdrW * 0.39f, botY + botH * 0.5f);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF0A2244);
        tmp.set(hdrX, botY, hdrX + hdrW * 0.78f, botY + botH);
        c.drawRoundRect(tmp, 10f, 10f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0xFF2D6CA8);
        c.drawRoundRect(tmp, 10f, 10f, p);
        String wName = WeaponDef.get(f.weaponId).name;
        float wSz = h * 0.026f;
        p.setTextSize(wSz);
        float wTw = p.measureText(wName);
        if (wTw > hdrW * 0.70f && wTw > 1f) wSz *= (hdrW * 0.70f) / wTw;
        UiPrimitives.drawOutlinedText(c, p, wName,
            hdrX + hdrW * 0.39f, botY + botH * 0.66f, wSz,
            0xFFFFFFFF, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        c.restore();

        // Hero + Weapon Tag subtitle + Visible Hat Passive below weapon pill
        CharacterDef cDef = CharacterDef.get(f.charId);
        String subInfo = cDef.name + " • " + WeaponDef.get(f.weaponId).tag;
        float subSz = h * 0.018f;
        p.setTextSize(subSz);
        float subW = p.measureText(subInfo);
        if (subW > hdrW * 0.96f && subW > 1f) subSz *= (hdrW * 0.96f) / subW;
        UiPrimitives.drawOutlinedText(c, p, subInfo, hdrX + hdrW * 0.45f, botY + botH + h * 0.025f,
            subSz, 0xFF93C5FD, UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);

        String pasInfo = "PASSIVE: " + cDef.passiveDesc;
        float pasSz = h * 0.0165f;
        p.setTextSize(pasSz);
        float pasW = p.measureText(pasInfo);
        if (pasW > hdrW * 0.98f && pasW > 1f) pasSz *= (hdrW * 0.98f) / pasW;
        UiPrimitives.drawOutlinedText(c, p, pasInfo, hdrX + hdrW * 0.45f, botY + botH + h * 0.049f,
            pasSz, 0xFF86EFAC, UiTheme.INK_DARK, 2.2f, Paint.Align.CENTER);

        // Crisp 3D White Die Randomizer Button
        int randId = baseId + ACT_RANDOM;
        float dieCx = hdrX + hdrW * 0.91f;
        float dieCy = botY + botH * 0.5f;
        float dieSz = botH * 0.98f;
        sink.add(randId, dieCx - dieSz * 0.65f, dieCy - dieSz * 0.65f, dieCx + dieSz * 0.65f, dieCy + dieSz * 0.65f);
        c.save();
        if (pressedBtnId == randId) c.scale(0.88f, 0.88f, dieCx, dieCy);
        UiPrimitives.drawDiceIcon(c, p, tmp, dieCx, dieCy, dieSz);
        c.restore();

        // === OUTER EDGE FLOATING ILLUSTRATED ICON STRIP (weapon / head / color 1 / mix style) ===
        float ix = left ? w * 0.056f : w * 0.944f;
        float iy = h * 0.235f;
        float stepY = h * 0.175f;
        float hitR = h * 0.072f;
        float iconSz = h * 0.095f;

        String[] labels = { "weapon", "head", "color 1", "mix style" };
        int[] acts = { ACT_WEAPON, ACT_SKIN, ACT_COLOR, ACT_MIX };
        int[] cols = { f.color, f.color, f.color, CharacterDef.get(f.capeId).capeColor };

        for (int k = 0; k < 4; k++) {
            float cy = iy + k * stepY;
            int id = baseId + acts[k];
            sink.add(id, ix - hitR, cy - hitR, ix + hitR, cy + hitR);
            c.save();
            if (pressedBtnId == id) c.scale(0.88f, 0.88f, ix, cy);
            p.setStyle(Paint.Style.FILL); p.setColor(0xAA081B36);
            c.drawCircle(ix, cy - h * 0.008f, iconSz * 0.56f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f); p.setColor(0x55FFFFFF);
            c.drawCircle(ix, cy - h * 0.008f, iconSz * 0.56f, p);
            UiPrimitives.drawStripIcon(c, p, path, tmp, ix, cy - h * 0.008f, iconSz, k, cols[k]);
            UiPrimitives.drawOutlinedText(c, p, labels[k], ix, cy + hitR * 0.88f,
                h * 0.022f, 0xFFFFFFFF, UiTheme.INK_DARK, 3.2f, Paint.Align.CENTER);
            c.restore();
        }
    }

    private static void drawBigPreviewStickman(Canvas c, Paint p, Path path, Fighter f,
                                               float cx, float cy, float sc, float dir, float animTime) {
        float bob = (float) Math.sin(animTime * 3.2f + f.slot) * 5f * sc;

        // Cape behind stickman
        CharacterDef capeDef = CharacterDef.get(f.capeId);
        if (capeDef.hasCape) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(34f * sc);
            p.setColor(UiTheme.INK_DARK);
            c.drawLine(cx - dir * 10f * sc, cy - 32f * sc + bob, cx - dir * 56f * sc, cy + 78f * sc + bob, p);
            p.setStrokeWidth(24f * sc);
            p.setColor(capeDef.capeColor);
            c.drawLine(cx - dir * 10f * sc, cy - 32f * sc + bob, cx - dir * 56f * sc, cy + 78f * sc + bob, p);
        }

        // Bold cartoon black-outlined stickman limbs
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int pass = 0; pass < 2; pass++) {
            p.setStrokeWidth((pass == 0 ? 34f : 22f) * sc);
            p.setColor(pass == 0 ? UiTheme.INK_DARK : f.color);
            c.drawLine(cx, cy - 50f * sc + bob, cx, cy + 32f * sc + bob, p);
            c.drawLine(cx, cy + 32f * sc + bob, cx - 38f * sc, cy + 132f * sc, p);
            c.drawLine(cx, cy + 32f * sc + bob, cx + 38f * sc, cy + 132f * sc, p);
            c.drawLine(cx, cy - 34f * sc + bob, cx - dir * 52f * sc, cy + 28f * sc + bob, p);
            c.drawLine(cx, cy - 34f * sc + bob, cx + dir * 56f * sc, cy + 14f * sc + bob, p);
        }

        // Crisp Hero Head: Always prefer crisp non-AI WebP Helmet Sprite (all 36 hats + Mahoraga!)
        float headR = 34f * sc;
        float headY = cy - 88f * sc + bob;
        if (f.isCpu && f.aiLevel == Settings.AI_MAHORAGA) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(UiTheme.INK_DARK);
            c.drawCircle(cx, headY, headR + 5f * sc, p);
            p.setColor(f.color);
            c.drawCircle(cx, headY, headR, p);
            if (!SpriteBank.drawMahoragaHelm(c, p, cx, headY, headR, dir)) {
                CharacterDef.drawHead(c, p, path, f.headId, cx, headY, headR, dir, 0.5f, animTime, f.color);
            }
            SpriteBank.drawDharmaWheel(c, p, cx, headY - headR * 1.92f,
                headR * 2.75f, (animTime * 28f) % 360f, 0.85f);
        } else if (SpriteBank.getHelmet(f.headId) != null) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(UiTheme.INK_DARK);
            c.drawCircle(cx, headY, headR + 5f * sc, p);
            p.setColor(f.color);
            c.drawCircle(cx, headY, headR, p);
            SpriteBank.drawHelmetSprite(c, p, f.headId, cx, headY, headR, dir);
        } else {
            CharacterDef.drawHead(c, p, path, f.headId, cx, headY, headR,
                dir, 0.5f, animTime, f.color);
        }

        // Equipped Weapon: Always prefer crisp 4-state WebP Weapon Sprite (all 40 weapons!) with harmonic sway
        WeaponDef wd = WeaponDef.get(f.weaponId);
        float hx = cx + dir * 56f * sc;
        float hy = cy + 14f * sc + bob;
        float sway = (float) Math.sin(animTime * 2.6f + f.slot) * 0.105f; // +-6 deg harmonic wrist sway
        float aimRad = (dir > 0f ? -0.64f : (float) Math.PI + 0.64f) + sway * dir;
        float reachPx = wd.reach * sc * 1.18f;
        if (!SpriteBank.drawWeaponSprite(c, p, f.weaponId, 0, hx, hy, aimRad, reachPx)) {
            float tx = hx + (float) Math.cos(aimRad) * reachPx;
            float ty = hy + (float) Math.sin(aimRad) * reachPx;
            WeaponDef.drawWeapon(c, p, wd, hx, hy, tx, ty, sc * 1.15f, false, wd.accentColor);
        }
    }
}
