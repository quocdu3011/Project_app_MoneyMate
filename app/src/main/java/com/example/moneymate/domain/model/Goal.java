package com.example.moneymate.domain.model;

public class Goal {
    private long id;
    private String name;
    private double targetAmount;
    private double savedAmount;
    private Long deadline;
    private long createdAt;

    public Goal() {}

    public Goal(long id, String name, double targetAmount, double savedAmount, Long deadline, long createdAt) {
        this.id = id;
        this.name = name;
        this.targetAmount = targetAmount;
        this.savedAmount = savedAmount;
        this.deadline = deadline;
        this.createdAt = createdAt;
    }

    public double getRemaining() {
        return Math.max(targetAmount - savedAmount, 0);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) { this.targetAmount = targetAmount; }
    public double getSavedAmount() { return savedAmount; }
    public void setSavedAmount(double savedAmount) { this.savedAmount = savedAmount; }
    public Long getDeadline() { return deadline; }
    public void setDeadline(Long deadline) { this.deadline = deadline; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
