package com.example.moneymate.presentation.adapter;

import java.time.LocalDate;
import java.util.Objects;

/** Dòng tiêu đề ngày trong danh sách giao dịch, net = thu trừ chi trong ngày. */
public class DayHeader {
    final LocalDate day;
    final double net;

    public DayHeader(LocalDate day, double net) {
        this.day = day;
        this.net = net;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DayHeader && ((DayHeader) o).day.equals(day) && ((DayHeader) o).net == net;
    }

    @Override
    public int hashCode() {
        return Objects.hash(day, net);
    }
}
