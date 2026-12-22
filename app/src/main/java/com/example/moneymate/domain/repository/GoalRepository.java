package com.example.moneymate.domain.repository;

import com.example.moneymate.domain.model.Goal;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public interface GoalRepository {
    Flowable<List<Goal>> getAllGoals();
    Single<Long> insert(Goal goal);
    Completable update(Goal goal);
    Completable delete(Goal goal);
}
