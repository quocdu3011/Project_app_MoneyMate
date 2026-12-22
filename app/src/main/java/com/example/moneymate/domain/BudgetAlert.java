package com.example.moneymate.domain;

import com.example.moneymate.domain.model.Budget;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.model.enums.TransactionType;
import com.example.moneymate.domain.repository.BudgetRepository;
import com.example.moneymate.domain.repository.CategoryRepository;
import com.example.moneymate.util.Constants;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Maybe;

/** Báo khi một khoản chi vừa ghi làm ngân sách chạm mốc 80% hoặc 100%. */
public class BudgetAlert {
    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;

    @Inject
    public BudgetAlert(BudgetRepository budgetRepository, CategoryRepository categoryRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
    }

    public Maybe<String> check(Transaction saved) {
        if (saved.getType() != TransactionType.EXPENSE || saved.getCategoryId() == 0) return Maybe.empty();
        LocalDate date = DateUtils.toLocalDate(saved.getDate());
        return budgetRepository.getBudgetsByMonthYear(date.getMonthValue(), date.getYear())
                .firstElement()
                .flatMap(budgets -> {
                    for (Budget b : budgets) {
                        if (b.getCategoryId() == saved.getCategoryId()) {
                            String text = message(b.getSpent() - saved.getAmount(), b.getSpent(), b.getAmount());
                            if (text == null) return Maybe.empty();
                            return categoryRepository.getCategoryById(b.getCategoryId()).toMaybe()
                                    .map(c -> c.getName() + ": " + text);
                        }
                    }
                    return Maybe.empty();
                });
    }

    static String message(double before, double after, double limit) {
        if (limit <= 0) return null;
        if (after >= limit * Constants.BUDGET_EXCEEDED_THRESHOLD) {
            return before < limit * Constants.BUDGET_EXCEEDED_THRESHOLD ? "đã dùng hết ngân sách tháng" : null;
        }
        if (after >= limit * Constants.BUDGET_WARNING_THRESHOLD
                && before < limit * Constants.BUDGET_WARNING_THRESHOLD) {
            return "đã dùng " + (int) (after / limit * 100) + "% ngân sách tháng";
        }
        return null;
    }
}
