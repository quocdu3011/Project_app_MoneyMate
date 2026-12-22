package com.example.moneymate.util;

import static org.junit.Assert.assertEquals;

import com.example.moneymate.domain.model.enums.Frequency;

import org.junit.Test;

import java.time.LocalDate;

public class DateUtilsTest {
    private static LocalDate next(String start, Frequency f, String after) {
        return DateUtils.toLocalDate(DateUtils.nextOccurrence(
                DateUtils.startOfDay(LocalDate.parse(start)), f, DateUtils.startOfDay(LocalDate.parse(after))));
    }

    @Test
    public void monthlyOn31stDoesNotDrift() {
        assertEquals(LocalDate.parse("2027-02-28"), next("2027-01-31", Frequency.MONTHLY, "2027-01-31"));
        assertEquals(LocalDate.parse("2027-03-31"), next("2027-01-31", Frequency.MONTHLY, "2027-02-28"));
    }

    @Test
    public void otherFrequencies() {
        assertEquals(LocalDate.parse("2026-12-23"), next("2026-12-01", Frequency.DAILY, "2026-12-22"));
        assertEquals(LocalDate.parse("2026-12-29"), next("2026-12-22", Frequency.WEEKLY, "2026-12-22"));
        assertEquals(LocalDate.parse("2029-02-28"), next("2028-02-29", Frequency.YEARLY, "2028-02-29"));
    }
}
