package id.rn11.supremeduelist.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;

/**
 * High-polish 10x In-Game HUD & Overlays (Gallery-faithful Supreme Duelist layout):
 * - Top-Left Corner: Pause / Play rounded-square button with crisp white border
 * - Top-Right Corner: Loadout + Home rounded-square buttons (always accessible, top Z-order)
 * - Center Round-End Plate: Crown + Winner/Wave header + Stat Pill + SINGLE BIG HERO REMATCH button
 * - Premium Survival Upgrade Modal with 3-Layer Anti-Accidental-Tap Shield
 * - Off-screen directional indicators + 72% skill-release joystick threshold ring
 */
public final class GameplayHudRenderer {

    public static final int ID_PAUSE    = 118;
    public static final int ID_REMATCH  = 119;
    public static final int ID_RESUME   = 120;
    public static final int ID_BACK     = 112;
    public static final int ID_LOADOUT  = 128;
    public static final int ID_UPG_BASE = 160;

    private GameplayHudRenderer() {}

    public static void drawGameplayOverlays(Canvas c, Paint p, Path path, RectF tmp,
                                            int w, int h, float animTime,
                                            GameWorld world, Settings settings, boolean paused,
                                            int[] joyPid, float[] joyBaseX, float[] joyBaseY,
                                            float[] joyKnobX, float[] joyKnobY,
                                            float[] hudLagHp,
                                            UiPrimitives.BtnSink sink, int pressedBtnId) {
        drawGameplayOverlays(c, p, path, tmp, w, h, 0f, 0f, animTime, world, settings, paused,
            joyPid, joyBaseX, joyBaseY, joyKnobX, joyKnobY, hudLagHp, sink, pressedBtnId);
    }

    public static void drawGameplayOverlays(Canvas c, Paint p, Path path, RectF tmp,
                                            int w, int h, float safeLeft, float safeRight, float animTime,
                                            GameWorld world, Settings settings, boolean paused,
                                            int[] joyPid, float[] joyBaseX, float[] joyBaseY,
                                            float[] joyKnobX, float[] joyKnobY,
                                            float[] hudLagHp,
                                            UiPrimitives.BtnSink sink, int pressedBtnId) {
        float padL = Math.max(w * 0.018f, safeLeft + 12f);
        float padR = Math.max(w * 0.018f, safeRight + 12f);
        float btnSz = h * 0.088f;
        float btnGap = h * 0.016f;
        float topY = h * 0.022f;
        float leftSafeX = padL + btnSz + h * 0.018f;
        float rightSafeX = w - padR - (btnSz * 2f + btnGap) - h * 0.018f;

        if (settings.battleMode != Settings.BM_NO_HEALTH_BAR) {
            drawCornerHud(c, p, path, tmp, w, h, padL, padR, leftSafeX, rightSafeX, topY, btnSz,
                animTime, world, settings, hudLagHp);
        }

        if (!paused && !world.waitingUpgrade && !world.roundOver) {
            drawOffscreenIndicators(c, p, path, tmp, w, h, animTime, world);
        }

        boolean roundEndVisible = world.roundOver && world.roundEndTimer > 0.35f;
        if (!(paused || world.waitingUpgrade || roundEndVisible)) {
            drawJoysticks(c, p, path, tmp, w, h, animTime, world, settings, joyPid, joyBaseX, joyBaseY, joyKnobX, joyKnobY);
        }

        // 4b. Wave 2 Soulsborne Bottom-Center Boss HP + White Lag Bar + Posture Bar + 0.90s Slash Banner
        if (world.gameMode == GameWorld.MODE_BOSS_FIGHT && world.fighters[1].active) {
            Fighter boss = world.fighters[1];
            Fighter p1 = world.fighters[0];
            if (p1.active && p1.alive && p1.maxHp > 1f && (p1.hp / p1.maxHp) < 0.25f) {
                int vigA = (int) (42f + 26f * Math.sin(animTime * 8f));
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.min(w, h) * 0.045f);
                p.setColor((vigA << 24) | 0xDC2626); c.drawRect(0f, 0f, w, h, p);
            }
            float plateW = w * 0.58f, plateL = (w - plateW) * 0.5f, plateR = plateL + plateW;
            float plateH = h * 0.112f, plateB = h * 0.972f, plateT = plateB - plateH;
            android.graphics.Bitmap obsPanel = SpriteBank.getPanelObsidianGold();
            if (!SpriteBank.drawNineSlice(c, p, obsPanel, plateL, plateT, plateW, plateH, 36)) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xEA090D16);
                tmp.set(plateL, plateT, plateR, plateB); c.drawRoundRect(tmp, 12f, 12f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.8f); p.setColor(0xFFF59E0B);
                c.drawRoundRect(tmp, 12f, 12f, p);
            }
            SpriteBank.drawDharmaWheel(c, p, plateL + plateH * 0.52f, plateT + plateH * 0.50f, plateH * 0.72f, boss.mahoragaWheelDeg, boss.mahoragaAdaptCharge);
            float barL = plateL + plateH * 1.02f, barR = plateR - 16f, barW = barR - barL;
            float barH = plateH * 0.27f, barT = plateT + plateH * 0.42f;
            float totalHpLeft = Math.max(0f, boss.hp) + (world.bossPhase == 1 ? 150f : (world.bossPhase == 2 ? 75f : 0f));
            float lagHpLeft = (hudLagHp != null && hudLagHp.length > 1 && Float.isFinite(hudLagHp[1])) ? hudLagHp[1] : totalHpLeft;
            String stSuffix = (boss.bossStateName != null && boss.bossStateName.length() > 0) ? (" [" + boss.bossStateName + "]") : "";
            UiPrimitives.drawOutlinedText(c, p, "MAHORAGA • P" + world.bossPhase + stSuffix, barL, plateT + plateH * 0.31f, h * 0.020f, 0xFFFEF08A, 0xFF080E18, 3f, Paint.Align.LEFT);
            UiPrimitives.drawOutlinedText(c, p, ((int) Math.ceil(totalHpLeft)) + " / 220 HP", barR, plateT + plateH * 0.31f, h * 0.020f, 0xFFFFFFFF, 0xFF080E18, 3f, Paint.Align.RIGHT);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF090D16);
            tmp.set(barL, barT, barR, barT + barH); c.drawRoundRect(tmp, 6f, 6f, p);
            float frac = Math.max(0f, Math.min(1f, totalHpLeft / 220f));
            float lagFrac = Math.max(frac, Math.min(1f, lagHpLeft / 220f));
            if (lagFrac > frac + 0.004f) {
                p.setColor(0xFFFFFFFF); tmp.set(barL + 2f, barT + 2f, barL + 2f + (barW - 4f) * lagFrac, barT + barH - 2f); c.drawRoundRect(tmp, 4f, 4f, p);
            }
            if (frac > 0.002f) {
                p.setColor((world.bossPhase == 3) ? 0xFFDC2626 : (world.bossPhase == 2 ? 0xFFEA580C : 0xFFE11D48));
                tmp.set(barL + 2f, barT + 2f, barL + 2f + (barW - 4f) * frac, barT + barH - 2f); c.drawRoundRect(tmp, 4f, 4f, p);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setColor(0xFFFDE047);
            float d1 = barL + barW * (75f / 220f), d2 = barL + barW * (150f / 220f);
            c.drawLine(d1, barT, d1, barT + barH, p); c.drawLine(d2, barT, d2, barT + barH, p);
            float posT = barT + barH + 5f, posH = Math.max(5f, plateH * 0.13f);
            float posFrac = Math.max(0f, Math.min(1f, boss.bossPosture / Math.max(1f, boss.bossMaxPosture)));
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF1E293B);
            tmp.set(barL, posT, barR, posT + posH); c.drawRoundRect(tmp, posH * 0.5f, posH * 0.5f, p);
            if (posFrac > 0.01f) {
                p.setColor(boss.bossStaggered ? 0xFFEF4444 : 0xFFF59E0B);
                tmp.set(barL, posT, barL + barW * posFrac, posT + posH); c.drawRoundRect(tmp, posH * 0.5f, posH * 0.5f, p);
            }
            if (world.bossPhaseBannerTimer > 0f && world.bossPhaseBannerText != null && world.bossPhaseBannerText.length() > 0) {
                float alphaF = Math.min(1f, world.bossPhaseBannerTimer * 2.5f);
                c.save(); c.translate(w * 0.5f, h * 0.44f); c.rotate(-6.5f);
                p.setStyle(Paint.Style.FILL); p.setColor(((int) (alphaF * 220f) << 24) | 0x991B1B);
                c.drawRect(-w * 0.7f, -h * 0.075f, w * 0.7f, h * 0.075f, p);
                p.setColor(((int) (alphaF * 255f) << 24) | 0xF59E0B);
                c.drawRect(-w * 0.7f, -h * 0.080f, w * 0.7f, -h * 0.070f, p);
                c.drawRect(-w * 0.7f,  h * 0.070f, w * 0.7f,  h * 0.080f, p);
                UiPrimitives.drawOutlinedText(c, p, world.bossPhaseBannerText, 0f, h * 0.022f, h * 0.056f, 0xFFFEF08A, 0xFF080E18, 6f, Paint.Align.CENTER);
                c.restore();
            }
        }

        if (paused) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xC0061626);
            c.drawRect(0f, 0f, w, h, p);
            float ml = w * 0.31f, mt = h * 0.14f, mr = w * 0.69f, mb = h * 0.86f;
            p.setColor(UiTheme.ROUND_PLATE_BG);
            tmp.set(ml, mt, mr, mb);
            c.drawRoundRect(tmp, 24f, 24f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFFFFFFFF);
            c.drawRoundRect(tmp, 24f, 24f, p);

            UiPrimitives.drawOutlinedText(c, p, "PAUSED", w * 0.5f, mt + h * 0.11f,
                h * 0.062f, 0xFFFFFFFF, UiTheme.INK_DARK, 8f, Paint.Align.CENTER);

            sink.add(ID_RESUME, w * 0.36f, h * 0.32f, w * 0.64f, h * 0.45f);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, w * 0.36f, h * 0.32f, w * 0.64f, h * 0.45f,
                "RESUME", UiTheme.BTN_GREEN_TOP, UiTheme.BTN_GREEN_HI, UiTheme.BTN_GREEN_DARK,
                0xFFFFFFFF, h * 0.042f, pressedBtnId == ID_RESUME ? 0.93f : 1f);

            sink.add(ID_REMATCH, w * 0.36f, h * 0.49f, w * 0.64f, h * 0.62f);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, w * 0.36f, h * 0.49f, w * 0.64f, h * 0.62f,
                "RESTART", UiTheme.BTN_BLUE_TOP, UiTheme.BTN_BLUE_HI, UiTheme.BTN_BLUE_DARK,
                0xFFFFFFFF, h * 0.042f, pressedBtnId == ID_REMATCH ? 0.93f : 1f);

            sink.add(ID_BACK, w * 0.36f, h * 0.66f, w * 0.64f, h * 0.79f);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, w * 0.36f, h * 0.66f, w * 0.64f, h * 0.79f,
                "MAIN MENU", UiTheme.BTN_RED_TOP, UiTheme.BTN_RED_HI, UiTheme.BTN_RED_DARK,
                0xFFFFFFFF, h * 0.042f, pressedBtnId == ID_BACK ? 0.93f : 1f);

            return;
        }

        if (world.waitingUpgrade) {
            drawSurvivalUpgradeModal(c, p, path, tmp, w, h, animTime, world, sink, pressedBtnId);
            drawCornerControls(c, p, path, tmp, w, h, padL, padR, topY, btnSz, btnGap, paused, true, sink, pressedBtnId);
            return;
        }

        if (roundEndVisible) {
            drawRoundEndOverlay(c, p, path, tmp, w, h, animTime, world, sink, pressedBtnId);
        }

        drawCornerControls(c, p, path, tmp, w, h, padL, padR, topY, btnSz, btnGap, paused, roundEndVisible, sink, pressedBtnId);
    }

    private static void drawCornerControls(Canvas c, Paint p, Path path, RectF tmp, int w, int h,
            float padL, float padR, float topY, float btnSz, float btnGap,
            boolean paused, boolean elevated, UiPrimitives.BtnSink sink, int pressedBtnId) {
        // Top-Left: Pause / Resume
        float pL = padL, pR = pL + btnSz, pB = topY + btnSz;
        sink.add(ID_PAUSE, pL - 6f, topY - 6f, pR + 6f, pB + 6f);
        UiPrimitives.drawCornerIconButton(c, p, tmp, pL, topY, pR, pB,
            elevated ? UiTheme.HUD_CORNER_BG_ACTIVE : UiTheme.HUD_CORNER_BG, 0xFFFFFFFF,
            pressedBtnId == ID_PAUSE ? 0.90f : 1f);
        if (paused || !SpriteBank.drawUiIcon(c, p, SpriteBank.ICON_PAUSE, (pL + pR) * 0.5f, (topY + pB) * 0.5f, btnSz * 0.66f)) UiPrimitives.drawPausePlayIcon(c, p, path, tmp, (pL + pR) * 0.5f, (topY + pB) * 0.5f, btnSz * 0.56f, paused);

        // Top-Right: Loadout + Home
        float hR = w - padR, hL = hR - btnSz;
        float lR = hL - btnGap, lL = lR - btnSz;
        int bCol = elevated ? 0xFFFFFFFF : 0xDDFFFFFF;

        sink.add(ID_LOADOUT, lL - 5f, topY - 6f, lR + 5f, pB + 6f);
        UiPrimitives.drawCornerIconButton(c, p, tmp, lL, topY, lR, pB,
            elevated ? UiTheme.HUD_CORNER_LOADOUT : UiTheme.HUD_CORNER_BG, bCol,
            pressedBtnId == ID_LOADOUT ? 0.90f : 1f);
        if (!SpriteBank.drawUiIcon(c, p, SpriteBank.ICON_LOADOUT, (lL + lR) * 0.5f, (topY + pB) * 0.5f, btnSz * 0.68f)) UiPrimitives.drawSwordStackIcon(c, p, path, (lL + lR) * 0.5f, (topY + pB) * 0.5f, btnSz * 0.54f, 2);

        sink.add(ID_BACK, hL - 5f, topY - 6f, hR + 5f, pB + 6f);
        UiPrimitives.drawCornerIconButton(c, p, tmp, hL, topY, hR, pB,
            elevated ? UiTheme.HUD_CORNER_HOME : UiTheme.HUD_CORNER_BG, bCol,
            pressedBtnId == ID_BACK ? 0.90f : 1f);
        UiPrimitives.drawHomeIcon(c, p, path, (hL + hR) * 0.5f, (topY + pB) * 0.5f, btnSz * 0.36f);
    }

    private static void drawRoundEndOverlay(Canvas c, Paint p, Path path, RectF tmp,
            int w, int h, float animTime, GameWorld world, UiPrimitives.BtnSink sink, int pressedBtnId) {
        float t = Math.max(0f, Math.min(1f, (world.roundEndTimer - 0.35f) / 0.26f));
        float inv = 1f - t;
        float popScale = 1f - inv * inv * 0.14f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(0x00061426 | ((int) (t * 0xB8) << 24));
        c.drawRect(0f, 0f, w, h, p);

        float plateW = w * 0.50f, plateH = h * 0.65f;
        float pl = (w - plateW) * 0.5f, pt = h * 0.185f;
        float pr = pl + plateW, pb = pt + plateH, cx = w * 0.5f;

        c.save();
        c.scale(popScale, popScale, cx, (pt + pb) * 0.5f);

        // Plate shadow & body
        p.setColor(0x77000000);
        tmp.set(pl + 4f, pt + 10f, pr + 4f, pb + 10f);
        c.drawRoundRect(tmp, 26f, 26f, p);
        p.setColor(UiTheme.ROUND_PLATE_BG);
        tmp.set(pl, pt, pr, pb);
        c.drawRoundRect(tmp, 26f, 26f, p);
        boolean isDefeat = ((world.gameMode == GameWorld.MODE_BOSS_FIGHT || world.gameMode == GameWorld.MODE_SURVIVAL)
                && !world.fighters[0].alive);
        p.setColor(0x1AFFFFFF);
        tmp.set(pl + 8f, pt + 6f, pr - 8f, pt + plateH * 0.24f);
        c.drawRoundRect(tmp, 20f, 20f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.5f);
        p.setColor(isDefeat ? 0xFFEF4444 : UiTheme.ACCENT_GOLD);
        tmp.set(pl, pt, pr, pb);
        c.drawRoundRect(tmp, 26f, 26f, p);

        // Protruding bobbing gold Crown on Victory (crimson emblem on Defeat)
        float crownY = pt + (float) Math.sin(animTime * 4.2f) * 3.5f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(isDefeat ? 0x44EF4444 : 0x33FFD43B);
        c.drawCircle(cx, crownY, h * 0.088f, p);
        if (!isDefeat) {
            UiPrimitives.drawCrownIcon(c, p, path, cx, crownY, h * 0.115f);
        } else {
            UiPrimitives.drawOutlinedText(c, p, "X", cx, crownY + h * 0.032f,
                h * 0.085f, 0xFFEF4444, UiTheme.INK_DARK, 8f, Paint.Align.CENTER);
        }

        // Auto-fit Winner / Wave Header
        String title = (world.winnerText != null && world.winnerText.length() > 0) ? world.winnerText : "ROUND OVER";
        float titleSz = h * 0.072f;
        p.setTextSize(titleSz);
        float tw = p.measureText(title);
        if (tw > plateW * 0.88f && tw > 1f) titleSz *= (plateW * 0.88f) / tw;
        UiPrimitives.drawOutlinedText(c, p, title, cx, pt + plateH * 0.34f,
            titleSz, world.winnerColor, UiTheme.INK_DARK, 10f, Paint.Align.CENTER);

        // Compact Stat Summary Pill
        String stats = buildRoundStatSummary(world);
        float pillW = plateW * 0.80f, pillH = h * 0.074f;
        float pillL = cx - pillW * 0.5f, pillT = pt + plateH * 0.435f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(UiTheme.ROUND_PLATE_STAT_BG);
        tmp.set(pillL, pillT, pillL + pillW, pillT + pillH);
        c.drawRoundRect(tmp, pillH * 0.5f, pillH * 0.5f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f);
        p.setColor(0x55FFFFFF);
        c.drawRoundRect(tmp, pillH * 0.5f, pillH * 0.5f, p);
        float statSz = h * 0.030f;
        p.setTextSize(statSz);
        float sw = p.measureText(stats);
        if (sw > pillW * 0.90f && sw > 1f) statSz *= (pillW * 0.90f) / sw;
        UiPrimitives.drawOutlinedText(c, p, stats, cx, pillT + pillH * 0.5f - (p.ascent() + p.descent()) * 0.5f,
            statSz, 0xFFE2F1FF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);

        // SINGLE BIG HERO REMATCH BUTTON in the center
        float bw = plateW * 0.66f, bh = h * 0.168f;
        float bl = cx - bw * 0.5f, bt = pb - bh - h * 0.052f;
        float pulse = (pressedBtnId == ID_REMATCH) ? 0.93f : (1f + 0.015f * (float) Math.sin(animTime * 5f));
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x304CAF50);
        tmp.set(bl - 6f, bt - 4f, bl + bw + 6f, bt + bh + 6f);
        c.drawRoundRect(tmp, 20f, 20f, p);
        sink.add(ID_REMATCH, bl - 8f, bt - 6f, bl + bw + 8f, bt + bh + 6f);
        UiPrimitives.drawBevelButton(c, p, tmp, bl, bt, bl + bw, bt + bh, null,
            UiTheme.BTN_GREEN_TOP, UiTheme.BTN_GREEN_HI, UiTheme.BTN_GREEN_DARK, 0xFFFFFFFF, h * 0.050f, pulse);

        float btnCy = (bt + (bt + bh - Math.max(5f, bh * 0.085f))) * 0.5f;
        c.save();
        if (Math.abs(pulse - 1f) > 0.001f) c.scale(pulse, pulse, cx, bt + bh * 0.5f);
        UiPrimitives.drawRematchIcon(c, p, path, tmp, cx - bw * 0.255f, btnCy, bh * 0.44f);
        p.setTextSize(h * 0.052f);
        UiPrimitives.drawOutlinedText(c, p, "REMATCH", cx + bw * 0.065f, btnCy - (p.ascent() + p.descent()) * 0.5f,
            h * 0.052f, 0xFFFFFFFF, UiTheme.INK_DARK, 7f, Paint.Align.CENTER);
        c.restore();
        c.restore();
    }

    private static String buildRoundStatSummary(GameWorld world) {
        int sec = Math.max(0, (int) world.roundTimer);
        if (world.gameMode == GameWorld.MODE_BOSS_FIGHT) {
            int ms = Math.max(0, (int) (world.bossTotalElapsed * 1000f));
            int m = ms / 60000, s = (ms / 1000) % 60, cs = (ms % 1000) / 10;
            String tStr = String.format(java.util.Locale.US, "%02d:%02d.%02d", m, s, cs);
            return "PHASE " + world.bossPhase + "/3  •  " + tStr + "  •  "
                + world.settings.bossMahoragaWins + "W-" + world.settings.bossMahoragaLosses + "L";
        }
        if (world.gameMode == GameWorld.MODE_SURVIVAL) {
            return "WAVE " + world.survivalWave + "  •  BEST W" + world.settings.bestSurvivalWave + "  •  " + sec + "s";
        }
        if (world.gameMode == GameWorld.MODE_SOCCER) {
            return "SCORE " + world.soccerScoreL + " - " + world.soccerScoreR + "  •  " + sec + "s";
        }
        int p1W = world.fighters[0].wins;
        int p2W = world.fighters[1].wins;
        return "WINS " + p1W + " - " + p2W + "  •  STREAK " + world.fighters[0].streak + "  •  " + sec + "s";
    }

    private static void drawSurvivalUpgradeModal(Canvas c, Paint p, Path path, RectF tmp,
            int w, int h, float animTime, GameWorld world, UiPrimitives.BtnSink sink, int pressedBtnId) {
        float a = Math.max(0f, Math.min(1f, world.upgradeAnim));
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x00061626 | ((int) (a * 0xD2) << 24));
        c.drawRect(0f, 0f, w, h, p);

        UiPrimitives.drawOutlinedText(c, p, "WAVE " + world.survivalWave + " CLEAR!",
            w * 0.5f, h * 0.165f, h * 0.062f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 9f, Paint.Align.CENTER);

        boolean locked = world.upgradeLockTimer > 0f;
        String sub = locked ? "HOLD ON... PREPARING UPGRADES" : "TAP A CARD TO CLAIM UPGRADE";
        UiPrimitives.drawOutlinedText(c, p, sub,
            w * 0.5f, h * 0.228f, h * 0.028f, locked ? 0xFFFFCA28 : 0xFF93C5FD, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);

        // Lock progress bar (visual anti-accidental-tap feedback)
        if (locked) {
            float barW = w * 0.24f, barH = h * 0.012f;
            float bl = (w - barW) * 0.5f, bt = h * 0.245f;
            float prog = 1f - Math.max(0f, Math.min(1f, world.upgradeLockTimer / 0.65f));
            p.setColor(0x66000000); tmp.set(bl, bt, bl + barW, bt + barH); c.drawRoundRect(tmp, 6f, 6f, p);
            p.setColor(UiTheme.ACCENT_GOLD); tmp.set(bl, bt, bl + barW * prog, bt + barH); c.drawRoundRect(tmp, 6f, 6f, p);
        }

        float bw = w * 0.255f, bh = h * 0.46f, gx = w * 0.028f;
        float sx = (w - (bw * 3f + gx * 2f)) * 0.5f;
        float cardTop = h * 0.28f;

        for (int k = 0; k < 3; k++) {
            int choice = world.upgradeChoices[k];
            if (choice < 0 || choice >= GameWorld.UPGRADE_COLORS.length) choice = 0;
            int accent = GameWorld.UPGRADE_COLORS[choice];
            float l = sx + k * (bw + gx);
            float r = l + bw, b = cardTop + bh;
            float cx = (l + r) * 0.5f;
            int id = ID_UPG_BASE + k;

            // Only register hitbox once anti-tap lock expires!
            if (!locked) {
                sink.add(id, l, cardTop, r, b);
            }

            float stagger = Math.max(0f, Math.min(1f, (a - k * 0.10f) / 0.72f));
            float sc = (0.85f + 0.15f * stagger) * ((!locked && pressedBtnId == id) ? 0.94f : 1f);

            c.save();
            c.scale(sc, sc, cx, cardTop + bh * 0.5f);

            // Card shadow & body
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x66000000); tmp.set(l + 4f, cardTop + 8f, r + 4f, b + 8f); c.drawRoundRect(tmp, 20f, 20f, p);
            p.setColor(0xEE0B1F3A); tmp.set(l, cardTop, r, b); c.drawRoundRect(tmp, 20f, 20f, p);

            // Top color header band
            p.setColor((accent & 0x00FFFFFF) | 0x38000000);
            tmp.set(l + 4f, cardTop + 4f, r - 4f, cardTop + bh * 0.44f);
            c.drawRoundRect(tmp, 16f, 16f, p);

            // Procedural upgrade vector icon
            drawUpgradeIcon(c, p, path, choice, cx, cardTop + bh * 0.24f, bh * 0.145f, accent);

            // Stat Pill
            float spW = bw * 0.74f, spH = bh * 0.135f;
            float spL = cx - spW * 0.5f, spT = cardTop + bh * 0.44f;
            p.setStyle(Paint.Style.FILL); p.setColor(accent);
            tmp.set(spL, spT, spL + spW, spT + spH); c.drawRoundRect(tmp, spH * 0.5f, spH * 0.5f, p);
            UiPrimitives.drawOutlinedText(c, p, GameWorld.UPGRADE_STATS[choice], cx,
                spT + spH * 0.68f, h * 0.028f, 0xFFFFFFFF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);

            // Title & 1-line description
            float titleSz = h * 0.030f;
            p.setTextSize(titleSz);
            float tw = p.measureText(GameWorld.UPGRADE_TITLES[choice]);
            if (tw > bw * 0.88f && tw > 1f) titleSz *= (bw * 0.88f) / tw;
            UiPrimitives.drawOutlinedText(c, p, GameWorld.UPGRADE_TITLES[choice], cx,
                cardTop + bh * 0.68f, titleSz, 0xFFFFFFFF, UiTheme.INK_DARK, 4f, Paint.Align.CENTER);

            float descSz = h * 0.021f;
            p.setTextSize(descSz);
            float dw = p.measureText(GameWorld.UPGRADE_DESCS[choice]);
            if (dw > bw * 0.90f && dw > 1f) descSz *= (bw * 0.90f) / dw;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFCBD5E1); p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(descSz);
            c.drawText(GameWorld.UPGRADE_DESCS[choice], cx, cardTop + bh * 0.78f, p);

            // Footer SELECT strip
            float fT = b - bh * 0.14f;
            p.setColor(locked ? 0x661E293B : ((accent & 0x00FFFFFF) | 0xCC000000));
            tmp.set(l + 8f, fT, r - 8f, b - 8f);
            c.drawRoundRect(tmp, 12f, 12f, p);
            UiPrimitives.drawOutlinedText(c, p, locked ? "..." : "SELECT", cx,
                fT + (b - 8f - fT) * 0.68f, h * 0.024f, locked ? 0xFF94A3B8 : 0xFFFFFFFF, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);

            // Card border
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(locked ? 2.8f : 4.2f);
            p.setColor(locked ? 0x66FFFFFF : accent);
            tmp.set(l, cardTop, r, b);
            c.drawRoundRect(tmp, 20f, 20f, p);

            c.restore();
        }
    }

    private static void drawUpgradeIcon(Canvas c, Paint p, Path path, int choice, float cx, float cy, float r, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA081426);
        c.drawCircle(cx, cy, r * 1.15f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(col);
        c.drawCircle(cx, cy, r * 1.15f, p);

        p.setStyle(Paint.Style.FILL); p.setColor(col);
        switch (choice) {
            case 0: // Sword / Attack
                path.reset();
                path.moveTo(cx + r * 0.65f, cy - r * 0.65f);
                path.lineTo(cx - r * 0.25f, cy + r * 0.45f);
                path.lineTo(cx - r * 0.55f, cy + r * 0.15f);
                path.close();
                c.drawPath(path, p);
                break;
            case 1: // Cross / Vitality
                c.drawRect(cx - r * 0.22f, cy - r * 0.65f, cx + r * 0.22f, cy + r * 0.65f, p);
                c.drawRect(cx - r * 0.65f, cy - r * 0.22f, cx + r * 0.65f, cy + r * 0.22f, p);
                break;
            case 2: // Lightning Bolt / Cooldown
                path.reset();
                path.moveTo(cx + r * 0.15f, cy - r * 0.70f);
                path.lineTo(cx - r * 0.45f, cy + r * 0.08f);
                path.lineTo(cx + r * 0.05f, cy + r * 0.08f);
                path.lineTo(cx - r * 0.18f, cy + r * 0.72f);
                path.lineTo(cx + r * 0.48f, cy - r * 0.08f);
                path.lineTo(cx - r * 0.04f, cy - r * 0.08f);
                path.close();
                c.drawPath(path, p);
                break;
            case 3: // Blood Droplet / Vampiric
                path.reset();
                path.moveTo(cx, cy - r * 0.72f);
                path.lineTo(cx + r * 0.52f, cy + r * 0.18f);
                path.lineTo(cx, cy + r * 0.68f);
                path.lineTo(cx - r * 0.52f, cy + r * 0.18f);
                path.close();
                c.drawPath(path, p);
                break;
            default: // Star / Giant Weapon
                path.reset();
                for (int i = 0; i < 10; i++) {
                    float rad = (i % 2 == 0) ? r * 0.72f : r * 0.34f;
                    float ang = (float) (-Math.PI * 0.5 + i * Math.PI / 5.0);
                    float px = cx + (float) Math.cos(ang) * rad;
                    float py = cy + (float) Math.sin(ang) * rad;
                    if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                }
                path.close();
                c.drawPath(path, p);
                break;
        }
    }

    private static void drawCornerHud(Canvas c, Paint p, Path path, RectF tmp,
                                      int w, int h, float padL, float padR,
                                      float leftSafeX, float rightSafeX, float topY, float btnSz,
                                      float animTime, GameWorld world, Settings settings, float[] hudLagHp) {
        float portR = h * 0.040f;
        float barH = h * 0.036f;
        float centerHalfW = w * 0.095f;
        float availL = (w * 0.5f - centerHalfW) - (leftSafeX + portR * 2f + 14f);
        float availR = (rightSafeX - portR * 2f - 14f) - (w * 0.5f + centerHalfW);
        float barW = Math.max(w * 0.135f, Math.min(w * 0.215f, Math.min(availL, availR)));

        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active) continue;
            // In Boss Fight, Boss has its own top-center MAHORAGA plaque — never show "Saitama 120" on right!
            if (world.gameMode == GameWorld.MODE_BOSS_FIGHT && i == 1) continue;
            boolean right = (i % 2 == 1);
            boolean bottom = (i >= 2);

            float portCx = bottom
                ? (right ? (w - padR - portR) : (padL + portR))
                : (right ? (rightSafeX - portR) : (leftSafeX + portR));
            float portCy = bottom ? (h * 0.935f - portR) : (topY + btnSz * 0.5f);

            float barL = right ? (portCx - portR - 10f - barW) : (portCx + portR + 10f);
            float barT = portCy - barH * 0.55f;

            float maxHp = (Float.isFinite(f.maxHp) && f.maxHp > 1f) ? f.maxHp : 100f;
            float safeHp = Float.isFinite(f.hp) ? Math.max(0f, f.hp) : 0f;
            float safeLag = Float.isFinite(hudLagHp[i]) ? Math.max(0f, hudLagHp[i]) : safeHp;
            float curRatio = Math.max(0f, Math.min(1f, safeHp / maxHp));
            float lagRatio = Math.max(curRatio, Math.min(1f, safeLag / maxHp));

            // Bar drop shadow & dark well
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x55000000);
            tmp.set(barL, barT + 3f, barL + barW, barT + barH + 3f);
            c.drawRoundRect(tmp, 10f, 10f, p);

            p.setColor(0xDD0A1E3A);
            tmp.set(barL, barT, barL + barW, barT + barH);
            c.drawRoundRect(tmp, 10f, 10f, p);

            // White/Gold trailing damage lag bar
            float innerW = barW - 6f;
            if (lagRatio > curRatio + 0.005f) {
                p.setColor(0xFFFFE082);
                float fillW = innerW * lagRatio;
                float fl = right ? (barL + barW - 3f - fillW) : (barL + 3f);
                tmp.set(fl, barT + 3f, fl + fillW, barT + barH - 3f);
                c.drawRoundRect(tmp, 7f, 7f, p);
            }

            // Active HP fill (ensure dark stickman colors stay bright & readable!)
            if (curRatio > 0.002f) {
                float fillW = innerW * curRatio;
                float fl = right ? (barL + barW - 3f - fillW) : (barL + 3f);
                int hpCol = ensureReadableBarColor(f.color);
                p.setColor(hpCol);
                tmp.set(fl, barT + 3f, fl + fillW, barT + barH - 3f);
                c.drawRoundRect(tmp, 7f, 7f, p);

                p.setColor(0x44FFFFFF);
                tmp.set(fl + 2f, barT + 4f, fl + fillW - 2f, barT + barH * 0.44f);
                if (tmp.right > tmp.left) c.drawRoundRect(tmp, 4f, 4f, p);
            }

            // Crisp white outline
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(0xFFFFFFFF);
            tmp.set(barL, barT, barL + barW, barT + barH);
            c.drawRoundRect(tmp, 10f, 10f, p);
            if (i == 0 && !f.isCpu) {
                float shT = barT + barH + 3f, shH = Math.max(3.5f, h * 0.007f);
                p.setStyle(Paint.Style.FILL); p.setColor(0xAA090D16);
                tmp.set(barL, shT, barL + barW, shT + shH); c.drawRoundRect(tmp, shH * 0.5f, shH * 0.5f, p);
                float shFrac = Math.max(0f, Math.min(1f, f.shieldEnergy));
                if (shFrac > 0.01f) { p.setColor(0xFF38BDF8); tmp.set(barL, shT, barL + barW * shFrac, shT + shH); c.drawRoundRect(tmp, shH * 0.5f, shH * 0.5f, p); }
            }

            // Fighter name + HP/maxHP + win pips
            String nm = CharacterDef.get(f.charId).name;
            if (!f.isCpu && !f.isZombie && world.isCrowdedHighlightMode()) {
                nm = GameWorld.getPlayerBadgeLabel(f.slot, world.getHumanCount()) + " " + nm;
            }
            if (settings.showHealthNum) {
                int hpInt = (int) Math.ceil(safeHp);
                int maxInt = (int) Math.ceil(maxHp);
                nm += (world.gameMode == GameWorld.MODE_SURVIVAL) ? ("  " + hpInt + "/" + maxInt) : ("  " + hpInt);
            }
            float textY = bottom ? (barT - 8f) : (barT + barH + h * 0.028f);
            float nmSz = h * 0.024f;
            p.setTextSize(nmSz);
            float nmW = p.measureText(nm);
            if (nmW > barW * 0.96f && nmW > 1f) nmSz *= (barW * 0.96f) / nmW;
            UiPrimitives.drawOutlinedText(c, p, nm, right ? (barL + barW - 4f) : (barL + 4f), textY,
                nmSz, 0xFFFFFFFF, UiTheme.INK_DARK, 3f, right ? Paint.Align.RIGHT : Paint.Align.LEFT);

            // Golden Win Pips
            int pips = Math.min(5, f.wins);
            for (int k = 0; k < pips; k++) {
                float px = right ? (barL + 10f + k * 20f) : (barL + barW - 10f - k * 20f);
                UiPrimitives.drawCrownIcon(c, p, path, px, textY - 6f, h * 0.022f);
            }

            // Hero Portrait Badge + Helmet Sprite + Ability Ready Orb
            p.setStyle(Paint.Style.FILL); p.setColor(0xEE0A2042);
            c.drawCircle(portCx, portCy, portR, p);
            float pHeadR = portR * 0.35f;
            c.save();
            path.reset();
            path.addCircle(portCx, portCy, portR - 1.5f, Path.Direction.CW);
            c.clipPath(path);
            p.setColor(f.color);
            c.drawCircle(portCx, portCy + portR * 0.16f, pHeadR, p);
            if (!SpriteBank.drawHelmetSprite(c, p, f.headId, portCx, portCy + portR * 0.16f, pHeadR, right ? -1f : 1f)) {
                CharacterDef.drawHead(c, p, path, f.headId, portCx, portCy + 2f, portR * 0.52f,
                    right ? -1f : 1f, curRatio, animTime, f.color);
            }
            c.restore();
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f); p.setColor(ensureReadableBarColor(f.color));
            c.drawCircle(portCx, portCy, portR, p);

            if (!f.isCpu && !f.isZombie && world.isCrowdedHighlightMode()) {
                int hlCol = GameWorld.getPlayerHighlightColor(f.slot);
                String tag = GameWorld.getPlayerBadgeLabel(f.slot, world.getHumanCount());
                float pw = portR * 1.15f, ph = portR * 0.50f, py = portCy - portR - ph * 0.15f;
                p.setStyle(Paint.Style.FILL); p.setColor(0xEE071426);
                tmp.set(portCx - pw * 0.5f, py - ph * 0.5f, portCx + pw * 0.5f, py + ph * 0.5f);
                c.drawRoundRect(tmp, ph * 0.5f, ph * 0.5f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f); p.setColor(hlCol);
                c.drawRoundRect(tmp, ph * 0.5f, ph * 0.5f, p);
                UiPrimitives.drawOutlinedText(c, p, tag, portCx, py + ph * 0.26f, ph * 0.70f, hlCol, UiTheme.INK_DARK, 2.5f, Paint.Align.CENTER);
            }

            // Ability Charge Orb
            float orbCx = right ? (portCx - portR * 0.72f) : (portCx + portR * 0.72f);
            float orbCy = portCy + portR * 0.65f;
            float orbR = portR * 0.34f;
            int abCol = f.currentAbilityColor();
            p.setStyle(Paint.Style.FILL); p.setColor(UiTheme.INK_DARK);
            c.drawCircle(orbCx, orbCy, orbR, p);
            if (f.skillCharge >= 1f) {
                p.setColor(abCol);
                c.drawCircle(orbCx, orbCy, orbR * 0.82f, p);
            } else {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(abCol);
                tmp.set(orbCx - orbR * 0.75f, orbCy - orbR * 0.75f, orbCx + orbR * 0.75f, orbCy + orbR * 0.75f);
                c.drawArc(tmp, -90f, 360f * f.skillCharge, false, p);
            }
        }

        // Top-Center Compact Status Pill (freed by moving Pause to top-left!)
        if (world.gameMode == GameWorld.MODE_SOCCER) {
            float pillW = w * 0.16f, pillH = btnSz * 0.88f;
            float pl = (w - pillW) * 0.5f, pt = topY + (btnSz - pillH) * 0.5f;
            p.setStyle(Paint.Style.FILL); p.setColor(UiTheme.HUD_PILL_BG);
            tmp.set(pl, pt, pl + pillW, pt + pillH); c.drawRoundRect(tmp, pillH * 0.5f, pillH * 0.5f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(0x88FFFFFF);
            c.drawRoundRect(tmp, pillH * 0.5f, pillH * 0.5f, p);
            UiPrimitives.drawOutlinedText(c, p, world.soccerScoreL + "  -  " + world.soccerScoreR,
                w * 0.5f, pt + pillH * 0.72f, h * 0.044f, 0xFFFFFFFF, UiTheme.INK_DARK, 6f, Paint.Align.CENTER);
        } else if (world.gameMode == GameWorld.MODE_SURVIVAL) {
            int rem = world.getAliveEnemiesCount() + Math.max(0, world.zombiesRemaining);
            float pillW = w * 0.19f, pillH = btnSz * 0.94f;
            float pl = (w - pillW) * 0.5f, pt = topY + (btnSz - pillH) * 0.5f;
            p.setStyle(Paint.Style.FILL); p.setColor(UiTheme.HUD_PILL_BG);
            tmp.set(pl, pt, pl + pillW, pt + pillH); c.drawRoundRect(tmp, pillH * 0.45f, pillH * 0.45f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setColor(UiTheme.ACCENT_GOLD);
            c.drawRoundRect(tmp, pillH * 0.45f, pillH * 0.45f, p);
            UiPrimitives.drawOutlinedText(c, p, "WAVE " + world.survivalWave,
                w * 0.5f, pt + pillH * 0.50f, h * 0.032f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 5f, Paint.Align.CENTER);
            UiPrimitives.drawOutlinedText(c, p, "FOES: " + rem,
                w * 0.5f, pt + pillH * 0.86f, h * 0.020f, 0xFFE2E8F0, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        }
    }

    private static int ensureReadableBarColor(int col) {
        int r = (col >> 16) & 0xFF;
        int g = (col >> 8) & 0xFF;
        int b = col & 0xFF;
        int luma = (r * 299 + g * 587 + b * 114) / 1000;
        if (luma < 72) {
            return 0xFF94A3B8; // Bright silver-slate for Shadow Black stickman HP bar
        }
        return col;
    }

    private static void drawOffscreenIndicators(Canvas c, Paint p, Path path, RectF tmp,
                                                int w, int h, float animTime, GameWorld world) {
        int humanCount = world.getHumanCount();
        int aliveEnemies = world.getAliveEnemiesCount();
        float margin = Math.min(w, h) * 0.045f;
        float badgeR = Math.min(w, h) * 0.030f;
        float minX = margin, maxX = w - margin, minY = h * 0.145f, maxY = h * 0.88f;

        for (int i = 0; i < GameWorld.MAX_FIGHTERS; i++) {
            Fighter f = world.fighters[i];
            if (!f.active || !f.alive) continue;
            boolean isHuman = (!f.isCpu && !f.isZombie && f.slot < 4);
            boolean isEnemy = !isHuman && !world.isAllyOfHuman(f);
            if (!isHuman && (!isEnemy || (world.gameMode == GameWorld.MODE_SURVIVAL && aliveEnemies > 3))) continue;

            float sx = world.worldToScreenX(f.nx[Fighter.N_PELVIS], w, h);
            float sy = world.worldToScreenY(f.ny[Fighter.N_PELVIS], w, h);
            if (sx >= 12f && sx <= w - 12f && sy >= 12f && sy <= h - 12f) continue;

            float angle = (float) Math.atan2(sy - h * 0.5f, sx - w * 0.5f);
            float ix = Math.max(minX, Math.min(maxX, sx));
            float iy = Math.max(minY, Math.min(maxY, sy));
            float pulse = 1f + 0.08f * (float) Math.sin(animTime * 7f + i);
            int col = isHuman ? GameWorld.getPlayerHighlightColor(f.slot) : 0xFFFF3B5C;
            String label = isHuman ? GameWorld.getPlayerBadgeLabel(f.slot, humanCount) : (aliveEnemies == 1 ? "LAST" : "FOE");

            c.save();
            c.translate(ix, iy);
            c.rotate((float) Math.toDegrees(angle));
            path.reset();
            path.moveTo(badgeR * 1.62f * pulse, 0f);
            path.lineTo(badgeR * 0.92f, -badgeR * 0.58f);
            path.lineTo(badgeR * 0.92f, badgeR * 0.58f);
            path.close();
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(UiTheme.INK_DARK); c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL); p.setColor(col); c.drawPath(path, p);
            c.restore();

            p.setStyle(Paint.Style.FILL); p.setColor(0xEC071426); c.drawCircle(ix, iy, badgeR, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.2f); p.setColor(col); c.drawCircle(ix, iy, badgeR, p);
            UiPrimitives.drawOutlinedText(c, p, label, ix, iy + badgeR * 0.30f, badgeR * 0.72f, 0xFFFFFFFF, UiTheme.INK_DARK, 3f, Paint.Align.CENTER);
        }
    }

    /** Fixed anchor X for player slot (0=BL, 1=BR, 2=TL, 3=TR). */
    public static float getFixedJoyX(int slot, int w) {
        return (slot % 2 == 1) ? (w * 0.865f) : (w * 0.135f);
    }

    /** Fixed anchor Y for player slot, avoiding corner HP bars in 3P/4P. */
    public static float getFixedJoyY(int slot, int activeCount, int h) {
        if (slot >= 2) return h * 0.29f;
        return (activeCount > 2) ? (h * 0.71f) : (h * 0.77f);
    }

    private static void drawJoysticks(Canvas c, Paint p, Path path, RectF tmp, int w, int h, float animTime,
                                      GameWorld world, Settings settings, int[] joyPid,
                                      float[] joyBaseX, float[] joyBaseY,
                                      float[] joyKnobX, float[] joyKnobY) {
        float maxR = Math.min(w, h) * 0.105f;
        boolean fixedMode = !settings.dynamicJoystick;
        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active || f.isCpu || !f.alive) continue;
            boolean active = (joyPid[i] >= 0);
            if (!fixedMode && !active) continue;

            float bx = fixedMode ? getFixedJoyX(i, w) : joyBaseX[i];
            float by = fixedMode ? getFixedJoyY(i, world.activePlayerCount, h) : joyBaseY[i];
            float kx = active ? joyKnobX[i] : bx;
            float ky = active ? joyKnobY[i] : by;
            int abCol = f.currentAbilityColor();

            float dx = kx - bx, dy = ky - by;
            float dist = (float) Math.hypot(dx, dy);
            float mag = dist / Math.max(1f, maxR);
            boolean skillReady = f.skillCharge >= 1f;
            boolean releaseZone = active && skillReady && mag >= 0.72f;

            // Base translucent navy ring
            p.setStyle(Paint.Style.FILL);
            p.setColor(active ? 0x44081A33 : 0x2B081A33);
            c.drawCircle(bx, by, maxR, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f);
            p.setColor(active ? 0x66FFFFFF : 0x44FFFFFF);
            c.drawCircle(bx, by, maxR, p);

            // 72% Skill-Release Threshold Ring when skill is ready
            if (skillReady) {
                p.setStrokeWidth(releaseZone ? 3.2f : 1.8f);
                p.setColor((abCol & 0x00FFFFFF) | (releaseZone ? 0xCC000000 : 0x55000000));
                c.drawCircle(bx, by, maxR * 0.72f, p);

                float pulse = 1f + (releaseZone ? 0.11f : 0.07f) * (float) Math.sin(animTime * 8.5f);
                p.setStrokeWidth(releaseZone ? 6.5f : 4.5f);
                p.setColor((abCol & 0x00FFFFFF) | (releaseZone ? 0xBB000000 : (active ? 0x80000000 : 0x50000000)));
                c.drawCircle(bx, by, maxR * 1.10f * pulse, p);
            }

            // Directional aim tether & edge chevron
            if (active && mag > 0.12f) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(4f);
                p.setColor(releaseZone ? ((abCol & 0x00FFFFFF) | 0xAA000000) : 0x44FFFFFF);
                c.drawLine(bx, by, kx, ky, p);

                float ang = (float) Math.atan2(dy, dx);
                c.save();
                c.translate(bx, by);
                c.rotate((float) Math.toDegrees(ang));
                path.reset();
                path.moveTo(maxR * 1.18f, 0f);
                path.lineTo(maxR * 0.96f, -maxR * 0.14f);
                path.lineTo(maxR * 0.96f, maxR * 0.14f);
                path.close();
                p.setStyle(Paint.Style.FILL);
                p.setColor(releaseZone ? abCol : 0xAAFFFFFF);
                c.drawPath(path, p);
                c.restore();
            }

            // Ability charge arc
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(skillReady ? 7.5f : 4.5f);
            p.setStrokeCap(Paint.Cap.ROUND);
            int arcAlpha = skillReady ? (active ? 0xFF000000 : 0xAA000000) : (active ? 0xAA000000 : 0x66000000);
            p.setColor((abCol & 0x00FFFFFF) | arcAlpha);
            tmp.set(bx - maxR, by - maxR, bx + maxR, by + maxR);
            c.drawArc(tmp, -90f, 360f * f.skillCharge, false, p);

            // Inner readable stickman-colored thumb knob with gloss & contrast outline
            int knobCol = ensureReadableBarColor(f.color);
            p.setStyle(Paint.Style.FILL);
            p.setColor((knobCol & 0x00FFFFFF) | (active ? 0xE6000000 : 0x99000000));
            c.drawCircle(kx, ky, maxR * 0.42f, p);
            p.setColor(active ? 0x55FFFFFF : 0x33FFFFFF);
            c.drawCircle(kx - maxR * 0.11f, ky - maxR * 0.11f, maxR * 0.16f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f);
            p.setColor(releaseZone ? abCol : (active ? 0xCCFFFFFF : 0x99081426));
            c.drawCircle(kx, ky, maxR * 0.42f, p);
        }
    }
}
