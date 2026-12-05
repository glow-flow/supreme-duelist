package id.rn11.supremeduelist.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import id.rn11.supremeduelist.audio.SoundSynth;
import id.rn11.supremeduelist.content.ArenaDef;
import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;

/**
 * 90fps Hardware-Accelerated SurfaceView with Classic Supreme Duelist UI & 4-Corner Multi-Touch.
 */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    public static final int SCR_MENU = 0;
    public static final int SCR_LOADOUT = 1;
    public static final int SCR_PLAY = 2;
    public static final int SCR_SETTINGS = 3;

    private static final float FIXED_DT = 1f / 120f;

    private final Settings settings;
    private final SoundSynth sfx;
    private final GameWorld world;

    private volatile boolean running = false;
    private Thread renderThread;
    private int viewW = 2400, viewH = 1080;

    private int screen = SCR_MENU;
    private int prevScreen = SCR_MENU;
    private boolean paused = false;
    private int selectedMode = GameWorld.MODE_1P;
    private float menuAnimTime = 0f;

    // 4-Player Multi-Touch Joystick State (pointerId locked per slot!)
    private final int[] joyPid = { -1, -1, -1, -1 };
    private final float[] joyBaseX = new float[4];
    private final float[] joyBaseY = new float[4];
    private final float[] joyKnobX = new float[4];
    private final float[] joyKnobY = new float[4];

    // Dedicated button tracking & reusable drawing objects (Zero-GC)
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path previewPath = new Path();
    private final RectF tmpRect = new RectF();

    // Simple UI hit-box registry per frame (max 48 buttons, zero allocation)
    private static final int MAX_BTNS = 48;
    private final float[] bL = new float[MAX_BTNS];
    private final float[] bT = new float[MAX_BTNS];
    private final float[] bR = new float[MAX_BTNS];
    private final float[] bB = new float[MAX_BTNS];
    private final int[] bId = new int[MAX_BTNS];
    private int btnCount = 0;

    // Button IDs
    private static final int ID_MODE_BASE = 100;      // 100..105
    private static final int ID_BATTLE_MODE = 110;
    private static final int ID_SETTINGS = 111;
    private static final int ID_BACK = 112;
    private static final int ID_PLAY = 113;
    private static final int ID_MAP_PREV = 114;
    private static final int ID_MAP_NEXT = 115;
    private static final int ID_TEAM_TOGGLE = 116;
    private static final int ID_PAUSE = 117;
    private static final int ID_REMATCH = 118;
    private static final int ID_RESUME = 119;
    private static final int ID_UPG_BASE = 130;       // 130..132
    private static final int ID_SET_BASE = 200;       // 200..215
    // Per-player loadout buttons: 300 + slot*20 + action
    private static final int ID_P_BASE = 300;
    private static final int ACT_CHAR_PREV = 0;
    private static final int ACT_CHAR_NEXT = 1;
    private static final int ACT_WEAP_PREV = 2;
    private static final int ACT_WEAP_NEXT = 3;
    private static final int ACT_RANDOM = 4;
    private static final int ACT_MIX = 5;
    private static final int ACT_ROLE = 6; // Human / CPU / AI level / OFF

    public GameView(Context ctx) {
        super(ctx);
        this.settings = new Settings(ctx);
        this.sfx = new SoundSynth();
        this.sfx.setEnabled(settings.sfxEnabled);
        this.world = new GameWorld(settings, sfx);
        getHolder().addCallback(this);
        setFocusable(true);
    }

    public boolean onBackPressed() {
        if (screen == SCR_SETTINGS) {
            screen = prevScreen;
            return true;
        }
        if (screen == SCR_PLAY) {
            if (paused || world.roundOver) {
                paused = false;
                screen = SCR_MENU;
            } else {
                paused = true;
            }
            return true;
        }
        if (screen == SCR_LOADOUT) {
            screen = SCR_MENU;
            return true;
        }
        return false;
    }

    public void onResumeActivity() {
        sfx.start();
    }

    public void onPauseActivity() {
        if (screen == SCR_PLAY && !world.roundOver) paused = true;
        sfx.stop();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        renderThread = new Thread(this, "SD-Render90");
        renderThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        viewW = Math.max(1, width);
        viewH = Math.max(1, height);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (renderThread != null) {
            try { renderThread.join(300); } catch (InterruptedException ignored) {}
            renderThread = null;
        }
    }

    @Override
    public void run() {
        long prevNs = System.nanoTime();
        float acc = 0f;
        while (running) {
            long now = System.nanoTime();
            float frameDt = (now - prevNs) / 1_000_000_000f;
            prevNs = now;
            if (frameDt > 0.05f) frameDt = 0.05f;
            menuAnimTime += frameDt;

            if (screen == SCR_PLAY && !paused) {
                acc += frameDt;
                int steps = 0;
                while (acc >= FIXED_DT && steps < 4) {
                    world.step(FIXED_DT);
                    acc -= FIXED_DT;
                    steps++;
                }
            }

            SurfaceHolder holder = getHolder();
            if (!holder.getSurface().isValid()) continue;
            Canvas c = null;
            try {
                c = holder.lockHardwareCanvas();
            } catch (Throwable t) {
                try { c = holder.lockCanvas(); } catch (Throwable ignored) {}
            }
            if (c != null) {
                try {
                    drawFrame(c);
                } finally {
                    try { holder.unlockCanvasAndPost(c); } catch (Throwable ignored) {}
                }
            }
        }
    }

    private void resetBtns() { btnCount = 0; }

    private void addBtn(int id, float l, float t, float r, float b) {
        if (btnCount >= MAX_BTNS) return;
        bId[btnCount] = id;
        bL[btnCount] = l; bT[btnCount] = t;
        bR[btnCount] = r; bB[btnCount] = b;
        btnCount++;
    }

    private void drawBtn(Canvas c, int id, float l, float t, float r, float b,
                         String label, int fillCol, int borderCol, int textCol, float textSize) {
        addBtn(id, l, t, r, b);
        tmpRect.set(l, t, r, b);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fillCol);
        c.drawRoundRect(tmpRect, 16f, 16f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(borderCol);
        c.drawRoundRect(tmpRect, 16f, 16f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(textCol);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(textSize);
        paint.setFakeBoldText(true);
        c.drawText(label, (l + r) * 0.5f, (t + b) * 0.5f + textSize * 0.34f, paint);
    }

    private void drawFrame(Canvas c) {
        resetBtns();
        if (screen == SCR_MENU) drawMainMenu(c);
        else if (screen == SCR_LOADOUT) drawLoadout(c);
        else if (screen == SCR_SETTINGS) drawSettings(c);
        else drawGameplay(c);
    }

    // =========================================================================
    // 1. CLASSIC SUPREME DUELIST MAIN MENU (Landscape, AMOLED Black, Zero Ads)
    // =========================================================================
    private void drawMainMenu(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000);
        c.drawRect(0, 0, viewW, viewH, paint);

        // Subtle animated neon backdrop lines
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(0x1800E5FF);
        float off = (menuAnimTime * 40f) % 120f;
        for (float x = -120 + off; x < viewW; x += 120f) c.drawLine(x, 0, x, viewH, paint);

        // Classic Bold Title
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(viewH * 0.088f);
        paint.setColor(0xFF00E5FF);
        c.drawText("SUPREME DUELIST", viewW * 0.5f - 3f, viewH * 0.16f, paint);
        paint.setColor(0xFFFFFFFF);
        c.drawText("SUPREME DUELIST", viewW * 0.5f, viewH * 0.155f, paint);

        paint.setTextSize(viewH * 0.032f);
        paint.setColor(0xFF94A3B8);
        c.drawText("LITE v1.0  •  90FPS  •  20 WEAPONS  •  16 HEROES  •  1-4 PLAYERS",
            viewW * 0.5f, viewH * 0.215f, paint);

        // Classic Horizontal Big Mode Cards (2 rows x 3 cols)
        String[] modeTitles = { "1 PLAYER", "2 PLAYERS", "3P / 4P", "SURVIVAL", "SOCCER", "2v2 CHAOS" };
        String[] modeSubs   = { "VS Smart AI", "1 HP Split", "FFA / 2v2", "Zombie Co-op", "1v1 / 2v2", "Double Trouble" };
        int[] modeCols      = { 0xFF00E5FF, 0xFFFF2E93, 0xFFA855F7, 0xFF22C55E, 0xFFFACC15, 0xFFF97316 };

        float cardW = viewW * 0.255f;
        float cardH = viewH * 0.22f;
        float gapX = viewW * 0.03f;
        float gapY = viewH * 0.045f;
        float startX = (viewW - (cardW * 3 + gapX * 2)) * 0.5f;
        float startY = viewH * 0.28f;

        for (int i = 0; i < 6; i++) {
            int col = i % 3;
            int row = i / 3;
            float l = startX + col * (cardW + gapX);
            float t = startY + row * (cardH + gapY);
            drawBtn(c, ID_MODE_BASE + i, l, t, l + cardW, t + cardH,
                modeTitles[i], 0xFF0F172A, modeCols[i], 0xFFFFFFFF, viewH * 0.045f);
            paint.setTextSize(viewH * 0.028f);
            paint.setColor(modeCols[i]);
            c.drawText(modeSubs[i], l + cardW * 0.5f, t + cardH * 0.78f, paint);
        }

        // Bottom Bar: Battle Mode Pill + Settings Gear + Best Record
        float barY = viewH * 0.82f;
        float barH = viewH * 0.11f;
        drawBtn(c, ID_BATTLE_MODE, startX, barY, startX + cardW * 1.9f, barY + barH,
            "BATTLE MODE: " + Settings.BATTLE_MODE_NAMES[settings.battleMode].toUpperCase(),
            0xFF111827, 0xFF38BDF8, 0xFF38BDF8, viewH * 0.034f);

        drawBtn(c, ID_SETTINGS, startX + cardW * 2.05f, barY, startX + cardW * 3 + gapX * 2, barY + barH,
            "SETTINGS", 0xFF111827, 0xFFE2E8F0, 0xFFFFFFFF, viewH * 0.036f);

        if (settings.bestSurvivalWave > 0 || settings.winStreakHardCpu > 0) {
            paint.setTextSize(viewH * 0.025f);
            paint.setColor(0xFF64748B);
            c.drawText("Best Wave: " + settings.bestSurvivalWave + "  |  Hard AI Streak: " + settings.winStreakHardCpu,
                viewW * 0.5f, viewH * 0.975f, paint);
        }
    }

    // =========================================================================
    // 2. CLASSIC SUPREME PRE-MATCH LOADOUT (2P Side-by-Side OR 4P Corner Cards)
    // =========================================================================
    private void drawLoadout(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000);
        c.drawRect(0, 0, viewW, viewH, paint);

        // Top Bar: Back + Title + Settings
        drawBtn(c, ID_BACK, viewW * 0.02f, viewH * 0.03f, viewW * 0.12f, viewH * 0.12f,
            "< BACK", 0xFF111827, 0xFF64748B, 0xFFFFFFFF, viewH * 0.032f);
        drawBtn(c, ID_SETTINGS, viewW * 0.86f, viewH * 0.03f, viewW * 0.98f, viewH * 0.12f,
            "SETTINGS", 0xFF111827, 0xFF64748B, 0xFFFFFFFF, viewH * 0.03f);

        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(viewH * 0.048f);
        paint.setColor(0xFFFFFFFF);
        String header = (selectedMode == GameWorld.MODE_1P) ? "1 PLAYER DUEL"
            : (selectedMode == GameWorld.MODE_2P ? "2 PLAYERS VERSUS"
            : (selectedMode == GameWorld.MODE_4P ? "3P / 4P ARENA"
            : (selectedMode == GameWorld.MODE_SURVIVAL ? "ZOMBIE SURVIVAL"
            : (selectedMode == GameWorld.MODE_SOCCER ? "RAGDOLL SOCCER" : "DOUBLE TROUBLE 2v2"))));
        c.drawText(header, viewW * 0.5f, viewH * 0.095f, paint);

        boolean fourPanel = (selectedMode == GameWorld.MODE_4P || selectedMode == GameWorld.MODE_DOUBLE_TROUBLE);
        if (fourPanel) {
            float pw = viewW * 0.34f;
            float ph = viewH * 0.37f;
            drawPlayerPanel(c, 0, viewW * 0.03f, viewH * 0.16f, pw, ph, true);
            drawPlayerPanel(c, 1, viewW * 0.63f, viewH * 0.16f, pw, ph, true);
            drawPlayerPanel(c, 2, viewW * 0.03f, viewH * 0.57f, pw, ph, true);
            drawPlayerPanel(c, 3, viewW * 0.63f, viewH * 0.57f, pw, ph, true);
        } else {
            // Classic Supreme 2-Column Side-by-Side!
            float pw = viewW * 0.34f;
            float ph = viewH * 0.76f;
            drawPlayerPanel(c, 0, viewW * 0.03f, viewH * 0.17f, pw, ph, false);
            drawPlayerPanel(c, 1, viewW * 0.63f, viewH * 0.17f, pw, ph, false);
        }

        // Center Dock: Map Picker + Team/Mode Toggle + Big PLAY Button
        float cx = viewW * 0.39f;
        float cw = viewW * 0.22f;
        if (selectedMode != GameWorld.MODE_SOCCER && selectedMode != GameWorld.MODE_SURVIVAL) {
            paint.setTextSize(viewH * 0.03f);
            paint.setColor(0xFF94A3B8);
            c.drawText("MAP", cx + cw * 0.5f, viewH * 0.26f, paint);

            tmpRect.set(cx, viewH * 0.28f, cx + cw, viewH * 0.42f);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF0F172A);
            c.drawRoundRect(tmpRect, 14f, 14f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.5f); paint.setColor(0xFF38BDF8);
            c.drawRoundRect(tmpRect, 14f, 14f, paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFFFFF);
            paint.setTextSize(viewH * 0.031f);
            c.drawText(ArenaDef.NAMES[world.arenaId], cx + cw * 0.5f, viewH * 0.365f, paint);

            drawBtn(c, ID_MAP_PREV, cx, viewH * 0.44f, cx + cw * 0.46f, viewH * 0.53f,
                "<", 0xFF1E293B, 0xFF38BDF8, 0xFFFFFFFF, viewH * 0.04f);
            drawBtn(c, ID_MAP_NEXT, cx + cw * 0.54f, viewH * 0.44f, cx + cw, viewH * 0.53f,
                ">", 0xFF1E293B, 0xFF38BDF8, 0xFFFFFFFF, viewH * 0.04f);
        } else {
            paint.setTextSize(viewH * 0.032f);
            paint.setColor(0xFF4ADE80);
            c.drawText(selectedMode == GameWorld.MODE_SOCCER ? "SOCCER PITCH" : "ZOMBIE ARENA",
                cx + cw * 0.5f, viewH * 0.36f, paint);
        }

        if (selectedMode == GameWorld.MODE_4P) {
            drawBtn(c, ID_TEAM_TOGGLE, cx, viewH * 0.57f, cx + cw, viewH * 0.67f,
                world.team2v2 ? "MODE: 2v2 TEAM" : "MODE: 4P FFA",
                0xFF1E1B4B, 0xFFA855F7, 0xFFFFFFFF, viewH * 0.03f);
        } else {
            drawBtn(c, ID_BATTLE_MODE, cx, viewH * 0.57f, cx + cw, viewH * 0.67f,
                Settings.BATTLE_MODE_NAMES[settings.battleMode],
                0xFF111827, 0xFFFACC15, 0xFFFACC15, viewH * 0.028f);
        }

        // Big PLAY Button
        drawBtn(c, ID_PLAY, cx, viewH * 0.72f, cx + cw, viewH * 0.90f,
            "FIGHT!", 0xFF00C853, 0xFF69F0AE, 0xFF000000, viewH * 0.055f);
    }

    private void drawPlayerPanel(Canvas c, int slot, float x, float y, float w, float h, boolean compact) {
        Fighter f = world.fighters[slot];
        int border = f.color;

        tmpRect.set(x, y, x + w, y + h);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0B1120);
        c.drawRoundRect(tmpRect, 18f, 18f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(border);
        c.drawRoundRect(tmpRect, 18f, 18f, paint);

        int baseId = ID_P_BASE + slot * 20;
        // Header + Role Toggle (Human / CPU / AI Level)
        String roleLbl;
        if (slot == 0) roleLbl = "P1 HUMAN";
        else if (selectedMode == GameWorld.MODE_2P) roleLbl = "P2 HUMAN";
        else if (selectedMode == GameWorld.MODE_1P) roleLbl = "CPU: " + Settings.AI_NAMES[f.aiLevel];
        else if (selectedMode == GameWorld.MODE_SURVIVAL) roleLbl = f.isCpu ? "SOLO (1P)" : "P2 CO-OP";
        else roleLbl = (slot >= world.activePlayerCount) ? "OFF" : (f.isCpu ? "CPU " + Settings.AI_NAMES[f.aiLevel] : "P" + (slot + 1) + " HUMAN");

        float headerH = compact ? h * 0.22f : h * 0.11f;
        drawBtn(c, baseId + ACT_ROLE, x + 10, y + 8, x + w * 0.62f, y + headerH,
            roleLbl, 0xFF1E293B, border, border, compact ? viewH * 0.026f : viewH * 0.03f);
        drawBtn(c, baseId + ACT_RANDOM, x + w * 0.65f, y + 8, x + w * 0.81f, y + headerH,
            "?", 0xFF1E293B, 0xFFFACC15, 0xFFFACC15, compact ? viewH * 0.028f : viewH * 0.034f);
        drawBtn(c, baseId + ACT_MIX, x + w * 0.83f, y + 8, x + w - 10, y + headerH,
            "MIX", 0xFF1E293B, 0xFF38BDF8, 0xFF38BDF8, compact ? viewH * 0.022f : viewH * 0.026f);

        // Live Animated Stickman Preview (only in full 2-column mode to keep 4P super clean)
        if (!compact) {
            float px = x + w * 0.5f;
            float py = y + h * 0.42f;
            float bob = (float) Math.sin(menuAnimTime * 4f + slot) * 6f;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(8f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(f.color);
            c.drawLine(px, py - 24 + bob, px, py + 28 + bob, paint);
            c.drawLine(px, py + 28 + bob, px - 20, py + 76, paint);
            c.drawLine(px, py + 28 + bob, px + 20, py + 76, paint);
            c.drawLine(px, py - 14 + bob, px - 28, py + 12 + bob, paint);
            c.drawLine(px, py - 14 + bob, px + 34, py - 6 + bob, paint);
            CharacterDef.drawHead(c, paint, previewPath, f.headId, px, py - 46 + bob, 20f,
                slot % 2 == 0 ? 1f : -1f, 0.5f, menuAnimTime, f.color);
            WeaponDef.drawWeapon(c, paint, WeaponDef.get(f.weaponId),
                px + 34, py - 6 + bob, px + 98, py - 42 + bob, 1.0f, true, WeaponDef.get(f.weaponId).accentColor);
        }

        // Character Selector Row
        float row1T = compact ? y + h * 0.30f : y + h * 0.65f;
        float rowH = compact ? h * 0.28f : h * 0.13f;
        drawBtn(c, baseId + ACT_CHAR_PREV, x + 10, row1T, x + w * 0.18f, row1T + rowH,
            "<", 0xFF1E293B, border, 0xFFFFFFFF, viewH * 0.035f);
        drawBtn(c, baseId + ACT_CHAR_NEXT, x + w * 0.82f, row1T, x + w - 10, row1T + rowH,
            ">", 0xFF1E293B, border, 0xFFFFFFFF, viewH * 0.035f);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(compact ? viewH * 0.027f : viewH * 0.032f);
        c.drawText(CharacterDef.get(f.charId).name, x + w * 0.5f, row1T + rowH * 0.58f, paint);

        // Weapon Selector Row
        float row2T = compact ? y + h * 0.64f : y + h * 0.82f;
        drawBtn(c, baseId + ACT_WEAP_PREV, x + 10, row2T, x + w * 0.18f, row2T + rowH,
            "<", 0xFF1E293B, 0xFFFACC15, 0xFFFFFFFF, viewH * 0.035f);
        drawBtn(c, baseId + ACT_WEAP_NEXT, x + w * 0.82f, row2T, x + w - 10, row2T + rowH,
            ">", 0xFF1E293B, 0xFFFACC15, 0xFFFFFFFF, viewH * 0.035f);
        WeaponDef wd = WeaponDef.get(f.weaponId);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFACC15);
        paint.setTextSize(compact ? viewH * 0.026f : viewH * 0.031f);
        c.drawText(wd.name, x + w * 0.5f, row2T + rowH * 0.55f, paint);
        if (!compact) {
            paint.setColor(0xFF94A3B8);
            paint.setTextSize(viewH * 0.021f);
            c.drawText(wd.tag, x + w * 0.5f, row2T + rowH * 0.90f, paint);
        }
    }

    // =========================================================================
    // 3. CLASSIC SUPREME SETTINGS OVERLAY
    // =========================================================================
    private void drawSettings(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000);
        c.drawRect(0, 0, viewW, viewH, paint);

        drawBtn(c, ID_BACK, viewW * 0.03f, viewH * 0.04f, viewW * 0.15f, viewH * 0.13f,
            "< DONE", 0xFF00C853, 0xFF69F0AE, 0xFF000000, viewH * 0.034f);

        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(viewH * 0.052f);
        c.drawText("GAME SETTINGS", viewW * 0.5f, viewH * 0.105f, paint);

        String[] labels = {
            "Energy Shield: " + (settings.energyShield ? "ON (Shield)" : "OFF (Bend Down)"),
            "Instant KO (Lava): " + (settings.instantKo ? "ON" : "OFF (Damage)"),
            "Gravity: " + Settings.GRAVITY_NAMES[settings.gravityMode],
            "Char Skill Passive: " + (settings.charPassives ? "ON" : "OFF"),
            "Health Numbers: " + (settings.showHealthNum ? "ON" : "OFF"),
            "Dynamic Camera: " + (settings.dynamicCamera ? "ON" : "FIXED"),
            "Big Head Mode: " + (settings.bigHead ? "ON" : "OFF"),
            "One-Hit KO: " + (settings.oneHitKo ? "ON" : "OFF"),
            "Sudden Death Lava: " + (settings.suddenDeath ? "ON" : "OFF"),
            "Dedicated Skill Btn: " + (settings.dedicatedSkillBtn ? "ON" : "CLASSIC"),
            "Soccer Goalkeeper: " + (settings.soccerGoalkeeper ? "ON" : "OFF"),
            "Soccer Weapons: " + (settings.soccerWeapons ? "ON" : "OFF"),
            "Soccer Turrets: " + (settings.soccerTurrets ? "ON" : "OFF"),
            "Sound FX (Synth): " + (settings.sfxEnabled ? "ON" : "OFF")
        };

        float colW = viewW * 0.43f;
        float rowH = viewH * 0.095f;
        float gapX = viewW * 0.04f;
        float gapY = viewH * 0.018f;
        float sx = viewW * 0.05f;
        float sy = viewH * 0.17f;

        for (int i = 0; i < labels.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float l = sx + col * (colW + gapX);
            float t = sy + row * (rowH + gapY);
            boolean isOn = labels[i].contains("ON") || labels[i].contains("Normal");
            drawBtn(c, ID_SET_BASE + i, l, t, l + colW, t + rowH,
                labels[i], 0xFF0F172A, isOn ? 0xFF00E5FF : 0xFF475569,
                isOn ? 0xFFFFFFFF : 0xFF94A3B8, viewH * 0.029f);
        }
    }

    // =========================================================================
    // 4. IN-GAME RENDER + MINIMALIST HUD + 4-CORNER FLOATING JOYSTICKS
    // =========================================================================
    private void drawGameplay(Canvas c) {
        world.render(c, paint, viewW, viewH);

        // Minimalist Classic Top HUD
        if (settings.battleMode != Settings.BM_NO_HEALTH_BAR) {
            drawCornerHud(c);
        }

        // Top-Center Pause Button
        drawBtn(c, ID_PAUSE, viewW * 0.47f, viewH * 0.02f, viewW * 0.53f, viewH * 0.10f,
            "||", 0xAA0F172A, 0xFF64748B, 0xFFFFFFFF, viewH * 0.035f);

        // Draw active floating joysticks (with glowing multi-color ability ring!)
        float maxR = Math.min(viewW, viewH) * 0.105f;
        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active || f.isCpu || !f.alive) continue;
            if (joyPid[i] >= 0) {
                float bx = joyBaseX[i], by = joyBaseY[i];
                float kx = joyKnobX[i], ky = joyKnobY[i];
                // Base ring
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4f);
                paint.setColor(0x55FFFFFF);
                c.drawCircle(bx, by, maxR, paint);

                // Multi-color Skill Charge Arc!
                int abCol = f.currentAbilityColor();
                paint.setStrokeWidth(f.skillCharge >= 1f ? 7f : 4f);
                paint.setColor(f.skillCharge >= 1f ? abCol : ((abCol & 0x00FFFFFF) | 0x88000000));
                tmpRect.set(bx - maxR, by - maxR, bx + maxR, by + maxR);
                c.drawArc(tmpRect, -90f, 360f * f.skillCharge, false, paint);

                // Knob
                paint.setStyle(Paint.Style.FILL);
                paint.setColor((f.color & 0x00FFFFFF) | 0xCC000000);
                c.drawCircle(kx, ky, maxR * 0.42f, paint);
            }
        }

        // Survival Wave Upgrade Picker
        if (world.waitingUpgrade) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC000000);
            c.drawRect(0, 0, viewW, viewH, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(0xFFC084FC);
            paint.setTextSize(viewH * 0.06f);
            c.drawText("WAVE " + world.survivalWave + " CLEAR! CHOOSE UPGRADE", viewW * 0.5f, viewH * 0.28f, paint);
            float bw = viewW * 0.26f, bh = viewH * 0.24f, gx = viewW * 0.03f;
            float sx = (viewW - (bw * 3 + gx * 2)) * 0.5f;
            for (int k = 0; k < 3; k++) {
                float l = sx + k * (bw + gx);
                drawBtn(c, ID_UPG_BASE + k, l, viewH * 0.38f, l + bw, viewH * 0.38f + bh,
                    GameWorld.UPGRADE_NAMES[world.upgradeChoices[k]],
                    0xFF1E1B4B, 0xFFC084FC, 0xFFFFFFFF, viewH * 0.033f);
            }
            return;
        }

        // Pause Overlay
        if (paused) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xBB000000);
            c.drawRect(0, 0, viewW, viewH, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(viewH * 0.065f);
            c.drawText("PAUSED", viewW * 0.5f, viewH * 0.30f, paint);
            drawBtn(c, ID_RESUME, viewW * 0.36f, viewH * 0.38f, viewW * 0.64f, viewH * 0.51f,
                "RESUME", 0xFF00C853, 0xFF69F0AE, 0xFF000000, viewH * 0.042f);
            drawBtn(c, ID_REMATCH, viewW * 0.36f, viewH * 0.54f, viewW * 0.64f, viewH * 0.67f,
                "RESTART", 0xFF1E293B, 0xFF00E5FF, 0xFFFFFFFF, viewH * 0.042f);
            drawBtn(c, ID_BACK, viewW * 0.36f, viewH * 0.70f, viewW * 0.64f, viewH * 0.83f,
                "MAIN MENU", 0xFF1E293B, 0xFFEF4444, 0xFFFFFFFF, viewH * 0.042f);
            return;
        }

        // Round Over -> Instant Rematch (<0.4s) Overlay
        if (world.roundOver && world.roundEndTimer > 0.35f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xAA000000);
            c.drawRect(0, viewH * 0.22f, viewW, viewH * 0.78f, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(world.winnerColor);
            paint.setTextSize(viewH * 0.072f);
            c.drawText(world.winnerText, viewW * 0.5f, viewH * 0.40f, paint);

            drawBtn(c, ID_REMATCH, viewW * 0.26f, viewH * 0.52f, viewW * 0.48f, viewH * 0.68f,
                "REMATCH", 0xFF00C853, 0xFF69F0AE, 0xFF000000, viewH * 0.046f);
            drawBtn(c, ID_BACK, viewW * 0.52f, viewH * 0.52f, viewW * 0.74f, viewH * 0.68f,
                "MENU", 0xFF1E293B, 0xFF94A3B8, 0xFFFFFFFF, viewH * 0.046f);
        }
    }

    private void drawCornerHud(Canvas c) {
        float barW = viewW * 0.24f;
        float barH = viewH * 0.036f;
        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active) continue;
            float x = (i % 2 == 0) ? viewW * 0.025f : viewW * 0.975f - barW;
            float y = (i < 2) ? viewH * 0.03f : viewH * 0.91f;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xAA0F172A);
            c.drawRoundRect(x, y, x + barW, y + barH, 8f, 8f, paint);

            float ratio = Math.max(0f, Math.min(1f, f.hp / Math.max(1f, f.maxHp)));
            paint.setColor(f.color);
            c.drawRoundRect(x, y, x + barW * ratio, y + barH, 8f, 8f, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(0xAAFFFFFF);
            c.drawRoundRect(x, y, x + barW, y + barH, 8f, 8f, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(i % 2 == 0 ? Paint.Align.LEFT : Paint.Align.RIGHT);
            paint.setTextSize(viewH * 0.025f);
            paint.setColor(0xFFFFFFFF);
            String name = CharacterDef.get(f.charId).name + " [" + f.wins + "]";
            if (settings.showHealthNum) name += "  " + (int) Math.ceil(Math.max(0f, f.hp));
            c.drawText(name, i % 2 == 0 ? x + 6 : x + barW - 6, y + barH + viewH * 0.028f, paint);
        }

        // Soccer Score / Survival Wave badge
        if (world.gameMode == GameWorld.MODE_SOCCER) {
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(viewH * 0.052f);
            paint.setColor(0xFFFFFFFF);
            c.drawText(world.soccerScoreL + "  -  " + world.soccerScoreR, viewW * 0.5f, viewH * 0.16f, paint);
        } else if (world.gameMode == GameWorld.MODE_SURVIVAL) {
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(viewH * 0.036f);
            paint.setColor(0xFFC084FC);
            c.drawText("WAVE " + world.survivalWave, viewW * 0.5f, viewH * 0.15f, paint);
        }
    }

    // =========================================================================
    // MULTI-TOUCH INPUT HANDLER (Hard-Partitioned 2P & 4-Corner Anti-Collision)
    // =========================================================================
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int pid = e.getPointerId(idx);
        float tx = e.getX(idx);
        float ty = e.getY(idx);

        // UI Button Hits (Menu / Loadout / Settings / Pause / Rematch / Upgrades)
        boolean uiActive = (screen != SCR_PLAY) || paused || world.roundOver || world.waitingUpgrade;
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int hit = findHitBtn(tx, ty);
            if (hit >= 0) {
                handleBtnClick(hit);
                return true;
            }
            if (uiActive) return true;

            // Assign pointer to human fighter quadrant/half (locked by pointerId!)
            int slot = resolveTouchSlot(tx, ty);
            if (slot >= 0 && joyPid[slot] < 0) {
                joyPid[slot] = pid;
                joyBaseX[slot] = tx;
                joyBaseY[slot] = ty;
                joyKnobX[slot] = tx;
                joyKnobY[slot] = ty;
                world.fighters[slot].inActive = true;
                world.fighters[slot].inX = 0f;
                world.fighters[slot].inY = 0f;
            }
            return true;
        }

        if (uiActive) return true;

        float maxR = Math.min(viewW, viewH) * 0.105f;
        if (action == MotionEvent.ACTION_MOVE) {
            int pc = e.getPointerCount();
            for (int p = 0; p < pc; p++) {
                int id = e.getPointerId(p);
                for (int s = 0; s < 4; s++) {
                    if (joyPid[s] == id) {
                        float mx = e.getX(p), my = e.getY(p);
                        float dx = mx - joyBaseX[s];
                        float dy = my - joyBaseY[s];
                        float dist = (float) Math.hypot(dx, dy);
                        if (dist > maxR * 1.35f) {
                            // Smooth constrained follow-leash
                            float pull = dist - maxR * 1.35f;
                            joyBaseX[s] += (dx / dist) * pull;
                            joyBaseY[s] += (dy / dist) * pull;
                            dx = mx - joyBaseX[s];
                            dy = my - joyBaseY[s];
                            dist = (float) Math.hypot(dx, dy);
                        }
                        float clamped = Math.min(dist, maxR);
                        float nx = (dist > 0.01f) ? (dx / dist) : 0f;
                        float ny = (dist > 0.01f) ? (dy / dist) : 0f;
                        joyKnobX[s] = joyBaseX[s] + nx * clamped;
                        joyKnobY[s] = joyBaseY[s] + ny * clamped;
                        float norm = clamped / maxR;
                        if (norm < 0.12f) {
                            world.fighters[s].inX = 0f;
                            world.fighters[s].inY = 0f;
                        } else {
                            world.fighters[s].inX = nx * norm;
                            world.fighters[s].inY = ny * norm;
                        }
                        world.fighters[s].inActive = true;
                    }
                }
            }
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
            for (int s = 0; s < 4; s++) {
                if (joyPid[s] == pid) {
                    joyPid[s] = -1;
                    world.fighters[s].inActive = false;
                    world.fighters[s].inX = 0f;
                    world.fighters[s].inY = 0f;
                }
            }
            return true;
        }
        return true;
    }

    private int resolveTouchSlot(float x, float y) {
        // Count human players
        int humans = 0;
        for (int i = 0; i < 4; i++) if (world.fighters[i].active && !world.fighters[i].isCpu) humans++;
        if (humans <= 1) {
            // 1P: Left side joystick; right side tap triggers skill if dedicated mode
            if (settings.dedicatedSkillBtn && x > viewW * 0.65f) {
                world.fighters[0].triggerSkillReq = true;
                return -1;
            }
            return (world.fighters[0].active && !world.fighters[0].isCpu) ? 0 : -1;
        }
        if (humans == 2 && !(world.fighters[2].active && !world.fighters[2].isCpu)
                        && !(world.fighters[3].active && !world.fighters[3].isCpu)) {
            // Hard partition 2P: <47% P1 | 47-53% dead strip | >53% P2
            if (x < viewW * 0.47f) return 0;
            if (x > viewW * 0.53f) return 1;
            return -1;
        }
        // 3P / 4P Classic 4-Corner Quadrants:
        // P1 Bottom-Left, P2 Bottom-Right, P3 Top-Left, P4 Top-Right
        boolean left = x < viewW * 0.48f;
        boolean right = x > viewW * 0.52f;
        boolean bottom = y > viewH * 0.50f;
        int cand = -1;
        if (left && bottom) cand = 0;
        else if (right && bottom) cand = 1;
        else if (left && !bottom) cand = 2;
        else if (right && !bottom) cand = 3;
        if (cand >= 0 && world.fighters[cand].active && !world.fighters[cand].isCpu) return cand;
        return -1;
    }

    private int findHitBtn(float x, float y) {
        for (int i = btnCount - 1; i >= 0; i--) {
            if (x >= bL[i] && x <= bR[i] && y >= bT[i] && y <= bB[i]) return bId[i];
        }
        return -1;
    }

    private void handleBtnClick(int id) {
        sfx.play(SoundSynth.SFX_CLICK, 0.8f);
        if (id >= ID_MODE_BASE && id < ID_MODE_BASE + 6) {
            selectedMode = id - ID_MODE_BASE;
            if (selectedMode == GameWorld.MODE_4P || selectedMode == GameWorld.MODE_DOUBLE_TROUBLE) {
                world.activePlayerCount = 4;
            } else {
                world.activePlayerCount = 2;
            }
            screen = SCR_LOADOUT;
            return;
        }
        if (id == ID_BATTLE_MODE) {
            settings.battleMode = (settings.battleMode + 1) % Settings.BATTLE_MODE_NAMES.length;
            settings.save();
            return;
        }
        if (id == ID_SETTINGS) {
            prevScreen = screen;
            screen = SCR_SETTINGS;
            return;
        }
        if (id == ID_BACK) {
            if (screen == SCR_SETTINGS) screen = prevScreen;
            else { paused = false; screen = SCR_MENU; }
            return;
        }
        if (id == ID_MAP_PREV) {
            world.arenaId = (world.arenaId - 1 + ArenaDef.NAMES.length) % ArenaDef.NAMES.length;
            return;
        }
        if (id == ID_MAP_NEXT) {
            world.arenaId = (world.arenaId + 1) % ArenaDef.NAMES.length;
            return;
        }
        if (id == ID_TEAM_TOGGLE) {
            world.team2v2 = !world.team2v2;
            return;
        }
        if (id == ID_PLAY) {
            for (int i = 0; i < 4; i++) joyPid[i] = -1;
            paused = false;
            world.startMatch(selectedMode);
            screen = SCR_PLAY;
            return;
        }
        if (id == ID_PAUSE) {
            paused = !paused;
            return;
        }
        if (id == ID_RESUME) {
            paused = false;
            return;
        }
        if (id == ID_REMATCH) {
            for (int i = 0; i < 4; i++) joyPid[i] = -1;
            paused = false;
            world.resetRound();
            return;
        }
        if (id >= ID_UPG_BASE && id < ID_UPG_BASE + 3) {
            world.applySurvivalUpgrade(id - ID_UPG_BASE);
            return;
        }
        if (id >= ID_SET_BASE && id < ID_SET_BASE + 16) {
            int s = id - ID_SET_BASE;
            switch (s) {
                case 0: settings.energyShield = !settings.energyShield; break;
                case 1: settings.instantKo = !settings.instantKo; break;
                case 2: settings.gravityMode = (settings.gravityMode + 1) % 3; break;
                case 3: settings.charPassives = !settings.charPassives; break;
                case 4: settings.showHealthNum = !settings.showHealthNum; break;
                case 5: settings.dynamicCamera = !settings.dynamicCamera; break;
                case 6: settings.bigHead = !settings.bigHead; break;
                case 7: settings.oneHitKo = !settings.oneHitKo; break;
                case 8: settings.suddenDeath = !settings.suddenDeath; break;
                case 9: settings.dedicatedSkillBtn = !settings.dedicatedSkillBtn; break;
                case 10: settings.soccerGoalkeeper = !settings.soccerGoalkeeper; break;
                case 11: settings.soccerWeapons = !settings.soccerWeapons; break;
                case 12: settings.soccerTurrets = !settings.soccerTurrets; break;
                case 13: settings.sfxEnabled = !settings.sfxEnabled; sfx.setEnabled(settings.sfxEnabled); break;
            }
            settings.save();
            return;
        }
        if (id >= ID_P_BASE) {
            int slot = (id - ID_P_BASE) / 20;
            int act = (id - ID_P_BASE) % 20;
            if (slot < 0 || slot >= 4) return;
            Fighter f = world.fighters[slot];
            switch (act) {
                case ACT_CHAR_PREV:
                    f.charId = (f.charId - 1 + CharacterDef.ALL.length) % CharacterDef.ALL.length;
                    f.headId = f.charId; f.bodyId = f.charId; f.capeId = f.charId;
                    break;
                case ACT_CHAR_NEXT:
                    f.charId = (f.charId + 1) % CharacterDef.ALL.length;
                    f.headId = f.charId; f.bodyId = f.charId; f.capeId = f.charId;
                    break;
                case ACT_WEAP_PREV:
                    f.weaponId = (f.weaponId - 1 + WeaponDef.ALL.length) % WeaponDef.ALL.length;
                    break;
                case ACT_WEAP_NEXT:
                    f.weaponId = (f.weaponId + 1) % WeaponDef.ALL.length;
                    break;
                case ACT_RANDOM:
                    f.charId = world.randInt(CharacterDef.ALL.length);
                    f.headId = f.charId; f.bodyId = f.charId; f.capeId = f.charId;
                    f.weaponId = world.randInt(WeaponDef.ALL.length);
                    break;
                case ACT_MIX: // 3-Part Mix & Match (Head / Body / Cape)!
                    f.headId = (f.headId + 1) % CharacterDef.ALL.length;
                    f.capeId = (f.capeId + 3) % CharacterDef.ALL.length;
                    break;
                case ACT_ROLE:
                    if (slot == 0) {
                        f.color = GameWorld.CLASSIC_COLORS[(world.randInt(4))];
                    } else if (selectedMode == GameWorld.MODE_1P) {
                        f.aiLevel = (f.aiLevel + 1) % 4;
                    } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
                        f.isCpu = !f.isCpu;
                        world.activePlayerCount = f.isCpu ? 1 : 2;
                    } else {
                        if (slot >= world.activePlayerCount) {
                            world.activePlayerCount = slot + 1;
                            f.isCpu = false;
                        } else if (!f.isCpu) {
                            f.isCpu = true;
                            f.aiLevel = 1;
                        } else if (f.aiLevel < 3) {
                            f.aiLevel++;
                        } else if (slot >= 2) {
                            world.activePlayerCount = slot; // Turn OFF (3P mode!)
                        } else {
                            f.isCpu = false;
                        }
                    }
                    break;
            }
        }
    }
}
