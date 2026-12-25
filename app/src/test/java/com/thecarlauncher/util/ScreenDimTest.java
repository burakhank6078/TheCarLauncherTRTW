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
    public void everyStepIsDarker() {
        for (int p = 100; p > ScreenDim.MIN; p -= 10) assertTrue(ScreenDim.alpha(p - 10) > ScreenDim.alpha(p));
    }
}
