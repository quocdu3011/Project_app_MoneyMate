package com.example.moneymate.util;

import androidx.appcompat.app.AppCompatDelegate;

public class ThemeApplier {
    public static void apply(String theme) {
        AppCompatDelegate.setDefaultNightMode(
                Constants.THEME_LIGHT.equals(theme) ? AppCompatDelegate.MODE_NIGHT_NO
                        : Constants.THEME_DARK.equals(theme) ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
