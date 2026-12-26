package com.thecarlauncher.util;

import android.content.Context;

import com.thecarlauncher.car.AmbientAutoLogic;
import com.thecarlauncher.car.VehicleState;

/**
 * The Android side of {@link AmbientAutoLogic}: reads the settings and the car's ignition and headlight flags, and when the
 * share for the strip changes sends the strip its levels again. Called once a second by CarEvents' own thread, so it works
 * whatever app is in front. The screen's colour is not touched, only what the strip gets.
 */
public final class AmbientAuto {
    private static final AmbientAuto INSTANCE = new AmbientAuto();

    private final AmbientAutoLogic logic = new AmbientAutoLogic();

    private static final long ASK_AFTER_MS = 20_000, ASK_EVERY_MS = 60_000;
    private long unknownSince = -1, askedAt;
    private int lights = -1;

    private AmbientAuto() {}

    /** The headlights as the automation sees them: 1 on, 0 off, -1 not known. */
    public synchronized int lights() { return lights; }

    /**
     * The car's own flag or, when the OBD data does not give it, the unit's day / night mode, which follows the headlights.
     * The unit is asked for that (reading only) when neither is known for a while.
     */
    private int readLights(final Context c, long now, boolean wanted) {
        int l = VehicleState.get().lights();
        if (l < 0) l = UnitBacklight.lights();
        if (l >= 0 || !wanted) {
            unknownSince = -1;
        } else if (unknownSince < 0) {
            unknownSince = now;
            askedAt = 0;
        } else if (now - unknownSince >= ASK_AFTER_MS && (askedAt == 0 || now - askedAt >= ASK_EVERY_MS)) {
            askedAt = now;
            final Context app = c.getApplicationContext();
            new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() { UnitBacklight.ask(app); }
            });
        }
        return l;
    }

    public static AmbientAuto get() { return INSTANCE; }

    public synchronized void step(Context c, long now) {
        AmbientAutoLogic.Params p = new AmbientAutoLogic.Params(
                Prefs.bool(c, Prefs.AMBIENT_AUTO, false),
                Prefs.bool(c, Prefs.AMBIENT_AUTO_OFF, true),
                Prefs.integer(c, Prefs.AMBIENT_AUTO_DELAY, 30),
                Prefs.integer(c, Prefs.AMBIENT_AUTO_NIGHT, 40),
                Prefs.integer(c, Prefs.AMBIENT_AUTO_DAY, 100));
        VehicleState vs = VehicleState.get();
        int seen = readLights(c, now, p.enabled);
        if (seen != lights) {
            lights = seen;
            AppLog.d(c, "BLE", "headlights " + seen + " (car " + vs.lights() + ", unit " + UnitBacklight.lights() + ") ignition " + vs.ignition());
            AmbientBle.get(c).refreshPage();
        }
        int percent = logic.step(now, vs.ignition(), seen, p);
        if (AmbientBle.setAutoPercent(percent)) {
            AppLog.d(c, "BLE", "automation share " + percent);
            AmbientBle.get(c).syncFromPrefs();
            AmbientBle.get(c).refreshPage();
        }
    }
}
