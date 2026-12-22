package com.example.moneymate.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.moneymate.R;
import com.example.moneymate.databinding.ItemBudgetBinding;
import com.example.moneymate.domain.model.Goal;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

/** Dùng chung item_budget vì mục tiêu và ngân sách có cùng bố cục tiến độ. */
public class GoalAdapter extends ListAdapter<Goal, GoalAdapter.ViewHolder> {
    private final Consumer<Goal> onClick;

    public GoalAdapter(Consumer<Goal> onClick) {
        super(new DiffUtil.ItemCallback<Goal>() {
            @Override
            public boolean areItemsTheSame(@NonNull Goal a, @NonNull Goal b) {
                return a.getId() == b.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Goal a, @NonNull Goal b) {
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
        Goal goal = getItem(position);
        ItemBudgetBinding b = holder.binding;
        int percent = (int) Math.min(goal.getSavedAmount() / goal.getTargetAmount() * 100, 100);
        b.tvBudgetCategory.setText(goal.getName());
        b.tvBudgetPercent.setText(percent + "%");
        b.progressBudget.setProgress(percent);
        b.progressBudget.setIndicatorColor(ContextCompat.getColor(b.getRoot().getContext(),
                percent >= 100 ? R.color.color_income : R.color.color_primary));
        b.tvBudgetSpent.setTextColor(ContextCompat.getColor(b.getRoot().getContext(),
                R.color.color_on_surface_secondary));
        b.tvBudgetSpent.setText(CurrencyFormatter.format(goal.getSavedAmount()) + " / "
                + CurrencyFormatter.format(goal.getTargetAmount()));
        b.tvBudgetTotal.setText(plan(goal, LocalDate.now()));
        b.getRoot().setOnClickListener(v -> onClick.accept(goal));
    }

    /** Số tiền cần để dành mỗi tháng để kịp hạn. */
    static String plan(Goal goal, LocalDate today) {
        if (goal.getRemaining() == 0) return "Đã hoàn thành";
        if (goal.getDeadline() == null) return "Còn " + CurrencyFormatter.format(goal.getRemaining());
        LocalDate deadline = DateUtils.toLocalDate(goal.getDeadline());
        if (deadline.isBefore(today)) return "Quá hạn " + DateUtils.formatDate(deadline);
        long months = Math.max(1, (long) Math.ceil(ChronoUnit.DAYS.between(today, deadline) / 30.4));
        return CurrencyFormatter.format(Math.ceil(goal.getRemaining() / months)) + "/tháng";
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemBudgetBinding binding;

        ViewHolder(ItemBudgetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
