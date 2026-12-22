package com.example.moneymate.presentation.screen.goal;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.domain.model.Goal;
import com.example.moneymate.domain.repository.GoalRepository;
import com.example.moneymate.util.DateUtils;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class GoalViewModel extends ViewModel {
    private final GoalRepository repository;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<List<Goal>> goals = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public GoalViewModel(GoalRepository repository) {
        this.repository = repository;
        disposables.add(repository.getAllGoals()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(goals::setValue, t -> error.setValue(t.getMessage())));
    }

    public void save(Goal goal) {
        if (goal.getId() != 0) {
            run(repository.update(goal));
            return;
        }
        goal.setCreatedAt(DateUtils.now());
        run(repository.insert(goal).ignoreElement());
    }

    public void delete(Goal goal) {
        run(repository.delete(goal));
    }

    private void run(Completable work) {
        disposables.add(work.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(() -> { }, t -> error.setValue(t.getMessage())));
    }

    public LiveData<List<Goal>> getGoals() { return goals; }
    public LiveData<String> getError() { return error; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
