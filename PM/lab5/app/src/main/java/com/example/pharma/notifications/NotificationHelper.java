package com.example.pharma.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.format.DateFormat;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.pharma.MedicineDetailActivity;
import com.example.pharma.R;
import com.example.pharma.data.relation.IntakeWithMedicine;

import java.util.Date;

public final class NotificationHelper {
    public static final String CHANNEL_ID = "medication_reminders";
    private static final String CHANNEL_NAME = "Напоминания о приёме";
    private static final String CHANNEL_DESCRIPTION =
            "Уведомления о запланированных приёмах лекарств";

    private NotificationHelper() {
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(CHANNEL_DESCRIPTION);
        channel.enableVibration(true);
        manager.createNotificationChannel(channel);
    }

    public static boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static int notificationId(int intakeId) {
        return 100_000 + intakeId;
    }

    public static void showIntakeReminder(Context context, IntakeWithMedicine item) {
        ensureChannel(context);
        if (!canPostNotifications(context)) {
            return;
        }

        String time = DateFormat.getTimeFormat(context)
                .format(new Date(item.intake.scheduledAt));
        String title = "Пора принять: " + item.medicine.name;
        String text = item.intake.dose + " · " + time;

        Intent openIntent = new Intent(context, MedicineDetailActivity.class)
                .putExtra(MedicineDetailActivity.EXTRA_MEDICINE_ID, item.medicine.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                item.medicine.id,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent takenIntent = new Intent(context, MarkTakenReceiver.class)
                .setAction(MarkTakenReceiver.ACTION_MARK_TAKEN)
                .putExtra(MarkTakenReceiver.EXTRA_INTAKE_ID, item.intake.id);
        PendingIntent takenPendingIntent = PendingIntent.getBroadcast(
                context,
                item.intake.id,
                takenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(text + "\nОтметьте приём или откройте карточку препарата."))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(R.drawable.ic_check, "Принято", takenPendingIntent);

        try {
            NotificationManagerCompat.from(context)
                    .notify(notificationId(item.intake.id), builder.build());
        } catch (SecurityException ignored) {
            // The user may revoke the notification permission between checks.
        }
    }

    public static void showTestReminder(Context context, int medicineId, String medicineName) {
        ensureChannel(context);
        if (!canPostNotifications(context)) {
            return;
        }

        Intent openIntent = new Intent(context, MedicineDetailActivity.class)
                .putExtra(MedicineDetailActivity.EXTRA_MEDICINE_ID, medicineId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                medicineId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle("Проверка напоминаний")
                .setContentText("Уведомление для «" + medicineName + "» работает")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Это тестовое уведомление. Нажатие откроет карточку «"
                                + medicineName + "»."))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        try {
            NotificationManagerCompat.from(context)
                    .notify(90_000 + medicineId, builder.build());
        } catch (SecurityException ignored) {
            // Permission may be revoked while the worker is running.
        }
    }
}
