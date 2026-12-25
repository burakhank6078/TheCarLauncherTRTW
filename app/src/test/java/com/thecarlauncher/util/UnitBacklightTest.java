package com.thecarlauncher.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UnitBacklightTest {
    private static int both(int day, int night) { return night << 8 | day; }

    @Test
    public void nothingIsSentBeforeTheUnitAnswers() {
        UnitBacklight.Core c = new UnitBacklight.Core();
        assertEquals(-1, c.begin(false, 50));
        assertNull(c.report(0, 0)); // an empty answer counts as none
        assertNull(c.report(255, both(80, 30)));
        assertFalse(c.known());
    }

    @Test
    public void readsTheReport() {
        UnitBacklight.Core c = new UnitBacklight.Core();
        c.report(1, 0x1E50);
        assertEquals(80, c.value(false));
        assertEquals(30, c.value(true));
        assertTrue(c.nightMode);
        assertEquals(100, c.max());
        c.report(0, both(200, 30));
        assertEquals(255, c.max());
    }

    @Test
    public void aChangeThatArrivesIsKept() {
        UnitBacklight.Core c = new UnitBacklight.Core();
        c.report(0, both(80, 30));
        assertEquals(70, c.begin(false, 70));
        assertEquals(70, c.value(false));
        assertEquals(0, c.slot(false));
        assertNull(c.report(0, both(80, 30))); // still the old one: wait
        assertEquals(60, c.begin(false, 60)); // pressed again meanwhile
        assertNull(c.report(0, both(60, 30)));
        assertEquals(0, c.order);
        assertFalse(c.settle());
        assertFalse(c.refused);
    }

    @Test
    public void theOtherOrderIsLearnedAndPutRight() {
        UnitBacklight.Core c = new UnitBacklight.Core();
        c.report(0, both(80, 30));
        c.begin(false, 70);
        assertArrayEquals(new int[]{0, 30, 1, 70}, c.report(0, both(80, 70)));
        assertEquals(1, c.order);
        assertNull(c.report(0, both(70, 30)));
        assertFalse(c.settle());
        assertEquals(0, c.slot(true));
    }

    @Test
    public void aUnitThatDoesNotFollowIsNoticed() {
        UnitBacklight.Core c = new UnitBacklight.Core();
        c.report(0, both(80, 30));
        c.begin(true, 40);
        c.report(0, both(80, 30));
        assertTrue(c.settle());
        assertTrue(c.refused);
        assertEquals(30, c.value(true));
    }
}
