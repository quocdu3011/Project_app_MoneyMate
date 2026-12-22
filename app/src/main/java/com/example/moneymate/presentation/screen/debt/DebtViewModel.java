package com.example.moneymate.presentation.screen.debt;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Debt;
import com.example.moneymate.domain.repository.AccountRepository;
import com.example.moneymate.domain.repository.DebtRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class DebtViewModel extends ViewModel {
    private final DebtRepository repository;
    private final UserPreferences preferences;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<List<Debt>> debts = new MutableLiveData<>();
    private final MutableLiveData<List<Account>> accounts = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public DebtViewModel(DebtRepository repository, AccountRepository accountRepository,
                         UserPreferences preferences) {
        this.repository = repository;
        this.preferences = preferences;
        disposables.add(accountRepository.getAllAccounts()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(accounts::setValue, t -> error.setValue(t.getMessage())));
        disposables.add(repository.getAll()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(debts::setValue, t -> error.setValue(t.getMessage())));
    }

    /** Thêm mới khi id = 0. accountId chỉ dùng khi thêm; null là không ghi vào ví. */
    public void save(Debt debt, @Nullable Long accountId) {
        run(debt.getId() == 0 ? repository.insert(debt, accountId).doOnComplete(preferences::markEntryToday)
                : repository.update(debt));
    }

    public void repay(Debt debt, double amount, long accountId, long date) {
        run(repository.repay(debt, amount, accountId, date).doOnComplete(preferences::markEntryToday));
    }

    public void delete(Debt debt, boolean withTransactions) {
        run(repository.delete(debt, withTransactions));
    }

    @Nullable
    public Debt find(long id) {
        if (debts.getValue() != null) {
            for (Debt d : debts.getValue()) if (d.getId() == id) return d;
        }
        return null;
    }

    private void run(Completable work) {
        disposables.add(work.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(() -> { }, t -> error.setValue(t.getMessage())));
    }

    public LiveData<List<Debt>> getDebts() { return debts; }
    public LiveData<List<Account>> getAccounts() { return accounts; }
    public LiveData<String> getError() { return error; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
