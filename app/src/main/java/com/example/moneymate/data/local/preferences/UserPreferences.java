package com.example.moneymate.data.local.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import com.example.moneymate.util.Constants;
import com.example.moneymate.util.PinHasher;

import java.time.LocalDate;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class UserPreferences {
    public static final String PREFS_NAME = "moneymate_prefs";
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

    /** Trả về null nếu đúng, ngược lại là thông báo lỗi. Sai liên tiếp nhiều lần thì khóa tạm. */
    @Nullable
    public String checkPin(String pin) {
        String stored = prefs.getString(Constants.PREF_PIN_CODE, null);
        if (stored == null || pin.isEmpty()) return "Vui lòng nhập mã PIN"; // PBKDF2 trên Android báo lỗi với chuỗi rỗng
        long wait = lockoutRemaining();
        if (wait > 0) return lockoutMessage(wait);
        if (PinHasher.verify(pin, stored)) {
            prefs.edit().remove(Constants.PREF_PIN_FAILURES).remove(Constants.PREF_PIN_LOCKED_UNTIL).apply();
            return null;
        }
        int failures = prefs.getInt(Constants.PREF_PIN_FAILURES, 0) + 1;
        SharedPreferences.Editor editor = prefs.edit().putInt(Constants.PREF_PIN_FAILURES, failures);
        boolean lockout = failures % Constants.PIN_MAX_FAILURES == 0;
        if (lockout) {
            editor.putLong(Constants.PREF_PIN_LOCKED_UNTIL, SystemClock.elapsedRealtime() + lockoutDuration(failures));
        }
        editor.commit(); // ghi ngay để tắt ứng dụng không xóa được số lần sai
        return lockout ? lockoutMessage(lockoutDuration(failures)) : "Mã PIN không đúng";
    }

    private static long lockoutDuration(int failures) {
        return Constants.PIN_LOCKOUT_MS * (failures / Constants.PIN_MAX_FAILURES);
    }

    private static String lockoutMessage(long wait) {
        return "Sai quá nhiều lần. Thử lại sau " + (wait + 999) / 1000 + " giây";
    }

    // Dùng thời gian từ lúc bật máy thay cho giờ hệ thống, vì giờ hệ thống chỉnh được để bỏ qua thời gian chờ.
    private long lockoutRemaining() {
        long until = prefs.getLong(Constants.PREF_PIN_LOCKED_UNTIL, 0);
        if (until == 0) return 0;
        long duration = lockoutDuration(prefs.getInt(Constants.PREF_PIN_FAILURES, 0));
        long now = SystemClock.elapsedRealtime();
        if (until - now > duration) { // máy đã khởi động lại nên mốc cũ không còn nghĩa: chờ lại từ đầu
            until = now + duration;
            prefs.edit().putLong(Constants.PREF_PIN_LOCKED_UNTIL, until).commit();
        }
        return Math.max(until - now, 0);
    }

    /** Bật khi nâng cấp từ 1.0, bản có lỗi làm lệch số dư. */
    public boolean needsBalanceCheck() {
        return prefs.getBoolean(Constants.PREF_CHECK_BALANCES, false);
    }

    public void setBalanceChecked() {
        prefs.edit().remove(Constants.PREF_CHECK_BALANCES).apply();
    }

    /** Tháng gần nhất đã tự chép ngân sách, dạng năm * 12 + tháng; 0 nếu chưa từng. */
    public int getBudgetRolledMonth() {
        return prefs.getInt(Constants.PREF_BUDGET_ROLLED_MONTH, 0);
    }

    public void setBudgetRolledMonth(int month) {
        prefs.edit().putInt(Constants.PREF_BUDGET_ROLLED_MONTH, month).commit(); // khôi phục dữ liệu sẽ tắt tiến trình ngay sau đó
    }

    /** Giờ nhắc ghi chép, tính bằng phút trong ngày; -1 là tắt. */
    public int getReminderMinutes() {
        return prefs.getInt(Constants.PREF_REMINDER_MINUTES, -1);
    }

    public void setReminderMinutes(int minutes) {
        prefs.edit().putInt(Constants.PREF_REMINDER_MINUTES, minutes).apply();
    }

    /** Chỉ gọi khi người dùng tự ghi, không gọi cho giao dịch định kỳ, nếu không lịch hằng ngày sẽ làm tắt lời nhắc. */
    public void markEntryToday() {
        prefs.edit().putLong(Constants.PREF_LAST_ENTRY_DAY, LocalDate.now().toEpochDay()).apply();
    }

    public boolean hasEntryToday() {
        return prefs.getLong(Constants.PREF_LAST_ENTRY_DAY, -1) == LocalDate.now().toEpochDay();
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
