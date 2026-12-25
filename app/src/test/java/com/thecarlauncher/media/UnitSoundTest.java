package com.thecarlauncher.media;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

/** The sound processor's messages as read from the factory equalizer (not yet proven on the car). */
public class UnitSoundTest {
    private static byte[] report(int preset, int bass, int mid, int treble) {
        byte[] b = new byte[40];
        b[0] = (byte) preset;
        b[6] = b[7] = 9;
        for (int i = 0; i < 12; i++) b[11 + i] = (byte) (i < 4 ? bass : i < 8 ? mid : treble);
        return b;
    }

    private static UnitSound.Core core(byte[] report) {
        UnitSound.Core c = new UnitSound.Core();
        c.chip = 3;
        assertTrue(c.report(report));
        return c;
    }

    @Test
    public void theChipIsReadFromTheProtocolString() {
        assertEquals(3, UnitSound.Core.chip("T13.1.1-300-114-A6939D-2"));
        assertEquals(-1, UnitSound.Core.chip("T13.1.1"));
        assertEquals(-1, UnitSound.Core.chip(null));
    }

    @Test
    public void nothingIsSentBeforeAnAnswerOrToAnotherChip() {
        UnitSound.Core c = new UnitSound.Core();
        c.setTone(0, 3);
        c.preset(2);
        assertEquals(0, c.take().length);
        c.chip = 6;
        c.report(report(0, 7, 7, 7));
        c.setTone(0, 3);
        assertEquals(0, c.take().length);
    }

    @Test
    public void aSliderSetsItsFourBandsOnce() {
        UnitSound.Core c = core(report(0, 7, 7, 7));
        c.setTone(0, 2);
        c.setTone(0, 3); // dragged on: only the last place goes out
        assertArrayEquals(new int[]{11, 10, 12, 10, 13, 10, 14, 10}, c.take());
        assertEquals(0, c.take().length);
        assertEquals(3, c.tone(0));
        assertEquals(0, c.tone(1));
        c.setTone(2, 9); // the unit's scale ends at 7
        assertEquals(7, c.tone(2));
        assertArrayEquals(new int[]{19, 14, 20, 14, 21, 14, 22, 14}, c.take());
    }

    @Test
    public void fromAPresetTheUsersOwnComesFirst() {
        UnitSound.Core c = core(report(5, 10, 7, 7));
        c.setTone(0, 3); // as the preset has it, but the user's own bands may differ: sent all the same
        assertArrayEquals(new int[]{0, 0, 11, 10, 12, 10, 13, 10, 14, 10}, c.take());
    }

    @Test
    public void aPresetDropsBandsNotSentYet() {
        UnitSound.Core c = core(report(0, 7, 7, 7));
        c.setTone(1, -4);
        c.preset(3);
        assertArrayEquals(new int[]{0, 3}, c.take());
        c.preset(12);
        assertEquals(0, c.take().length);
    }

    @Test
    public void aChangeTheUnitDoesNotTakeFallsBackToItsOwnValue() {
        UnitSound.Core c = core(report(0, 7, 7, 7));
        c.put(UnitSound.BALANCE, 12);
        c.take();
        c.report(report(0, 7, 7, 7)); // still the old value
        assertEquals(12, c.get(UnitSound.BALANCE));
        assertTrue(c.settle());
        assertEquals(9, c.get(UnitSound.BALANCE));
        c.put(UnitSound.BALANCE, 12);
        c.take();
        byte[] b = report(0, 7, 7, 7);
        b[UnitSound.BALANCE] = 12;
        c.report(b);
        assertFalse(c.settle());
        assertEquals(12, c.get(UnitSound.BALANCE));
    }

    @Test
    public void onlyKnownParametersAndRangesPass() {
        UnitSound.Core c = core(report(0, 7, 7, 7));
        c.put(4, 1);
        c.put(UnitSound.FADER, 19);
        c.put(UnitSound.LOUDNESS, 3);
        c.put(96, 1);
        assertEquals(0, c.take().length);
        assertFalse(c.report(new byte[8]));
        byte[] odd = report(0, 7, 7, 7);
        Arrays.fill(odd, (byte) 120);
        assertFalse(c.report(odd));
    }
}
