package com.example.moneymate.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;

import androidx.annotation.DrawableRes;
import androidx.core.app.NotificationCompat;

final class Notifications {
    private Notifications() {}

    /** Android tự bỏ qua thông báo nếu người dùng chưa cấp quyền. */
    static void show(Context context, int id, String channel, String channelName, @DrawableRes int icon, String text) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(
                channel, channelName, NotificationManager.IMPORTANCE_DEFAULT));
        // Dùng intent của launcher để quay lại màn hình đang mở thay vì chồng thêm một MainActivity.
        PendingIntent open = PendingIntent.getActivity(context, 0,
                context.getPackageManager().getLaunchIntentForPackage(context.getPackageName()),
                PendingIntent.FLAG_IMMUTABLE);
        manager.notify(id, new NotificationCompat.Builder(context, channel)
                .setSmallIcon(icon)
                .setContentTitle("MoneyMate")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
