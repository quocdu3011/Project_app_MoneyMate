package com.example.moneymate.util;

import com.example.moneymate.domain.model.enums.Frequency;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class DateUtils {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] WEEKDAYS = {
            "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật"};

    public static LocalDate toLocalDate(long timestamp) {
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static long startOfDay(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static long endOfDay(LocalDate date) {
        return startOfDay(date.plusDays(1)) - 1;
    }

    public static String formatDate(long timestamp) {
        return formatDate(toLocalDate(timestamp));
    }

    public static String formatDate(LocalDate date) {
        return DATE.format(date);
    }

    /** "Hôm nay", "Hôm qua" hoặc "Thứ Ba, 22/12/2026". */
    public static String formatDayHeader(LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.equals(today)) return "Hôm nay";
        if (date.equals(today.minusDays(1))) return "Hôm qua";
        return WEEKDAYS[date.getDayOfWeek().getValue() - 1] + ", " + formatDate(date);
    }

    public static String formatMonthYear(int month, int year) {
        return "Tháng " + month + "/" + year;
    }

    public static long getStartOfMonth(int month, int year) {
        return startOfDay(LocalDate.of(year, month, 1));
    }

    public static long getEndOfMonth(int month, int year) {
        return startOfDay(LocalDate.of(year, month, 1).plusMonths(1)) - 1;
    }

    public static int getCurrentMonth() {
        return LocalDate.now().getMonthValue();
    }

    public static int getCurrentYear() {
        return LocalDate.now().getYear();
    }

    public static long now() {
        return System.currentTimeMillis();
    }

    /**
     * Kỳ lặp đầu tiên sau mốc after. Luôn tính từ ngày bắt đầu, nên lịch ngày 31
     * rơi vào 28/02 rồi trở lại 31/03 thay vì trôi dần.
     */
    public static long nextOccurrence(long start, Frequency frequency, long after) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDateTime first = LocalDateTime.ofInstant(Instant.ofEpochMilli(start), zone);
        for (int n = 1; ; n++) {
            LocalDateTime candidate;
            switch (frequency) {
                case DAILY: candidate = first.plusDays(n); break;
                case WEEKLY: candidate = first.plusWeeks(n); break;
                case MONTHLY: candidate = first.plusMonths(n); break;
                default: candidate = first.plusYears(n);
            }
            long millis = candidate.atZone(zone).toInstant().toEpochMilli();
            if (millis > after) return millis;
        }
    }

    /** Giữ giờ hiện tại để giao dịch cùng ngày vẫn xếp đúng thứ tự nhập. */
    public static long atCurrentTime(LocalDate date) {
        return date.atTime(LocalTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
