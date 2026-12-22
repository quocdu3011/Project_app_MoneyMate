package com.example.moneymate.domain.repository;

import com.example.moneymate.domain.model.Budget;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public interface BudgetRepository {
    Flowable<List<Budget>> getBudgetsByMonthYear(int month, int year);
    Single<Long> insert(Budget budget);
    /** Chép ngân sách gần nhất (không cũ hơn since) sang tháng này nếu tháng này còn trống. */
    Completable copyLatestTo(int month, int year, int since);
    Completable delete(Budget budget);
}
