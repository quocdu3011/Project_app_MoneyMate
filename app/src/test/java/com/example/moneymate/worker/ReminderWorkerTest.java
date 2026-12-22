package com.example.moneymate.worker;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDateTime;

public class ReminderWorkerTest {
    private static String next(String now) {
        return ReminderWorker.next(LocalDateTime.parse(now), 20 * 60 + 30).toString();
    }

    @Test
    public void nextIsTodayOnlyBeforeTheChosenTime() {
        assertEquals("2026-12-31T20:30", next("2026-12-31T20:29:59"));
        assertEquals("2027-01-01T20:30", next("2026-12-31T20:30"));
        assertEquals("2027-01-01T20:30", next("2026-12-31T23:00"));
    }
}
