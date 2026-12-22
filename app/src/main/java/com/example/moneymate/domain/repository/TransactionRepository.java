package com.example.moneymate.domain.repository;

import com.example.moneymate.domain.model.AccountTotal;
import com.example.moneymate.domain.model.CategoryTotal;
import com.example.moneymate.domain.model.DailyTotal;
import com.example.moneymate.domain.model.Transaction;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

/** insert, update và delete tự cập nhật số dư ví trong cùng một transaction của database. */
public interface TransactionRepository {
    Flowable<List<Transaction>> getAllTransactions();
    Flowable<List<Transaction>> getRecentTransactions(int limit);
    Single<List<Transaction>> getTransactionsByDateRange(long start, long end);
    Single<Transaction> getTransactionById(long id);
    Flowable<List<CategoryTotal>> getCategoryTotals(long start, long end);
    Flowable<List<DailyTotal>> getDailyTotals(long start, long end);
    Flowable<List<AccountTotal>> getExpenseByAccount(long start, long end);
    Flowable<List<Transaction>> getTopExpenses(long start, long end, int limit);
    Single<Long> insert(Transaction transaction);
    Completable update(Transaction transaction);
    Completable delete(Transaction transaction);
}
