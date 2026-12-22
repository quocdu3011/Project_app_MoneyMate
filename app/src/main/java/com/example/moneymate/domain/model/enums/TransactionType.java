package com.example.moneymate.domain.model.enums;

public enum TransactionType {
    INCOME("Thu nhập"),
    EXPENSE("Chi tiêu"),
    TRANSFER("Chuyển khoản"),
    /** Tiền vào, ra ví do vay mượn: đổi số dư nhưng không tính là thu nhập hay chi tiêu. */
    DEBT_IN("Vay / thu nợ"),
    DEBT_OUT("Cho vay / trả nợ");

    public final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public boolean isDebt() {
        return this == DEBT_IN || this == DEBT_OUT;
    }
}
