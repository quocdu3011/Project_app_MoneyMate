package com.example.moneymate.presentation.screen.lock;

import android.os.SystemClock;

import com.example.moneymate.data.local.preferences.UserPreferences;
import com.example.moneymate.util.Constants;

import javax.inject.Inject;
import javax.inject.Singleton;

/** Trạng thái khóa trong bộ nhớ: tiến trình mới luôn bắt đầu ở trạng thái khóa. */
@Singleton
public class AppLock {
    private final UserPreferences preferences;
    private boolean unlocked;
    private long leftAt;

    @Inject
    public AppLock(UserPreferences preferences) {
        this.preferences = preferences;
    }

    public boolean isLocked() {
        if (!preferences.isLockActive()) return false;
        if (unlocked && leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > Constants.RELOCK_AFTER_MS) {
            unlocked = false;
        }
        return !unlocked;
    }

    public void unlock() {
        unlocked = true;
        leftAt = 0;
    }

    public void onAppLeft() {
        leftAt = SystemClock.elapsedRealtime();
    }

    public void onAppEntered() {
        leftAt = 0;
    }
}
