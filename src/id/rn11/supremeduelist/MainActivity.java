package id.rn11.supremeduelist;

import android.app.Activity;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.View;
import android.view.WindowManager;

import id.rn11.supremeduelist.ui.GameView;

public final class MainActivity extends Activity {
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        requestHighRefreshRate();

        gameView = new GameView(this);
        setContentView(gameView);
        gameView.requestApplyInsets();
        applyImmersiveMode();
    }

    @SuppressWarnings("deprecation")
    private void requestHighRefreshRate() {
        try {
            Display display = getWindowManager().getDefaultDisplay();
            if (display != null && Build.VERSION.SDK_INT >= 23) {
                Display.Mode[] modes = display.getSupportedModes();
                Display.Mode best = display.getMode();
                for (Display.Mode m : modes) {
                    if (m.getPhysicalWidth() == best.getPhysicalWidth()
                            && m.getPhysicalHeight() == best.getPhysicalHeight()
                            && m.getRefreshRate() > best.getRefreshRate()) {
                        best = m;
                    }
                }
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.preferredDisplayModeId = best.getModeId();
                lp.preferredRefreshRate = best.getRefreshRate();
                getWindow().setAttributes(lp);
            }
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings("deprecation")
    private void applyImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveMode();
        } else if (gameView != null) {
            gameView.onWindowFocusLost();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveMode();
        if (gameView != null) gameView.onResumeActivity();
    }

    @Override
    protected void onPause() {
        if (gameView != null) gameView.onPauseActivity();
        super.onPause();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW && gameView != null) {
            gameView.onTrimMemory();
        }
    }

    @Override
    protected void onDestroy() {
        if (gameView != null) gameView.onDestroyActivity();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (gameView == null || !gameView.onBackPressed()) {
            super.onBackPressed();
        }
    }
}
