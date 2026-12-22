package com.example.moneymate.presentation.screen.recurring;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.domain.model.RecurringInfo;
import com.example.moneymate.domain.model.enums.Frequency;
import com.example.moneymate.domain.repository.RecurringTransactionRepository;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class RecurringViewModel extends ViewModel {
    private final RecurringTransactionRepository repository;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<List<RecurringInfo>> items = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public RecurringViewModel(RecurringTransactionRepository repository) {
        this.repository = repository;
        disposables.add(repository.getActive()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(items::setValue, t -> error.setValue(t.getMessage())));
    }

    public void stop(RecurringInfo item) {
        disposables.add(repository.deleteById(item.id)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(() -> { }, t -> error.setValue(t.getMessage())));
    }

    public void update(RecurringInfo item, double amount, Frequency frequency, long next, @Nullable Long endDate) {
        // Kỳ tới có thể là hôm nay, ghi luôn thay vì chờ lần chạy nền kế tiếp.
        disposables.add(repository.updateSchedule(item, amount, frequency, next, endDate)
                .andThen(repository.processDue(DateUtils.endOfDay(LocalDate.now())))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(created -> { }, t -> error.setValue(t.getMessage())));
    }

    public LiveData<List<RecurringInfo>> getItems() { return items; }
    public LiveData<String> getError() { return error; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
