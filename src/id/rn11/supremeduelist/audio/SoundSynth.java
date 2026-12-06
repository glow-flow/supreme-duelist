package id.rn11.supremeduelist.audio;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * Zero-asset procedural PCM synthesizer (22050 Hz mono, 8-voice real-time mixer).
 * Uses ~120 KB RAM and 0 KB APK assets. Never blocks the 90fps render thread.
 */
public final class SoundSynth {
    private static final int SAMPLE_RATE = 22050;
    private static final int MAX_VOICES = 8;

    public static final int SFX_SLASH = 0;
    public static final int SFX_CLASH = 1;
    public static final int SFX_HEAVY = 2;
    public static final int SFX_BEAM = 3;
    public static final int SFX_FREEZE = 4;
    public static final int SFX_BOUNCE = 5;
    public static final int SFX_SHIELD = 6;
    public static final int SFX_KO = 7;
    public static final int SFX_NOKIA = 8;
    public static final int SFX_CLICK = 9;
    public static final int SFX_GOAL = 10;
    public static final int SFX_MAHORAGA_WHEEL = 11;
    private static final int SFX_COUNT = 12;

    private final short[][] bank = new short[SFX_COUNT][];
    private final int[] vSfx = new int[MAX_VOICES];
    private final float[] vPos = new float[MAX_VOICES];
    private final float[] vRate = new float[MAX_VOICES];
    private final float[] vGain = new float[MAX_VOICES];
    private final boolean[] vActive = new boolean[MAX_VOICES];

    private volatile boolean enabled = true;
    private volatile boolean running = false;
    private Thread mixerThread;
    private volatile AudioTrack track;
    private int rngState = 0x51A7F3;
    private final long[] vStamp = new long[MAX_VOICES];
    private long voiceSeq = 0L;

    public SoundSynth() {
        generateBank();
    }

    public void setEnabled(boolean on) {
        this.enabled = on;
        if (!on) {
            synchronized (vActive) {
                for (int i = 0; i < MAX_VOICES; i++) vActive[i] = false;
            }
        }
    }

    private float nextRand() {
        rngState ^= (rngState << 13);
        rngState ^= (rngState >>> 17);
        rngState ^= (rngState << 5);
        return ((rngState & 0xFFFF) / 32768f) - 1f;
    }

    private void generateBank() {
        // 0: Slash (filtered noise sweep)
        bank[SFX_SLASH] = synth(0.11f, (t, d) -> {
            float env = (1f - t / d);
            float sweep = (float) Math.sin(2 * Math.PI * (900f - 650f * (t / d)) * t);
            return (nextRand() * 0.55f + sweep * 0.45f) * env * env * 0.7f;
        });
        // 1: Clash (metallic FM clang)
        bank[SFX_CLASH] = synth(0.18f, (t, d) -> {
            float env = (float) Math.exp(-t * 22f);
            float mod = (float) Math.sin(2 * Math.PI * 1420f * t) * 3.5f;
            float car = (float) Math.sin(2 * Math.PI * 1980f * t + mod);
            float hi = (float) Math.sin(2 * Math.PI * 3310f * t) * 0.4f;
            return (car * 0.65f + hi) * env * 0.75f;
        });
        // 2: Heavy Bass Boom
        bank[SFX_HEAVY] = synth(0.28f, (t, d) -> {
            float env = (float) Math.exp(-t * 11f);
            float freq = 140f * (float) Math.exp(-t * 7f) + 38f;
            float sub = (float) Math.sin(2 * Math.PI * freq * t);
            float punch = nextRand() * (float) Math.exp(-t * 35f) * 0.5f;
            return (sub * 0.85f + punch) * env * 0.9f;
        });
        // 3: Beam / Kamehameha surge
        bank[SFX_BEAM] = synth(0.35f, (t, d) -> {
            float env = (t < 0.04f) ? (t / 0.04f) : (1f - (t - 0.04f) / (d - 0.04f));
            float f = 220f + 520f * (t / d);
            float s1 = (float) Math.sin(2 * Math.PI * f * t);
            float s2 = (float) Math.sin(2 * Math.PI * (f * 1.5f) * t) * 0.4f;
            return (s1 + s2 + nextRand() * 0.25f) * env * 0.6f;
        });
        // 4: Freeze / Ice crystal
        bank[SFX_FREEZE] = synth(0.22f, (t, d) -> {
            float env = (float) Math.exp(-t * 14f);
            float a = (float) Math.sin(2 * Math.PI * 2400f * t);
            float b = (float) Math.sin(2 * Math.PI * 3150f * t);
            return (a * 0.5f + b * 0.5f) * env * 0.65f;
        });
        // 5: Bounce / Trampoline
        bank[SFX_BOUNCE] = synth(0.16f, (t, d) -> {
            float env = 1f - t / d;
            float f = 190f + 520f * (t / d);
            return (float) Math.sin(2 * Math.PI * f * t) * env * 0.7f;
        });
        // 6: Energy Shield hum/deflect
        bank[SFX_SHIELD] = synth(0.15f, (t, d) -> {
            float env = (float) Math.exp(-t * 16f);
            float f = 520f + 220f * (float) Math.sin(2 * Math.PI * 45f * t);
            return (float) Math.sin(2 * Math.PI * f * t) * env * 0.65f;
        });
        // 7: KO Gong
        bank[SFX_KO] = synth(0.55f, (t, d) -> {
            float env = (float) Math.exp(-t * 4.5f);
            float s1 = (float) Math.sin(2 * Math.PI * 110f * t);
            float s2 = (float) Math.sin(2 * Math.PI * 164f * t) * 0.6f;
            float s3 = (float) Math.sin(2 * Math.PI * 247f * t) * 0.35f;
            return (s1 + s2 + s3) * env * 0.7f;
        });
        // 8: Nokia 3310 retro monophonic beep
        bank[SFX_NOKIA] = synth(0.24f, (t, d) -> {
            float f = (t < 0.08f) ? 1318f : (t < 0.16f ? 1174f : 1760f);
            float sq = Math.sin(2 * Math.PI * f * t) >= 0 ? 1f : -1f;
            return sq * 0.45f * (1f - 0.3f * (t / d));
        });
        // 9: UI Click
        bank[SFX_CLICK] = synth(0.045f, (t, d) -> {
            float env = 1f - t / d;
            return (float) Math.sin(2 * Math.PI * 880f * t) * env * 0.45f;
        });
        // 10: Goal Fanfare
        bank[SFX_GOAL] = synth(0.42f, (t, d) -> {
            float f = (t < 0.12f) ? 523f : (t < 0.24f ? 659f : 784f);
            float env = 1f - 0.4f * (t / d);
            return ((float) Math.sin(2 * Math.PI * f * t) * 0.7f
                  + (float) Math.sin(2 * Math.PI * f * 2f * t) * 0.3f) * env * 0.65f;
        });
        // 11: Mahoraga Dharma Wheel — Sacred Bronze Bell "KLANG!"
        bank[SFX_MAHORAGA_WHEEL] = synth(0.68f, (t, d) -> {
            float envBody   = (float) Math.exp(-t * 3.8f);
            float envStrike = (float) Math.exp(-t * 42f);
            float fmMod = (float) Math.sin(2 * Math.PI * 1680f * t) * 4.2f * envStrike;
            float strike = (float) Math.sin(2 * Math.PI * 1190f * t + fmMod) * envStrike * 0.55f;
            float p1 = (float) Math.sin(2 * Math.PI * 440f * t) * 0.45f;
            float p2 = (float) Math.sin(2 * Math.PI * 528f * t) * 0.30f;
            float p3 = (float) Math.sin(2 * Math.PI * 1188f * t) * 0.22f * (float) Math.exp(-t * 6.5f);
            float p4 = (float) Math.sin(2 * Math.PI * 1760f * t) * 0.14f * (float) Math.exp(-t * 9.5f);
            return (strike + (p1 + p2 + p3 + p4) * envBody) * 0.85f;
        });
    }

    private interface WaveFn {
        float sample(float t, float dur);
    }

    private short[] synth(float dur, WaveFn fn) {
        int n = Math.max(1, (int) (SAMPLE_RATE * dur));
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            float v = fn.sample(i / (float) SAMPLE_RATE, dur);
            if (v > 1f) v = 1f;
            else if (v < -1f) v = -1f;
            out[i] = (short) (v * 30000f);
        }
        return out;
    }

    public void play(int sfxId) {
        play(sfxId, 1.0f);
    }

    public void play(int sfxId, float gain) {
        if (!enabled || sfxId < 0 || sfxId >= SFX_COUNT) return;
        synchronized (vActive) {
            float pitch = 0.93f + ((Math.abs(nextRand()) % 1f) * 0.14f);
            int slot = -1;
            long oldest = Long.MAX_VALUE;
            int oldestSlot = 0;
            for (int i = 0; i < MAX_VOICES; i++) {
                if (!vActive[i]) { slot = i; break; }
                if (vStamp[i] < oldest) { oldest = vStamp[i]; oldestSlot = i; }
            }
            if (slot < 0) slot = oldestSlot;
            vSfx[slot] = sfxId;
            vPos[slot] = 0f;
            vRate[slot] = pitch;
            vGain[slot] = gain;
            vStamp[slot] = ++voiceSeq;
            vActive[slot] = true;
        }
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        int minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) minBuf = 2048;
        int bufSize = Math.max(minBuf, 2048);
        AudioTrack created = null;
        try {
            created = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                .setAudioFormat(new AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build())
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();
            if (created.getState() != AudioTrack.STATE_INITIALIZED) {
                try { created.release(); } catch (Throwable ignored) {}
                track = null;
                running = false;
                return;
            }
            created.play();
            track = created;
        } catch (Throwable t) {
            if (created != null) {
                try { created.release(); } catch (Throwable ignored) {}
            }
            track = null;
            running = false;
            return;
        }

        final AudioTrack localTrack = created;
        mixerThread = new Thread(() -> {
            try { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO); }
            catch (Throwable ignored) {}
            short[] chunk = new short[512];
            try {
                while (running) {
                    boolean any = false;
                    synchronized (vActive) {
                        for (int i = 0; i < chunk.length; i++) {
                            float mix = 0f;
                            for (int v = 0; v < MAX_VOICES; v++) {
                                if (!vActive[v]) continue;
                                any = true;
                                short[] data = bank[vSfx[v]];
                                int idx = (int) vPos[v];
                                if (idx >= data.length) {
                                    vActive[v] = false;
                                    continue;
                                }
                                mix += data[idx] * vGain[v];
                                vPos[v] += vRate[v];
                            }
                            if (mix > 32000f) mix = 32000f;
                            else if (mix < -32000f) mix = -32000f;
                            chunk[i] = (short) mix;
                        }
                    }
                    if (any && running) {
                        try {
                            int written = localTrack.write(chunk, 0, chunk.length);
                            if (written < 0) break;
                        } catch (Throwable ignored) {
                            break;
                        }
                    } else {
                        try {
                            Thread.sleep(10);
                        } catch (InterruptedException ignored) {
                            if (!running) break;
                        }
                    }
                }
            } finally {
                try { localTrack.pause(); } catch (Throwable ignored) {}
                try { localTrack.flush(); } catch (Throwable ignored) {}
                try { localTrack.stop(); } catch (Throwable ignored) {}
                try { localTrack.release(); } catch (Throwable ignored) {}
            }
        }, "SD-AudioMixer");
        mixerThread.setDaemon(true);
        mixerThread.start();
    }

    public synchronized void stop() {
        running = false;
        AudioTrack t = track;
        track = null;
        if (t != null) {
            try { t.pause(); } catch (Throwable ignored) {}
            try { t.flush(); } catch (Throwable ignored) {}
            try { t.stop(); } catch (Throwable ignored) {}
        }
        if (mixerThread != null) {
            mixerThread.interrupt();
            try { mixerThread.join(250); } catch (InterruptedException ignored) {}
            mixerThread = null;
        }
        synchronized (vActive) {
            for (int i = 0; i < MAX_VOICES; i++) vActive[i] = false;
        }
    }
}
