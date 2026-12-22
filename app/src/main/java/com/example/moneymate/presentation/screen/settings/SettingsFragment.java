package com.example.moneymate.presentation.screen.settings;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.ComponentName;
import android.content.Intent;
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
import androidx.biometric.BiometricManager;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.FragmentSettingsBinding;
import com.example.moneymate.presentation.MainActivity;
import com.example.moneymate.util.Constants;
import com.example.moneymate.util.ThemeApplier;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SettingsFragment extends Fragment {
    private static final int DEFAULT_REMINDER = 20 * 60;

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;

    private final ActivityResultLauncher<String> createBackup = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/octet-stream"), uri -> {
                if (uri != null) viewModel.backup(uri);
            });
    private final ActivityResultLauncher<String[]> openBackup = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) viewModel.restore(uri);
            });

    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) viewModel.setReminder(DEFAULT_REMINDER);
                else showNotificationsBlocked();
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        observeViewModel();
        setupListeners();
    }

    private void observeViewModel() {
        viewModel.getTheme().observe(getViewLifecycleOwner(), theme -> {
            if (Constants.THEME_LIGHT.equals(theme)) binding.rgTheme.check(binding.rbLight.getId());
            else if (Constants.THEME_DARK.equals(theme)) binding.rgTheme.check(binding.rbDark.getId());
            else binding.rgTheme.check(binding.rbSystem.getId());
        });

        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            viewModel.onMessageShown();
        });
        viewModel.getRestored().observe(getViewLifecycleOwner(), restored -> restartApp());
        viewModel.getBiometricEnabled().observe(getViewLifecycleOwner(), enabled ->
            binding.switchBiometric.setChecked(enabled));

        viewModel.getAppLockEnabled().observe(getViewLifecycleOwner(), enabled ->
            binding.switchAppLock.setChecked(enabled));

        viewModel.getReminder().observe(getViewLifecycleOwner(), minutes -> {
            binding.switchReminder.setChecked(minutes >= 0);
            binding.btnReminderTime.setVisibility(minutes >= 0 ? View.VISIBLE : View.GONE);
            binding.btnReminderTime.setText(String.format(Locale.ROOT, "Giờ nhắc: %02d:%02d", minutes / 60, minutes % 60));
        });

        viewModel.getCurrency().observe(getViewLifecycleOwner(), currency -> {
            if (Constants.CURRENCY_USD.equals(currency)) binding.rgCurrency.check(binding.rbUsd.getId());
            else binding.rgCurrency.check(binding.rbVnd.getId());
        });
    }

    private void setupListeners() {
        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            String theme;
            if (checkedId == binding.rbLight.getId()) theme = Constants.THEME_LIGHT;
            else if (checkedId == binding.rbDark.getId()) theme = Constants.THEME_DARK;
            else theme = Constants.THEME_SYSTEM;
            viewModel.setTheme(theme);
            ThemeApplier.apply(theme);
        });

        // Nghe thao tác bấm, không nghe đổi trạng thái, vì observe() cũng gọi setChecked().
        binding.switchAppLock.setOnClickListener(v -> {
            // Công tắc chỉ đổi sau khi hộp thoại hoàn tất. Bật lại luôn đặt PIN mới, phòng khi đã quên PIN cũ.
            boolean turnOff = !binding.switchAppLock.isChecked();
            binding.switchAppLock.setChecked(turnOff);
            showPinDialog(turnOff && viewModel.isLockActive());
        });
        binding.switchBiometric.setOnClickListener(v -> {
            boolean checked = binding.switchBiometric.isChecked();
            if (checked && BiometricManager.from(requireContext()).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK) != BiometricManager.BIOMETRIC_SUCCESS) {
                binding.switchBiometric.setChecked(false);
                Toast.makeText(requireContext(), "Thiết bị chưa đăng ký vân tay hoặc khuôn mặt",
                        Toast.LENGTH_LONG).show();
                return;
            }
            viewModel.setBiometricEnabled(checked);
        });
        binding.switchReminder.setOnClickListener(v -> toggleReminder());
        binding.btnReminderTime.setOnClickListener(v -> {
            int minutes = viewModel.getReminder().getValue();
            new TimePickerDialog(requireContext(), (picker, h, m) -> viewModel.setReminder(h * 60 + m),
                    minutes / 60, minutes % 60, true).show();
        });
        binding.btnBackup.setOnClickListener(v -> createBackup.launch("moneymate_" + LocalDate.now() + ".db"));
        binding.btnRestore.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Khôi phục dữ liệu?")
                .setMessage("Dữ liệu hiện tại sẽ bị thay thế hoàn toàn. Ứng dụng sẽ khởi động lại.")
                .setPositiveButton("Chọn tệp", (d, w) -> openBackup.launch(new String[]{"*/*"}))
                .setNegativeButton("Hủy", null)
                .show());

        binding.rgCurrency.setOnCheckedChangeListener((group, checkedId) -> {
            String currency = checkedId == binding.rbUsd.getId() ? Constants.CURRENCY_USD : Constants.CURRENCY_VND;
            viewModel.setCurrency(currency);
        });

        binding.btnSetPin.setOnClickListener(v -> showPinDialog(false));
        binding.toolbar.setNavigationOnClickListener(v ->
            androidx.navigation.Navigation.findNavController(v).navigateUp());
    }

    private void toggleReminder() {
        if (!binding.switchReminder.isChecked()) {
            viewModel.setReminder(-1);
            return;
        }
        if (NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()) {
            viewModel.setReminder(DEFAULT_REMINDER);
            return;
        }
        binding.switchReminder.setChecked(false); // chỉ bật khi thông báo thực sự hiện được
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            showNotificationsBlocked();
        }
    }

    private void showNotificationsBlocked() {
        Toast.makeText(requireContext(), "Hãy cho phép MoneyMate gửi thông báo trong cài đặt của máy",
                Toast.LENGTH_LONG).show();
    }

    // Database cũ đã đóng, cần tiến trình mới để mở lại.
    private void restartApp() {
        startActivity(Intent.makeRestartActivityTask(
                new ComponentName(requireContext(), MainActivity.class)));
        Runtime.getRuntime().exit(0);
    }

    private void showPinDialog(boolean turnOff) {
        PinSetupDialog.create(turnOff).show(getChildFragmentManager(), "PinSetupDialog");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
