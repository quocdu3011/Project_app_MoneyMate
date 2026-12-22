package com.example.moneymate.presentation.screen.budget;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.DialogAddEditBudgetBinding;
import com.example.moneymate.domain.model.Budget;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.AmountInput;
import com.example.moneymate.util.DateUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddEditBudgetDialog extends DialogFragment {

    private DialogAddEditBudgetBinding binding;
    private BudgetViewModel viewModel;
    private Budget editing;
    private List<Category> categoryList = new ArrayList<>();

    public static AddEditBudgetDialog create(long id) {
        AddEditBudgetDialog dialog = new AddEditBudgetDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        dialog.setArguments(args);
        return dialog;
    }

    @Nullable
    private Budget findEditing() {
        long id = requireArguments().getLong("id");
        List<Budget> list = viewModel.getBudgets().getValue();
        if (id != 0 && list != null) {
            for (Budget item : list) if (item.getId() == id) return item;
        }
        return null;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogAddEditBudgetBinding.inflate(LayoutInflater.from(requireContext()));
        viewModel = new ViewModelProvider(requireParentFragment()).get(BudgetViewModel.class);

        int month = viewModel.getCurrentMonth();
        int year = viewModel.getCurrentYear();
        binding.tvBudgetMonth.setText(DateUtils.formatMonthYear(month, year));

        editing = findEditing();
        // Tiến trình bị khởi tạo lại, dữ liệu chưa tải: đóng lại để không lưu nhầm thành mục mới.
        if (editing == null && requireArguments().getLong("id") != 0) dismiss();
        if (editing != null) {
            binding.tvDialogTitle.setText("Sửa ngân sách");
            binding.etBudgetAmount.setText(AmountInput.toText(editing.getAmount()));
            binding.btnDelete.setVisibility(View.VISIBLE);
            binding.btnDelete.setOnClickListener(v -> confirmDelete(editing));
        }

        viewModel.getCategories().observe(this, categories -> {
            // Ngân sách chỉ áp dụng cho danh mục chi tiêu
            categoryList = categories.stream().filter(c -> c.getType() == TransactionType.EXPENSE)
                    .collect(Collectors.toList());
            List<String> names = new ArrayList<>();
            for (Category c : categoryList) names.add(c.getName());
            binding.spinnerBudgetCategory.setAdapter(new ArrayAdapter<>(
                    requireContext(), android.R.layout.simple_spinner_dropdown_item, names));
            if (editing != null) {
                for (int i = 0; i < categoryList.size(); i++) {
                    if (categoryList.get(i).getId() == editing.getCategoryId()) {
                        binding.spinnerBudgetCategory.setSelection(i);
                    }
                }
                binding.spinnerBudgetCategory.setEnabled(false);
            }
        });

        binding.btnSaveBudget.setOnClickListener(v -> saveBudget());
        binding.btnCancel.setOnClickListener(v -> dismiss());

        viewModel.getSaveSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                viewModel.onSaveHandled();
                Toast.makeText(requireContext(), "Đã lưu ngân sách", Toast.LENGTH_SHORT).show();
                dismiss();
            }
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot())
                .create();
    }

    private void saveBudget() {
        if (categoryList.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có danh mục", Toast.LENGTH_SHORT).show();
            return;
        }
        Double amount = AmountInput.parse(binding.etBudgetAmount);
        if (amount == null || amount <= 0) {
            binding.etBudgetAmount.setError("Hạn mức phải lớn hơn 0");
            return;
        }

        int pos = binding.spinnerBudgetCategory.getSelectedItemPosition();
        Budget budget = new Budget();
        budget.setCategoryId(categoryList.get(pos).getId());
        budget.setAmount(amount);
        budget.setMonth(viewModel.getCurrentMonth());
        budget.setYear(viewModel.getCurrentYear());

        viewModel.saveBudget(budget);
    }

    private void confirmDelete(Budget item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa ngân sách này?")
                .setMessage("Các giao dịch không bị ảnh hưởng.")
                .setPositiveButton("Xóa", (d, w) -> {
                    viewModel.deleteBudget(item);
                    dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
