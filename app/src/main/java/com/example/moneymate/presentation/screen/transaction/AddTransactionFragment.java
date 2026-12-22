package com.example.moneymate.presentation.screen.transaction;

import android.app.DatePickerDialog;
import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.moneymate.R;
import com.example.moneymate.databinding.FragmentAddTransactionBinding;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.Frequency;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.presentation.adapter.CategoryGridAdapter;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.stream.Collectors;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AddTransactionFragment extends Fragment {

    private FragmentAddTransactionBinding binding;
    private TransactionViewModel viewModel;
    private CategoryGridAdapter categoryAdapter;

    private TransactionType selectedType = TransactionType.EXPENSE;
    private Category selectedCategory = null;
    private Account selectedAccount = null;
    private Account selectedToAccount = null;
    private Frequency repeat = null;
    private long editingId = 0;
    private Transaction pendingEdit = null; // chờ danh mục và ví tải xong mới điền vào form
    private Bundle savedForm = null;       // chờ như pendingEdit, dùng khi màn hình được tạo lại
    private boolean formReady = false;     // form đã có dữ liệu, không được điền đè
    private List<Account> accountList = new ArrayList<>();
    private List<Category> allCategories = new ArrayList<>();
    private long selectedDate = System.currentTimeMillis();

    // Calculator state
    private String displayValue = "0";
    private double pendingValue = 0;
    private String pendingOperator = null;
    private boolean isNewInput = true;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentAddTransactionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TransactionViewModel.class);

        if (getArguments() != null) editingId = getArguments().getLong("transactionId", 0);
        if (savedInstanceState != null && savedInstanceState.containsKey("type")) {
            savedForm = new Bundle(savedInstanceState);
        }

        setupCategoryGrid();
        setupTabs();
        setupCalculator();
        observeViewModel();

        binding.btnCancel.setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        binding.btnRepeat.setOnClickListener(v -> showRepeatSelector());
        binding.btnSelectToAccount.setOnClickListener(v -> showAccountSelector(true));
        updateDateLabel();
        updateSelectorLabels();

        if (editingId != 0) {
            binding.tvScreenTitle.setText("Sửa giao dịch");
            binding.btnRepeat.setVisibility(View.GONE);
            viewModel.loadTransaction(editingId);
        }

        binding.btnSelectAccount.setOnClickListener(v -> showAccountSelector(false));
    }

    // ── Category grid ──────────────────────────────────────────────────────────

    private void setupCategoryGrid() {
        categoryAdapter = new CategoryGridAdapter(category -> {
            selectedCategory = category;
            categoryAdapter.setSelectedCategory(category.getId());
            showBottomPanel();
        });
        binding.rvCategories.setLayoutManager(new GridLayoutManager(requireContext(), 4));
        binding.rvCategories.setAdapter(categoryAdapter);
    }

    private void showBottomPanel() {
        if (binding.layoutBottomPanel.getVisibility() != View.VISIBLE) {
            binding.layoutBottomPanel.setVisibility(View.VISIBLE);
            binding.layoutBottomPanel.animate().alpha(1f).setDuration(200).start();
        }
    }

    // ── Tabs ───────────────────────────────────────────────────────────────────

    private void setupTabs() {
        binding.tabExpense.setOnClickListener(v -> selectTab(TransactionType.EXPENSE));
        binding.tabIncome.setOnClickListener(v -> selectTab(TransactionType.INCOME));
        binding.tabTransfer.setOnClickListener(v -> selectTab(TransactionType.TRANSFER));
        updateTabUI();
    }

    private void selectTab(TransactionType type) {
        selectedType = type;
        selectedCategory = null;
        if (categoryAdapter != null) categoryAdapter.setSelectedCategory(-1);
        resetCalculator();
        updateTabUI();
        filterCategories();
        updateSelectorLabels();
        // Transfer không cần chọn danh mục — hiện panel ngay
        if (type == TransactionType.TRANSFER) {
            binding.layoutBottomPanel.setVisibility(View.VISIBLE);
        } else {
            binding.layoutBottomPanel.setVisibility(View.GONE);
        }
    }

    private void updateTabUI() {
        binding.tabExpense.setBackgroundResource(selectedType == TransactionType.EXPENSE
                ? R.drawable.bg_tab_selected : R.drawable.bg_tab_unselected);
        binding.tabIncome.setBackgroundResource(selectedType == TransactionType.INCOME
                ? R.drawable.bg_tab_selected : R.drawable.bg_tab_unselected);
        binding.tabTransfer.setBackgroundResource(selectedType == TransactionType.TRANSFER
                ? R.drawable.bg_tab_selected : R.drawable.bg_tab_unselected);

        int activeColor = androidx.core.content.ContextCompat.getColor(
                requireContext(), R.color.color_on_surface);
        int inactiveColor = androidx.core.content.ContextCompat.getColor(
                requireContext(), R.color.color_on_surface_secondary);

        binding.tabExpense.setTextColor(selectedType == TransactionType.EXPENSE ? activeColor : inactiveColor);
        binding.tabIncome.setTextColor(selectedType == TransactionType.INCOME ? activeColor : inactiveColor);
        binding.tabTransfer.setTextColor(selectedType == TransactionType.TRANSFER ? activeColor : inactiveColor);
    }

    private void filterCategories() {
        if (allCategories.isEmpty()) return;
        List<Category> filtered;
        if (selectedType == TransactionType.TRANSFER) {
            filtered = new ArrayList<>();
        } else {
            filtered = allCategories.stream()
                    .filter(c -> c.getType() == selectedType)
                    .collect(Collectors.toList());
        }
        categoryAdapter.submitList(filtered);
    }

    // ── Calculator ─────────────────────────────────────────────────────────────

    private void setupCalculator() {
        View.OnClickListener digitListener = v -> {
            String digit = ((android.widget.Button) v).getText().toString();
            appendDigit(digit);
        };

        binding.btn0.setOnClickListener(digitListener);
        binding.btn1.setOnClickListener(digitListener);
        binding.btn2.setOnClickListener(digitListener);
        binding.btn3.setOnClickListener(digitListener);
        binding.btn4.setOnClickListener(digitListener);
        binding.btn5.setOnClickListener(digitListener);
        binding.btn6.setOnClickListener(digitListener);
        binding.btn7.setOnClickListener(digitListener);
        binding.btn8.setOnClickListener(digitListener);
        binding.btn9.setOnClickListener(digitListener);
        // VND không có số lẻ nên phím này nhập nhanh ba số 0
        binding.btnDot.setText(CurrencyFormatter.isVnd() ? "000" : ".");
        binding.btnDot.setOnClickListener(v -> appendDigit(CurrencyFormatter.isVnd() ? "000" : "."));

        binding.btnPlus.setOnClickListener(v -> pressOperator("+"));
        binding.btnMinus.setOnClickListener(v -> pressOperator("−"));

        binding.btnBackspace.setOnClickListener(v -> {
            if (pendingOperator != null && isNewInput) {
                // Chưa nhập số thứ hai: xóa phép tính, quay lại số đầu
                displayValue = formatNumber(pendingValue);
                pendingOperator = null;
                isNewInput = false;
            } else if (displayValue.length() > 1) {
                displayValue = displayValue.substring(0, displayValue.length() - 1);
            } else {
                displayValue = "0";
            }
            updateDisplay();
        });

        binding.btnToday.setOnClickListener(v -> pickDate());
        binding.btnConfirm.setOnClickListener(v -> saveTransaction());
    }

    private void appendDigit(String digit) {
        if (digit.equals("000") && (isNewInput || displayValue.equals("0"))) return;
        if (isNewInput) {
            displayValue = digit.equals(".") ? "0." : digit;
            isNewInput = false;
        } else {
            if (digit.equals(".") && displayValue.contains(".")) return;
            if (displayValue.equals("0") && !digit.equals(".")) {
                displayValue = digit;
            } else {
                if (displayValue.length() + digit.length() > 12) return;
                displayValue += digit;
            }
        }
        updateDisplay();
    }

    private void pressOperator(String op) {
        if (pendingOperator != null && !isNewInput) {
            // Chain: 100000 + 200000 → ấn + → tính 300000 trước
            double result = calculateResult();
            pendingValue = result;
            displayValue = formatNumber(result);
        } else {
            try { pendingValue = Double.parseDouble(displayValue); }
            catch (NumberFormatException e) { pendingValue = 0; }
        }
        pendingOperator = op;
        isNewInput = true;
        updateDisplay();
    }

    private double calculateResult() {
        if (pendingOperator != null && !isNewInput) {
            double current;
            try { current = Double.parseDouble(displayValue); }
            catch (NumberFormatException e) { current = 0; }
            double result = "+".equals(pendingOperator)
                    ? pendingValue + current
                    : pendingValue - current;
            return Math.max(result, 0);
        } else if (pendingOperator != null) {
            return Math.max(pendingValue, 0);
        } else {
            double current;
            try { current = Double.parseDouble(displayValue); }
            catch (NumberFormatException e) { current = 0; }
            return Math.max(current, 0);
        }
    }

    private void updateDisplay() {
        String text = pendingOperator == null ? grouped(displayValue)
                : grouped(formatNumber(pendingValue)) + " " + pendingOperator
                        + (isNewInput ? "" : " " + grouped(displayValue));
        binding.tvAmountDisplay.setText(text);
    }

    /** 1500000 → 1.500.000; giữ nguyên phần thập phân đang gõ dở. */
    private static String grouped(String number) {
        int dot = number.indexOf('.');
        String whole = dot < 0 ? number : number.substring(0, dot);
        String fraction = dot < 0 ? "" : "," + number.substring(dot + 1);
        return whole.replaceAll("(?<=\\d)(?=(\\d{3})+$)", ".") + fraction;
    }

    private void resetCalculator() {
        displayValue = "0";
        pendingValue = 0;
        pendingOperator = null;
        isNewInput = true;
        if (binding != null) binding.tvAmountDisplay.setText("0");
    }

    private String formatNumber(double v) {
        return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
    }

    private void pickDate() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDate);
        new DatePickerDialog(requireContext(), (dp, y, m, d) -> {
            cal.set(y, m, d);
            selectedDate = cal.getTimeInMillis();
            updateDateLabel();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateLabel() {
        LocalDate date = DateUtils.toLocalDate(selectedDate);
        binding.btnToday.setText(date.equals(LocalDate.now()) ? "Hôm nay" : DateUtils.formatDate(date));
    }

    private void updateSelectorLabels() {
        boolean transfer = selectedType == TransactionType.TRANSFER;
        binding.btnSelectAccount.setText(selectedAccount != null ? selectedAccount.getName() : "Tài khoản");
        binding.btnSelectToAccount.setText(selectedToAccount != null ? selectedToAccount.getName() : "Chọn ví nhận");
        binding.btnSelectToAccount.setVisibility(transfer ? View.VISIBLE : View.GONE);
        binding.ivTransferArrow.setVisibility(transfer ? View.VISIBLE : View.GONE);
        binding.btnRepeat.setText(repeat == null ? "Không lặp lại" : "Lặp " + repeat.label.toLowerCase());
    }

    private void showAccountSelector(boolean destination) {
        if (accountList.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có tài khoản nào", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = accountList.stream().map(Account::getName).toArray(String[]::new);
        int current = accountList.indexOf(destination ? selectedToAccount : selectedAccount);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(destination ? "Chuyển đến" : "Chọn tài khoản")
                .setSingleChoiceItems(names, current, (dialog, which) -> {
                    if (destination) selectedToAccount = accountList.get(which);
                    else selectedAccount = accountList.get(which);
                    updateSelectorLabels();
                    dialog.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showRepeatSelector() {
        Frequency[] values = Frequency.values();
        String[] labels = new String[values.length + 1];
        labels[0] = "Không lặp lại";
        for (int i = 0; i < values.length; i++) labels[i + 1] = values[i].label;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Lặp lại")
                .setSingleChoiceItems(labels, repeat == null ? 0 : repeat.ordinal() + 1, (dialog, which) -> {
                    repeat = which == 0 ? null : values[which - 1];
                    updateSelectorLabels();
                    dialog.dismiss();
                    if (repeat != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    /** Điền form khi sửa, chỉ chạy một lần khi giao dịch, ví và danh mục đều đã tải. */
    private void fillForm() {
        if (accountList.isEmpty() || allCategories.isEmpty()) return;
        if (savedForm != null) {
            Bundle b = savedForm;
            savedForm = null;
            restoreForm(b);
        } else if (pendingEdit != null) {
            Transaction t = pendingEdit;
            pendingEdit = null;
            fillFrom(t);
        }
    }

    private void fillFrom(Transaction t) {
        formReady = true;
        selectTab(t.getType());
        selectByIds(t.getCategoryId(), t.getAccountId(), t.getToAccountId() == null ? 0 : t.getToAccountId());
        selectedDate = t.getDate();
        displayValue = formatNumber(t.getAmount());
        isNewInput = false;
        binding.etNote.setText(t.getNote());
        updateDisplay();
        updateDateLabel();
        updateSelectorLabels();
        showBottomPanel();
    }

    private void restoreForm(Bundle b) {
        formReady = true;
        selectTab(TransactionType.valueOf(b.getString("type")));
        selectByIds(b.getLong("category"), b.getLong("account"), b.getLong("toAccount"));
        String savedRepeat = b.getString("repeat");
        repeat = savedRepeat == null ? null : Frequency.valueOf(savedRepeat);
        selectedDate = b.getLong("date");
        displayValue = b.getString("display");
        pendingValue = b.getDouble("pendingValue");
        pendingOperator = b.getString("operator");
        isNewInput = b.getBoolean("newInput");
        updateDisplay();
        updateDateLabel();
        updateSelectorLabels();
        if (selectedCategory != null) showBottomPanel();
    }

    // Ghi chú không cần lưu ở đây vì EditText tự khôi phục.
    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (savedForm != null) { // bị tạo lại lần nữa trước khi kịp điền
            out.putAll(savedForm);
            return;
        }
        if (editingId != 0 && !formReady) return;
        out.putString("type", selectedType.name());
        out.putLong("category", selectedCategory == null ? 0 : selectedCategory.getId());
        out.putLong("account", selectedAccount == null ? 0 : selectedAccount.getId());
        out.putLong("toAccount", selectedToAccount == null ? 0 : selectedToAccount.getId());
        out.putString("repeat", repeat == null ? null : repeat.name());
        out.putLong("date", selectedDate);
        out.putString("display", displayValue);
        out.putDouble("pendingValue", pendingValue);
        out.putString("operator", pendingOperator);
        out.putBoolean("newInput", isNewInput);
    }

    private void selectByIds(long categoryId, long accountId, long toAccountId) {
        for (Category c : allCategories) {
            if (c.getId() == categoryId) {
                selectedCategory = c;
                categoryAdapter.setSelectedCategory(categoryId);
            }
        }
        selectedToAccount = null;
        for (Account a : accountList) {
            if (a.getId() == accountId) selectedAccount = a;
            if (a.getId() == toAccountId) selectedToAccount = a;
        }
    }

    // ── Save ───────────────────────────────────────────────────────────────────

    private void saveTransaction() {
        double amount = calculateResult();
        if (amount <= 0) {
            Toast.makeText(requireContext(), "Vui lòng nhập số tiền", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedCategory == null && selectedType != TransactionType.TRANSFER) {
            Toast.makeText(requireContext(), "Vui lòng chọn danh mục", Toast.LENGTH_SHORT).show();
            return;
        }
        if (accountList.isEmpty()) {
            Toast.makeText(requireContext(), "Vui lòng thêm tài khoản trước", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedType == TransactionType.TRANSFER) {
            if (selectedToAccount == null) {
                Toast.makeText(requireContext(), "Vui lòng chọn ví nhận", Toast.LENGTH_SHORT).show();
                return;
            }
            if (selectedToAccount.getId() == selectedAccount.getId()) {
                Toast.makeText(requireContext(), "Ví nhận phải khác ví chuyển", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        Transaction transaction = new Transaction();
        if (editingId != 0) {
            Transaction original = viewModel.getSelectedTransaction().getValue();
            if (original == null) return;
            transaction.setId(editingId);
            transaction.setCreatedAt(original.getCreatedAt());
        }
        transaction.setAmount(amount);
        transaction.setType(selectedType);
        transaction.setNote(binding.etNote.getText() != null
                ? binding.etNote.getText().toString().trim() : "");
        transaction.setDate(selectedDate);
        transaction.setAccountId(selectedAccount.getId());
        if (selectedType == TransactionType.TRANSFER) {
            transaction.setToAccountId(selectedToAccount.getId());
        }
        if (selectedCategory != null) {
            transaction.setCategoryId(selectedCategory.getId());
        }
        viewModel.saveTransaction(transaction, repeat);
    }

    // ── Observe ────────────────────────────────────────────────────────────────

    private void observeViewModel() {
        viewModel.getCategories().observe(getViewLifecycleOwner(), categories -> {
            allCategories = categories != null ? categories : new ArrayList<>();
            filterCategories();
            fillForm();
        });

        viewModel.getAccounts().observe(getViewLifecycleOwner(), accounts -> {
            accountList = accounts != null ? accounts : new ArrayList<>();
            // Mặc định chọn tài khoản đầu tiên
            if (!accountList.isEmpty() && selectedAccount == null) {
                selectedAccount = accountList.get(0);
                updateSelectorLabels();
            }
            fillForm();
        });

        viewModel.getSelectedTransaction().observe(getViewLifecycleOwner(), t -> {
            if (!formReady && savedForm == null) pendingEdit = t;
            fillForm();
        });

        viewModel.getDone().observe(getViewLifecycleOwner(), message -> {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            Navigation.findNavController(requireView()).navigateUp();
        });

        viewModel.getError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
