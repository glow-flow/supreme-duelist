package id.rn11.supremeduelist.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;

/**
 * Renders animated Side-Drawer 3-Column Illustrated Pickers (Weapons, Heroes, Colors — Screenshot #5)
 * and Centered Modals (Mini-Games Dual Cards — Screenshot #3, Battle Modes 4x2 Grid).
 */
public final class PickerDrawerRenderer {

    public static final int PICK_NONE       = 0;
    public static final int PICK_WEAPON     = 1;
    public static final int PICK_SKIN       = 2;
    public static final int PICK_MINIGAME   = 3;
    public static final int PICK_BATTLEMODE = 4;
    public static final int PICK_COLOR      = 5;

    public static final int ID_CLOSE_PICKER = 121;
    public static final int ID_PICKER_PAGE  = 122;
    public static final int ID_MODE_SOCCER  = 108;
    public static final int ID_MODE_DOUBLE  = 109;
    public static final int ID_GRID_BASE    = 500;

    private static final Rect S_SRC = new Rect();
    private static final RectF S_CARD = new RectF();
    private static final Path S_CLIP = new Path();

    private PickerDrawerRenderer() {}

    public static void drawPicker(Canvas c, Paint p, Path path, RectF tmp,
                                  int w, int h, float animTime, float openProgress,
                                  int pickerType, int pickerSlot, boolean pickerOnLeft, int pickerPage,
                                  GameWorld world, Settings settings,
                                  Bitmap thumbSoccer, Bitmap thumbDouble,
                                  UiPrimitives.BtnSink sink, int pressedBtnId) {
        if (pickerType == PICK_NONE || openProgress <= 0.001f) return;

        float t = Math.max(0f, Math.min(1f, openProgress));
        float inv = 1f - t;
        float ease = 1f - inv * inv * inv; // Cubic ease-out

        if (pickerType == PICK_MINIGAME) {
            drawMiniGamesModal(c, p, tmp, w, h, ease, thumbSoccer, thumbDouble, sink, pressedBtnId);
            return;
        }
        if (pickerType == PICK_BATTLEMODE) {
            drawBattleModesModal(c, p, tmp, w, h, ease, settings, sink, pressedBtnId);
            return;
        }

        // === SIDE-DRAWER 3-COLUMN ILLUSTRATED PICKER (Screenshot #5) ===
        float dw = w * 0.44f;
        float dl = pickerOnLeft ? (-dw * (1f - ease)) : (w - dw * ease);
        float dr = dl + dw;

        // Subtle scrim
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF040D1C);
        p.setAlpha((int) (80f * ease));
        c.drawRect(0f, 0f, w, h, p);
        p.setAlpha(255);

        // Drop shadow from drawer edge
        p.setColor(0x66020814);
        if (pickerOnLeft) c.drawRect(dr, 0f, dr + 14f, h, p);
        else c.drawRect(dl - 14f, 0f, dl, h, p);

        // Dark-navy panel fill
        p.setColor(UiTheme.DRAWER_BG);
        c.drawRect(dl, 0f, dr, h, p);

        // Header bar
        float hdrH = h * 0.132f;
        p.setColor(UiTheme.DRAWER_HEADER);
        c.drawRect(dl, 0f, dr, hdrH, p);
        p.setColor(0xFF22558B);
        c.drawRect(dl, hdrH - 3f, dr, hdrH, p);

        // Close X button
        float btnPad = 14f;
        float btnH = hdrH - btnPad * 2f;
        sink.add(ID_CLOSE_PICKER, dl + btnPad, btnPad, dl + btnPad + btnH * 1.15f, btnPad + btnH);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp,
            dl + btnPad, btnPad, dl + btnPad + btnH * 1.15f, btnPad + btnH,
            "X", UiTheme.BTN_RED_TOP, UiTheme.BTN_RED_HI, UiTheme.BTN_RED_DARK,
            0xFFFFFFFF, h * 0.036f, pressedBtnId == ID_CLOSE_PICKER ? 0.90f : 1f);

        int total = (pickerType == PICK_WEAPON) ? WeaponDef.ALL.length
            : (pickerType == PICK_SKIN ? CharacterDef.ALL.length : UiTheme.STICK_COLORS.length);
        int perPage = 12;
        int totalPages = Math.max(1, (total + perPage - 1) / perPage);
        int safePage = Math.max(0, Math.min(pickerPage, totalPages - 1));

        String title = (pickerType == PICK_WEAPON) ? "WEAPONS"
            : (pickerType == PICK_SKIN ? "HEROES" : "STICK COLOR");
        UiPrimitives.drawOutlinedText(c, p, title, dl + dw * 0.50f, hdrH * 0.64f,
            h * 0.036f, 0xFFFFFFFF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);

        if (totalPages > 1) {
            String pgLbl = (safePage + 1) + "/" + totalPages + (safePage == 0 ? "  >" : "  <");
            float pgW = dw * 0.24f;
            sink.add(ID_PICKER_PAGE, dr - btnPad - pgW, btnPad, dr - btnPad, btnPad + btnH);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp,
                dr - btnPad - pgW, btnPad, dr - btnPad, btnPad + btnH,
                pgLbl, UiTheme.BTN_ORANGE_TOP, UiTheme.BTN_ORANGE_HI, UiTheme.BTN_ORANGE_DARK,
                0xFFFFFFFF, h * 0.025f, pressedBtnId == ID_PICKER_PAGE ? 0.90f : 1f);
        }

        // 3-Column x 4-Row Illustrated Cards
        int cols = 3, rows = 4;
        float pad = 14f, gap = 10f;
        float gx = dl + pad, gy = hdrH + pad;
        float cw = (dw - pad * 2f - gap * (cols - 1)) / cols;
        float ch = (h - gy - pad - gap * (rows - 1)) / rows;

        Fighter cur = world.fighters[pickerSlot];
        int start = safePage * perPage;

        for (int k = 0; k < perPage; k++) {
            int idx = start + k;
            if (idx >= total) break;
            float cl = gx + (k % cols) * (cw + gap);
            float ct = gy + (k / cols) * (ch + gap);
            float cr = cl + cw, cb = ct + ch;
            int id = ID_GRID_BASE + idx;
            sink.add(id, cl, ct, cr, cb);

            boolean sel = (pickerType == PICK_WEAPON) ? (cur.weaponId == idx)
                : (pickerType == PICK_SKIN ? (cur.charId == idx) : (cur.color == UiTheme.STICK_COLORS[idx]));
            drawIllustratedCard(c, p, path, tmp, cl, ct, cr, cb, pickerType, idx, sel, pressedBtnId == id, animTime);
        }
    }

    private static void drawIllustratedCard(Canvas c, Paint p, Path path, RectF tmp,
                                            float l, float t, float r, float b,
                                            int pickerType, int idx, boolean sel, boolean pressed, float animTime) {
        float cx = (l + r) * 0.5f, cy = (t + b) * 0.5f;
        float w = r - l, h = b - t;
        float rad = 10f;
        float footerH = h * 0.22f;
        float footerT = b - footerH;

        c.save();
        if (pressed) c.scale(0.94f, 0.94f, cx, cy);

        // Card drop shadow
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55020814);
        tmp.set(l, t + 4f, r, b + 4f);
        c.drawRoundRect(tmp, rad, rad, p);

        // Clipped 2-tone sky-blue-to-steel-blue card body (Screenshot #5)
        S_CARD.set(l, t, r, b);
        c.save();
        S_CLIP.reset();
        S_CLIP.addRoundRect(S_CARD, rad, rad, Path.Direction.CW);
        c.clipPath(S_CLIP);

        p.setColor(UiTheme.TILE_SKY_TOP);
        c.drawRect(l, t, r, t + (footerT - t) * 0.52f, p);
        p.setColor(UiTheme.TILE_STEEL_BOT);
        c.drawRect(l, t + (footerT - t) * 0.52f, r, footerT, p);
        p.setColor(UiTheme.TILE_FOOTER);
        c.drawRect(l, footerT, r, b, p);

        // Center 2D Cartoon Artwork!
        float artTop = t + h * 0.22f;
        float artCy = (artTop + footerT) * 0.5f;
        float iconSz = Math.min(w * 0.78f, (footerT - artTop) * 0.92f);

        if (pickerType == PICK_WEAPON) {
            WeaponDef wd = WeaponDef.ALL[idx];
            Bitmap wBmp = SpriteBank.getWeapon(idx);
            if (wBmp != null && !wBmp.isRecycled()) {
                int cell = wBmp.getHeight();
                S_SRC.set(0, 0, cell, cell);
                float sz = Math.min(w * 0.90f, (footerT - artTop) * 1.05f);
                c.save();
                c.translate(cx, artCy);
                c.rotate(-20f);
                tmp.set(-sz * 0.5f, -sz * 0.5f, sz * 0.5f, sz * 0.5f);
                p.setFilterBitmap(true);
                p.setAlpha(255);
                c.drawBitmap(wBmp, S_SRC, tmp, p);
                c.restore();
            } else {
                WeaponDef.drawWeaponCardIcon(c, p, path, wd, cx, artCy, iconSz);
            }
            // Ability color dots in footer
            for (int a = 0; a < wd.abilityColors.length; a++) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(wd.abilityColors[a]);
                c.drawCircle(l + 14f + a * 14f, footerT + footerH * 0.5f, 4.5f, p);
            }
        } else if (pickerType == PICK_SKIN) {
            float hr = iconSz * 0.24f;
            float hy = artCy + iconSz * 0.08f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(UiTheme.INK_DARK);
            c.drawCircle(cx, hy, hr + 3f, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(cx, hy, hr, p);
            if (!SpriteBank.drawHelmetSprite(c, p, idx, cx, hy, hr, 1f)) {
                CharacterDef.drawHeroCardPortrait(c, p, path, idx, cx, artCy, iconSz, animTime);
            }
        } else {
            int col = UiTheme.STICK_COLORS[idx];
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            c.drawCircle(cx, artCy, iconSz * 0.42f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f);
            p.setColor(UiTheme.INK_DARK);
            c.drawCircle(cx, artCy, iconSz * 0.42f, p);
        }

        // Top-left crisp item name (auto-scaled)
        String nm = (pickerType == PICK_WEAPON) ? WeaponDef.ALL[idx].name
            : (pickerType == PICK_SKIN ? CharacterDef.ALL[idx].name : UiTheme.STICK_COLOR_NAMES[idx]);
        float ts = Math.min(h * 0.145f, 22f);
        p.setTextSize(ts);
        float tw = p.measureText(nm);
        if (tw > w - 14f && tw > 1f) ts *= (w - 14f) / tw;
        UiPrimitives.drawOutlinedText(c, p, nm, l + 7f, t + ts + 5f, ts,
            0xFFFFFFFF, UiTheme.INK_DARK, 2.8f, Paint.Align.LEFT);

        // Crisp Green Checkmark in footer if selected (Screenshot #5)
        if (sel) {
            float chx = r - 16f, chy = footerT + footerH * 0.5f;
            p.setStyle(Paint.Style.FILL); p.setColor(UiTheme.ACCENT_GREEN);
            c.drawCircle(chx, chy, footerH * 0.36f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFFFFFFFF);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(chx - 5f, chy, chx - 1f, chy + 4f, p);
            c.drawLine(chx - 1f, chy + 4f, chx + 6f, chy - 4f, p);
        }
        c.restore();

        // Outer border (Gold if selected, dark ink otherwise)
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sel ? 4f : 2.6f);
        p.setColor(sel ? UiTheme.ACCENT_GOLD : UiTheme.BORDER_NAVY);
        c.drawRoundRect(S_CARD, rad, rad, p);
        c.restore();
    }

    private static void drawMiniGamesModal(Canvas c, Paint p, RectF tmp, int w, int h, float ease,
                                           Bitmap thumbSoccer, Bitmap thumbDouble,
                                           UiPrimitives.BtnSink sink, int pressedBtnId) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF040D1C);
        p.setAlpha((int) (195f * ease));
        c.drawRect(0f, 0f, w, h, p);
        p.setAlpha(255);

        float pl = w * 0.16f, pt = h * 0.16f, pr = w * 0.84f, pb = h * 0.84f;
        p.setColor(UiTheme.DRAWER_BG);
        tmp.set(pl, pt, pr, pb);
        c.drawRoundRect(tmp, 18f, 18f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFFFFFFFF);
        c.drawRoundRect(tmp, 18f, 18f, p);

        UiPrimitives.drawOutlinedText(c, p, "MINI-GAMES", w * 0.5f, pt + h * 0.085f,
            h * 0.050f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 6f, Paint.Align.CENTER);

        sink.add(ID_CLOSE_PICKER, pr - w * 0.075f, pt + 14f, pr - 14f, pt + h * 0.095f);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp,
            pr - w * 0.075f, pt + 14f, pr - 14f, pt + h * 0.095f,
            "X", UiTheme.BTN_RED_TOP, UiTheme.BTN_RED_HI, UiTheme.BTN_RED_DARK,
            0xFFFFFFFF, h * 0.034f, pressedBtnId == ID_CLOSE_PICKER ? 0.90f : 1f);

        float cardT = pt + h * 0.14f, cardB = pb - 28f;
        float mid = w * 0.5f;
        Bitmap socBg = SpriteBank.getArena(100);
        Bitmap dblBg = SpriteBank.getArena(10);
        drawMiniGameCard(c, p, tmp, pl + 28f, cardT, mid - 16f, cardB,
            ID_MODE_SOCCER, "SOCCER", "Ragdoll Football", socBg != null ? socBg : thumbSoccer, 0xFF1B5E20, sink, pressedBtnId);
        drawMiniGameCard(c, p, tmp, mid + 16f, cardT, pr - 28f, cardB,
            ID_MODE_DOUBLE, "DOUBLE TROUBLE", "2v2 Tag Team Chaos", dblBg != null ? dblBg : thumbDouble, 0xFFB25E00, sink, pressedBtnId);
    }

    private static void drawMiniGameCard(Canvas c, Paint p, RectF tmp,
                                         float l, float t, float r, float b,
                                         int id, String title, String sub, Bitmap bmp, int fallback,
                                         UiPrimitives.BtnSink sink, int pressedBtnId) {
        sink.add(id, l, t, r, b);
        c.save();
        if (pressedBtnId == id) c.scale(0.95f, 0.95f, (l + r) * 0.5f, (t + b) * 0.5f);
        S_CARD.set(l, t, r, b);
        c.save();
        S_CLIP.reset();
        S_CLIP.addRoundRect(S_CARD, 14f, 14f, Path.Direction.CW);
        c.clipPath(S_CLIP);
        if (bmp != null && !bmp.isRecycled()) {
            S_SRC.set(0, 0, bmp.getWidth(), bmp.getHeight());
            p.setFilterBitmap(true);
            c.drawBitmap(bmp, S_SRC, S_CARD, p);
        } else {
            p.setStyle(Paint.Style.FILL); p.setColor(fallback);
            c.drawRect(S_CARD, p);
        }
        float banH = (b - t) * 0.28f;
        p.setStyle(Paint.Style.FILL); p.setColor(0xDD081B36);
        c.drawRect(l, b - banH, r, b, p);
        UiPrimitives.drawOutlinedText(c, p, title, (l + r) * 0.5f, b - banH * 0.48f,
            (b - t) * 0.115f, 0xFFFFFFFF, UiTheme.INK_DARK, 4.5f, Paint.Align.CENTER);
        UiPrimitives.drawOutlinedText(c, p, sub, (l + r) * 0.5f, b - banH * 0.15f,
            (b - t) * 0.068f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        c.restore();

        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFFFFFFFF);
        c.drawRoundRect(S_CARD, 14f, 14f, p);
        c.restore();
    }

    private static void drawBattleModesModal(Canvas c, Paint p, RectF tmp, int w, int h, float ease,
                                             Settings settings, UiPrimitives.BtnSink sink, int pressedBtnId) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF040D1C);
        p.setAlpha((int) (195f * ease));
        c.drawRect(0f, 0f, w, h, p);
        p.setAlpha(255);

        float pl = w * 0.12f, pt = h * 0.12f, pr = w * 0.88f, pb = h * 0.88f;
        p.setColor(UiTheme.DRAWER_BG);
        tmp.set(pl, pt, pr, pb);
        c.drawRoundRect(tmp, 18f, 18f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFFFFFFFF);
        c.drawRoundRect(tmp, 18f, 18f, p);

        UiPrimitives.drawOutlinedText(c, p, "BATTLE MODES", w * 0.5f, pt + h * 0.085f,
            h * 0.050f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 6f, Paint.Align.CENTER);

        sink.add(ID_CLOSE_PICKER, pr - w * 0.075f, pt + 14f, pr - 14f, pt + h * 0.095f);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp,
            pr - w * 0.075f, pt + 14f, pr - 14f, pt + h * 0.095f,
            "X", UiTheme.BTN_RED_TOP, UiTheme.BTN_RED_HI, UiTheme.BTN_RED_DARK,
            0xFFFFFFFF, h * 0.034f, pressedBtnId == ID_CLOSE_PICKER ? 0.90f : 1f);

        int cols = 4;
        float gx = pl + 24f, gy = pt + h * 0.15f;
        float gw = (pr - pl - 48f - 3 * 14f) / cols;
        float gh = (pb - gy - 26f - 14f) / 2f;
        for (int i = 0; i < Settings.BATTLE_MODE_NAMES.length; i++) {
            float l = gx + (i % cols) * (gw + 14f);
            float t = gy + (i / cols) * (gh + 14f);
            int id = ID_GRID_BASE + i;
            boolean sel = (settings.battleMode == i);
            sink.add(id, l, t, l + gw, t + gh);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, l, t, l + gw, t + gh,
                Settings.BATTLE_MODE_NAMES[i],
                sel ? UiTheme.BTN_GOLD_TOP : UiTheme.BTN_BLUE_TOP,
                sel ? UiTheme.BTN_GOLD_HI : UiTheme.BTN_BLUE_HI,
                sel ? UiTheme.BTN_GOLD_DARK : UiTheme.BTN_BLUE_DARK,
                0xFFFFFFFF, h * 0.028f, pressedBtnId == id ? 0.93f : 1f);
        }
    }
}
