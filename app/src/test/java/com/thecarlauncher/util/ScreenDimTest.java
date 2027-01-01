package com.thecarlauncher.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScreenDimTest {
    @Test
    public void fullBrightnessHasNoLayer() {
        assertEquals(0f, ScreenDim.alpha(100), 0f);
        assertEquals(0f, ScreenDim.alpha(150), 0f);
    }

    @Test
    public void neverSoDarkThatTouchesAreDropped() {
        assertEquals(ScreenDim.MAX_ALPHA, ScreenDim.alpha(ScreenDim.MIN), 0.001f);
        assertEquals(ScreenDim.MAX_ALPHA, ScreenDim.alpha(0), 0.001f);
        assertTrue(ScreenDim.MAX_ALPHA < 0.8f);
    }

    @Test
    public void theWaitIsSeparateForOnAndOff() {
        DayNight.Core c = new DayNight.Core();
        assertTrue(c.step(0, 1, 0, 10_000));          // at once
        assertTrue(!c.step(1000, 0, 0, 10_000));
        assertTrue(!c.step(10_900, 0, 0, 10_000));
        assertTrue(c.step(11_000, 0, 0, 10_000));
        assertTrue(!c.night);
    }

    @Test
    public void theChangeIsGradualAndEndsAtTheValue() {
        assertEquals(0.2f, ScreenDim.fade(0.2f, 0.6f, 0, 1000), 0.001f);
        assertEquals(0.4f, ScreenDim.fade(0.2f, 0.6f, 500, 1000), 0.001f);
        assertEquals(0.6f, ScreenDim.fade(0.2f, 0.6f, 1000, 1000), 0f);
        assertEquals(0.6f, ScreenDim.fade(0.2f, 0.6f, 0, 0), 0f);
    }

    @Test
    public void everyStepIsDarker() {
        for (int p = 100; p > ScreenDim.MIN; p -= 10) assertTrue(ScreenDim.alpha(p - 10) > ScreenDim.alpha(p));
    }
}
