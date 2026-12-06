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

    public static final int ID_CLOSE_PICKER   = 121;
    public static final int ID_PICKER_PAGE    = 122;
    public static final int ID_PICKER_PREV    = 134;
    public static final int ID_CLOSE_PICKER_R = 131;
    public static final int ID_PICKER_PAGE_R  = 132;
    public static final int ID_PICKER_PREV_R  = 133;
    public static final int ID_TAB_L_BASE     = 140; // 140..143
    public static final int ID_TAB_R_BASE     = 150; // 150..153
    public static final int ID_MODE_SOCCER    = 108;
    public static final int ID_MODE_DOUBLE    = 109;
    public static final int ID_GRID_BASE      = 500;
    public static final int ID_GRID_BASE_R    = 700;

    private static final String[] WPN_TABS = { "ALL", "MELEE", "SPECIAL", "NEW" };
    private static final String[] HAT_TABS = { "ALL", "OG", "NEW" };
    private static final int[] S_FILTERED = new int[48];

    public static int fillFilteredIndices(int pickerType, int catTab, int[] out) {
        int n = 0;
        if (pickerType == PICK_WEAPON) {
            for (int i = 0; i < WeaponDef.PLAYER_WEAPON_COUNT; i++) {
                if (catTab == 0
                    || (catTab == 1 && WeaponDef.ALL[i].category == WeaponDef.CAT_MELEE)
                    || (catTab == 2 && WeaponDef.ALL[i].category == WeaponDef.CAT_ANIME)
                    || (catTab == 3 && i >= 20)) {
                    out[n++] = i;
                }
            }
        } else if (pickerType == PICK_SKIN) {
            for (int i = 0; i < CharacterDef.ALL.length; i++) {
                if (catTab == 0 || (catTab == 1 && i < 16) || (catTab == 2 && i >= 16)) {
                    out[n++] = i;
                }
            }
        } else {
            for (int i = 0; i < UiTheme.STICK_COLORS.length; i++) out[n++] = i;
        }
        return n;
    }

    private static final Rect S_SRC = new Rect();
    private static final RectF S_CARD = new RectF();
    private static final Path S_CLIP = new Path();

    public static int findPageForItem(int pickerType, int catTab, int itemId, int perPage) {
        int n = fillFilteredIndices(pickerType, catTab, S_FILTERED);
        for (int i = 0; i < n; i++) { if (S_FILTERED[i] == itemId) return i / Math.max(1, perPage); }
        return 0;
    }

    private PickerDrawerRenderer() {}

    public static void drawPicker(Canvas c, Paint p, Path path, RectF tmp,
                                  int w, int h, float animTime, float openProgress,
                                  int pickerType, int pickerSlot, boolean pickerOnLeft, int pickerPage,
                                  int catTab, GameWorld world, Settings settings,
                                  Bitmap thumbSoccer, Bitmap thumbDouble,
                                  UiPrimitives.BtnSink sink, int pressedBtnId) {
        if (pickerType == PICK_NONE || openProgress <= 0.001f) return;

        float t = Math.max(0f, Math.min(1f, openProgress));
        float u = t - 1f;
        float sBack = 1.05f;
        float ease = Math.min(1.02f, 1f + u * u * ((sBack + 1f) * u + sBack)); // Crisp springy ease-out

        if (pickerType == PICK_MINIGAME) {
            drawMiniGamesModal(c, p, tmp, w, h, Math.min(1f, ease), thumbSoccer, thumbDouble, sink, pressedBtnId);
            return;
        }
        if (pickerType == PICK_BATTLEMODE) {
            drawBattleModesModal(c, p, tmp, w, h, Math.min(1f, ease), settings, sink, pressedBtnId);
            return;
        }

        // === SIDE-DRAWER 3-COLUMN ILLUSTRATED PICKER (Dual Independent + Category Tabs + Detail Strip) ===
        float dw = Math.min(w * 0.45f, h * 0.90f);
        float dl = pickerOnLeft ? (-dw * (1f - ease)) : (w - dw * ease);
        float dr = dl + dw;

        int closeId  = pickerOnLeft ? ID_CLOSE_PICKER : ID_CLOSE_PICKER_R;
        int nextId   = pickerOnLeft ? ID_PICKER_PAGE  : ID_PICKER_PAGE_R;
        int prevId   = pickerOnLeft ? ID_PICKER_PREV  : ID_PICKER_PREV_R;
        int tabBase  = pickerOnLeft ? ID_TAB_L_BASE   : ID_TAB_R_BASE;
        int gridBase = pickerOnLeft ? ID_GRID_BASE    : ID_GRID_BASE_R;

        // Drop shadow from drawer edge
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66020814);
        if (pickerOnLeft) c.drawRect(dr, 0f, dr + 14f, h, p);
        else c.drawRect(dl - 14f, 0f, dl, h, p);

        // Dark-navy panel fill
        p.setColor(UiTheme.DRAWER_BG);
        c.drawRect(dl, 0f, dr, h, p);

        // 1. Header bar (11% h)
        float hdrH = h * 0.112f;
        p.setColor(UiTheme.DRAWER_HEADER);
        c.drawRect(dl, 0f, dr, hdrH, p);
        p.setColor(0xFF22558B);
        c.drawRect(dl, hdrH - 3f, dr, hdrH, p);

        float btnPad = 10f;
        float btnH = hdrH - btnPad * 2f;
        sink.add(closeId, dl + btnPad, btnPad, dl + btnPad + btnH * 1.15f, btnPad + btnH);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp,
            dl + btnPad, btnPad, dl + btnPad + btnH * 1.15f, btnPad + btnH,
            "X", UiTheme.BTN_RED_TOP, UiTheme.BTN_RED_HI, UiTheme.BTN_RED_DARK,
            0xFFFFFFFF, h * 0.032f, pressedBtnId == closeId ? 0.90f : 1f);

        int total = fillFilteredIndices(pickerType, catTab, S_FILTERED);
        int perPage = 12;
        int totalPages = Math.max(1, (total + perPage - 1) / perPage);
        int safePage = Math.max(0, Math.min(pickerPage, totalPages - 1));

        String title = "P" + (pickerSlot + 1) + " " + ((pickerType == PICK_WEAPON) ? "WEAPONS"
            : (pickerType == PICK_SKIN ? "HATS" : "COLORS"));
        float tSz = h * 0.031f;
        p.setTextSize(tSz);
        float maxTW = dw * 0.40f;
        float tW = p.measureText(title);
        if (tW > maxTW && tW > 1f) tSz *= (maxTW / tW);
        UiPrimitives.drawOutlinedText(c, p, title, dl + dw * 0.45f, hdrH * 0.66f,
            tSz, 0xFFFFFFFF, UiTheme.INK_DARK, 3.5f, Paint.Align.CENTER);

        // Explicit < PREV and NEXT > buttons in header
        if (totalPages > 1) {
            float navW = btnH * 1.12f;
            float nxtR = dr - btnPad, nxtL = nxtR - navW;
            float prvR = nxtL - 8f, prvL = prvR - navW;
            sink.add(prevId, prvL, btnPad, prvR, btnPad + btnH);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, prvL, btnPad, prvR, btnPad + btnH,
                "<", UiTheme.BTN_BLUE_TOP, UiTheme.BTN_BLUE_HI, UiTheme.BTN_BLUE_DARK,
                0xFFFFFFFF, h * 0.028f, pressedBtnId == prevId ? 0.90f : 1f);
            sink.add(nextId, nxtL, btnPad, nxtR, btnPad + btnH);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, nxtL, btnPad, nxtR, btnPad + btnH,
                ">", UiTheme.BTN_ORANGE_TOP, UiTheme.BTN_ORANGE_HI, UiTheme.BTN_ORANGE_DARK,
                0xFFFFFFFF, h * 0.028f, pressedBtnId == nextId ? 0.90f : 1f);
        }

        // 2. Category Tabs Bar (for Weapons & Hats)
        float tabH = (pickerType == PICK_WEAPON || pickerType == PICK_SKIN) ? h * 0.068f : 0f;
        if (tabH > 0f) {
            String[] tabs = (pickerType == PICK_WEAPON) ? WPN_TABS : HAT_TABS;
            float tPad = 10f, tGap = 6f;
            float tw = (dw - tPad * 2f - tGap * (tabs.length - 1)) / tabs.length;
            float tt = hdrH + 5f, tb = hdrH + tabH - 3f;
            for (int ti = 0; ti < tabs.length; ti++) {
                float tl = dl + tPad + ti * (tw + tGap);
                int tid = tabBase + ti;
                boolean act = (catTab == ti);
                sink.add(tid, tl, tt, tl + tw, tb);
                UiPrimitives.drawCenteredBevelButton(c, p, tmp, tl, tt, tl + tw, tb,
                    tabs[ti],
                    act ? (ti == tabs.length - 1 ? UiTheme.BTN_GOLD_TOP : UiTheme.BTN_BLUE_TOP) : 0xFF0D2647,
                    act ? (ti == tabs.length - 1 ? UiTheme.BTN_GOLD_HI : UiTheme.BTN_BLUE_HI) : 0xFF1A3C66,
                    0xFF07162B, act ? 0xFFFFFFFF : 0xFF94A3B8, h * 0.020f, pressedBtnId == tid ? 0.92f : 1f);
            }
        }

        // 3. 3-Column x 4-Row Illustrated Cards
        int cols = 3, rows = 4;
        float pad = 10f, gap = 8f;
        float detailH = (pickerType == PICK_WEAPON || pickerType == PICK_SKIN) ? h * 0.135f : (totalPages > 1 ? h * 0.055f : 0f);
        float gx = dl + pad, gy = hdrH + tabH + 6f;
        float cw = (dw - pad * 2f - gap * (cols - 1)) / cols;
        float ch = (h - gy - detailH - pad - gap * (rows - 1)) / rows;

        Fighter cur = world.fighters[pickerSlot];
        int start = safePage * perPage;

        for (int k = 0; k < perPage; k++) {
            int fPos = start + k;
            if (fPos >= total) break;
            int idx = S_FILTERED[fPos];
            float cl = gx + (k % cols) * (cw + gap);
            float ct = gy + (k / cols) * (ch + gap);
            float cr = cl + cw, cb = ct + ch;
            int id = gridBase + idx;
            sink.add(id, cl, ct, cr, cb);

            boolean sel = (pickerType == PICK_WEAPON) ? (cur.weaponId == idx)
                : (pickerType == PICK_SKIN ? (cur.charId == idx) : (cur.color == UiTheme.STICK_COLORS[idx]));
            drawIllustratedCard(c, p, path, tmp, cl, ct, cr, cb, pickerType, idx, sel, pressedBtnId == id, animTime);
        }

        // 4. Bottom Detail Strip + Page Dots
        if (detailH > 0f) {
            float fl = dl + pad, fr = dr - pad, ft = h - detailH, fb = h - 6f;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF081A33);
            tmp.set(fl, ft, fr, fb); c.drawRoundRect(tmp, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(0xFF2D6CA8);
            c.drawRoundRect(tmp, 10f, 10f, p);

            if (pickerType == PICK_WEAPON) {
                WeaponDef wd = WeaponDef.get(cur.weaponId);
                UiPrimitives.drawOutlinedText(c, p, wd.name + "  •  " + wd.tag,
                    fl + 10f, ft + h * 0.036f, h * 0.022f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 2.5f, Paint.Align.LEFT);
                // 3 Crisp Stat Bars: DMG, RCH, KB
                float bY = ft + h * 0.056f, bH = h * 0.016f, bW = (fr - fl - 32f) / 3f;
                drawMiniStatBar(c, p, fl + 10f, bY, bW - 8f, bH, "DMG", wd.damage / 32f, 0xFFFF7043, h);
                drawMiniStatBar(c, p, fl + 10f + bW, bY, bW - 8f, bH, "RCH", wd.reach / 122f, 0xFF38BDF8, h);
                drawMiniStatBar(c, p, fl + 10f + bW * 2f, bY, bW - 8f, bH, "KB", wd.knockback / 980f, 0xFFA855F7, h);
            } else if (pickerType == PICK_SKIN) {
                CharacterDef cd = CharacterDef.get(cur.charId);
                UiPrimitives.drawOutlinedText(c, p, cd.name,
                    fl + 10f, ft + h * 0.038f, h * 0.024f, 0xFFFFFFFF, UiTheme.INK_DARK, 2.5f, Paint.Align.LEFT);
                UiPrimitives.drawOutlinedText(c, p, "PASSIVE: " + cd.passiveDesc,
                    fl + 10f, ft + h * 0.078f, h * 0.022f, 0xFF86EFAC, UiTheme.INK_DARK, 2.5f, Paint.Align.LEFT);
            }

            // Page indicator dots along bottom center
            if (totalPages > 1) {
                float dotY = fb - h * 0.018f;
                float dotSp = 14f;
                float startX = (fl + fr) * 0.5f - (totalPages - 1) * dotSp * 0.5f;
                for (int pi = 0; pi < totalPages; pi++) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(pi == safePage ? UiTheme.ACCENT_GOLD : 0x6694A3B8);
                    c.drawCircle(startX + pi * dotSp, dotY, pi == safePage ? 4.8f : 3.2f, p);
                }
            }
        }
    }

    private static void drawMiniStatBar(Canvas c, Paint p, float x, float y, float w, float h,
                                        String lbl, float frac, int col, int scrH) {
        float r = Math.max(0.12f, Math.min(1f, frac));
        UiPrimitives.drawOutlinedText(c, p, lbl, x, y + scrH * 0.016f, scrH * 0.016f,
            0xFFCBD5E1, UiTheme.INK_DARK, 2f, Paint.Align.LEFT);
        float bx = x + scrH * 0.044f, bw = Math.max(16f, w - scrH * 0.044f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF142B4D);
        c.drawRect(bx, y + 3f, bx + bw, y + h, p);
        p.setColor(col);
        c.drawRect(bx, y + 3f, bx + bw * r, y + h, p);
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
            // Micro DMG & Reach stat bars above footer
            float sbW = w - 20f, sbL = l + 10f, sbY = footerT - 12f;
            float dmgR = Math.max(0.15f, Math.min(1f, wd.damage / 34f));
            float rchR = Math.max(0.15f, Math.min(1f, wd.reach / 130f));
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x66081426);
            c.drawRect(sbL, sbY, sbL + sbW * 0.46f, sbY + 4f, p);
            c.drawRect(sbL + sbW * 0.54f, sbY, sbL + sbW, sbY + 4f, p);
            p.setColor(0xFFFF7043);
            c.drawRect(sbL, sbY, sbL + sbW * 0.46f * dmgR, sbY + 4f, p);
            p.setColor(0xFF38BDF8);
            c.drawRect(sbL + sbW * 0.54f, sbY, sbL + sbW * 0.54f + sbW * 0.46f * rchR, sbY + 4f, p);
            // Ability color dots in footer
            for (int a = 0; a < wd.abilityColors.length; a++) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(wd.abilityColors[a]);
                c.drawCircle(l + 14f + a * 14f, footerT + footerH * 0.5f, 4.5f, p);
            }
        } else if (pickerType == PICK_SKIN) {
            float hr = iconSz * 0.20f;
            float hy = artCy + iconSz * 0.14f;
            if (SpriteBank.getHelmet(idx) != null) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(UiTheme.INK_DARK);
                c.drawCircle(cx, hy, hr + 2.8f, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, hy, hr, p);
                SpriteBank.drawHelmetSprite(c, p, idx, cx, hy, hr, 1f);
            } else {
                CharacterDef.drawHeroCardPortrait(c, p, path, idx, cx, artCy, iconSz, animTime);
            }
            // Visible Hat Passive right inside card footer!
            String pDesc = CharacterDef.ALL[idx].passiveDesc;
            float ps = Math.min(footerH * 0.56f, 13.5f);
            float maxPW = w - (sel ? 34f : 12f);
            p.setTextSize(ps);
            float pw = p.measureText(pDesc);
            if (pw > maxPW && pw > 1f) ps *= maxPW / pw;
            UiPrimitives.drawOutlinedText(c, p, pDesc, l + 6f, footerT + footerH * 0.70f,
                ps, 0xFF86EFAC, UiTheme.INK_DARK, 2.0f, Paint.Align.LEFT);
        } else {
            int col = UiTheme.STICK_COLORS[idx];
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            c.drawCircle(cx, artCy, iconSz * 0.42f, p);
            p.setColor(0x44FFFFFF);
            c.drawCircle(cx - iconSz * 0.11f, artCy - iconSz * 0.12f, iconSz * 0.14f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f);
            p.setColor(UiTheme.INK_DARK);
            c.drawCircle(cx, artCy, iconSz * 0.42f, p);
            if (sel) {
                UiPrimitives.drawOutlinedText(c, p, "EQUIPPED", l + 10f, footerT + footerH * 0.72f,
                    Math.min(footerH * 0.55f, 13f), UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 2f, Paint.Align.LEFT);
            }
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
        c.save();
        float sc = 0.88f + 0.12f * ease;
        c.scale(sc, sc, w * 0.5f, h * 0.5f);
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
        drawMiniGameCard(c, p, tmp, pl + 28f, cardT, mid - 16f, cardB,
            ID_MODE_SOCCER, "SOCCER", "Ragdoll Football", thumbSoccer, 0xFF1B5E20, sink, pressedBtnId);
        drawMiniGameCard(c, p, tmp, mid + 16f, cardT, pr - 28f, cardB,
            ID_MODE_DOUBLE, "DOUBLE TROUBLE", "2v2 Tag Team Chaos", thumbDouble, 0xFFB25E00, sink, pressedBtnId);
        c.restore();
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
        if (bmp != null && !bmp.isRecycled() && bmp.getWidth() > 0 && bmp.getHeight() > 0) {
            int bw = bmp.getWidth(), bh = bmp.getHeight();
            float da = (r - l) / Math.max(1f, b - t);
            float ba = (float) bw / bh;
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
        c.save();
        float sc = 0.88f + 0.12f * ease;
        c.scale(sc, sc, w * 0.5f, h * 0.5f);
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

        String[] descs = {
            "Standard Duel", "1.85x Weapon Size", "Random Scale Chaos", "Shifting Gravity",
            "Super High Jump", "Hidden HP Bars", "Mirror Weapons", "Kicks Only!"
        };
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
            UiPrimitives.drawBevelButton(c, p, tmp, l, t, l + gw, t + gh, null,
                sel ? UiTheme.BTN_GOLD_TOP : UiTheme.BTN_BLUE_TOP,
                sel ? UiTheme.BTN_GOLD_HI : UiTheme.BTN_BLUE_HI,
                sel ? UiTheme.BTN_GOLD_DARK : UiTheme.BTN_BLUE_DARK,
                0xFFFFFFFF, h * 0.026f, pressedBtnId == id ? 0.93f : 1f);
            String title = Settings.BATTLE_MODE_NAMES[i];
            float tSz = h * 0.027f;
            p.setTextSize(tSz);
            float tw = p.measureText(title);
            if (tw > gw * 0.88f && tw > 1f) tSz *= (gw * 0.88f) / tw;
            UiPrimitives.drawOutlinedText(c, p, title, l + gw * 0.5f, t + gh * 0.44f,
                tSz, 0xFFFFFFFF, UiTheme.INK_DARK, 3.5f, Paint.Align.CENTER);
            UiPrimitives.drawOutlinedText(c, p, descs[i % descs.length], l + gw * 0.5f, t + gh * 0.72f,
                h * 0.019f, sel ? 0xFF0A1D38 : 0xFFE2F1FF, sel ? 0x55FFFFFF : UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);
        }
        c.restore();
    }
}
