package com.example.moneymate.presentation.screen.report;

import com.example.moneymate.domain.model.AccountTotal;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.CategoryTotal;
import com.example.moneymate.domain.model.DailyTotal;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.CurrencyFormatter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Số liệu đã tính sẵn cho màn hình báo cáo. Không phụ thuộc Android nên kiểm thử được bằng JUnit. */
public class ReportData {
    public static class CategoryRow {
        public long categoryId;
        public Category category; // null khi giao dịch không có danh mục
        public double total;
        public double previous;
        public double percent;
        public int count;

        public String name() {
            return category == null ? "Chưa phân loại" : category.getName();
        }
    }

    public static class Bucket {
        public final String label;
        public double income;
        public double expense;

        Bucket(String label) {
            this.label = label;
        }
    }

    public ReportPeriod period;
    public double income;
    public double expense;
    public double previousIncome;
    public double previousExpense;
    public int transactionCount;
    public double averagePerDay;
    public Double forecast;     // null khi kỳ đã xong hoặc chưa đủ dữ liệu
    public Double savingsRate;  // null khi không có thu nhập
    public DailyTotal peakDay;  // null khi không có khoản chi
    public List<CategoryRow> expenseRows;
    public List<CategoryRow> incomeRows;
    public List<Bucket> trend;
    public List<Transaction> topExpenses;
    public List<AccountTotal> accounts;
    public List<String> insights;

    public static ReportData build(ReportPeriod period, LocalDate today,
                                   List<CategoryTotal> current, List<CategoryTotal> previous,
                                   List<DailyTotal> daily, List<Transaction> topExpenses,
                                   List<AccountTotal> accounts, List<Category> categories) {
        ReportData d = new ReportData();
        d.period = period;
        d.topExpenses = topExpenses;
        d.accounts = accounts;
        d.income = sum(current, TransactionType.INCOME);
        d.expense = sum(current, TransactionType.EXPENSE);
        d.previousIncome = sum(previous, TransactionType.INCOME);
        d.previousExpense = sum(previous, TransactionType.EXPENSE);
        for (CategoryTotal t : current) d.transactionCount += t.count;

        Map<Long, Category> byId = new HashMap<>();
        for (Category c : categories) byId.put(c.getId(), c);
        d.expenseRows = rows(TransactionType.EXPENSE, current, previous, byId, d.expense);
        d.incomeRows = rows(TransactionType.INCOME, current, previous, byId, d.income);

        long elapsed = period.elapsedDays(today);
        d.averagePerDay = d.expense / elapsed;
        // Dưới 3 ngày thì ngoại suy không có ý nghĩa.
        if (period.isOngoing(today) && elapsed >= 3 && d.expense > 0) {
            d.forecast = d.expense + usualPerDay(d, daily, elapsed) * (period.days() - elapsed);
        }
        if (d.income > 0) d.savingsRate = (d.income - d.expense) / d.income * 100;
        for (DailyTotal day : daily) {
            if (day.expense > 0 && (d.peakDay == null || day.expense > d.peakDay.expense)) d.peakDay = day;
        }
        d.trend = trend(period, daily);
        d.insights = insights(d);
        return d;
    }

    /**
     * Mức chi thường ngày. Trong một tháng dùng trung vị, để khoản trả một lần như tiền nhà
     * không bị nhân lên cho các ngày còn lại; kỳ dài thì các khoản đó lặp lại nên dùng trung bình.
     */
    private static double usualPerDay(ReportData d, List<DailyTotal> daily, long elapsed) {
        if (d.period.groupsByMonth()) return d.averagePerDay;
        double[] days = new double[(int) elapsed]; // ngày không có giao dịch tính là 0
        for (int i = 0; i < Math.min(daily.size(), days.length); i++) days[i] = daily.get(i).expense;
        Arrays.sort(days);
        int mid = days.length / 2;
        return days.length % 2 == 1 ? days[mid] : (days[mid - 1] + days[mid]) / 2;
    }

    /** Phần trăm thay đổi so với kỳ trước, null khi kỳ trước bằng 0. */
    public static Double change(double current, double previous) {
        return previous == 0 ? null : (current - previous) / previous * 100;
    }

    private static double sum(List<CategoryTotal> totals, TransactionType type) {
        double sum = 0;
        for (CategoryTotal t : totals) if (t.type == type) sum += t.total;
        return sum;
    }

    private static List<CategoryRow> rows(TransactionType type, List<CategoryTotal> current,
                                          List<CategoryTotal> previous, Map<Long, Category> categories,
                                          double total) {
        Map<Long, Double> before = new HashMap<>();
        for (CategoryTotal t : previous) if (t.type == type) before.put(t.categoryId, t.total);
        List<CategoryRow> rows = new ArrayList<>();
        for (CategoryTotal t : current) {
            if (t.type != type) continue;
            CategoryRow row = new CategoryRow();
            row.categoryId = t.categoryId;
            row.category = categories.get(t.categoryId);
            row.total = t.total;
            row.count = t.count;
            row.percent = total > 0 ? t.total / total * 100 : 0;
            row.previous = before.getOrDefault(t.categoryId, 0.0);
            rows.add(row);
        }
        rows.sort(Comparator.comparingDouble((CategoryRow r) -> r.total).reversed());
        return rows;
    }

    private static List<Bucket> trend(ReportPeriod period, List<DailyTotal> daily) {
        boolean byMonth = period.groupsByMonth();
        Map<String, Bucket> buckets = new LinkedHashMap<>();
        LocalDate date = byMonth ? period.start.withDayOfMonth(1) : period.start;
        while (!date.isAfter(period.end)) {
            String label = byMonth ? "T" + date.getMonthValue()
                    : date.getDayOfMonth() + "/" + date.getMonthValue();
            buckets.put(key(date.toString(), byMonth), new Bucket(label));
            date = byMonth ? date.plusMonths(1) : date.plusDays(1);
        }
        for (DailyTotal day : daily) {
            Bucket b = buckets.get(key(day.day, byMonth));
            if (b == null) continue;
            b.income += day.income;
            b.expense += day.expense;
        }
        return new ArrayList<>(buckets.values());
    }

    private static String key(String isoDate, boolean byMonth) {
        return byMonth ? isoDate.substring(0, 7) : isoDate;
    }

    private static List<String> insights(ReportData d) {
        List<String> lines = new ArrayList<>();
        Double change = change(d.expense, d.previousExpense);
        if (change != null && Math.abs(change) >= 1) {
            lines.add(String.format("Chi tiêu %s %.0f%% so với kỳ trước (%s).",
                    change > 0 ? "tăng" : "giảm", Math.abs(change),
                    CurrencyFormatter.formatWithSign(d.expense - d.previousExpense)));
            CategoryRow riser = null;
            for (CategoryRow r : d.expenseRows) {
                if (riser == null || r.total - r.previous > riser.total - riser.previous) riser = r;
            }
            if (riser != null && riser.total > riser.previous) {
                lines.add(String.format("Tăng nhiều nhất: %s (%s).", riser.name(),
                        CurrencyFormatter.formatWithSign(riser.total - riser.previous)));
            }
        }
        if (!d.expenseRows.isEmpty() && d.expenseRows.get(0).percent >= 40) {
            CategoryRow top = d.expenseRows.get(0);
            lines.add(String.format("%s chiếm %.0f%% tổng chi.", top.name(), top.percent));
        }
        if (d.income > 0 && d.expense > d.income) {
            lines.add("Bạn đang chi vượt thu " + CurrencyFormatter.format(d.expense - d.income) + ".");
        } else if (d.forecast != null && d.income > 0 && d.forecast > d.income) {
            lines.add("Giữ mức chi này, cuối kỳ bạn sẽ chi vượt thu khoảng "
                    + CurrencyFormatter.format(d.forecast - d.income) + ".");
        }
        return lines;
    }
}
