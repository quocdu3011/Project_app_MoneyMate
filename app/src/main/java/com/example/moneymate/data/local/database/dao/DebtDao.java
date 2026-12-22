package com.example.moneymate.data.local.database.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.moneymate.data.local.database.entity.DebtEntity;

import java.util.List;

import io.reactivex.rxjava3.core.Flowable;

@Dao
public interface DebtDao {
    /** Khoản chưa xong lên trước, trong đó khoản có hạn sớm nhất đứng đầu. */
    @Query("SELECT * FROM debts ORDER BY amount - paid < 0.005, dueDate IS NULL, dueDate, date DESC, id DESC")
    Flowable<List<DebtEntity>> getAll();

    @Insert
    long insertRow(DebtEntity debt);

    /** Không ghi cột paid: cột đó chỉ thay đổi theo giao dịch trả nợ, xem TransactionDao. */
    @Query("UPDATE debts SET person = :person, amount = :amount, date = :date, dueDate = :dueDate, note = :note "
            + "WHERE id = :id")
    void updateDetails(long id, String person, double amount, long date, Long dueDate, String note);

    @Query("DELETE FROM debts WHERE id = :id")
    void deleteRow(long id);
}
