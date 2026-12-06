package id.rn11.supremeduelist.audio;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.SparseBooleanArray;

/**
 * Lightweight zero-crash BGM + Boss SFX manager for Overdrive Duelist.
 * Plays 3 seamless-loop OGG tracks (Main Menu, Dark Boss Lobby/Prep, Mahoraga Boss Fight)
 * and 3 preloaded tactile 'ting!' WAV SFX via SoundPool.
 */
public final class BgmManager {
    public static final int BGM_NONE          = -1;
    public static final int BGM_MAIN_MENU     = 0;
    public static final int BGM_BOSS_LOBBY    = 1;
    public static final int BGM_BOSS_MAHORAGA = 2;

    private static final String[] BGM_PATHS = {
        "overdrive/audio/bgm_main_menu.ogg",
        "overdrive/audio/bgm_boss_lobby.ogg",
        "overdrive/audio/bgm_boss_mahoraga.ogg"
    };

    private static final float[] BGM_VOLS = { 0.62f, 0.72f, 0.76f };

    private final Context appCtx;
    private final AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private MediaPlayer mp;
    private int playGen = 0;
    private boolean mpPrepared = false;
    private int currentTrack = BGM_NONE;
    private volatile boolean enabled = true;
    private boolean pausedByLifecycle = false;
    private boolean pausedByFocus = false;
    private float focusDuck = 1.0f;

    private SoundPool pool;
    private final SparseBooleanArray loadedSfx = new SparseBooleanArray();
    private int sfxBossBtn = 0;
    private int sfxWheelTick = 0;
    private int sfxPhaseGong = 0;

    private final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        synchronized (BgmManager.this) {
            if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                pausedByFocus = true;
                pausePlayer();
            } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                focusDuck = 0.25f;
                applyCurrentVolume();
            } else if (change == AudioManager.AUDIOFOCUS_GAIN) {
                pausedByFocus = false;
                focusDuck = 1.0f;
                applyCurrentVolume();
                if (enabled && !pausedByLifecycle && mp != null && mpPrepared) {
                    try { if (!mp.isPlaying()) mp.start(); } catch (Throwable ignored) {}
                }
            }
        }
    };

    public BgmManager(Context ctx) {
        this.appCtx = ctx.getApplicationContext();
        this.audioManager = (AudioManager) appCtx.getSystemService(Context.AUDIO_SERVICE);
        initSoundPool();
    }

    private void initSoundPool() {
        try {
            AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
            pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(aa).build();
            pool.setOnLoadCompleteListener((sp, sampleId, status) -> {
                synchronized (BgmManager.this) {
                    if (status == 0) loadedSfx.put(sampleId, true);
                }
            });
            sfxBossBtn   = loadSfx("overdrive/audio/sfx_boss_btn_ting.wav");
            sfxWheelTick = loadSfx("overdrive/audio/sfx_wheel_tick_ting.wav");
            sfxPhaseGong = loadSfx("overdrive/audio/sfx_phase_gong_ting.wav");
        } catch (Throwable ignored) {}
    }

    private int loadSfx(String assetPath) {
        if (pool == null) return 0;
        AssetFileDescriptor afd = null;
        try {
            afd = appCtx.getAssets().openFd(assetPath);
            return pool.load(afd, 1);
        } catch (Throwable ignored) {
            return 0;
        } finally {
            if (afd != null) try { afd.close(); } catch (Throwable ignored) {}
        }
    }

    private void requestFocus() {
        if (audioManager == null) return;
        try {
            if (focusRequest == null) {
                AudioAttributes aa = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();
                focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(aa)
                    .setOnAudioFocusChangeListener(focusListener)
                    .build();
            }
            audioManager.requestAudioFocus(focusRequest);
        } catch (Throwable ignored) {}
    }

    private void abandonFocus() {
        if (audioManager == null || focusRequest == null) return;
        try { audioManager.abandonAudioFocusRequest(focusRequest); } catch (Throwable ignored) {}
    }

    private void applyCurrentVolume() {
        if (mp != null && currentTrack >= 0 && currentTrack < BGM_VOLS.length) {
            float v = BGM_VOLS[currentTrack] * focusDuck;
            try { mp.setVolume(v, v); } catch (Throwable ignored) {}
        }
    }

    public synchronized void setEnabled(boolean en) {
        this.enabled = en;
        if (!en) {
            pausePlayer();
        } else if (!pausedByLifecycle && !pausedByFocus && currentTrack != BGM_NONE) {
            if (mp == null) {
                int t = currentTrack;
                currentTrack = BGM_NONE;
                playTrack(t);
            } else if (mpPrepared) {
                try { if (!mp.isPlaying()) mp.start(); } catch (Throwable ignored) {}
            }
        }
    }

    public synchronized void playTrack(int track) {
        if (track == currentTrack) {
            if (enabled && !pausedByLifecycle && !pausedByFocus && mp != null && mpPrepared) {
                try { if (!mp.isPlaying()) mp.start(); } catch (Throwable ignored) {}
            }
            return;
        }
        stopPlayer();
        currentTrack = track;
        if (track < 0 || track >= BGM_PATHS.length || !enabled) return;

        requestFocus();
        final int gen = ++playGen;
        AssetFileDescriptor afd = null;
        MediaPlayer player = null;
        try {
            afd = appCtx.getAssets().openFd(BGM_PATHS[track]);
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            player.setLooping(true);
            float vol = BGM_VOLS[track] * focusDuck;
            player.setVolume(vol, vol);
            final MediaPlayer boundPlayer = player;
            player.setOnPreparedListener(m -> {
                synchronized (BgmManager.this) {
                    if (gen != playGen || mp != boundPlayer) {
                        try { m.release(); } catch (Throwable ignored) {}
                        return;
                    }
                    mpPrepared = true;
                    applyCurrentVolume();
                    if (!pausedByLifecycle && !pausedByFocus && enabled) {
                        try { m.start(); } catch (Throwable ignored) {}
                    }
                }
            });
            player.setOnErrorListener((m, what, extra) -> {
                synchronized (BgmManager.this) {
                    if (mp == boundPlayer) stopPlayer();
                    else try { m.release(); } catch (Throwable ignored) {}
                }
                return true;
            });
            mp = player;
            mpPrepared = false;
            player.prepareAsync();
        } catch (Throwable ignored) {
            if (player != null && player != mp) {
                try { player.release(); } catch (Throwable ignored2) {}
            }
            stopPlayer();
        } finally {
            if (afd != null) try { afd.close(); } catch (Throwable ignored) {}
        }
    }

    public synchronized void playBossBtnTing() {
        if (!enabled || pool == null || sfxBossBtn == 0 || !loadedSfx.get(sfxBossBtn, false)) return;
        try { pool.play(sfxBossBtn, 0.95f, 0.95f, 2, 0, 1.0f); } catch (Throwable ignored) {}
    }

    public synchronized void playWheelTickTing() {
        if (!enabled || pool == null || sfxWheelTick == 0 || !loadedSfx.get(sfxWheelTick, false)) return;
        try {
            float pitch = 0.97f + (float) (Math.random() * 0.06);
            pool.play(sfxWheelTick, 0.85f, 0.85f, 1, 0, pitch);
        } catch (Throwable ignored) {}
    }

    public synchronized void playPhaseGongTing() {
        if (!enabled || pool == null || sfxPhaseGong == 0 || !loadedSfx.get(sfxPhaseGong, false)) return;
        try { pool.play(sfxPhaseGong, 1.0f, 1.0f, 3, 0, 1.0f); } catch (Throwable ignored) {}
    }

    public synchronized void onPause() {
        pausedByLifecycle = true;
        pausePlayer();
        if (pool != null) try { pool.autoPause(); } catch (Throwable ignored) {}
        abandonFocus();
    }

    public synchronized void onResume() {
        pausedByLifecycle = false;
        pausedByFocus = false;
        focusDuck = 1.0f;
        if (pool != null) try { pool.autoResume(); } catch (Throwable ignored) {}
        if (enabled && currentTrack != BGM_NONE) {
            requestFocus();
            if (mp != null && mpPrepared) {
                applyCurrentVolume();
                try { if (!mp.isPlaying()) mp.start(); } catch (Throwable ignored) {}
            } else if (mp == null) {
                int t = currentTrack;
                currentTrack = BGM_NONE;
                playTrack(t);
            }
        }
    }

    private void pausePlayer() {
        if (mp != null && mpPrepared) {
            try { if (mp.isPlaying()) mp.pause(); } catch (Throwable ignored) {}
        }
    }

    private void stopPlayer() {
        playGen++;
        mpPrepared = false;
        if (mp != null) {
            try { mp.stop(); } catch (Throwable ignored) {}
            try { mp.release(); } catch (Throwable ignored) {}
            mp = null;
        }
    }

    public synchronized void release() {
        stopPlayer();
        currentTrack = BGM_NONE;
        abandonFocus();
        if (pool != null) {
            try { pool.release(); } catch (Throwable ignored) {}
            pool = null;
        }
        loadedSfx.clear();
    }
}