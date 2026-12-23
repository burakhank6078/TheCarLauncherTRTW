package com.thecarlauncher.car;

import static org.junit.Assert.assertEquals;

import com.thecarlauncher.car.StartStopLogic.Action;

import org.junit.Test;

public class StartStopLogicTest {
    private final StartStopLogic l = new StartStopLogic();
    private long now = 1000;

    /** Steps every two seconds, like the poll, until something happens; NONE after a minute. */
    private Action run(int ign, boolean running, Boolean on) {
        for (int i = 0; i < 30; i++) {
            Action a = l.step(now += 2000, true, ign, running, on);
            if (a != Action.NONE) return a;
        }
        return Action.NONE;
    }

    private void switchOff() {
        assertEquals(Action.ASK, run(1, true, null));
        assertEquals(Action.SEND_OFF, run(1, true, true));
        assertEquals(Action.ASK, run(1, true, true));
        assertEquals(Action.TURNED_OFF, run(1, true, false));
    }

    @Test
    public void switchedOffOnceAndChecked() {
        switchOff();
        // the driver switches it back on, or the engine stops and starts by itself: left alone
        assertEquals(Action.NONE, run(1, true, true));
        assertEquals(Action.NONE, run(1, false, true));
        assertEquals(Action.NONE, run(1, true, true));
    }

    @Test
    public void againAfterTheIgnitionWasOff() {
        switchOff();
        assertEquals(Action.NONE, run(0, false, null));
        switchOff();
    }

    @Test
    public void againAfterTheUnitSlept() {
        switchOff();
        now += 3600000;
        switchOff();
    }

    @Test
    public void alreadyOffSendsNothing() {
        assertEquals(Action.ASK, run(1, true, null));
        assertEquals(Action.ALREADY_OFF, run(1, true, false));
        assertEquals(Action.NONE, run(1, true, true));
    }

    @Test
    public void noAnswerSendsNothing() {
        for (int i = 0; i < StartStopLogic.TRIES; i++) assertEquals(Action.ASK, run(1, true, null));
        assertEquals(Action.NO_ANSWER, run(1, true, null));
        assertEquals(Action.NONE, run(1, true, true));
    }

    @Test
    public void refusedIsNotRepeated() {
        assertEquals(Action.ASK, run(1, true, null));
        assertEquals(Action.SEND_OFF, run(1, true, true));
        assertEquals(Action.ASK, run(1, true, true));
        assertEquals(Action.REFUSED, run(1, true, true));
        assertEquals(Action.NONE, run(1, true, true));
    }

    @Test
    public void nothingIsSentWhileTheEngineStands() {
        assertEquals(Action.NONE, run(1, false, true));
        assertEquals(Action.ASK, run(1, true, null));
        assertEquals(Action.NONE, l.step(now += 2000, true, 1, false, true));
        assertEquals(Action.NONE, run(1, false, true));
    }

    @Test
    public void switchedOffInSetupDoesNothing() {
        for (int i = 0; i < 30; i++) assertEquals(Action.NONE, l.step(now += 2000, false, 1, true, true));
    }
}
