package id.rn11.supremeduelist.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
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
 * 90fps Hardware-Accelerated SurfaceView with Authentic Classic Supreme Duelist UI,
 * 3D Cartoon-Bevel Buttons, Retro TV Map Selector, Grid Weapon/Hero Pickers,
 * and 4-Corner Anti-Collision Multi-Touch Joysticks.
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

    private static final float FIXED_DT = 1f / 120f;

    // Classic Supreme Stickman Color Palette
    private static final int[] STICK_COLORS = {
        0xFF00E5FF, // Classic Cyan
        0xFFFACC15, // Classic Yellow
        0xFFFF3B5C, // Classic Red
        0xFF22C55E, // Classic Green
        0xFFA855F7, // Classic Purple
        0xFFFF8C00, // Classic Orange
        0xFFF8FAFC, // Classic White
        0xFFFF4FD8  // Classic Pink
    };

    private final Settings settings;
    private final SoundSynth sfx;
    private final GameWorld world;

    private volatile boolean running = false;
    private Thread renderThread;
    private int viewW = 2400, viewH = 1080;
    private LinearGradient bgGrad;

    private int screen = SCR_MENU;
    private int prevScreen = SCR_MENU;
    private boolean paused = false;
    private int selectedMode = GameWorld.MODE_1P;
    private float menuAnimTime = 0f;

    // Popup Grid Picker State (Weapon / Skin / Minigame)
    private int pickerType = PICK_NONE;
    private int pickerSlot = 0;

    // 4-Player Multi-Touch Joystick State (pointerId locked per slot)
    private final int[] joyPid = { -1, -1, -1, -1 };
    private final float[] joyBaseX = new float[4];
    private final float[] joyBaseY = new float[4];
    private final float[] joyKnobX = new float[4];
    private final float[] joyKnobY = new float[4];

    // Zero-GC Drawing Helpers
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final RectF tmpRect = new RectF();

    // Hit-box registry per frame
    private static final int MAX_BTNS = 72;
    private final float[] bL = new float[MAX_BTNS];
    private final float[] bT = new float[MAX_BTNS];
    private final float[] bR = new float[MAX_BTNS];
    private final float[] bB = new float[MAX_BTNS];
    private final int[] bId = new int[MAX_BTNS];
    private int btnCount = 0;

    // Button IDs
    private static final int ID_MODE_1P = 100;
    private static final int ID_MODE_2P = 101;
    private static final int ID_MODE_4P = 102;
    private static final int ID_MODE_SURVIVAL = 103;
    private static final int ID_OPEN_MINIGAMES = 104;
    private static final int ID_MODE_SOCCER = 105;
    private static final int ID_MODE_DOUBLE = 106;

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
    private static final int ID_SFX_TOGGLE = 120;
    private static final int ID_PASSIVE_TOGGLE = 121;
    private static final int ID_GRAV_TOGGLE = 122;
    private static final int ID_CLOSE_PICKER = 123;

    private static final int ID_UPG_BASE = 130;     // 130..132
    private static final int ID_SET_BASE = 200;     // 200..215
    private static final int ID_P_BASE = 300;       // 300 + slot*20 + act
    private static final int ACT_WEAPON = 0;
    private static final int ACT_SKIN = 1;
    private static final int ACT_COLOR = 2;
    private static final int ACT_MIX = 3;
    private static final int ACT_RANDOM = 4;
    private static final int ACT_ROLE = 5;

    private static final int ID_GRID_BASE = 500;    // 500..539 (grid items)

    public GameView(Context ctx) {
        super(ctx);
        this.settings = new Settings(ctx);
        this.sfx = new SoundSynth();
        this.sfx.setEnabled(settings.sfxEnabled);
        this.world = new GameWorld(settings, sfx);
        // Classic default P1 Cyan vs P2 Yellow!
        world.fighters[0].color = STICK_COLORS[0];
        world.fighters[1].color = STICK_COLORS[1];
        world.fighters[2].color = STICK_COLORS[2];
        world.fighters[3].color = STICK_COLORS[3];
        getHolder().addCallback(this);
        setFocusable(true);
    }

    public boolean onBackPressed() {
        if (pickerType != PICK_NONE) {
            pickerType = PICK_NONE;
            return true;
        }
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
        bgGrad = new LinearGradient(0, 0, 0, viewH, 0xFF155A8A, 0xFF0A3250, Shader.TileMode.CLAMP);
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

    private void drawSupremeBg(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        if (bgGrad != null) paint.setShader(bgGrad);
        else paint.setColor(0xFF114B73);
        c.drawRect(0, 0, viewW, viewH, paint);
        paint.setShader(null);
    }

    /**
     * Authentic Supreme Duelist 3D Cartoon-Bevel Rounded Button.
     */
    private void drawBevelBtn(Canvas c, int id, float l, float t, float r, float b,
                              String label, int topCol, int shadowCol, int textCol, float textSize) {
        addBtn(id, l, t, r, b);
        float rad = Math.min(22f, (b - t) * 0.24f);
        float depth = Math.max(6f, (b - t) * 0.11f);

        // Drop shadow
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000000);
        tmpRect.set(l, t + depth + 4f, r, b + 4f);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        // Lower 3D bevel edge
        paint.setColor(shadowCol);
        tmpRect.set(l, t + depth, r, b);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        // Main face
        paint.setColor(topCol);
        tmpRect.set(l, t, r, b - depth);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        // Top soft gloss highlight
        paint.setColor(0x28FFFFFF);
        tmpRect.set(l + 6f, t + 4f, r - 6f, t + (b - t - depth) * 0.44f);
        c.drawRoundRect(tmpRect, rad * 0.7f, rad * 0.7f, paint);

        // Bold text with crisp dark drop-shadow
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(textSize);
        float tx = (l + r) * 0.5f;
        float ty = (t + b - depth) * 0.5f + textSize * 0.35f;
        paint.setColor(0x88000000);
        c.drawText(label, tx + 2f, ty + 3f, paint);
        paint.setColor(textCol);
        c.drawText(label, tx, ty, paint);
    }

    private void drawNavyPill(Canvas c, int id, float l, float t, float r, float b,
                              String label, int textCol, float textSize) {
        addBtn(id, l, t, r, b);
        float rad = (b - t) * 0.35f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0A2042);
        tmpRect.set(l, t, r, b);
        c.drawRoundRect(tmpRect, rad, rad, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setColor(0x44FFFFFF);
        c.drawRoundRect(tmpRect, rad, rad, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(textSize);
        paint.setColor(textCol);
        c.drawText(label, (l + r) * 0.5f, (t + b) * 0.5f + textSize * 0.35f, paint);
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

    private void drawFrame(Canvas c) {
        resetBtns();
        if (screen == SCR_MENU) drawMainMenu(c);
        else if (screen == SCR_LOADOUT) drawLoadout(c);
        else if (screen == SCR_SETTINGS) drawSettings(c);
        else drawGameplay(c);

        if (pickerType != PICK_NONE) {
            drawPickerPopup(c);
        }
    }

    // =========================================================================
    // 1. AUTHENTIC SUPREME DUELIST MAIN MENU
    // =========================================================================
    private void drawMainMenu(Canvas c) {
        drawSupremeBg(c);

        // Top-Left Settings Gear & Top-Right Sound Toggle
        drawBevelBtn(c, ID_SETTINGS, viewW * 0.025f, viewH * 0.035f, viewW * 0.095f, viewH * 0.135f,
            "SET", 0xFF1E3A5F, 0xFF0E213A, 0xFFFFFFFF, viewH * 0.030f);
        drawBevelBtn(c, ID_SFX_TOGGLE, viewW * 0.905f, viewH * 0.035f, viewW * 0.975f, viewH * 0.135f,
            settings.sfxEnabled ? "SFX" : "MUTE",
            settings.sfxEnabled ? 0xFF1E3A5F : 0xFF475569, 0xFF0E213A, 0xFFFFFFFF, viewH * 0.028f);

        // Left & Right Iconic Kung-Fu Stickman Silhouettes (dark navy with oval shadow)
        drawMenuSilhouette(c, viewW * 0.16f, viewH * 0.56f, viewH * 0.0022f, 1f);
        drawMenuSilhouette(c, viewW * 0.84f, viewH * 0.56f, viewH * 0.0022f, -1f);

        // Iconic SUPREME DUELIST STICKMAN Banner Logo
        float logoY = viewH * 0.195f;
        drawOutlinedText(c, "SUPREME DUELIST", viewW * 0.5f, logoY, viewH * 0.092f,
            0xFF203A72, 0xFFFFFFFF, 14f);
        // Orange STICKMAN sub-badge
        tmpRect.set(viewW * 0.39f, logoY + viewH * 0.015f, viewW * 0.61f, logoY + viewH * 0.085f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF1A2D5A);
        c.drawRoundRect(tmpRect, 14f, 14f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4f);
        paint.setColor(0xFFFFFFFF);
        c.drawRoundRect(tmpRect, 14f, 14f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(viewH * 0.044f);
        paint.setColor(0xFFFF9800);
        c.drawText("STICKMAN LITE", viewW * 0.5f, logoY + viewH * 0.066f, paint);

        // Center Vertical Stack of Classic Colored Bevel Buttons (exact Supreme layout!)
        float bw = viewW * 0.27f;
        float bh = viewH * 0.128f;
        float bx = (viewW - bw) * 0.5f;
        float gap = viewH * 0.025f;
        float by = viewH * 0.33f;

        drawBevelBtn(c, ID_MODE_1P, bx, by, bx + bw, by + bh,
            "1 player", 0xFF2196F3, 0xFF125A99, 0xFFFFFFFF, viewH * 0.048f);
        by += bh + gap;
        drawBevelBtn(c, ID_MODE_2P, bx, by, bx + bw, by + bh,
            "2 player", 0xFF4CAF50, 0xFF276E2B, 0xFFFFFFFF, viewH * 0.048f);
        by += bh + gap;
        drawBevelBtn(c, ID_MODE_4P, bx, by, bx + bw, by + bh,
            "3-4 players", 0xFF9C27B0, 0xFF5D136A, 0xFFFFFFFF, viewH * 0.046f);
        by += bh + gap;
        drawBevelBtn(c, ID_MODE_SURVIVAL, bx, by, bx + bw, by + bh,
            "survival", 0xFFD32F2F, 0xFF821818, 0xFFFFFFFF, viewH * 0.048f);

        // Bottom-Right Orange Bevel Button: Mini Games (Soccer + Double Trouble)
        drawBevelBtn(c, ID_OPEN_MINIGAMES, viewW * 0.72f, viewH * 0.78f, viewW * 0.96f, viewH * 0.92f,
            "mini games", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.044f);

        // Bottom-Left Quick Battle Mode Pill
        drawBevelBtn(c, ID_BATTLE_MODE, viewW * 0.04f, viewH * 0.80f, viewW * 0.28f, viewH * 0.92f,
            Settings.BATTLE_MODE_NAMES[settings.battleMode],
            0xFF1565C0, 0xFF0B3A75, 0xFFFFEB3B, viewH * 0.035f);
    }

    private void drawMenuSilhouette(Canvas c, float cx, float cy, float sc, float dir) {
        float bob = (float) Math.sin(menuAnimTime * 2.8f + (dir > 0 ? 0f : 1.5f)) * 7f * sc;
        // Soft ground oval shadow
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000E1A);
        c.drawOval(cx - 95f * sc, cy + 125f * sc, cx + 95f * sc, cy + 150f * sc, paint);

        paint.setColor(0xFF0A2342);
        // Head
        c.drawCircle(cx, cy - 88f * sc + bob, 32f * sc, paint);
        // Kung-fu stance limbs
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(22f * sc);
        // Spine
        c.drawLine(cx, cy - 55f * sc + bob, cx, cy + 28f * sc + bob, paint);
        // Wide stance legs
        c.drawLine(cx, cy + 28f * sc + bob, cx - 42f * sc, cy + 82f * sc, paint);
        c.drawLine(cx - 42f * sc, cy + 82f * sc, cx - 58f * sc, cy + 132f * sc, paint);
        c.drawLine(cx, cy + 28f * sc + bob, cx + 44f * sc, cy + 80f * sc, paint);
        c.drawLine(cx + 44f * sc, cy + 80f * sc, cx + 62f * sc, cy + 132f * sc, paint);
        // Raised martial arts arms
        c.drawLine(cx, cy - 38f * sc + bob, cx - dir * 56f * sc, cy - 58f * sc + bob, paint);
        c.drawLine(cx - dir * 56f * sc, cy - 58f * sc + bob, cx - dir * 72f * sc, cy - 110f * sc + bob, paint);
        c.drawLine(cx, cy - 38f * sc + bob, cx + dir * 72f * sc, cy - 42f * sc + bob, paint);
    }

    // =========================================================================
    // 2. AUTHENTIC SUPREME CHARACTER & WEAPON SELECT SCREEN
    // =========================================================================
    private void drawLoadout(Canvas c) {
        drawSupremeBg(c);

        // Top-Left Home & Top-Right Settings
        drawBevelBtn(c, ID_BACK, viewW * 0.02f, viewH * 0.03f, viewW * 0.095f, viewH * 0.12f,
            "HOME", 0xFF1E3A5F, 0xFF0E213A, 0xFFFFFFFF, viewH * 0.028f);
        drawBevelBtn(c, ID_SETTINGS, viewW * 0.905f, viewH * 0.03f, viewW * 0.98f, viewH * 0.12f,
            "SET", 0xFF1E3A5F, 0xFF0E213A, 0xFFFFFFFF, viewH * 0.028f);

        boolean fourPanel = (selectedMode == GameWorld.MODE_4P || selectedMode == GameWorld.MODE_DOUBLE_TROUBLE);
        if (fourPanel) {
            drawFourPlayerLoadout(c);
        } else {
            drawClassicTwoSideLoadout(c);
        }

        // Center Column: Iconic Retro White-Framed TV Map Preview + Pills + Yellow GO!
        float tvW = viewW * 0.21f;
        float tvH = viewH * 0.29f;
        float tvX = (viewW - tvW) * 0.5f;
        float tvY = viewH * 0.16f;

        // TV Antenna
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setColor(0xFF94A3B8);
        c.drawLine(tvX + tvW * 0.45f, tvY, tvX + tvW * 0.35f, tvY - viewH * 0.055f, paint);
        c.drawLine(tvX + tvW * 0.55f, tvY, tvX + tvW * 0.65f, tvY - viewH * 0.055f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF38BDF8);
        c.drawArc(tvX + tvW * 0.36f, tvY - viewH * 0.03f, tvX + tvW * 0.64f, tvY + viewH * 0.03f, 180, 180, true, paint);

        // White TV Frame
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFF1F5F9);
        tmpRect.set(tvX, tvY, tvX + tvW, tvY + tvH);
        c.drawRoundRect(tmpRect, 28f, 28f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setColor(0xFF0A2042);
        c.drawRoundRect(tmpRect, 28f, 28f, paint);

        // Dark Inner Screen showing Map Preview
        float pad = 16f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF090F1A);
        tmpRect.set(tvX + pad, tvY + pad, tvX + tvW - pad, tvY + tvH - pad);
        c.drawRoundRect(tmpRect, 18f, 18f, paint);

        // Mini arena name & visual inside TV
        String mapTitle = (selectedMode == GameWorld.MODE_SOCCER) ? "SOCCER PITCH"
            : (selectedMode == GameWorld.MODE_SURVIVAL ? "ZOMBIE HORDE" : ArenaDef.NAMES[world.arenaId]);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(viewH * 0.032f);
        c.drawText(mapTitle, viewW * 0.5f, tvY + tvH * 0.44f, paint);
        // Mini stylized platform bars inside TV
        paint.setColor(0xFF38BDF8);
        c.drawRoundRect(tvX + tvW * 0.22f, tvY + tvH * 0.62f, tvX + tvW * 0.78f, tvY + tvH * 0.69f, 4f, 4f, paint);
        paint.setColor(0xFFF97316);
        c.drawRect(tvX + pad + 6f, tvY + tvH - pad - 14f, tvX + tvW - pad - 6f, tvY + tvH - pad - 4f, paint);

        // Orange Triangle < > Map Switch Arrows (exact Supreme style!)
        if (selectedMode != GameWorld.MODE_SOCCER && selectedMode != GameWorld.MODE_SURVIVAL) {
            drawBevelBtn(c, ID_MAP_PREV, tvX - viewW * 0.048f, tvY + tvH * 0.30f, tvX - viewW * 0.008f, tvY + tvH * 0.70f,
                "<", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.042f);
            drawBevelBtn(c, ID_MAP_NEXT, tvX + tvW + viewW * 0.008f, tvY + tvH * 0.30f, tvX + tvW + viewW * 0.048f, tvY + tvH * 0.70f,
                ">", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.042f);
        }

        // Classic Stacked Toggle Pills below TV (Orange / Red / Blue)
        float pillW = viewW * 0.19f;
        float pillH = viewH * 0.068f;
        float pillX = (viewW - pillW) * 0.5f;
        float pillY = tvY + tvH + viewH * 0.03f;

        if (selectedMode == GameWorld.MODE_4P) {
            drawBevelBtn(c, ID_TEAM_TOGGLE, pillX, pillY, pillX + pillW, pillY + pillH,
                world.team2v2 ? "Team: 2v2" : "Mode: FFA",
                0xFF9C27B0, 0xFF5D136A, 0xFFFFFFFF, viewH * 0.028f);
        } else {
            drawBevelBtn(c, ID_BATTLE_MODE, pillX, pillY, pillX + pillW, pillY + pillH,
                "Mode: " + Settings.BATTLE_MODE_NAMES[settings.battleMode],
                0xFFFF9800, 0xFFB26A00, 0xFF0A2042, viewH * 0.026f);
        }
        pillY += pillH + viewH * 0.015f;
        drawBevelBtn(c, ID_PASSIVE_TOGGLE, pillX, pillY, pillX + pillW, pillY + pillH,
            "Hero Skill: " + (settings.charPassives ? "ON" : "OFF"),
            0xFFD32F2F, 0xFF821818, 0xFFFFFFFF, viewH * 0.026f);
        pillY += pillH + viewH * 0.015f;
        drawBevelBtn(c, ID_GRAV_TOGGLE, pillX, pillY, pillX + pillW, pillY + pillH,
            "Grav: " + Settings.GRAVITY_NAMES[settings.gravityMode],
            0xFF1976D2, 0xFF0D47A1, 0xFFFFFFFF, viewH * 0.026f);

        // Big Iconic Glossy Yellow-Orange "GO!" Button!
        float goW = viewW * 0.18f;
        float goH = viewH * 0.135f;
        float goX = (viewW - goW) * 0.5f;
        float goY = viewH * 0.82f;
        drawBevelBtn(c, ID_PLAY, goX, goY, goX + goW, goY + goH,
            "GO!", 0xFFFFCA28, 0xFFD98200, 0xFFFFFFFF, viewH * 0.062f);
    }

    private void drawClassicTwoSideLoadout(Canvas c) {
        for (int slot = 0; slot < 2; slot++) {
            Fighter f = world.fighters[slot];
            boolean left = (slot == 0);
            int baseId = ID_P_BASE + slot * 20;

            // Top dark-navy pill ("Player" vs "CPU-normal" / "Player 2")
            float hdrW = viewW * 0.21f;
            float hdrX = left ? viewW * 0.15f : viewW * 0.64f;
            String roleLbl;
            if (slot == 0) roleLbl = "Player 1";
            else if (selectedMode == GameWorld.MODE_2P) roleLbl = "Player 2";
            else if (selectedMode == GameWorld.MODE_SURVIVAL) roleLbl = f.isCpu ? "Solo (1P)" : "P2 Co-op";
            else roleLbl = "CPU - " + Settings.AI_NAMES[f.aiLevel];
            drawNavyPill(c, baseId + ACT_ROLE, hdrX, viewH * 0.045f, hdrX + hdrW, viewH * 0.125f,
                roleLbl, 0xFF60A5FA, viewH * 0.034f);

            // HUGE Iconic Black-Outlined Stickman standing in center of side!
            float sx = left ? viewW * 0.255f : viewW * 0.745f;
            float sy = viewH * 0.50f;
            drawBigPreviewStickman(c, f, sx, sy, viewH * 0.0021f, left ? 1f : -1f);

            // Hero & Weapon caption right below stickman's feet
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setTextSize(viewH * 0.030f);
            paint.setColor(0xFFFFFFFF);
            c.drawText(CharacterDef.get(f.charId).name + "  •  " + WeaponDef.get(f.weaponId).name,
                sx, viewH * 0.80f, paint);

            // Bottom dark-navy "Random" Pill
            drawNavyPill(c, baseId + ACT_RANDOM, hdrX, viewH * 0.84f, hdrX + hdrW, viewH * 0.93f,
                "Random", 0xFFFFFFFF, viewH * 0.036f);

            // Outer Edge Vertical Icon Strip (Exact Supreme Duelist Layout: weapon / skin / color / mix!)
            float iconW = viewW * 0.095f;
            float iconH = viewH * 0.145f;
            float ix = left ? viewW * 0.025f : viewW * 0.88f;
            float iy = viewH * 0.175f;
            float igap = viewH * 0.032f;

            drawBevelBtn(c, baseId + ACT_WEAPON, ix, iy, ix + iconW, iy + iconH,
                "weapon", 0xFF1E3A5F, 0xFF0E213A, 0xFFFFCA28, viewH * 0.026f);
            iy += iconH + igap;
            drawBevelBtn(c, baseId + ACT_SKIN, ix, iy, ix + iconW, iy + iconH,
                "skin", 0xFF1E3A5F, 0xFF0E213A, 0xFF38BDF8, viewH * 0.027f);
            iy += iconH + igap;
            drawBevelBtn(c, baseId + ACT_COLOR, ix, iy, ix + iconW, iy + iconH,
                "color", f.color, 0xFF0E213A, 0xFF0A2042, viewH * 0.027f);
            iy += iconH + igap;
            drawBevelBtn(c, baseId + ACT_MIX, ix, iy, ix + iconW, iy + iconH,
                "mix", 0xFF1E3A5F, 0xFF0E213A, 0xFFA855F7, viewH * 0.027f);
        }
    }

    private void drawFourPlayerLoadout(Canvas c) {
        float cw = viewW * 0.34f;
        float ch = viewH * 0.37f;
        float[] xs = { viewW * 0.025f, viewW * 0.635f, viewW * 0.025f, viewW * 0.635f };
        float[] ys = { viewH * 0.155f, viewH * 0.155f, viewH * 0.565f, viewH * 0.565f };

        for (int s = 0; s < 4; s++) {
            Fighter f = world.fighters[s];
            float x = xs[s], y = ys[s];
            int baseId = ID_P_BASE + s * 20;
            boolean enabled = (s < world.activePlayerCount);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(enabled ? 0xCC0A2042 : 0x660A2042);
            tmpRect.set(x, y, x + cw, y + ch);
            c.drawRoundRect(tmpRect, 20f, 20f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.5f);
            paint.setColor(enabled ? f.color : 0x44FFFFFF);
            c.drawRoundRect(tmpRect, 20f, 20f, paint);

            String roleLbl = !enabled ? "OFF (Tap)"
                : (f.isCpu ? "CPU " + Settings.AI_NAMES[f.aiLevel] : "P" + (s + 1) + " HUMAN");
            drawBevelBtn(c, baseId + ACT_ROLE, x + 12, y + 10, x + cw * 0.56f, y + ch * 0.32f,
                roleLbl, enabled ? 0xFF1E3A5F : 0xFF334155, 0xFF091628, enabled ? f.color : 0xFF94A3B8, viewH * 0.025f);
            drawBevelBtn(c, baseId + ACT_COLOR, x + cw * 0.59f, y + 10, x + cw * 0.77f, y + ch * 0.32f,
                "COL", f.color, 0xFF091628, 0xFF0A2042, viewH * 0.023f);
            drawBevelBtn(c, baseId + ACT_RANDOM, x + cw * 0.80f, y + 10, x + cw - 12, y + ch * 0.32f,
                "?", 0xFFFF9800, 0xFFB26A00, 0xFFFFFFFF, viewH * 0.028f);

            drawBevelBtn(c, baseId + ACT_SKIN, x + 12, y + ch * 0.38f, x + cw - 12, y + ch * 0.65f,
                "Hero: " + CharacterDef.get(f.charId).name,
                0xFF154360, 0xFF0A2042, 0xFFFFFFFF, viewH * 0.027f);
            drawBevelBtn(c, baseId + ACT_WEAPON, x + 12, y + ch * 0.70f, x + cw - 12, y + ch - 10,
                "Weapon: " + WeaponDef.get(f.weaponId).name,
                0xFF154360, 0xFF0A2042, 0xFFFFCA28, viewH * 0.027f);
        }
    }

    private void drawBigPreviewStickman(Canvas c, Fighter f, float cx, float cy, float sc, float dir) {
        float bob = (float) Math.sin(menuAnimTime * 3.5f + f.slot) * 6f * sc;

        // Ground shadow
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x44000000);
        c.drawOval(cx - 75f * sc, cy + 122f * sc, cx + 75f * sc, cy + 144f * sc, paint);

        // Cape behind stickman
        CharacterDef capeDef = CharacterDef.get(f.capeId);
        if (capeDef.hasCape) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(26f * sc);
            paint.setColor(capeDef.capeColor);
            c.drawLine(cx - dir * 10f * sc, cy - 32f * sc + bob, cx - dir * 56f * sc, cy + 75f * sc + bob, paint);
        }

        // Thick black cartoon outline + bright stickman fill (EXACT Supreme Duelist look!)
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int pass = 0; pass < 2; pass++) {
            paint.setStrokeWidth((pass == 0 ? 30f : 19f) * sc);
            paint.setColor(pass == 0 ? 0xFF080E18 : f.color);
            // Torso
            c.drawLine(cx, cy - 48f * sc + bob, cx, cy + 32f * sc + bob, paint);
            // Legs
            c.drawLine(cx, cy + 32f * sc + bob, cx - 34f * sc, cy + 125f * sc, paint);
            c.drawLine(cx, cy + 32f * sc + bob, cx + 34f * sc, cy + 125f * sc, paint);
            // Arms
            c.drawLine(cx, cy - 32f * sc + bob, cx - dir * 54f * sc, cy + 28f * sc + bob, paint);
            c.drawLine(cx, cy - 32f * sc + bob, cx + dir * 58f * sc, cy + 14f * sc + bob, paint);
        }

        // Head black outline + Procedural Character Head
        float headR = 32f * sc;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF080E18);
        c.drawCircle(cx, cy - 86f * sc + bob, headR + 6f * sc, paint);
        CharacterDef.drawHead(c, paint, tmpPath, f.headId, cx, cy - 86f * sc + bob, headR,
            dir, 0.5f, menuAnimTime, f.color);

        // Held Weapon preview!
        WeaponDef wd = WeaponDef.get(f.weaponId);
        WeaponDef.drawWeapon(c, paint, wd,
            cx + dir * 58f * sc, cy + 14f * sc + bob,
            cx + dir * 135f * sc, cy - 45f * sc + bob,
            sc * 1.15f, true, wd.accentColor);
    }

    // =========================================================================
    // 3. GRID PICKER POPUP (20 Weapons / 16 Heroes / Mini-Games)
    // =========================================================================
    private void drawPickerPopup(Canvas c) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xCC061626);
        c.drawRect(0, 0, viewW, viewH, paint);

        float pl = viewW * 0.06f, pt = viewH * 0.06f, pr = viewW * 0.94f, pb = viewH * 0.94f;
        tmpRect.set(pl, pt, pr, pb);
        paint.setColor(0xFF103A5C);
        c.drawRoundRect(tmpRect, 24f, 24f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setColor(0xFFFFFFFF);
        c.drawRoundRect(tmpRect, 24f, 24f, paint);

        String title = (pickerType == PICK_WEAPON) ? "CHOOSE WEAPON (20)"
            : (pickerType == PICK_SKIN ? "CHOOSE HERO SKIN (16)" : "MINI GAMES");
        drawOutlinedText(c, title, viewW * 0.5f, pt + viewH * 0.075f, viewH * 0.052f,
            0xFFFFCA28, 0xFF0A2042, 8f);
        drawBevelBtn(c, ID_CLOSE_PICKER, pr - viewW * 0.11f, pt + 14f, pr - 16f, pt + viewH * 0.105f,
            "X", 0xFFD32F2F, 0xFF821818, 0xFFFFFFFF, viewH * 0.04f);

        if (pickerType == PICK_MINIGAME) {
            float bw = viewW * 0.34f, bh = viewH * 0.28f;
            drawBevelBtn(c, ID_MODE_SOCCER, viewW * 0.14f, viewH * 0.38f, viewW * 0.14f + bw, viewH * 0.38f + bh,
                "RAGDOLL SOCCER", 0xFF4CAF50, 0xFF276E2B, 0xFFFFFFFF, viewH * 0.042f);
            drawBevelBtn(c, ID_MODE_DOUBLE, viewW * 0.52f, viewH * 0.38f, viewW * 0.52f + bw, viewH * 0.38f + bh,
                "DOUBLE TROUBLE 2v2", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.038f);
            return;
        }

        int count = (pickerType == PICK_WEAPON) ? WeaponDef.ALL.length : CharacterDef.ALL.length;
        int cols = (pickerType == PICK_WEAPON) ? 5 : 4;
        int rows = (count + cols - 1) / cols;
        float gx = pl + 24f, gy = pt + viewH * 0.125f;
        float gw = (pr - pl - 48f - (cols - 1) * 14f) / cols;
        float gh = (pb - gy - 24f - (rows - 1) * 14f) / rows;
        Fighter cur = world.fighters[pickerSlot];

        for (int i = 0; i < count; i++) {
            int col = i % cols, row = i / cols;
            float l = gx + col * (gw + 14f);
            float t = gy + row * (gh + 14f);
            boolean sel = (pickerType == PICK_WEAPON) ? (cur.weaponId == i) : (cur.charId == i);
            String name = (pickerType == PICK_WEAPON) ? WeaponDef.ALL[i].name : CharacterDef.ALL[i].name;
            int bgTop = sel ? 0xFFFFCA28 : (pickerType == PICK_WEAPON && i >= 10 ? 0xFF283593 : 0xFF155A8A);
            int bgShd = sel ? 0xFFB28700 : 0xFF0A2042;
            int txtC = sel ? 0xFF0A2042 : 0xFFFFFFFF;
            drawBevelBtn(c, ID_GRID_BASE + i, l, t, l + gw, t + gh,
                name, bgTop, bgShd, txtC, viewH * 0.025f);
        }
    }

    // =========================================================================
    // 4. CLASSIC SETTINGS SCREEN
    // =========================================================================
    private void drawSettings(Canvas c) {
        drawSupremeBg(c);

        drawBevelBtn(c, ID_BACK, viewW * 0.03f, viewH * 0.04f, viewW * 0.15f, viewH * 0.13f,
            "DONE", 0xFF4CAF50, 0xFF276E2B, 0xFFFFFFFF, viewH * 0.036f);
        drawOutlinedText(c, "SETTINGS", viewW * 0.5f, viewH * 0.105f, viewH * 0.058f,
            0xFFFFFFFF, 0xFF0A2042, 8f);

        String[] labels = {
            "Energy Shield: " + (settings.energyShield ? "ON (Shield)" : "OFF (Bend Down)"),
            "Instant KO (Lava): " + (settings.instantKo ? "ON" : "OFF (Damage)"),
            "Gravity: " + Settings.GRAVITY_NAMES[settings.gravityMode],
            "Hero Skill Passive: " + (settings.charPassives ? "ON" : "OFF"),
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
            drawBevelBtn(c, ID_SET_BASE + i, l, t, l + colW, t + rowH,
                labels[i], isOn ? 0xFF1976D2 : 0xFF263850, 0xFF0A2042,
                0xFFFFFFFF, viewH * 0.028f);
        }
    }

    // =========================================================================
    // 5. IN-GAME RENDER + CLASSIC MINIMALIST HUD + 4-CORNER FLOATING JOYSTICKS
    // =========================================================================
    private void drawGameplay(Canvas c) {
        world.render(c, paint, viewW, viewH);

        if (settings.battleMode != Settings.BM_NO_HEALTH_BAR) {
            drawCornerHud(c);
        }

        drawBevelBtn(c, ID_PAUSE, viewW * 0.468f, viewH * 0.02f, viewW * 0.532f, viewH * 0.105f,
            "||", 0xCC1E3A5F, 0xCC0A2042, 0xFFFFFFFF, viewH * 0.036f);

        // Active Floating Joysticks (classic translucent ring + colored ability arc)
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

        // Survival Wave Upgrade Picker
        if (world.waitingUpgrade) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC061626);
            c.drawRect(0, 0, viewW, viewH, paint);
            drawOutlinedText(c, "WAVE " + world.survivalWave + " CLEAR! CHOOSE UPGRADE",
                viewW * 0.5f, viewH * 0.28f, viewH * 0.056f, 0xFFFFCA28, 0xFF0A2042, 8f);
            float bw = viewW * 0.26f, bh = viewH * 0.24f, gx = viewW * 0.03f;
            float sx = (viewW - (bw * 3 + gx * 2)) * 0.5f;
            for (int k = 0; k < 3; k++) {
                float l = sx + k * (bw + gx);
                drawBevelBtn(c, ID_UPG_BASE + k, l, viewH * 0.38f, l + bw, viewH * 0.38f + bh,
                    GameWorld.UPGRADE_NAMES[world.upgradeChoices[k]],
                    0xFF1976D2, 0xFF0D47A1, 0xFFFFFFFF, viewH * 0.033f);
            }
            return;
        }

        // Pause Overlay
        if (paused) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xBB061626);
            c.drawRect(0, 0, viewW, viewH, paint);
            drawOutlinedText(c, "PAUSED", viewW * 0.5f, viewH * 0.29f, viewH * 0.068f,
                0xFFFFFFFF, 0xFF0A2042, 10f);
            drawBevelBtn(c, ID_RESUME, viewW * 0.36f, viewH * 0.37f, viewW * 0.64f, viewH * 0.50f,
                "RESUME", 0xFF4CAF50, 0xFF276E2B, 0xFFFFFFFF, viewH * 0.044f);
            drawBevelBtn(c, ID_REMATCH, viewW * 0.36f, viewH * 0.53f, viewW * 0.64f, viewH * 0.66f,
                "RESTART", 0xFF2196F3, 0xFF125A99, 0xFFFFFFFF, viewH * 0.044f);
            drawBevelBtn(c, ID_BACK, viewW * 0.36f, viewH * 0.69f, viewW * 0.64f, viewH * 0.82f,
                "MAIN MENU", 0xFFD32F2F, 0xFF821818, 0xFFFFFFFF, viewH * 0.044f);
            return;
        }

        // Round Over -> Instant Rematch (<0.4s)
        if (world.roundOver && world.roundEndTimer > 0.35f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xAA061626);
            c.drawRect(0, viewH * 0.22f, viewW, viewH * 0.78f, paint);
            drawOutlinedText(c, world.winnerText, viewW * 0.5f, viewH * 0.41f, viewH * 0.072f,
                world.winnerColor, 0xFF080E18, 10f);
            drawBevelBtn(c, ID_REMATCH, viewW * 0.25f, viewH * 0.52f, viewW * 0.48f, viewH * 0.68f,
                "REMATCH", 0xFF4CAF50, 0xFF276E2B, 0xFFFFFFFF, viewH * 0.048f);
            drawBevelBtn(c, ID_BACK, viewW * 0.52f, viewH * 0.52f, viewW * 0.75f, viewH * 0.68f,
                "MENU", 0xFFFF8F00, 0xFFB25E00, 0xFFFFFFFF, viewH * 0.048f);
        }
    }

    private void drawCornerHud(Canvas c) {
        float barW = viewW * 0.25f;
        float barH = viewH * 0.040f;
        for (int i = 0; i < 4; i++) {
            Fighter f = world.fighters[i];
            if (!f.active) continue;
            float x = (i % 2 == 0) ? viewW * 0.025f : viewW * 0.975f - barW;
            float y = (i < 2) ? viewH * 0.028f : viewH * 0.905f;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xCC0A2042);
            c.drawRoundRect(x, y, x + barW, y + barH, 10f, 10f, paint);

            float ratio = Math.max(0f, Math.min(1f, f.hp / Math.max(1f, f.maxHp)));
            paint.setColor(f.color);
            c.drawRoundRect(x + 3f, y + 3f, x + 3f + (barW - 6f) * ratio, y + barH - 3f, 7f, 7f, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(0xFFFFFFFF);
            c.drawRoundRect(x, y, x + barW, y + barH, 10f, 10f, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(i % 2 == 0 ? Paint.Align.LEFT : Paint.Align.RIGHT);
            paint.setTextSize(viewH * 0.026f);
            paint.setFakeBoldText(true);
            paint.setColor(0xFFFFFFFF);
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
        float tx = e.getX(idx);
        float ty = e.getY(idx);

        boolean uiActive = (pickerType != PICK_NONE) || (screen != SCR_PLAY) || paused || world.roundOver || world.waitingUpgrade;
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int hit = findHitBtn(tx, ty);
            if (hit >= 0) {
                handleBtnClick(hit);
                return true;
            }
            if (uiActive) return true;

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
        int humans = 0;
        for (int i = 0; i < 4; i++) if (world.fighters[i].active && !world.fighters[i].isCpu) humans++;
        if (humans <= 1) {
            if (settings.dedicatedSkillBtn && x > viewW * 0.65f) {
                world.fighters[0].triggerSkillReq = true;
                return -1;
            }
            return (world.fighters[0].active && !world.fighters[0].isCpu) ? 0 : -1;
        }
        if (humans == 2 && !(world.fighters[2].active && !world.fighters[2].isCpu)
                        && !(world.fighters[3].active && !world.fighters[3].isCpu)) {
            if (x < viewW * 0.47f) return 0;
            if (x > viewW * 0.53f) return 1;
            return -1;
        }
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
        if (id == ID_CLOSE_PICKER) { pickerType = PICK_NONE; return; }
        if (id == ID_OPEN_MINIGAMES) { pickerType = PICK_MINIGAME; return; }
        if (id == ID_MODE_SOCCER) {
            pickerType = PICK_NONE;
            selectedMode = GameWorld.MODE_SOCCER;
            world.activePlayerCount = 2;
            screen = SCR_LOADOUT;
            return;
        }
        if (id == ID_MODE_DOUBLE) {
            pickerType = PICK_NONE;
            selectedMode = GameWorld.MODE_DOUBLE_TROUBLE;
            world.activePlayerCount = 4;
            screen = SCR_LOADOUT;
            return;
        }
        if (id >= ID_GRID_BASE) {
            int idx = id - ID_GRID_BASE;
            Fighter f = world.fighters[pickerSlot];
            if (pickerType == PICK_WEAPON && idx < WeaponDef.ALL.length) {
                f.weaponId = idx;
            } else if (pickerType == PICK_SKIN && idx < CharacterDef.ALL.length) {
                f.charId = idx; f.headId = idx; f.bodyId = idx; f.capeId = idx;
            }
            pickerType = PICK_NONE;
            return;
        }

        if (id == ID_MODE_1P) { selectedMode = GameWorld.MODE_1P; world.activePlayerCount = 2; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_2P) { selectedMode = GameWorld.MODE_2P; world.activePlayerCount = 2; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_4P) { selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 4; screen = SCR_LOADOUT; return; }
        if (id == ID_MODE_SURVIVAL) { selectedMode = GameWorld.MODE_SURVIVAL; world.activePlayerCount = 1; world.fighters[1].isCpu = true; screen = SCR_LOADOUT; return; }

        if (id == ID_BATTLE_MODE) {
            settings.battleMode = (settings.battleMode + 1) % Settings.BATTLE_MODE_NAMES.length;
            settings.save();
            return;
        }
        if (id == ID_PASSIVE_TOGGLE) { settings.charPassives = !settings.charPassives; settings.save(); return; }
        if (id == ID_GRAV_TOGGLE) { settings.gravityMode = (settings.gravityMode + 1) % 3; settings.save(); return; }
        if (id == ID_SFX_TOGGLE) { settings.sfxEnabled = !settings.sfxEnabled; sfx.setEnabled(settings.sfxEnabled); settings.save(); return; }
        if (id == ID_SETTINGS) { prevScreen = screen; screen = SCR_SETTINGS; return; }
        if (id == ID_BACK) {
            if (screen == SCR_SETTINGS) screen = prevScreen;
            else { paused = false; screen = SCR_MENU; }
            return;
        }
        if (id == ID_MAP_PREV) { world.arenaId = (world.arenaId - 1 + ArenaDef.NAMES.length) % ArenaDef.NAMES.length; return; }
        if (id == ID_MAP_NEXT) { world.arenaId = (world.arenaId + 1) % ArenaDef.NAMES.length; return; }
        if (id == ID_TEAM_TOGGLE) { world.team2v2 = !world.team2v2; return; }
        if (id == ID_PLAY) {
            for (int i = 0; i < 4; i++) joyPid[i] = -1;
            paused = false;
            world.startMatch(selectedMode);
            screen = SCR_PLAY;
            return;
        }
        if (id == ID_PAUSE) { paused = !paused; return; }
        if (id == ID_RESUME) { paused = false; return; }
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
            switch (id - ID_SET_BASE) {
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
                case ACT_WEAPON:
                    pickerSlot = slot;
                    pickerType = PICK_WEAPON;
                    break;
                case ACT_SKIN:
                    pickerSlot = slot;
                    pickerType = PICK_SKIN;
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
                        if (slot >= world.activePlayerCount) {
                            world.activePlayerCount = slot + 1;
                            f.isCpu = false;
                        } else if (!f.isCpu) {
                            f.isCpu = true;
                            f.aiLevel = 1;
                        } else if (f.aiLevel < 3) {
                            f.aiLevel++;
                        } else if (slot >= 2) {
                            world.activePlayerCount = slot;
                        } else {
                            f.isCpu = false;
                        }
                    }
                    break;
            }
        }
    }
}
