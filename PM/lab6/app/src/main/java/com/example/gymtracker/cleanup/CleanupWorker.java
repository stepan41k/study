package com.example.gymtracker.cleanup;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.gymtracker.data.GymRepository;
import com.example.gymtracker.notifications.NotificationHelper;
import com.example.gymtracker.util.RetentionPolicy;

/**
 * Ежедневный worker: сначала предупреждает о старых записях,
 * затем удаляет их на следующем запуске.
 */
public class CleanupWorker extends Worker {
    public CleanupWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        CleanupSettings settings = CleanupSettings.get(context);
        if (!settings.isAutoEnabled()) {
            return Result.success();
        }
        long now = System.currentTimeMillis();
        long threshold = RetentionPolicy.threshold(now, settings.getRetentionDays());
        GymRepository repository = GymRepository.get(context);
        int stale = repository.countOldRecordsSync(threshold);
        if (stale <= 0) {
            settings.setPendingWarning(false, 0);
            settings.setWarningAt(0);
            return Result.success();
        }
        if (settings.getWarningAt() == 0) {
            settings.setPendingWarning(true, stale);
            settings.setWarningAt(now);
            NotificationHelper.notifyCleanupPending(context, stale, settings.getRetentionDays());
            return Result.success();
        }
        int deleted = repository.cleanupOld(threshold);
        settings.setLastCleanup(now, deleted);
        settings.setPendingWarning(false, 0);
        settings.setWarningAt(0);
        NotificationHelper.notifyCleanupDone(context, deleted, settings.getRetentionDays());
        return Result.success();
    }
}
