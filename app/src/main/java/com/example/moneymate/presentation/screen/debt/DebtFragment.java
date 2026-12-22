package com.example.moneymate.presentation.screen.debt;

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

import com.example.moneymate.databinding.FragmentSimpleListBinding;
import com.example.moneymate.domain.model.Debt;
import com.example.moneymate.presentation.adapter.DebtAdapter;
import com.example.moneymate.util.CurrencyFormatter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class DebtFragment extends Fragment {
    private FragmentSimpleListBinding binding;
    private DebtViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSimpleListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DebtViewModel.class);
        DebtAdapter adapter = new DebtAdapter(this::showActions);
        binding.rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvItems.setAdapter(adapter);
        binding.toolbar.setTitle("Sổ nợ");
        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.tvEmpty.setText("Chưa có khoản nợ nào.\nNhấn + để ghi khoản cho vay hoặc đi vay.");
        binding.fabAdd.setVisibility(View.VISIBLE);
        binding.fabAdd.setOnClickListener(v -> edit(0));
        viewModel.getDebts().observe(getViewLifecycleOwner(), debts -> {
            adapter.submitList(debts);
            binding.toolbar.setSubtitle(debts.isEmpty() ? null : summary(debts));
            binding.tvEmpty.setVisibility(debts.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
    }

    private static String summary(List<Debt> debts) {
        double receivable = 0, payable = 0;
        for (Debt d : debts) {
            if (d.isLent()) receivable += d.getRemaining();
            else payable += d.getRemaining();
        }
        return "Phải thu " + CurrencyFormatter.format(receivable) + " · Phải trả " + CurrencyFormatter.format(payable);
    }

    private void showActions(Debt debt) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle((debt.isLent() ? "Cho " + debt.getPerson() + " vay" : "Vay " + debt.getPerson()))
                .setMessage(debt.getNote().isEmpty() ? null : debt.getNote())
                .setNegativeButton("Xóa", (d, w) -> confirmDelete(debt))
                .setNeutralButton("Sửa", (d, w) -> edit(debt.getId()));
        if (!debt.isSettled()) {
            builder.setPositiveButton(debt.isLent() ? "Thu nợ" : "Trả nợ", (d, w) -> repay(debt));
        }
        builder.show();
    }

    private void edit(long id) {
        AddEditDebtDialog.create(id).show(getChildFragmentManager(), "AddEditDebtDialog");
    }

    private void repay(Debt debt) {
        if (viewModel.getAccounts().getValue() == null || viewModel.getAccounts().getValue().isEmpty()) {
            Toast.makeText(requireContext(), "Vui lòng thêm tài khoản trước", Toast.LENGTH_SHORT).show();
            return;
        }
        RepayDebtDialog.create(debt.getId()).show(getChildFragmentManager(), "RepayDebtDialog");
    }

    private void confirmDelete(Debt debt) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa khoản nợ của " + debt.getPerson() + "?")
                .setMessage("Chỉ xóa khỏi sổ: giao dịch đã ghi và số dư ví giữ nguyên.\n\n"
                        + "Xóa cả giao dịch: dùng khi ghi nhầm, số dư ví được hoàn lại.")
                .setPositiveButton("Chỉ xóa khỏi sổ", (d, w) -> viewModel.delete(debt, false))
                .setNegativeButton("Xóa cả giao dịch", (d, w) -> viewModel.delete(debt, true))
                .setNeutralButton("Hủy", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
