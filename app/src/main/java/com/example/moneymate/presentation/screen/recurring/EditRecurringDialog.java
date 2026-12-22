package com.example.moneymate.presentation.screen.recurring;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.DialogEditRecurringBinding;
import com.example.moneymate.domain.model.RecurringInfo;
import com.example.moneymate.domain.model.enums.Frequency;
import com.example.moneymate.util.AmountInput;
import com.example.moneymate.util.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class EditRecurringDialog extends DialogFragment {
    private DialogEditRecurringBinding binding;
    private RecurringViewModel viewModel;
    private RecurringInfo item;
    private long next;
    private long endDate; // 0 nếu lặp mãi

    public static EditRecurringDialog create(long id) {
        EditRecurringDialog dialog = new EditRecurringDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogEditRecurringBinding.inflate(getLayoutInflater());
        viewModel = new ViewModelProvider(requireParentFragment()).get(RecurringViewModel.class);
        binding.spinnerFrequency.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                Arrays.stream(Frequency.values()).map(f -> f.label).collect(Collectors.toList())));
        List<RecurringInfo> items = viewModel.getItems().getValue();
        if (items != null) {
            for (RecurringInfo i : items) if (i.id == requireArguments().getLong("id")) item = i;
        }
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot());
        if (item == null) { // tiến trình bị khởi tạo lại, dữ liệu chưa tải
            dismiss();
            return builder.create();
        }

        binding.etAmount.setText(AmountInput.toText(item.amount));
        binding.spinnerFrequency.setSelection(item.frequency.ordinal());
        next = savedInstanceState != null ? savedInstanceState.getLong("next") : item.nextOccurrence;
        endDate = savedInstanceState != null ? savedInstanceState.getLong("end")
                : item.endDate == null ? 0 : item.endDate;
        updateDates();
        binding.btnNextDate.setOnClickListener(v -> pickNext());
        binding.btnEndDate.setOnClickListener(v -> pickEnd());

        AlertDialog dialog = builder.setTitle(RecurringFragment.title(item))
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .setNeutralButton("Dừng lặp", (d, w) ->
                        ((RecurringFragment) requireParentFragment()).confirmStop(item))
                .create();
        // Gắn listener sau khi hiện để nhập sai không làm đóng hộp thoại.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save()));
        return dialog;
    }

    private void pickNext() {
        LocalDate date = DateUtils.toLocalDate(next);
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (p, y, m, d) -> {
            LocalDate chosen = LocalDate.of(y, m + 1, d);
            // Chọn lại đúng ngày cũ thì không coi là đổi lịch.
            next = chosen.equals(DateUtils.toLocalDate(item.nextOccurrence))
                    ? item.nextOccurrence : DateUtils.startOfDay(chosen);
            updateDates();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
        picker.getDatePicker().setMinDate(DateUtils.startOfDay(LocalDate.now())); // không ghi bù vào quá khứ
        picker.show();
    }

    private void pickEnd() {
        LocalDate date = endDate == 0 ? DateUtils.toLocalDate(next).plusYears(1) : DateUtils.toLocalDate(endDate);
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (p, y, m, d) -> {
            endDate = DateUtils.endOfDay(LocalDate.of(y, m + 1, d)); // kỳ rơi đúng ngày kết thúc vẫn được ghi
            updateDates();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
        picker.setButton(DialogInterface.BUTTON_NEUTRAL, "Lặp mãi", (d, w) -> {
            endDate = 0;
            updateDates();
        });
        picker.show();
    }

    private void updateDates() {
        binding.btnNextDate.setText("Kỳ tới: " + DateUtils.formatDate(next));
        binding.btnEndDate.setText(endDate == 0 ? "Ngày kết thúc: lặp mãi"
                : "Ngày kết thúc: " + DateUtils.formatDate(endDate));
        binding.tvEndError.setVisibility(View.GONE);
    }

    private void save() {
        Double amount = AmountInput.parse(binding.etAmount);
        if (amount == null || amount <= 0) {
            binding.etAmount.setError("Số tiền phải lớn hơn 0");
            return;
        }
        if (endDate != 0 && endDate < next) {
            binding.tvEndError.setVisibility(View.VISIBLE);
            return;
        }
        viewModel.update(item, amount, Frequency.values()[binding.spinnerFrequency.getSelectedItemPosition()],
                next, endDate == 0 ? null : endDate);
        dismiss();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("next", next);
        out.putLong("end", endDate);
    }
}
