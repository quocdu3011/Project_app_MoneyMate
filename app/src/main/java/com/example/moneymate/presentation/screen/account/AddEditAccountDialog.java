package com.example.moneymate.presentation.screen.account;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.DialogAddEditAccountBinding;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.enums.AccountType;
import com.example.moneymate.util.AmountInput;

import java.util.Arrays;
import java.util.List;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddEditAccountDialog extends DialogFragment {

    private DialogAddEditAccountBinding binding;
    private AccountViewModel viewModel;

    private static final AccountType[] TYPES = AccountType.values();
    private Account editing;
    private static final String[] COLORS = {
            "#4CAF50", "#2196F3", "#9C27B0", "#F44336", "#FF9800"};

    public static AddEditAccountDialog create(long id) {
        AddEditAccountDialog dialog = new AddEditAccountDialog();
        Bundle args = new Bundle();
        args.putLong("id", id);
        dialog.setArguments(args);
        return dialog;
    }

    @Nullable
    private Account findEditing() {
        long id = requireArguments().getLong("id");
        List<Account> list = viewModel.getAccounts().getValue();
        if (id != 0 && list != null) {
            for (Account item : list) if (item.getId() == id) return item;
        }
        return null;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogAddEditAccountBinding.inflate(LayoutInflater.from(requireContext()));
        viewModel = new ViewModelProvider(requireParentFragment()).get(AccountViewModel.class);

        binding.spinnerAccountType.setAdapter(new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_dropdown_item, Arrays.stream(TYPES).map(t -> t.label).toArray(String[]::new)));

        editing = findEditing();
        // Tiến trình bị khởi tạo lại, dữ liệu chưa tải: đóng lại để không lưu nhầm thành mục mới.
        if (editing == null && requireArguments().getLong("id") != 0) dismiss();
        if (editing != null) {
            binding.tvDialogTitle.setText("Sửa tài khoản");
            binding.etAccountName.setText(editing.getName());
            binding.etAccountBalance.setText(AmountInput.toText(editing.getBalance()));
            binding.spinnerAccountType.setSelection(editing.getType().ordinal());
            // Luôn phải còn ít nhất một tài khoản để ghi giao dịch.
            if (viewModel.getAccounts().getValue().size() > 1) {
                binding.btnDelete.setVisibility(View.VISIBLE);
                binding.btnDelete.setOnClickListener(v -> confirmDelete(editing));
            }
        }
        binding.btnSaveAccount.setOnClickListener(v -> saveAccount());
        binding.btnCancel.setOnClickListener(v -> dismiss());

        viewModel.getSaveSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                viewModel.onSaveHandled();
                Toast.makeText(requireContext(), "Đã lưu tài khoản", Toast.LENGTH_SHORT).show();
                dismiss();
            }
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot())
                .create();
    }

    private void saveAccount() {
        String name = binding.etAccountName.getText() != null
                ? binding.etAccountName.getText().toString().trim() : "";
        if (name.isEmpty()) {
            binding.etAccountName.setError("Vui lòng nhập tên tài khoản");
            return;
        }

        Double balance = binding.etAccountBalance.getText().length() == 0
                ? Double.valueOf(0) : AmountInput.parse(binding.etAccountBalance);
        if (balance == null) {
            binding.etAccountBalance.setError("Số tiền không hợp lệ");
            return;
        }
        int pos = binding.spinnerAccountType.getSelectedItemPosition();
        Account account = new Account();
        account.setName(name);
        account.setType(TYPES[pos]);
        account.setBalance(balance);
        account.setColor(COLORS[pos]);
        account.setIcon("ic_account");
        if (editing != null) {
            account.setId(editing.getId());
            account.setDefault(editing.isDefault());
            account.setCreatedAt(editing.getCreatedAt());
        }

        viewModel.saveAccount(account);
    }

    private void confirmDelete(Account item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa \"" + item.getName() + "\"?")
                .setMessage("Toàn bộ giao dịch của tài khoản này cũng sẽ bị xóa vĩnh viễn.")
                .setPositiveButton("Xóa", (d, w) -> {
                    viewModel.deleteAccount(item);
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
