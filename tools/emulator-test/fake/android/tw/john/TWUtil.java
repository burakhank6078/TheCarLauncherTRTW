package android.tw.john;

import android.os.Handler;
import android.os.Message;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A pretend TW (TopWay) unit for the emulator test: car box, radio tuner and Bluetooth module. It is copied into the
 * debug build by .github/workflows/emulator-test.yml only and is never part of a release.
 */
public class TWUtil {
    public static class TWObject {
        public Object obj3, obj4;
        TWObject(Object a, Object b) { obj3 = a; obj4 = b; }
    }

    /** Everything written to the unit: "module:what,arg1,arg2[ hex]". */
    public static final List<String> WRITES = Collections.synchronizedList(new ArrayList<String>());
    /** How many objects have a module open now, and the most there ever were. */
    public static final Map<Integer, Integer> OPEN = new HashMap<>(), MAX_OPEN = new HashMap<>();
    private static final Map<Integer, List<Handler>> HANDLERS = new HashMap<>();
    private static final int[] PRESETS = {8890, 9000, 9240, 9560, 9890, 10230};
    private static final String[] NAMES = {"TRT FM", "RADYO D", "POWER", "KRAL FM", "METRO", "NTV RADYO"};

    private static int band = 0, slot = 0, freq = 8890, source = 0;
    private static boolean playing = true;
    private static int song = 0;

    /** Handlers by the object they came in with: a closed one gets nothing more, and the car's module sends an id only to who opened it. */
    private static final Map<Handler, TWUtil> OWNER = new HashMap<>();
    /** The sound processor (PT2313): one byte a parameter. Off = the unit does not answer to it. */
    public static final byte[] SOUND = new byte[40];
    public static volatile boolean sound = true;
    static {
        SOUND[0] = 5; // rock
        SOUND[6] = SOUND[7] = 9;
        for (int i = 11; i < 23; i++) SOUND[i] = (byte) (i < 15 ? 9 : i < 19 ? 7 : 6);
    }
    /** Backlight by day and by night, in percent. */
    public static int day = 80, night = 30;

    private final int module;
    private short[] ids = {};
    private boolean isOpen;

    public TWUtil() { this(0); }
    public TWUtil(int module) { this.module = module; }

    public int open(short[] ids) {
        synchronized (OPEN) {
            int n = (OPEN.containsKey(module) ? OPEN.get(module) : 0) + 1;
            OPEN.put(module, n);
            if (!MAX_OPEN.containsKey(module) || MAX_OPEN.get(module) < n) MAX_OPEN.put(module, n);
        }
        isOpen = true;
        this.ids = ids;
        return 0;
    }

    public int open(short[] ids, int baud) { return open(ids); }
    public void start() {}
    public void stop() {}

    public void close() {
        if (!isOpen) return;
        isOpen = false;
        synchronized (OPEN) { OPEN.put(module, OPEN.get(module) - 1); }
        synchronized (HANDLERS) {
            List<Handler> l = HANDLERS.get(module);
            if (l != null) for (int i = l.size() - 1; i >= 0; i--) if (OWNER.get(l.get(i)) == this) l.remove(i);
        }
    }

    public void addHandler(String name, Handler h) {
        synchronized (HANDLERS) {
            if (!HANDLERS.containsKey(module)) HANDLERS.put(module, new ArrayList<Handler>());
            HANDLERS.get(module).add(h);
            OWNER.put(h, this);
        }
    }

    public static void send(int module, int what, int a1, int a2, Object obj) {
        synchronized (HANDLERS) {
            List<Handler> l = HANDLERS.get(module);
            if (l != null) for (Handler h : l) if (OWNER.get(h).takes(what)) h.sendMessage(Message.obtain(h, what, a1, a2, obj));
        }
    }

    private boolean takes(int what) {
        if (!isOpen) return false;
        if (module != 0) return true;
        for (short id : ids) if ((id & 0xFFFF) == (what & 0xFFFF)) return true;
        return false;
    }

    public static void frame(int nr, int... b) {
        byte[] d = new byte[b.length];
        for (int i = 0; i < d.length; i++) d[i] = (byte) b[i];
        send(0, 0x501, nr, d.length, d);
    }

    public int write(int what) { return write(what, -1, -1, null); }
    public int write(int what, int a1) { return write(what, a1, -1, null); }
    public int write(int what, int a1, int a2) { return write(what, a1, a2, null); }
    public int write(int what, int a1, int a2, Object o, Object o2) { return write(what, a1, a2, o); }

    public int write(int what, int a1, int a2, Object o) {
        StringBuilder sb = new StringBuilder().append(module).append(':').append(what).append(',').append(a1).append(',').append(a2);
        if (o instanceof byte[]) {
            sb.append(' ');
            for (byte x : (byte[]) o) sb.append(String.format("%02X", x));
        }
        WRITES.add(sb.toString());
        Log.i("FAKE_TW", "write " + sb);
        if (module == 0 && (what == 257 || what == 266)) sound(what, a1, a2);
        else if (module == 0) car(what, a1, o);
        else if (module == 1) radio(what, a1, a2);
        else if (module == 8) bluetooth(what, a1);
        return 0;
    }

    private static void sound(int what, int a1, int a2) {
        if (!sound) return;
        if (what == 266) send(0, 266, 0, 0, "T13.1.1-300-114-A6939D-2");
        else if (a1 == 255) send(0, 257, 0, 0, SOUND.clone());
        else SOUND[a1] = (byte) a2;
    }

    private static void car(int what, int a1, Object o) {
        if (what != 0x501 || !(o instanceof byte[])) return;
        byte[] b = (byte[]) o;
        int f = a1 == 10 && b.length > 1 ? b[1] & 0xFF : a1 == 106 && b.length > 2 ? b[2] & 0xFF : -1;
        if (f == 104) frame(104, 0xFF, 0xFF, 0xFF, 0x2D, 40, 20, 60, 10, 5);
        else if (f == 103) frame(103, 0xFF, 3, 5, 40, 60, 3, 70);
        else if (f == 102) frame(102, 0xFF, 2, 80, 3, 4, 1, 20, 40, 60, 80);
        else if (f == 100) frame(100, 0xFF, 0xFF, 0xA0, 0x74);
        else if (f == 105) frame(105, 0xE0, 0xE0, 0xA0, 0x40);
        else if (f == 30) frame(30, 0x00, 0x58, 0x00, 0x78, 0x00, 0x2A, 0x00, 0x05, 0x00, 0x00);
    }

    private static void station() {
        send(1, 1025, 2, freq, null);
        send(1, 1025, 5, band, null);
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i] == freq) {
                slot = i;
                send(1, 1025, 4, i, null);
                send(1, 1028, 0, 0, NAMES[i]);
                send(1, 1029, 0, 0, NAMES[i] + " - test yayını");
            }
        }
    }

    private static void radio(int what, int a1, int a2) {
        if (what == 516) {
            if (a1 == 0) day = a2;
            else if (a1 == 1) night = a2;
            send(1, 516, 0, day | night << 8, null);
        } else if (what == 769) send(1, 769, source, 0, null);
        else if (what == 40448) source(a1);
        else if (what == 40465 && a1 == 192 && a2 == 129) source(3);
        else if (what == 1025 && a1 == 255) {
            station();
            for (int i = 0; i < PRESETS.length; i++) send(1, 1026, i, PRESETS[i], NAMES[i]);
        } else if (what == 1025 && a1 == 1) {
            freq = PRESETS[(slot + (a2 == 0 ? 1 : PRESETS.length - 1)) % PRESETS.length];
            station();
        } else if (what == 1025 && a1 == 5) {
            band = a2;
            if (band == 2) freq = 774;
            else if (freq < 2000) freq = PRESETS[0];
            station();
        } else if (what == 1026 && a1 == 255) {
            freq = a2;
            station();
        } else if (what == 1026 && a1 < PRESETS.length) {
            freq = PRESETS[a1];
            station();
        }
    }

    private static void source(int s) {
        source = s;
        send(1, 769, s, 0, null);
    }

    private static void track() {
        send(8, 55, 0, 0, new TWObject("Deneme Şarkısı " + (song + 1), "Test Sanatçısı-#Test Albümü"));
        send(8, 71, 42000, 215000, null);
    }

    private static void bluetooth(int what, int a1) {
        if (what == 8) send(8, 9, 4, 0, null);
        else if (what == 3 && a1 != 3) send(8, 4, 0, 0, new TWObject("112233445566", "Test Telefonu"));
        else if (what == 3) {
            send(8, 4, 1, 0, new TWObject("112233445566", "Test Telefonu"));
            send(8, 4, 2, 0, new TWObject("AABBCCDDEEFF", "İkinci Telefon"));
        } else if (what == 16) {
            send(8, 21, playing ? 1 : 0, 0, null);
            track();
        } else if (what == 20) {
            if (a1 == 0) playing = !playing;
            else song += a1 == 2 ? 1 : song > 0 ? -1 : 0;
            send(8, 21, playing ? 1 : 0, 0, null);
            track();
        } else if (what == 30) send(8, 31, 0, 0, new TWObject("CAR BT", null));
        else if (what == 28 && a1 == 255) {
            send(8, 29, 1, 0, new TWObject("665544332211", "Yeni Telefon"));
            send(8, 29, 0, 0, null);
        }
    }
}
