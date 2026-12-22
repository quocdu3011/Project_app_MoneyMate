package com.example.moneymate.data.local.database.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.moneymate.data.local.database.entity.RecurringTransactionEntity;
import com.example.moneymate.domain.model.RecurringInfo;
import com.example.moneymate.domain.model.enums.Frequency;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface RecurringTransactionDao {
    @Query("SELECT r.id, r.frequency, r.startDate, r.nextOccurrence, r.endDate, "
            + "COALESCE(r.amount, t.amount) AS amount, t.type, t.note, c.name AS categoryName "
            + "FROM recurring_transactions r JOIN transactions t ON t.id = r.transactionId "
            + "LEFT JOIN categories c ON c.id = t.categoryId "
            + "WHERE r.isActive = 1 ORDER BY r.nextOccurrence")
    Flowable<List<RecurringInfo>> getActive();

    @Query("SELECT * FROM recurring_transactions WHERE isActive = 1 AND nextOccurrence <= :until")
    List<RecurringTransactionEntity> findDue(long until);

    @Insert
    Single<Long> insert(RecurringTransactionEntity recurring);

    @Update
    void updateRow(RecurringTransactionEntity recurring);

    /** Trả về 0 nếu lịch vừa chạy hoặc bị xóa, để không ghi đè kỳ tới đã đổi. */
    @Query("UPDATE recurring_transactions SET amount = :amount, frequency = :frequency, startDate = :startDate, "
            + "nextOccurrence = :next, endDate = :endDate WHERE id = :id AND nextOccurrence = :expectedNext")
    int updateSchedule(long id, double amount, Frequency frequency, long startDate, long next, Long endDate,
                       long expectedNext);

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    Completable deleteById(long id);
}
