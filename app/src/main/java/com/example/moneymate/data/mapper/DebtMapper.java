package com.example.moneymate.data.mapper;

import com.example.moneymate.data.local.database.entity.DebtEntity;
import com.example.moneymate.domain.model.Debt;

public class DebtMapper {
    public static Debt toDomain(DebtEntity e) {
        Debt d = new Debt();
        d.setId(e.getId());
        d.setPerson(e.getPerson());
        d.setLent(e.isLent());
        d.setAmount(e.getAmount());
        d.setPaid(e.getPaid());
        d.setDate(e.getDate());
        d.setDueDate(e.getDueDate());
        d.setNote(e.getNote());
        return d;
    }

    public static DebtEntity toEntity(Debt d) {
        DebtEntity e = new DebtEntity();
        e.setId(d.getId());
        e.setPerson(d.getPerson());
        e.setLent(d.isLent());
        e.setAmount(d.getAmount());
        e.setPaid(d.getPaid());
        e.setDate(d.getDate());
        e.setDueDate(d.getDueDate());
        e.setNote(d.getNote());
        return e;
    }
}
