package com.example.moneymate.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.hilt.work.HiltWorker;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.moneymate.R;
import com.example.moneymate.data.BudgetRollover;
import com.example.moneymate.domain.BudgetAlert;
import com.example.moneymate.domain.model.Transaction;
import com.example.moneymate.domain.repository.RecurringTransactionRepository;
import com.example.moneymate.presentation.MainActivity;
import com.example.moneymate.util.DateUtils;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;

@HiltWorker
public class RecurringTransactionWorker extends Worker {
    private static final String CHANNEL = "recurring";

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
        Context context = getApplicationContext();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Giao dịch định kỳ", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        String text = String.join("\n", lines);
        // Android tự bỏ qua thông báo nếu người dùng chưa cấp quyền.
        manager.notify(1, new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_repeat)
                .setContentTitle("MoneyMate")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
