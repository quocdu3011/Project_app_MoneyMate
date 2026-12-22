package com.example.moneymate.presentation.screen.report;

import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.data.export.CsvExporter;
import com.example.moneymate.domain.repository.CategoryRepository;
import com.example.moneymate.domain.repository.TransactionRepository;

import java.time.LocalDate;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.SerialDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class ReportViewModel extends ViewModel {
    private static final int TOP_COUNT = 5;

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final CsvExporter csvExporter;

    private final CompositeDisposable disposables = new CompositeDisposable();
    // Đổi kỳ thì hủy truy vấn của kỳ cũ, tránh số liệu cũ ghi đè số liệu mới.
    private final SerialDisposable reportQuery = new SerialDisposable();
    private final MutableLiveData<ReportData> report = new MutableLiveData<>();
    private final MutableLiveData<String> message = new MutableLiveData<>();
    private ReportPeriod period = ReportPeriod.of(ReportPeriod.Type.MONTH, LocalDate.now());

    @Inject
    public ReportViewModel(TransactionRepository transactionRepository,
                           CategoryRepository categoryRepository, CsvExporter csvExporter) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.csvExporter = csvExporter;
        disposables.add(reportQuery);
        setPeriod(period);
    }

    public void setPeriod(ReportPeriod p) {
        period = p;
        LocalDate today = LocalDate.now();
        ReportPeriod before = p.previous(today);
        long start = p.startMillis(), end = p.endMillis();
        reportQuery.set(Flowable.combineLatest(
                        transactionRepository.getCategoryTotals(start, end),
                        transactionRepository.getCategoryTotals(before.startMillis(), before.endMillis()),
                        transactionRepository.getDailyTotals(start, end),
                        transactionRepository.getTopExpenses(start, end, TOP_COUNT),
                        transactionRepository.getExpenseByAccount(start, end),
                        categoryRepository.getAllCategories(),
                        (current, previous, daily, top, accounts, categories) ->
                                ReportData.build(p, today, current, previous, daily, top, accounts, categories))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(report::setValue, t -> message.setValue(t.getMessage())));
    }

    public void exportCsv(Uri uri) {
        disposables.add(csvExporter.export(uri, period.startMillis(), period.endMillis())
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(count -> message.setValue("Đã xuất " + count + " giao dịch"),
                        t -> message.setValue("Không xuất được tệp: " + t.getMessage())));
    }

    public ReportPeriod getPeriod() { return period; }
    public LiveData<ReportData> getReport() { return report; }
    public LiveData<String> getMessage() { return message; }
    public void onMessageShown() { message.setValue(null); }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
