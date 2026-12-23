package com.thecarlauncher.car;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.thecarlauncher.mib.Mib;
import com.thecarlauncher.util.AppLog;
import com.thecarlauncher.util.Prefs;
import com.thecarlauncher.util.Ui;

/**
 * Switches the car's start-stop off after each engine start, when "Turn off at every engine start" is on (default off).
 * StartStopLogic decides; this class asks and sends through TwProbe, so "Allow sending commands" applies as well. Stepped by
 * CarInfoClient after each round of car data, also while another app is in front. An experiment: not tried on a car yet.
 */
public final class StartStopAuto {
    private static final StartStopLogic LOGIC = new StartStopLogic();

    private StartStopAuto() {}

    static synchronized void tick(final Context app) {
        VehicleState vs = VehicleState.get();
        CarSettings cs = CarSettings.get();
        TwProbe probe = TwProbe.get();
        boolean enabled = Prefs.bool(app, Prefs.START_STOP_OFF, false) && probe.usable(app);
        CarSettings.Page page = CarSettings.startStopPage();
        CarSettings.Section sec = page.sections.get(0);
        CarSettings.Item item = sec.items.get(0);
        CarSettings.Reading r = cs.read(item);
        StartStopLogic.Action a = LOGIC.step(SystemClock.elapsedRealtime(), enabled, vs.ignition(), vs.engineRunning(),
                r.known ? (Boolean) (r.value != 0) : null);
        if (a == StartStopLogic.Action.NONE) return;
        AppLog.d(app, "CAN", "start-stop: " + a);
        if (a == StartStopLogic.Action.ASK) {
            cs.forget(page);
            probe.requestFrameAsync(app, item.frame, page.extRequest);
        } else if (a == StartStopLogic.Action.SEND_OFF) {
            probe.writeAsync(app, 0x501, sec.cmd, 2, new byte[]{(byte) item.writeKey, 0}, null);
        } else if (a == StartStopLogic.Action.TURNED_OFF) {
            say(app, "Start-stop je isključen", "Start-stop switched off");
        } else if (a == StartStopLogic.Action.REFUSED) {
            say(app, "Vozilo nije isključilo start-stop", "The car did not switch start-stop off");
        }
    }

    private static void say(final Context app, final String sr, final String en) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() { Ui.toast(app, Mib.t(app, sr, en)); }
        });
    }
}
