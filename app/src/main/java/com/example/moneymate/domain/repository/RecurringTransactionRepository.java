package com.example.moneymate.domain.repository;

import com.example.moneymate.domain.model.RecurringInfo;
import com.example.moneymate.domain.model.RecurringTransaction;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.Frequency;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public interface RecurringTransactionRepository {
    Flowable<List<RecurringInfo>> getActive();
    Single<Long> insert(RecurringTransaction recurring);
    Completable deleteById(long id);

    /**
     * Sửa các kỳ sắp tới, không đổi giao dịch đã ghi.
     * @param next ngày kỳ tới mới; giữ nguyên nếu bằng item.nextOccurrence
     * @param endDate cuối ngày kết thúc, null nếu lặp mãi
     */
    Completable updateSchedule(RecurringInfo item, double amount, Frequency frequency, long next, Long endDate);

    /** Ghi mọi kỳ đã đến hạn tính đến thời điểm until, kể cả các kỳ bị lỡ. Trả về giao dịch vừa tạo. */
    Single<List<Transaction>> processDue(long until);
}
