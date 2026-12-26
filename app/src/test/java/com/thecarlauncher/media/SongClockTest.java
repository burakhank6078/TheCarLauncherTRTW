package com.thecarlauncher.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SongClockTest {
    private final SongClock c = new SongClock();

    @Test
    public void withoutAnyReportItCountsFromTheSongsStart() {
        assertEquals(0, c.at("a", true, -1, 0, 0, 1000));
        assertEquals(5000, c.at("a", true, -1, 0, 0, 6000));
        assertEquals(0, c.at("b", true, -1, 0, 0, 8000));
        assertEquals(1000, c.at("b", true, -1, 0, 0, 9000));
    }

    @Test
    public void aPauseStopsIt() {
        c.at("a", true, -1, 0, 0, 1000);
        assertEquals(2000, c.at("a", false, -1, 0, 0, 3000));
        assertEquals(2000, c.at("a", false, -1, 0, 0, 9000));
        assertEquals(2000, c.at("a", true, -1, 0, 0, 10000));
        assertEquals(3000, c.at("a", true, -1, 0, 0, 11000));
    }

    @Test
    public void anAppThatAlwaysSaysZeroDoesNotHoldItBack() {
        c.at("a", true, 0, 1000, 200000, 1000);
        assertEquals(1000, c.at("a", true, 0, 2000, 200000, 2000));
        assertEquals(9000, c.at("a", true, 0, 10000, 200000, 10000));
        assertEquals(0, c.at("b", true, 0, 10000, 200000, 10500) - 500); // near the start, half a second old
    }

    @Test
    public void theLastSongsReportIsNotTheNewSongsPosition() {
        c.at("a", true, 100000, 1000, 200000, 1000);
        c.at("a", true, 190000, 91000, 200000, 91000);
        assertEquals(0, c.at("b", true, 199000, 100000, 180000, 100500));
        assertEquals(1000, c.at("b", true, 199000, 100000, 180000, 101500));
        assertEquals(2100, c.at("b", true, 2000, 102400, 180000, 102500)); // its own report
    }

    @Test
    public void goodReportsAreFollowedAlsoBackwards() {
        assertEquals(30500, c.at("a", true, 30000, 1000, 200000, 1500)); // launcher started in the middle of a song
        assertEquals(35000, c.at("a", true, 35000, 5000, 200000, 5000));
        assertEquals(1000, c.at("a", true, 1000, 6000, 200000, 6000));
        assertEquals(0, c.at("a", true, 0, 7000, 200000, 7000));
        assertEquals(0, c.at("a", true, 0, 9000, 200000, 9000)); // restarted twice
    }

    @Test
    public void anOldReportAtTheVeryStartIsNotBelieved() {
        assertEquals(0, c.at("a", true, 0, 1000, 200000, 900000));
    }

    @Test
    public void lengthsInSecondsAndLengthsOfAnotherSong() {
        assertEquals(1000, SongClock.unit(215));
        assertEquals(1, SongClock.unit(215000));
        assertEquals(1, SongClock.unit(0));
        assertTrue(SongClock.pastEnd(204000, 200000));
        assertFalse(SongClock.pastEnd(201000, 200000));
        assertFalse(SongClock.pastEnd(201000, 0));
    }

    @Test
    public void theAlbumIsTakenOffTheArtist() {
        assertEquals("Tarkan", SongClock.artist("Tarkan-#Karma"));
        assertEquals("Jay-Z", SongClock.artist("Jay-Z"));
        assertNull(SongClock.artist(null));
    }
}
