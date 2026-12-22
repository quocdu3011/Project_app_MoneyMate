package com.example.moneymate.domain.model;

import com.example.moneymate.domain.model.enums.TransactionType;

/** Một khoản cho vay (lent) hoặc đi vay. */
public class Debt {
    private long id;
    private String person;
    private boolean lent;
    private double amount;
    private double paid;
    private long date;
    private Long dueDate;
    private String note;

    /** Làm tròn hai chữ số để phép cộng số thực không để lại phần dư như 0,0000001. */
    public double getRemaining() {
        return Math.max(Math.round((amount - paid) * 100) / 100.0, 0);
    }

    public boolean isSettled() {
        return getRemaining() == 0;
    }

    /** Chiều tiền của khoản vay ban đầu; lần trả là chiều ngược lại. */
    public TransactionType openingType() {
        return lent ? TransactionType.DEBT_OUT : TransactionType.DEBT_IN;
    }

    public TransactionType repaymentType() {
        return lent ? TransactionType.DEBT_IN : TransactionType.DEBT_OUT;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getPerson() { return person; }
    public void setPerson(String person) { this.person = person; }
    public boolean isLent() { return lent; }
    public void setLent(boolean lent) { this.lent = lent; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public double getPaid() { return paid; }
    public void setPaid(double paid) { this.paid = paid; }
    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }
    public Long getDueDate() { return dueDate; }
    public void setDueDate(Long dueDate) { this.dueDate = dueDate; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
