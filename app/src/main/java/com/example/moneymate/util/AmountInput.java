package com.example.moneymate.util;

import android.widget.EditText;

import androidx.annotation.Nullable;

import java.math.BigDecimal;

public class AmountInput {
    /** null nếu ô trống hoặc không phải số. */
    @Nullable
    public static Double parse(EditText field) {
        try {
            double value = Double.parseDouble(field.getText().toString().trim());
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Không dùng String.valueOf vì số lớn sẽ thành 1.0E7. */
    public static String toText(double amount) {
        return BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
    }
}
