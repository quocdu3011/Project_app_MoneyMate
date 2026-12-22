package com.example.moneymate.data.repository;

import com.example.moneymate.data.local.database.dao.AccountDao;
import com.example.moneymate.data.mapper.AccountMapper;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.repository.AccountRepository;
import com.example.moneymate.util.VietnameseOrder;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public class AccountRepositoryImpl implements AccountRepository {
    private final AccountDao accountDao;

    @Inject
    public AccountRepositoryImpl(AccountDao accountDao) {
        this.accountDao = accountDao;
    }

    @Override
    public Flowable<List<Account>> getAllAccounts() {
        return accountDao.getAllAccounts()
                .map(entities -> entities.stream().map(AccountMapper::toDomain)
                        .sorted(Comparator.comparing(Account::isDefault).reversed()
                                .thenComparing(VietnameseOrder.by(Account::getName))).collect(Collectors.toList()));
    }

    @Override
    public Single<Long> insert(Account account) {
        return accountDao.insert(AccountMapper.toEntity(account));
    }

    @Override
    public Completable update(Account account) {
        return accountDao.update(AccountMapper.toEntity(account));
    }

    @Override
    public Completable delete(Account account) {
        return accountDao.delete(AccountMapper.toEntity(account));
    }

}
