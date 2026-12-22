package com.example.moneymate.data.local.database.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "debts")
public class DebtEntity {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private String person;
    private boolean lent;
    private double amount;
    private double paid;
    private long date;
    private Long dueDate;
    private String note;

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
