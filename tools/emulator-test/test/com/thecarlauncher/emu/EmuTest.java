package com.thecarlauncher.emu;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Parcel;
import android.os.SystemClock;
import android.tw.john.TWUtil;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.thecarlauncher.LauncherActivity;
import com.thecarlauncher.car.CarInfoClient;
import com.thecarlauncher.car.CarSettings;
import com.thecarlauncher.car.ObdData;
import com.thecarlauncher.car.TripCore;
import com.thecarlauncher.car.TripLog;
import com.thecarlauncher.car.VehicleState;
import com.thecarlauncher.media.MediaHub;
import com.thecarlauncher.media.UnitSound;
import com.thecarlauncher.radio.RadioController;
import com.thecarlauncher.util.Prefs;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/** Drives the real launcher on an emulator against the pretend unit: screens, car data, radio, Bluetooth. Results go to report.txt. */
public class EmuTest extends Instrumentation {
    private Context c;
    private File out;
    private FileWriter report;
    private LauncherActivity act;
    private int passed, failed;
    private volatile int doors, ign = 1, belt = 1, rpm = 850;
    private volatile float volts = 14.1f, kmh;
    private volatile boolean feeding = true, gps = true;

    @Override
    public void onCreate(Bundle args) {
        part = args == null ? null : args.getString("part");
        super.onCreate(args);
        start();
    }

    /** "drive", "media" or null for both: the workflow runs the two on separate emulators at the same time. */
    private String part;

    private interface Step { void run() throws Exception; }

    private void step(String name, Step s) {
        try {
            s.run();
        } catch (Throwable t) {
            Throwable r = t.getCause() != null ? t.getCause() : t;
            fail(name + " THREW " + r + at(r));
        }
    }

    private static String at(Throwable t) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement e : t.getStackTrace()) if (e.getClassName().startsWith("com.thecarlauncher")) sb.append(" < ").append(e);
        return sb.toString();
    }

    private void line(String s) {
        android.util.Log.i("EMUTEST", s);
        try {
            report.write(s + "\n");
            report.flush();
        } catch (Exception ignored) {
        }
    }

    private void fail(String s) { failed++; line("FAIL " + s); }

    private void check(String name, boolean ok, Object got) {
        if (ok) { passed++; line("ok   " + name); }
        else fail(name + " (got: " + got + ")");
    }

    private void ui(final Step s) throws Exception {
        final Throwable[] err = new Throwable[1];
        runOnMainSync(new Runnable() {
            public void run() {
                try { s.run(); } catch (Throwable t) { err[0] = t.getCause() != null ? t.getCause() : t; }
            }
        });
        if (err[0] != null) throw new Exception(err[0]);
    }

    private void shot(String name) {
        Bitmap b = getUiAutomation().takeScreenshot();
        if (b == null) { fail("screenshot " + name); return; }
        try (FileOutputStream o = new FileOutputStream(new File(out, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        } catch (Exception e) {
            fail("screenshot " + name + " " + e);
        }
    }

    private static Object field(Object o, String n) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(n);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(n);
    }

    private static Method method(Class<?> k, String n, Class<?>... p) throws Exception {
        Method m = k.getDeclaredMethod(n, p);
        m.setAccessible(true);
        return m;
    }

    private static String texts(View v) {
        if (v.getVisibility() != View.VISIBLE) return "";
        StringBuilder sb = new StringBuilder();
        if (v instanceof TextView) sb.append(((TextView) v).getText()).append(" | ");
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) sb.append(texts(((ViewGroup) v).getChildAt(i)));
        return sb.toString();
    }

    private String screenText() throws Exception {
        final String[] r = {""};
        ui(new Step() { public void run() { r[0] = texts(act.getWindow().getDecorView()); } });
        return r[0];
    }

    private boolean wrote(String prefix) {
        synchronized (TWUtil.WRITES) {
            for (String w : TWUtil.WRITES) if (w.startsWith(prefix)) return true;
        }
        return false;
    }

    private int count(String prefix) {
        int n = 0;
        synchronized (TWUtil.WRITES) {
            for (String w : TWUtil.WRITES) if (w.startsWith(prefix)) n++;
        }
        return n;
    }

    /** The unit's car info service, answered in this process. */
    private final Binder car = new Binder() {
        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
            reply.writeNoException();
            if (code == 4) reply.writeFloat(volts);
            else if (code == 5) reply.writeInt(1);
            else if (code == 12) reply.writeInt(belt);
            else if (code == 19) reply.writeInt(rpm);
            else return false;
            return true;
        }
    };

    private void feed() {
        final LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        try {
            try { lm.removeTestProvider("gps"); } catch (Exception ignored) { }
            lm.addTestProvider("gps", false, true, false, false, true, true, true, 1, 1);
            lm.setTestProviderEnabled("gps", true);
        } catch (Throwable t) {
            gps = false;
            fail("mock GPS " + t);
        }
        Thread t = new Thread("feeder") {
            double lat = 41.0;
            public void run() {
                int n = 0;
                while (feeding) {
                    int v = (int) volts, tenth = Math.round((volts - v) * 10);
                    TWUtil.frame(255, 0);
                    TWUtil.frame(26, 0, ((doors & 15) << 4) | ((doors & 16) != 0 ? 8 : 0) | ign, 0);
                    TWUtil.frame(17, 0x18 | ign);
                    TWUtil.frame(18, 0, 0, ((doors & 15) << 4) | ((doors & 16) != 0 ? 8 : 0), 0, 0, 0, belt == 1 ? 0 : 0x20, 0, v, tenth);
                    if (n % 5 == 0) {
                        TWUtil.frame(19, 0, 0x41, 1, 0xF4, 0, 0x7B, 0, 0x12, 0x30, 0);
                        TWUtil.frame(20, 0, 0x47, 0, 0xFA, 0x1E, 0x40, 5, 0x3B, 0x23, 0);
                        TWUtil.frame(21, 0, 0x4D, 0, 0xFA, 3, 0x1B, 0, 0xB0, 0x1B, 0);
                    }
                    if (gps) {
                        lat += kmh / 3.6 / 111320.0;
                        Location l = new Location("gps");
                        l.setLatitude(lat);
                        l.setLongitude(29.0);
                        l.setAccuracy(4);
                        l.setSpeed(kmh / 3.6f);
                        l.setBearing(0);
                        l.setAltitude(50);
                        l.setTime(System.currentTimeMillis());
                        l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
                        try { lm.setTestProviderLocation("gps", l); } catch (Throwable ignored) { }
                    }
                    n++;
                    SystemClock.sleep(1000);
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    private void show(final int idx) throws Exception {
        long t0 = SystemClock.elapsedRealtime();
        ui(new Step() { public void run() { act.show(idx, true); } });
        long ms = SystemClock.elapsedRealtime() - t0;
        line("     screen " + idx + " opened in " + ms + " ms");
        SystemClock.sleep(1500);
    }

    @Override
    public void onStart() {
        c = getTargetContext();
        out = new File(c.getExternalFilesDir(null), "emu");
        out.mkdirs();
        try {
            report = new FileWriter(new File(out, "report.txt"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        try {
            all();
        } catch (Throwable t) {
            fail("test stopped: " + t + at(t.getCause() != null ? t.getCause() : t));
        }
        feeding = false;
        line("RESULT passed=" + passed + " failed=" + failed);
        Bundle b = new Bundle();
        b.putString("stream", "passed=" + passed + " failed=" + failed);
        finish(Activity.RESULT_OK, b);
    }

    private void all() throws Exception {
        Prefs.of(c).edit().clear().putString(Prefs.LANGUAGE, "tr").putBoolean(Prefs.TRIP_OBD, true)
                .putBoolean("welcome_done", true).putBoolean("asked_all_files", true).commit();
        feed();
        ActivityMonitor mon = addMonitor(LauncherActivity.class.getName(), null, false);
        long t0 = SystemClock.elapsedRealtime();
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        ((android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
        check("screen 1024x600 as on the unit", dm.widthPixels == 1024 && dm.heightPixels == 600, dm.widthPixels + "x" + dm.heightPixels);
        c.startActivity(new Intent(c, LauncherActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        act = (LauncherActivity) waitForMonitorWithTimeout(mon, 60000);
        check("launcher starts", act != null, null);
        if (act == null) return;
        line("     start took " + (SystemClock.elapsedRealtime() - t0) + " ms");
        CarInfoClient.get(c).onServiceConnected(new ComponentName("com.tw.carinfoservice", "Fake"), car);
        SystemClock.sleep(4000);
        shot("01-menu");

        if (!"media".equals(part)) drive();
        if (!"drive".equals(part)) media();
    }

    /** Everything that works with the commands switched off: car data, warning, trip. */
    private void drive() throws Exception {
        step("commands off", new Step() { public void run() throws Exception {
            show(LauncherActivity.RADIO);
            shot("02-radio-commands-off");
            show(LauncherActivity.MEDIA);
            SystemClock.sleep(1500);
            check("commands off: nothing is written to the unit", TWUtil.WRITES.isEmpty(), TWUtil.WRITES);
        } });

        step("car data", new Step() { public void run() throws Exception {
            VehicleState vs = VehicleState.get();
            check("ignition on", vs.ignition() == 1, vs.ignition());
            check("voltage 14.1", Math.abs(vs.voltage() - 14.1f) < 0.06, vs.voltage());
            check("rpm 850", vs.rpm() == 850, vs.rpm());
            check("belt fastened", vs.belt() == 1, vs.belt());
            doors = 8 | 16;
            show(LauncherActivity.VEHICLE);
            SystemClock.sleep(2500);
            String s = screenText();
            check("open doors on the status page", s.toLowerCase().contains("kapı"), s);
            shot("10-vehicle-status-doors");
            ui(new Step() { public void run() throws Exception {
                View box = (View) field(((Object[]) field(act, "screens"))[LauncherActivity.VEHICLE], "liveBox");
                android.widget.ScrollView list = (android.widget.ScrollView) box.getParent().getParent();
                android.view.ViewGroup body = (android.view.ViewGroup) list.getParent();
                View row = body.getChildAt(body.indexOfChild(list) + 1);
                check("status list ends above the buttons", list.getHeight() > 0 && list.getBottom() <= row.getTop(),
                        list.getBottom() + " / " + row.getTop());
                list.fullScroll(View.FOCUS_DOWN);
            } });
            SystemClock.sleep(800);
            shot("10-vehicle-status-doors-end");
            doors = 0;
            final Object v = ((Object[]) field(act, "screens"))[LauncherActivity.VEHICLE];
            for (int p = 0; p < 10; p++) {
                final int page = p;
                ui(new Step() { public void run() throws Exception { method(v.getClass(), "setPage", int.class).invoke(v, page); } });
                SystemClock.sleep(1600);
                shot("11-vehicle-page-" + p);
                line("     vehicle page " + p + ": " + screenText().replace('\n', ' '));
            }
        } });

        step("service records", new Step() { public void run() throws Exception {
            final Object v = ((Object[]) field(act, "screens"))[LauncherActivity.VEHICLE];
            final Step page = new Step() { public void run() throws Exception { method(v.getClass(), "setPage", int.class).invoke(v, 6); } };
            show(LauncherActivity.VEHICLE);
            ui(page);
            SystemClock.sleep(700);
            String s = screenText();
            check("battery and timing belt rows", s.contains("Akü değişim tarihi") && s.contains("Triger değişimi"), s);
            ui(new Step() { public void run() throws Exception {
                com.thecarlauncher.car.CarData cd = com.thecarlauncher.car.CarData.get(c);
                cd.setOdometer(215000);
                cd.setBeltKm(180000);
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.add(java.util.Calendar.DAY_OF_YEAR, -100);
                cd.setBatteryDate(cal.getTimeInMillis());
                page.run();
            } });
            SystemClock.sleep(700);
            s = screenText();
            check("driven since the belt, age of the battery", s.contains("180.000 km") && s.contains("+35.000 km") && s.contains("3 ay"), s);
            ui(new Step() { public void run() throws Exception {
                android.view.ViewGroup body = (android.view.ViewGroup) field(v, "body");
                for (int i = 0; i < body.getChildCount(); i++) if (body.getChildAt(i) instanceof android.widget.ScrollView)
                    ((android.widget.ScrollView) body.getChildAt(i)).scrollTo(0, 700);
            } });
            SystemClock.sleep(500);
            shot("12-service-records");
        } });

        step("OBD-II adapter laid aside", new Step() { public void run() throws Exception {
            Prefs.put(c, com.thecarlauncher.car.Elm327Link.ON, true); // as left on by an earlier version
            Prefs.put(c, com.thecarlauncher.car.Elm327Link.ADDR, "00:11:22:33:44:55");
            ui(new Step() { public void run() { com.thecarlauncher.car.Elm327Link.get(c).sync(); } });
            check("no adapter thread", !(Boolean) field(com.thecarlauncher.car.Elm327Link.get(c), "running"), null);
            final Object v = ((Object[]) field(act, "screens"))[LauncherActivity.VEHICLE];
            check("no engine pages", Integer.valueOf(10).equals(method(v.getClass(), "pages").invoke(v)), null);
            Prefs.put(c, com.thecarlauncher.car.Elm327Link.ON, false);
        } });

        step("warning", new Step() { public void run() throws Exception {
            show(LauncherActivity.MENU);
            kmh = 40;
            belt = 0;
            doors = 8;
            View w = (View) field(act, "carWarning");
            // It hides itself after 8 s (WarningLogic.SHOW_MS), so catch it while it is up.
            long w0 = SystemClock.elapsedRealtime();
            while (w.getVisibility() != View.VISIBLE && SystemClock.elapsedRealtime() - w0 < 12000) SystemClock.sleep(200);
            line("     warning after " + (SystemClock.elapsedRealtime() - w0) + " ms");
            SystemClock.sleep(1500);
            check("door / belt warning while driving", w.getVisibility() == View.VISIBLE, "hidden");
            line("     warning: " + texts(w));
            shot("20-warning");
            belt = 1;
            doors = 0;
            SystemClock.sleep(6000);
            check("warning goes away", w.getVisibility() != View.VISIBLE, texts(w));
        } });

        step("trip", new Step() { public void run() throws Exception {
            show(LauncherActivity.VEHICLE);
            rpm = 2200;
            kmh = 110;
            SystemClock.sleep(45000);
            check("a trip is running", TripLog.get(c).driving(), TripLog.get(c).currentKm());
            final Object v = ((Object[]) field(act, "screens"))[LauncherActivity.VEHICLE];
            ui(new Step() { public void run() throws Exception { method(v.getClass(), "setPage", int.class).invoke(v, 8); } });
            SystemClock.sleep(2500);
            shot("21-live-data-driving");
            kmh = 90;
            SystemClock.sleep(1000);
            kmh = 60;
            SystemClock.sleep(1000);
            kmh = 20;
            SystemClock.sleep(1500);
            kmh = 0;
            SystemClock.sleep(3000);
            rpm = 0;
            volts = 12.4f;
            ign = 0;
            SystemClock.sleep(3500);
            shot("22-trip-summary");
            line("     summary: " + texts((View) field(act, "carWarning")));
            List<TripCore.Trip> l = TripLog.get(c).trips();
            check("the trip is saved", l.size() == 1 && l.get(0).km > 1.0, l.size() + (l.isEmpty() ? "" : " km=" + l.get(0).km));
            SystemClock.sleep(14000);
            final View st = (View) field(act, "standbyClock");
            check("standby clock after ignition off", st.getVisibility() == View.VISIBLE, "hidden");
            shot("23-standby");
            ign = 1;
            rpm = 850;
            volts = 14.1f;
            SystemClock.sleep(4000);
            check("standby clock goes with the ignition", st.getVisibility() != View.VISIBLE, "still up");
            ui(new Step() { public void run() throws Exception { method(v.getClass(), "setPage", int.class).invoke(v, 7); } });
            SystemClock.sleep(1500);
            shot("24-trip-history");
        } });
    }

    /** With the commands on: radio, Bluetooth, car settings and the other screens. */
    private void media() throws Exception {
        TWUtil.WRITES.clear();
        Prefs.put(c, Prefs.TW_COMMANDS, true);
        step("radio", new Step() { public void run() throws Exception {
            show(LauncherActivity.MENU);
            ui(new Step() { public void run() { act.openRadio(); } });
            SystemClock.sleep(6000);
            shot("30-radio");
            RadioController r = RadioController.get(c);
            check("radio made the source without the factory app", wrote("1:40465,192,1") && wrote("1:40448,1"), TWUtil.WRITES);
            check("launcher stays in front", LauncherActivity.inFront, null);
            check("radio is active", r.isActive(), r.isActive());
            check("frequency and name", r.freq() == 8890 && "TRT FM".equals(r.ps()), r.freq() + " " + r.ps());
            final int before = count("1:1025,1,");
            ui(new Step() { public void run() { MediaHub.get(c).next(); } });
            SystemClock.sleep(1500);
            check("next sends one seek", count("1:1025,1,") == before + 1, TWUtil.WRITES);
            check("next station", RadioController.get(c).freq() == 9000, RadioController.get(c).freq());
            ui(new Step() { public void run() { RadioController.get(c).recallPreset(4); } });
            SystemClock.sleep(1500);
            check("preset 5", RadioController.get(c).freq() == 9890, RadioController.get(c).freq());
            ui(new Step() { public void run() { RadioController.get(c).cycleBand(); } });
            SystemClock.sleep(1500);
            check("band FM2", "FM2".equals(RadioController.get(c).bandText()), RadioController.get(c).bandText());
            shot("31-radio-preset");
        } });

        step("bluetooth", new Step() { public void run() throws Exception {
            ui(new Step() { public void run() { MediaHub.get(c).select(MediaHub.BLUETOOTH); act.show(LauncherActivity.MEDIA, true); } });
            SystemClock.sleep(5000);
            check("radio let go for Bluetooth", wrote("1:40465,192,129"), TWUtil.WRITES);
            check("music that already plays is not stopped", !wrote("8:20,0"), TWUtil.WRITES);
            check("Bluetooth is playing", MediaHub.get(c).isPlaying(), null);
            MediaHub h = MediaHub.get(c);
            check("song from the phone", String.valueOf(h.title()).startsWith("Deneme"), h.title() + " / " + h.artist());
            shot("32-bluetooth");
            final int n = count("8:20,2"), k = count("0:513,1");
            ui(new Step() { public void run() { MediaHub.get(c).next(); } });
            SystemClock.sleep(1500);
            check("next song once", count("8:20,2") + count("0:513,1") == n + k + 1, TWUtil.WRITES);
            check("song 2", String.valueOf(h.title()).endsWith("2"), h.title());
            show(LauncherActivity.BTDEVICES);
            SystemClock.sleep(2500);
            String s = screenText();
            check("paired phones listed", s.contains("Test Telefonu"), s);
            shot("33-bt-devices");
            check("Bluetooth channel opened once", Integer.valueOf(1).equals(TWUtil.MAX_OPEN.get(8)), TWUtil.MAX_OPEN);
            check("radio channel opened once", Integer.valueOf(1).equals(TWUtil.MAX_OPEN.get(1)), TWUtil.MAX_OPEN);
        } });

        step("back to radio", new Step() { public void run() throws Exception {
            ui(new Step() { public void run() { act.openRadio(); } });
            SystemClock.sleep(5000);
            check("radio comes back after Bluetooth", RadioController.get(c).isActive(), TWUtil.WRITES);
            shot("34-radio-again");
            check("the phone is paused for the radio", count("8:20,0") == 1, TWUtil.WRITES);
            ui(new Step() { public void run() { MediaHub.get(c).select(MediaHub.BLUETOOTH); } });
            SystemClock.sleep(5000);
            check("paused music starts again, with one command", count("8:20,0") == 2 && MediaHub.get(c).isPlaying(), TWUtil.WRITES);
            ui(new Step() { public void run() { act.openRadio(); } });
            SystemClock.sleep(4000);
        } });

        step("sound processor", new Step() { public void run() throws Exception { sound(); } });
        step("backlight", new Step() { public void run() throws Exception { backlight(); } });
        step("car settings", new Step() { public void run() throws Exception {
            settings();
        } });
        check("auto store (1025,0) never sent", !wrote("1:1025,0"), TWUtil.WRITES);
        check("no clock or unknown car command", count("0:1281,") == count("0:1281,10,") + count("0:1281,106,"), TWUtil.WRITES);

        final int[] rest = {LauncherActivity.NAV, LauncherActivity.APPS, LauncherActivity.AMBIENT, LauncherActivity.SOUND,
                LauncherActivity.APPCONNECT, LauncherActivity.SOFTWARE, LauncherActivity.UPLOAD, LauncherActivity.INTRO, LauncherActivity.WELCOME};
        for (final int i : rest) step("screen " + i, new Step() { public void run() throws Exception {
            show(i);
            SystemClock.sleep(1500);
            shot("50-screen-" + i);
            check("screen " + i, true, null);
        } });
        step("menu page 2", new Step() { public void run() throws Exception {
            show(LauncherActivity.MENU);
            shot("60-menu-end");
        } });
        line("WRITES " + TWUtil.WRITES);
    }

    /** The unit's sound processor: off = silent; then the page, the sliders, the other values, closing, and a unit that does not answer. */
    private void sound() throws Exception {
        final UnitSound u = UnitSound.get(c);
        final Object scr = ((Object[]) field(act, "screens"))[LauncherActivity.SOUND];
        final Method set = method(scr.getClass(), "setValue", int.class, int.class);
        show(LauncherActivity.SOUND);
        ui(new Step() { public void run() throws Exception { set.invoke(scr, 1, 4); } });
        SystemClock.sleep(1000);
        check("sound switched off: nothing is sent", !wrote("0:257") && !wrote("0:266"), TWUtil.WRITES);
        shot("35-sound-android");
        final int objects = TWUtil.OPEN.get(0);
        ui(new Step() { public void run() { Prefs.put(c, UnitSound.P_USE, true); u.switched(); } });
        SystemClock.sleep(1500);
        check("the unit answered", u.active(), null);
        check("asking changes nothing", count("0:257,") == count("0:257,255"), TWUtil.WRITES);
        check("the unit's own tone is shown", u.tone(0) == 2 && u.tone(1) == 0 && u.tone(2) == -1, u.tone(0) + " " + u.tone(1) + " " + u.tone(2));
        final Object tone = com.thecarlauncher.media.Tone.get(c);
        check("Android's equalizer is flat", (Boolean) method(tone.getClass(), "flat").invoke(tone), null);
        shot("36-sound-unit");
        ui(new Step() { public void run() throws Exception { for (int v = 3; v <= 6; v++) set.invoke(scr, 0, v); } });
        SystemClock.sleep(2500);
        check("bass on the unit, own preset", TWUtil.SOUND[0] == 0 && TWUtil.SOUND[11] == 13 && TWUtil.SOUND[14] == 13 && TWUtil.SOUND[15] == 7,
                java.util.Arrays.toString(TWUtil.SOUND));
        check("a drag sends only its end", count("0:257,11,") == 1, TWUtil.WRITES);
        check("the slider stays", u.tone(0) == 6, u.tone(0));
        shot("37-sound-unit-bass");

        show(LauncherActivity.SETTINGS);
        final Object s = ((Object[]) field(act, "screens"))[LauncherActivity.SETTINGS];
        final Class<?> pageType = Class.forName("com.thecarlauncher.screens.SettingsScreen$Page");
        final Object p = Proxy.newProxyInstance(pageType.getClassLoader(), new Class<?>[]{pageType}, new InvocationHandler() {
            public Object invoke(Object proxy, Method m, Object[] a) throws Throwable {
                if ("build".equals(m.getName())) method(s.getClass(), "buildUnitSound").invoke(s);
                return "hashCode".equals(m.getName()) ? (Object) 1 : null;
            }
        });
        ui(new Step() { public void run() throws Exception {
            method(s.getClass(), "push", String.class, pageType).invoke(s, "Ünitenin ses işlemcisi", p);
        } });
        SystemClock.sleep(1500);
        shot("38-sound-settings");
        String t = screenText();
        check("sound page", t.contains("Hazır ses") && t.contains("Balans") && t.contains("Fader") && t.contains("Loudness"), t);
        ui(new Step() { public void run() {
            u.setPreset(2);
            u.setPlace(UnitSound.BALANCE, 3);
            u.setPlace(UnitSound.FADER, -2);
            u.setLoudness(true);
        } });
        SystemClock.sleep(2500);
        check("preset, balance, fader, loudness", TWUtil.SOUND[0] == 2 && TWUtil.SOUND[7] == 12 && TWUtil.SOUND[6] == 7 && TWUtil.SOUND[5] == 2,
                java.util.Arrays.toString(TWUtil.SOUND));
        t = screenText();
        check("the page follows", t.contains("Caz") && t.contains("sağ 3") && t.contains("ön 2"), t);
        shot("39-sound-settings-set");
        int bad = 0;
        synchronized (TWUtil.WRITES) {
            for (String w : TWUtil.WRITES) if (w.startsWith("0:257,") && !w.matches("0:257,(0|5|6|7|1[1-9]|2[0-2]|255),.*") || w.contains(":40730,")) bad++;
        }
        check("only known sound commands", bad == 0, TWUtil.WRITES);
        final int asked = count("0:257,255");
        SystemClock.sleep(5000);
        check("the open page does not go on asking", count("0:257,255") == asked, count("0:257,255") + " / " + asked);
        SystemClock.sleep(28000);
        check("the sound channel is closed after use", TWUtil.OPEN.get(0) == objects, TWUtil.OPEN);
        volts = 13.3f;
        SystemClock.sleep(2500);
        check("car data goes on", Math.abs(VehicleState.get().voltage() - 13.3f) < 0.06, VehicleState.get().voltage());
        volts = 14.1f;
        ui(new Step() { public void run() { u.setPlace(UnitSound.BALANCE, 0); } });
        SystemClock.sleep(2500);
        check("a key after that opens it again", TWUtil.SOUND[7] == 9, TWUtil.SOUND[7]);

        TWUtil.sound = false;
        show(LauncherActivity.SOUND);
        SystemClock.sleep(3500);
        check("a silent unit: Android does the tone again", !u.active() && u.unavailable() && !(Boolean) method(tone.getClass(), "flat").invoke(tone), u.active());
        TWUtil.sound = true;
        ui(new Step() { public void run() { Prefs.put(c, UnitSound.P_USE, false); u.switched(); } });
        final int sent = count("0:257,");
        ui(new Step() { public void run() throws Exception { set.invoke(scr, 1, 0); } });
        SystemClock.sleep(1000);
        check("switched off again: nothing more is sent", count("0:257,") == sent, null);
        ui(new Step() { public void run() { act.onBackPressed(); } });
        SystemClock.sleep(700);
    }

    /** The unit's own backlight (516): asked by the page, changed only by a key. */
    private void backlight() throws Exception {
        ui(new Step() { public void run() { com.thecarlauncher.util.UnitBacklight.ask(c); } });
        SystemClock.sleep(1500);
        check("backlight known, not changed", com.thecarlauncher.util.UnitBacklight.get(c, false) == 80 && !wrote("1:516,0") && !wrote("1:516,1"),
                com.thecarlauncher.util.UnitBacklight.get(c, false));
        ui(new Step() { public void run() { com.thecarlauncher.util.UnitBacklight.set(c, false, 70); } });
        SystemClock.sleep(2500);
        check("day brightness 70, night left alone", TWUtil.day == 70 && TWUtil.night == 30 && com.thecarlauncher.util.UnitBacklight.active(c),
                TWUtil.day + " " + TWUtil.night);
    }

    /** Opens every page of Setup by its build method. */
    private void settings() throws Exception {
        show(LauncherActivity.SETTINGS);
        shot("40-settings");
        final Object s = ((Object[]) field(act, "screens"))[LauncherActivity.SETTINGS];
        final Class<?> pageType = Class.forName("com.thecarlauncher.screens.SettingsScreen$Page");
        final Method push = method(s.getClass(), "push", String.class, pageType);
        int n = 0;
        for (final Method m : s.getClass().getDeclaredMethods()) {
            if (!m.getName().startsWith("build") || m.getParameterTypes().length != 0 || m.getReturnType() != void.class) continue;
            if (m.getName().equals("buildRoot")) continue;
            n++;
            m.setAccessible(true);
            page(s, push, pageType, m.getName(), new Step() { public void run() throws Exception { m.invoke(s); } });
        }
        final Method carPage = method(s.getClass(), "buildCarPage", CarSettings.Page.class);
        final Method carTitle = method(s.getClass(), "carPageTitle", CarSettings.Page.class);
        for (final CarSettings.Page p : CarSettings.pages()) {
            page(s, push, pageType, "car-" + p.en.replace(' ', '-'), String.valueOf(carTitle.invoke(s, p)),
                    new Step() { public void run() throws Exception { carPage.invoke(s, p); } });
            check("car answered: " + p.en, CarSettings.get().have(p), CarSettings.get().missing(p));
        }
        line("     " + n + " setup pages");
    }

    private void page(Object s, Method push, Class<?> type, String name, Step build) { page(s, push, type, name, name, build); }

    private void page(final Object s, final Method push, final Class<?> type, final String name, final String title, final Step build) {
        final Throwable[] err = new Throwable[1];
        final Object p = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, new InvocationHandler() {
            public Object invoke(Object proxy, Method m, Object[] a) {
                if (m.getDeclaringClass() == Object.class) return "hashCode".equals(m.getName()) ? (Object) 1 : "equals".equals(m.getName()) ? (Object) (proxy == a[0]) : "page";
                try { build.run(); } catch (Throwable t) { err[0] = t.getCause() != null ? t.getCause() : t; }
                return null;
            }
        });
        try {
            long t0 = SystemClock.elapsedRealtime();
            ui(new Step() { public void run() throws Exception { push.invoke(s, title, p); } });
            long ms = SystemClock.elapsedRealtime() - t0;
            SystemClock.sleep(name.startsWith("car-") ? 3000 : 1200);
            shot("41-" + name);
            if (ms > 700) line("     slow: " + name + " " + ms + " ms");
            if (err[0] != null) fail(name + " THREW " + err[0] + at(err[0]));
            else check(name, true, null);
            ui(new Step() { public void run() { act.onBackPressed(); } });
            SystemClock.sleep(700);
        } catch (Throwable t) {
            Throwable r = t.getCause() != null ? t.getCause() : t;
            fail(name + " THREW " + r + at(r));
        }
    }
}
