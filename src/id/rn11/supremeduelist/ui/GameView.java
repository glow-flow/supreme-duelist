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
 * 90fps Hardware-Accelerated SurfaceView replicating Supreme Duelist v4.0.7 UI:
 * - Main Menu with top navy header, left/right silhouettes, right vertical 1P/2P/3P/4P stack,
 *   bottom-right Boss/Survival, bottom-left Battle Mode/Mini Games.
 * - Clean Loadout Screen with side icon strip (weapon/head/color1/color2), square white-bordered
 *   map box, 3P/4P tabbed Stick 1|2 & Stick 3|4 selector, side-drawer 3-column grid picker, and GO!.
 * - Authentic Game Settings screen with white rounded ON/OFF pill cards & orange slider bars.
 */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    public static final int SCR_MENU = 0;
    public static final int SCR_LOADOUT = 1;
    public static final int SCR_PLAY = 2;
    public static final int SCR_SETTINGS = 3;

    private static final int PICK_NONE = 0;
    private static final int PICK_WEAPON = 1;
    private static final int PICK_SKIN = 2;
    private static final int PICK_MINIGAME = 3;
    private static final int PICK_BATTLEMODE = 4;

    private static final float FIXED_DT = 1f / 120f;

    private static final int[] STICK_COLORS = {
        0xFF00E5FF, // Cyan
        0xFFFFEA00, // Yellow
        0xFFFF3B5C, // Red
        0xFF22C55E, // Green
        0xFFA855F7, // Purple
        0xFFFF8C00, // Orange
        0xFFF8FAFC, // White
        0xFFFF4FD8  // Pink
    };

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

    // 3P/4P active tab per side (left: 0 or 2, right: 1 or 3)
    private int leftTabSlot = 0;
    private int rightTabSlot = 1;

    // Side-Drawer Picker State
    private int pickerType = PICK_NONE;
    private int pickerSlot = 0;
    private boolean pickerOnLeft = true;
    private int pickerPage = 0;

    // 4-Player Multi-Touch Joystick State (pointerId locked per slot)
    private final int[] joyPid = { -1, -1, -1, -1 };
    private final float[] joyBaseX = new float[4];
    private final float[] joyBaseY = new float[4];
    private final float[] joyKnobX = new float[4];
    private final float[] joyKnobY = new float[4];

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final RectF tmpRect = new RectF();

    // Hit-box registry per frame
    private static final int MAX_BTNS = 80;
    private final float[] bL = new float[MAX_BTNS];
    private final float[] bT = new float[MAX_BTNS];
    private final float[] bR = new float[MAX_BTNS];
    private final float[] bB = new float[MAX_BTNS];
    private final int[] bId = new int[MAX_BTNS];
    private int btnCount = 0;

    // Button IDs
    private static final int ID_MODE_1P = 100;
    private static final int ID_MODE_2P = 101;
    private static final int ID_MODE_3P = 102;
    private static final int ID_MODE_4P = 103;
    private static final int ID_MODE_BOSS = 104;
    private static final int ID_MODE_SURVIVAL = 105;
    private static final int ID_OPEN_BATTLEMODE = 106;
    private static final int ID_OPEN_MINIGAMES = 107;
    private static final int ID_MODE_SOCCER = 108;
    private static final int ID_MODE_DOUBLE = 109;

    private static final int ID_SETTINGS = 111;
    private static final int ID_BACK = 112;
    private static final int ID_PLAY = 113;
    private static final int ID_MAP_PREV = 114;
    private static final int ID_MAP_NEXT = 115;
    private static final int ID_TEAM_YES = 116;
    private static final int ID_TEAM_FFA = 117;
    private static final int ID_PAUSE = 118;
    private static final int ID_REMATCH = 119;
    private static final int ID_RESUME = 120;
    private static final int ID_CLOSE_PICKER = 121;
    private static final int ID_PICKER_PAGE = 122;
    private static final int ID_DEFAULT_SETTINGS = 123;
    private static final int ID_TAB_S1 = 124;
    private static final int ID_TAB_S2 = 125;
    private static final int ID_TAB_S3 = 126;
    private static final int ID_TAB_S4 = 127;

    private static final int ID_UPG_BASE = 130;     // 130..132
    private static final int ID_SET_TOGGLE = 200;   // 200..209
    private static final int ID_SET_SLIDER = 220;   // 220..229
    private static final int ID_P_BASE = 300;       // 300 + slot*20 + act
    private static final int ACT_WEAPON = 0;
    private static final int ACT_SKIN = 1;
    private static final int ACT_COLOR = 2;
    private static final int ACT_MIX = 3;
    private static final int ACT_RANDOM = 4;
    private static final int ACT_ROLE = 5;

    private static final int ID_GRID_BASE = 500;    // 500..539

    public GameView(Context ctx) {
        super(ctx);
        this.settings = new Settings(ctx);
        this.sfx = new SoundSynth();
        this.sfx.setEnabled(settings.sfxEnabled);
        this.world = new GameWorld(settings, sfx);
        world.fighters[0].color = STICK_COLORS[0];
        world.fighters[1].color = STICK_COLORS[1];
        world.fighters[2].color = STICK_COLORS[2];
        world.fighters[3].color = STICK_COLORS[3];
        getHolder().addCallback(this);
        setFocusable(true);
    }

    public boolean onBackPressed() {
        if (pickerType != PICK_NONE) { pickerType = PICK_NONE; return true; }
        if (screen == SCR_SETTINGS) { screen = prevScreen; return true; }
        if (screen == SCR_PLAY) {
            if (paused || world.roundOver) { paused = false; screen = SCR_MENU; }
            else paused = true;
            return true;
        }
        if (screen == SCR_LOADOUT) { screen = SCR_MENU; return true; }
        return false;
    }

    public void onResumeActivity() { sfx.start(); }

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
            try { c = holder.lockHardwareCanvas(); }
            catch (Throwable t) { try { c = holder.lockCanvas(); } catch (Throwable ignored) {} }
            if (c != null) {
                try { drawFrame(c); }
                finally { try { holder.unlockCanvasAndPost(c); } catch (Throwable ignored) {} }
            }
        }
    }

    private void resetBtns() { btnCount = 0; }

    private void addBtn(int id, float l, float t, float r, float b) {
        if (btnCount >= MAX_BTNS) return;
        bId[btnCount] = id; bL[btnCount] = l; bT[btnCount] = t; bR[btnCount] = r; bB[btnCount] = b;
        btnCount++;
    }

    private void drawBevelTile(Canvas c, int id, float l, float t, float r, float b,
                               String label, int topCol, int darkCol, int textCol, float textSize) {
        addBtn(id, l, t, r, b);
        float rad = 10f;
        float depth = 6f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000000);
        tmpRect.set(l, t + depth + 3f, r, b + 3f);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        paint.setColor(darkCol);
        tmpRect.set(l, t + depth, r, b);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        paint.setColor(topCol);
        tmpRect.set(l, t, r, b - depth);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setColor(0xFF0A1D38);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(textSize);
        float cx = (l + r) * 0.5f;
        float cy = b - depth - textSize * 0.45f;
        paint.setColor(0x88000000);
        c.drawText(label, cx + 1.5f, cy + 2f, paint);
        paint.setColor(textCol);
        c.drawText(label, cx, cy, paint);
    }

    private void drawOutlinedText(Canvas c, String text, float x, float y, float size,
                                  int fillCol, int strokeCol, float strokeW) {
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(size);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(strokeW);
        paint.setColor(strokeCol);
        c.drawText(text, x, y, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fillCol);
        c.drawText(text, x, y, paint);
    }

    private void drawHomeIcon(Canvas c, int id, float cx, float cy, float sz) {
        addBtn(id, cx - sz, cy - sz, cx + sz, cy + sz);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - sz * 0.65f);
        tmpPath.lineTo(cx - sz * 0.72f, cy + sz * 0.05f);
        tmpPath.lineTo(cx - sz * 0.45f, cy + sz * 0.05f);
        tmpPath.lineTo(cx - sz * 0.45f, cy + sz * 0.65f);
        tmpPath.lineTo(cx + sz * 0.45f, cy + sz * 0.65f);
        tmpPath.lineTo(cx + sz * 0.45f, cy + sz * 0.05f);
        tmpPath.lineTo(cx + sz * 0.72f, cy + sz * 0.05f);
        tmpPath.close();
        c.drawPath(tmpPath, paint);
    }

    private void drawGearIcon(Canvas c, int id, float cx, float cy, float r) {
        addBtn(id, cx - r * 1.4f, cy - r * 1.4f, cx + r * 1.4f, cy + r * 1.4f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.34f);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(cx, cy, r * 0.52f, paint);
        for (int k = 0; k < 8; k++) {
            float a = k * 0.7854f;
            c.drawLine(cx + (float) Math.cos(a) * r * 0.62f, cy + (float) Math.sin(a) * r * 0.62f,
                       cx + (float) Math.cos(a) * r * 0.98f, cy + (float) Math.sin(a) * r * 0.98f, paint);
        }
    }

    private void drawFrame(Canvas c) {
        resetBtns();
        if (screen == SCR_MENU) drawMainMenu(c);
        else if (screen == SCR_LOADOUT) drawLoadout(c);
        else if (screen == SCR_SETTINGS) drawSettings(c);
        else drawGameplay(c);

        if (pickerType != PICK_NONE) {
            drawSideOrModalPicker(c);
        }
    }

    // =========================================================================
    // 1. REAL SUPREME DUELIST v4.0.7 MAIN MENU (Matches Screenshot #2!)
    // =========================================================================
    private void drawMainMenu(Canvas c) {
        // Exact Supreme Steel-Blue body
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF16568E);
        c.drawRect(0, 0, viewW, viewH, paint);

        // Darker Top Header Bar (#0F3E6C)
        float hdrH = viewH * 0.145f;
        paint.setColor(0xFF0E3B68);
        c.drawRect(0, 0, viewW, hdrH, paint);
        paint.setColor(0x33000000);
        c.drawRect(0, hdrH, viewW, hdrH + 4f, paint);

        // Top-Left Player Avatar + Name + XP Bar
        float avS = hdrH * 0.72f;
        float avX = viewW * 0.025f, avY = hdrH * 0.14f;
        paint.setColor(0xFF0A2042);
        c.drawRoundRect(avX, avY, avX + avS, avY + avS, 8f, 8f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setColor(0xFF38BDF8);
        c.drawRoundRect(avX, avY, avX + avS, avY + avS, 8f, 8f, paint);
        // Cyan mini stickman bust in avatar
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF00E5FF);
        c.drawCircle(avX + avS * 0.5f, avY + avS * 0.36f, avS * 0.18f, paint);
        c.drawArc(avX + avS * 0.18f, avY + avS * 0.56f, avX + avS * 0.82f, avY + avS * 1.15f, 180, 180, true, paint);

        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(viewH * 0.028f);
        paint.setFakeBoldText(true);
        paint.setColor(0xFFFFFFFF);
        c.drawText("Duelist Lite", avX + avS + 14f, avY + avS * 0.42f, paint);
        paint.setColor(0xFF091B33);
        c.drawRoundRect(avX + avS + 14f, avY + avS * 0.56f, avX + avS + viewW * 0.12f, avY + avS * 0.84f, 6f, 6f, paint);
        paint.setColor(0xFF38BDF8);
        c.drawRoundRect(avX + avS + 14f, avY + avS * 0.56f, avX + avS + viewW * 0.08f, avY + avS * 0.84f, 6f, 6f, paint);

        // Top-Center SUPREME DUELIST / STICKMAN Logo
        drawOutlinedText(c, "SUPREME DUELIST", viewW * 0.5f, hdrH * 0.62f, viewH * 0.056f,
            0xFF1A2F63, 0xFFFFFFFF, 8f);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(viewH * 0.028f);
        paint.setColor(0xFFFF9800);
        c.drawText("STICKMAN", viewW * 0.5f, hdrH * 0.90f, paint);

        // Top-Right Settings Gear + Best Wave Badge
        drawGearIcon(c, ID_SETTINGS, viewW * 0.955f, hdrH * 0.5f, hdrH * 0.32f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0A2042);
        c.drawRoundRect(viewW * 0.80f, hdrH * 0.22f, viewW * 0.915f, hdrH * 0.78f, 10f, 10f, paint);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(viewH * 0.026f);
        paint.setColor(0xFFFFCA28);
        c.drawText("W" + settings.bestSurvivalWave + "  •  90FPS", viewW * 0.857f, hdrH * 0.59f, paint);

        // Center Crown + Streak Box (exact Screenshot #2!)
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF1A4378);
        c.drawRoundRect(viewW * 0.42f, viewH * 0.22f, viewW * 0.58f, viewH * 0.31f, 10f, 10f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setColor(0x55FFFFFF);
        c.drawRoundRect(viewW * 0.42f, viewH * 0.22f, viewW * 0.58f, viewH * 0.31f, 10f, 10f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(viewH * 0.029f);
        paint.setColor(0xFFFFCA28);
        c.drawText("WIN STREAK: " + settings.winStreakHardCpu, viewW * 0.5f, viewH * 0.278f, paint);

        // Two Iconic Dark-Navy Kung-Fu Silhouettes Left & Right
        drawMenuSilhouette(c, viewW * 0.30f, viewH * 0.44f, viewH * 0.00145f, 1f);
        drawMenuSilhouette(c, viewW * 0.70f, viewH * 0.44f, viewH * 0.00145f, -1f);

        // === RIGHT-SIDE VERTICAL STACK: 1 player (Blue), 2 player (Green), 3 player (Gold), 4 player (Red) ===
        float tileW = viewW * 0.115f;
        float tileH = viewH * 0.145f;
        float rx = viewW * 0.86f;
        float ry = viewH * 0.23f;
        float rgap = viewH * 0.026f;

        drawBevelTile(c, ID_MODE_1P, rx, ry, rx + tileW, ry + tileH,
            "1 player", 0xFF1E88E5, 0xFF0D47A1, 0xFFFFFFFF, viewH * 0.027f);
        drawTinyStickCount(c, rx + tileW * 0.5f, ry + tileH * 0.36f, 1);

        ry += tileH + rgap;
        drawBevelTile(c, ID_MODE_2P, rx, ry, rx + tileW, ry + tileH,
            "2 player", 0xFF43A047, 0xFF1B5E20, 0xFFFFFFFF, viewH * 0.027f);
        drawTinyStickCount(c, rx + tileW * 0.5f, ry + tileH * 0.36f, 2);

        ry += tileH + rgap;
        drawBevelTile(c, ID_MODE_3P, rx, ry, rx + tileW, ry + tileH,
            "3 player", 0xFFFBC02D, 0xFFB28700, 0xFFFFFFFF, viewH * 0.027f);
        drawTinyStickCount(c, rx + tileW * 0.5f, ry + tileH * 0.36f, 3);

        ry += tileH + rgap;
        drawBevelTile(c, ID_MODE_4P, rx, ry, rx + tileW, ry + tileH,
            "4 player", 0xFFE53935, 0xFF8E0000, 0xFFFFFFFF, viewH * 0.027f);
        drawTinyStickCount(c, rx + tileW * 0.5f, ry + tileH * 0.36f, 4);

        // === BOTTOM-RIGHT ROW next to 4 player: Boss Fight + Survival ===
        float botY = ry;
        drawBevelTile(c, ID_MODE_SURVIVAL, rx - (tileW + 14f), botY, rx - 14f, botY + tileH,
            "survival", 0xFF37474F, 0xFF1C262B, 0xFFFFFFFF, viewH * 0.027f);
        // Skull dot icon
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFDE68A);
        c.drawCircle(rx - (tileW + 14f) + tileW * 0.5f, botY + tileH * 0.36f, viewH * 0.026f, paint);

        drawBevelTile(c, ID_MODE_BOSS, rx - (tileW + 14f) * 2f, botY, rx - (tileW + 14f) - 14f, botY + tileH,
            "Boss Fight", 0xFFD84315, 0xFF7F2200, 0xFFFFFFFF, viewH * 0.025f);
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFFFFF);
        c.drawCircle(rx - (tileW + 14f) * 2f + tileW * 0.5f, botY + tileH * 0.36f, viewH * 0.024f, paint);

        // === BOTTOM-LEFT ROW: battle mode + mini game ===
        float lx = viewW * 0.03f;
        drawBevelTile(c, ID_OPEN_BATTLEMODE, lx, botY, lx + tileW, botY + tileH,
            "battle mode", 0xFF283593, 0xFF121858, 0xFFFFFFFF, viewH * 0.024f);
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFF4081);
        c.drawCircle(lx + tileW * 0.42f, botY + tileH * 0.36f, viewH * 0.020f, paint);
        paint.setColor(0xFF00E5FF);
        c.drawCircle(lx + tileW * 0.58f, botY + tileH * 0.36f, viewH * 0.020f, paint);

        drawBevelTile(c, ID_OPEN_MINIGAMES, lx + tileW + 14f, botY, lx + tileW * 2f + 14f, botY + tileH,
            "mini game", 0xFF37474F, 0xFF1C262B, 0xFFFFFFFF, viewH * 0.026f);
        // Soccer ball icon
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFFFFFF);
        c.drawCircle(lx + tileW * 1.5f + 14f, botY + tileH * 0.36f, viewH * 0.026f, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.5f); paint.setColor(0xFF0A1D38);
        c.drawCircle(lx + tileW * 1.5f + 14f, botY + tileH * 0.36f, viewH * 0.026f, paint);

        // Active Battle Mode badge above battle mode tile
        if (settings.battleMode != Settings.BM_CLASSIC) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A2042);
            c.drawRoundRect(lx, botY - viewH * 0.065f, lx + tileW * 2.1f, botY - viewH * 0.015f, 8f, 8f, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(viewH * 0.024f);
            paint.setColor(0xFFFFCA28);
            c.drawText("ACTIVE: " + Settings.BATTLE_MODE_NAMES[settings.battleMode],
                lx + tileW * 1.05f, botY - viewH * 0.032f, paint);
        }
    }

    private void drawTinyStickCount(Canvas c, float cx, float cy, int count) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        float sp = viewH * 0.022f;
        float startX = cx - (count - 1) * sp * 0.5f;
        for (int i = 0; i < count; i++) {
            float x = startX + i * sp;
            c.drawCircle(x, cy - viewH * 0.014f, viewH * 0.008f, paint);
            c.drawRect(x - 3f, cy - viewH * 0.004f, x + 3f, cy + viewH * 0.020f, paint);
        }
    }

    private void drawMenuSilhouette(Canvas c, float cx, float cy, float sc, float dir) {
        float bob = (float) Math.sin(menuAnimTime * 2.8f + (dir > 0 ? 0f : 1.5f)) * 7f * sc;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000E1A);
        c.drawOval(cx - 90f * sc, cy + 122f * sc, cx + 90f * sc, cy + 144f * sc, paint);

        paint.setColor(0xFF0B2547);
        c.drawCircle(cx, cy - 86f * sc + bob, 30f * sc, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(22f * sc);
        c.drawLine(cx, cy - 54f * sc + bob, cx, cy + 28f * sc + bob, paint);
        c.drawLine(cx, cy + 28f * sc + bob, cx - 42f * sc, cy + 82f * sc, paint);
        c.drawLine(cx - 42f * sc, cy + 82f * sc, cx - 56f * sc, cy + 130f * sc, paint);
        c.drawLine(cx, cy + 28f * sc + bob, cx + 44f * sc, cy + 80f * sc, paint);
        c.drawLine(cx + 44f * sc, cy + 80f * sc, cx + 58f * sc, cy + 130f * sc, paint);
        c.drawLine(cx, cy - 36f * sc + bob, cx - dir * 56f * sc, cy - 56f * sc + bob, paint);
        c.drawLine(cx - dir * 56f * sc, cy - 56f * sc + bob, cx - dir * 70f * sc, cy - 108f * sc + bob, paint);
        c.drawLine(cx, cy - 36f * sc + bob, cx + dir * 70f * sc, cy - 40f * sc + bob, paint);
    }

    // =========================================================================
    // 2. REAL SUPREME DUELIST v4.0.7 LOADOUT SCREEN (Screenshots #4, #6-#9!)
    // =========================================================================
    private void drawLoadout(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF16568E);
        c.drawRect(0, 0, viewW, viewH, paint);

        // Top-Left White Home Icon & Top-Right White Settings Gear Icon
        drawHomeIcon(c, ID_BACK, viewW * 0.045f, viewH * 0.075f, viewH * 0.042f);
        drawGearIcon(c, ID_SETTINGS, viewW * 0.955f, viewH * 0.075f, viewH * 0.042f);

        boolean multi34 = (selectedMode == GameWorld.MODE_4P || selectedMode == GameWorld.MODE_DOUBLE_TROUBLE);
        int lSlot = multi34 ? leftTabSlot : 0;
        int rSlot = multi34 ? rightTabSlot : 1;

        // Draw Left Side (P1 or Stick 1|2) and Right Side (P2/CPU or Stick 3|4)
        drawLoadoutSide(c, true, lSlot, multi34);
        if (selectedMode != GameWorld.MODE_SURVIVAL || !world.fighters[1].isCpu) {
            drawLoadoutSide(c, false, rSlot, multi34);
        } else {
            // Survival Solo right side shows "None (Tap for 2P Co-op)" just like Screenshot #6!
            float hx = viewW * 0.67f, hw = viewW * 0.18f;
            addBtn(ID_P_BASE + 20 + ACT_ROLE, hx, viewH * 0.055f, hx + hw, viewH * 0.125f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A2244);
            c.drawRoundRect(hx, viewH * 0.055f, hx + hw, viewH * 0.125f, 8f, 8f, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(viewH * 0.032f);
            paint.setFakeBoldText(true);
            paint.setColor(0xFF60A5FA);
            c.drawText("None (Tap 2P)", hx + hw * 0.5f, viewH * 0.102f, paint);
        }

        // === CENTER SQUARE WHITE-BORDERED MAP / MODE BOX (Exact Screenshot #4/#6/#7/#8/#9!) ===
        float boxW = viewW * 0.215f;
        float boxH = viewH * 0.355f;
        float boxX = (viewW - boxW) * 0.5f;
        float boxY = viewH * 0.045f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF090C10);
        c.drawRect(boxX, boxY, boxX + boxW, boxY + boxH, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6f);
        paint.setColor(0xFFFFFFFF);
        c.drawRect(boxX, boxY, boxX + boxW, boxY + boxH, paint);

        // Inner Map Title / Visual
        String mapLabel = (selectedMode == GameWorld.MODE_SOCCER) ? "Soccer"
            : (selectedMode == GameWorld.MODE_SURVIVAL ? "Zombie Mode"
            : (selectedMode == GameWorld.MODE_DOUBLE_TROUBLE ? "Double Trouble" : ArenaDef.NAMES[world.arenaId]));
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(viewH * 0.11f);
        if (selectedMode == GameWorld.MODE_SOCCER) {
            paint.setColor(0xFF4ADE80);
            c.drawCircle(viewW * 0.5f, boxY + boxH * 0.44f, viewH * 0.055f, paint);
        } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
            paint.setColor(0xFFA855F7);
            c.drawText("Z", viewW * 0.5f, boxY + boxH * 0.56f, paint);
        } else {
            c.drawText("?", viewW * 0.5f, boxY + boxH * 0.56f, paint);
        }
        // Bottom caption strip inside map box
        paint.setColor(0xAA0A2042);
        c.drawRect(boxX + 4, boxY + boxH - viewH * 0.075f, boxX + boxW - 4, boxY + boxH - 4, paint);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(viewH * 0.032f);
        c.drawText(mapLabel, viewW * 0.5f, boxY + boxH - viewH * 0.025f, paint);

        // Orange Triangle Arrows inside left & right of map box
        if (selectedMode != GameWorld.MODE_SOCCER && selectedMode != GameWorld.MODE_SURVIVAL) {
            addBtn(ID_MAP_PREV, boxX, boxY + boxH * 0.25f, boxX + boxW * 0.26f, boxY + boxH * 0.72f);
            addBtn(ID_MAP_NEXT, boxX + boxW * 0.74f, boxY + boxH * 0.25f, boxX + boxW, boxY + boxH * 0.72f);
            paint.setColor(0xFFFF8F00);
            float ay = boxY + boxH * 0.45f;
            tmpPath.reset();
            tmpPath.moveTo(boxX + 12f, ay); tmpPath.lineTo(boxX + 34f, ay - 18f); tmpPath.lineTo(boxX + 34f, ay + 18f); tmpPath.close();
            c.drawPath(tmpPath, paint);
            tmpPath.reset();
            tmpPath.moveTo(boxX + boxW - 12f, ay); tmpPath.lineTo(boxX + boxW - 34f, ay - 18f); tmpPath.lineTo(boxX + boxW - 34f, ay + 18f); tmpPath.close();
            c.drawPath(tmpPath, paint);
        }

        // Below Map Box: Team | FFA toggle for 3P/4P (exact Screenshot #7!)
        if (multi34) {
            float ty = boxY + boxH + viewH * 0.09f;
            float tw = boxW * 0.48f, th = viewH * 0.068f;
            drawBevelTile(c, ID_TEAM_YES, boxX, ty, boxX + tw, ty + th,
                "Team", world.team2v2 ? 0xFF2196F3 : 0xFF10345A, 0xFF091B33, 0xFFFFFFFF, viewH * 0.028f);
            drawBevelTile(c, ID_TEAM_FFA, boxX + boxW - tw, ty, boxX + boxW, ty + th,
                "FFA", !world.team2v2 ? 0xFF2196F3 : 0xFF10345A, 0xFF091B33, 0xFFFFFFFF, viewH * 0.028f);
        } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A2042);
            c.drawRoundRect(boxX + 20f, boxY + boxH + viewH * 0.05f, boxX + boxW - 20f, boxY + boxH + viewH * 0.15f, 10f, 10f, paint);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(viewH * 0.026f);
            paint.setColor(0xFFFFCA28);
            c.drawText("BEST WAVE: " + settings.bestSurvivalWave, viewW * 0.5f, boxY + boxH + viewH * 0.112f, paint);
        }

        // === BOTTOM CENTER: ICONIC YELLOW-ORANGE "GO!" BUTTON ===
        float goW = viewW * 0.155f;
        float goH = viewH * 0.128f;
        float goX = (viewW - goW) * 0.5f;
        float goY = viewH * 0.815f;
        drawBevelTile(c, ID_PLAY, goX, goY, goX + goW, goY + goH,
            "", 0xFFFFCA28, 0xFFD98200, 0xFFFFFFFF, viewH * 0.055f);
        drawOutlinedText(c, "GO!", viewW * 0.5f, goY + goH * 0.68f, viewH * 0.068f,
            0xFFFFFFFF, 0xFF0A2042, 7f);
    }

    private void drawLoadoutSide(Canvas c, boolean left, int slot, boolean multi34) {
        Fighter f = world.fighters[slot];
        int baseId = ID_P_BASE + slot * 20;
        float cx = left ? viewW * 0.255f : viewW * 0.745f;
        float hdrW = viewW * 0.175f;
        float hdrX = cx - hdrW * 0.5f;

        // Top Header Bar (Single pill or 2 Tabs Stick 1|2 / Stick 3|4!)
        if (multi34) {
            int tabA = left ? 0 : 1;
            int tabB = left ? 2 : 3;
            int idA = left ? ID_TAB_S1 : ID_TAB_S3;
            int idB = left ? ID_TAB_S2 : ID_TAB_S4;
            float hw = hdrW * 0.49f;
            drawBevelTile(c, idA, hdrX, viewH * 0.035f, hdrX + hw, viewH * 0.105f,
                "Stick " + (tabA + 1), (slot == tabA) ? 0xFF1E88E5 : 0xFF0A2244, 0xFF06152B, 0xFFFFFFFF, viewH * 0.025f);
            drawBevelTile(c, idB, hdrX + hdrW - hw, viewH * 0.035f, hdrX + hdrW, viewH * 0.105f,
                "Stick " + (tabB + 1), (slot == tabB) ? 0xFF1E88E5 : 0xFF0A2244, 0xFF06152B, 0xFFFFFFFF, viewH * 0.025f);
            // Role sub-pill right below tabs
            String rLbl = (slot >= world.activePlayerCount) ? "OFF" : (f.isCpu ? "CPU-" + Settings.AI_NAMES[f.aiLevel] : "Player");
            addBtn(baseId + ACT_ROLE, hdrX, viewH * 0.112f, hdrX + hdrW, viewH * 0.168f);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF0A2244);
            c.drawRoundRect(hdrX, viewH * 0.112f, hdrX + hdrW, viewH * 0.168f, 6f, 6f, paint);
            paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(viewH * 0.026f);
            paint.setColor(0xFFFFEA00);
            c.drawText(rLbl, cx, viewH * 0.150f, paint);
        } else {
            String rLbl = (slot == 0) ? "Player"
                : (selectedMode == GameWorld.MODE_2P || selectedMode == GameWorld.MODE_SOCCER ? "Player"
                : (selectedMode == GameWorld.MODE_SURVIVAL ? "P2 Co-op" : "CPU-" + Settings.AI_NAMES[f.aiLevel]));
            addBtn(baseId + ACT_ROLE, hdrX, viewH * 0.045f, hdrX + hdrW, viewH * 0.118f);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF0A2244);
            c.drawRoundRect(hdrX, viewH * 0.045f, hdrX + hdrW, viewH * 0.118f, 8f, 8f, paint);
            paint.setTextAlign(Paint.Align.CENTER); paint.setFakeBoldText(true);
            paint.setTextSize(viewH * 0.034f); paint.setColor(0xFFFFEA00);
            c.drawText(rLbl, cx, viewH * 0.095f, paint);
        }

        // Translucent Partner Silhouette behind in 3P/4P mode (exact Screenshot #7!)
        if (multi34) {
            int partner = left ? (slot == 0 ? 2 : 0) : (slot == 1 ? 3 : 1);
            if (partner < world.activePlayerCount) {
                paint.setAlpha(95);
                drawBigPreviewStickman(c, world.fighters[partner], cx + (left ? -55f : 55f), viewH * 0.49f, viewH * 0.0019f, left ? 1f : -1f);
                paint.setAlpha(255);
            }
        }

        // HUGE Iconic Bold Black-Outlined Stickman standing cleanly on blue background!
        drawBigPreviewStickman(c, f, cx, viewH * 0.50f, viewH * 0.00215f, left ? 1f : -1f);

        // Bottom Dark-Navy Weapon Name Pill + Crisp White Dice Button (exact Screenshot #4!)
        float botY = viewH * 0.855f;
        float botH = viewH * 0.075f;
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF0A2244);
        c.drawRoundRect(hdrX, botY, hdrX + hdrW * 0.78f, botY + botH, 8f, 8f, paint);
        paint.setTextAlign(Paint.Align.CENTER); paint.setFakeBoldText(true);
        paint.setTextSize(viewH * 0.029f); paint.setColor(0xFFFFFFFF);
        c.drawText(WeaponDef.get(f.weaponId).name, hdrX + hdrW * 0.39f, botY + botH * 0.66f, paint);
        // White Dice Random button
        drawBevelTile(c, baseId + ACT_RANDOM, hdrX + hdrW * 0.81f, botY, hdrX + hdrW + 10f, botY + botH,
            "?", 0xFFF1F5F9, 0xFF94A3B8, 0xFF0A2042, viewH * 0.032f);

        // === OUTER EDGE CLEAN VERTICAL ICON STRIP (weapon / head / color 1 / color 2) ===
        float ix = left ? viewW * 0.055f : viewW * 0.945f;
        float iy = viewH * 0.23f;
        float stepY = viewH * 0.175f;
        float hitR = viewH * 0.072f;

        // 1. weapon (sword icon)
        addBtn(baseId + ACT_WEAPON, ix - hitR, iy - hitR, ix + hitR, iy + hitR);
        drawStripIcon(c, ix, iy, 0, f.color);
        drawStripLabel(c, ix, iy + hitR * 0.82f, "weapon");

        // 2. head / skin (top hat icon)
        iy += stepY;
        addBtn(baseId + ACT_SKIN, ix - hitR, iy - hitR, ix + hitR, iy + hitR);
        drawStripIcon(c, ix, iy, 1, f.color);
        drawStripLabel(c, ix, iy + hitR * 0.82f, "head");

        // 3. color 1 (paint bucket icon)
        iy += stepY;
        addBtn(baseId + ACT_COLOR, ix - hitR, iy - hitR, ix + hitR, iy + hitR);
        drawStripIcon(c, ix, iy, 2, f.color);
        drawStripLabel(c, ix, iy + hitR * 0.82f, "color 1");

        // 4. color 2 / mix (cape/brush icon)
        iy += stepY;
        addBtn(baseId + ACT_MIX, ix - hitR, iy - hitR, ix + hitR, iy + hitR);
        drawStripIcon(c, ix, iy, 3, CharacterDef.get(f.capeId).capeColor);
        drawStripLabel(c, ix, iy + hitR * 0.82f, "mix");
    }

    private void drawStripIcon(Canvas c, float cx, float cy, int kind, int col) {
        float s = viewH * 0.044f;
        if (kind == 0) { // Sword
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(s * 0.34f); paint.setColor(0xFF0A1D38);
            c.drawLine(cx, cy - s * 0.9f, cx, cy + s * 0.7f, paint);
            paint.setStrokeWidth(s * 0.20f); paint.setColor(0xFFE2E8F0);
            c.drawLine(cx, cy - s * 0.85f, cx, cy + s * 0.35f, paint);
            paint.setColor(0xFFFFCA28); paint.setStrokeWidth(s * 0.24f);
            c.drawLine(cx - s * 0.5f, cy + s * 0.32f, cx + s * 0.5f, cy + s * 0.32f, paint);
        } else if (kind == 1) { // Top Hat (Hero Skin)
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF1E293B);
            c.drawRoundRect(cx - s * 0.65f, cy - s * 0.75f, cx + s * 0.65f, cy + s * 0.25f, 6f, 6f, paint);
            paint.setColor(0xFFEF4444);
            c.drawRect(cx - s * 0.65f, cy + s * 0.02f, cx + s * 0.65f, cy + s * 0.22f, paint);
            paint.setColor(0xFF0F172A);
            c.drawRoundRect(cx - s * 0.95f, cy + s * 0.20f, cx + s * 0.95f, cy + s * 0.44f, 6f, 6f, paint);
        } else if (kind == 2) { // Paint Bucket (Color)
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFCBD5E1);
            c.drawRoundRect(cx - s * 0.6f, cy - s * 0.45f, cx + s * 0.6f, cy + s * 0.55f, 8f, 8f, paint);
            paint.setColor(col);
            c.drawCircle(cx + s * 0.3f, cy - s * 0.32f, s * 0.32f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3f); paint.setColor(0xFF0A1D38);
            c.drawRoundRect(cx - s * 0.6f, cy - s * 0.45f, cx + s * 0.6f, cy + s * 0.55f, 8f, 8f, paint);
        } else { // Mix / Cape Brush
            paint.setStyle(Paint.Style.FILL); paint.setColor(col);
            c.drawCircle(cx, cy - s * 0.1f, s * 0.52f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4f); paint.setColor(0xFFFFFFFF);
            c.drawCircle(cx, cy - s * 0.1f, s * 0.52f, paint);
        }
    }

    private void drawStripLabel(Canvas c, float cx, float cy, String lbl) {
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(viewH * 0.023f);
        paint.setColor(0xAA000000);
        c.drawText(lbl, cx + 1.5f, cy + 1.5f, paint);
        paint.setColor(0xFFFFFFFF);
        c.drawText(lbl, cx, cy, paint);
    }

    private void drawBigPreviewStickman(Canvas c, Fighter f, float cx, float cy, float sc, float dir) {
        float bob = (float) Math.sin(menuAnimTime * 3.2f + f.slot) * 5f * sc;

        CharacterDef capeDef = CharacterDef.get(f.capeId);
        if (capeDef.hasCape) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(26f * sc);
            paint.setColor(capeDef.capeColor);
            c.drawLine(cx - dir * 10f * sc, cy - 32f * sc + bob, cx - dir * 52f * sc, cy + 75f * sc + bob, paint);
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int pass = 0; pass < 2; pass++) {
            paint.setStrokeWidth((pass == 0 ? 32f : 21f) * sc);
            paint.setColor(pass == 0 ? 0xFF080E18 : f.color);
            c.drawLine(cx, cy - 50f * sc + bob, cx, cy + 32f * sc + bob, paint);
            c.drawLine(cx, cy + 32f * sc + bob, cx - 36f * sc, cy + 132f * sc, paint);
            c.drawLine(cx, cy + 32f * sc + bob, cx + 36f * sc, cy + 132f * sc, paint);
            c.drawLine(cx, cy - 34f * sc + bob, cx - dir * 52f * sc, cy + 28f * sc + bob, paint);
            c.drawLine(cx, cy - 34f * sc + bob, cx + dir * 56f * sc, cy + 14f * sc + bob, paint);
        }

        float headR = 33f * sc;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF080E18);
        c.drawCircle(cx, cy - 88f * sc + bob, headR + 6f * sc, paint);
        CharacterDef.drawHead(c, paint, tmpPath, f.headId, cx, cy - 88f * sc + bob, headR,
            dir, 0.5f, menuAnimTime, f.color);

        WeaponDef wd = WeaponDef.get(f.weaponId);
        WeaponDef.drawWeapon(c, paint, wd,
            cx + dir * 56f * sc, cy + 14f * sc + bob,
            cx + dir * 130f * sc, cy - 42f * sc + bob,
            sc * 1.12f, false, wd.accentColor);
    }

    // =========================================================================
    // 3. REAL SUPREME SIDE-DRAWER 3-COLUMN GRID PICKER (Screenshot #5!)
    // =========================================================================
    private void drawSideOrModalPicker(Canvas c) {
        if (pickerType == PICK_MINIGAME || pickerType == PICK_BATTLEMODE) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC061626);
            c.drawRect(0, 0, viewW, viewH, paint);
            float pl = viewW * 0.14f, pt = viewH * 0.12f, pr = viewW * 0.86f, pb = viewH * 0.88f;
            paint.setColor(0xFF103A5C);
            c.drawRoundRect(pl, pt, pr, pb, 20f, 20f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(5f); paint.setColor(0xFFFFFFFF);
            c.drawRoundRect(pl, pt, pr, pb, 20f, 20f, paint);

            drawOutlinedText(c, pickerType == PICK_MINIGAME ? "MINI GAMES" : "BATTLE MODES",
                viewW * 0.5f, pt + viewH * 0.085f, viewH * 0.052f, 0xFFFFCA28, 0xFF0A2042, 7f);
            drawBevelTile(c, ID_CLOSE_PICKER, pr - viewW * 0.09f, pt + 14f, pr - 16f, pt + viewH * 0.10f,
                "X", 0xFFE53935, 0xFF8E0000, 0xFFFFFFFF, viewH * 0.036f);

            if (pickerType == PICK_MINIGAME) {
                drawBevelTile(c, ID_MODE_SOCCER, pl + 40f, pt + viewH * 0.22f, viewW * 0.48f, pb - 50f,
                    "SOCCER", 0xFF43A047, 0xFF1B5E20, 0xFFFFFFFF, viewH * 0.045f);
                drawBevelTile(c, ID_MODE_DOUBLE, viewW * 0.52f, pt + viewH * 0.22f, pr - 40f, pb - 50f,
                    "DOUBLE TROUBLE", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.038f);
            } else {
                int cols = 4;
                float gx = pl + 24f, gy = pt + viewH * 0.15f;
                float gw = (pr - pl - 48f - 3 * 14f) / cols;
                float gh = (pb - gy - 28f - 14f) / 2f;
                for (int i = 0; i < Settings.BATTLE_MODE_NAMES.length; i++) {
                    float l = gx + (i % cols) * (gw + 14f);
                    float t = gy + (i / cols) * (gh + 14f);
                    boolean sel = (settings.battleMode == i);
                    drawBevelTile(c, ID_GRID_BASE + i, l, t, l + gw, t + gh,
                        Settings.BATTLE_MODE_NAMES[i],
                        sel ? 0xFFFFCA28 : 0xFF1E88E5, sel ? 0xFFB28700 : 0xFF0D47A1,
                        sel ? 0xFF0A2042 : 0xFFFFFFFF, viewH * 0.026f);
                }
            }
            return;
        }

        // Authentic Side-Drawer Panel (left 0..42% or right 58..100% — Screenshot #5!)
        float dw = viewW * 0.42f;
        float dl = pickerOnLeft ? 0f : (viewW - dw);
        float dr = dl + dw;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xF2123863);
        c.drawRect(dl, 0, dr, viewH, paint);
        paint.setColor(0xFF0A2042);
        c.drawRect(dl, 0, dr, viewH * 0.135f, paint);

        // Close X + Title + Page Switcher
        drawBevelTile(c, ID_CLOSE_PICKER, dl + 16f, viewH * 0.022f, dl + viewW * 0.075f, viewH * 0.112f,
            "X", 0xFFE53935, 0xFF8E0000, 0xFFFFFFFF, viewH * 0.036f);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(viewH * 0.034f);
        paint.setColor(0xFFFFFFFF);
        String hdr = (pickerType == PICK_WEAPON) ? "WEAPONS (" + (pickerPage == 0 ? "1/2" : "2/2") + ")"
            : "HEROES (" + (pickerPage == 0 ? "1/2" : "2/2") + ")";
        c.drawText(hdr, dl + dw * 0.50f, viewH * 0.085f, paint);

        drawBevelTile(c, ID_PICKER_PAGE, dr - viewW * 0.105f, viewH * 0.022f, dr - 14f, viewH * 0.112f,
            "NEXT >", 0xFFFF9800, 0xFFB26A00, 0xFFFFFFFF, viewH * 0.024f);

        // 3-Column Square Blue Grid (12 items per page — big, readable, 1-tap!)
        int total = (pickerType == PICK_WEAPON) ? WeaponDef.ALL.length : CharacterDef.ALL.length;
        int perPage = 12;
        int start = pickerPage * perPage;
        int cols = 3;
        int rows = 4;
        float pad = 16f;
        float gx = dl + pad, gy = viewH * 0.155f;
        float cw = (dw - pad * 2 - (cols - 1) * 12f) / cols;
        float ch = (viewH - gy - pad - (rows - 1) * 12f) / rows;
        Fighter cur = world.fighters[pickerSlot];

        for (int k = 0; k < perPage; k++) {
            int idx = start + k;
            if (idx >= total) break;
            float l = gx + (k % cols) * (cw + 12f);
            float t = gy + (k / cols) * (ch + 12f);
            boolean sel = (pickerType == PICK_WEAPON) ? (cur.weaponId == idx) : (cur.charId == idx);
            String nm = (pickerType == PICK_WEAPON) ? WeaponDef.ALL[idx].name : CharacterDef.ALL[idx].name;
            int bg = sel ? 0xFFFFCA28 : (pickerType == PICK_WEAPON && idx >= 10 ? 0xFF283593 : 0xFF2266A8);
            drawBevelTile(c, ID_GRID_BASE + idx, l, t, l + cw, t + ch,
                nm, bg, 0xFF0A2042, sel ? 0xFF0A2042 : 0xFFFFFFFF, viewH * 0.022f);
            if (sel) {
                paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF22C55E);
                c.drawCircle(l + cw - 16f, t + 16f, 10f, paint);
            }
        }
    }

    // =========================================================================
    // 4. REAL SUPREME DUELIST v4.0.7 GAME SETTINGS SCREEN (Screenshot #10!)
    // =========================================================================
    private void drawSettings(Canvas c) {
        // Bright Supreme Blue Body (#1162B5)
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF1162B5);
        c.drawRect(0, 0, viewW, viewH, paint);

        // Dark Navy Top Header Bar (#0B284C)
        float hdrH = viewH * 0.15f;
        paint.setColor(0xFF0B284C);
        c.drawRect(0, 0, viewW, hdrH, paint);

        // Left Back Arrow Tab
        drawBevelTile(c, ID_BACK, 0, 0, viewW * 0.075f, hdrH,
            "<", 0xFF5C4B68, 0xFF33273B, 0xFFFFFFFF, viewH * 0.052f);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(viewH * 0.052f);
        paint.setColor(0xFFFFFFFF);
        c.drawText("Game Settings", viewW * 0.5f, hdrH * 0.66f, paint);

        // === LEFT COLUMN: WHITE ROUNDED ON/OFF PILL CARDS (Exact Screenshot #10!) ===
        String[] tNames = { "Energy Shield", "Instant K.O", "Hero Passives", "Health Number", "One-Hit KO", "Sound FX" };
        boolean[] tVals = { settings.energyShield, settings.instantKo, settings.charPassives,
                            settings.showHealthNum, settings.oneHitKo, settings.sfxEnabled };

        float cardW = viewW * 0.36f;
        float cardH = viewH * 0.098f;
        float gapY = viewH * 0.024f;
        float lx = viewW * 0.05f;
        float sy = hdrH + viewH * 0.045f;

        for (int i = 0; i < tNames.length; i++) {
            float t = sy + i * (cardH + gapY);
            drawWhiteToggleCard(c, ID_SET_TOGGLE + i, lx, t, lx + cardW, t + cardH, tNames[i], tVals[i]);
        }

        // === RIGHT COLUMN: WHITE ROUNDED ORANGE SLIDER CARDS (Exact Screenshot #10!) ===
        float rx = viewW * 0.57f;
        drawWhiteSliderCard(c, ID_SET_SLIDER + 0, rx, sy + 0 * (cardH + gapY), rx + cardW, sy + 0 * (cardH + gapY) + cardH,
            "Damage", String.format("x%.1f", settings.damageMul), (settings.damageMul - 0.5f) / 1.5f);
        drawWhiteSliderCard(c, ID_SET_SLIDER + 1, rx, sy + 1 * (cardH + gapY), rx + cardW, sy + 1 * (cardH + gapY) + cardH,
            "Jump Height", String.valueOf((int) (settings.jumpMul * 100)) + "%", (settings.jumpMul - 0.7f) / 0.9f);
        drawWhiteSliderCard(c, ID_SET_SLIDER + 2, rx, sy + 2 * (cardH + gapY), rx + cardW, sy + 2 * (cardH + gapY) + cardH,
            "Skill Speed", String.format("x%.1f", settings.skillSpeedMul), (settings.skillSpeedMul - 0.5f) / 1.5f);
        drawWhiteToggleCard(c, ID_SET_TOGGLE + 6, rx, sy + 3 * (cardH + gapY), rx + cardW, sy + 3 * (cardH + gapY) + cardH,
            "Gravity: " + Settings.GRAVITY_NAMES[settings.gravityMode], settings.gravityMode == 0);
        drawWhiteToggleCard(c, ID_SET_TOGGLE + 7, rx, sy + 4 * (cardH + gapY), rx + cardW, sy + 4 * (cardH + gapY) + cardH,
            "Big Head", settings.bigHead);
        drawWhiteToggleCard(c, ID_SET_TOGGLE + 8, rx, sy + 5 * (cardH + gapY), rx + cardW, sy + 5 * (cardH + gapY) + cardH,
            "Soccer Weapons", settings.soccerWeapons);

        // Bottom Center "Default Settings" button (exact Screenshot #10!)
        drawBevelTile(c, ID_DEFAULT_SETTINGS, viewW * 0.41f, viewH * 0.90f, viewW * 0.59f, viewH * 0.98f,
            "Default Settings", 0xFF7B6B7C, 0xFF4A3D4B, 0xFFFFFFFF, viewH * 0.026f);
    }

    private void drawWhiteToggleCard(Canvas c, int id, float l, float t, float r, float b, String title, boolean on) {
        addBtn(id, l, t, r, b);
        float h = b - t;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFEAF2FA);
        c.drawRoundRect(l, t, r, b, 10f, 10f, paint);

        // Dark-blue square icon badge on left
        paint.setColor(0xFF163A63);
        c.drawRoundRect(l + 6f, t + 6f, l + h - 6f, b - 6f, 6f, 6f, paint);
        paint.setColor(on ? 0xFFFF9800 : 0xFF94A3B8);
        c.drawCircle(l + h * 0.5f, t + h * 0.5f, h * 0.22f, paint);

        // Label + ON/OFF text
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setFakeBoldText(true);
        paint.setTextSize(h * 0.30f);
        paint.setColor(0xFF0E294B);
        c.drawText(title, l + h + 10f, t + h * 0.46f, paint);
        paint.setTextSize(h * 0.25f);
        paint.setColor(on ? 0xFFE65100 : 0xFF64748B);
        c.drawText(on ? "ON" : "OFF", l + h + 10f, t + h * 0.80f, paint);

        // Pill Switch on right (Orange when ON, Slate when OFF)
        float swW = h * 1.15f, swH = h * 0.46f;
        float swR = r - 18f, swL = swR - swW, swT = t + (h - swH) * 0.5f;
        paint.setColor(on ? 0xFFFFA726 : 0xFF7C8B9E);
        c.drawRoundRect(swL, swT, swR, swT + swH, swH * 0.5f, swH * 0.5f, paint);
        paint.setColor(0xFFFFFFFF);
        float knobX = on ? (swR - swH * 0.5f) : (swL + swH * 0.5f);
        c.drawCircle(knobX, swT + swH * 0.5f, swH * 0.40f, paint);
    }

    private void drawWhiteSliderCard(Canvas c, int id, float l, float t, float r, float b,
                                     String title, String valStr, float frac) {
        addBtn(id, l, t, r, b);
        float h = b - t;
        frac = Math.max(0f, Math.min(1f, frac));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFEAF2FA);
        c.drawRoundRect(l, t, r, b, 10f, 10f, paint);

        paint.setColor(0xFF163A63);
        c.drawRoundRect(l + 6f, t + 6f, l + h - 6f, b - 6f, 6f, 6f, paint);
        paint.setColor(0xFFFFCA28);
        c.drawCircle(l + h * 0.5f, t + h * 0.5f, h * 0.20f, paint);

        paint.setTextAlign(Paint.Align.LEFT);
        paint.setFakeBoldText(true);
        paint.setTextSize(h * 0.28f);
        paint.setColor(0xFF0E294B);
        c.drawText(title, l + h + 10f, t + h * 0.44f, paint);
        paint.setTextSize(h * 0.26f);
        paint.setColor(0xFF1565C0);
        c.drawText(valStr, l + h + 10f, t + h * 0.80f, paint);

        // Orange Slider Track + White Thumb
        float slL = l + (r - l) * 0.48f, slR = r - 18f;
        float slH = h * 0.34f, slT = t + (h - slH) * 0.5f;
        paint.setColor(0xFF6B7B93);
        c.drawRoundRect(slL, slT, slR, slT + slH, slH * 0.5f, slH * 0.5f, paint);
        float fillX = slL + (slR - slL) * frac;
        paint.setColor(0xFFFF9800);
        c.drawRoundRect(slL, slT, Math.max(slL + slH, fillX), slT + slH, slH * 0.5f, slH * 0.5f, paint);
        paint.setColor(0xFFFFFFFF);
        c.drawRoundRect(fillX - 7f, slT - 4f, fillX + 7f, slT + slH + 4f, 4f, 4f, paint);
    }

    // =========================================================================
    // 5. IN-GAME RENDER + HUD + 4-CORNER FLOATING JOYSTICKS
    // =========================================================================
    private void drawGameplay(Canvas c) {
        world.render(c, paint, viewW, viewH);

        if (settings.battleMode != Settings.BM_NO_HEALTH_BAR) {
            drawCornerHud(c);
        }

        drawBevelTile(c, ID_PAUSE, viewW * 0.468f, viewH * 0.02f, viewW * 0.532f, viewH * 0.105f,
            "||", 0xCC1E3A5F, 0xCC0A2042, 0xFFFFFFFF, viewH * 0.036f);

        float maxR = Math.min(viewW, viewH) * 0.105f;
        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active || f.isCpu || !f.alive) continue;
            if (joyPid[i] >= 0) {
                float bx = joyBaseX[i], by = joyBaseY[i];
                float kx = joyKnobX[i], ky = joyKnobY[i];
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x28FFFFFF);
                c.drawCircle(bx, by, maxR, paint);

                int abCol = f.currentAbilityColor();
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(f.skillCharge >= 1f ? 7f : 4f);
                paint.setColor(f.skillCharge >= 1f ? abCol : ((abCol & 0x00FFFFFF) | 0x99000000));
                tmpRect.set(bx - maxR, by - maxR, bx + maxR, by + maxR);
                c.drawArc(tmpRect, -90f, 360f * f.skillCharge, false, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor((f.color & 0x00FFFFFF) | 0xDD000000);
                c.drawCircle(kx, ky, maxR * 0.42f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f);
                paint.setColor(0xFF0A0E17);
                c.drawCircle(kx, ky, maxR * 0.42f, paint);
            }
        }

        if (world.waitingUpgrade) {
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xCC061626);
            c.drawRect(0, 0, viewW, viewH, paint);
            drawOutlinedText(c, "WAVE " + world.survivalWave + " CLEAR! CHOOSE UPGRADE",
                viewW * 0.5f, viewH * 0.28f, viewH * 0.054f, 0xFFFFCA28, 0xFF0A2042, 8f);
            float bw = viewW * 0.26f, bh = viewH * 0.24f, gx = viewW * 0.03f;
            float sx = (viewW - (bw * 3 + gx * 2)) * 0.5f;
            for (int k = 0; k < 3; k++) {
                float l = sx + k * (bw + gx);
                drawBevelTile(c, ID_UPG_BASE + k, l, viewH * 0.38f, l + bw, viewH * 0.38f + bh,
                    GameWorld.UPGRADE_NAMES[world.upgradeChoices[k]],
                    0xFF1E88E5, 0xFF0D47A1, 0xFFFFFFFF, viewH * 0.032f);
            }
            return;
        }

        if (paused) {
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xBB061626);
            c.drawRect(0, 0, viewW, viewH, paint);
            drawOutlinedText(c, "PAUSED", viewW * 0.5f, viewH * 0.29f, viewH * 0.068f, 0xFFFFFFFF, 0xFF0A2042, 10f);
            drawBevelTile(c, ID_RESUME, viewW * 0.36f, viewH * 0.37f, viewW * 0.64f, viewH * 0.50f,
                "RESUME", 0xFF43A047, 0xFF1B5E20, 0xFFFFFFFF, viewH * 0.044f);
            drawBevelTile(c, ID_REMATCH, viewW * 0.36f, viewH * 0.53f, viewW * 0.64f, viewH * 0.66f,
                "RESTART", 0xFF1E88E5, 0xFF0D47A1, 0xFFFFFFFF, viewH * 0.044f);
            drawBevelTile(c, ID_BACK, viewW * 0.36f, viewH * 0.69f, viewW * 0.64f, viewH * 0.82f,
                "MAIN MENU", 0xFFE53935, 0xFF8E0000, 0xFFFFFFFF, viewH * 0.044f);
            return;
        }

        if (world.roundOver && world.roundEndTimer > 0.35f) {
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xAA061626);
            c.drawRect(0, viewH * 0.22f, viewW, viewH * 0.78f, paint);
            drawOutlinedText(c, world.winnerText, viewW * 0.5f, viewH * 0.41f, viewH * 0.072f,
                world.winnerColor, 0xFF080E18, 10f);
            drawBevelTile(c, ID_REMATCH, viewW * 0.25f, viewH * 0.52f, viewW * 0.48f, viewH * 0.68f,
                "REMATCH", 0xFF43A047, 0xFF1B5E20, 0xFFFFFFFF, viewH * 0.048f);
            drawBevelTile(c, ID_BACK, viewW * 0.52f, viewH * 0.52f, viewW * 0.75f, viewH * 0.68f,
                "MENU", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.048f);
        }
    }

    private void drawCornerHud(Canvas c) {
        float barW = viewW * 0.25f, barH = viewH * 0.040f;
        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active) continue;
            float x = (i % 2 == 0) ? viewW * 0.025f : viewW * 0.975f - barW;
            float y = (i < 2) ? viewH * 0.028f : viewH * 0.905f;

            paint.setStyle(Paint.Style.FILL); paint.setColor(0xCC0A2042);
            c.drawRoundRect(x, y, x + barW, y + barH, 10f, 10f, paint);
            float ratio = Math.max(0f, Math.min(1f, f.hp / Math.max(1f, f.maxHp)));
            paint.setColor(f.color);
            c.drawRoundRect(x + 3f, y + 3f, x + 3f + (barW - 6f) * ratio, y + barH - 3f, 7f, 7f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3f); paint.setColor(0xFFFFFFFF);
            c.drawRoundRect(x, y, x + barW, y + barH, 10f, 10f, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(i % 2 == 0 ? Paint.Align.LEFT : Paint.Align.RIGHT);
            paint.setTextSize(viewH * 0.026f); paint.setFakeBoldText(true); paint.setColor(0xFFFFFFFF);
            String name = CharacterDef.get(f.charId).name + " [" + f.wins + "]";
            if (settings.showHealthNum) name += "  " + (int) Math.ceil(Math.max(0f, f.hp));
            c.drawText(name, i % 2 == 0 ? x + 6 : x + barW - 6, y + barH + viewH * 0.030f, paint);
        }

        if (world.gameMode == GameWorld.MODE_SOCCER) {
            drawOutlinedText(c, world.soccerScoreL + "  -  " + world.soccerScoreR,
                viewW * 0.5f, viewH * 0.165f, viewH * 0.055f, 0xFFFFFFFF, 0xFF0A2042, 8f);
        } else if (world.gameMode == GameWorld.MODE_SURVIVAL) {
            drawOutlinedText(c, "WAVE " + world.survivalWave,
                viewW * 0.5f, viewH * 0.155f, viewH * 0.042f, 0xFFFFCA28, 0xFF0A2042, 6f);
        }
    }

    // =========================================================================
    // MULTI-TOUCH INPUT HANDLER
    // =========================================================================
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int pid = e.getPointerId(idx);
        float tx = e.getX(idx), ty = e.getY(idx);

        boolean uiActive = (pickerType != PICK_NONE) || (screen != SCR_PLAY) || paused || world.roundOver || world.waitingUpgrade;
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int hit = findHitBtn(tx, ty);
            if (hit >= 0) {
                handleBtnClick(hit, tx);
                return true;
            }
            if (pickerType != PICK_NONE) { pickerType = PICK_NONE; return true; }
            if (uiActive) return true;

            int slot = resolveTouchSlot(tx, ty);
            if (slot >= 0 && joyPid[slot] < 0) {
                joyPid[slot] = pid;
                joyBaseX[slot] = tx; joyBaseY[slot] = ty;
                joyKnobX[slot] = tx; joyKnobY[slot] = ty;
                world.fighters[slot].inActive = true;
                world.fighters[slot].inX = 0f; world.fighters[slot].inY = 0f;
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
                        float dx = mx - joyBaseX[s], dy = my - joyBaseY[s];
                        float dist = (float) Math.hypot(dx, dy);
                        if (dist > maxR * 1.35f) {
                            float pull = dist - maxR * 1.35f;
                            joyBaseX[s] += (dx / dist) * pull;
                            joyBaseY[s] += (dy / dist) * pull;
                            dx = mx - joyBaseX[s]; dy = my - joyBaseY[s];
                            dist = (float) Math.hypot(dx, dy);
                        }
                        float clamped = Math.min(dist, maxR);
                        float nx = (dist > 0.01f) ? (dx / dist) : 0f;
                        float ny = (dist > 0.01f) ? (dy / dist) : 0f;
                        joyKnobX[s] = joyBaseX[s] + nx * clamped;
                        joyKnobY[s] = joyBaseY[s] + ny * clamped;
                        float norm = clamped / maxR;
                        if (norm < 0.12f) { world.fighters[s].inX = 0f; world.fighters[s].inY = 0f; }
                        else { world.fighters[s].inX = nx * norm; world.fighters[s].inY = ny * norm; }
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
                    world.fighters[s].inX = 0f; world.fighters[s].inY = 0f;
                }
            }
            return true;
        }
        return true;
    }

    private int resolveTouchSlot(float x, float y) {
        int humans = 0;
        for (int i = 0; i < 4; i++) if (world.fighters[i].active && !world.fighters[i].isCpu) humans++;
        if (humans <= 1) return (world.fighters[0].active && !world.fighters[0].isCpu) ? 0 : -1;
        if (humans == 2 && !(world.fighters[2].active && !world.fighters[2].isCpu)
                        && !(world.fighters[3].active && !world.fighters[3].isCpu)) {
            if (x < viewW * 0.47f) return 0;
            if (x > viewW * 0.53f) return 1;
            return -1;
        }
        boolean left = x < viewW * 0.48f, right = x > viewW * 0.52f, bottom = y > viewH * 0.50f;
        int cand = -1;
        if (left && bottom) cand = 0;
        else if (right && bottom) cand = 1;
        else if (left && !bottom) cand = 2;
        else if (right && !bottom) cand = 3;
        return (cand >= 0 && world.fighters[cand].active && !world.fighters[cand].isCpu) ? cand : -1;
    }

    private int findHitBtn(float x, float y) {
        for (int i = btnCount - 1; i >= 0; i--) {
            if (x >= bL[i] && x <= bR[i] && y >= bT[i] && y <= bB[i]) return bId[i];
        }
        return -1;
    }

    private void handleBtnClick(int id, float touchX) {
        sfx.play(SoundSynth.SFX_CLICK, 0.8f);
        if (id == ID_CLOSE_PICKER) { pickerType = PICK_NONE; return; }
        if (id == ID_PICKER_PAGE) { pickerPage = (pickerPage + 1) % 2; return; }
        if (id == ID_OPEN_MINIGAMES) { pickerType = PICK_MINIGAME; return; }
        if (id == ID_OPEN_BATTLEMODE) { pickerType = PICK_BATTLEMODE; return; }
        if (id == ID_MODE_SOCCER) { pickerType = PICK_NONE; selectedMode = GameWorld.MODE_SOCCER; world.activePlayerCount = 2; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_DOUBLE) { pickerType = PICK_NONE; selectedMode = GameWorld.MODE_DOUBLE_TROUBLE; world.activePlayerCount = 4; world.team2v2 = true; screen = SCR_LOADOUT; return; }

        if (id >= ID_GRID_BASE) {
            int idx = id - ID_GRID_BASE;
            if (pickerType == PICK_BATTLEMODE && idx < Settings.BATTLE_MODE_NAMES.length) {
                settings.battleMode = idx; settings.save();
                pickerType = PICK_NONE;
                return;
            }
            Fighter f = world.fighters[pickerSlot];
            if (pickerType == PICK_WEAPON && idx < WeaponDef.ALL.length) f.weaponId = idx;
            else if (pickerType == PICK_SKIN && idx < CharacterDef.ALL.length) {
                f.charId = idx; f.headId = idx; f.bodyId = idx; f.capeId = idx;
            }
            pickerType = PICK_NONE;
            return;
        }

        if (id == ID_MODE_1P) { selectedMode = GameWorld.MODE_1P; world.activePlayerCount = 2; world.fighters[1].isCpu = true; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_2P) { selectedMode = GameWorld.MODE_2P; world.activePlayerCount = 2; world.fighters[1].isCpu = false; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_3P) { selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 3; leftTabSlot = 0; rightTabSlot = 1; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_4P) { selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 4; leftTabSlot = 0; rightTabSlot = 1; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_BOSS) { selectedMode = GameWorld.MODE_1P; world.activePlayerCount = 2; world.fighters[1].isCpu = true; world.fighters[1].aiLevel = 3; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_SURVIVAL) { selectedMode = GameWorld.MODE_SURVIVAL; world.activePlayerCount = 1; world.fighters[1].isCpu = true; screen = SCR_LOADOUT; return; }

        if (id == ID_TAB_S1) { leftTabSlot = 0; return; }
        if (id == ID_TAB_S2) { leftTabSlot = 2; return; }
        if (id == ID_TAB_S3) { rightTabSlot = 1; return; }
        if (id == ID_TAB_S4) { rightTabSlot = 3; return; }
        if (id == ID_TEAM_YES) { world.team2v2 = true; return; }
        if (id == ID_TEAM_FFA) { world.team2v2 = false; return; }

        if (id == ID_SETTINGS) { prevScreen = screen; screen = SCR_SETTINGS; return; }
        if (id == ID_DEFAULT_SETTINGS) { settings.resetDefaults(); sfx.setEnabled(settings.sfxEnabled); return; }
        if (id == ID_BACK) {
            if (screen == SCR_SETTINGS) screen = prevScreen;
            else { paused = false; screen = SCR_MENU; }
            return;
        }
        if (id == ID_MAP_PREV) { world.arenaId = (world.arenaId - 1 + ArenaDef.NAMES.length) % ArenaDef.NAMES.length; return; }
        if (id == ID_MAP_NEXT) { world.arenaId = (world.arenaId + 1) % ArenaDef.NAMES.length; return; }
        if (id == ID_PLAY) {
            for (int i = 0; i < 4; i++) joyPid[i] = -1;
            paused = false;
            world.startMatch(selectedMode);
            screen = SCR_PLAY;
            return;
        }
        if (id == ID_PAUSE) { paused = !paused; return; }
        if (id == ID_RESUME) { paused = false; return; }
        if (id == ID_REMATCH) { for (int i = 0; i < 4; i++) joyPid[i] = -1; paused = false; world.resetRound(); return; }
        if (id >= ID_UPG_BASE && id < ID_UPG_BASE + 3) { world.applySurvivalUpgrade(id - ID_UPG_BASE); return; }

        if (id >= ID_SET_TOGGLE && id < ID_SET_TOGGLE + 10) {
            switch (id - ID_SET_TOGGLE) {
                case 0: settings.energyShield = !settings.energyShield; break;
                case 1: settings.instantKo = !settings.instantKo; break;
                case 2: settings.charPassives = !settings.charPassives; break;
                case 3: settings.showHealthNum = !settings.showHealthNum; break;
                case 4: settings.oneHitKo = !settings.oneHitKo; break;
                case 5: settings.sfxEnabled = !settings.sfxEnabled; sfx.setEnabled(settings.sfxEnabled); break;
                case 6: settings.gravityMode = (settings.gravityMode + 1) % 3; break;
                case 7: settings.bigHead = !settings.bigHead; break;
                case 8: settings.soccerWeapons = !settings.soccerWeapons; break;
            }
            settings.save();
            return;
        }
        if (id >= ID_SET_SLIDER && id < ID_SET_SLIDER + 5) {
            // Cycle cleanly through slider steps (or jump to tap position)
            int s = id - ID_SET_SLIDER;
            if (s == 0) settings.damageMul = (settings.damageMul >= 1.95f) ? 0.5f : (settings.damageMul + 0.5f);
            else if (s == 1) settings.jumpMul = (settings.jumpMul >= 1.55f) ? 0.7f : (settings.jumpMul + 0.3f);
            else if (s == 2) settings.skillSpeedMul = (settings.skillSpeedMul >= 1.95f) ? 0.5f : (settings.skillSpeedMul + 0.5f);
            settings.save();
            return;
        }

        if (id >= ID_P_BASE) {
            int slot = (id - ID_P_BASE) / 20;
            int act = (id - ID_P_BASE) % 20;
            if (slot < 0 || slot >= 4) return;
            Fighter f = world.fighters[slot];
            switch (act) {
                case ACT_WEAPON:
                    pickerSlot = slot; pickerType = PICK_WEAPON; pickerPage = 0;
                    pickerOnLeft = (slot % 2 == 0);
                    break;
                case ACT_SKIN:
                    pickerSlot = slot; pickerType = PICK_SKIN; pickerPage = 0;
                    pickerOnLeft = (slot % 2 == 0);
                    break;
                case ACT_COLOR: {
                    int ci = 0;
                    for (int k = 0; k < STICK_COLORS.length; k++) if (STICK_COLORS[k] == f.color) { ci = k; break; }
                    f.color = STICK_COLORS[(ci + 1) % STICK_COLORS.length];
                    break;
                }
                case ACT_MIX:
                    f.headId = (f.headId + 1) % CharacterDef.ALL.length;
                    f.capeId = (f.capeId + 3) % CharacterDef.ALL.length;
                    break;
                case ACT_RANDOM:
                    f.charId = world.randInt(CharacterDef.ALL.length);
                    f.headId = f.charId; f.bodyId = f.charId; f.capeId = f.charId;
                    f.weaponId = world.randInt(WeaponDef.ALL.length);
                    break;
                case ACT_ROLE:
                    if (slot == 0) {
                        int ci = 0;
                        for (int k = 0; k < STICK_COLORS.length; k++) if (STICK_COLORS[k] == f.color) { ci = k; break; }
                        f.color = STICK_COLORS[(ci + 1) % STICK_COLORS.length];
                    } else if (selectedMode == GameWorld.MODE_1P) {
                        f.aiLevel = (f.aiLevel + 1) % 4;
                    } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
                        f.isCpu = !f.isCpu;
                        world.activePlayerCount = f.isCpu ? 1 : 2;
                    } else {
                        if (slot >= world.activePlayerCount) { world.activePlayerCount = slot + 1; f.isCpu = false; }
                        else if (!f.isCpu) { f.isCpu = true; f.aiLevel = 1; }
                        else if (f.aiLevel < 3) { f.aiLevel++; }
                        else if (slot >= 2) { world.activePlayerCount = slot; }
                        else { f.isCpu = false; }
                    }
                    break;
            }
        }
    }
}
