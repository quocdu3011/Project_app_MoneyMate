package com.example.moneymate.presentation.screen.settings;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.moneymate.databinding.DialogPinSetupBinding;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class PinSetupDialog extends DialogFragment {

    private DialogPinSetupBinding binding;
    private SettingsViewModel viewModel;

    /** turnOff = true: chỉ hỏi PIN hiện tại để tắt khóa. */
    public static PinSetupDialog create(boolean turnOff) {
        PinSetupDialog dialog = new PinSetupDialog();
        Bundle args = new Bundle();
        args.putBoolean("turnOff", turnOff);
        dialog.setArguments(args);
        return dialog;
    }

    private boolean isTurningOff() {
        return requireArguments().getBoolean("turnOff");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogPinSetupBinding.inflate(LayoutInflater.from(requireContext()));
        viewModel = new ViewModelProvider(requireParentFragment()).get(SettingsViewModel.class);

        // Khóa đang bật thì phải chứng minh biết PIN hiện tại mới được đổi hoặc tắt.
        if (viewModel.isLockActive()) {
            binding.tilOldPin.setVisibility(View.VISIBLE);
            binding.tvPinTitle.setText(isTurningOff() ? "Tắt khóa ứng dụng" : "Đổi mã PIN");
        }
        if (isTurningOff()) {
            binding.tvPinHint.setText("Nhập mã PIN hiện tại để tắt khóa");
            binding.tilPin.setVisibility(View.GONE);
            binding.tilPinConfirm.setVisibility(View.GONE);
        }

        binding.btnSavePin.setOnClickListener(v -> savePin());
        binding.btnCancelPin.setOnClickListener(v -> dismiss());

        viewModel.getPinSaved().observe(this, saved -> {
            if (Boolean.TRUE.equals(saved)) {
                viewModel.onPinSavedHandled();
                Toast.makeText(requireContext(), "Đã đặt mã PIN và bật khóa ứng dụng", Toast.LENGTH_SHORT).show();
                dismiss();
            }
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setView(binding.getRoot())
                .create();
    }

    private void savePin() {
        if (isTurningOff()) {
            if (checkOldPin()) {
                viewModel.setAppLockEnabled(false);
                dismiss();
            }
            return;
        }
        String pin = binding.etPin.getText() != null
                ? binding.etPin.getText().toString().trim() : "";
        String confirm = binding.etPinConfirm.getText() != null
                ? binding.etPinConfirm.getText().toString().trim() : "";

        if (pin.length() < 4) {
            binding.etPin.setError("PIN phải có ít nhất 4 chữ số");
            return;
        }
        if (!pin.equals(confirm)) {
            binding.etPinConfirm.setError("Mã PIN không khớp");
            return;
        }

        if (viewModel.isLockActive() && !checkOldPin()) return;
        viewModel.savePin(pin);
    }

    private boolean checkOldPin() {
        String error = viewModel.checkPin(String.valueOf(binding.etOldPin.getText()));
        binding.tilOldPin.setError(error);
        return error == null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
