package com.example.moneymate.presentation.screen.debt;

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

import com.example.moneymate.databinding.DialogAddEditDebtBinding;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Debt;
import com.example.moneymate.util.AmountInput;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddEditDebtDialog extends DialogFragment {
    private DialogAddEditDebtBinding binding;
    private DebtViewModel viewModel;
    private List<Account> accounts;
    private Debt editing;
    private long date;
    private long dueDate; // 0 nếu không có hạn

    public static AddEditDebtDialog create(long id) {
        AddEditDebtDialog dialog = new AddEditDebtDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogAddEditDebtBinding.inflate(getLayoutInflater());
        viewModel = new ViewModelProvider(requireParentFragment()).get(DebtViewModel.class);
        long id = requireArguments().getLong("id");
        editing = viewModel.find(id);
        accounts = viewModel.getAccounts().getValue();
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot());
        if (accounts == null || (id != 0 && editing == null)) { // tiến trình bị khởi tạo lại, dữ liệu chưa tải
            dismiss();
            return builder.create();
        }

        List<String> names = accounts.stream().map(Account::getName).collect(Collectors.toList());
        names.add("Không ghi vào ví (nợ có từ trước)");
        binding.spinnerAccount.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, names));
        date = DateUtils.now();
        if (editing != null) {
            // Đổi loại hoặc ví sẽ làm sai các lần trả đã ghi.
            binding.rgKind.setVisibility(View.GONE);
            binding.layoutAccount.setVisibility(View.GONE);
            binding.etPerson.setText(editing.getPerson());
            binding.etAmount.setText(AmountInput.toText(editing.getAmount()));
            binding.etNote.setText(editing.getNote());
            date = editing.getDate();
            dueDate = editing.getDueDate() == null ? 0 : editing.getDueDate();
        }
        if (savedInstanceState != null) {
            date = savedInstanceState.getLong("date");
            dueDate = savedInstanceState.getLong("dueDate");
        }
        updateDates();
        binding.btnDate.setOnClickListener(v -> pickDate());
        binding.btnDueDate.setOnClickListener(v -> pickDueDate());

        AlertDialog dialog = builder
                .setTitle(editing == null ? "Thêm khoản nợ" : editing.isLent() ? "Sửa khoản cho vay" : "Sửa khoản đi vay")
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();
        // Gắn listener sau khi hiện để nhập sai không làm đóng hộp thoại.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save()));
        return dialog;
    }

    private void pickDate() {
        LocalDate current = DateUtils.toLocalDate(date);
        new DatePickerDialog(requireContext(), (p, y, m, d) -> {
            date = DateUtils.atCurrentTime(LocalDate.of(y, m + 1, d));
            updateDates();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth()).show();
    }

    private void pickDueDate() {
        LocalDate current = dueDate == 0 ? LocalDate.now().plusMonths(1) : DateUtils.toLocalDate(dueDate);
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (p, y, m, d) -> {
            dueDate = DateUtils.startOfDay(LocalDate.of(y, m + 1, d));
            updateDates();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth());
        picker.setButton(DialogInterface.BUTTON_NEUTRAL, "Không có hạn", (d, w) -> {
            dueDate = 0;
            updateDates();
        });
        picker.show();
    }

    private void updateDates() {
        binding.btnDate.setText("Ngày vay: " + DateUtils.formatDate(date));
        binding.btnDueDate.setText(dueDate == 0 ? "Hạn trả: không có" : "Hạn trả: " + DateUtils.formatDate(dueDate));
    }

    private void save() {
        String person = binding.etPerson.getText().toString().trim();
        if (person.isEmpty()) {
            binding.etPerson.setError("Vui lòng nhập tên");
            return;
        }
        Double amount = AmountInput.parse(binding.etAmount);
        if (amount == null || amount <= 0) {
            binding.etAmount.setError("Số tiền phải lớn hơn 0");
            return;
        }
        if (editing != null && amount < editing.getPaid()) {
            binding.etAmount.setError("Đã trả " + CurrencyFormatter.format(editing.getPaid())
                    + ", số tiền không được nhỏ hơn");
            return;
        }
        Debt debt = new Debt();
        debt.setId(editing == null ? 0 : editing.getId());
        debt.setLent(editing == null ? binding.rbLent.isChecked() : editing.isLent());
        debt.setPerson(person);
        debt.setAmount(amount);
        debt.setDate(date);
        debt.setDueDate(dueDate == 0 ? null : dueDate);
        debt.setNote(binding.etNote.getText().toString().trim());
        int account = binding.spinnerAccount.getSelectedItemPosition();
        viewModel.save(debt, account < accounts.size() ? accounts.get(account).getId() : null);
        dismiss();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("date", date);
        out.putLong("dueDate", dueDate);
    }
}
