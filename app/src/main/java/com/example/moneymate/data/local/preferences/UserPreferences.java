package com.example.moneymate.data.local.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.moneymate.util.Constants;
import com.example.moneymate.util.PinHasher;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class UserPreferences {
    private static final String PREFS_NAME = "moneymate_prefs";
    private final SharedPreferences prefs;

    @Inject
    public UserPreferences(@ApplicationContext Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getCurrency() {
        return prefs.getString(Constants.PREF_CURRENCY, Constants.CURRENCY_VND);
    }

    public void setCurrency(String currency) {
        prefs.edit().putString(Constants.PREF_CURRENCY, currency).apply();
    }

    public String getTheme() {
        return prefs.getString(Constants.PREF_THEME, Constants.THEME_SYSTEM);
    }

    public void setTheme(String theme) {
        prefs.edit().putString(Constants.PREF_THEME, theme).apply();
    }

    public boolean isBiometricEnabled() {
        return prefs.getBoolean(Constants.PREF_BIOMETRIC_ENABLED, false);
    }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(Constants.PREF_BIOMETRIC_ENABLED, enabled).apply();
    }

    public boolean isAppLockEnabled() {
        return prefs.getBoolean(Constants.PREF_APP_LOCK_ENABLED, false);
    }

    public void setAppLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(Constants.PREF_APP_LOCK_ENABLED, enabled).apply();
    }

    /** Sai liên tiếp nhiều lần thì khóa tạm; kiểm tra getLockedUntil() trước khi gọi. */
    public boolean verifyPin(String pin) {
        String stored = prefs.getString(Constants.PREF_PIN_CODE, null);
        if (stored == null) return false;
        if (PinHasher.verify(pin, stored)) {
            prefs.edit().remove(Constants.PREF_PIN_FAILURES).remove(Constants.PREF_PIN_LOCKED_UNTIL).apply();
            return true;
        }
        int failures = prefs.getInt(Constants.PREF_PIN_FAILURES, 0) + 1;
        SharedPreferences.Editor editor = prefs.edit().putInt(Constants.PREF_PIN_FAILURES, failures);
        if (failures % Constants.PIN_MAX_FAILURES == 0) {
            editor.putLong(Constants.PREF_PIN_LOCKED_UNTIL,
                    System.currentTimeMillis() + Constants.PIN_LOCKOUT_MS * (failures / Constants.PIN_MAX_FAILURES));
        }
        editor.commit(); // ghi ngay để tắt ứng dụng không xóa được số lần sai
        return false;
    }

    public long getLockedUntil() {
        return prefs.getLong(Constants.PREF_PIN_LOCKED_UNTIL, 0);
    }

    /** Khóa chỉ có hiệu lực khi đã đặt PIN, tránh tự nhốt mình ngoài ứng dụng. */
    public boolean isLockActive() {
        return isAppLockEnabled() && hasPin();
    }

    public boolean isBalanceHidden() {
        return prefs.getBoolean(Constants.PREF_BALANCE_HIDDEN, false);
    }

    public void setBalanceHidden(boolean hidden) {
        prefs.edit().putBoolean(Constants.PREF_BALANCE_HIDDEN, hidden).apply();
    }

    public void setPin(String pin) {
        prefs.edit().putString(Constants.PREF_PIN_CODE, PinHasher.hash(pin)).apply();
    }

    public boolean hasPin() {
        return prefs.contains(Constants.PREF_PIN_CODE);
    }
}
