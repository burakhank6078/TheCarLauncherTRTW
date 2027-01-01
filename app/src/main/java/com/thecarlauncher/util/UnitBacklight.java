package com.thecarlauncher.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.thecarlauncher.radio.TwRadio;

/**
 * The TW unit's own backlight: message 516 on its channel 1, which TwRadio holds. (516, 255) asks; the answer, also sent by
 * itself when the headlights go on or off, has 1 in arg1 in night mode and in arg2 the day brightness in the low byte and
 * the night brightness in the next. (516, 0, n) and (516, 1, n) set them. Source: the notes of rriley/car-launcher, read
 * from the stock apps of a "T13" unit; which of 0 and 1 is the day one is not written there and not known for this unit.
 *
 * So nothing is set before the unit has answered the question, and only when the user presses a key. After each change the
 * unit is asked again: when the other value moved instead, that one is put back and the order is remembered; when none
 * moved, the unit does not take the message and {@link ScreenDim} goes on doing the work.
 */
public final class UnitBacklight {
    /** The user may go back to darkening the picture, for a unit that confirms the value but does not follow it. */
    public static final String P_USE = "unit_backlight";
    private static final String P_ORDER = "unit_backlight_order";
    private static final long ASK_AGAIN_MS = 300, SETTLE_MS = 1500;

    /** The decisions without Android, so they can be tested. */
    static final class Core {
        int day = -1, night = -1;
        boolean nightMode;
        /** -1 not known yet, 0: argument 0 is the day value, 1: argument 0 is the night value. */
        int order = -1;
        boolean refused;
        private boolean waiting, waitNight;
        private int target, oldDay, oldNight;

        boolean known() { return day >= 0; }

        int value(boolean lightsOn) { return waiting && waitNight == lightsOn ? target : lightsOn ? night : day; }

        /** The unit's scale: percent, unless it has reported more than 100. */
        int max() { return Math.max(day, night) > 100 ? 255 : 100; }

        int slot(boolean lightsOn) { return (lightsOn ? 1 : 0) ^ (order == 1 ? 1 : 0); }

        /** Starts a change: the value to send, or -1 when there is nothing to do or another change is not settled yet. */
        int begin(boolean lightsOn, int percent) {
            if (!known() || waiting && waitNight != lightsOn) return -1;
            int n = Math.max(1, Math.round(Math.max(10, Math.min(100, percent)) * max() / 100f));
            if (n == value(lightsOn)) return -1;
            if (!waiting) {
                oldDay = day;
                oldNight = night;
            }
            waiting = true;
            waitNight = lightsOn;
            target = n;
            return n;
        }

        /** A report. Returns {slot, value} pairs to send when the change went to the wrong one of the two, else null. */
        int[] report(int arg1, int arg2) {
            int d = arg2 & 0xFF, n = (arg2 >> 8) & 0xFF;
            if (arg1 != 0 && arg1 != 1 || arg2 < 0 || d == 0 && n == 0) return null; // not a report this class understands
            day = d;
            night = n;
            nightMode = arg1 == 1;
            if (!waiting) return null;
            boolean meant = waitNight ? n != oldNight : d != oldDay, other = waitNight ? d != oldDay : n != oldNight;
            if (meant) {
                waiting = false;
                refused = false;
                if (order < 0) order = 0;
            } else if (other && order < 0) {
                int wrong = slot(waitNight), back = waitNight ? oldDay : oldNight;
                order = 1;
                return new int[]{wrong, back, slot(waitNight), target};
            }
            return null;
        }

        /** The time for an answer is over; true when the unit did not take the change. */
        boolean settle() {
            if (!waiting) return false;
            waiting = false;
            refused = true;
            return true;
        }
    }

    private static final Core CORE = new Core();
    private static boolean loaded;
    /** One brightness for both: the night value is to be made the same once the day value has settled. */
    private static boolean pair;
    /** The unit's own night value from before it was made the same as the day value, in percent. */
    private static final String P_NIGHT_WAS = "unit_backlight_night_was";
    private static volatile Runnable listener;

    private UnitBacklight() {}

    private static boolean tw() { return "tw".equals(com.thecarlauncher.unit.Unit.ID); }

    private static void load(Context c) {
        if (loaded) return;
        loaded = true;
        CORE.order = Prefs.integer(c, P_ORDER, -1);
    }

    /** The settings page: told on the main thread when something changed. */
    public static void setListener(Runnable r) { listener = r; }

    /** The unit has answered: its two values are known. */
    public static boolean known() { synchronized (CORE) { return CORE.known(); } }

    public static boolean refused() { synchronized (CORE) { return CORE.refused; } }

    /** The brightness keys change the unit's own backlight (else the picture is darkened). */
    public static boolean active(Context c) {
        if (!tw() || !Prefs.bool(c, Prefs.TW_COMMANDS, false) || !Prefs.bool(c, P_USE, true)) return false;
        synchronized (CORE) { return CORE.known() && !CORE.refused; }
    }

    /** 1 while the unit is in night mode, 0 by day, -1 not known. */
    static int lights() { synchronized (CORE) { return !CORE.known() ? -1 : CORE.nightMode ? 1 : 0; } }

    /** Brightness for the headlights on or off, in percent, from whatever does the work. */
    public static int get(Context c, boolean lightsOn) {
        if (!active(c)) return ScreenDim.get(c, lightsOn);
        synchronized (CORE) { return Math.round(CORE.value(lightsOn) * 100f / CORE.max()); }
    }

    public static boolean nightNow(Context c) { return active(c) ? lights() == 1 : ScreenDim.lightsOn(); }

    public static void set(final Context c, boolean lightsOn, int percent) {
        if (!active(c)) {
            ScreenDim.set(c, lightsOn, percent);
            return;
        }
        final Context app = c.getApplicationContext();
        int n, slot;
        synchronized (CORE) {
            load(app);
            n = CORE.begin(lightsOn, percent);
            slot = CORE.slot(lightsOn);
        }
        if (n < 0) return;
        ScreenDim.clear(app); // the backlight does it now: no darkening on top
        send(app, slot, n);
        MAIN().removeCallbacksAndMessages(TOKEN);
        MAIN().postAtTime(new Runnable() {
            @Override
            public void run() {
                boolean no;
                synchronized (CORE) { no = CORE.settle(); }
                if (no) AppLog.d(app, "UI", "backlight: the unit did not take the change");
                changed();
            }
        }, TOKEN, android.os.SystemClock.uptimeMillis() + SETTLE_MS);
    }

    /** The one brightness that does not follow the headlights. */
    public static void setBoth(Context c, int percent) {
        if (active(c)) synchronized (CORE) { pair = true; }
        set(c, false, percent);
        pairUp(c);
    }

    /**
     * The headlights pick the brightness or not. The unit changes between its own two values by itself, so "not" means
     * making them the same; the night value is kept and put back when the headlights are to be followed again.
     */
    public static void follow(Context c, boolean on) {
        Prefs.put(c, ScreenDim.P_FOLLOW, on);
        ScreenDim.refresh(c);
        if (!active(c)) return;
        if (on) {
            int was = Prefs.integer(c, P_NIGHT_WAS, 0);
            if (was > 0) set(c, true, was);
            Prefs.put(c, P_NIGHT_WAS, 0);
        } else {
            Prefs.put(c, P_NIGHT_WAS, get(c, true));
            set(c, true, get(c, false));
        }
    }

    private static void pairUp(Context c) {
        synchronized (CORE) {
            if (!pair || CORE.waiting) return;
            pair = false;
        }
        if (!active(c) || ScreenDim.follows(c)) return;
        if (Prefs.integer(c, P_NIGHT_WAS, 0) == 0) Prefs.put(c, P_NIGHT_WAS, get(c, true));
        set(c, true, get(c, false));
    }

    private static final Object TOKEN = new Object();
    private static Handler handler;

    private static synchronized Handler MAIN() {
        if (handler == null) handler = new Handler(Looper.getMainLooper());
        return handler;
    }

    private static void send(final Context app, int slot, int value) {
        TwRadio.get(app).setBacklight(slot, value);
        MAIN().postDelayed(new Runnable() {
            @Override
            public void run() { TwRadio.get(app).askBacklight(); }
        }, ASK_AGAIN_MS);
    }

    /** Message 516 arrived (on the radio channel's thread). */
    public static void onReport(final Context c, int arg1, int arg2) {
        int[] fix;
        int before, order;
        synchronized (CORE) {
            load(c);
            before = CORE.order;
            fix = CORE.report(arg1, arg2);
            order = CORE.order;
        }
        if (order != before) Prefs.put(c, P_ORDER, order);
        if (fix != null) {
            TwRadio.get(c).setBacklight(fix[0], fix[1]);
            send(c, fix[2], fix[3]);
        } else {
            MAIN().post(new Runnable() {
                @Override
                public void run() { pairUp(c); }
            });
        }
        changed();
    }

    /** A page with the brightness keys opens: the channel is opened (once, by TwRadio) and that asks for the values. Not at start-up. */
    public static void ask(Context c) {
        if (tw() && !known() && Prefs.bool(c, Prefs.TW_COMMANDS, false)) TwRadio.get(c).listen();
    }

    private static void changed() {
        Runnable r = listener;
        if (r != null) MAIN().post(r);
    }
}
