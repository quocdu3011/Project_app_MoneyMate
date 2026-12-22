package com.example.moneymate.presentation.screen.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.example.moneymate.R;
import com.example.moneymate.databinding.FragmentReportBinding;
import com.example.moneymate.databinding.ItemReportRowBinding;
import com.example.moneymate.domain.model.AccountTotal;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.presentation.screen.transaction.TransactionListFragment;
import com.example.moneymate.util.CategoryIcons;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ReportFragment extends Fragment {
    private static final int MAX_SLICES = 6;

    private FragmentReportBinding binding;
    private ReportViewModel viewModel;

    private final ActivityResultLauncher<String> createCsv = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) viewModel.exportCsv(uri);
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ReportViewModel.class);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupCharts();
        binding.btnPrevMonth.setOnClickListener(v -> viewModel.setPeriod(viewModel.getPeriod().shift(-1)));
        binding.btnNextMonth.setOnClickListener(v -> viewModel.setPeriod(viewModel.getPeriod().shift(1)));
        binding.toolbar.setOnMenuItemClickListener(item -> {
            ReportPeriod p = viewModel.getPeriod();
            createCsv.launch("moneymate_" + p.start + "_" + p.end + ".csv");
            return true;
        });
        // Bấm từng chip thay vì nghe trạng thái, để "Tùy chọn" mở lại được bộ chọn ngày.
        binding.chipWeek.setOnClickListener(v -> selectType(ReportPeriod.Type.WEEK));
        binding.chipMonth.setOnClickListener(v -> selectType(ReportPeriod.Type.MONTH));
        binding.chipYear.setOnClickListener(v -> selectType(ReportPeriod.Type.YEAR));
        binding.chipCustom.setOnClickListener(v -> pickRange());
        binding.chipExpense.setOnClickListener(v -> showCategories(false));
        binding.chipIncome.setOnClickListener(v -> showCategories(true));

        viewModel.getReport().observe(getViewLifecycleOwner(), this::render);
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            viewModel.onMessageShown();
        });
    }

    private void selectType(ReportPeriod.Type type) {
        viewModel.setPeriod(ReportPeriod.of(type, LocalDate.now()));
    }

    private void pickRange() {
        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Chọn khoảng thời gian").build();
        picker.addOnPositiveButtonClickListener(range ->
                viewModel.setPeriod(ReportPeriod.custom(utcDate(range.first), utcDate(range.second))));
        picker.addOnDismissListener(d -> {
            if (binding != null) checkPeriodChip(viewModel.getPeriod().type);
        });
        picker.show(getChildFragmentManager(), "range");
    }

    // MaterialDatePicker trả về mốc 0 giờ UTC, không phải giờ địa phương.
    private static LocalDate utcDate(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
    }

    private void checkPeriodChip(ReportPeriod.Type type) {
        binding.chipsPeriod.check(type == ReportPeriod.Type.WEEK ? R.id.chip_week
                : type == ReportPeriod.Type.MONTH ? R.id.chip_month
                : type == ReportPeriod.Type.YEAR ? R.id.chip_year : R.id.chip_custom);
    }

    // ── Hiển thị ─────────────────────────────────────────────────────────────

    private void render(ReportData d) {
        checkPeriodChip(d.period.type);
        binding.tvMonthYear.setText(d.period.label());

        binding.tvTotalIncome.setText(CurrencyFormatter.format(d.income));
        binding.tvTotalExpense.setText(CurrencyFormatter.format(d.expense));
        showChange(binding.tvIncomeChange, d.income, d.previousIncome, true);
        showChange(binding.tvExpenseChange, d.expense, d.previousExpense, false);
        double net = d.income - d.expense;
        binding.tvNet.setText(CurrencyFormatter.formatWithSign(net));
        binding.tvNet.setTextColor(color(net >= 0 ? R.color.color_income : R.color.color_expense));
        binding.tvSavingsRate.setText(d.savingsRate == null ? "—" : Math.round(d.savingsRate) + "%");
        ReportPeriod previous = d.period.previous(LocalDate.now());
        binding.tvComparisonNote.setText("So với " + DateUtils.formatDate(previous.start)
                + " – " + DateUtils.formatDate(previous.end));

        boolean empty = d.transactionCount == 0;
        binding.tvReportEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.layoutDetails.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) return;

        binding.cardInsights.setVisibility(d.insights.isEmpty() ? View.GONE : View.VISIBLE);
        binding.tvInsights.setText(String.join("\n", d.insights));

        binding.tvAverage.setText(CurrencyFormatter.format(d.averagePerDay));
        binding.tvCount.setText(String.valueOf(d.transactionCount));
        binding.tvPeakAmount.setText(d.peakDay == null ? "—" : CurrencyFormatter.format(d.peakDay.expense));
        binding.tvPeakDay.setText(d.peakDay == null ? "" : DateUtils.formatDate(LocalDate.parse(d.peakDay.day)));
        binding.tvForecast.setText(d.forecast == null ? "—" : CurrencyFormatter.format(d.forecast));

        renderTrend(d.trend);
        showCategories(binding.chipIncome.isChecked());
        renderTop(d.topExpenses, d);
        renderAccounts(d.accounts, d.expense);
    }

    private void showChange(TextView view, double current, double previous, boolean increaseIsGood) {
        Double change = ReportData.change(current, previous);
        if (change == null) {
            view.setText("Kỳ trước chưa có");
            view.setTextColor(color(R.color.color_on_surface_secondary));
            return;
        }
        long rounded = Math.round(change);
        view.setText(rounded == 0 ? "Không đổi" : (rounded > 0 ? "▲ " : "▼ ") + Math.abs(rounded) + "%");
        view.setTextColor(color(rounded == 0 ? R.color.color_on_surface_secondary
                : (rounded > 0) == increaseIsGood ? R.color.color_income : R.color.color_expense));
    }

    private void setupCharts() {
        int text = color(R.color.color_on_surface_secondary);
        int grid = color(R.color.color_divider);

        binding.barChart.getDescription().setEnabled(false);
        binding.barChart.getAxisRight().setEnabled(false);
        binding.barChart.setScaleEnabled(false);
        binding.barChart.setHighlightPerTapEnabled(false);
        binding.barChart.setExtraBottomOffset(4f);
        binding.barChart.getLegend().setTextColor(text);
        binding.barChart.getLegend().setForm(Legend.LegendForm.CIRCLE);
        XAxis x = binding.barChart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setAxisLineColor(grid);
        x.setTextColor(text);
        x.setGranularity(1f);
        x.setCenterAxisLabels(true);
        binding.barChart.getAxisLeft().setTextColor(text);
        binding.barChart.getAxisLeft().setGridColor(grid);
        binding.barChart.getAxisLeft().setDrawAxisLine(false);
        binding.barChart.getAxisLeft().setAxisMinimum(0f);
        binding.barChart.getAxisLeft().setLabelCount(5);
        binding.barChart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return CurrencyFormatter.compact(value);
            }
        });

        binding.pieChart.getDescription().setEnabled(false);
        binding.pieChart.getLegend().setEnabled(false);
        binding.pieChart.setDrawEntryLabels(false);
        binding.pieChart.setHoleRadius(68f);
        binding.pieChart.setTransparentCircleRadius(0f);
        binding.pieChart.setHoleColor(android.graphics.Color.TRANSPARENT);
        binding.pieChart.setCenterTextColor(color(R.color.color_on_surface));
        binding.pieChart.setCenterTextSize(15f);
        binding.pieChart.setRotationEnabled(false);
        binding.pieChart.setHighlightPerTapEnabled(false);
    }

    private void renderTrend(List<ReportData.Bucket> trend) {
        List<BarEntry> income = new ArrayList<>();
        List<BarEntry> expense = new ArrayList<>();
        for (int i = 0; i < trend.size(); i++) {
            income.add(new BarEntry(i, (float) trend.get(i).income));
            expense.add(new BarEntry(i, (float) trend.get(i).expense));
        }
        BarDataSet incomeSet = new BarDataSet(income, "Thu");
        incomeSet.setColor(color(R.color.color_income));
        incomeSet.setDrawValues(false);
        BarDataSet expenseSet = new BarDataSet(expense, "Chi");
        expenseSet.setColor(color(R.color.color_expense));
        expenseSet.setDrawValues(false);

        // Hai cột và khoảng cách phải cộng lại đúng bằng 1 để nhãn trục khớp với nhóm cột.
        BarData data = new BarData(incomeSet, expenseSet);
        data.setBarWidth(0.36f);
        XAxis x = binding.barChart.getXAxis();
        x.setAxisMinimum(0f);
        x.setAxisMaximum(trend.size());
        x.setLabelCount(Math.min(trend.size(), 7));
        x.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int i = (int) Math.floor(value);
                return i >= 0 && i < trend.size() ? trend.get(i).label : "";
            }
        });
        binding.barChart.setData(data);
        binding.barChart.groupBars(0f, 0.24f, 0.02f);
        binding.barChart.invalidate();
        double totalIncome = 0, totalExpense = 0;
        for (ReportData.Bucket b : trend) {
            totalIncome += b.income;
            totalExpense += b.expense;
        }
        binding.barChart.setContentDescription("Biểu đồ thu chi. Tổng thu "
                + CurrencyFormatter.format(totalIncome) + ", tổng chi " + CurrencyFormatter.format(totalExpense));
    }

    private void showCategories(boolean income) {
        ReportData d = viewModel.getReport().getValue();
        if (d == null) return;
        // Hai chip không nằm chung nhóm nên tự giữ trạng thái chọn một.
        binding.chipIncome.setChecked(income);
        binding.chipExpense.setChecked(!income);
        List<ReportData.CategoryRow> rows = income ? d.incomeRows : d.expenseRows;
        binding.listCategories.removeAllViews();
        binding.tvCategoriesEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        binding.pieChart.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
        if (rows.isEmpty()) return;

        renderPie(rows, income ? d.income : d.expense, income);
        for (ReportData.CategoryRow row : rows) {
            ItemReportRowBinding item = addRow(binding.listCategories);
            CategoryIcons.bind(item.tvIcon, row.category);
            item.tvTitle.setText(row.name());
            item.tvSubtitle.setText(row.count + " giao dịch · " + Math.round(row.percent) + "%");
            item.tvValue.setText(CurrencyFormatter.format(row.total));
            showChange(item.tvValueNote, row.total, row.previous, income);
            if (row.previous == 0) item.tvValueNote.setText("Mới");
            setProgress(item, row.percent, CategoryIcons.color(row.category));
            item.getRoot().setOnClickListener(v -> Navigation.findNavController(v).navigate(
                    R.id.transactionListFragment, TransactionListFragment.scope(row.categoryId,
                            row.name() + " · " + d.period.label(), d.period.startMillis(), d.period.endMillis())));
        }
    }

    private void renderPie(List<ReportData.CategoryRow> rows, double total, boolean income) {
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        double rest = 0;
        for (int i = 0; i < rows.size(); i++) {
            if (i < MAX_SLICES) {
                entries.add(new PieEntry((float) rows.get(i).total));
                colors.add(CategoryIcons.color(rows.get(i).category));
            } else {
                rest += rows.get(i).total;
            }
        }
        if (rest > 0) {
            entries.add(new PieEntry((float) rest));
            colors.add(color(R.color.color_divider));
        }
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(colors);
        set.setDrawValues(false);
        set.setSliceSpace(2f);
        binding.pieChart.setData(new PieData(set));
        binding.pieChart.setCenterText((income ? "Tổng thu\n" : "Tổng chi\n") + CurrencyFormatter.format(total));
        binding.pieChart.setContentDescription("Tỷ trọng theo danh mục, xem danh sách bên dưới");
        binding.pieChart.invalidate();
    }

    private void renderTop(List<Transaction> top, ReportData d) {
        binding.cardTop.setVisibility(top.isEmpty() ? View.GONE : View.VISIBLE);
        binding.listTop.removeAllViews();
        for (Transaction t : top) {
            Category category = null;
            for (ReportData.CategoryRow r : d.expenseRows) {
                if (r.categoryId == t.getCategoryId()) category = r.category;
            }
            ItemReportRowBinding item = addRow(binding.listTop);
            CategoryIcons.bind(item.tvIcon, category);
            String name = category == null ? "Chưa phân loại" : category.getName();
            boolean hasNote = t.getNote() != null && !t.getNote().isEmpty();
            item.tvTitle.setText(hasNote ? t.getNote() : name);
            item.tvSubtitle.setText(DateUtils.formatDate(t.getDate()) + (hasNote ? " · " + name : ""));
            item.tvValue.setText(CurrencyFormatter.format(t.getAmount()));
            item.tvValueNote.setVisibility(View.GONE);
            item.progress.setVisibility(View.GONE);
            item.getRoot().setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putLong("transactionId", t.getId());
                Navigation.findNavController(v).navigate(R.id.transactionDetailFragment, args);
            });
        }
    }

    private void renderAccounts(List<AccountTotal> accounts, double expense) {
        binding.cardAccounts.setVisibility(accounts.isEmpty() ? View.GONE : View.VISIBLE);
        binding.listAccounts.removeAllViews();
        int color = color(R.color.color_primary);
        for (AccountTotal a : accounts) {
            double percent = expense > 0 ? a.total / expense * 100 : 0;
            ItemReportRowBinding item = addRow(binding.listAccounts);
            CategoryIcons.bind(item.tvIcon, "👛", color);
            item.tvTitle.setText(a.name);
            item.tvSubtitle.setText(a.count + " giao dịch");
            item.tvValue.setText(CurrencyFormatter.format(a.total));
            item.tvValueNote.setText(Math.round(percent) + "%");
            setProgress(item, percent, color);
            item.getRoot().setClickable(false);
        }
    }

    private ItemReportRowBinding addRow(ViewGroup parent) {
        return ItemReportRowBinding.inflate(getLayoutInflater(), parent, true);
    }

    private static void setProgress(ItemReportRowBinding item, double percent, int color) {
        item.progress.setIndicatorColor(color);
        item.progress.setProgress((int) Math.round(percent));
    }

    private int color(@ColorRes int res) {
        return ContextCompat.getColor(requireContext(), res);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
