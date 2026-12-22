package com.example.moneymate.util;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.example.moneymate.domain.model.Category;

import java.util.LinkedHashMap;
import java.util.Map;

public class CategoryIcons {
    /** Khóa lưu trong database và biểu tượng hiển thị. */
    public static final Map<String, String> EMOJI = new LinkedHashMap<>();

    static {
        EMOJI.put("ic_category", "📂");
        EMOJI.put("ic_food", "🍜");
        EMOJI.put("ic_transport", "🚗");
        EMOJI.put("ic_shopping", "🛒");
        EMOJI.put("ic_home", "🏠");
        EMOJI.put("ic_bill", "⚡");
        EMOJI.put("ic_entertainment", "🎮");
        EMOJI.put("ic_education", "📚");
        EMOJI.put("ic_health", "🏥");
        EMOJI.put("ic_clothes", "👔");
        EMOJI.put("ic_travel", "✈️");
        EMOJI.put("ic_pet", "🐕");
        EMOJI.put("ic_beauty", "💄");
        EMOJI.put("ic_other", "🔧");
        EMOJI.put("ic_salary", "💰");
        EMOJI.put("ic_bonus", "💵");
        EMOJI.put("ic_invest", "📈");
        EMOJI.put("ic_business", "🏪");
        EMOJI.put("ic_gift", "🎁");
        EMOJI.put("ic_phone", "📱");
        EMOJI.put("ic_coffee", "☕");
        EMOJI.put("ic_family", "👨‍👩‍👧");
        EMOJI.put("ic_sport", "⚽");
    }

    public static String emoji(@Nullable Category category) {
        return category == null ? "❔" : EMOJI.getOrDefault(category.getIcon(), "📂");
    }

    public static int color(@Nullable Category category) {
        try {
            if (category != null) return Color.parseColor(category.getColor());
        } catch (IllegalArgumentException | NullPointerException ignored) {
            // màu lưu trong database không hợp lệ thì dùng màu xám
        }
        return Color.GRAY;
    }

    public static void bind(TextView view, @Nullable Category category) {
        bind(view, emoji(category), color(category));
    }

    public static void bind(TextView view, String emoji, int color) {
        view.setText(emoji);
        view.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 0x33)));
    }
}
