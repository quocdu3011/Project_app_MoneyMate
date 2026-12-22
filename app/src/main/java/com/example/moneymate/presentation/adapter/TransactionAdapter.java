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
import com.example.moneymate.databinding.ItemDayHeaderBinding;
import com.example.moneymate.databinding.ItemTransactionBinding;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.CategoryIcons;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Danh sách gồm Transaction và DayHeader. */
public class TransactionAdapter extends ListAdapter<Object, RecyclerView.ViewHolder> {
    public interface OnItemClickListener {
        void onItemClick(Transaction transaction);
    }

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TRANSACTION = 1;

    private final OnItemClickListener listener;
    private Map<Long, Category> categories = new HashMap<>();

    public TransactionAdapter(OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    public void setCategories(List<Category> list) {
        Map<Long, Category> map = new HashMap<>();
        for (Category c : list) map.put(c.getId(), c);
        categories = map;
        notifyDataSetChanged();
    }

    private static final DiffUtil.ItemCallback<Object> DIFF_CALLBACK = new DiffUtil.ItemCallback<Object>() {
        @Override
        public boolean areItemsTheSame(@NonNull Object a, @NonNull Object b) {
            if (a instanceof Transaction && b instanceof Transaction) {
                return ((Transaction) a).getId() == ((Transaction) b).getId();
            }
            return a instanceof DayHeader && b instanceof DayHeader
                    && ((DayHeader) a).day.equals(((DayHeader) b).day);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Object a, @NonNull Object b) {
            if (a instanceof DayHeader) return a.equals(b);
            Transaction x = (Transaction) a, y = (Transaction) b;
            return x.getAmount() == y.getAmount() && x.getDate() == y.getDate() && x.getType().equals(y.getType())
                    && x.getCategoryId() == y.getCategoryId() && Objects.equals(x.getNote(), y.getNote());
        }
    };

    @Override
    public int getItemViewType(int position) {
        return getItem(position) instanceof DayHeader ? TYPE_HEADER : TYPE_TRANSACTION;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return viewType == TYPE_HEADER
                ? new HeaderHolder(ItemDayHeaderBinding.inflate(inflater, parent, false))
                : new TransactionHolder(ItemTransactionBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).bind((DayHeader) getItem(position));
        } else {
            ((TransactionHolder) holder).bind((Transaction) getItem(position));
        }
    }

    private static class HeaderHolder extends RecyclerView.ViewHolder {
        private final ItemDayHeaderBinding binding;

        HeaderHolder(ItemDayHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(DayHeader header) {
            binding.tvDay.setText(DateUtils.formatDayHeader(header.day));
            binding.tvDayTotal.setText(header.net == 0 ? "" : CurrencyFormatter.formatWithSign(header.net));
        }
    }

    private class TransactionHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionBinding binding;

        TransactionHolder(ItemTransactionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Transaction t) {
            Context context = binding.getRoot().getContext();
            Category category = categories.get(t.getCategoryId());
            boolean transfer = t.getType() == TransactionType.TRANSFER;
            int transferColor = ContextCompat.getColor(context, R.color.color_transfer);
            boolean debt = t.getType().isDebt();
            if (transfer || debt) CategoryIcons.bind(binding.tvIcon, debt ? "🤝" : "🔁", transferColor);
            else CategoryIcons.bind(binding.tvIcon, category);

            String name = transfer || debt ? t.getType().label
                    : category != null ? category.getName() : "Chưa phân loại";
            String note = t.getNote() == null ? "" : t.getNote();
            binding.tvTitle.setText(name);
            binding.tvSubtitle.setText(note.isEmpty()
                    ? DateUtils.formatDate(t.getDate()) : DateUtils.formatDate(t.getDate()) + " · " + note);

            String amount = CurrencyFormatter.format(t.getAmount());
            if (transfer) {
                binding.tvAmount.setText(amount);
                binding.tvAmount.setTextColor(transferColor);
            } else {
                boolean income = t.getType() == TransactionType.INCOME || t.getType() == TransactionType.DEBT_IN;
                binding.tvAmount.setText((income ? "+" : "-") + amount);
                binding.tvAmount.setTextColor(debt ? transferColor : ContextCompat.getColor(context,
                        income ? R.color.color_income : R.color.color_on_surface));
            }
            binding.getRoot().setOnClickListener(v -> listener.onItemClick(t));
        }
    }
}
