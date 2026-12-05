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
 * High-polish In-Game HUD & Overlays:
 * - Corner HP bars with Hero Portrait Badges, white/gold damage-lag trail, win crown pips & ability orb
 * - Upgraded anti-collision floating joysticks with pulsing ability-ready ring
 * - Survival Upgrade cards, Pause modal, and Victory banner with REMATCH / LOADOUT / MENU
 */
public final class GameplayHudRenderer {

    public static final int ID_PAUSE    = 118;
    public static final int ID_REMATCH  = 119;
    public static final int ID_RESUME   = 120;
    public static final int ID_BACK     = 112;
    public static final int ID_LOADOUT  = 128;
    public static final int ID_UPG_BASE = 130;

    private GameplayHudRenderer() {}

    public static void drawGameplayOverlays(Canvas c, Paint p, Path path, RectF tmp,
                                            int w, int h, float animTime,
                                            GameWorld world, Settings settings, boolean paused,
                                            int[] joyPid, float[] joyBaseX, float[] joyBaseY,
                                            float[] joyKnobX, float[] joyKnobY,
                                            float[] hudLagHp,
                                            UiPrimitives.BtnSink sink, int pressedBtnId) {
        if (settings.battleMode != Settings.BM_NO_HEALTH_BAR) {
            drawCornerHud(c, p, path, tmp, w, h, animTime, world, settings, hudLagHp);
        }

        // Top-Center Pause Button
        float pW = w * 0.056f, pH = h * 0.082f;
        float pL = (w - pW) * 0.5f, pT = h * 0.022f;
        sink.add(ID_PAUSE, pL - 8f, pT - 6f, pL + pW + 8f, pT + pH + 6f);
        UiPrimitives.drawCenteredBevelButton(c, p, tmp, pL, pT, pL + pW, pT + pH,
            "||", 0xCC1E3A5F, 0xCC3B699E, 0xCC0A2042, 0xFFFFFFFF, h * 0.034f,
            pressedBtnId == ID_PAUSE ? 0.90f : 1f);

        // Joysticks (Dynamic floating or Fixed anchored, only when no modal is open)
        boolean modalOpen = paused || world.waitingUpgrade || (world.roundOver && world.roundEndTimer > 0.35f);
        if (!modalOpen) {
            drawJoysticks(c, p, tmp, w, h, animTime, world, settings, joyPid, joyBaseX, joyBaseY, joyKnobX, joyKnobY);
        }

        // Survival Upgrade Modal
        if (world.waitingUpgrade) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xCC061626);
            c.drawRect(0f, 0f, w, h, p);
            UiPrimitives.drawOutlinedText(c, p, "WAVE " + world.survivalWave + " CLEAR! CHOOSE UPGRADE",
                w * 0.5f, h * 0.25f, h * 0.054f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 8f, Paint.Align.CENTER);
            float bw = w * 0.26f, bh = h * 0.28f, gx = w * 0.03f;
            float sx = (w - (bw * 3f + gx * 2f)) * 0.5f;
            for (int k = 0; k < 3; k++) {
                float l = sx + k * (bw + gx);
                int id = ID_UPG_BASE + k;
                sink.add(id, l, h * 0.35f, l + bw, h * 0.35f + bh);
                UiPrimitives.drawCenteredBevelButton(c, p, tmp, l, h * 0.35f, l + bw, h * 0.35f + bh,
                    GameWorld.UPGRADE_NAMES[world.upgradeChoices[k]],
                    UiTheme.BTN_BLUE_TOP, UiTheme.BTN_BLUE_HI, UiTheme.BTN_BLUE_DARK,
                    0xFFFFFFFF, h * 0.032f, pressedBtnId == id ? 0.93f : 1f);
            }
            return;
        }

        // Pause Modal
        if (paused) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xC0061626);
            c.drawRect(0f, 0f, w, h, p);
            float ml = w * 0.31f, mt = h * 0.14f, mr = w * 0.69f, mb = h * 0.86f;
            p.setColor(UiTheme.DRAWER_BG);
            tmp.set(ml, mt, mr, mb);
            c.drawRoundRect(tmp, 20f, 20f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f); p.setColor(0xFFFFFFFF);
            c.drawRoundRect(tmp, 20f, 20f, p);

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

        // KO / Victory Banner (with REMATCH / LOADOUT / MENU!)
        if (world.roundOver && world.roundEndTimer > 0.35f) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xC8061626);
            c.drawRect(0f, h * 0.20f, w, h * 0.80f, p);
            p.setColor(UiTheme.ACCENT_GOLD);
            c.drawRect(0f, h * 0.20f, w, h * 0.20f + 4f, p);
            c.drawRect(0f, h * 0.80f - 4f, w, h * 0.80f, p);

            UiPrimitives.drawCrownIcon(c, p, path, w * 0.5f, h * 0.295f, h * 0.095f);
            UiPrimitives.drawOutlinedText(c, p, world.winnerText, w * 0.5f, h * 0.435f,
                h * 0.072f, world.winnerColor, UiTheme.INK_DARK, 10f, Paint.Align.CENTER);

            float bw = w * 0.195f, bh = h * 0.145f, gap = w * 0.025f;
            float sx = (w - (bw * 3f + gap * 2f)) * 0.5f;
            float by = h * 0.54f;

            sink.add(ID_REMATCH, sx, by, sx + bw, by + bh);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, sx, by, sx + bw, by + bh,
                "REMATCH", UiTheme.BTN_GREEN_TOP, UiTheme.BTN_GREEN_HI, UiTheme.BTN_GREEN_DARK,
                0xFFFFFFFF, h * 0.040f, pressedBtnId == ID_REMATCH ? 0.93f : 1f);

            float lx = sx + bw + gap;
            sink.add(ID_LOADOUT, lx, by, lx + bw, by + bh);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, lx, by, lx + bw, by + bh,
                "LOADOUT", UiTheme.BTN_BLUE_TOP, UiTheme.BTN_BLUE_HI, UiTheme.BTN_BLUE_DARK,
                0xFFFFFFFF, h * 0.040f, pressedBtnId == ID_LOADOUT ? 0.93f : 1f);

            float mx = lx + bw + gap;
            sink.add(ID_BACK, mx, by, mx + bw, by + bh);
            UiPrimitives.drawCenteredBevelButton(c, p, tmp, mx, by, mx + bw, by + bh,
                "MENU", UiTheme.BTN_ORANGE_TOP, UiTheme.BTN_ORANGE_HI, UiTheme.BTN_ORANGE_DARK,
                0xFFFFFFFF, h * 0.040f, pressedBtnId == ID_BACK ? 0.93f : 1f);
        }
    }

    private static void drawCornerHud(Canvas c, Paint p, Path path, RectF tmp,
                                      int w, int h, float animTime,
                                      GameWorld world, Settings settings, float[] hudLagHp) {
        float portR = h * 0.042f;
        float barW = w * 0.225f, barH = h * 0.038f;

        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active) continue;
            boolean right = (i % 2 == 1);
            boolean bottom = (i >= 2);

            float portCx = right ? (w * 0.975f - portR) : (w * 0.025f + portR);
            float portCy = bottom ? (h * 0.935f - portR) : (h * 0.028f + portR);

            float barL = right ? (portCx - portR - 12f - barW) : (portCx + portR + 12f);
            float barT = portCy - barH * 0.55f;

            float maxHp = Math.max(1f, f.maxHp);
            float curRatio = Math.max(0f, Math.min(1f, f.hp / maxHp));
            float lagRatio = Math.max(curRatio, Math.min(1f, hudLagHp[i] / maxHp));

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

            // Active HP fill + top gloss strip
            if (curRatio > 0.002f) {
                float fillW = innerW * curRatio;
                float fl = right ? (barL + barW - 3f - fillW) : (barL + 3f);
                p.setColor(f.color);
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

            // Fighter name + HP + win pips
            String nm = CharacterDef.get(f.charId).name;
            if (settings.showHealthNum) nm += "  " + (int) Math.ceil(Math.max(0f, f.hp));
            float textY = bottom ? (barT - 8f) : (barT + barH + h * 0.030f);
            UiPrimitives.drawOutlinedText(c, p, nm, right ? (barL + barW - 4f) : (barL + 4f), textY,
                h * 0.025f, 0xFFFFFFFF, UiTheme.INK_DARK, 3f, right ? Paint.Align.RIGHT : Paint.Align.LEFT);

            // Golden Win Pips
            int pips = Math.min(5, f.wins);
            for (int k = 0; k < pips; k++) {
                float px = right ? (barL + 10f + k * 20f) : (barL + barW - 10f - k * 20f);
                UiPrimitives.drawCrownIcon(c, p, path, px, textY - 6f, h * 0.024f);
            }

            // Hero Portrait Badge + Non-AI Helmet Sprite + Ability Ready Orb
            p.setStyle(Paint.Style.FILL); p.setColor(0xEE0A2042);
            c.drawCircle(portCx, portCy, portR, p);
            float pHeadR = portR * 0.40f;
            p.setColor(f.color);
            c.drawCircle(portCx, portCy + 4f, pHeadR, p);
            if (!SpriteBank.drawHelmetSprite(c, p, f.headId, portCx, portCy + 4f, pHeadR, right ? -1f : 1f)) {
                CharacterDef.drawHead(c, p, path, f.headId, portCx, portCy + 2f, portR * 0.56f,
                    right ? -1f : 1f, curRatio, animTime, f.color);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3.5f); p.setColor(f.color);
            c.drawCircle(portCx, portCy, portR, p);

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

        if (world.gameMode == GameWorld.MODE_SOCCER) {
            UiPrimitives.drawOutlinedText(c, p, world.soccerScoreL + "  -  " + world.soccerScoreR,
                w * 0.5f, h * 0.162f, h * 0.056f, 0xFFFFFFFF, UiTheme.INK_DARK, 8f, Paint.Align.CENTER);
        } else if (world.gameMode == GameWorld.MODE_SURVIVAL) {
            UiPrimitives.drawOutlinedText(c, p, "WAVE " + world.survivalWave,
                w * 0.5f, h * 0.155f, h * 0.042f, UiTheme.ACCENT_GOLD, UiTheme.INK_DARK, 6f, Paint.Align.CENTER);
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

    private static void drawJoysticks(Canvas c, Paint p, RectF tmp, int w, int h, float animTime,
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

            // Base translucent navy ring (slightly softer when fixed & idle)
            p.setStyle(Paint.Style.FILL);
            p.setColor(active ? 0x44081A33 : 0x2B081A33);
            c.drawCircle(bx, by, maxR, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f);
            p.setColor(active ? 0x66FFFFFF : 0x44FFFFFF);
            c.drawCircle(bx, by, maxR, p);

            // Pulsing aura when ability is full
            if (f.skillCharge >= 1f) {
                float pulse = 1f + 0.08f * (float) Math.sin(animTime * 8f);
                p.setStrokeWidth(5f);
                p.setColor((abCol & 0x00FFFFFF) | (active ? 0x88000000 : 0x55000000));
                c.drawCircle(bx, by, maxR * 1.10f * pulse, p);
            }

            // Ability charge arc
            p.setStrokeWidth(f.skillCharge >= 1f ? 7.5f : 4.5f);
            p.setStrokeCap(Paint.Cap.ROUND);
            int arcAlpha = (f.skillCharge >= 1f) ? (active ? 0xFF000000 : 0xAA000000) : (active ? 0xAA000000 : 0x66000000);
            p.setColor((abCol & 0x00FFFFFF) | arcAlpha);
            tmp.set(bx - maxR, by - maxR, bx + maxR, by + maxR);
            c.drawArc(tmp, -90f, 360f * f.skillCharge, false, p);

            // Inner stickman-colored thumb knob with gloss & dark outline
            p.setStyle(Paint.Style.FILL);
            p.setColor((f.color & 0x00FFFFFF) | (active ? 0xE6000000 : 0x99000000));
            c.drawCircle(kx, ky, maxR * 0.42f, p);
            p.setColor(active ? 0x55FFFFFF : 0x33FFFFFF);
            c.drawCircle(kx - maxR * 0.11f, ky - maxR * 0.11f, maxR * 0.16f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.5f);
            p.setColor(active ? UiTheme.INK_DARK : 0x99081426);
            c.drawCircle(kx, ky, maxR * 0.42f, p);
        }
    }
}
