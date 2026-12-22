package com.example.moneymate.data.local.database.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.moneymate.data.local.database.entity.GoalEntity;

import java.util.List;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

@Dao
public interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY deadline IS NULL, deadline ASC, id ASC")
    Flowable<List<GoalEntity>> getAllGoals();

    @Insert
    Single<Long> insert(GoalEntity goal);

    @Update
    Completable update(GoalEntity goal);

    @Delete
    Completable delete(GoalEntity goal);
}
