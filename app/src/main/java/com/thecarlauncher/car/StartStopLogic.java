package com.thecarlauncher.car;

/**
 * When start-stop is switched off by itself, kept apart from the unit's channel so it can be tested. Once per ignition: the
 * engine has to run for a few seconds, the car is asked for the state, and only a clear "on" is answered with one "off";
 * then the car is asked again. Nothing is sent on a guess, and nothing twice, so a driver who switches it back on keeps it.
 * While the engine stands (an automatic stop included) nothing is sent, because that could start it.
 */
public final class StartStopLogic {
    static final long RUNNING_MS = 5000, ANSWER_MS = 4000, SETTLE_MS = 1500, GAP_MS = 60000;
    static final int TRIES = 3;

    /** What the caller has to do: ASK forgets the last answer and asks the car, SEND_OFF sends the command, the rest only report. */
    public enum Action { NONE, ASK, SEND_OFF, ALREADY_OFF, TURNED_OFF, REFUSED, NO_ANSWER }

    private enum State { IDLE, ASKED, SENT, CHECKING, DONE }

    private State state = State.IDLE;
    private long runningSince = -1, at, lastStep = -1;
    private int tries;

    /**
     * One look, every couple of seconds. ignition: 1 on, 0 off, -1 not known; on: what the car answered since the last ASK,
     * null while it has not.
     */
    public Action step(long now, boolean enabled, int ignition, boolean running, Boolean on) {
        // A long gap means the unit slept: the ignition was off, even if nobody was awake to see it.
        boolean slept = lastStep >= 0 && now - lastStep > GAP_MS;
        lastStep = now;
        if (!enabled || ignition == 0 || slept) {
            reset();
            if (!enabled || ignition == 0) return Action.NONE;
        }
        if (!running) runningSince = -1;
        else if (runningSince < 0) runningSince = now;
        switch (state) {
            case IDLE:
                if (!running || now - runningSince < RUNNING_MS) return Action.NONE;
                tries = 0;
                return ask(now, State.ASKED);
            case ASKED:
                if (!running) {
                    state = State.IDLE;
                    return Action.NONE;
                }
                if (on == null) return again(now);
                if (!on) return done(Action.ALREADY_OFF);
                state = State.SENT;
                at = now;
                return Action.SEND_OFF;
            case SENT:
                if (now - at < SETTLE_MS) return Action.NONE;
                tries = 0;
                return ask(now, State.CHECKING);
            case CHECKING:
                if (on == null) return again(now);
                return done(on ? Action.REFUSED : Action.TURNED_OFF);
            default:
                return Action.NONE;
        }
    }

    private void reset() {
        state = State.IDLE;
        runningSince = -1;
    }

    private Action ask(long now, State next) {
        state = next;
        at = now;
        tries++;
        return Action.ASK;
    }

    private Action again(long now) {
        if (now - at < ANSWER_MS) return Action.NONE;
        return tries < TRIES ? ask(now, state) : done(Action.NO_ANSWER);
    }

    private Action done(Action a) {
        state = State.DONE;
        return a;
    }
}
