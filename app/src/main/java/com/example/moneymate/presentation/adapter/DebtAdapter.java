package com.example.moneymate.presentation.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.moneymate.R;
import com.example.moneymate.databinding.ItemBudgetBinding;
import com.example.moneymate.domain.model.Debt;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

/** Dùng chung item_budget như GoalAdapter. */
public class DebtAdapter extends ListAdapter<Debt, DebtAdapter.ViewHolder> {
    private final Consumer<Debt> onClick;

    public DebtAdapter(Consumer<Debt> onClick) {
        super(new DiffUtil.ItemCallback<Debt>() {
            @Override
            public boolean areItemsTheSame(@NonNull Debt a, @NonNull Debt b) {
                return a.getId() == b.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Debt a, @NonNull Debt b) {
                return false; // danh sách ngắn, vẽ lại rẻ hơn so sánh từng trường
            }
        });
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemBudgetBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Debt debt = getItem(position);
        ItemBudgetBinding b = holder.binding;
        Context context = b.getRoot().getContext();
        LocalDate today = LocalDate.now();
        b.tvBudgetCategory.setText(debt.getPerson());
        b.tvBudgetPercent.setText(debt.isLent() ? "Cho vay" : "Đi vay");
        b.progressBudget.setProgress((int) Math.min(debt.getPaid() / debt.getAmount() * 100, 100));
        b.progressBudget.setIndicatorColor(ContextCompat.getColor(context,
                debt.isSettled() ? R.color.color_income : R.color.color_primary));
        b.tvBudgetSpent.setTextColor(ContextCompat.getColor(context, R.color.color_on_surface_secondary));
        b.tvBudgetSpent.setText("Còn " + CurrencyFormatter.format(debt.getRemaining()) + " / "
                + CurrencyFormatter.format(debt.getAmount()));
        b.tvBudgetTotal.setText(status(debt, today));
        b.tvBudgetTotal.setTextColor(ContextCompat.getColor(context, isOverdue(debt, today)
                ? R.color.color_expense : R.color.color_on_surface_secondary));
        b.getRoot().setOnClickListener(v -> onClick.accept(debt));
    }

    private static boolean isOverdue(Debt debt, LocalDate today) {
        return !debt.isSettled() && debt.getDueDate() != null
                && DateUtils.toLocalDate(debt.getDueDate()).isBefore(today);
    }

    static String status(Debt debt, LocalDate today) {
        if (debt.isSettled()) return "Đã xong";
        if (debt.getDueDate() == null) return "Không có hạn";
        LocalDate due = DateUtils.toLocalDate(debt.getDueDate());
        if (due.equals(today)) return "Đến hạn hôm nay";
        return isOverdue(debt, today) ? "Quá hạn " + ChronoUnit.DAYS.between(due, today) + " ngày"
                : "Hạn " + DateUtils.formatDate(due);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemBudgetBinding binding;

        ViewHolder(ItemBudgetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
