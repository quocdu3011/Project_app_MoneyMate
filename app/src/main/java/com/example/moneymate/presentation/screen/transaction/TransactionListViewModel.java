package com.example.moneymate.presentation.screen.transaction;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.moneymate.domain.model.Category;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.domain.repository.CategoryRepository;
import com.example.moneymate.domain.repository.TransactionRepository;
import com.example.moneymate.presentation.adapter.DayHeader;
import com.example.moneymate.util.DateUtils;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.processors.BehaviorProcessor;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class TransactionListViewModel extends ViewModel {
    /** Bộ lọc bất biến; type hoặc categoryId bằng null nghĩa là không lọc theo tiêu chí đó. */
    static class Filter {
        final String query;
        final TransactionType type;
        final Long categoryId;
        final long start;
        final long end;

        Filter(String query, TransactionType type, Long categoryId, long start, long end) {
            this.query = query;
            this.type = type;
            this.categoryId = categoryId;
            this.start = start;
            this.end = end;
        }
    }

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<List<Object>> rows = new MutableLiveData<>();
    private final MutableLiveData<List<Category>> categories = new MutableLiveData<>();
    private Filter filter = new Filter("", null, null, 0, Long.MAX_VALUE);
    private final BehaviorProcessor<Filter> filters = BehaviorProcessor.createDefault(filter);

    @Inject
    public TransactionListViewModel(TransactionRepository transactionRepository,
                                    CategoryRepository categoryRepository) {
        Flowable<List<Category>> allCategories = categoryRepository.getAllCategories()
                .subscribeOn(Schedulers.io()).replay(1).refCount();
        disposables.add(allCategories.observeOn(AndroidSchedulers.mainThread())
                .subscribe(categories::setValue, t -> { }));
        disposables.add(Flowable.combineLatest(
                        transactionRepository.getAllTransactions().subscribeOn(Schedulers.io()),
                        allCategories,
                        filters.onBackpressureLatest().observeOn(Schedulers.computation()),
                        TransactionListViewModel::buildRows)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(rows::setValue, t -> rows.setValue(new ArrayList<>())));
    }

    public void setQuery(String query) {
        apply(new Filter(query, filter.type, filter.categoryId, filter.start, filter.end));
    }

    public void setType(TransactionType type) {
        apply(new Filter(filter.query, type, filter.categoryId, filter.start, filter.end));
    }

    public void setScope(Long categoryId, long start, long end) {
        apply(new Filter(filter.query, filter.type, categoryId, start, end));
    }

    private void apply(Filter f) {
        filter = f;
        filters.onNext(f);
    }

    static List<Object> buildRows(List<Transaction> transactions, List<Category> categories, Filter f) {
        Map<Long, String> names = new HashMap<>();
        for (Category c : categories) names.put(c.getId(), normalize(c.getName()));
        String query = normalize(f.query.trim());
        String digits = query.replaceAll("[.,\\s₫]", "");

        List<Object> rows = new ArrayList<>();
        LocalDate day = null;
        double net = 0;
        int headerAt = -1;
        for (Transaction t : transactions) {
            if (f.type != null && t.getType() != f.type) continue;
            if (f.categoryId != null && t.getCategoryId() != f.categoryId) continue;
            if (t.getDate() < f.start || t.getDate() > f.end) continue;
            if (!query.isEmpty() && !matches(t, names.get(t.getCategoryId()), query, digits)) continue;

            LocalDate date = DateUtils.toLocalDate(t.getDate());
            if (!date.equals(day)) {
                if (headerAt >= 0) rows.set(headerAt, new DayHeader(day, net));
                headerAt = rows.size();
                rows.add(null); // thay bằng tiêu đề thật khi đã cộng xong ngày
                day = date;
                net = 0;
            }
            if (t.getType() == TransactionType.INCOME) net += t.getAmount();
            else if (t.getType() == TransactionType.EXPENSE) net -= t.getAmount();
            rows.add(t);
        }
        if (headerAt >= 0) rows.set(headerAt, new DayHeader(day, net));
        return rows;
    }

    private static boolean matches(Transaction t, String categoryName, String query, String digits) {
        if (t.getNote() != null && normalize(t.getNote()).contains(query)) return true;
        if (categoryName != null && categoryName.contains(query)) return true;
        return !digits.isEmpty() && BigDecimal.valueOf(t.getAmount()).toPlainString().startsWith(digits);
    }

    /** Bỏ dấu và chữ hoa để gõ "an uong" vẫn tìm thấy "Ăn uống". */
    static String normalize(String s) {
        return MARKS.matcher(Normalizer.normalize(s, Normalizer.Form.NFD)).replaceAll("")
                .toLowerCase(Locale.ROOT).replace('đ', 'd');
    }

    public LiveData<List<Object>> getRows() { return rows; }
    public LiveData<List<Category>> getCategories() { return categories; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }
}
