package com.example.gymtracker.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.gymtracker.MainActivity;
import com.example.gymtracker.R;

/** Уведомления об автоочистке. */
public final class NotificationHelper {
    private static final String CHANNEL_ID = "gym_cleanup";
    private static final int REQUEST_PENDING = 101;
    private static final int REQUEST_DONE = 102;

    private NotificationHelper() {
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Автоочистка",
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Предупреждения об удалении устаревших записей.");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    private static PendingIntent contentPendingIntent(Context context, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class);
        return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void notifyCleanupPending(Context context, int count, int days) {
        ensureChannel(context);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_warning)
                .setContentTitle("Будет выполнена очистка")
                .setContentText("Устаревших записей: " + count + " (старше " + days + " дн.)")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Устаревших записей: " + count
                                + " (старше " + days + " дн.). "
                                + "Удаление произойдёт при следующем запуске автоочистки."))
                .setContentIntent(contentPendingIntent(context, REQUEST_PENDING))
                .setAutoCancel(true);
        show(context, builder, REQUEST_PENDING);
    }

    public static void notifyCleanupDone(Context context, int count, int days) {
        ensureChannel(context);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_check)
                .setContentTitle("Очистка выполнена")
                .setContentText("Удалено записей: " + count + " (старше " + days + " дн.)")
                .setContentIntent(contentPendingIntent(context, REQUEST_DONE))
                .setAutoCancel(true);
        show(context, builder, REQUEST_DONE);
    }

    private static void show(Context context, NotificationCompat.Builder builder, int requestCode) {
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            NotificationManagerCompat.from(context).notify(requestCode, builder.build());
        }
    }
}
