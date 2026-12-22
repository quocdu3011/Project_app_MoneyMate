package com.example.moneymate.presentation.screen.transaction;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.domain.BudgetAlert;
import com.example.moneymate.domain.model.Account;
import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.RecurringTransaction;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.Frequency;
import com.example.moneymate.domain.repository.AccountRepository;
import com.example.moneymate.domain.repository.CategoryRepository;
import com.example.moneymate.domain.repository.RecurringTransactionRepository;
import com.example.moneymate.domain.repository.TransactionRepository;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Dùng cho màn hình thêm, sửa và xem chi tiết một giao dịch. */
@HiltViewModel
public class TransactionViewModel extends ViewModel {
    private final TransactionRepository transactionRepository;
    private final RecurringTransactionRepository recurringRepository;
    private final BudgetAlert budgetAlert;
    private final UserPreferences preferences;
    private final CompositeDisposable disposables = new CompositeDisposable();

    private final MutableLiveData<List<Account>> accounts = new MutableLiveData<>();
    private final MutableLiveData<List<Category>> categories = new MutableLiveData<>();
    private final MutableLiveData<Transaction> selectedTransaction = new MutableLiveData<>();
    /** Thông báo khi lưu hoặc xóa xong; màn hình đóng lại khi nhận được. */
    private final MutableLiveData<String> done = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private boolean busy;

    @Inject
    public TransactionViewModel(TransactionRepository transactionRepository,
                                AccountRepository accountRepository,
                                CategoryRepository categoryRepository,
                                RecurringTransactionRepository recurringRepository,
                                BudgetAlert budgetAlert,
                                UserPreferences preferences) {
        this.transactionRepository = transactionRepository;
        this.recurringRepository = recurringRepository;
        this.budgetAlert = budgetAlert;
        this.preferences = preferences;
        disposables.add(accountRepository.getAllAccounts()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(accounts::setValue, t -> error.setValue(t.getMessage())));
        disposables.add(categoryRepository.getAllCategories()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(categories::setValue, t -> error.setValue(t.getMessage())));
    }

    public void loadTransaction(long id) {
        disposables.add(transactionRepository.getTransactionById(id)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(selectedTransaction::setValue, t -> error.setValue(t.getMessage())));
    }

    /** Thêm mới khi id = 0, ngược lại là sửa. repeat khác null thì tạo thêm lịch định kỳ. */
    public void saveTransaction(Transaction transaction, @Nullable Frequency repeat) {
        long now = DateUtils.now();
        transaction.setUpdatedAt(now);
        if (transaction.getId() != 0) {
            run(transactionRepository.update(transaction).toSingleDefault("Đã cập nhật giao dịch"));
            return;
        }
        transaction.setCreatedAt(now);
        Completable save = transactionRepository.insert(transaction)
                .doOnSuccess(id -> preferences.markEntryToday())
                .flatMapCompletable(id -> repeat == null ? Completable.complete() : schedule(id, transaction, repeat));
        run(save.andThen(budgetAlert.check(transaction).onErrorComplete()
                .map(alert -> "Đã lưu. " + alert).defaultIfEmpty("Đã lưu giao dịch")));
    }

    private Completable schedule(long id, Transaction t, Frequency repeat) {
        long next = DateUtils.nextOccurrence(t.getDate(), repeat, t.getDate());
        // Ngày bắt đầu nằm trong quá khứ thì ghi luôn các kỳ đã qua.
        return recurringRepository.insert(new RecurringTransaction(0, id, repeat, t.getDate(), null, next, true))
                .flatMap(ignored -> recurringRepository.processDue(DateUtils.endOfDay(LocalDate.now())))
                .ignoreElement();
    }

    public void deleteTransaction(Transaction transaction) {
        run(transactionRepository.delete(transaction).toSingleDefault("Đã xóa giao dịch"));
    }

    private void run(Single<String> work) {
        if (busy) return; // chặn bấm lưu hai lần
        busy = true;
        disposables.add(work.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doFinally(() -> busy = false)
                .subscribe(done::setValue, t -> error.setValue(t.getMessage())));
    }

    public LiveData<List<Account>> getAccounts() { return accounts; }
    public LiveData<List<Category>> getCategories() { return categories; }
    public LiveData<Transaction> getSelectedTransaction() { return selectedTransaction; }
    public LiveData<String> getDone() { return done; }
    public LiveData<String> getError() { return error; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
