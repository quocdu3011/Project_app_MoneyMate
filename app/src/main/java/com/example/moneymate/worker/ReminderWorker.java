package com.example.moneymate.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.hilt.work.HiltWorker;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.moneymate.R;
import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.util.Constants;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.concurrent.TimeUnit;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;

/** Nhắc ghi chép mỗi ngày, bỏ qua nếu hôm nay người dùng đã ghi. */
@HiltWorker
public class ReminderWorker extends Worker {
    private final UserPreferences preferences;

    @AssistedInject
    public ReminderWorker(@Assisted @NonNull Context context, @Assisted @NonNull WorkerParameters params,
                          UserPreferences preferences) {
        super(context, params);
        this.preferences = preferences;
    }

    /** UPDATE khi đổi giờ; KEEP khi mở ứng dụng để không dời mất lời nhắc sắp chạy. */
    public static void schedule(Context context, int minutes, ExistingPeriodicWorkPolicy policy) {
        WorkManager manager = WorkManager.getInstance(context);
        if (minutes < 0) {
            manager.cancelUniqueWork(Constants.WORK_REMINDER);
            return;
        }
        // Đặt lại giờ sau mỗi lần chạy vì chu kỳ 24 giờ của WorkManager trễ dần theo từng ngày.
        manager.enqueueUniquePeriodicWork(Constants.WORK_REMINDER, policy,
                new PeriodicWorkRequest.Builder(ReminderWorker.class, 1, TimeUnit.DAYS)
                        .setNextScheduleTimeOverride(next(LocalDateTime.now(), minutes)
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                        .build());
    }

    static LocalDateTime next(LocalDateTime now, int minutes) {
        LocalDateTime today = now.toLocalDate().atTime(minutes / 60, minutes % 60);
        return today.isAfter(now) ? today : today.plusDays(1);
    }

    @NonNull
    @Override
    public Result doWork() {
        int minutes = preferences.getReminderMinutes();
        if (minutes < 0) return Result.success();
        // Máy ngủ sâu có thể chạy bù vào sáng hôm sau; lúc đó nhắc "hôm nay chưa ghi" là sai.
        boolean late = LocalTime.now().isBefore(LocalTime.of(minutes / 60, minutes % 60));
        if (!late && !preferences.hasEntryToday()) {
            Notifications.show(getApplicationContext(), 2, "reminder", "Nhắc ghi chép", R.drawable.ic_edit,
                    "Hôm nay bạn chưa ghi khoản thu chi nào. Dành một phút ghi lại nhé.");
        }
        schedule(getApplicationContext(), minutes, ExistingPeriodicWorkPolicy.UPDATE);
        return Result.success();
    }
}
