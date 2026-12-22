package com.example.moneymate;

import android.app.Application;

import androidx.hilt.work.HiltWorkerFactory;
import androidx.work.Configuration;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.moneymate.data.local.database.AppDatabase;
import com.example.moneymate.data.local.database.DatabaseSeeder;
import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.util.Constants;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.util.ThemeApplier;
import com.example.moneymate.worker.RecurringTransactionWorker;
import com.example.moneymate.worker.ReminderWorker;

import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class MoneyMateApplication extends Application implements Configuration.Provider {

    @Inject
    HiltWorkerFactory workerFactory;

    @Inject
    AppDatabase database;

    @Inject
    UserPreferences preferences;

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeApplier.apply(preferences.getTheme());
        CurrencyFormatter.setCurrency(preferences.getCurrency());
        seedDatabase();
        scheduleRecurringWork();
        ReminderWorker.schedule(this, preferences.getReminderMinutes(), ExistingPeriodicWorkPolicy.KEEP);
    }

    private void seedDatabase() {
        DatabaseSeeder.seedIfEmpty(database.categoryDao(), database.accountDao());
    }

    private void scheduleRecurringWork() {
        PeriodicWorkRequest recurringWork = new PeriodicWorkRequest.Builder(
                RecurringTransactionWorker.class, 1, TimeUnit.DAYS)
                .build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                Constants.WORK_RECURRING,
                ExistingPeriodicWorkPolicy.KEEP,
                recurringWork);
    }

    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setWorkerFactory(workerFactory)
                .build();
    }
}
