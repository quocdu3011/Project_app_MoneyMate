package com.example.moneymate.presentation.screen.transaction;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.moneymate.R;
import com.example.moneymate.databinding.FragmentTransactionListBinding;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.presentation.adapter.TransactionAdapter;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class TransactionListFragment extends Fragment {
    private FragmentTransactionListBinding binding;
    private TransactionListViewModel viewModel;

    /** Mở danh sách chỉ gồm một danh mục trong một khoảng thời gian (dùng từ báo cáo). */
    public static Bundle scope(long categoryId, String label, long start, long end) {
        Bundle args = new Bundle();
        args.putLong("categoryId", categoryId);
        args.putString("label", label);
        args.putLong("start", start);
        args.putLong("end", end);
        return args;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTransactionListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TransactionListViewModel.class);

        TransactionAdapter adapter = new TransactionAdapter(transaction -> {
            Bundle bundle = new Bundle();
            bundle.putLong("transactionId", transaction.getId());
            Navigation.findNavController(view).navigate(R.id.action_transactions_to_detail, bundle);
        });
        binding.rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTransactions.setAdapter(adapter);

        viewModel.getRows().observe(getViewLifecycleOwner(), rows -> {
            adapter.submitList(rows);
            binding.tvEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getCategories().observe(getViewLifecycleOwner(), adapter::setCategories);

        setupScope();
    }

    // Trạng thái ô tìm kiếm và chip được khôi phục trước bước này, nên gắn listener ở đây để không lọc thừa.
    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { viewModel.setQuery(s.toString()); }
        });
        binding.chipsType.setOnCheckedStateChangeListener((group, ids) -> viewModel.setType(checkedType()));
        viewModel.setQuery(String.valueOf(binding.etSearch.getText()));
        viewModel.setType(checkedType());
    }

    @Nullable
    private TransactionType checkedType() {
        int id = binding.chipsType.getCheckedChipId();
        if (id == R.id.chip_expense) return TransactionType.EXPENSE;
        if (id == R.id.chip_income) return TransactionType.INCOME;
        if (id == R.id.chip_transfer) return TransactionType.TRANSFER;
        return null;
    }

    private void setupScope() {
        Bundle args = getArguments();
        if (args == null || !args.containsKey("categoryId")) return;
        viewModel.setScope(args.getLong("categoryId"), args.getLong("start"), args.getLong("end"));
        binding.chipScope.setText(args.getString("label"));
        binding.chipScope.setCloseIconContentDescription("Bỏ lọc");
        binding.chipScope.setVisibility(View.VISIBLE);
        binding.chipScope.setOnCloseIconClickListener(v -> {
            args.clear();
            viewModel.setScope(null, 0, Long.MAX_VALUE);
            binding.chipScope.setVisibility(View.GONE);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
