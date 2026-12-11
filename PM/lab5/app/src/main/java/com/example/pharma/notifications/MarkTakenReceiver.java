package com.example.pharma.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationManagerCompat;

import com.example.pharma.data.AppDatabase;
import com.example.pharma.data.entity.Intake;
import com.example.pharma.data.entity.IntakeStatus;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Notification action "Принято": the user can confirm a dose without opening
 * the app. The receiver finishes its work asynchronously via goAsync().
 */
public class MarkTakenReceiver extends BroadcastReceiver {
    public static final String ACTION_MARK_TAKEN = "com.example.pharma.action.MARK_TAKEN";
    public static final String EXTRA_INTAKE_ID = "intake_id";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_MARK_TAKEN.equals(intent.getAction())) {
            return;
        }
        int intakeId = intent.getIntExtra(EXTRA_INTAKE_ID, -1);
        if (intakeId <= 0) {
            return;
        }

        PendingResult pendingResult = goAsync();
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                AppDatabase database = AppDatabase.get(appContext);
                Intake intake = database.intakeDao().getByIdSync(intakeId);
                if (intake != null && intake.status == IntakeStatus.PLANNED) {
                    intake.status = IntakeStatus.TAKEN;
                    intake.takenAt = System.currentTimeMillis();
                    database.intakeDao().update(intake);
                }
                ReminderScheduler.cancel(appContext, intakeId);
                NotificationManagerCompat.from(appContext)
                        .cancel(NotificationHelper.notificationId(intakeId));
            } finally {
                pendingResult.finish();
            }
        });
    }
}
