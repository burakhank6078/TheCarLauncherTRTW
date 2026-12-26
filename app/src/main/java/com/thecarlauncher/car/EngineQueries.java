package com.thecarlauncher.car;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What the Engine pages ask an ELM327 beyond the usual Mode 01 values, without Android so it can be tested: the stored
 * fault codes (Mode 03, reading only) and a short fixed list of read requests (service 22) that other VAG diesels are said
 * to answer with their particulate filter values. Nobody has confirmed those numbers for this car, so their replies are
 * only shown and recorded raw, never turned into grams or percent. The numbers come from the public notes of
 * SaulGoodman1337/Golf7_GTD_Torque_Custom_PIDS and the OBDb project.
 */
public final class EngineQueries {
    public static final String FAULTS = "03";
    /** Talk to the engine control unit alone, and back to every unit (what the adapter does after a reset). */
    public static final String TO_ENGINE = "ATSH7E0", TO_ALL = "ATSH7DF";

    /** {request, English name}. All of them are reads in the control unit's normal mode; no other session is opened. */
    public static final String[][] DPF = {
            {"221ABE", "Soot, measured"},
            {"222609", "Soot, calculated"},
            {"221ABA", "Distance since regeneration"},
            {"221AC3", "Time since regeneration"},
            {"221AD4", "Regeneration state"},
            {"221AC9", "Interrupted regenerations"},
            {"2211B2", "Temperature before the filter"},
            {"2210F9", "Temperature after the filter"},
            {"221ABD", "Ash"},
            {"221ABF", "Ash limit"},
    };
    /** Standard Mode 01 blocks about the exhaust, recorded raw when the car lists them. */
    static final int[] STANDARD = {0x78, 0x7A, 0x7B, 0x7C};

    public static final int FUEL_AUTO = 0, FUEL_PETROL = 1, FUEL_DIESEL = 2;

    private EngineQueries() {}

    /** True only for the exact requests above. */
    static boolean allowed(String cmd) {
        if (FAULTS.equals(cmd) || TO_ENGINE.equals(cmd) || TO_ALL.equals(cmd)) return true;
        for (String[] q : DPF) if (q[0].equals(cmd)) return true;
        return false;
    }

    /**
     * The adapter's answers to ATDP (in words, which copies of the chip write differently) and ATDPN (the number, "A6"): only
     * on this kind of bus, 11 bit CAN at 500 kbit/s, do the engine's address and the requests above mean anything.
     */
    static boolean isRightBus(String words, String number) {
        String n = Elm327Protocol.clean(number);
        if (n.startsWith("ATDPN")) n = n.substring(5); // the echo
        if (n.matches("A?[1-9A-C]")) return n.endsWith("6");
        return Elm327Protocol.clean(words).matches(".*CAN11/500.*");
    }

    /**
     * The messages in a reply (headers off), as hex. A long one comes in numbered lines after its length ("00B", "0:4178...",
     * "1:..."); it is put together and cut to its length. An incomplete one, or two mixed together, is left out.
     */
    static List<String> messages(String reply) {
        List<String> out = new ArrayList<>();
        if (reply == null) return out;
        StringBuilder longOne = null;
        int length = 0, next = 0;
        boolean broken = false;
        for (String raw : reply.toUpperCase(Locale.US).split("[\\r\\n>]")) {
            String l = raw.replaceAll("[^\\x21-\\x7E]", "").replace("SEARCHING...", "");
            // an adapter that shows the headers although told not to: "7E8" and the number of bytes in front of a short message
            if (l.matches("7E[89A-F]0[1-7]([0-9A-F]{2})+")) {
                int n = l.charAt(4) - '0';
                if (l.length() >= 5 + n * 2) l = l.substring(5, 5 + n * 2);
            }
            if (l.matches("[0-9A-F]{3}")) {
                if (longOne != null) broken = true; // two units answer at once: the lines cannot be told apart
                longOne = new StringBuilder();
                length = Integer.parseInt(l, 16);
                next = 0;
            } else if (l.matches("[0-9A-F]:[0-9A-F]+")) {
                if (longOne == null || Character.digit(l.charAt(0), 16) != next % 16) broken = true;
                else longOne.append(l.substring(2));
                next++;
            } else if (l.length() >= 2 && l.length() % 2 == 0 && l.matches("[0-9A-F]+")) {
                out.add(l);
            }
        }
        if (!broken && longOne != null && longOne.length() >= length * 2) out.add(longOne.substring(0, length * 2));
        return out;
    }

    static int[] bytes(String hex) {
        int[] a = new int[hex.length() / 2];
        for (int i = 0; i < a.length; i++) a[i] = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        return a;
    }

    /** The data of the reply to a service 22 request ("62" + number + data), as hex, or null when it was not answered. */
    static String data(String request, String reply) {
        String tag = "62" + request.substring(2);
        for (String m : messages(reply)) if (m.startsWith(tag) && m.length() > tag.length()) return m.substring(tag.length());
        return null;
    }

    /** The reason the control unit gave for refusing ("31"), or null. "78" only means "wait". */
    static String refusal(String reply) {
        for (String m : messages(reply)) if (m.length() == 6 && m.startsWith("7F22") && !m.endsWith("78")) return m.substring(4);
        return null;
    }

    /** The fault codes in the reply to Mode 03 ("P0401"); empty when the car has none, null when nothing answered. */
    static List<String> faults(String reply) {
        List<String> out = null;
        for (String m : messages(reply)) {
            if (!m.startsWith("43")) continue;
            if (out == null) out = new ArrayList<>();
            int[] b = bytes(m.substring(2));
            // on CAN the first byte is the number of codes, older buses send the codes straight away
            for (int i = b.length % 2; i + 1 < b.length; i += 2) {
                if (b[i] == 0 && b[i + 1] == 0) continue;
                String code = String.format(Locale.US, "%c%X%X%02X", "PCBU".charAt(b[i] >> 6), (b[i] >> 4) & 3, b[i] & 15, b[i + 1]);
                if (!out.contains(code)) out.add(code);
            }
        }
        return out;
    }

    /** The hottest of the exhaust sensors in the reply to 0178, degrees C: a byte saying which of four are there, then each. */
    static double exhaust(String reply) {
        double best = Double.NaN;
        for (String m : messages(reply)) {
            if (!m.startsWith("4178")) continue;
            int[] b = bytes(m.substring(4));
            for (int i = 0; i < 4 && b.length > 2 + i * 2; i++) {
                if ((b[0] & (1 << i)) == 0) continue;
                double t = (b[1 + i * 2] * 256 + b[2 + i * 2]) / 10.0 - 40;
                if (Double.isNaN(best) || t > best) best = t;
            }
        }
        return best;
    }

    /** First byte of 0101 from any unit that answers: 128 or more when the warning lamp is on. NaN without an answer. */
    static double lamp(String reply) {
        double best = Double.NaN;
        for (String m : messages(reply)) {
            if (!m.startsWith("4101") || m.length() < 6) continue;
            int a = bytes(m.substring(4))[0];
            if (Double.isNaN(best) || a > best) best = a;
        }
        return best;
    }

    /** The pressure the turbo adds in bar: manifold minus outside air (kPa); sea level when the car does not give the latter. */
    public static double boost(double manifold, double outside) {
        return (manifold - (Double.isNaN(outside) ? 101.3 : outside)) / 100;
    }

    /** 0 cold, 1 warming up, 2 warm, -1 not known. The oil says it best; the coolant, which warms sooner, is the fallback. */
    public static int warmth(double oil, double coolant) {
        double t = Double.isNaN(oil) ? coolant : oil;
        if (Double.isNaN(t)) return -1;
        return t < 50 ? 0 : t < 80 ? 1 : 2;
    }

    /** The fuel in the car's answer to 0151: diesel (also as part of a hybrid), petrol, or not told. */
    static int fuel(double code) {
        if (code == 4 || code == 19 || code == 23) return FUEL_DIESEL;
        return code == 1 || code == 17 ? FUEL_PETROL : FUEL_AUTO;
    }
}
