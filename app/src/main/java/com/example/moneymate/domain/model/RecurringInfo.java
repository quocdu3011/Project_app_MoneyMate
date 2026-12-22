package com.example.moneymate.domain.model;

import com.example.moneymate.domain.model.enums.Frequency;
import com.example.moneymate.domain.model.enums.TransactionType;

/** Lịch định kỳ kèm thông tin giao dịch mẫu để hiển thị. */
public class RecurringInfo {
    public long id;
    public Frequency frequency;
    public long startDate;
    public long nextOccurrence;
    public Long endDate;
    public double amount;
    public TransactionType type;
    public String note;
    public String categoryName;
}
