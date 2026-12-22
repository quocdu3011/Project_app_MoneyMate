package com.example.moneymate.data.repository;

import com.example.moneymate.data.local.database.dao.TransactionDao;
import com.example.moneymate.data.local.database.entity.TransactionEntity;
import com.example.moneymate.data.mapper.TransactionMapper;
import com.example.moneymate.domain.model.AccountTotal;
import com.example.moneymate.domain.model.CategoryTotal;
import com.example.moneymate.domain.model.DailyTotal;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.repository.TransactionRepository;

import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public class TransactionRepositoryImpl implements TransactionRepository {
    private final TransactionDao transactionDao;

    @Inject
    public TransactionRepositoryImpl(TransactionDao transactionDao) {
        this.transactionDao = transactionDao;
    }

    private static List<Transaction> toDomain(List<TransactionEntity> entities) {
        return entities.stream().map(TransactionMapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public Flowable<List<Transaction>> getAllTransactions() {
        return transactionDao.getAllTransactions().map(TransactionRepositoryImpl::toDomain);
    }

    @Override
    public Flowable<List<Transaction>> getRecentTransactions(int limit) {
        return transactionDao.getRecentTransactions(limit).map(TransactionRepositoryImpl::toDomain);
    }

    @Override
    public Single<List<Transaction>> getTransactionsByDateRange(long start, long end) {
        return transactionDao.getTransactionsByDateRange(start, end).map(TransactionRepositoryImpl::toDomain);
    }

    @Override
    public Single<Transaction> getTransactionById(long id) {
        return transactionDao.getTransactionById(id).map(TransactionMapper::toDomain);
    }

    @Override
    public Flowable<List<CategoryTotal>> getCategoryTotals(long start, long end) {
        return transactionDao.getCategoryTotals(start, end);
    }

    @Override
    public Flowable<List<DailyTotal>> getDailyTotals(long start, long end) {
        return transactionDao.getDailyTotals(start, end);
    }

    @Override
    public Flowable<List<AccountTotal>> getExpenseByAccount(long start, long end) {
        return transactionDao.getExpenseByAccount(start, end);
    }

    @Override
    public Flowable<List<Transaction>> getTopExpenses(long start, long end, int limit) {
        return transactionDao.getTopExpenses(start, end, limit).map(TransactionRepositoryImpl::toDomain);
    }

    @Override
    public Single<Long> insert(Transaction transaction) {
        return Single.fromCallable(() -> transactionDao.insertAndApply(TransactionMapper.toEntity(transaction)));
    }

    @Override
    public Completable update(Transaction transaction) {
        return Completable.fromAction(() -> transactionDao.updateAndApply(TransactionMapper.toEntity(transaction)));
    }

    @Override
    public Completable delete(Transaction transaction) {
        return Completable.fromAction(() -> transactionDao.deleteAndRevert(transaction.getId()));
    }
}
