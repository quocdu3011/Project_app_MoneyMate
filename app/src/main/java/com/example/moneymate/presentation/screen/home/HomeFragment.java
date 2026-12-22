package com.example.moneymate.presentation.screen.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.moneymate.R;
import com.example.moneymate.databinding.FragmentHomeBinding;
import com.example.moneymate.presentation.adapter.TransactionAdapter;
import com.example.moneymate.util.CurrencyFormatter;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        TransactionAdapter adapter = new TransactionAdapter(transaction -> {
            Bundle bundle = new Bundle();
            bundle.putLong("transactionId", transaction.getId());
            Navigation.findNavController(view).navigate(R.id.action_home_to_transactionDetail, bundle);
        });
        binding.rvRecentTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentTransactions.setAdapter(adapter);

        openOnClick(binding.btnSettings, R.id.settingsFragment);
        openOnClick(binding.btnAccount, R.id.accountFragment);
        openOnClick(binding.btnGoals, R.id.goalFragment);
        openOnClick(binding.btnDebts, R.id.debtFragment);
        openOnClick(binding.btnRecurring, R.id.recurringFragment);
        openOnClick(binding.btnCategories, R.id.categoryFragment);
        binding.btnToggleBalance.setOnClickListener(v -> viewModel.toggleBalance());
        // Chuyển tab thay vì đẩy thêm màn hình lên back stack
        binding.btnSeeAll.setOnClickListener(v -> ((BottomNavigationView) requireActivity()
                .findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.transactionListFragment));

        viewModel.getMonthLabel().observe(getViewLifecycleOwner(), binding.tvMonthLabel::setText);
        viewModel.getBalanceCheck().observe(getViewLifecycleOwner(), needed -> showBalanceCheck());
        viewModel.getBalanceHidden().observe(getViewLifecycleOwner(), hidden -> showAmounts());
        viewModel.getTotalBalance().observe(getViewLifecycleOwner(), v -> showAmounts());
        viewModel.getMonthlyIncome().observe(getViewLifecycleOwner(), v -> showAmounts());
        viewModel.getMonthlyExpense().observe(getViewLifecycleOwner(), v -> showAmounts());
        viewModel.getRecentTransactions().observe(getViewLifecycleOwner(), transactions -> {
            adapter.submitList(new ArrayList<>(transactions));
            binding.tvEmptyState.setVisibility(transactions.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getCategories().observe(getViewLifecycleOwner(), adapter::setCategories);
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshMonth();
    }

    private void showBalanceCheck() {
        if (!viewModel.needsBalanceCheck()) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Kiểm tra lại số dư")
                .setMessage("Phiên bản cũ có thể tính lệch số dư khi bạn xóa giao dịch hoặc chuyển khoản. "
                        + "Hãy đối chiếu từng tài khoản và sửa lại nếu cần.\n\n"
                        + "Với giao dịch chuyển khoản cũ, bạn có thể mở ra, chọn Sửa và thêm ví nhận.")
                .setCancelable(false)
                .setPositiveButton("Xem tài khoản", (d, w) -> {
                    viewModel.onBalanceChecked();
                    Navigation.findNavController(requireView()).navigate(R.id.accountFragment);
                })
                .setNegativeButton("Đã hiểu", (d, w) -> viewModel.onBalanceChecked())
                .show();
    }

    private void openOnClick(View button, int destination) {
        button.setOnClickListener(v -> Navigation.findNavController(v).navigate(destination));
    }

    private void showAmounts() {
        showAmount(binding.tvTotalBalance, viewModel.getTotalBalance());
        showAmount(binding.tvMonthlyIncome, viewModel.getMonthlyIncome());
        showAmount(binding.tvMonthlyExpense, viewModel.getMonthlyExpense());
    }

    private void showAmount(TextView view, LiveData<Double> amount) {
        view.setText(Boolean.TRUE.equals(viewModel.getBalanceHidden().getValue())
                ? "••••••" : CurrencyFormatter.format(amount.getValue()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
