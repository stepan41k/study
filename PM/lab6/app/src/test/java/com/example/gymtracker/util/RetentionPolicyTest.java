package com.example.gymtracker.util;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.*;

public class RetentionPolicyTest {
    @Test
    public void threshold_isNowMinusDays() {
        long now = 1_000_000_000L;
        assertEquals(now - 7L * RetentionPolicy.DAY_MS, RetentionPolicy.threshold(now, 7));
    }

    @Test
    public void dayStart_isLocalMidnight() {
        Calendar now = Calendar.getInstance();
        now.set(2026, Calendar.MARCH, 15, 18, 42, 13);
        now.set(Calendar.MILLISECOND, 321);

        Calendar start = Calendar.getInstance();
        start.setTimeInMillis(RetentionPolicy.dayStart(now.getTimeInMillis()));

        assertEquals(now.get(Calendar.YEAR), start.get(Calendar.YEAR));
        assertEquals(now.get(Calendar.DAY_OF_YEAR), start.get(Calendar.DAY_OF_YEAR));
        assertEquals(0, start.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, start.get(Calendar.MINUTE));
        assertEquals(0, start.get(Calendar.SECOND));
        assertEquals(0, start.get(Calendar.MILLISECOND));
    }

    @Test
    public void addDays_movesCalendarDays() {
        Calendar day = Calendar.getInstance();
        day.set(2026, Calendar.MARCH, 28, 0, 0, 0);
        day.set(Calendar.MILLISECOND, 0);
        long next = RetentionPolicy.addDays(day.getTimeInMillis(), 2);
        Calendar expected = (Calendar) day.clone();
        expected.add(Calendar.DAY_OF_YEAR, 2);
        assertEquals(expected.getTimeInMillis(), next);
    }

    @Test
    public void isRecord_trueWhenNoBest() {
        assertTrue(RetentionPolicy.isRecord(5, 60f, null, null));
    }

    @Test
    public void isRecord_byWeightOrReps() {
        assertTrue(RetentionPolicy.isRecord(5, 100f, 5, 90f));
        assertFalse(RetentionPolicy.isRecord(5, 80f, 5, 90f));
        assertTrue(RetentionPolicy.isRecord(6, 90f, 5, 90f));
        assertFalse(RetentionPolicy.isRecord(5, 90f, 5, 90f));
    }
}
