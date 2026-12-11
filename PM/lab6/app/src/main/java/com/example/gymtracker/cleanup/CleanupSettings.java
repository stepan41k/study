package com.example.gymtracker.cleanup;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Хранит настройки автоочистки и состояние предупреждения.
 */
public final class CleanupSettings {
    private static final String PREFS = "gym_cleanup";
    private static final String KEY_AUTO = "auto_enabled";
    private static final String KEY_RETENTION = "retention_days";
    private static final String KEY_WARNING_AT = "warning_at_ms";
    private static final String KEY_PENDING = "pending_count";
    private static final String KEY_LAST_CLEANUP_AT = "last_cleanup_at_ms";
    private static final String KEY_LAST_CLEANUP_COUNT = "last_cleanup_count";

    private final SharedPreferences prefs;

    private CleanupSettings(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public static CleanupSettings get(Context context) {
        return new CleanupSettings(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE));
    }

    public boolean isAutoEnabled() {
        return prefs.getBoolean(KEY_AUTO, true);
    }

    public void setAutoEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO, enabled).apply();
    }

    public int getRetentionDays() {
        return prefs.getInt(KEY_RETENTION, 30);
    }

    public void setRetentionDays(int days) {
        prefs.edit().putInt(KEY_RETENTION, days).apply();
    }

    public boolean isPendingWarning() {
        return prefs.getLong(KEY_PENDING, 0) > 0;
    }

    public int getPendingCount() {
        return (int) prefs.getLong(KEY_PENDING, 0);
    }

    public void setPendingWarning(boolean active, int count) {
        prefs.edit().putLong(KEY_PENDING, active ? count : 0).apply();
    }

    public long getWarningAt() {
        return prefs.getLong(KEY_WARNING_AT, 0);
    }

    public void setWarningAt(long at) {
        prefs.edit().putLong(KEY_WARNING_AT, at).apply();
    }

    public long getLastCleanupAt() {
        return prefs.getLong(KEY_LAST_CLEANUP_AT, 0);
    }

    public int getLastCleanupCount() {
        return (int) prefs.getLong(KEY_LAST_CLEANUP_COUNT, 0);
    }

    public void setLastCleanup(long at, int count) {
        prefs.edit().putLong(KEY_LAST_CLEANUP_AT, at).apply();
        prefs.edit().putLong(KEY_LAST_CLEANUP_COUNT, count).apply();
    }
}
