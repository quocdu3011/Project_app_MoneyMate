package com.example.moneymate.data.local.database.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.example.moneymate.data.local.database.entity.TransactionEntity;
import com.example.moneymate.domain.model.AccountTotal;
import com.example.moneymate.domain.model.CategoryTotal;
import com.example.moneymate.domain.model.DailyTotal;
import com.example.moneymate.domain.model.enums.TransactionType;

import java.util.List;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    Flowable<List<TransactionEntity>> getAllTransactions();

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC LIMIT :limit")
    Flowable<List<TransactionEntity>> getRecentTransactions(int limit);

    @Query("SELECT * FROM transactions WHERE date BETWEEN :start AND :end ORDER BY date DESC, id DESC")
    Single<List<TransactionEntity>> getTransactionsByDateRange(long start, long end);

    @Query("SELECT * FROM transactions WHERE id = :id")
    Single<TransactionEntity> getTransactionById(long id);

    @Query("SELECT COALESCE(categoryId, 0) AS categoryId, type, SUM(amount) AS total, COUNT(*) AS count "
            + "FROM transactions WHERE date BETWEEN :start AND :end GROUP BY categoryId, type")
    Flowable<List<CategoryTotal>> getCategoryTotals(long start, long end);

    @Query("SELECT strftime('%Y-%m-%d', date / 1000, 'unixepoch', 'localtime') AS day, "
            + "SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END) AS income, "
            + "SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END) AS expense "
            + "FROM transactions WHERE date BETWEEN :start AND :end GROUP BY day ORDER BY day")
    Flowable<List<DailyTotal>> getDailyTotals(long start, long end);

    @Query("SELECT a.name AS name, SUM(t.amount) AS total, COUNT(*) AS count "
            + "FROM transactions t JOIN accounts a ON a.id = t.accountId "
            + "WHERE t.type = 'EXPENSE' AND t.date BETWEEN :start AND :end "
            + "GROUP BY a.id ORDER BY total DESC")
    Flowable<List<AccountTotal>> getExpenseByAccount(long start, long end);

    @Query("SELECT * FROM transactions WHERE type = 'EXPENSE' AND date BETWEEN :start AND :end "
            + "ORDER BY amount DESC LIMIT :limit")
    Flowable<List<TransactionEntity>> getTopExpenses(long start, long end, int limit);

    @Query("SELECT * FROM transactions WHERE id = :id")
    TransactionEntity findById(long id);

    @Query("SELECT * FROM transactions WHERE debtId = :debtId")
    List<TransactionEntity> findByDebt(long debtId);

    @Insert
    long insertRow(TransactionEntity transaction);

    @Update
    void updateRow(TransactionEntity transaction);

    @Query("DELETE FROM transactions WHERE id = :id")
    void deleteRow(long id);

    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId")
    void adjustBalance(long accountId, double delta);

    /** Chỉ lần trả mới làm đổi paid: khoản cho vay được trả bằng DEBT_IN, khoản đi vay bằng DEBT_OUT. */
    @Query("UPDATE debts SET paid = paid + :delta WHERE id = :debtId AND lent = (:type = 'DEBT_IN')")
    void adjustPaid(long debtId, TransactionType type, double delta);

    /** Mọi thay đổi giao dịch đều đi qua ba hàm dưới để số dư ví và sổ nợ luôn khớp với lịch sử. */
    @Transaction
    default long insertAndApply(TransactionEntity t) {
        applyToBalance(t, 1);
        return insertRow(t);
    }

    @Transaction
    default void updateAndApply(TransactionEntity t) {
        TransactionEntity old = findById(t.getId());
        if (old == null) throw new IllegalStateException("Giao dịch không còn tồn tại");
        applyToBalance(old, -1);
        applyToBalance(t, 1);
        updateRow(t);
    }

    @Transaction
    default void deleteAndRevert(long id) {
        TransactionEntity old = findById(id);
        if (old == null) return;
        applyToBalance(old, -1);
        deleteRow(id);
    }

    default void applyToBalance(TransactionEntity t, int sign) {
        double delta = sign * t.getAmount();
        if (t.getDebtId() != null) adjustPaid(t.getDebtId(), t.getType(), delta);
        if (t.getType() == TransactionType.INCOME || t.getType() == TransactionType.DEBT_IN) {
            adjustBalance(t.getAccountId(), delta);
            return;
        }
        adjustBalance(t.getAccountId(), -delta);
        if (t.getType() == TransactionType.TRANSFER && t.getToAccountId() != null) {
            adjustBalance(t.getToAccountId(), delta);
        }
    }
}
