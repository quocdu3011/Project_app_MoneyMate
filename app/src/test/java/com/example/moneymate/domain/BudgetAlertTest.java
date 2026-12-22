package com.example.moneymate.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class BudgetAlertTest {
    @Test
    public void alertsOnlyWhenCrossingThreshold() {
        assertNull(BudgetAlert.message(0, 79, 100));
        assertEquals("đã dùng 85% ngân sách tháng", BudgetAlert.message(70, 85, 100));
        assertNull(BudgetAlert.message(85, 90, 100));
        assertEquals("đã dùng hết ngân sách tháng", BudgetAlert.message(0, 120, 100));
        assertNull(BudgetAlert.message(100, 130, 100));
        assertNull(BudgetAlert.message(0, 50, 0));
    }
}
