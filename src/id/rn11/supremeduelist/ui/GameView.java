package id.rn11.supremeduelist.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.WindowInsets;

import id.rn11.supremeduelist.audio.BgmManager;
import id.rn11.supremeduelist.audio.SoundSynth;
import id.rn11.supremeduelist.content.ArenaDef;
import id.rn11.supremeduelist.content.CharacterDef;
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;
import id.rn11.supremeduelist.game.MahoragaBrain;

/**
 * Modular 90fps Hardware-Accelerated SurfaceView Orchestrator.
 * Thread-safe (stateLock + double-buffered hitLock), zero per-frame allocations.
 */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    public static final int SCR_SPLASH   = -1;
    public static final int SCR_MENU     = 0;
    public static final int SCR_LOADOUT  = 1;
    public static final int SCR_PLAY     = 2;
    public static final int SCR_SETTINGS    = 3;
    public static final int SCR_BOSS_SELECT = 4;
    public static final int SCR_BOSS_PREP   = 5;

    private static final float FIXED_DT = 1f / 120f;
    private static final float SPLASH_DURATION = 0.85f;

    private final Settings settings;
    private final SoundSynth sfx;
    private final BgmManager bgm;
    private final GameWorld world;
    private final UiAssets assets = new UiAssets();

    private final Object stateLock = new Object();
    private final Object hitLock = new Object();

    private volatile boolean running = false;
    private Thread renderThread;
    private int viewW = 2400, viewH = 1080;
    private volatile float safeInsetLeft = 0f;
    private volatile float safeInsetRight = 0f;

    private volatile int screen = SCR_SPLASH;
    private int prevScreen = SCR_MENU;
    private volatile boolean paused = false;
    private int selectedMode = GameWorld.MODE_1P;
    private float animTime = 0f;
    private float splashTimer = 0f;
    private float transitionAlpha = 0f;
    private float physicsAcc = 0f;

    // 3P/4P active tab per side (left: 0 or 2, right: 1 or 3)
    private int leftTabSlot = 0;
    private int rightTabSlot = 1;

    // Circular Boss Selector wheel state
    private int bossSelectedIdx = 0;
    private float bossWheelAngle = 0f;
    private float bossWheelTarget = 0f;
    private int bossWheelDragPid = -1;
    private float bossWheelLastTouchAngle = 0f;
    private int bossWheelLastDetent = 0;

    // Animated Dual Side-Drawer (0=Left, 1=Right) + Modal Picker State (Max 2 at the same time!)
    private final int[] sidePickerType = { PickerDrawerRenderer.PICK_NONE, PickerDrawerRenderer.PICK_NONE };
    private final int[] sideRenderedType = { PickerDrawerRenderer.PICK_NONE, PickerDrawerRenderer.PICK_NONE };
    private final int[] sidePickerSlot = { 0, 1 };
    private final int[] sidePickerPage = { 0, 0 };
    private final int[] sideCatTab = { 0, 0 };
    private final float[] sideDrawerAnim = { 0f, 0f };
    private final int[] tmpFilterBuf = new int[48];
    private final int[] tmpMatchWpn = new int[4];
    private final int[] tmpMatchHlm = new int[4];

    private int modalType = PickerDrawerRenderer.PICK_NONE;
    private int modalRenderedType = PickerDrawerRenderer.PICK_NONE;
    private float modalAnim = 0f;

    // Multi-touch UI press (up to 2 simultaneous fingers for 2P dual picking!) & slider drag
    private int pressedBtnId = -1;
    private int pressedBtnPid = -1;
    private int pressedBtnId2 = -1;
    private int pressedBtnPid2 = -1;
    private int activeSliderIdx = -1;
    private int activeSliderPid = -1;
    private final float[] sliderTrackBounds = new float[2];

    // Damage-lag HP trail per fighter
    private final float[] hudLagHp = { 100f, 100f, 100f, 100f };

    // 4-Player Multi-Touch Joystick State (pointerId locked per zone)
    private final int[] joyPid = { -1, -1, -1, -1 };
    private final float[] joyBaseX = new float[4];
    private final float[] joyBaseY = new float[4];
    private final float[] joyKnobX = new float[4];
    private final float[] joyKnobY = new float[4];

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final RectF tmpRect = new RectF();

    // Double-buffered Hit-box registry (render thread writes b*, publishes to hit*)
    private static final int MAX_BTNS = 96;
    private final float[] bL = new float[MAX_BTNS];
    private final float[] bT = new float[MAX_BTNS];
    private final float[] bR = new float[MAX_BTNS];
    private final float[] bB = new float[MAX_BTNS];
    private final int[] bId = new int[MAX_BTNS];
    private int btnCount = 0;

    private final float[] hitL = new float[MAX_BTNS];
    private final float[] hitT = new float[MAX_BTNS];
    private final float[] hitR = new float[MAX_BTNS];
    private final float[] hitB = new float[MAX_BTNS];
    private final int[] hitId = new int[MAX_BTNS];
    private int hitCount = 0;

    private final UiPrimitives.BtnSink btnSink = new UiPrimitives.BtnSink() {
        @Override
        public void add(int id, float l, float t, float r, float b) {
            if (btnCount >= MAX_BTNS) return;
            bId[btnCount] = id;
            bL[btnCount] = l;
            bT[btnCount] = t;
            bR[btnCount] = r;
            bB[btnCount] = b;
            btnCount++;
        }
    };

    public GameView(Context ctx) {
        super(ctx);
        SpriteBank.init(ctx);
        MahoragaBrain.init(ctx);
        this.settings = new Settings(ctx);
        this.sfx = new SoundSynth();
        this.sfx.setEnabled(settings.sfxEnabled);
        this.bgm = new BgmManager(ctx);
        this.bgm.setEnabled(settings.sfxEnabled);
        this.world = new GameWorld(settings, sfx);
        world.fighters[0].color = UiTheme.STICK_COLORS[0];
        world.fighters[1].color = UiTheme.STICK_COLORS[1];
        world.fighters[2].color = UiTheme.STICK_COLORS[2];
        world.fighters[3].color = UiTheme.STICK_COLORS[3];
        getHolder().addCallback(this);
        setFocusable(true);
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 28 && insets != null) {
            DisplayCutout cutout = insets.getDisplayCutout();
            if (cutout != null) {
                safeInsetLeft = cutout.getSafeInsetLeft();
                safeInsetRight = cutout.getSafeInsetRight();
            } else {
                safeInsetLeft = 0f;
                safeInsetRight = 0f;
            }
        }
        return super.onApplyWindowInsets(insets);
    }

    private void clearAllJoysticks() {
        for (int i = 0; i < 4; i++) {
            joyPid[i] = -1;
            world.fighters[i].inActive = false;
            world.fighters[i].inX = 0f;
            world.fighters[i].inY = 0f;
        }
    }

    private void syncHudLagHp() {
        for (int i = 0; i < 4; i++) {
            if (world.gameMode == GameWorld.MODE_BOSS_FIGHT && i == 1) {
                hudLagHp[i] = Math.max(0f, world.fighters[i].hp) + (world.bossPhase == 1 ? 150f : (world.bossPhase == 2 ? 75f : 0f));
            } else {
                hudLagHp[i] = Math.max(0f, world.fighters[i].hp);
            }
        }
    }

    public boolean onBackPressed() {
        synchronized (stateLock) {
            if (screen == SCR_SPLASH) { switchScreen(SCR_MENU); return true; }
            if (modalType != PickerDrawerRenderer.PICK_NONE) { modalType = PickerDrawerRenderer.PICK_NONE; return true; }
            if (sidePickerType[0] != PickerDrawerRenderer.PICK_NONE || sidePickerType[1] != PickerDrawerRenderer.PICK_NONE) {
                sidePickerType[0] = PickerDrawerRenderer.PICK_NONE;
                sidePickerType[1] = PickerDrawerRenderer.PICK_NONE;
                return true;
            }
            if (screen == SCR_SETTINGS) { switchScreen(prevScreen); return true; }
            if (screen == SCR_PLAY) {
                clearAllJoysticks();
                if (world.roundOver) {
                    paused = false;
                    switchScreen(world.gameMode == GameWorld.MODE_BOSS_FIGHT ? SCR_BOSS_SELECT : SCR_MENU);
                } else if (paused) {
                    paused = false;
                } else {
                    paused = true;
                }
                return true;
            }
            if (screen == SCR_BOSS_PREP) { switchScreen(SCR_BOSS_SELECT); return true; }
            if (screen == SCR_BOSS_SELECT) { switchScreen(SCR_MENU); return true; }
            if (screen == SCR_LOADOUT) { switchScreen(SCR_MENU); return true; }
            return false;
        }
    }

    public void onWindowFocusLost() {
        synchronized (stateLock) {
            clearAllJoysticks();
            pressedBtnId = -1; pressedBtnPid = -1;
            pressedBtnId2 = -1; pressedBtnPid2 = -1;
            activeSliderIdx = -1; activeSliderPid = -1;
            bossWheelDragPid = -1;
            if (screen == SCR_PLAY && !world.roundOver) paused = true;
        }
    }

    private void stopRenderThread() {
        running = false;
        Thread t = renderThread;
        if (t != null) {
            while (t.isAlive()) {
                try { t.join(); } catch (InterruptedException ignored) {}
            }
            renderThread = null;
        }
    }

    public void onResumeActivity() { sfx.start(); bgm.onResume(); }

    public void onPauseActivity() {
        synchronized (stateLock) {
            clearAllJoysticks();
            if (screen == SCR_PLAY && !world.roundOver) paused = true;
        }
        sfx.stop();
        bgm.onPause();
    }

    public void onTrimMemory() {
        SpriteBank.trimMemory();
    }

    public void onDestroyActivity() {
        stopRenderThread();
        synchronized (stateLock) {
            sfx.stop();
            bgm.release();
            assets.recycle();
            SpriteBank.releaseAll();
        }
    }

    private void switchScreen(int next) {
        if (screen == SCR_SPLASH && next != SCR_SPLASH) {
            assets.recycleSplash();
        }
        clearAllJoysticks();
        sidePickerType[0] = PickerDrawerRenderer.PICK_NONE;
        sidePickerType[1] = PickerDrawerRenderer.PICK_NONE;
        sideRenderedType[0] = PickerDrawerRenderer.PICK_NONE;
        sideRenderedType[1] = PickerDrawerRenderer.PICK_NONE;
        sideDrawerAnim[0] = 0f;
        sideDrawerAnim[1] = 0f;
        modalType = PickerDrawerRenderer.PICK_NONE;
        modalRenderedType = PickerDrawerRenderer.PICK_NONE;
        modalAnim = 0f;
        screen = next;
        transitionAlpha = 0.85f;
        pressedBtnId = -1;
        pressedBtnPid = -1;
        pressedBtnId2 = -1;
        pressedBtnPid2 = -1;
        activeSliderIdx = -1;
        activeSliderPid = -1;
        bossWheelDragPid = -1;
        synchronized (hitLock) { hitCount = 0; }
        if (next == SCR_MENU || next == SCR_LOADOUT) {
            bgm.playTrack(BgmManager.BGM_MAIN_MENU);
        } else if (next == SCR_BOSS_SELECT || next == SCR_BOSS_PREP) {
            bgm.playTrack(BgmManager.BGM_BOSS_LOBBY);
        } else if (next == SCR_PLAY) {
            if (world.gameMode == GameWorld.MODE_BOSS_FIGHT || selectedMode == GameWorld.MODE_BOSS_FIGHT) {
                bgm.playTrack(BgmManager.BGM_BOSS_MAHORAGA);
            } else {
                bgm.playTrack(BgmManager.BGM_MAIN_MENU);
            }
        }
        if (next == SCR_PLAY) {
            int cnt = 0;
            for (int i = 0; i < world.fighters.length && cnt < 4; i++) {
                Fighter f = world.fighters[i];
                if (f != null && f.active) {
                    tmpMatchWpn[cnt] = f.weaponId;
                    tmpMatchHlm[cnt] = f.headId;
                    cnt++;
                }
            }
            SpriteBank.trimForMatch(tmpMatchWpn, tmpMatchHlm, cnt);
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        stopRenderThread();
        android.graphics.Rect sf = holder.getSurfaceFrame();
        if (sf != null && sf.width() > 0 && sf.height() > 0) {
            synchronized (stateLock) {
                viewW = sf.width();
                viewH = sf.height();
            }
        }
        running = true;
        renderThread = new Thread(this, "SD-Render90");
        renderThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        synchronized (stateLock) {
            viewW = Math.max(1, width);
            viewH = Math.max(1, height);
            clearAllJoysticks();
        }
        synchronized (hitLock) { hitCount = 0; }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stopRenderThread();
        synchronized (stateLock) {
            clearAllJoysticks();
            pressedBtnId = -1; pressedBtnPid = -1;
            pressedBtnId2 = -1; pressedBtnPid2 = -1;
            activeSliderIdx = -1; activeSliderPid = -1;
            bossWheelDragPid = -1;
        }
    }

    @Override
    public void run() {
        if (!assets.isLoaded()) assets.load(getContext());
        long prevNs = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float frameDt = (now - prevNs) / 1_000_000_000f;
            prevNs = now;
            if (frameDt > 0.05f) frameDt = 0.05f;

            synchronized (stateLock) {
                animTime += frameDt;

                if (screen == SCR_SPLASH) {
                    splashTimer += frameDt;
                    if (splashTimer >= SPLASH_DURATION) switchScreen(SCR_MENU);
                }

                if (transitionAlpha > 0f) {
                    transitionAlpha = Math.max(0f, transitionAlpha - frameDt * 4.8f);
                }

                for (int s = 0; s < 2; s++) {
                    if (sidePickerType[s] != PickerDrawerRenderer.PICK_NONE) {
                        sideRenderedType[s] = sidePickerType[s];
                        sideDrawerAnim[s] = Math.min(1f, sideDrawerAnim[s] + frameDt * 7.5f);
                    } else if (sideDrawerAnim[s] > 0f) {
                        sideDrawerAnim[s] = Math.max(0f, sideDrawerAnim[s] - frameDt * 8.5f);
                        if (sideDrawerAnim[s] <= 0.001f) sideRenderedType[s] = PickerDrawerRenderer.PICK_NONE;
                    }
                }
                if (modalType != PickerDrawerRenderer.PICK_NONE) {
                    modalRenderedType = modalType;
                    modalAnim = Math.min(1f, modalAnim + frameDt * 7.5f);
                } else if (modalAnim > 0f) {
                    modalAnim = Math.max(0f, modalAnim - frameDt * 8.5f);
                    if (modalAnim <= 0.001f) modalRenderedType = PickerDrawerRenderer.PICK_NONE;
                }

                if (screen == SCR_BOSS_SELECT && bossWheelDragPid < 0) {
                    float diff = bossWheelTarget - bossWheelAngle;
                    bossWheelAngle += diff * Math.min(1f, frameDt * 12f);
                }

                if (screen == SCR_PLAY && !paused) {
                    physicsAcc += frameDt;
                    int steps = 0;
                    while (physicsAcc >= FIXED_DT && steps < 4) {
                        world.step(FIXED_DT);
                        physicsAcc -= FIXED_DT;
                        steps++;
                    }
                    if (physicsAcc > FIXED_DT * 2f) physicsAcc = 0f;
                    if (world.bossPhaseGongEvent) {
                        world.bossPhaseGongEvent = false;
                        bgm.playPhaseGongTing();
                    }
                    if (world.waitingUpgrade || world.roundOver) {
                        clearAllJoysticks();
                    }
                    for (int i = 0; i < 4; i++) {
                        Fighter f = world.fighters[i];
                        float baseTarget = Float.isFinite(f.hp) ? Math.max(0f, f.hp) : 0f;
                        float target = (world.gameMode == GameWorld.MODE_BOSS_FIGHT && i == 1)
                            ? (baseTarget + (world.bossPhase == 1 ? 150f : (world.bossPhase == 2 ? 75f : 0f)))
                            : baseTarget;
                        if (target >= hudLagHp[i]) hudLagHp[i] = target;
                        else hudLagHp[i] = Math.max(target, hudLagHp[i] - Math.max(22f, (hudLagHp[i] - target) * 4.5f) * frameDt);
                    }
                }
            }

            SurfaceHolder holder = getHolder();
            if (!holder.getSurface().isValid()) {
                try { Thread.sleep(10); } catch (InterruptedException ignored) {}
                continue;
            }
            Canvas c = null;
            try { c = holder.lockHardwareCanvas(); }
            catch (Throwable t) { try { c = holder.lockCanvas(); } catch (Throwable ignored) {} }
            if (c != null) {
                try {
                    synchronized (stateLock) {
                        drawFrame(c);
                    }
                } finally {
                    try { holder.unlockCanvasAndPost(c); } catch (Throwable ignored) {}
                }
            } else {
                try { Thread.sleep(4); } catch (InterruptedException ignored) {}
            }
        }
    }

    private void drawFrame(Canvas c) {
        btnCount = 0;
        if (screen == SCR_SPLASH) {
            MainMenuRenderer.drawSplash(c, paint, tmpPath, tmpRect, viewW, viewH,
                splashTimer / SPLASH_DURATION, assets.bgSplash);
            publishHitBoxes();
            return;
        }

        if (screen == SCR_MENU) {
            MainMenuRenderer.drawMainMenu(c, paint, tmpPath, tmpRect, viewW, viewH,
                animTime, settings, btnSink, pressedBtnId);
        } else if (screen == SCR_LOADOUT) {
            LoadoutRenderer.drawLoadout(c, paint, tmpPath, tmpRect, viewW, viewH, animTime,
                world, settings, selectedMode, leftTabSlot, rightTabSlot,
                assets.thumbZombie, assets.thumbDouble, assets.thumbSoccer, btnSink, pressedBtnId);
        } else if (screen == SCR_SETTINGS) {
            SettingsRenderer.drawSettings(c, paint, tmpPath, tmpRect, viewW, viewH,
                settings, btnSink, pressedBtnId);
        } else if (screen == SCR_BOSS_SELECT) {
            BossSelectorRenderer.drawBossSelect(c, paint, tmpPath, tmpRect, viewW, viewH,
                animTime, bossWheelAngle, bossSelectedIdx, settings, btnSink, pressedBtnId);
        } else if (screen == SCR_BOSS_PREP) {
            BossSelectorRenderer.drawBossPrep(c, paint, tmpPath, tmpRect, viewW, viewH,
                animTime, world, btnSink, pressedBtnId);
        } else {
            world.render(c, paint, viewW, viewH);
            GameplayHudRenderer.drawGameplayOverlays(c, paint, tmpPath, tmpRect, viewW, viewH,
                safeInsetLeft, safeInsetRight, animTime, world, settings, paused,
                joyPid, joyBaseX, joyBaseY, joyKnobX, joyKnobY, hudLagHp, btnSink, pressedBtnId);
        }

        // Draw Dual Independent Side-Drawers (Left=0, Right=1) without blocking the opposite player!
        for (int s = 0; s < 2; s++) {
            if (sideDrawerAnim[s] > 0.001f && sideRenderedType[s] != PickerDrawerRenderer.PICK_NONE) {
                if (sidePickerType[s] != PickerDrawerRenderer.PICK_NONE) {
                    float blockL = (s == 0) ? 0f : viewW * 0.56f;
                    float blockR = (s == 0) ? viewW * 0.44f : viewW;
                    int kept = 0;
                    for (int bi = 0; bi < btnCount; bi++) {
                        float bcx = (bL[bi] + bR[bi]) * 0.5f;
                        if (bcx >= blockL && bcx <= blockR) continue;
                        if (kept != bi) {
                            bId[kept] = bId[bi]; bL[kept] = bL[bi]; bT[kept] = bT[bi]; bR[kept] = bR[bi]; bB[kept] = bB[bi];
                        }
                        kept++;
                    }
                    btnCount = kept;
                }
                boolean isRightId1 = pressedBtnId >= PickerDrawerRenderer.ID_GRID_BASE_R
                    || pressedBtnId == PickerDrawerRenderer.ID_CLOSE_PICKER_R
                    || pressedBtnId == PickerDrawerRenderer.ID_PICKER_PAGE_R
                    || pressedBtnId == PickerDrawerRenderer.ID_PICKER_PREV_R
                    || (pressedBtnId >= PickerDrawerRenderer.ID_TAB_R_BASE && pressedBtnId < PickerDrawerRenderer.ID_TAB_R_BASE + 4);
                int sidePressed = (s == 0)
                    ? ((pressedBtnId >= 0 && !isRightId1) ? pressedBtnId : pressedBtnId2)
                    : (isRightId1 ? pressedBtnId : pressedBtnId2);
                PickerDrawerRenderer.drawPicker(c, paint, tmpPath, tmpRect, viewW, viewH,
                    animTime, sideDrawerAnim[s], sideRenderedType[s], sidePickerSlot[s], s == 0, sidePickerPage[s],
                    sideCatTab[s], world, settings, assets.thumbSoccer, assets.thumbDouble,
                    sidePickerType[s] != PickerDrawerRenderer.PICK_NONE ? btnSink : NOOP_SINK, sidePressed);
            }
        }
        if (modalAnim > 0.001f && modalRenderedType != PickerDrawerRenderer.PICK_NONE) {
            btnCount = 0; // Modal blocks underlying screen
            PickerDrawerRenderer.drawPicker(c, paint, tmpPath, tmpRect, viewW, viewH,
                animTime, modalAnim, modalRenderedType, 0, true, 0,
                0, world, settings, assets.thumbSoccer, assets.thumbDouble,
                modalType != PickerDrawerRenderer.PICK_NONE ? btnSink : NOOP_SINK, pressedBtnId);
        }

        if (transitionAlpha > 0.01f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A1D38);
            paint.setAlpha((int) (transitionAlpha * 175f));
            c.drawRect(0f, 0f, viewW, viewH, paint);
            paint.setAlpha(255);
        }
        publishHitBoxes();
    }

    private static final UiPrimitives.BtnSink NOOP_SINK = new UiPrimitives.BtnSink() {
        @Override public void add(int id, float l, float t, float r, float b) {}
    };

    private void publishHitBoxes() {
        synchronized (hitLock) {
            hitCount = btnCount;
            if (btnCount > 0) {
                System.arraycopy(bId, 0, hitId, 0, btnCount);
                System.arraycopy(bL, 0, hitL, 0, btnCount);
                System.arraycopy(bT, 0, hitT, 0, btnCount);
                System.arraycopy(bR, 0, hitR, 0, btnCount);
                System.arraycopy(bB, 0, hitB, 0, btnCount);
            }
        }
    }

    // =========================================================================
    // MULTI-TOUCH INPUT HANDLER (Thread-safe, pointer-locked, zero bleed-through)
    // =========================================================================
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int pid = e.getPointerId(idx);
        float tx = e.getX(idx), ty = e.getY(idx);

        synchronized (stateLock) {
            if (screen == SCR_SPLASH) {
                if (action == MotionEvent.ACTION_DOWN) switchScreen(SCR_MENU);
                return true;
            }

            boolean anyPickerOpen = (modalType != PickerDrawerRenderer.PICK_NONE)
                || (sidePickerType[0] != PickerDrawerRenderer.PICK_NONE)
                || (sidePickerType[1] != PickerDrawerRenderer.PICK_NONE);
            boolean uiActive = anyPickerOpen
                || (modalRenderedType != PickerDrawerRenderer.PICK_NONE && modalAnim > 0.05f)
                || (sideRenderedType[0] != PickerDrawerRenderer.PICK_NONE && sideDrawerAnim[0] > 0.05f)
                || (sideRenderedType[1] != PickerDrawerRenderer.PICK_NONE && sideDrawerAnim[1] > 0.05f)
                || (screen != SCR_PLAY) || paused || world.roundOver || world.waitingUpgrade;

            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                int hit = findHitBtn(tx, ty);
                if (hit >= 0) {
                    if (screen == SCR_SETTINGS && hit >= SettingsRenderer.ID_SET_SLIDER && hit < SettingsRenderer.ID_SET_SLIDER + 3) {
                        activeSliderIdx = hit - SettingsRenderer.ID_SET_SLIDER;
                        activeSliderPid = pid;
                        updateSliderFromTouch(activeSliderIdx, tx);
                        return true;
                    }
                    if (pressedBtnId < 0) {
                        pressedBtnId = hit;
                        pressedBtnPid = pid;
                    } else if (pressedBtnId2 < 0 && pid != pressedBtnPid) {
                        pressedBtnId2 = hit;
                        pressedBtnPid2 = pid;
                    } else {
                        pressedBtnId = hit;
                        pressedBtnPid = pid;
                    }
                    if (screen == SCR_BOSS_SELECT && hit >= BossSelectorRenderer.ID_BOSS_SLOT_0
                            && hit < BossSelectorRenderer.ID_BOSS_SLOT_0 + BossSelectorRenderer.NUM_SLOTS) {
                        float wcx = BossSelectorRenderer.getWheelCx(viewW);
                        float wcy = BossSelectorRenderer.getWheelCy(viewH);
                        bossWheelLastTouchAngle = (float) Math.toDegrees(Math.atan2(ty - wcy, tx - wcx));
                        bossWheelLastDetent = Math.round(bossWheelAngle / 60f);
                    }
                    return true;
                }
                if (modalType != PickerDrawerRenderer.PICK_NONE) {
                    modalType = PickerDrawerRenderer.PICK_NONE;
                    return true;
                }
                if (sidePickerType[0] != PickerDrawerRenderer.PICK_NONE || sidePickerType[1] != PickerDrawerRenderer.PICK_NONE) {
                    // Tapping empty space closes only the drawer on that half (or both if tapping center gap)
                    if (tx < viewW * 0.46f) sidePickerType[0] = PickerDrawerRenderer.PICK_NONE;
                    else if (tx > viewW * 0.54f) sidePickerType[1] = PickerDrawerRenderer.PICK_NONE;
                    else {
                        sidePickerType[0] = PickerDrawerRenderer.PICK_NONE;
                        sidePickerType[1] = PickerDrawerRenderer.PICK_NONE;
                    }
                    return true;
                }
                if (screen == SCR_BOSS_SELECT && bossWheelDragPid < 0) {
                    float wcx = BossSelectorRenderer.getWheelCx(viewW);
                    float wcy = BossSelectorRenderer.getWheelCy(viewH);
                    float wr  = BossSelectorRenderer.getWheelR(viewH);
                    float dist = (float) Math.hypot(tx - wcx, ty - wcy);
                    if (dist <= wr * 1.45f) {
                        bossWheelDragPid = pid;
                        bossWheelLastTouchAngle = (float) Math.toDegrees(Math.atan2(ty - wcy, tx - wcx));
                        bossWheelLastDetent = Math.round(bossWheelAngle / 60f);
                        return true;
                    }
                }
                if (uiActive) return true;

                int slot = resolveTouchSlot(tx, ty);
                if (slot >= 0 && joyPid[slot] < 0) {
                    float maxR = Math.min(viewW, viewH) * 0.105f;
                    if (settings.dynamicJoystick) {
                        joyPid[slot] = pid;
                        float minJx = Math.max(maxR + 12f, safeInsetLeft + maxR + 14f);
                        float maxJx = Math.min(viewW - maxR - 12f, viewW - safeInsetRight - maxR - 14f);
                        joyBaseX[slot] = Math.max(minJx, Math.min(maxJx, tx));
                        joyBaseY[slot] = Math.max(viewH * 0.14f + maxR, Math.min(viewH - maxR - 12f, ty));
                        joyKnobX[slot] = joyBaseX[slot];
                        joyKnobY[slot] = joyBaseY[slot];
                        world.fighters[slot].inActive = true;
                        world.fighters[slot].inX = 0f;
                        world.fighters[slot].inY = 0f;
                    } else {
                        float fbx = GameplayHudRenderer.getFixedJoyX(slot, viewW);
                        float fby = GameplayHudRenderer.getFixedJoyY(slot, world.activePlayerCount, viewH);
                        float dist = (float) Math.hypot(tx - fbx, ty - fby);
                        if (dist <= maxR * 2.4f) {
                            joyPid[slot] = pid;
                            joyBaseX[slot] = fbx;
                            joyBaseY[slot] = fby;
                            applyJoystickInput(slot, tx, ty, maxR);
                        }
                    }
                }
                return true;
            }

            if (action == MotionEvent.ACTION_MOVE) {
                if (activeSliderIdx >= 0 && screen == SCR_SETTINGS) {
                    int sIdx = e.findPointerIndex(activeSliderPid);
                    if (sIdx >= 0) updateSliderFromTouch(activeSliderIdx, e.getX(sIdx));
                    return true;
                }
                // Promote medallion press to smooth wheel drag once finger rotates > 5 degrees!
                if (screen == SCR_BOSS_SELECT && bossWheelDragPid < 0
                        && pressedBtnId >= BossSelectorRenderer.ID_BOSS_SLOT_0
                        && pressedBtnId < BossSelectorRenderer.ID_BOSS_SLOT_0 + BossSelectorRenderer.NUM_SLOTS) {
                    int pIdx = e.findPointerIndex(pressedBtnPid);
                    if (pIdx >= 0) {
                        float wcx = BossSelectorRenderer.getWheelCx(viewW);
                        float wcy = BossSelectorRenderer.getWheelCy(viewH);
                        float wr  = BossSelectorRenderer.getWheelR(viewH);
                        float ex = e.getX(pIdx), ey = e.getY(pIdx);
                        if (Math.hypot(ex - wcx, ey - wcy) > wr * 0.22f) {
                            float ang = (float) Math.toDegrees(Math.atan2(ey - wcy, ex - wcx));
                            float dAng = ang - bossWheelLastTouchAngle;
                            while (dAng > 180f) dAng -= 360f;
                            while (dAng < -180f) dAng += 360f;
                            if (Math.abs(dAng) > 5f) {
                                bossWheelDragPid = pressedBtnPid;
                                pressedBtnId = -1;
                                pressedBtnPid = -1;
                            }
                        }
                    }
                }
                if (bossWheelDragPid >= 0 && screen == SCR_BOSS_SELECT) {
                    int wIdx = e.findPointerIndex(bossWheelDragPid);
                    if (wIdx >= 0) {
                        float wcx = BossSelectorRenderer.getWheelCx(viewW);
                        float wcy = BossSelectorRenderer.getWheelCy(viewH);
                        float wr  = BossSelectorRenderer.getWheelR(viewH);
                        float ex = e.getX(wIdx), ey = e.getY(wIdx);
                        if (Math.hypot(ex - wcx, ey - wcy) > wr * 0.22f) {
                            float ang = (float) Math.toDegrees(Math.atan2(ey - wcy, ex - wcx));
                            float delta = ang - bossWheelLastTouchAngle;
                            while (delta > 180f) delta -= 360f;
                            while (delta < -180f) delta += 360f;
                            bossWheelAngle += delta;
                            bossWheelTarget = bossWheelAngle;
                            bossWheelLastTouchAngle = ang;
                            int det = Math.round(bossWheelAngle / 60f);
                            if (det != bossWheelLastDetent) {
                                bossWheelLastDetent = det;
                                bgm.playWheelTickTing();
                                int idxSlot = ((-det) % BossSelectorRenderer.NUM_SLOTS + BossSelectorRenderer.NUM_SLOTS) % BossSelectorRenderer.NUM_SLOTS;
                                bossSelectedIdx = idxSlot;
                            }
                        }
                    }
                    return true;
                }
                if (uiActive) return true;

                float maxR = Math.min(viewW, viewH) * 0.105f;
                int pc = e.getPointerCount();
                for (int p = 0; p < pc; p++) {
                    int id = e.getPointerId(p);
                    for (int s = 0; s < 4; s++) {
                        if (joyPid[s] == id) {
                            applyJoystickInput(s, e.getX(p), e.getY(p), maxR);
                        }
                    }
                }
                return true;
            }

            if (action == MotionEvent.ACTION_CANCEL) {
                if (bossWheelDragPid >= 0) {
                    bossWheelDragPid = -1;
                    int det = Math.round(bossWheelAngle / 60f);
                    bossWheelTarget = det * 60f;
                    bossSelectedIdx = ((-det) % BossSelectorRenderer.NUM_SLOTS + BossSelectorRenderer.NUM_SLOTS) % BossSelectorRenderer.NUM_SLOTS;
                }
                if (activeSliderIdx >= 0) {
                    settings.save();
                    activeSliderIdx = -1;
                    activeSliderPid = -1;
                }
                pressedBtnId = -1;
                pressedBtnPid = -1;
                pressedBtnId2 = -1;
                pressedBtnPid2 = -1;
                clearAllJoysticks();
                return true;
            }

            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
                if (bossWheelDragPid >= 0 && pid == bossWheelDragPid) {
                    bossWheelDragPid = -1;
                    int det = Math.round(bossWheelAngle / 60f);
                    bossWheelTarget = det * 60f;
                    bossSelectedIdx = ((-det) % BossSelectorRenderer.NUM_SLOTS + BossSelectorRenderer.NUM_SLOTS) % BossSelectorRenderer.NUM_SLOTS;
                    return true;
                }
                if (activeSliderIdx >= 0 && pid == activeSliderPid) {
                    settings.save();
                    activeSliderIdx = -1;
                    activeSliderPid = -1;
                    return true;
                }
                if (pressedBtnId >= 0 && pid == pressedBtnPid) {
                    int hit = findHitBtn(tx, ty);
                    int clicked = pressedBtnId;
                    pressedBtnId = -1;
                    pressedBtnPid = -1;
                    if (hit == clicked) {
                        handleBtnClick(clicked);
                    }
                    if (action == MotionEvent.ACTION_UP) clearAllJoysticks();
                    return true;
                }
                if (pressedBtnId2 >= 0 && pid == pressedBtnPid2) {
                    int hit = findHitBtn(tx, ty);
                    int clicked = pressedBtnId2;
                    pressedBtnId2 = -1;
                    pressedBtnPid2 = -1;
                    if (hit == clicked) {
                        handleBtnClick(clicked);
                    }
                    if (action == MotionEvent.ACTION_UP) clearAllJoysticks();
                    return true;
                }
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
    }

    private void applyJoystickInput(int s, float mx, float my, float maxR) {
        float dx = mx - joyBaseX[s], dy = my - joyBaseY[s];
        float dist = (float) Math.hypot(dx, dy);
        if (settings.dynamicJoystick && dist > maxR * 1.35f) {
            float pull = dist - maxR * 1.35f;
            joyBaseX[s] = Math.max(maxR + 12f, Math.min(viewW - maxR - 12f, joyBaseX[s] + (dx / dist) * pull));
            joyBaseY[s] = Math.max(viewH * 0.14f + maxR, Math.min(viewH - maxR - 12f, joyBaseY[s] + (dy / dist) * pull));
            dx = mx - joyBaseX[s];
            dy = my - joyBaseY[s];
            dist = (float) Math.hypot(dx, dy);
        }
        float clamped = Math.min(dist, maxR);
        float nx = (dist > 0.01f) ? (dx / dist) : 0f;
        float ny = (dist > 0.01f) ? (dy / dist) : 0f;
        joyKnobX[s] = joyBaseX[s] + nx * clamped;
        joyKnobY[s] = joyBaseY[s] + ny * clamped;
        float norm = clamped / Math.max(1f, maxR);
        if (norm < 0.12f) {
            world.fighters[s].inX = 0f;
            world.fighters[s].inY = 0f;
        } else {
            float scaled = (norm - 0.12f) / 0.88f;
            world.fighters[s].inX = nx * scaled;
            world.fighters[s].inY = ny * scaled;
        }
        world.fighters[s].inActive = true;
    }

    private void updateSliderFromTouch(int sliderIdx, float touchX) {
        SettingsRenderer.getSliderTrackBounds(viewW, viewH, sliderTrackBounds);
        float l = sliderTrackBounds[0], r = sliderTrackBounds[1];
        float frac = (r > l) ? Math.max(0f, Math.min(1f, (touchX - l) / (r - l))) : 0.5f;
        if (sliderIdx == 0) {
            settings.damageMul = Math.round((0.5f + frac * 1.5f) * 10f) / 10f;
        } else if (sliderIdx == 1) {
            settings.jumpMul = Math.round((0.7f + frac * 0.9f) * 20f) / 20f;
        } else if (sliderIdx == 2) {
            settings.skillSpeedMul = Math.round((0.5f + frac * 1.5f) * 10f) / 10f;
        }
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
        synchronized (hitLock) {
            for (int i = hitCount - 1; i >= 0; i--) {
                if (x >= hitL[i] && x <= hitR[i] && y >= hitT[i] && y <= hitB[i]) return hitId[i];
            }
        }
        return -1;
    }

    private void resetNonBossAiLevels() {
        for (int i = 1; i < 4; i++) {
            if (world.fighters[i].aiLevel == Settings.AI_MAHORAGA) {
                world.fighters[i].aiLevel = 1;
            }
        }
    }

    private int totalPagesForPicker(int pType, int catTab) {
        int total = PickerDrawerRenderer.fillFilteredIndices(pType, catTab, tmpFilterBuf);
        return Math.max(1, (total + 11) / 12);
    }

    private void handleBtnClick(int id) {
        sfx.play(SoundSynth.SFX_CLICK, 0.8f);
        if (id == PickerDrawerRenderer.ID_CLOSE_PICKER) {
            if (modalType != PickerDrawerRenderer.PICK_NONE) modalType = PickerDrawerRenderer.PICK_NONE;
            else sidePickerType[0] = PickerDrawerRenderer.PICK_NONE;
            return;
        }
        if (sidePickerType[1] != PickerDrawerRenderer.PICK_NONE && id == PickerDrawerRenderer.ID_CLOSE_PICKER_R) {
            sidePickerType[1] = PickerDrawerRenderer.PICK_NONE; return;
        }
        if (sidePickerType[0] != PickerDrawerRenderer.PICK_NONE && id == PickerDrawerRenderer.ID_PICKER_PREV) {
            int tp = totalPagesForPicker(sidePickerType[0], sideCatTab[0]);
            sidePickerPage[0] = (sidePickerPage[0] - 1 + tp) % tp;
            return;
        }
        if (sidePickerType[0] != PickerDrawerRenderer.PICK_NONE && id == PickerDrawerRenderer.ID_PICKER_PAGE) {
            int tp = totalPagesForPicker(sidePickerType[0], sideCatTab[0]);
            sidePickerPage[0] = (sidePickerPage[0] + 1) % tp;
            return;
        }
        if (sidePickerType[1] != PickerDrawerRenderer.PICK_NONE && id == PickerDrawerRenderer.ID_PICKER_PREV_R) {
            int tp = totalPagesForPicker(sidePickerType[1], sideCatTab[1]);
            sidePickerPage[1] = (sidePickerPage[1] - 1 + tp) % tp;
            return;
        }
        if (sidePickerType[1] != PickerDrawerRenderer.PICK_NONE && id == PickerDrawerRenderer.ID_PICKER_PAGE_R) {
            int tp = totalPagesForPicker(sidePickerType[1], sideCatTab[1]);
            sidePickerPage[1] = (sidePickerPage[1] + 1) % tp;
            return;
        }
        if (id >= PickerDrawerRenderer.ID_TAB_L_BASE && id < PickerDrawerRenderer.ID_TAB_L_BASE + 4) {
            sideCatTab[0] = id - PickerDrawerRenderer.ID_TAB_L_BASE;
            sidePickerPage[0] = 0;
            return;
        }
        if (id >= PickerDrawerRenderer.ID_TAB_R_BASE && id < PickerDrawerRenderer.ID_TAB_R_BASE + 4) {
            sideCatTab[1] = id - PickerDrawerRenderer.ID_TAB_R_BASE;
            sidePickerPage[1] = 0;
            return;
        }
        if (id == MainMenuRenderer.ID_OPEN_MINIGAMES) { modalType = PickerDrawerRenderer.PICK_MINIGAME; return; }
        if (id == MainMenuRenderer.ID_OPEN_BATTLEMODE) { modalType = PickerDrawerRenderer.PICK_BATTLEMODE; return; }
        if (id == PickerDrawerRenderer.ID_MODE_SOCCER) {
            modalType = PickerDrawerRenderer.PICK_NONE;
            selectedMode = GameWorld.MODE_SOCCER;
            world.activePlayerCount = 2;
            world.team2v2 = false;
            resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT);
            return;
        }
        if (id == PickerDrawerRenderer.ID_MODE_DOUBLE) {
            modalType = PickerDrawerRenderer.PICK_NONE;
            selectedMode = GameWorld.MODE_DOUBLE_TROUBLE;
            world.activePlayerCount = 4;
            world.team2v2 = true;
            world.fighters[0].isCpu = false;
            world.fighters[1].isCpu = true;
            world.fighters[2].isCpu = true;
            world.fighters[3].isCpu = true;
            resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT);
            return;
        }

        if (id >= PickerDrawerRenderer.ID_GRID_BASE_R) {
            int idx = id - PickerDrawerRenderer.ID_GRID_BASE_R;
            int pType = sidePickerType[1];
            Fighter f = world.fighters[sidePickerSlot[1]];
            if (pType == PickerDrawerRenderer.PICK_WEAPON && idx < WeaponDef.PLAYER_WEAPON_COUNT) {
                f.weaponId = idx;
            } else if (pType == PickerDrawerRenderer.PICK_SKIN && idx < CharacterDef.ALL.length) {
                f.charId = idx; f.headId = idx; f.bodyId = idx; f.capeId = idx;
            } else if (pType == PickerDrawerRenderer.PICK_COLOR && idx < UiTheme.STICK_COLORS.length) {
                f.color = UiTheme.STICK_COLORS[idx];
            }
            sidePickerType[1] = PickerDrawerRenderer.PICK_NONE;
            return;
        }

        if (id >= PickerDrawerRenderer.ID_GRID_BASE) {
            int idx = id - PickerDrawerRenderer.ID_GRID_BASE;
            if (modalType == PickerDrawerRenderer.PICK_BATTLEMODE && idx < Settings.BATTLE_MODE_NAMES.length) {
                settings.battleMode = idx; settings.save();
                modalType = PickerDrawerRenderer.PICK_NONE;
                return;
            }
            int pType = sidePickerType[0];
            Fighter f = world.fighters[sidePickerSlot[0]];
            if (pType == PickerDrawerRenderer.PICK_WEAPON && idx < WeaponDef.PLAYER_WEAPON_COUNT) {
                f.weaponId = idx;
            } else if (pType == PickerDrawerRenderer.PICK_SKIN && idx < CharacterDef.ALL.length) {
                f.charId = idx; f.headId = idx; f.bodyId = idx; f.capeId = idx;
            } else if (pType == PickerDrawerRenderer.PICK_COLOR && idx < UiTheme.STICK_COLORS.length) {
                f.color = UiTheme.STICK_COLORS[idx];
            }
            sidePickerType[0] = PickerDrawerRenderer.PICK_NONE;
            return;
        }

        if (id == MainMenuRenderer.ID_MODE_1P) {
            selectedMode = GameWorld.MODE_1P; world.activePlayerCount = 2; world.team2v2 = false;
            world.fighters[1].isCpu = true; resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT); return;
        }
        if (id == MainMenuRenderer.ID_MODE_2P) {
            selectedMode = GameWorld.MODE_2P; world.activePlayerCount = 2; world.team2v2 = false;
            world.fighters[1].isCpu = false; resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT); return;
        }
        if (id == MainMenuRenderer.ID_MODE_3P) {
            selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 3; world.team2v2 = false;
            leftTabSlot = 0; rightTabSlot = 1; resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT); return;
        }
        if (id == MainMenuRenderer.ID_MODE_4P) {
            selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 4; world.team2v2 = false;
            leftTabSlot = 0; rightTabSlot = 1; resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT); return;
        }
        if (id == MainMenuRenderer.ID_MODE_BOSS) {
            bgm.playBossBtnTing();
            bossSelectedIdx = 0;
            bossWheelAngle = 0f;
            bossWheelTarget = 0f;
            bossWheelLastDetent = 0;
            switchScreen(SCR_BOSS_SELECT); return;
        }
        if (id == BossSelectorRenderer.ID_BOSS_BACK) {
            if (screen == SCR_BOSS_PREP) switchScreen(SCR_BOSS_SELECT);
            else switchScreen(SCR_MENU);
            return;
        }
        if (id == BossSelectorRenderer.ID_BOSS_NEXT) {
            bossSelectedIdx = (bossSelectedIdx + 1) % BossSelectorRenderer.NUM_SLOTS;
            bossWheelTarget -= 60f;
            bgm.playWheelTickTing();
            return;
        }
        if (id == BossSelectorRenderer.ID_BOSS_PREV) {
            bossSelectedIdx = (bossSelectedIdx - 1 + BossSelectorRenderer.NUM_SLOTS) % BossSelectorRenderer.NUM_SLOTS;
            bossWheelTarget += 60f;
            bgm.playWheelTickTing();
            return;
        }
        if (id >= BossSelectorRenderer.ID_BOSS_SLOT_0 && id < BossSelectorRenderer.ID_BOSS_SLOT_0 + BossSelectorRenderer.NUM_SLOTS) {
            int slotIdx = id - BossSelectorRenderer.ID_BOSS_SLOT_0;
            if (slotIdx != bossSelectedIdx) {
                int diffSlots = (slotIdx - bossSelectedIdx + BossSelectorRenderer.NUM_SLOTS) % BossSelectorRenderer.NUM_SLOTS;
                if (diffSlots > BossSelectorRenderer.NUM_SLOTS / 2) diffSlots -= BossSelectorRenderer.NUM_SLOTS;
                bossSelectedIdx = slotIdx;
                bossWheelTarget -= diffSlots * 60f;
                bgm.playWheelTickTing();
            }
            return;
        }
        if (id == BossSelectorRenderer.ID_BOSS_ENTER) {
            if (bossSelectedIdx == 0) {
                bgm.playBossBtnTing();
                selectedMode = GameWorld.MODE_BOSS_FIGHT;
                world.activePlayerCount = 2;
                world.team2v2 = false;
                world.fighters[0].isCpu = false;
                world.fighters[1].isCpu = true;
                world.fighters[1].aiLevel = Settings.AI_MAHORAGA;
                switchScreen(SCR_BOSS_PREP);
            }
            return;
        }
        if (id == BossSelectorRenderer.ID_BOSS_FIGHT) {
            bgm.playBossBtnTing();
            clearAllJoysticks();
            paused = false;
            physicsAcc = 0f;
            selectedMode = GameWorld.MODE_BOSS_FIGHT;
            world.activePlayerCount = 2;
            world.team2v2 = false;
            world.fighters[0].isCpu = false;
            world.fighters[1].isCpu = true;
            world.fighters[1].aiLevel = Settings.AI_MAHORAGA;
            world.startMatch(GameWorld.MODE_BOSS_FIGHT);
            syncHudLagHp();
            switchScreen(SCR_PLAY);
            return;
        }
        if (id == MainMenuRenderer.ID_MODE_SURVIVAL) {
            selectedMode = GameWorld.MODE_SURVIVAL; world.activePlayerCount = 1; world.team2v2 = false;
            world.fighters[1].isCpu = true; resetNonBossAiLevels();
            switchScreen(SCR_LOADOUT); return;
        }

        if (id == LoadoutRenderer.ID_TAB_S1) { leftTabSlot = 0; return; }
        if (id == LoadoutRenderer.ID_TAB_S2) { leftTabSlot = 2; return; }
        if (id == LoadoutRenderer.ID_TAB_S3) { rightTabSlot = 1; return; }
        if (id == LoadoutRenderer.ID_TAB_S4) { rightTabSlot = 3; return; }
        if (id == LoadoutRenderer.ID_TEAM_YES) { world.team2v2 = true; return; }
        if (id == LoadoutRenderer.ID_TEAM_FFA) { world.team2v2 = false; return; }

        if (id == MainMenuRenderer.ID_SETTINGS) { prevScreen = screen; switchScreen(SCR_SETTINGS); return; }
        if (id == SettingsRenderer.ID_DEFAULT_SETTINGS) { settings.resetDefaults(); sfx.setEnabled(settings.sfxEnabled); bgm.setEnabled(settings.sfxEnabled); return; }
        if (id == LoadoutRenderer.ID_BACK) {
            if (screen == SCR_SETTINGS) switchScreen(prevScreen);
            else { paused = false; switchScreen(SCR_MENU); }
            return;
        }
        if (id == GameplayHudRenderer.ID_LOADOUT) { paused = false; switchScreen(world.gameMode == GameWorld.MODE_BOSS_FIGHT ? SCR_BOSS_PREP : SCR_LOADOUT); return; }
        if (id == LoadoutRenderer.ID_MAP_PREV) { world.arenaId = (world.arenaId - 1 + ArenaDef.NAMES.length) % ArenaDef.NAMES.length; return; }
        if (id == LoadoutRenderer.ID_MAP_NEXT) { world.arenaId = (world.arenaId + 1) % ArenaDef.NAMES.length; return; }
        if (id == LoadoutRenderer.ID_PLAY) {
            clearAllJoysticks();
            paused = false;
            physicsAcc = 0f;
            world.startMatch(selectedMode);
            syncHudLagHp();
            switchScreen(SCR_PLAY);
            return;
        }
        if (id == GameplayHudRenderer.ID_PAUSE) {
            paused = !paused;
            if (paused) clearAllJoysticks();
            return;
        }
        if (id == GameplayHudRenderer.ID_RESUME) {
            clearAllJoysticks();
            paused = false;
            return;
        }
        if (id == GameplayHudRenderer.ID_REMATCH) {
            clearAllJoysticks();
            paused = false;
            physicsAcc = 0f;
            world.rematch();
            syncHudLagHp();
            return;
        }
        if (id >= GameplayHudRenderer.ID_UPG_BASE && id < GameplayHudRenderer.ID_UPG_BASE + 3) {
            if (world.waitingUpgrade && world.upgradeLockTimer <= 0f) {
                world.applySurvivalUpgrade(id - GameplayHudRenderer.ID_UPG_BASE);
                syncHudLagHp();
            }
            return;
        }

        if (id >= SettingsRenderer.ID_SET_TOGGLE && id < SettingsRenderer.ID_SET_TOGGLE + 12) {
            switch (id - SettingsRenderer.ID_SET_TOGGLE) {
                case 0: settings.energyShield = !settings.energyShield; break;
                case 1: settings.instantKo = !settings.instantKo; break;
                case 2: settings.charPassives = !settings.charPassives; break;
                case 3: settings.showHealthNum = !settings.showHealthNum; break;
                case 4: settings.oneHitKo = !settings.oneHitKo; break;
                case 5: settings.sfxEnabled = !settings.sfxEnabled; sfx.setEnabled(settings.sfxEnabled); bgm.setEnabled(settings.sfxEnabled); break;
                case 6: settings.gravityMode = (settings.gravityMode + 1) % 3; break;
                case 7: settings.bigHead = !settings.bigHead; break;
                case 8: settings.soccerWeapons = !settings.soccerWeapons; break;
                case 9: settings.dynamicJoystick = !settings.dynamicJoystick; break;
                case 10: settings.dynamicCamera = !settings.dynamicCamera; break;
            }
            settings.save();
            return;
        }

        if (id >= LoadoutRenderer.ID_P_BASE) {
            int slot = (id - LoadoutRenderer.ID_P_BASE) / 20;
            int act = (id - LoadoutRenderer.ID_P_BASE) % 20;
            if (slot < 0 || slot >= 4) return;
            Fighter f = world.fighters[slot];
            int side = (slot % 2 == 0) ? 0 : 1;
            switch (act) {
                case LoadoutRenderer.ACT_WEAPON:
                    sidePickerSlot[side] = slot; sidePickerType[side] = PickerDrawerRenderer.PICK_WEAPON; sidePickerPage[side] = 0; sideCatTab[side] = 0;
                    break;
                case LoadoutRenderer.ACT_SKIN:
                    sidePickerSlot[side] = slot; sidePickerType[side] = PickerDrawerRenderer.PICK_SKIN; sidePickerPage[side] = 0; sideCatTab[side] = 0;
                    break;
                case LoadoutRenderer.ACT_COLOR:
                    sidePickerSlot[side] = slot; sidePickerType[side] = PickerDrawerRenderer.PICK_COLOR; sidePickerPage[side] = 0; sideCatTab[side] = 0;
                    break;
                case LoadoutRenderer.ACT_MIX:
                    f.headId = (f.headId + 1) % CharacterDef.ALL.length;
                    f.capeId = (f.capeId + 3) % CharacterDef.ALL.length;
                    break;
                case LoadoutRenderer.ACT_RANDOM:
                    f.charId = world.randInt(CharacterDef.ALL.length);
                    f.headId = f.charId; f.bodyId = f.charId; f.capeId = f.charId;
                    f.weaponId = world.randInt(WeaponDef.PLAYER_WEAPON_COUNT);
                    break;
                case LoadoutRenderer.ACT_ROLE:
                    if (slot == 0) {
                        sidePickerSlot[0] = slot; sidePickerType[0] = PickerDrawerRenderer.PICK_COLOR; sidePickerPage[0] = 0; sideCatTab[0] = 0;
                    } else if (selectedMode == GameWorld.MODE_1P) {
                        f.aiLevel = (f.aiLevel + 1) % Settings.AI_VERSUS_COUNT;
                    } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
                        f.isCpu = !f.isCpu;
                        world.activePlayerCount = f.isCpu ? 1 : 2;
                    } else {
                        if (slot >= world.activePlayerCount) { world.activePlayerCount = slot + 1; f.isCpu = false; }
                        else if (!f.isCpu) { f.isCpu = true; f.aiLevel = 1; }
                        else if (f.aiLevel < Settings.AI_VERSUS_COUNT - 1) { f.aiLevel++; }
                        else if (slot >= 2) { world.activePlayerCount = slot; }
                        else { f.isCpu = false; }
                    }
                    break;
            }
        }
    }
}
