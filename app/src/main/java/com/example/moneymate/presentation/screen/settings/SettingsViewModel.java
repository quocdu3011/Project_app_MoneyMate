package com.example.moneymate.presentation.screen.settings;

import android.content.Context;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.work.ExistingPeriodicWorkPolicy;

import com.example.moneymate.data.export.BackupManager;
import com.example.moneymate.data.local.preferences.UserPreferences;

import com.example.moneymate.presentation.screen.lock.AppLock;
import com.example.moneymate.util.CurrencyFormatter;
import com.example.moneymate.worker.ReminderWorker;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import dagger.hilt.android.qualifiers.ApplicationContext;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class SettingsViewModel extends ViewModel {
    private final Context context;
    private final UserPreferences userPreferences;
    private final AppLock appLock;
    private final BackupManager backupManager;

    private final MutableLiveData<String> currency = new MutableLiveData<>();
    private final MutableLiveData<String> theme = new MutableLiveData<>();
    private final MutableLiveData<Boolean> biometricEnabled = new MutableLiveData<>();
    private final MutableLiveData<Boolean> appLockEnabled = new MutableLiveData<>();
    private final MutableLiveData<Integer> reminder = new MutableLiveData<>();
    private final MutableLiveData<Boolean> pinSaved = new MutableLiveData<>();

    private final MutableLiveData<String> message = new MutableLiveData<>();
    private final MutableLiveData<Boolean> restored = new MutableLiveData<>();
    private final CompositeDisposable disposables = new CompositeDisposable();

    @Inject
    public SettingsViewModel(@ApplicationContext Context context, UserPreferences userPreferences, AppLock appLock,
                             BackupManager backupManager) {
        this.context = context;
        this.userPreferences = userPreferences;
        this.appLock = appLock;
        this.backupManager = backupManager;
        loadSettings();
    }

    private void loadSettings() {
        currency.setValue(userPreferences.getCurrency());
        theme.setValue(userPreferences.getTheme());
        biometricEnabled.setValue(userPreferences.isBiometricEnabled());
        appLockEnabled.setValue(userPreferences.isAppLockEnabled());
        reminder.setValue(userPreferences.getReminderMinutes());
    }

    public void setCurrency(String curr) {
        userPreferences.setCurrency(curr);
        CurrencyFormatter.setCurrency(curr);
        currency.setValue(curr);
    }

    public void setTheme(String t) {
        userPreferences.setTheme(t);
        theme.setValue(t);
    }

    public void setBiometricEnabled(boolean enabled) {
        userPreferences.setBiometricEnabled(enabled);
        biometricEnabled.setValue(enabled);
    }

    public void setAppLockEnabled(boolean enabled) {
        userPreferences.setAppLockEnabled(enabled);
        appLockEnabled.setValue(enabled);
    }

    /** Phút trong ngày, -1 là tắt. */
    public void setReminder(int minutes) {
        userPreferences.setReminderMinutes(minutes);
        ReminderWorker.schedule(context, minutes, ExistingPeriodicWorkPolicy.UPDATE);
        reminder.setValue(minutes);
    }

    public void savePin(String pin) {
        userPreferences.setPin(pin);
        appLock.unlock(); // người vừa đặt PIN không phải nhập lại ngay
        setAppLockEnabled(true);
        pinSaved.setValue(true);
    }

    public String checkPin(String pin) {
        return userPreferences.checkPin(pin);
    }

    public boolean isLockActive() {
        return userPreferences.isLockActive();
    }

    public void onPinSavedHandled() { pinSaved.setValue(false); }

    public void backup(Uri uri) {
        disposables.add(backupManager.backup(uri)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(() -> message.setValue("Đã sao lưu dữ liệu"),
                        t -> message.setValue("Sao lưu thất bại: " + t.getMessage())));
    }

    public void restore(Uri uri) {
        disposables.add(backupManager.restore(uri)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(() -> restored.setValue(true),
                        t -> message.setValue("Khôi phục thất bại: " + t.getMessage())));
    }

    public LiveData<Integer> getReminder() { return reminder; }
    public LiveData<String> getMessage() { return message; }
    public void onMessageShown() { message.setValue(null); }
    public LiveData<Boolean> getRestored() { return restored; }

    @Override
    protected void onCleared() {
        disposables.clear();
        super.onCleared();
    }

    public LiveData<String> getCurrency() { return currency; }
    public LiveData<String> getTheme() { return theme; }
    public LiveData<Boolean> getBiometricEnabled() { return biometricEnabled; }
    public LiveData<Boolean> getAppLockEnabled() { return appLockEnabled; }
    public LiveData<Boolean> getPinSaved() { return pinSaved; }
}
