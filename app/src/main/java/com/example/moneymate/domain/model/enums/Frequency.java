package com.example.moneymate.domain.model.enums;

public enum Frequency {
    DAILY("Hàng ngày"),
    WEEKLY("Hàng tuần"),
    MONTHLY("Hàng tháng"),
    YEARLY("Hàng năm");

    public final String label;

    Frequency(String label) {
        this.label = label;
    }
}
