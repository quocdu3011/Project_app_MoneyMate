package com.example.moneymate.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.moneymate.R;
import com.example.moneymate.data.BudgetRollover;
import com.example.moneymate.domain.BudgetAlert;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.repository.RecurringTransactionRepository;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;

@HiltWorker
public class RecurringTransactionWorker extends Worker {
    private final RecurringTransactionRepository recurringRepo;
    private final BudgetAlert budgetAlert;
    private final BudgetRollover budgetRollover;

    @AssistedInject
    public RecurringTransactionWorker(
            @Assisted @NonNull Context context,
            @Assisted @NonNull WorkerParameters params,
            RecurringTransactionRepository recurringRepo,
            BudgetAlert budgetAlert,
            BudgetRollover budgetRollover) {
        super(context, params);
        this.recurringRepo = recurringRepo;
        this.budgetAlert = budgetAlert;
        this.budgetRollover = budgetRollover;
    }

    @NonNull
    @Override
    public Result doWork() {
        List<Transaction> created;
        try {
            budgetRollover.run(LocalDate.now()).blockingAwait();
            created = recurringRepo.processDue(DateUtils.endOfDay(LocalDate.now())).blockingGet();
        } catch (Exception e) {
            return Result.retry();
        }
        if (!created.isEmpty()) notifyCreated(created);
        return Result.success();
    }

    private void notifyCreated(List<Transaction> created) {
        Set<String> lines = new LinkedHashSet<>();
        lines.add("Đã ghi " + created.size() + " giao dịch định kỳ");
        for (Transaction t : created) {
            String alert = budgetAlert.check(t).onErrorComplete().blockingGet();
            if (alert != null) lines.add(alert);
        }
        Notifications.show(getApplicationContext(), 1, "recurring", "Giao dịch định kỳ", R.drawable.ic_repeat,
                String.join("\n", lines));
    }
}
