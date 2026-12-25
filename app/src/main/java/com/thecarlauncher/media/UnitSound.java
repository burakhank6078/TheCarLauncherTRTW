package com.thecarlauncher.media;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;

import com.thecarlauncher.util.AppLog;
import com.thecarlauncher.util.Prefs;

import java.util.Arrays;

/**
 * The TW unit's own sound processor, which every source passes (radio, Bluetooth, USB), set the way the factory equalizer
 * (com.tw.eq) sets it: message 257 on the default TWUtil channel. (257, 255) asks; the answer is a byte array with one byte
 * a parameter, and (257, i, n) sets parameter i: 0 the preset (0 = the user's own), 5 loudness (0 or 2), 6 front to rear and
 * 7 left to right (0..18, middle 9), 11 to 22 the bands (0..14, middle 7). This holds for sound chip 3 (PT2313) only, which
 * the unit names in its protocol string (message 266, the fourth character of the fourth part); any other chip is left alone.
 *
 * Off unless the user switches it on. The channel is opened by the pages that need it and closed again soon after; nothing is
 * done at start-up, as the unit keeps its values itself. Nothing is set before the unit has answered, and only on a key press.
 * While it does the work, {@link Tone} stays flat, so the sound does not pass two equalizers.
 */
public final class UnitSound {
    public static final String P_USE = "unit_sound";
    /** The unit has answered with a chip this class knows: from then on Android's equalizer stays flat, also at the next start. */
    private static final String P_OK = "twsound_ok";
    /** Set while the channel is being opened; still set at the next start = that stopped the app. */
    private static final String P_TRY = "twsound_try";

    public static final int CHIP = 3;
    public static final int PRESET = 0, LOUDNESS = 5, FADER = 6, BALANCE = 7;
    static final int BAND = 11, BANDS = 12, MID = 7, CENTRE = 9, SIZE = BAND + BANDS;
    /** The bass, mid and treble sliders reach this far on the unit (the picture's scale goes to 9). */
    public static final int TONE_MAX = 7;
    /** Bands per slider: 60 80 100 120 Hz, 500 1000 1500 2000 Hz, 7.5 10 12 15 kHz. */
    private static final int PER = BANDS / 3;

    /** The decisions without Android, so they can be tested. */
    static final class Core {
        private final int[] is = new int[SIZE], want = new int[SIZE];
        private final boolean[] sent = new boolean[SIZE];
        int chip = -1;
        boolean answered;

        Core() { Arrays.fill(want, -1); }

        boolean known() { return chip == CHIP && answered; }

        int get(int i) { return want[i] >= 0 ? want[i] : is[i]; }

        /** A slider's value, -7..7: the middle of its four bands. */
        int tone(int group) {
            int sum = 0;
            for (int i = 0; i < PER; i++) sum += get(BAND + group * PER + i) - MID;
            return Math.round(sum / (float) PER);
        }

        void put(int i, int v) { put(i, v, false); }

        private void put(int i, int v, boolean always) {
            if (!known() || !fits(i, v) || !always && get(i) == v) return;
            want[i] = v;
            sent[i] = false;
        }

        void preset(int n) {
            if (!known() || !fits(PRESET, n)) return;
            for (int i = BAND; i < SIZE; i++) want[i] = -1; // the preset brings its own bands
            put(PRESET, n);
        }

        /** Moves a slider: the unit takes bands of one's own only in the user preset, as in the factory app. */
        void setTone(int group, int v) {
            boolean leave = get(PRESET) != 0;
            if (leave) put(PRESET, 0);
            int n = MID + Math.max(-TONE_MAX, Math.min(TONE_MAX, v));
            for (int i = 0; i < PER; i++) put(BAND + group * PER + i, n, leave);
        }

        /** What is still to be sent, as {parameter, value} pairs; the preset comes before the bands. */
        int[] take() {
            int[] out = new int[SIZE * 2];
            int n = 0;
            for (int i = 0; i < SIZE; i++) {
                if (want[i] < 0 || sent[i]) continue;
                sent[i] = true;
                out[n++] = i;
                out[n++] = want[i];
            }
            return Arrays.copyOf(out, n);
        }

        /** The unit's report; false when it is not one this class understands. */
        boolean report(byte[] b) {
            if (b == null || b.length < SIZE) return false;
            for (int i = FADER; i < SIZE; i++) if (used(i) && !fits(i, b[i])) return false;
            for (int i = 0; i < SIZE; i++) {
                is[i] = b[i];
                if (sent[i] && want[i] == b[i]) want[i] = -1;
            }
            answered = true;
            return true;
        }

        /** The time for an answer is over: from here on the unit's own values count. True when it did not take a change. */
        boolean settle() {
            boolean open = false;
            for (int i = 0; i < SIZE; i++) {
                if (want[i] < 0 || !sent[i]) continue;
                want[i] = -1;
                open = true;
            }
            return open;
        }

        private static boolean used(int i) { return i == PRESET || i >= LOUDNESS && i <= BALANCE || i >= BAND && i < SIZE; }

        static boolean fits(int i, int v) {
            if (!used(i) || v < 0) return false;
            return v <= (i == PRESET ? 8 : i == LOUDNESS ? 2 : i >= BAND ? 2 * MID : 2 * CENTRE);
        }

        /** The sound chip in the unit's protocol string ("T13.1.1-300-114-A6939D-2" = 3), or -1. */
        static int chip(String protocol) {
            if (protocol == null) return -1;
            String[] p = protocol.split("-");
            return p.length < 4 || p[3].length() < 4 ? -1 : Character.digit(p[3].charAt(3), 16);
        }
    }

    private static final short SOUND = 257, PROTOCOL = 266;
    private static final long FLUSH_MS = 80, ASK_AGAIN_MS = 400, SETTLE_MS = 1500, NO_ANSWER_MS = 3000, CLOSE_MS = 30000;
    private static UnitSound sInstance;

    private final Context app;
    private final Core core = new Core();
    private final Handler main = new Handler(Looper.getMainLooper());
    private Handler io;
    private Class<?> cls;
    /** The open channel; touched on the io thread only. */
    private Object util;
    /** The last question has been answered; io thread only. */
    private boolean fresh;
    private volatile boolean silent, failed;
    private volatile Runnable listener;

    public static synchronized UnitSound get(Context c) {
        if (sInstance == null) sInstance = new UnitSound(c.getApplicationContext());
        return sInstance;
    }

    private UnitSound(Context c) {
        app = c;
        if (!Prefs.bool(c, P_TRY, false)) return;
        // The app died while the channel was being opened: off, until the user switches it on again.
        Prefs.put(c, P_TRY, false);
        Prefs.put(c, P_USE, false);
        AppLog.d(c, "SOUND", "opening the unit's sound channel stopped the app earlier: switched off");
    }

    /** Could be used here: a TW unit. */
    public static boolean possible() { return "tw".equals(com.thecarlauncher.unit.Unit.ID); }

    private static boolean wanted(Context c) {
        return possible() && Prefs.bool(c, P_USE, false) && Prefs.bool(c, Prefs.TW_COMMANDS, false);
    }

    /** The unit's processor does the tone, now or at the last use: Android's equalizer stays flat. */
    static boolean owns(Context c) { return wanted(c) && Prefs.bool(c, P_OK, false); }

    /** The unit has answered: its values are known and can be set. */
    public boolean active() {
        if (!wanted(app)) return false;
        synchronized (core) { return core.known(); }
    }

    /** It is wanted but cannot be had: no answer, another sound chip, or no channel. */
    public boolean unavailable() {
        synchronized (core) { return failed || silent || core.chip >= 0 && core.chip != CHIP; }
    }

    /** The page that shows the values: told on the main thread when something changed. */
    public void setListener(Runnable r) { listener = r; }

    /** The switch was turned: Android's equalizer steps back or returns, and the unit is asked. */
    public void switched() {
        silent = failed = false;
        Tone.get(app).unitChanged();
        ask();
    }

    /** A page with the values opens (not on each redraw): opens the channel, asks for the values and keeps it open for a while. */
    public void ask() {
        if (!wanted(app)) return;
        io().post(new Runnable() {
            @Override
            public void run() {
                if (!open()) return;
                fresh = false;
                write(PROTOCOL, 255);
                write(SOUND, 255);
                later(noAnswer, NO_ANSWER_MS);
            }
        });
    }

    public int get(int parameter) { synchronized (core) { return core.get(parameter); } }

    /** Bass, mid or treble (0, 1, 2), -7..7. */
    public int tone(int group) { synchronized (core) { return core.tone(group); } }

    public void setTone(int group, int v) {
        synchronized (core) { core.setTone(group, v); }
        flush();
    }

    /** The three sliders to the middle; balance, fader and loudness stay. */
    public void resetTone() {
        synchronized (core) { for (int i = 0; i < 3; i++) core.setTone(i, 0); }
        flush();
    }

    public void setPreset(int n) {
        synchronized (core) { core.preset(n); }
        flush();
    }

    /** Balance or fader, -9..9 (minus = left, front). */
    public int place(int parameter) { return get(parameter) - CENTRE; }

    public void setPlace(int parameter, int v) {
        synchronized (core) { core.put(parameter, CENTRE + Math.max(-CENTRE, Math.min(CENTRE, v))); }
        flush();
    }

    public boolean loudness() { return get(LOUDNESS) > 0; }

    public void setLoudness(boolean on) {
        synchronized (core) { core.put(LOUDNESS, on ? 2 : 0); }
        flush();
    }

    // ---- Channel (io thread) -------------------------------------------------------------------

    private synchronized Handler io() {
        if (io == null) {
            HandlerThread t = new HandlerThread("tw-sound");
            t.start();
            io = new Handler(t.getLooper()) {
                @Override
                public void handleMessage(Message m) {
                    try {
                        received(m);
                    } catch (Throwable ignored) {
                        // an odd message must never kill the thread
                    }
                }
            };
        }
        return io;
    }

    private void later(Runnable r, long ms) {
        io.removeCallbacks(r);
        io.postDelayed(r, ms);
    }

    /** A slider being dragged sends its last place, not every step. */
    private void flush() {
        if (active()) later(send, FLUSH_MS);
    }

    private final Runnable send = new Runnable() {
        @Override
        public void run() {
            if (!wanted(app) || !open()) return;
            int[] p;
            synchronized (core) { p = core.take(); }
            StringBuilder sb = new StringBuilder("write 257");
            for (int i = 0; i < p.length; i += 2) {
                write(SOUND, p[i], p[i + 1]);
                sb.append(' ').append(p[i]).append('=').append(p[i + 1]);
            }
            if (p.length == 0) return;
            AppLog.d(app, "SOUND", sb.toString());
            later(again, ASK_AGAIN_MS);
            later(settle, SETTLE_MS);
        }
    };

    private final Runnable again = new Runnable() {
        @Override
        public void run() { if (open()) write(SOUND, 255); }
    };

    private final Runnable settle = new Runnable() {
        @Override
        public void run() {
            boolean no;
            synchronized (core) { no = core.settle(); }
            if (no) AppLog.d(app, "SOUND", "the unit did not confirm the change");
            changed();
        }
    };

    private final Runnable noAnswer = new Runnable() {
        @Override
        public void run() {
            synchronized (core) { if (fresh && core.known()) return; }
            silent = true;
            AppLog.d(app, "SOUND", "no answer that can be used (chip " + core.chip + ")");
            handOver(false);
        }
    };

    private final Runnable close = new Runnable() {
        @Override
        public void run() {
            Object u = util;
            util = null;
            if (u == null) return;
            try {
                cls.getMethod("stop").invoke(u);
                cls.getMethod("close").invoke(u);
            } catch (Throwable ignored) {
                // already gone
            }
        }
    };

    private boolean open() {
        later(close, CLOSE_MS);
        if (util != null) return true;
        if (failed) return false;
        try {
            if (cls == null) cls = Class.forName("android.tw.john.TWUtil");
            Prefs.of(app).edit().putBoolean(P_TRY, true).commit();
            Object u = cls.getConstructor().newInstance();
            Object r = cls.getMethod("open", short[].class).invoke(u, (Object) new short[]{SOUND, PROTOCOL});
            if (!Integer.valueOf(0).equals(r)) throw new IllegalStateException("refused (" + r + ")");
            cls.getMethod("start").invoke(u);
            cls.getMethod("addHandler", String.class, Handler.class).invoke(u, "carlauncher-sound", io);
            util = u;
            AppLog.d(app, "SOUND", "sound channel open");
            return true;
        } catch (Throwable t) {
            failed = true;
            AppLog.d(app, "SOUND", "sound channel failed: " + (t.getCause() != null ? t.getCause() : t));
            handOver(false);
            return false;
        } finally {
            Prefs.of(app).edit().putBoolean(P_TRY, false).commit();
        }
    }

    private void write(int... a) {
        if (util == null) return;
        try {
            if (a.length == 2) cls.getMethod("write", int.class, int.class).invoke(util, a[0], a[1]);
            else cls.getMethod("write", int.class, int.class, int.class).invoke(util, a[0], a[1], a[2]);
        } catch (Throwable t) {
            AppLog.d(app, "SOUND", "write failed: " + (t.getCause() != null ? t.getCause() : t));
        }
    }

    private void received(Message m) {
        boolean known;
        if (m.what == PROTOCOL && m.arg1 == 0 && m.obj instanceof String) {
            int chip = Core.chip((String) m.obj);
            synchronized (core) {
                core.chip = chip;
                known = core.known();
            }
        } else if (m.what == SOUND && m.obj instanceof byte[]) {
            boolean ok;
            synchronized (core) {
                ok = core.report((byte[]) m.obj);
                known = core.known();
            }
            if (ok) fresh = true;
            AppLog.d(app, "SOUND", (ok ? "report " : "report not understood ") + Arrays.toString((byte[]) m.obj));
        } else return;
        if (known) {
            silent = false;
            handOver(true);
        } else changed();
    }

    /** The unit's processor takes the tone over from Android's equalizer, or gives it back. */
    private void handOver(boolean toUnit) {
        if (!toUnit) synchronized (core) { core.answered = false; }
        if (Prefs.bool(app, P_OK, false) != toUnit) {
            Prefs.put(app, P_OK, toUnit);
            main.post(new Runnable() {
                @Override
                public void run() { Tone.get(app).unitChanged(); }
            });
        }
        changed();
    }

    private void changed() {
        main.post(new Runnable() {
            @Override
            public void run() {
                Runnable r = listener;
                if (r != null) r.run();
            }
        });
    }
}
