package com.example.moneymate.data.repository;

import com.example.moneymate.data.local.database.dao.GoalDao;
import com.example.moneymate.data.mapper.GoalMapper;
import com.example.moneymate.domain.model.Goal;
import com.example.moneymate.domain.repository.GoalRepository;

import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

public class GoalRepositoryImpl implements GoalRepository {
    private final GoalDao goalDao;

    @Inject
    public GoalRepositoryImpl(GoalDao goalDao) {
        this.goalDao = goalDao;
    }

    @Override
    public Flowable<List<Goal>> getAllGoals() {
        return goalDao.getAllGoals()
                .map(entities -> entities.stream().map(GoalMapper::toDomain).collect(Collectors.toList()));
    }

    @Override
    public Single<Long> insert(Goal goal) {
        return goalDao.insert(GoalMapper.toEntity(goal));
    }

    @Override
    public Completable update(Goal goal) {
        return goalDao.update(GoalMapper.toEntity(goal));
    }

    @Override
    public Completable delete(Goal goal) {
        return goalDao.delete(GoalMapper.toEntity(goal));
    }
}
