package com.example.moneymate.data.local.database.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.moneymate.data.local.database.entity.BudgetEntity;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface BudgetDao {
    // spent luôn tính từ giao dịch; cột budgets.spent cũ không còn được dùng.
    @Query("SELECT b.id, b.categoryId, b.amount, b.month, b.year, b.createdAt, "
            + "(SELECT COALESCE(SUM(t.amount), 0) FROM transactions t "
            + "WHERE t.categoryId = b.categoryId AND t.type = 'EXPENSE' "
            + "AND t.date BETWEEN :start AND :end) AS spent "
            + "FROM budgets b WHERE b.month = :month AND b.year = :year ORDER BY b.id")
    Flowable<List<BudgetEntity>> getBudgets(int month, int year, long start, long end);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    Single<Long> insert(BudgetEntity budget);

    @Delete
    Completable delete(BudgetEntity budget);
}
