package com.example.pharma;

import android.app.Application;

import com.example.pharma.notifications.NotificationHelper;

public class PharmaApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // The channel must exist before the first notification is posted.
        NotificationHelper.ensureChannel(this);
    }
}
