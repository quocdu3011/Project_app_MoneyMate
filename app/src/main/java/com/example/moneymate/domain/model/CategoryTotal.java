package com.example.moneymate.domain.model;

import com.example.moneymate.domain.model.enums.TransactionType;

/** Tổng tiền theo danh mục và loại giao dịch; categoryId = 0 nghĩa là không có danh mục. */
public class CategoryTotal {
    public long categoryId;
    public TransactionType type;
    public double total;
    public int count;
}
