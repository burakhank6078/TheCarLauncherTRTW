package com.thecarlauncher.car;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;

public class CarDataTest {
    private static long day(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, 12, 0);
        return c.getTimeInMillis();
    }

    @Test
    public void theBatterysAgeIsCountedInFullMonths() {
        assertEquals(0, CarData.monthsBetween(day(2026, 12, 1), day(2026, 12, 26)));
        assertEquals(0, CarData.monthsBetween(day(2026, 11, 30), day(2026, 12, 26)));
        assertEquals(33, CarData.monthsBetween(day(2024, 3, 12), day(2026, 12, 26)));
        assertEquals(-1, CarData.monthsBetween(day(2026, 12, 26), day(2020, 1, 1))); // the unit lost its clock
    }
}
