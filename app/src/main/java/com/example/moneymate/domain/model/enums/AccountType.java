package com.example.moneymate.domain.model.enums;

public enum AccountType {
    CASH("Tiền mặt"),
    BANK("Ngân hàng"),
    E_WALLET("Ví điện tử"),
    CREDIT_CARD("Thẻ tín dụng"),
    SAVINGS("Tiết kiệm");

    public final String label;

    AccountType(String label) {
        this.label = label;
    }
}
