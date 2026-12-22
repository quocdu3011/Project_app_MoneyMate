package com.example.moneymate.presentation.screen.category;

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

import com.example.moneymate.databinding.DialogAddEditCategoryBinding;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.CategoryIcons;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddEditCategoryDialog extends DialogFragment {

    private DialogAddEditCategoryBinding binding;
    private CategoryViewModel viewModel;
    private Category editing;
    private static final List<String> ICON_KEYS = new ArrayList<>(CategoryIcons.EMOJI.keySet());

    private static final List<String> COLOR_LABELS = Arrays.asList(
            "Đỏ", "Cam", "Vàng", "Xanh lá", "Xanh dương", "Tím", "Hồng", "Nâu", "Xám",
            "Cam đỏ", "Chàm", "Xám xanh", "Xanh ngọc", "Xanh nõn chuối", "Hồng đậm");
    private static final String[] COLOR_VALUES = {
            "#F44336", "#FF9800", "#FFEB3B", "#4CAF50", "#2196F3",
            "#9C27B0", "#E91E63", "#795548", "#9E9E9E",
            "#FF5722", "#3F51B5", "#607D8B", "#00BCD4", "#8BC34A", "#FF4081"};

    public static AddEditCategoryDialog create(long id, TransactionType type) {
        AddEditCategoryDialog dialog = new AddEditCategoryDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        args.putString("type", type.name());
        dialog.setArguments(args);
        return dialog;
    }

    @Nullable
    private Category findEditing() {
        long id = requireArguments().getLong("id");
        List<Category> list = viewModel.getCategories().getValue();
        if (id != 0 && list != null) {
            for (Category item : list) if (item.getId() == id) return item;
        }
        return null;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogAddEditCategoryBinding.inflate(LayoutInflater.from(requireContext()));
        viewModel = new ViewModelProvider(requireParentFragment()).get(CategoryViewModel.class);

        binding.spinnerCategoryColor.setAdapter(new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_dropdown_item, COLOR_LABELS));

        binding.spinnerCategoryIcon.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, new ArrayList<>(CategoryIcons.EMOJI.values())));
        editing = findEditing();
        // Tiến trình bị khởi tạo lại, dữ liệu chưa tải: đóng lại để không lưu nhầm thành mục mới.
        if (editing == null && requireArguments().getLong("id") != 0) dismiss();
        String type = editing != null ? editing.getType().name() : requireArguments().getString("type");
        binding.rgCategoryType.check(TransactionType.INCOME.name().equals(type)
                ? binding.rbIncome.getId() : binding.rbExpense.getId());
        if (editing != null) {
            binding.tvDialogTitle.setText("Sửa danh mục");
            binding.etCategoryName.setText(editing.getName());
            binding.spinnerCategoryIcon.setSelection(Math.max(ICON_KEYS.indexOf(editing.getIcon()), 0));
            binding.spinnerCategoryColor.setSelection(
                    Math.max(Arrays.asList(COLOR_VALUES).indexOf(editing.getColor()), 0));
            // Đổi loại sẽ làm sai lệch các giao dịch đã ghi.
            binding.rbIncome.setEnabled(false);
            binding.rbExpense.setEnabled(false);
            binding.btnDelete.setVisibility(View.VISIBLE);
            binding.btnDelete.setOnClickListener(v -> confirmDelete(editing));
        }
        binding.btnSaveCategory.setOnClickListener(v -> saveCategory());
        binding.btnCancel.setOnClickListener(v -> dismiss());

        viewModel.getSaveSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                viewModel.onSaveHandled();
                Toast.makeText(requireContext(), "Đã lưu danh mục", Toast.LENGTH_SHORT).show();
                dismiss();
            }
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot())
                .create();
    }

    private void saveCategory() {
        String name = binding.etCategoryName.getText() != null
                ? binding.etCategoryName.getText().toString().trim() : "";
        if (name.isEmpty()) {
            binding.etCategoryName.setError("Vui lòng nhập tên danh mục");
            return;
        }

        TransactionType type = binding.rbIncome.isChecked()
                ? TransactionType.INCOME : TransactionType.EXPENSE;
        int colorPos = binding.spinnerCategoryColor.getSelectedItemPosition();

        Category category = new Category();
        category.setName(name);
        category.setType(type);
        category.setColor(COLOR_VALUES[colorPos]);
        category.setIcon(ICON_KEYS.get(binding.spinnerCategoryIcon.getSelectedItemPosition()));
        if (editing != null) {
            category.setId(editing.getId());
            category.setParentId(editing.getParentId());
            category.setBudgetLimit(editing.getBudgetLimit());
            category.setCreatedAt(editing.getCreatedAt());
        }

        viewModel.saveCategory(category);
    }

    private void confirmDelete(Category item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa \"" + item.getName() + "\"?")
                .setMessage("Giao dịch cũ vẫn được giữ nhưng chuyển thành chưa phân loại. Ngân sách của danh mục này sẽ bị xóa.")
                .setPositiveButton("Xóa", (d, w) -> {
                    viewModel.deleteCategory(item);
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
