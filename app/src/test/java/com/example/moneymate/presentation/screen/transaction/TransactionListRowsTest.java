package com.example.moneymate.presentation.screen.transaction;

import static org.junit.Assert.assertEquals;

import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.presentation.adapter.DayHeader;
import com.example.moneymate.util.DateUtils;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TransactionListRowsTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 20);

    private static Transaction tx(TransactionType type, double amount, String note, long category, LocalDate day) {
        Transaction t = new Transaction();
        t.setType(type);
        t.setAmount(amount);
        t.setNote(note);
        t.setCategoryId(category);
        t.setDate(DateUtils.startOfDay(day));
        return t;
    }

    private static List<Object> rows(String query, TransactionType type) {
        Category food = new Category();
        food.setId(1);
        food.setName("Ăn uống");
        return TransactionListViewModel.buildRows(Arrays.asList(
                        tx(TransactionType.INCOME, 500, "Đi dạy", 0, DAY),
                        tx(TransactionType.EXPENSE, 200, null, 1, DAY),
                        tx(TransactionType.EXPENSE, 1_500_000, "Laptop", 0, DAY.minusDays(1))),
                Collections.singletonList(food),
                new TransactionListViewModel.Filter(query, type, null, 0, Long.MAX_VALUE));
    }

    @Test
    public void groupsByDayWithNetTotal() {
        List<Object> all = rows("", null);
        assertEquals(5, all.size());
        assertEquals(new DayHeader(DAY, 300), all.get(0));
        assertEquals(new DayHeader(DAY.minusDays(1), -1_500_000), all.get(3));
    }

    @Test
    public void searchIgnoresAccentsAndFiltersByType() {
        assertEquals(2, rows("an uong", null).size());
        assertEquals(2, rows("di day", null).size());
        assertEquals(2, rows("1.500.000", null).size());
        assertEquals(0, rows("di day", TransactionType.EXPENSE).size());
    }
}
