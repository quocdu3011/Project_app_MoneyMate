package com.example.moneymate.presentation.screen.recurring;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.moneymate.databinding.FragmentSimpleListBinding;
import com.example.moneymate.databinding.ItemAccountBinding;
import com.example.moneymate.domain.model.RecurringInfo;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RecurringFragment extends Fragment {
    private FragmentSimpleListBinding binding;
    private RecurringViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSimpleListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RecurringViewModel.class);
        binding.toolbar.setTitle("Giao dịch định kỳ");
        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.tvEmpty.setText("Chưa có giao dịch định kỳ.\nKhi thêm giao dịch, chọn \"Không lặp lại\" để đặt lịch.");
        binding.rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            binding.rvItems.setAdapter(new Adapter(items));
            binding.tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
    }

    static String title(RecurringInfo item) {
        if (item.note != null && !item.note.isEmpty()) return item.note;
        if (item.categoryName != null) return item.categoryName;
        return item.type == TransactionType.TRANSFER ? "Chuyển khoản" : "Chưa phân loại";
    }

    void confirmStop(RecurringInfo item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Dừng lặp lại?")
                .setMessage("\"" + title(item) + "\" sẽ không tự ghi nữa. Các giao dịch đã ghi vẫn giữ nguyên.")
                .setPositiveButton("Dừng", (d, w) -> viewModel.stop(item))
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class Adapter extends RecyclerView.Adapter<Holder> {
        private final List<RecurringInfo> items;

        Adapter(List<RecurringInfo> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemAccountBinding.inflate(getLayoutInflater(), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            RecurringInfo item = items.get(position);
            holder.binding.tvAccountName.setText(title(item));
            holder.binding.tvAccountType.setText(item.frequency.label + " · Kỳ tới "
                    + DateUtils.formatDate(item.nextOccurrence)
                    + (item.endDate == null ? "" : " · Đến " + DateUtils.formatDate(item.endDate)));
            holder.binding.tvAccountBalance.setText((item.type == TransactionType.INCOME ? "+"
                    : item.type == TransactionType.EXPENSE ? "-" : "") + CurrencyFormatter.format(item.amount));
            holder.binding.getRoot().setOnClickListener(v -> EditRecurringDialog.create(item.id)
                    .show(getChildFragmentManager(), "EditRecurringDialog"));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static class Holder extends RecyclerView.ViewHolder {
        final ItemAccountBinding binding;

        Holder(ItemAccountBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
