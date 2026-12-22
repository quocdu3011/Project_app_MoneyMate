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
import com.example.moneymate.domain.model.Budget;
import com.example.moneymate.util.CurrencyFormatter;

import java.util.HashMap;
import java.util.Map;

public class BudgetAdapter extends ListAdapter<Budget, BudgetAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Budget budget);
    }

    private final OnItemClickListener listener;
    private Map<Long, String> categoryMap = new HashMap<>();

    public BudgetAdapter(OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    public void setCategoryMap(Map<Long, String> map) {
        this.categoryMap = map != null ? map : new HashMap<>();
        notifyDataSetChanged();
    }

    private static final DiffUtil.ItemCallback<Budget> DIFF_CALLBACK =
        new DiffUtil.ItemCallback<Budget>() {
            @Override
            public boolean areItemsTheSame(@NonNull Budget a, @NonNull Budget b) {
                return a.getId() == b.getId();
            }
            @Override
            public boolean areContentsTheSame(@NonNull Budget a, @NonNull Budget b) {
                return a.getSpent() == b.getSpent() && a.getAmount() == b.getAmount();
            }
        };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBudgetBinding binding = ItemBudgetBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), categoryMap);
        holder.itemView.setOnClickListener(v -> listener.onItemClick(getItem(holder.getBindingAdapterPosition())));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemBudgetBinding binding;

        ViewHolder(ItemBudgetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Budget budget, Map<Long, String> categoryMap) {
            String name = categoryMap.containsKey(budget.getCategoryId())
                ? categoryMap.get(budget.getCategoryId()) : "Danh mục";
            binding.tvBudgetCategory.setText(name);

            int percent = budget.getAmount() > 0
                ? (int) ((budget.getSpent() / budget.getAmount()) * 100) : 0;
            binding.tvBudgetPercent.setText(percent + "%");
            binding.progressBudget.setProgress(Math.min(percent, 100));

            int colorRes = percent >= 100 ? R.color.color_expense
                : percent >= 80 ? R.color.color_warning : R.color.color_primary;
            binding.progressBudget.setIndicatorColor(ContextCompat.getColor(binding.getRoot().getContext(), colorRes));

            binding.tvBudgetSpent.setText(CurrencyFormatter.format(budget.getSpent()) + " / " + CurrencyFormatter.format(budget.getAmount()));
            double left = budget.getAmount() - budget.getSpent();
            binding.tvBudgetTotal.setText((left >= 0 ? "Còn " : "Vượt ") + CurrencyFormatter.format(Math.abs(left)));
        }
    }
}
