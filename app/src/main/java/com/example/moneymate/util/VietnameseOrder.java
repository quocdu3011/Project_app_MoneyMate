package com.example.moneymate.util;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Function;

public class VietnameseOrder {
    /** Xếp theo bảng chữ cái tiếng Việt; ORDER BY của SQLite đẩy "Ă", "Đ" xuống sau "Z". */
    public static <T> Comparator<T> by(Function<T, String> name) {
        Collator collator = Collator.getInstance(new Locale("vi", "VN"));
        return (a, b) -> collator.compare(name.apply(a), name.apply(b));
    }
}
