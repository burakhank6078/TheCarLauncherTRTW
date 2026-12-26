package com.thecarlauncher.car;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class EngineQueriesTest {
    @Test
    public void onlyTheListedReadsPassAndNothingThatWritesClearsOrStarts() {
        for (String[] q : EngineQueries.DPF) {
            assertTrue(q[0], q[0].matches("22[0-9A-F]{4}"));
            assertTrue(q[0], Elm327Protocol.allowed(q[0]));
        }
        for (String ok : new String[]{"03", "ATSH7E0", "ATSH7DF"}) assertTrue(ok, Elm327Protocol.allowed(ok));
        for (String no : new String[]{"04", "14FFFFFF", "1003", "1101", "2701", "2E1ABE00", "31010471", "3E00", "22114F", "221ABE00", "22", "ATSH7E1", "ATSH710"}) {
            assertFalse(no, Elm327Protocol.allowed(no));
        }
    }

    @Test
    public void onlyTheElevenBitFastCanBusIsAccepted() {
        assertTrue(EngineQueries.isRightBus("AUTO, ISO 15765-4 (CAN 11/500)\r\r", null));
        assertFalse(EngineQueries.isRightBus("AUTO, ISO 15765-4 (CAN 29/500)", null));
        assertFalse(EngineQueries.isRightBus("AUTO", null));
        assertFalse(EngineQueries.isRightBus(null, null));
        assertTrue(EngineQueries.isRightBus("AUTO", "A6\r"));            // the number decides when there is one
        assertFalse(EngineQueries.isRightBus("AUTO, ISO 15765-4 (CAN 11/500)", "A7"));
        assertFalse(EngineQueries.isRightBus("AUTO", "A0"));
        assertTrue(EngineQueries.isRightBus("ISO 15765-4 (CAN 11/500)", "?"));
    }

    @Test
    public void copiesOfTheChipWithZeroBytesOrHeadersAreUnderstood() {
        assertTrue(EngineQueries.faults("\u00004300\r\r").isEmpty());
        assertTrue(EngineQueries.faults("7E8 02 43 00 00 00 00 00 00\r").isEmpty());
        assertEquals(java.util.Arrays.asList("P0401"), EngineQueries.faults("7E8044301040100\r"));
        assertEquals("01F4", EngineQueries.data("221ABE", "7E805621ABE01F4AAAA\r"));
    }

    @Test
    public void theDataOfAReadIsKeptAsItCame() {
        assertEquals("01F4", EngineQueries.data("221ABE", "62 1A BE 01 F4 \r\r"));
        assertEquals("01F4", EngineQueries.data("221ABE", "7F2278\r621ABE01F4\r")); // "wait" first
        assertNull(EngineQueries.data("221ABE", "62260901F4"));
        assertNull(EngineQueries.data("221ABE", "NO DATA\r"));
        assertNull(EngineQueries.data("221ABE", null));
        assertEquals("31", EngineQueries.refusal("7F 22 31\r"));
        assertNull(EngineQueries.refusal("7F2278\r"));
        assertNull(EngineQueries.refusal("NO DATA"));
    }

    @Test
    public void faultCodesAreReadOnCanAndOnOlderBuses() {
        assertEquals(Arrays.asList("P0401", "P2002"), EngineQueries.faults("43 02 04 01 20 02\r"));
        assertEquals(Collections.<String>emptyList(), EngineQueries.faults("4300\r4300\r"));
        assertEquals(Arrays.asList("P0401", "U0100"), EngineQueries.faults("430104 01\r4301C100\r")); // two units
        assertEquals(Collections.singletonList("P0143"), EngineQueries.faults("43 01 43 00 00 00 00\r"));
        assertEquals(Arrays.asList("P0401", "P0402", "P0403", "P0404"),
                EngineQueries.faults("00A\r0:430404010402\r1:04030404AAAAAA\r"));
        assertNull(EngineQueries.faults("NO DATA\r"));
    }

    @Test
    public void aLongReplyThatIsIncompleteOrMixedIsLeftOut() {
        assertTrue(EngineQueries.messages("00A\r0:430404010402\r").isEmpty());
        assertTrue(EngineQueries.messages("00A\r0:430404010402\r2:04030404AAAAAA\r").isEmpty());
        assertTrue(EngineQueries.messages("00A\r00A\r0:430404010402\r0:430404010402\r").isEmpty());
        assertTrue(EngineQueries.messages("SEARCHING...\rUNABLE TO CONNECT\r").isEmpty());
        assertTrue(EngineQueries.messages("?").isEmpty());
    }

    @Test
    public void theEnginePagesValues() {
        // sensors 1 and 2 of four: 240.0 and 310.0 degrees
        assertEquals(310.0, Elm327Protocol.read(Elm327Protocol.EXHAUST, "00B\r0:4178030AF00D\r1:AC00000000AAAA\r"), 0.01);
        assertTrue(Double.isNaN(Elm327Protocol.read(Elm327Protocol.EXHAUST, "NO DATA")));
        assertEquals(129.0, Elm327Protocol.read(Elm327Protocol.LAMP, "410100070000\r410181076504\r"), 0.01);
        assertEquals(0.0, Elm327Protocol.read(Elm327Protocol.LAMP, "410100070000\r"), 0.01);
        assertTrue(Double.isNaN(Elm327Protocol.read(Elm327Protocol.LAMP, "NO DATA")));
        assertEquals(200.0, Elm327Protocol.read(Elm327Protocol.MANIFOLD, "410BC8\r"), 0.01);
        assertEquals(1.0, EngineQueries.boost(200, 100), 0.001);
        assertEquals(0.987, EngineQueries.boost(200, Double.NaN), 0.001);
        assertEquals(300.0, Elm327Protocol.read(Elm327Protocol.CATALYST, "413C0D48\r"), 0.01);
        assertEquals(83.0, Elm327Protocol.read(Elm327Protocol.COOLANT, "41057B\r"), 0.01);
    }

    @Test
    public void warmthGoesByTheOilAndFallsBackToTheCoolant() {
        assertEquals(0, EngineQueries.warmth(20, 85));
        assertEquals(1, EngineQueries.warmth(60, 90));
        assertEquals(2, EngineQueries.warmth(Double.NaN, 90));
        assertEquals(-1, EngineQueries.warmth(Double.NaN, Double.NaN));
    }

    @Test
    public void theCarsFuelCode() {
        assertEquals(EngineQueries.FUEL_DIESEL, EngineQueries.fuel(4));
        assertEquals(EngineQueries.FUEL_PETROL, EngineQueries.fuel(1));
        assertEquals(EngineQueries.FUEL_AUTO, EngineQueries.fuel(0));
        assertEquals(EngineQueries.FUEL_AUTO, EngineQueries.fuel(Double.NaN));
    }
}
