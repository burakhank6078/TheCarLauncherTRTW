package com.thecarlauncher.media;

/**
 * Where a Bluetooth song is, when the app that plays it reports that badly: never, always the same number, or still the
 * last song's. The clock starts at 0 with each new song and runs while it plays; a report corrects it only when it is a
 * new one that can be right. Without Android, so it can be tested; all times are in ms on the same clock.
 */
final class SongClock {
    private static final long NEAR_MS = 2500, START_MS = 5000, OVER_MS = 3000;

    private String song;
    private long base, baseAt, lastPos = -1, lastAt = -1;
    private boolean playing, moving;

    /**
     * The position now.
     *
     * @param key      names the song (a change starts the clock again)
     * @param play     it is playing
     * @param pos      the position reported last, and at when; at 0 or pos below 0: never
     * @param duration the song's length, 0 when not known
     */
    long at(String key, boolean play, long pos, long at, long duration, long now) {
        boolean reported = at > 0 && pos >= 0;
        if (!key.equals(song)) {
            boolean first = song == null;
            song = key;
            base = 0;
            baseAt = now;
            playing = play;
            if (reported) {
                long p = pos + (play ? Math.max(0, now - at) : 0);
                // The launcher has just started: the report is all there is. Later one from before the change is the old song's,
                // unless it is a moment old and near the start.
                if (first ? duration <= 0 || p <= duration : now - at <= NEAR_MS && pos < START_MS) base = p;
                lastPos = pos;
                lastAt = at;
            }
            return base;
        }
        if (playing) base += Math.max(0, now - baseAt);
        baseAt = now;
        playing = play;
        if (reported && at != lastAt) {
            boolean same = pos == lastPos;
            if (!same && pos > 0 && lastPos > 0) moving = true; // this app does keep count: a repeated number is then meant
            if (!same || moving) base = pos + (play ? Math.max(0, now - at) : 0);
            lastPos = pos;
            lastAt = at;
        }
        return base;
    }

    /** Some apps give the length in seconds: what to multiply their times with. No song lasts under ten seconds. */
    static long unit(long duration) { return duration > 0 && duration < 10_000 ? 1000 : 1; }

    /** The song has run past the length given: that length belongs to another song. */
    static boolean pastEnd(long position, long duration) { return duration > 0 && position > duration + OVER_MS; }

    /** The unit's module writes "artist-#album" in one text. */
    static String artist(String a) {
        int cut = a == null ? -1 : a.lastIndexOf("-#");
        return cut < 0 ? a : a.substring(0, cut).trim();
    }
}
