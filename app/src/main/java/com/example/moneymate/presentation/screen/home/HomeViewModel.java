package com.example.moneymate.presentation.screen.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.CategoryTotal;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.domain.repository.AccountRepository;
import com.example.moneymate.domain.repository.CategoryRepository;
import com.example.moneymate.domain.repository.TransactionRepository;
import com.example.moneymate.util.DateUtils;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.functions.Consumer;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class HomeViewModel extends ViewModel {
    private static final int RECENT_COUNT = 10;

    private final UserPreferences preferences;
    private final CompositeDisposable disposables = new CompositeDisposable();

    private final MutableLiveData<List<Transaction>> recentTransactions = new MutableLiveData<>();
    private final MutableLiveData<Double> totalBalance = new MutableLiveData<>(0.0);
    private final MutableLiveData<Double> monthlyIncome = new MutableLiveData<>(0.0);
    private final MutableLiveData<Double> monthlyExpense = new MutableLiveData<>(0.0);
    private final MutableLiveData<List<Category>> categories = new MutableLiveData<>();
    private final MutableLiveData<Boolean> balanceHidden = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    @Inject
    public HomeViewModel(TransactionRepository transactionRepository,
                         AccountRepository accountRepository,
                         CategoryRepository categoryRepository,
                         UserPreferences preferences) {
        this.preferences = preferences;
        balanceHidden.setValue(preferences.isBalanceHidden());
        int month = DateUtils.getCurrentMonth(), year = DateUtils.getCurrentYear();
        observe(transactionRepository.getRecentTransactions(RECENT_COUNT), recentTransactions::setValue);
        observe(transactionRepository.getCategoryTotals(
                DateUtils.getStartOfMonth(month, year), DateUtils.getEndOfMonth(month, year)), this::setMonthTotals);
        observe(accountRepository.getAllAccounts(), accounts ->
                totalBalance.setValue(accounts.stream().mapToDouble(Account::getBalance).sum()));
        observe(categoryRepository.getAllCategories(), categories::setValue);
    }

    private <T> void observe(Flowable<T> source, Consumer<T> onNext) {
        disposables.add(source.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(onNext, t -> error.setValue(t.getMessage())));
    }

    private void setMonthTotals(List<CategoryTotal> totals) {
        double income = 0, expense = 0;
        for (CategoryTotal t : totals) {
            if (t.type == TransactionType.INCOME) income += t.total;
            else if (t.type == TransactionType.EXPENSE) expense += t.total;
        }
        monthlyIncome.setValue(income);
        monthlyExpense.setValue(expense);
    }

    public void toggleBalance() {
        boolean hidden = !preferences.isBalanceHidden();
        preferences.setBalanceHidden(hidden);
        balanceHidden.setValue(hidden);
    }

    public LiveData<List<Transaction>> getRecentTransactions() { return recentTransactions; }
    public LiveData<Double> getTotalBalance() { return totalBalance; }
    public LiveData<Double> getMonthlyIncome() { return monthlyIncome; }
    public LiveData<Double> getMonthlyExpense() { return monthlyExpense; }
    public LiveData<List<Category>> getCategories() { return categories; }
    public LiveData<Boolean> getBalanceHidden() { return balanceHidden; }
    public LiveData<String> getError() { return error; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
