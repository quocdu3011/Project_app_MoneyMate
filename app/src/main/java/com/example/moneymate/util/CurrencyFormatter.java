package com.example.moneymate.util;

import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

public class CurrencyFormatter {
    private static final Locale VI = new Locale("vi", "VN");
    private static final NumberFormat VND = NumberFormat.getNumberInstance(VI);
    private static final NumberFormat USD = NumberFormat.getCurrencyInstance(Locale.US);
    private static volatile String currency = Constants.CURRENCY_VND;

    static {
        VND.setMaximumFractionDigits(0);
        USD.setCurrency(Currency.getInstance(Constants.CURRENCY_USD));
    }

    /** Chỉ đổi cách hiển thị, không quy đổi tỷ giá. */
    public static void setCurrency(String code) {
        currency = code;
    }

    public static boolean isVnd() {
        return !Constants.CURRENCY_USD.equals(currency);
    }

    // NumberFormat không an toàn đa luồng.
    public static synchronized String format(double amount) {
        return isVnd() ? VND.format(amount) + " ₫" : USD.format(amount);
    }

    public static String formatWithSign(double amount) {
        return (amount >= 0 ? "+" : "-") + format(Math.abs(amount));
    }

    /** Dạng ngắn cho trục biểu đồ: 950, 120k, 1,5tr, 2tỷ. */
    public static String compact(double amount) {
        double abs = Math.abs(amount);
        if (!isVnd()) return abs >= 1e3 ? trim(amount / 1e3) + "k" : trim(amount);
        if (abs >= 1e9) return trim(amount / 1e9) + "tỷ";
        if (abs >= 1e6) return trim(amount / 1e6) + "tr";
        if (abs >= 1e3) return trim(amount / 1e3) + "k";
        return trim(amount);
    }

    private static String trim(double v) {
        String s = String.format(VI, "%.1f", v);
        return s.endsWith(",0") ? s.substring(0, s.length() - 2) : s;
    }
}
