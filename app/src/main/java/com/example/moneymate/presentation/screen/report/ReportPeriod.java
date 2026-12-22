package com.example.moneymate.presentation.screen.report;

import com.example.moneymate.util.DateUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

/** Khoảng thời gian của báo cáo, gồm cả ngày đầu và ngày cuối. */
public final class ReportPeriod {
    public enum Type { WEEK, MONTH, YEAR, CUSTOM }

    public final Type type;
    public final LocalDate start;
    public final LocalDate end;

    private ReportPeriod(Type type, LocalDate start, LocalDate end) {
        this.type = type;
        this.start = start;
        this.end = end;
    }

    /** Kỳ chứa ngày date. */
    public static ReportPeriod of(Type type, LocalDate date) {
        switch (type) {
            case WEEK: {
                LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                return new ReportPeriod(type, monday, monday.plusDays(6));
            }
            case MONTH:
                return new ReportPeriod(type, date.withDayOfMonth(1), date.with(TemporalAdjusters.lastDayOfMonth()));
            case YEAR:
                return new ReportPeriod(type, date.withDayOfYear(1), date.with(TemporalAdjusters.lastDayOfYear()));
            default:
                throw new IllegalArgumentException("Dùng custom() cho khoảng tùy chọn");
        }
    }

    public static ReportPeriod custom(LocalDate start, LocalDate end) {
        return new ReportPeriod(Type.CUSTOM, start, end);
    }

    public ReportPeriod shift(int n) {
        switch (type) {
            case WEEK: return of(type, start.plusWeeks(n));
            case MONTH: return of(type, start.plusMonths(n));
            case YEAR: return of(type, start.plusYears(n));
            default: return custom(start.plusDays(n * days()), end.plusDays(n * days()));
        }
    }

    /** Kỳ trước để so sánh. Kỳ đang diễn ra chỉ so với cùng số ngày đầu của kỳ trước. */
    public ReportPeriod previous(LocalDate today) {
        ReportPeriod p = shift(-1);
        if (!isOngoing(today)) return p;
        LocalDate sameDay = p.start.plusDays(ChronoUnit.DAYS.between(start, today));
        return new ReportPeriod(type, p.start, sameDay.isBefore(p.end) ? sameDay : p.end);
    }

    public boolean isOngoing(LocalDate today) {
        return !today.isBefore(start) && today.isBefore(end);
    }

    public long days() {
        return ChronoUnit.DAYS.between(start, end) + 1;
    }

    /** Số ngày đã qua tính đến hôm nay, tối thiểu là 1. */
    public long elapsedDays(LocalDate today) {
        return isOngoing(today) ? ChronoUnit.DAYS.between(start, today) + 1 : days();
    }

    public boolean groupsByMonth() {
        return days() > 62;
    }

    public long startMillis() {
        return DateUtils.startOfDay(start);
    }

    public long endMillis() {
        return DateUtils.endOfDay(end);
    }

    public String label() {
        switch (type) {
            case MONTH: return DateUtils.formatMonthYear(start.getMonthValue(), start.getYear());
            case YEAR: return "Năm " + start.getYear();
            default: return DateTimeFormatter.ofPattern("dd/MM").format(start) + " – " + DateUtils.formatDate(end);
        }
    }
}
