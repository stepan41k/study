package com.example.gymtracker;

import android.app.Application;

import com.example.gymtracker.cleanup.CleanupScheduler;
import com.example.gymtracker.notifications.NotificationHelper;

public class GymApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.ensureChannel(this);
        CleanupScheduler.schedule(this);
    }
}
