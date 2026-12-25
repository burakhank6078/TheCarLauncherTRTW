package com.thecarlauncher.media;

import android.content.Context;

import com.thecarlauncher.radio.TwRadio;
import com.thecarlauncher.util.Prefs;

/**
 * TopWay units (com.tw.* firmware, android.tw.john.TWUtil) as a {@link UnitBackend}. The radio goes through
 * {@link TwRadio}, the launcher's only user of the unit's radio channel (TWUtil module 1): two clients of one channel in
 * one app would take each other's messages. Bluetooth music and phones go through {@link TwBluetooth} (module 8), and only
 * with "Allow sending commands" on (Setup, Vehicle): it writes to the unit as soon as it opens. Without the switch the
 * launcher shows the media session of the factory Bluetooth app, as before.
 */
public final class TwService implements UnitBackend {
    private static final String CLS = "android.tw.john.TWUtil";

    private static TwService sInstance;
    private final Context app;
    private final TwRadio radio;

    public static synchronized TwService get(Context c) {
        if (sInstance == null) sInstance = new TwService(c.getApplicationContext());
        return sInstance;
    }

    /** True when the firmware has TopWay's TWUtil. */
    public static boolean present() {
        try {
            Class.forName(CLS);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** The unit's Bluetooth module, opened when it is first allowed. */
    private TwBluetooth bt;

    private boolean allowed() { return Prefs.bool(app, Prefs.TW_COMMANDS, false); }

    /** The unit's Bluetooth module; null when the unit uses Android's Bluetooth, commands are off, or it crashed the app before. */
    public synchronized TwBluetooth module() {
        if (!allowed() || !TwBluetooth.used() || TwBluetooth.blocked(app)) return null;
        if (bt == null) bt = new TwBluetooth(app);
        return bt;
    }

    /** The phones (search, pairing, connecting) go through the unit's Bluetooth module. */
    public boolean hasPhoneModule() { return module() != null; }

    /**
     * True when the music goes through the module too. Not while the factory Bluetooth app is there: it owns the module's
     * music and the unit's sound, and its own keys and media session work. On the car the module's "previous" (20, 3) and the
     * "Bluetooth is the source" message (40465, 192, 8) sent past that app left the unit without music, USB included.
     */
    public boolean hasOwnBluetooth() { return !factoryBluetooth() && module() != null; }

    private Boolean factoryBt;

    private synchronized boolean factoryBluetooth() {
        if (factoryBt == null) {
            try {
                app.getPackageManager().getPackageInfo(btPackage(), 0);
                factoryBt = true;
            } catch (android.content.pm.PackageManager.NameNotFoundException e) {
                factoryBt = false;
            }
        }
        return factoryBt;
    }

    private TwService(Context c) {
        app = c;
        radio = TwRadio.get(c);
    }

    // ---- UnitBackend ---------------------------------------------------------------------------

    @Override
    public boolean available() { return radio.available() && radio.listen(); }

    @Override
    public String error() { return radio.error(); }

    /** True while the radio is the unit's audio source. */
    public boolean radioIsSource() { return radio.isRadioSource(); }

    /** The unit switched to another audio source (not known yet: false). */
    public boolean radioLostToOther() { return radio.sourceKnown() && !radio.isRadioSource(); }

    @Override
    public void claimForMedia() {
        if (radio.isRadioSource()) radio.exitRadio();
    }

    @Override
    public void enterRadio() { radio.enterRadio(); }

    @Override
    public void exitRadio() { radio.exitRadio(); }

    @Override
    public int radioFreq() { return radio.isAm() ? 0 : radio.freq(); }

    @Override
    public String radioName() { return radio.name(); }

    @Override
    public String radioText() { return radio.text(); }

    @Override
    public boolean radioSeeking() { return false; }

    @Override
    public void radioTune(int f) { radio.tune(f); }

    @Override
    public void radioSeek(boolean up) { radio.seek(up); }

    @Override
    public void radioLocal(boolean on) {}

    @Override
    public void radioRds(boolean on) {}

    /** The radio's own search stores into its presets (overwriting them): never used. */
    @Override
    public boolean radioSearch() { return false; }

    @Override
    public int[] radioStations() { return null; }

    @Override
    public void enterBluetooth() { TwBluetooth b = module(); if (b != null) b.enter(); }

    @Override
    public void exitBluetooth() { TwBluetooth b = module(); if (b != null) b.exit(); }

    @Override
    public String[] btSong() { TwBluetooth b = module(); return b != null ? b.song() : null; }

    @Override
    public int btPlaying() { TwBluetooth b = module(); return b != null ? b.playing() : -1; }

    @Override
    public long btDurationMs() { TwBluetooth b = module(); return b != null ? b.lengthMs() : 0; }

    @Override
    public long btPositionMs() { TwBluetooth b = module(); return b != null ? b.positionMs() : -1; }

    @Override
    public void btPlayPause() { TwBluetooth b = module(); if (b != null) b.playPause(); }

    @Override
    public void btPlay() { TwBluetooth b = module(); if (b != null) b.play(); }

    @Override
    public void btNext() { TwBluetooth b = module(); if (b != null) b.next(); }

    @Override
    public void btPrevious() { TwBluetooth b = module(); if (b != null) b.previous(); }

    @Override
    public void btPowerOn() {}

    @Override
    public void btConnect(String address, String name) { TwBluetooth b = module(); if (b != null) b.connect(address); }

    @Override
    public String[] btPhone() { TwBluetooth b = module(); return b != null ? b.phone() : null; }

    @Override
    public String appOnTop() { return null; }

    @Override
    public String radioPackage() { return null; }

    @Override
    public String btPackage() { return "com.tw.bt"; }

    @Override
    public String describe() {
        TwBluetooth b = module();
        return "  radio: open=" + radio.isOpen() + " freq=" + radio.freq() + " band=" + radio.band() + " source=" + radio.isRadioSource()
                + " commands=" + allowed() + (radio.error() != null ? " (" + radio.error() + ")" : "") + "\n"
                + (b != null ? b.describe() : "  bluetooth: the factory app's media session\n");
    }
}
