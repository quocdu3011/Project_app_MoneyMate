package com.example.moneymate.presentation.screen.goal;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.DialogAddEditGoalBinding;
import com.example.moneymate.domain.model.Goal;
import com.example.moneymate.util.AmountInput;
import com.example.moneymate.util.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddEditGoalDialog extends DialogFragment {
    private DialogAddEditGoalBinding binding;
    private GoalViewModel viewModel;
    private Goal editing;
    private Long deadline;

    public static AddEditGoalDialog create(long id) {
        AddEditGoalDialog dialog = new AddEditGoalDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogAddEditGoalBinding.inflate(getLayoutInflater());
        viewModel = new ViewModelProvider(requireParentFragment()).get(GoalViewModel.class);
        long id = requireArguments().getLong("id");
        List<Goal> goals = viewModel.getGoals().getValue();
        if (id != 0 && goals != null) {
            for (Goal g : goals) if (g.getId() == id) editing = g;
        }
        if (id != 0 && editing == null) dismiss(); // tiến trình bị khởi tạo lại, dữ liệu chưa tải

        if (editing != null) {
            binding.etGoalName.setText(editing.getName());
            binding.etGoalTarget.setText(AmountInput.toText(editing.getTargetAmount()));
            binding.etGoalSaved.setText(AmountInput.toText(editing.getSavedAmount()));
            deadline = editing.getDeadline();
        }
        updateDeadline();
        binding.btnGoalDeadline.setOnClickListener(v -> pickDeadline());

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(editing == null ? "Thêm mục tiêu" : "Sửa mục tiêu")
                .setView(binding.getRoot())
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null);
        if (editing != null) builder.setNeutralButton("Xóa", (d, w) -> viewModel.delete(editing));
        AlertDialog dialog = builder.create();
        // Gắn listener sau khi hiện để nhập sai không làm đóng hộp thoại.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save()));
        return dialog;
    }

    private void pickDeadline() {
        LocalDate date = deadline == null ? LocalDate.now().plusMonths(6) : DateUtils.toLocalDate(deadline);
        new DatePickerDialog(requireContext(), (picker, y, m, d) -> {
            deadline = DateUtils.startOfDay(LocalDate.of(y, m + 1, d));
            updateDeadline();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }

    private void updateDeadline() {
        binding.btnGoalDeadline.setText(deadline == null
                ? "Chọn hạn hoàn thành" : "Hạn: " + DateUtils.formatDate(deadline));
    }

    private void save() {
        String name = binding.etGoalName.getText().toString().trim();
        if (name.isEmpty()) {
            binding.etGoalName.setError("Vui lòng nhập tên mục tiêu");
            return;
        }
        Double target = AmountInput.parse(binding.etGoalTarget);
        if (target == null || target <= 0) {
            binding.etGoalTarget.setError("Số tiền phải lớn hơn 0");
            return;
        }
        EditText savedField = binding.etGoalSaved;
        Double saved = savedField.getText().length() == 0 ? Double.valueOf(0) : AmountInput.parse(savedField);
        if (saved == null) {
            savedField.setError("Số tiền không hợp lệ");
            return;
        }
        viewModel.save(new Goal(editing == null ? 0 : editing.getId(), name, target, saved, deadline,
                editing == null ? 0 : editing.getCreatedAt()));
        dismiss();
    }
}
