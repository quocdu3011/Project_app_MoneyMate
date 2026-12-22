package com.example.moneymate.data.repository;

import com.example.moneymate.data.local.database.dao.BudgetDao;
import com.example.moneymate.data.mapper.BudgetMapper;
import com.example.moneymate.domain.model.Budget;
import com.example.moneymate.domain.repository.BudgetRepository;
import com.example.moneymate.util.DateUtils;

import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public class BudgetRepositoryImpl implements BudgetRepository {
    private final BudgetDao budgetDao;

    @Inject
    public BudgetRepositoryImpl(BudgetDao budgetDao) {
        this.budgetDao = budgetDao;
    }

    @Override
    public Flowable<List<Budget>> getBudgetsByMonthYear(int month, int year) {
        return budgetDao.getBudgets(month, year,
                        DateUtils.getStartOfMonth(month, year), DateUtils.getEndOfMonth(month, year))
                .map(entities -> entities.stream().map(BudgetMapper::toDomain).collect(Collectors.toList()));
    }

    @Override
    public Single<Long> insert(Budget budget) {
        return budgetDao.insert(BudgetMapper.toEntity(budget));
    }

    @Override
    public Completable copyLatestTo(int month, int year, int since) {
        return budgetDao.copyLatestTo(month, year, since, DateUtils.now());
    }

    @Override
    public Completable delete(Budget budget) {
        return budgetDao.delete(BudgetMapper.toEntity(budget));
    }
}
