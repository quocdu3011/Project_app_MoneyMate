package com.example.moneymate.presentation;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.moneymate.R;
import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.databinding.ActivityMainBinding;
import com.example.moneymate.presentation.screen.lock.AppLock;
import com.example.moneymate.presentation.screen.lock.LockActivity;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {
    private static final Set<Integer> TABS = new HashSet<>(Arrays.asList(
            R.id.homeFragment, R.id.transactionListFragment, R.id.budgetFragment, R.id.reportFragment));

    @Inject UserPreferences preferences;
    @Inject AppLock appLock;
    private ActivityMainBinding binding;
    private boolean onTab = true;
    private boolean keyboardOpen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyInsets();

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHostFragment.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNavigation, navController);
        binding.fabAddNav.setOnClickListener(v -> navController.navigate(R.id.addTransactionFragment));
        navController.addOnDestinationChangedListener((controller, destination, args) -> {
            onTab = TABS.contains(destination.getId());
            updateBottomBar();
            updateSecureFlag(); // có hiệu lực ngay khi rời màn hình cài đặt
        });
    }

    /** Khi bật khóa, ẩn nội dung khỏi màn hình đa nhiệm và ảnh chụp màn hình. */
    private void updateSecureFlag() {
        if (preferences.isLockActive()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    // Từ targetSdk 35 ứng dụng luôn vẽ tràn viền, phải tự chừa chỗ cho thanh hệ thống và bàn phím.
    private void applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            binding.navHostFragment.setPadding(0, bars.top, 0, 0);
            keyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime());
            updateBottomBar();
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void updateBottomBar() {
        binding.bottomBar.setVisibility(onTab && !keyboardOpen ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateSecureFlag();
        boolean locked = appLock.isLocked();
        binding.getRoot().setVisibility(locked ? View.INVISIBLE : View.VISIBLE);
        if (locked) startActivity(new Intent(this, LockActivity.class));
        else appLock.onAppEntered();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) appLock.onAppLeft();
    }
}
