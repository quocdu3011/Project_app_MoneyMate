package com.example.moneymate.data;

import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.domain.repository.BudgetRepository;

import java.time.LocalDate;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Completable;

/** Đầu mỗi tháng tự chép ngân sách tháng trước sang, đúng một lần để tôn trọng việc người dùng đã xóa. */
public class BudgetRollover {
    private final BudgetRepository budgets;
    private final UserPreferences preferences;

    @Inject
    public BudgetRollover(BudgetRepository budgets, UserPreferences preferences) {
        this.budgets = budgets;
        this.preferences = preferences;
    }

    public Completable run(LocalDate today) {
        return Completable.defer(() -> {
            int month = today.getYear() * 12 + today.getMonthValue();
            int last = preferences.getBudgetRolledMonth();
            if (last == month) return Completable.complete();
            // Không lấy tháng cũ hơn lần chép trước: người dùng xóa hết ngân sách tháng đó là muốn ngừng dùng.
            return budgets.copyLatestTo(today.getMonthValue(), today.getYear(), last)
                    .doOnComplete(() -> preferences.setBudgetRolledMonth(month));
        });
    }
}
