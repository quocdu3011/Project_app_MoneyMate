package com.example.moneymate.presentation.screen.debt;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.DialogRepayDebtBinding;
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
public class RepayDebtDialog extends DialogFragment {
    private DialogRepayDebtBinding binding;
    private DebtViewModel viewModel;
    private List<Account> accounts;
    private Debt debt;
    private long date;

    public static RepayDebtDialog create(long id) {
        RepayDebtDialog dialog = new RepayDebtDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogRepayDebtBinding.inflate(getLayoutInflater());
        viewModel = new ViewModelProvider(requireParentFragment()).get(DebtViewModel.class);
        debt = viewModel.find(requireArguments().getLong("id"));
        accounts = viewModel.getAccounts().getValue();
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot());
        if (debt == null || accounts == null) { // tiến trình bị khởi tạo lại, dữ liệu chưa tải
            dismiss();
            return builder.create();
        }

        binding.etAmount.setText(AmountInput.toText(debt.getRemaining()));
        binding.spinnerAccount.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                accounts.stream().map(Account::getName).collect(Collectors.toList())));
        date = savedInstanceState != null ? savedInstanceState.getLong("date") : DateUtils.now();
        updateDate();
        binding.btnDate.setOnClickListener(v -> pickDate());

        AlertDialog dialog = builder.setTitle(debt.isLent() ? debt.getPerson() + " trả nợ" : "Trả nợ " + debt.getPerson())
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
            updateDate();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth()).show();
    }

    private void updateDate() {
        binding.btnDate.setText("Ngày trả: " + DateUtils.formatDate(date));
    }

    private void save() {
        Double amount = AmountInput.parse(binding.etAmount);
        if (amount == null || amount <= 0) {
            binding.etAmount.setError("Số tiền phải lớn hơn 0");
            return;
        }
        if (amount > debt.getRemaining()) {
            binding.etAmount.setError("Chỉ còn nợ " + CurrencyFormatter.format(debt.getRemaining())
                    + ". Tiền lãi hãy ghi thành giao dịch riêng");
            return;
        }
        viewModel.repay(debt, amount, accounts.get(binding.spinnerAccount.getSelectedItemPosition()).getId(), date);
        dismiss();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("date", date);
    }
}
