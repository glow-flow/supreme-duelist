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
import id.rn11.supremeduelist.content.SpriteBank;
import id.rn11.supremeduelist.content.WeaponDef;
import id.rn11.supremeduelist.core.Settings;
import id.rn11.supremeduelist.game.Fighter;
import id.rn11.supremeduelist.game.GameWorld;
import id.rn11.supremeduelist.game.MahoragaBrain;

/**
 * Modular 90fps Hardware-Accelerated SurfaceView Orchestrator.
 * Delegates rendering to MainMenuRenderer, LoadoutRenderer, PickerDrawerRenderer,
 * SettingsRenderer, and GameplayHudRenderer with zero per-frame allocations.
 */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    public static final int SCR_SPLASH   = -1;
    public static final int SCR_MENU     = 0;
    public static final int SCR_LOADOUT  = 1;
    public static final int SCR_PLAY     = 2;
    public static final int SCR_SETTINGS = 3;

    private static final float FIXED_DT = 1f / 120f;
    private static final float SPLASH_DURATION = 0.85f;

    private final Settings settings;
    private final SoundSynth sfx;
    private final GameWorld world;
    private final UiAssets assets = new UiAssets();

    private volatile boolean running = false;
    private Thread renderThread;
    private int viewW = 2400, viewH = 1080;

    private int screen = SCR_SPLASH;
    private int prevScreen = SCR_MENU;
    private boolean paused = false;
    private int selectedMode = GameWorld.MODE_1P;
    private float animTime = 0f;
    private float splashTimer = 0f;
    private float transitionAlpha = 0f;

    // 3P/4P active tab per side (left: 0 or 2, right: 1 or 3)
    private int leftTabSlot = 0;
    private int rightTabSlot = 1;

    // Animated Side-Drawer / Modal Picker State
    private int pickerType = PickerDrawerRenderer.PICK_NONE;
    private int renderedPickerType = PickerDrawerRenderer.PICK_NONE;
    private int pickerSlot = 0;
    private boolean pickerOnLeft = true;
    private int pickerPage = 0;
    private float drawerAnim = 0f;

    // Tactile press & continuous slider drag state
    private int pressedBtnId = -1;
    private int activeSliderIdx = -1;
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

    // Hit-box registry per frame (zero allocation)
    private static final int MAX_BTNS = 96;
    private final float[] bL = new float[MAX_BTNS];
    private final float[] bT = new float[MAX_BTNS];
    private final float[] bR = new float[MAX_BTNS];
    private final float[] bB = new float[MAX_BTNS];
    private final int[] bId = new int[MAX_BTNS];
    private int btnCount = 0;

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
        this.world = new GameWorld(settings, sfx);
        world.fighters[0].color = UiTheme.STICK_COLORS[0];
        world.fighters[1].color = UiTheme.STICK_COLORS[1];
        world.fighters[2].color = UiTheme.STICK_COLORS[2];
        world.fighters[3].color = UiTheme.STICK_COLORS[3];
        getHolder().addCallback(this);
        setFocusable(true);
    }

    public boolean onBackPressed() {
        if (screen == SCR_SPLASH) { switchScreen(SCR_MENU); return true; }
        if (pickerType != PickerDrawerRenderer.PICK_NONE) { pickerType = PickerDrawerRenderer.PICK_NONE; return true; }
        if (screen == SCR_SETTINGS) { switchScreen(prevScreen); return true; }
        if (screen == SCR_PLAY) {
            if (paused || world.roundOver) { paused = false; switchScreen(SCR_MENU); }
            else paused = true;
            return true;
        }
        if (screen == SCR_LOADOUT) { switchScreen(SCR_MENU); return true; }
        return false;
    }

    public void onResumeActivity() { sfx.start(); }

    public void onPauseActivity() {
        if (screen == SCR_PLAY && !world.roundOver) paused = true;
        sfx.stop();
    }

    private void switchScreen(int next) {
        screen = next;
        transitionAlpha = 0.85f;
        pressedBtnId = -1;
        activeSliderIdx = -1;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (!assets.isLoaded()) assets.load(getContext());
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
            animTime += frameDt;

            // Splash auto-advance
            if (screen == SCR_SPLASH) {
                splashTimer += frameDt;
                if (splashTimer >= SPLASH_DURATION) switchScreen(SCR_MENU);
            }

            // Smooth transition fade decay
            if (transitionAlpha > 0f) {
                transitionAlpha = Math.max(0f, transitionAlpha - frameDt * 4.8f);
            }

            // Smooth drawer slide animation
            if (pickerType != PickerDrawerRenderer.PICK_NONE) {
                renderedPickerType = pickerType;
                drawerAnim = Math.min(1f, drawerAnim + frameDt * 7.5f);
            } else if (drawerAnim > 0f) {
                drawerAnim = Math.max(0f, drawerAnim - frameDt * 8.5f);
                if (drawerAnim <= 0.001f) renderedPickerType = PickerDrawerRenderer.PICK_NONE;
            }

            // Physics step + HUD damage-lag HP smoothing
            if (screen == SCR_PLAY && !paused) {
                acc += frameDt;
                int steps = 0;
                while (acc >= FIXED_DT && steps < 4) {
                    world.step(FIXED_DT);
                    acc -= FIXED_DT;
                    steps++;
                }
                for (int i = 0; i < 4; i++) {
                    Fighter f = world.fighters[i];
                    float target = Math.max(0f, f.hp);
                    if (target >= hudLagHp[i]) hudLagHp[i] = target;
                    else hudLagHp[i] = Math.max(target, hudLagHp[i] - Math.max(22f, (hudLagHp[i] - target) * 4.5f) * frameDt);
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

    private void drawFrame(Canvas c) {
        btnCount = 0;
        if (screen == SCR_SPLASH) {
            MainMenuRenderer.drawSplash(c, paint, tmpPath, tmpRect, viewW, viewH,
                splashTimer / SPLASH_DURATION, assets.bgSplash);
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
        } else {
            world.render(c, paint, viewW, viewH);
            GameplayHudRenderer.drawGameplayOverlays(c, paint, tmpPath, tmpRect, viewW, viewH,
                animTime, world, settings, paused,
                joyPid, joyBaseX, joyBaseY, joyKnobX, joyKnobY, hudLagHp, btnSink, pressedBtnId);
        }

        if (drawerAnim > 0.001f && renderedPickerType != PickerDrawerRenderer.PICK_NONE) {
            btnCount = 0; // QA Fix: prevent click-through to underlying buttons
            PickerDrawerRenderer.drawPicker(c, paint, tmpPath, tmpRect, viewW, viewH,
                animTime, drawerAnim, renderedPickerType, pickerSlot, pickerOnLeft, pickerPage,
                world, settings, assets.thumbSoccer, assets.thumbDouble, btnSink, pressedBtnId);
        }

        if (transitionAlpha > 0.01f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0A1D38);
            paint.setAlpha((int) (transitionAlpha * 175f));
            c.drawRect(0f, 0f, viewW, viewH, paint);
            paint.setAlpha(255);
        }
    }

    // =========================================================================
    // MULTI-TOUCH INPUT HANDLER (Tactile Press + Continuous Sliders + 4P Joysticks)
    // =========================================================================
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int pid = e.getPointerId(idx);
        float tx = e.getX(idx), ty = e.getY(idx);

        if (screen == SCR_SPLASH) {
            if (action == MotionEvent.ACTION_DOWN) switchScreen(SCR_MENU);
            return true;
        }

        boolean uiActive = (pickerType != PickerDrawerRenderer.PICK_NONE)
            || (screen != SCR_PLAY) || paused || world.roundOver || world.waitingUpgrade;

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int hit = findHitBtn(tx, ty);
            if (hit >= 0) {
                pressedBtnId = hit;
                // Continuous slider drag start on Game Settings!
                if (screen == SCR_SETTINGS && hit >= SettingsRenderer.ID_SET_SLIDER && hit < SettingsRenderer.ID_SET_SLIDER + 3) {
                    activeSliderIdx = hit - SettingsRenderer.ID_SET_SLIDER;
                    updateSliderFromTouch(activeSliderIdx, tx);
                    return true;
                }
                return true;
            }
            if (pickerType != PickerDrawerRenderer.PICK_NONE) {
                pickerType = PickerDrawerRenderer.PICK_NONE;
                return true;
            }
            if (uiActive) return true;

            int slot = resolveTouchSlot(tx, ty);
            if (slot >= 0 && joyPid[slot] < 0) {
                joyPid[slot] = pid;
                if (settings.dynamicJoystick) {
                    joyBaseX[slot] = tx; joyBaseY[slot] = ty;
                    joyKnobX[slot] = tx; joyKnobY[slot] = ty;
                    world.fighters[slot].inActive = true;
                    world.fighters[slot].inX = 0f; world.fighters[slot].inY = 0f;
                } else {
                    joyBaseX[slot] = GameplayHudRenderer.getFixedJoyX(slot, viewW);
                    joyBaseY[slot] = GameplayHudRenderer.getFixedJoyY(slot, world.activePlayerCount, viewH);
                    applyJoystickInput(slot, tx, ty, Math.min(viewW, viewH) * 0.105f);
                }
            }
            return true;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            if (activeSliderIdx >= 0 && screen == SCR_SETTINGS) {
                updateSliderFromTouch(activeSliderIdx, tx);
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

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
            if (activeSliderIdx >= 0) {
                settings.save();
                activeSliderIdx = -1;
                pressedBtnId = -1;
                return true;
            }
            if (pressedBtnId >= 0) {
                int hit = findHitBtn(tx, ty);
                int clicked = pressedBtnId;
                pressedBtnId = -1;
                if (action != MotionEvent.ACTION_CANCEL && hit == clicked) {
                    handleBtnClick(clicked);
                }
                return true;
            }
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

    private void applyJoystickInput(int s, float mx, float my, float maxR) {
        float dx = mx - joyBaseX[s], dy = my - joyBaseY[s];
        float dist = (float) Math.hypot(dx, dy);
        if (settings.dynamicJoystick && dist > maxR * 1.35f) {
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
        for (int i = btnCount - 1; i >= 0; i--) {
            if (x >= bL[i] && x <= bR[i] && y >= bT[i] && y <= bB[i]) return bId[i];
        }
        return -1;
    }

    private void handleBtnClick(int id) {
        sfx.play(SoundSynth.SFX_CLICK, 0.8f);
        if (id == PickerDrawerRenderer.ID_CLOSE_PICKER) { pickerType = PickerDrawerRenderer.PICK_NONE; return; }
        if (id == PickerDrawerRenderer.ID_PICKER_PAGE) { pickerPage = (pickerPage + 1) % 2; return; }
        if (id == MainMenuRenderer.ID_OPEN_MINIGAMES) { pickerType = PickerDrawerRenderer.PICK_MINIGAME; return; }
        if (id == MainMenuRenderer.ID_OPEN_BATTLEMODE) { pickerType = PickerDrawerRenderer.PICK_BATTLEMODE; return; }
        if (id == PickerDrawerRenderer.ID_MODE_SOCCER) {
            pickerType = PickerDrawerRenderer.PICK_NONE;
            selectedMode = GameWorld.MODE_SOCCER; world.activePlayerCount = 2;
            switchScreen(SCR_LOADOUT); return;
        }
        if (id == PickerDrawerRenderer.ID_MODE_DOUBLE) {
            pickerType = PickerDrawerRenderer.PICK_NONE;
            selectedMode = GameWorld.MODE_DOUBLE_TROUBLE; world.activePlayerCount = 4; world.team2v2 = true;
            switchScreen(SCR_LOADOUT); return;
        }

        if (id >= PickerDrawerRenderer.ID_GRID_BASE) {
            int idx = id - PickerDrawerRenderer.ID_GRID_BASE;
            if (pickerType == PickerDrawerRenderer.PICK_BATTLEMODE && idx < Settings.BATTLE_MODE_NAMES.length) {
                settings.battleMode = idx; settings.save();
                pickerType = PickerDrawerRenderer.PICK_NONE;
                return;
            }
            Fighter f = world.fighters[pickerSlot];
            if (pickerType == PickerDrawerRenderer.PICK_WEAPON && idx < WeaponDef.ALL.length) {
                f.weaponId = idx;
            } else if (pickerType == PickerDrawerRenderer.PICK_SKIN && idx < CharacterDef.ALL.length) {
                f.charId = idx; f.headId = idx; f.bodyId = idx; f.capeId = idx;
            } else if (pickerType == PickerDrawerRenderer.PICK_COLOR && idx < UiTheme.STICK_COLORS.length) {
                f.color = UiTheme.STICK_COLORS[idx];
            }
            pickerType = PickerDrawerRenderer.PICK_NONE;
            return;
        }

        if (id == MainMenuRenderer.ID_MODE_1P) { selectedMode = GameWorld.MODE_1P; world.activePlayerCount = 2; world.fighters[1].isCpu = true; switchScreen(SCR_LOADOUT); return; }
        if (id == MainMenuRenderer.ID_MODE_2P) { selectedMode = GameWorld.MODE_2P; world.activePlayerCount = 2; world.fighters[1].isCpu = false; switchScreen(SCR_LOADOUT); return; }
        if (id == MainMenuRenderer.ID_MODE_3P) { selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 3; leftTabSlot = 0; rightTabSlot = 1; switchScreen(SCR_LOADOUT); return; }
        if (id == MainMenuRenderer.ID_MODE_4P) { selectedMode = GameWorld.MODE_4P; world.activePlayerCount = 4; leftTabSlot = 0; rightTabSlot = 1; switchScreen(SCR_LOADOUT); return; }
        if (id == MainMenuRenderer.ID_MODE_BOSS) { selectedMode = GameWorld.MODE_1P; world.activePlayerCount = 2; world.fighters[1].isCpu = true; world.fighters[1].aiLevel = Settings.AI_MAHORAGA; switchScreen(SCR_LOADOUT); return; }
        if (id == MainMenuRenderer.ID_MODE_SURVIVAL) { selectedMode = GameWorld.MODE_SURVIVAL; world.activePlayerCount = 1; world.fighters[1].isCpu = true; switchScreen(SCR_LOADOUT); return; }

        if (id == LoadoutRenderer.ID_TAB_S1) { leftTabSlot = 0; return; }
        if (id == LoadoutRenderer.ID_TAB_S2) { leftTabSlot = 2; return; }
        if (id == LoadoutRenderer.ID_TAB_S3) { rightTabSlot = 1; return; }
        if (id == LoadoutRenderer.ID_TAB_S4) { rightTabSlot = 3; return; }
        if (id == LoadoutRenderer.ID_TEAM_YES) { world.team2v2 = true; return; }
        if (id == LoadoutRenderer.ID_TEAM_FFA) { world.team2v2 = false; return; }

        if (id == MainMenuRenderer.ID_SETTINGS) { prevScreen = screen; switchScreen(SCR_SETTINGS); return; }
        if (id == SettingsRenderer.ID_DEFAULT_SETTINGS) { settings.resetDefaults(); sfx.setEnabled(settings.sfxEnabled); return; }
        if (id == LoadoutRenderer.ID_BACK) {
            if (screen == SCR_SETTINGS) switchScreen(prevScreen);
            else { paused = false; switchScreen(SCR_MENU); }
            return;
        }
        if (id == GameplayHudRenderer.ID_LOADOUT) { paused = false; switchScreen(SCR_LOADOUT); return; }
        if (id == LoadoutRenderer.ID_MAP_PREV) { world.arenaId = (world.arenaId - 1 + ArenaDef.NAMES.length) % ArenaDef.NAMES.length; return; }
        if (id == LoadoutRenderer.ID_MAP_NEXT) { world.arenaId = (world.arenaId + 1) % ArenaDef.NAMES.length; return; }
        if (id == LoadoutRenderer.ID_PLAY) {
            for (int i = 0; i < 4; i++) { joyPid[i] = -1; hudLagHp[i] = world.fighters[i].maxHp; }
            paused = false;
            world.startMatch(selectedMode);
            for (int i = 0; i < 4; i++) hudLagHp[i] = world.fighters[i].maxHp;
            switchScreen(SCR_PLAY);
            return;
        }
        if (id == GameplayHudRenderer.ID_PAUSE) { paused = !paused; return; }
        if (id == GameplayHudRenderer.ID_RESUME) { paused = false; return; }
        if (id == GameplayHudRenderer.ID_REMATCH) {
            for (int i = 0; i < 4; i++) joyPid[i] = -1;
            paused = false;
            world.resetRound();
            for (int i = 0; i < 4; i++) hudLagHp[i] = world.fighters[i].maxHp;
            return;
        }
        if (id >= GameplayHudRenderer.ID_UPG_BASE && id < GameplayHudRenderer.ID_UPG_BASE + 3) {
            world.applySurvivalUpgrade(id - GameplayHudRenderer.ID_UPG_BASE);
            return;
        }

        if (id >= SettingsRenderer.ID_SET_TOGGLE && id < SettingsRenderer.ID_SET_TOGGLE + 12) {
            switch (id - SettingsRenderer.ID_SET_TOGGLE) {
                case 0: settings.energyShield = !settings.energyShield; break;
                case 1: settings.instantKo = !settings.instantKo; break;
                case 2: settings.charPassives = !settings.charPassives; break;
                case 3: settings.showHealthNum = !settings.showHealthNum; break;
                case 4: settings.oneHitKo = !settings.oneHitKo; break;
                case 5: settings.sfxEnabled = !settings.sfxEnabled; sfx.setEnabled(settings.sfxEnabled); break;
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
            switch (act) {
                case LoadoutRenderer.ACT_WEAPON:
                    pickerSlot = slot; pickerType = PickerDrawerRenderer.PICK_WEAPON; pickerPage = 0;
                    pickerOnLeft = (slot % 2 == 0);
                    break;
                case LoadoutRenderer.ACT_SKIN:
                    pickerSlot = slot; pickerType = PickerDrawerRenderer.PICK_SKIN; pickerPage = 0;
                    pickerOnLeft = (slot % 2 == 0);
                    break;
                case LoadoutRenderer.ACT_COLOR:
                    pickerSlot = slot; pickerType = PickerDrawerRenderer.PICK_COLOR; pickerPage = 0;
                    pickerOnLeft = (slot % 2 == 0);
                    break;
                case LoadoutRenderer.ACT_MIX:
                    f.headId = (f.headId + 1) % CharacterDef.ALL.length;
                    f.capeId = (f.capeId + 3) % CharacterDef.ALL.length;
                    break;
                case LoadoutRenderer.ACT_RANDOM:
                    f.charId = world.randInt(CharacterDef.ALL.length);
                    f.headId = f.charId; f.bodyId = f.charId; f.capeId = f.charId;
                    f.weaponId = world.randInt(WeaponDef.ALL.length);
                    break;
                case LoadoutRenderer.ACT_ROLE:
                    if (slot == 0) {
                        pickerSlot = slot; pickerType = PickerDrawerRenderer.PICK_COLOR; pickerPage = 0;
                        pickerOnLeft = true;
                    } else if (selectedMode == GameWorld.MODE_1P) {
                        f.aiLevel = (f.aiLevel + 1) % Settings.AI_NAMES.length;
                    } else if (selectedMode == GameWorld.MODE_SURVIVAL) {
                        f.isCpu = !f.isCpu;
                        world.activePlayerCount = f.isCpu ? 1 : 2;
                    } else {
                        if (slot >= world.activePlayerCount) { world.activePlayerCount = slot + 1; f.isCpu = false; }
                        else if (!f.isCpu) { f.isCpu = true; f.aiLevel = 1; }
                        else if (f.aiLevel < Settings.AI_NAMES.length - 1) { f.aiLevel++; }
                        else if (slot >= 2) { world.activePlayerCount = slot; }
                        else { f.isCpu = false; }
                    }
                    break;
            }
        }
    }
}
