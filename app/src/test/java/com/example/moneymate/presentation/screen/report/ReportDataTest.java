package com.example.moneymate.presentation.screen.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.CategoryTotal;
import com.example.moneymate.domain.model.DailyTotal;
import com.example.moneymate.domain.model.enums.TransactionType;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ReportDataTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private static final ReportPeriod DECEMBER = ReportPeriod.of(ReportPeriod.Type.MONTH, TODAY);

    private static CategoryTotal total(long category, TransactionType type, double amount) {
        CategoryTotal t = new CategoryTotal();
        t.categoryId = category;
        t.type = type;
        t.total = amount;
        t.count = 1;
        return t;
    }

    private static DailyTotal day(String day, double income, double expense) {
        DailyTotal d = new DailyTotal();
        d.day = day;
        d.income = income;
        d.expense = expense;
        return d;
    }

    private static ReportData build(ReportPeriod p, List<CategoryTotal> now, List<CategoryTotal> before,
                                    List<DailyTotal> daily) {
        Category food = new Category();
        food.setId(1);
        food.setName("Ăn uống");
        return ReportData.build(p, TODAY, now, before, daily, Collections.emptyList(),
                Collections.emptyList(), Collections.singletonList(food));
    }

    @Test
    public void ongoingMonthComparesSameNumberOfDays() {
        ReportPeriod previous = DECEMBER.previous(TODAY);
        assertEquals(LocalDate.of(2026, 11, 1), previous.start);
        assertEquals(LocalDate.of(2026, 11, 10), previous.end);
        // Ngày 30/3 không được tràn qua tháng 3 khi tháng 2 chỉ có 28 ngày.
        LocalDate march30 = LocalDate.of(2027, 3, 30);
        assertEquals(LocalDate.of(2027, 2, 28), ReportPeriod.of(ReportPeriod.Type.MONTH, march30).previous(march30).end);
        // Kỳ đã kết thúc thì so với trọn kỳ trước.
        assertEquals(LocalDate.of(2026, 10, 31), DECEMBER.shift(-1).previous(TODAY).end);
    }

    @Test
    public void customRangeShiftsByItsOwnLength() {
        ReportPeriod p = ReportPeriod.custom(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10)).shift(-1);
        assertEquals(LocalDate.of(2026, 11, 21), p.start);
        assertEquals(LocalDate.of(2026, 11, 30), p.end);
    }

    @Test
    public void computesTotalsAndForecast() {
        ReportData d = build(DECEMBER,
                Arrays.asList(total(1, TransactionType.EXPENSE, 750), total(0, TransactionType.EXPENSE, 250),
                        total(9, TransactionType.INCOME, 2000), total(0, TransactionType.TRANSFER, 9999)),
                Collections.singletonList(total(1, TransactionType.EXPENSE, 500)),
                Arrays.asList(day("2026-12-01", 2000, 300), day("2026-12-05", 0, 700)));
        assertEquals(1000, d.expense, 0);   // chuyển khoản không tính là chi
        assertEquals(2000, d.income, 0);
        assertEquals(50, d.savingsRate, 0);
        assertEquals(100, d.averagePerDay, 0);
        assertEquals(1000, d.forecast, 0);  // đa số ngày không chi nên không cộng thêm
        assertEquals("2026-12-05", d.peakDay.day);
        assertEquals("Ăn uống", d.expenseRows.get(0).name());
        assertEquals(75, d.expenseRows.get(0).percent, 0);
        assertEquals("Chưa phân loại", d.expenseRows.get(1).name());
        assertEquals(31, d.trend.size());
        assertEquals(700, d.trend.get(4).expense, 0);
        assertTrue(d.insights.get(0).startsWith("Chi tiêu tăng 100%"));
    }

    @Test
    public void forecastDoesNotMultiplyOneOffRent() {
        List<DailyTotal> daily = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            daily.add(day(String.format("2026-12-%02d", i), 0, i == 1 ? 5000 : 100));
        }
        ReportData d = build(DECEMBER, Collections.singletonList(total(1, TransactionType.EXPENSE, 5900)),
                Collections.emptyList(), daily);
        assertEquals(5900 + 21 * 100, d.forecast, 0);
    }

    @Test
    public void yearGroupsByMonthAndEmptyPeriodIsSafe() {
        ReportData d = build(ReportPeriod.of(ReportPeriod.Type.YEAR, TODAY), Collections.emptyList(),
                Collections.emptyList(), Arrays.asList(day("2026-01-03", 0, 1), day("2026-01-30", 0, 2)));
        assertEquals(12, d.trend.size());
        assertEquals(3, d.trend.get(0).expense, 0);
        assertNull(d.savingsRate);
        assertNull(d.forecast);
        assertNull(ReportData.change(5, 0));
    }
}
