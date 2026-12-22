package com.example.moneymate.data.repository;

import androidx.annotation.Nullable;

import com.example.moneymate.data.local.database.AppDatabase;
import com.example.moneymate.data.local.database.dao.DebtDao;
import com.example.moneymate.data.local.database.dao.TransactionDao;
import com.example.moneymate.data.local.database.entity.TransactionEntity;
import com.example.moneymate.data.mapper.DebtMapper;
import com.example.moneymate.domain.model.Debt;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.domain.repository.DebtRepository;
import com.example.moneymate.util.DateUtils;

import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;

public class DebtRepositoryImpl implements DebtRepository {
    private final AppDatabase database;
    private final DebtDao dao;
    private final TransactionDao transactionDao;

    @Inject
    public DebtRepositoryImpl(AppDatabase database, DebtDao dao, TransactionDao transactionDao) {
        this.database = database;
        this.dao = dao;
        this.transactionDao = transactionDao;
    }

    @Override
    public Flowable<List<Debt>> getAll() {
        return dao.getAll().map(list -> list.stream().map(DebtMapper::toDomain).collect(Collectors.toList()));
    }

    @Override
    public Completable insert(Debt debt, @Nullable Long accountId) {
        return inTransaction(() -> {
            long id = dao.insertRow(DebtMapper.toEntity(debt));
            if (accountId != null) {
                addTransaction(id, debt.openingType(), debt.getAmount(), accountId, debt.getDate(), openingNote(debt));
            }
        });
    }

    @Override
    public Completable update(Debt debt) {
        return inTransaction(() -> {
            dao.updateDetails(debt.getId(), debt.getPerson(), debt.getAmount(), debt.getDate(),
                    debt.getDueDate(), debt.getNote());
            for (TransactionEntity t : transactionDao.findByDebt(debt.getId())) {
                if (t.getType() != debt.openingType()) continue;
                t.setAmount(debt.getAmount());
                t.setDate(debt.getDate());
                t.setNote(openingNote(debt));
                t.setUpdatedAt(DateUtils.now());
                transactionDao.updateAndApply(t);
            }
        });
    }

    @Override
    public Completable repay(Debt debt, double amount, long accountId, long date) {
        return inTransaction(() -> addTransaction(debt.getId(), debt.repaymentType(), amount, accountId, date,
                debt.isLent() ? debt.getPerson() + " trả nợ" : "Trả nợ " + debt.getPerson()));
    }

    @Override
    public Completable delete(Debt debt, boolean withTransactions) {
        return inTransaction(() -> {
            if (withTransactions) {
                for (TransactionEntity t : transactionDao.findByDebt(debt.getId())) {
                    transactionDao.deleteAndRevert(t.getId());
                }
            }
            dao.deleteRow(debt.getId());
        });
    }

    private Completable inTransaction(Runnable work) {
        return Completable.fromAction(() -> database.runInTransaction(work));
    }

    private static String openingNote(Debt debt) {
        return (debt.isLent() ? "Cho " + debt.getPerson() + " vay" : "Vay " + debt.getPerson())
                + (debt.getNote().isEmpty() ? "" : " · " + debt.getNote());
    }

    private void addTransaction(long debtId, TransactionType type, double amount, long accountId, long date,
                                String note) {
        TransactionEntity t = new TransactionEntity();
        t.setDebtId(debtId);
        t.setType(type);
        t.setAmount(amount);
        t.setAccountId(accountId);
        t.setDate(date);
        t.setNote(note);
        t.setCreatedAt(DateUtils.now());
        t.setUpdatedAt(DateUtils.now());
        transactionDao.insertAndApply(t);
    }
}
