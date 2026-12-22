package com.example.moneymate.presentation.screen.lock;

import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.databinding.ActivityLockBinding;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class LockActivity extends AppCompatActivity {
    @Inject UserPreferences preferences;
    @Inject AppLock appLock;
    private ActivityLockBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        binding = ActivityLockBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.btnUnlock.setOnClickListener(v -> tryPin());
        binding.etPin.setOnEditorActionListener((v, action, event) -> {
            tryPin();
            return true;
        });
        // Nút Back đưa ứng dụng xuống nền, không được lộ màn hình phía sau.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });
        if (preferences.isBiometricEnabled() && canUseBiometric()) {
            binding.btnBiometric.setVisibility(View.VISIBLE);
            binding.btnBiometric.setOnClickListener(v -> showBiometric());
            if (savedInstanceState == null) showBiometric();
        }
    }

    private boolean canUseBiometric() {
        return BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void showBiometric() {
        new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        unlock();
                    }
                }).authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Mở khóa MoneyMate")
                .setNegativeButtonText("Dùng mã PIN")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build());
    }

    private void tryPin() {
        String pin = String.valueOf(binding.etPin.getText());
        if (pin.isEmpty()) return; // PBKDF2 trên Android báo lỗi với chuỗi rỗng
        binding.etPin.setText("");
        if (showLockout()) return;
        if (preferences.verifyPin(pin)) unlock();
        else if (!showLockout()) binding.tilPin.setError("Mã PIN không đúng");
    }

    private boolean showLockout() {
        long wait = preferences.getLockedUntil() - System.currentTimeMillis();
        if (wait <= 0) return false;
        binding.tilPin.setError("Sai quá nhiều lần. Thử lại sau " + (wait / 1000 + 1) + " giây");
        return true;
    }

    private void unlock() {
        appLock.unlock();
        finish();
    }
}
