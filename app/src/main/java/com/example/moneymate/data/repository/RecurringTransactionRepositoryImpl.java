package com.example.moneymate.data.repository;

import com.example.moneymate.data.local.database.AppDatabase;
import com.example.moneymate.data.local.database.dao.RecurringTransactionDao;
import com.example.moneymate.data.local.database.dao.TransactionDao;
import com.example.moneymate.data.local.database.entity.RecurringTransactionEntity;
import com.example.moneymate.data.local.database.entity.TransactionEntity;
import com.example.moneymate.data.mapper.TransactionMapper;
import com.example.moneymate.domain.model.RecurringInfo;
import com.example.moneymate.domain.model.RecurringTransaction;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.repository.RecurringTransactionRepository;
import com.example.moneymate.util.DateUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public class RecurringTransactionRepositoryImpl implements RecurringTransactionRepository {
    private final AppDatabase database;
    private final RecurringTransactionDao dao;
    private final TransactionDao transactionDao;

    @Inject
    public RecurringTransactionRepositoryImpl(AppDatabase database, RecurringTransactionDao dao,
                                              TransactionDao transactionDao) {
        this.database = database;
        this.dao = dao;
        this.transactionDao = transactionDao;
    }

    @Override
    public Flowable<List<RecurringInfo>> getActive() {
        return dao.getActive();
    }

    @Override
    public Single<Long> insert(RecurringTransaction d) {
        RecurringTransactionEntity e = new RecurringTransactionEntity();
        e.setId(d.getId());
        e.setTransactionId(d.getTransactionId());
        e.setFrequency(d.getFrequency());
        e.setStartDate(d.getStartDate());
        e.setEndDate(d.getEndDate());
        e.setNextOccurrence(d.getNextOccurrence());
        e.setActive(d.isActive());
        return dao.insert(e);
    }

    @Override
    public Completable deleteById(long id) {
        return dao.deleteById(id);
    }

    @Override
    public Single<List<Transaction>> processDue(long until) {
        return Single.fromCallable(() ->
                database.runInTransaction((Callable<List<Transaction>>) () -> createDue(until)));
    }

    private List<Transaction> createDue(long until) {
        List<Transaction> created = new ArrayList<>();
        for (RecurringTransactionEntity r : dao.findDue(until)) {
            TransactionEntity template = transactionDao.findById(r.getTransactionId());
            long next = r.getNextOccurrence();
            while (next <= until && (r.getEndDate() == null || next <= r.getEndDate())) {
                Transaction t = TransactionMapper.toDomain(template);
                t.setId(0);
                t.setDate(next);
                t.setCreatedAt(DateUtils.now());
                t.setUpdatedAt(DateUtils.now());
                transactionDao.insertAndApply(TransactionMapper.toEntity(t));
                created.add(t);
                next = DateUtils.nextOccurrence(r.getStartDate(), r.getFrequency(), next);
            }
            r.setNextOccurrence(next);
            r.setActive(r.getEndDate() == null || next <= r.getEndDate());
            dao.updateRow(r);
        }
        return created;
    }
}
