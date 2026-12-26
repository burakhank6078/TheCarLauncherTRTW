package com.thecarlauncher.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The strip's message framing: 2E, type, length, data..., checksum = (type + length + data) XOR 0xFF. */
public class AmbientBleTest {
    @Test
    public void sessionStart() {
        // 0x81 + 1 + 1 = 0x83, XOR 0xFF = 0x7C
        assertArrayEquals(new byte[]{0x2E, (byte) 0x81, 0x01, 0x01, 0x7C}, AmbientBle.pack((byte) 0x81, (byte) 1));
    }

    @Test
    public void colourMessage() {
        byte[] m = AmbientBle.pack((byte) 0x8D, (byte) 1, (byte) 8, (byte) 255, (byte) 0, (byte) 0, (byte) 255, (byte) 0, (byte) 0);
        assertArrayEquals(new byte[]{0x2E, (byte) 0x8D, 0x08, 0x01, 0x08, (byte) 0xFF, 0x00, 0x00, (byte) 0xFF, 0x00, 0x00,
                (byte) (((0x8D + 8 + 1 + 8 + 255 + 255) & 0xFF) ^ 0xFF)}, m);
    }

    @Test
    public void pastelColoursAreStretchedToFullSaturationForTheStrip() {
        // "Blue (MIB)" 2D8CEB: darkest channel to 0, brightest to 255
        assertEquals(0x0080FF, AmbientBle.ledColor(0xFF2D8CEB, true));
        // "Lavender" B39DFF
        assertEquals(0x3900FF, AmbientBle.ledColor(0xFFB39DFF, true));
        // already saturated colours stay as they are
        assertEquals(0xFF0000, AmbientBle.ledColor(0xFFFF0000, true));
        assertEquals(0x00FF00, AmbientBle.ledColor(0xFF00FF00, true));
    }

    @Test
    public void whitesAndGreysAreLeftAlone() {
        assertEquals(0xFFE2B8, AmbientBle.ledColor(0xFFFFE2B8, true)); // warm white
        assertEquals(0xD8ECFF, AmbientBle.ledColor(0xFFD8ECFF, true)); // cool white
        assertEquals(0xF0F0F0, AmbientBle.ledColor(0xFFF0F0F0, true)); // white
        assertEquals(0xB8BEC8, AmbientBle.ledColor(0xFFB8BEC8, true)); // silver (almost grey)
        assertEquals(0x000000, AmbientBle.ledColor(0xFF000000, true));
    }

    @Test
    public void theVividSwitchSendsTheColourAsChosen() {
        assertEquals(0x2D8CEB, AmbientBle.ledColor(0xFF2D8CEB, false));
    }

    @Test
    public void oneColourAndOneLevelGoAsTheWholeStripForm() {
        java.util.List<byte[]> m = AmbientBle.messages(0xFFFF0000, 0xFFFF0000, 40, 40, true);
        assertEquals(3, m.size());
        assertArrayEquals(AmbientBle.pack((byte) 0x8D, (byte) 1, (byte) 8, (byte) 255, (byte) 0, (byte) 0, (byte) 255, (byte) 0, (byte) 0), m.get(0));
        assertArrayEquals(AmbientBle.pack((byte) 0x8D, (byte) 0, (byte) 0x48, (byte) 40, (byte) 40), m.get(1));
        assertArrayEquals(AmbientBle.pack((byte) 0x8D, (byte) 0, (byte) 0x40, (byte) 40, (byte) 40), m.get(2));
    }

    @Test
    public void twoColoursAndTwoLevelsGoAsTheTwoZoneForm() {
        // as the LAMP&FRGN app sends them: colours type 00, brightness 40 (lamp on, no uniform bit)
        java.util.List<byte[]> m = AmbientBle.messages(0xFFFF0000, 0xFF0000FF, 100, 20, true);
        assertArrayEquals(AmbientBle.pack((byte) 0x8D, (byte) 1, (byte) 0, (byte) 255, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 255), m.get(0));
        assertArrayEquals(AmbientBle.pack((byte) 0x8D, (byte) 0, (byte) 0x48, (byte) 20, (byte) 20), m.get(1));
        assertArrayEquals(AmbientBle.pack((byte) 0x8D, (byte) 0, (byte) 0x40, (byte) 100, (byte) 20), m.get(2));
    }

    @Test
    public void onlyWhatChangedIsSentAgain() {
        java.util.List<byte[]> a = AmbientBle.messages(0xFFFF0000, 0xFF0000FF, 4, 60, true);
        assertEquals(3, AmbientBle.changes(null, a).size());            // a new connection: everything
        assertEquals(0, AmbientBle.changes(a, AmbientBle.messages(0xFFFF0000, 0xFF0000FF, 4, 60, true)).size());
        // a new colour leaves the levels alone: no flash
        java.util.List<byte[]> c = AmbientBle.changes(a, AmbientBle.messages(0xFF00FF00, 0xFF0000FF, 4, 60, true));
        assertEquals(1, c.size());
        assertEquals(1, c.get(0)[3]);
        // the level of zone 1 goes by 0x40 alone, that of zone 2 by both, 0x40 last
        c = AmbientBle.changes(a, AmbientBle.messages(0xFFFF0000, 0xFF0000FF, 10, 60, true));
        assertEquals(1, c.size());
        assertEquals(0x40, c.get(0)[4]);
        c = AmbientBle.changes(a, AmbientBle.messages(0xFFFF0000, 0xFF0000FF, 4, 24, true));
        assertEquals(2, c.size());
        assertEquals(0x48, c.get(0)[4]);
        assertEquals(0x40, c.get(1)[4]);
    }

    @Test
    public void automationPerZone() {
        assertEquals(40, AmbientBle.zoneShare(100, 40, 1, 0));
        assertEquals(40, AmbientBle.zoneShare(100, 40, 2, 0));
        assertEquals(100, AmbientBle.zoneShare(100, 40, 1, 2));
        assertEquals(40, AmbientBle.zoneShare(100, 40, 2, 2));
        assertEquals(0, AmbientBle.zoneShare(100, 0, 1, 2)); // ignition off: both go dark
        assertEquals(70, AmbientBle.zoneShare(70, -1, 1, 0));
    }

    @Test
    public void lowestLevel() {
        byte[] m = AmbientBle.pack((byte) 0x8D, (byte) 0, (byte) 0x48, (byte) 1, (byte) 1);
        // sum = 0x8D + 4 + 0 + 0x48 + 1 + 1 = 0xDB, XOR 0xFF = 0x24
        assertArrayEquals(new byte[]{0x2E, (byte) 0x8D, 0x04, 0x00, 0x48, 0x01, 0x01, 0x24}, m);
    }

    @Test
    public void theAutomationsShareScalesALevelButNeverLeavesItAtZeroByAccident() {
        assertEquals(40, AmbientBle.shared(40, -1));   // no automation
        assertEquals(40, AmbientBle.shared(40, 100));
        assertEquals(20, AmbientBle.shared(40, 50));
        assertEquals(1, AmbientBle.shared(1, 50));     // a lit strip stays lit
        assertEquals(0, AmbientBle.shared(40, 0));     // only a share of 0 makes it dark
    }
}
