package com.thecarlauncher.util;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.thecarlauncher.car.VehicleState;

import java.lang.ref.WeakReference;

/**
 * Screen brightness for units whose backlight does not follow Android's brightness setting (the TW unit takes no notice of
 * it): a black layer the touches pass through, darker the lower the brightness is set. 100 % is the unit's own backlight,
 * so it can only make the picture darker, never brighter than the unit's own setting.
 *
 * Two values are kept, one for the headlights off and one for them on, and the car's headlight flag (it needs the OBD
 * data) picks the one in use. Whether it does, how long the lights have to hold their new state and how softly the picture
 * changes are settings; without following the lights the first value is always in use. With "Display over other apps" the layer
 * lies over every app; without it only over the launcher.
 */
public final class ScreenDim {
    public static final String P_DAY = "dim_lights_off", P_NIGHT = "dim_lights_on";
    /** The headlights pick the value (default on); off: one value, whatever the lights do. */
    public static final String P_FOLLOW = "dim_follow_lights";
    /** Seconds the lights have to be on / off before the brightness changes, and seconds the change takes (0: at once). */
    public static final String P_WAIT_ON = "dim_wait_on", P_WAIT_OFF = "dim_wait_off", P_FADE = "dim_fade";
    public static final int WAIT_DEFAULT = (int) (DayNight.HOLD_MS / 1000);
    private static final int FADE_STEP_MS = 50;
    /** Never darker than this: the picture (also a reversing camera under the layer) has to stay readable. */
    public static final int MIN = 20;
    /** Android 12 and later drop touches that go through a layer more opaque than 0.8. */
    static final float MAX_ALPHA = 0.78f;

    private static final DayNight.Core LIGHTS = new DayNight.Core();
    private static volatile boolean night;

    private static View layer;
    private static View inside;
    private static WeakReference<Activity> activity = new WeakReference<>(null);

    /** What the picture has now and where it is going; main thread only. */
    private static float shown, from, to;
    private static long fadeStart, fadeMs;
    private static Handler handler;

    private ScreenDim() {}

    public static boolean follows(Context c) { return Prefs.bool(c, P_FOLLOW, true); }

    /** Headlights as the launcher sees them: 1 on, 0 off, -1 not known. */
    public static int lights() {
        int lights = VehicleState.get().lights(); // the car's own flag, else the unit's day / night mode when its channel is open
        return lights >= 0 ? lights : UnitBacklight.lights();
    }

    /** The way from one darkness to another after so many milliseconds. */
    static float fade(float from, float to, long passed, long ms) {
        return passed >= ms ? to : from + (to - from) * Math.max(0, passed) / ms;
    }

    static int limit(int pct) { return Math.max(MIN, Math.min(100, pct)); }

    /** How opaque the black layer is for a brightness: 0 at 100 %, MAX_ALPHA at the lowest. */
    static float alpha(int pct) { return (100 - limit(pct)) * MAX_ALPHA / (100 - MIN); }

    /** The value kept for the headlights on or off. */
    public static int get(Context c, boolean lightsOn) { return limit(Prefs.integer(c, lightsOn ? P_NIGHT : P_DAY, 100)); }

    public static void set(Context c, boolean lightsOn, int pct) {
        Prefs.put(c, lightsOn ? P_NIGHT : P_DAY, limit(pct));
        refresh(c);
    }

    /** No darkening any more: the unit's backlight does the work. */
    static void clear(Context c) {
        if (get(c, false) == 100 && get(c, true) == 100) return;
        Prefs.put(c, P_DAY, 100);
        Prefs.put(c, P_NIGHT, 100);
        refresh(c);
    }

    /** True while the value for the headlights on is in use. */
    public static boolean lightsOn() { return night; }

    /** Once a second from CarEvents' own thread, whatever app is in front. */
    public static void step(Context c) {
        boolean flipped;
        synchronized (LIGHTS) {
            flipped = LIGHTS.step(SystemClock.elapsedRealtime(), lights(),
                    Prefs.integer(c, P_WAIT_ON, WAIT_DEFAULT) * 1000L, Prefs.integer(c, P_WAIT_OFF, WAIT_DEFAULT) * 1000L);
            night = LIGHTS.night;
        }
        if (flipped && follows(c)) refresh(c, Prefs.integer(c, P_FADE, 0) * 1000L);
    }

    /** The launcher's window is up (or was made again): it gets the layer when none may lie over all apps. */
    public static void attach(Activity a) {
        activity = new WeakReference<>(a);
        refresh(a);
    }

    static void refresh(Context c) { refresh(c, 0); }

    private static void refresh(Context c, final long ms) {
        final Context app = c.getApplicationContext();
        if (Looper.myLooper() == Looper.getMainLooper()) start(app, ms);
        else main().post(new Runnable() {
            @Override
            public void run() { start(app, ms); }
        });
    }

    private static void start(final Context app, long ms) {
        main().removeCallbacksAndMessages(FADE); // a new value ends a change that is still under way
        from = shown;
        to = alpha(get(app, night && follows(app)));
        fadeStart = SystemClock.uptimeMillis();
        fadeMs = from == to ? 0 : ms;
        move(app);
    }

    private static final Object FADE = new Object();

    private static synchronized Handler main() {
        if (handler == null) handler = new Handler(Looper.getMainLooper());
        return handler;
    }

    private static void move(final Context app) {
        long now = SystemClock.uptimeMillis();
        shown = fade(from, to, now - fadeStart, fadeMs);
        apply(app, shown);
        if (now - fadeStart < fadeMs) main().postAtTime(new Runnable() {
            @Override
            public void run() { move(app); }
        }, FADE, now + FADE_STEP_MS);
    }

    private static void apply(Context app, float a) {
        boolean over = a > 0 && overAll(app, a);
        if (!over) removeLayer(app);
        insideLauncher(over ? 0 : a);
    }

    @SuppressWarnings("deprecation")
    private static boolean overAll(Context app, float a) {
        if (!BringBack.canOverlay(app)) return false;
        WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        try {
            if (layer != null) {
                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) layer.getLayoutParams();
                if (lp.alpha != a) {
                    lp.alpha = a;
                    wm.updateViewLayout(layer, lp);
                }
                return true;
            }
            Point size = new Point();
            wm.getDefaultDisplay().getRealSize(size);
            int side = Math.max(size.x, size.y); // covers the screen either way round
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(side, side,
                    Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                            : WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.alpha = a;
            View v = new View(app);
            v.setBackgroundColor(Color.BLACK);
            wm.addView(v, lp);
            layer = v;
            return true;
        } catch (RuntimeException e) {
            AppLog.d(app, "UI", "brightness layer: " + e);
            removeLayer(app); // the permission may have been taken back
            return false;
        }
    }

    private static void removeLayer(Context app) {
        if (layer == null) return;
        try {
            ((WindowManager) app.getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(layer);
        } catch (RuntimeException ignored) {
            // already gone
        }
        layer = null;
    }

    private static void insideLauncher(float a) {
        Activity act = activity.get();
        ViewGroup decor = act == null || a <= 0 ? null : (ViewGroup) act.getWindow().getDecorView();
        if (inside != null && inside.getParent() != decor) {
            if (inside.getParent() != null) ((ViewGroup) inside.getParent()).removeView(inside);
            inside = null;
        }
        if (decor == null) return;
        if (inside == null) {
            inside = new View(act); // not clickable: touches go to the views below
            inside.setBackgroundColor(Color.BLACK);
            decor.addView(inside, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        inside.bringToFront();
        inside.setAlpha(a);
    }
}
