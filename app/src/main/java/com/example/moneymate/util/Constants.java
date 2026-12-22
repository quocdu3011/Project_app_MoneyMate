package com.example.moneymate.util;

public class Constants {
    public static final String PREF_CURRENCY = "currency";
    public static final String PREF_THEME = "theme";
    public static final String PREF_PIN_CODE = "pin_code";
    public static final String PREF_PIN_FAILURES = "pin_failures";
    public static final String PREF_PIN_LOCKED_UNTIL = "pin_locked_until";
    public static final String PREF_BIOMETRIC_ENABLED = "biometric_enabled";
    public static final String PREF_APP_LOCK_ENABLED = "app_lock_enabled";
    public static final String PREF_BALANCE_HIDDEN = "balance_hidden";
    public static final String PREF_CHECK_BALANCES = "check_balances";
    public static final String PREF_REMINDER_MINUTES = "reminder_minutes";
    public static final String PREF_LAST_ENTRY_DAY = "last_entry_day";
    public static final String PREF_BUDGET_ROLLED_MONTH = "budget_rolled_month";

    public static final String CURRENCY_VND = "VND";
    public static final String CURRENCY_USD = "USD";

    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";
    public static final String THEME_SYSTEM = "system";

    public static final double BUDGET_WARNING_THRESHOLD = 0.8;
    public static final double BUDGET_EXCEEDED_THRESHOLD = 1.0;

    public static final int PIN_MAX_FAILURES = 5;
    public static final long PIN_LOCKOUT_MS = 30_000;
    /** Rời ứng dụng lâu hơn mức này thì phải mở khóa lại. */
    public static final long RELOCK_AFTER_MS = 30_000;

    public static final String WORK_RECURRING = "recurring_transaction_work";
    public static final String WORK_REMINDER = "daily_reminder_work";
}
