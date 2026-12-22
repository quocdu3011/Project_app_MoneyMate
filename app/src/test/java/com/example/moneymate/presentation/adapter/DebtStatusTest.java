package com.example.moneymate.presentation.adapter;

import static org.junit.Assert.assertEquals;

import com.example.moneymate.domain.model.Debt;
import com.example.moneymate.util.DateUtils;

import org.junit.Test;

import java.time.LocalDate;

public class DebtStatusTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private static String status(double paid, LocalDate due) {
        Debt d = new Debt();
        d.setAmount(0.3);
        d.setPaid(paid);
        d.setDueDate(due == null ? null : DateUtils.startOfDay(due));
        return DebtAdapter.status(d, TODAY);
    }

    @Test
    public void status() {
        assertEquals("Không có hạn", status(0, null));
        assertEquals("Hạn 23/12/2026", status(0, TODAY.plusDays(1)));
        assertEquals("Đến hạn hôm nay", status(0, TODAY));
        assertEquals("Quá hạn 5 ngày", status(0, TODAY.minusDays(5)));
        assertEquals("Đã xong", status(0.1 + 0.1 + 0.1, TODAY.minusDays(5))); // sai số dấu phẩy động
    }
}
