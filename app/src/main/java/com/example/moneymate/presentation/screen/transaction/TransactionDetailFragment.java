package com.example.moneymate.presentation.screen.transaction;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.example.moneymate.R;
import com.example.moneymate.databinding.FragmentTransactionDetailBinding;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class TransactionDetailFragment extends Fragment {
    private FragmentTransactionDetailBinding binding;
    private TransactionViewModel viewModel;
    private long transactionId = -1;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTransactionDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TransactionViewModel.class);

        if (getArguments() != null) {
            transactionId = getArguments().getLong("transactionId", -1);
        }

        binding.toolbar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        binding.toolbar.setOnMenuItemClickListener(item -> {
            Bundle args = new Bundle();
            args.putLong("transactionId", transactionId);
            Navigation.findNavController(view).navigate(R.id.addTransactionFragment, args);
            return true;
        });

        if (transactionId != -1) {
            viewModel.loadTransaction(transactionId);
        }

        viewModel.getSelectedTransaction().observe(getViewLifecycleOwner(), t -> bindTransaction());
        viewModel.getCategories().observe(getViewLifecycleOwner(), c -> bindTransaction());
        viewModel.getAccounts().observe(getViewLifecycleOwner(), a -> bindTransaction());
        viewModel.getDone().observe(getViewLifecycleOwner(), message -> {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).navigateUp();
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());

        binding.btnDeleteTransaction.setOnClickListener(v -> confirmDelete());
    }

    private void bindTransaction() {
        Transaction t = viewModel.getSelectedTransaction().getValue();
        if (t == null) return;
        String amount = CurrencyFormatter.format(t.getAmount());
        int color;
        boolean debt = t.getType().isDebt();
        // Số tiền và người vay sửa trong Sổ nợ; form sửa giao dịch không hiểu hai loại này.
        binding.toolbar.getMenu().findItem(R.id.action_edit).setVisible(!debt);
        binding.tvDetailType.setText(t.getType().label);
        if (debt) {
            binding.tvDetailAmount.setText((t.getType() == TransactionType.DEBT_IN ? "+" : "-") + amount);
            color = R.color.color_transfer;
        } else if (t.getType() == TransactionType.INCOME) {
            binding.tvDetailAmount.setText("+" + amount);
            color = R.color.color_income;
        } else if (t.getType() == TransactionType.EXPENSE) {
            binding.tvDetailAmount.setText("-" + amount);
            color = R.color.color_expense;
        } else {
            binding.tvDetailAmount.setText(amount);
            color = R.color.color_transfer;
        }
        binding.tvDetailAmount.setTextColor(ContextCompat.getColor(requireContext(), color));
        binding.tvDetailDate.setText(DateUtils.formatDate(t.getDate()));
        binding.tvDetailNote.setText(t.getNote());

        String category = "—";
        List<Category> categories = viewModel.getCategories().getValue();
        if (categories != null) {
            for (Category c : categories) if (c.getId() == t.getCategoryId()) category = c.getName();
        }
        binding.tvDetailCategory.setText(category);
        binding.tvDetailAccount.setText(accountName(t.getAccountId()));
        boolean transfer = t.getType() == TransactionType.TRANSFER;
        binding.rowToAccount.setVisibility(transfer ? View.VISIBLE : View.GONE);
        binding.tvDetailToAccount.setText(accountName(t.getToAccountId()));
    }

    private String accountName(@Nullable Long id) {
        List<Account> accounts = viewModel.getAccounts().getValue();
        if (id != null && accounts != null) {
            for (Account a : accounts) if (a.getId() == id) return a.getName();
        }
        return "—";
    }

    private void confirmDelete() {
        Transaction t = viewModel.getSelectedTransaction().getValue();
        if (t == null) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa giao dịch")
                .setMessage(t.getDebtId() != null
                        ? "Số dư ví sẽ được hoàn lại. Khoản nợ vẫn còn trong Sổ nợ; nếu đây là một lần trả thì "
                                + "số còn nợ tăng lại như trước khi trả."
                        : "Số dư ví sẽ được hoàn lại. Nếu giao dịch này có lịch định kỳ, lịch đó cũng dừng.")
                .setPositiveButton("Xóa", (dialog, which) -> deleteTransaction())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void deleteTransaction() {
        Transaction transaction = viewModel.getSelectedTransaction().getValue();
        if (transaction != null) {
            viewModel.deleteTransaction(transaction);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
