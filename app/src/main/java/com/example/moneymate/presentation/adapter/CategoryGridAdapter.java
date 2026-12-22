package com.example.moneymate.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.moneymate.R;
import com.example.moneymate.databinding.ItemCategoryGridBinding;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.util.CategoryIcons;

import java.util.Objects;

public class CategoryGridAdapter extends ListAdapter<Category, CategoryGridAdapter.ViewHolder> {

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
    }

    private final OnCategoryClickListener listener;
    private long selectedCategoryId = -1;

    public CategoryGridAdapter(OnCategoryClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Category> DIFF_CALLBACK =
        new DiffUtil.ItemCallback<Category>() {
            @Override
            public boolean areItemsTheSame(@NonNull Category a, @NonNull Category b) {
                return a.getId() == b.getId();
            }
            @Override
            public boolean areContentsTheSame(@NonNull Category a, @NonNull Category b) {
                return a.getName().equals(b.getName()) && Objects.equals(a.getIcon(), b.getIcon());
            }
        };

    public void setSelectedCategory(long id) {
        this.selectedCategoryId = id;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryGridBinding binding = ItemCategoryGridBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener, selectedCategoryId);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryGridBinding binding;

        ViewHolder(ItemCategoryGridBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Category category, OnCategoryClickListener listener, long selectedId) {
            binding.tvCategoryName.setText(category.getName());
            binding.tvCategoryIcon.setText(CategoryIcons.emoji(category));

            boolean isSelected = category.getId() == selectedId;
            binding.flIconBg.setBackgroundResource(isSelected
                ? R.drawable.bg_category_circle_selected
                : R.drawable.bg_category_circle);

            binding.getRoot().setOnClickListener(v -> listener.onCategoryClick(category));
        }
    }
}
