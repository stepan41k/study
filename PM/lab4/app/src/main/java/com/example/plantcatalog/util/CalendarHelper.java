package com.example.plantcatalog.util;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import androidx.core.content.ContextCompat;

import com.example.plantcatalog.model.Plant;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

public final class CalendarHelper {

    public static final long DEFAULT_DURATION_MS = 30L * 60L * 1000L;
    public static final String DEFAULT_DURATION_RFC = "PT30M";

    public static class CalendarInfo {
        public final long id;
        public final String displayName;
        public final String accountName;

        public CalendarInfo(long id, String displayName, String accountName) {
            this.id = id;
            this.displayName = displayName;
            this.accountName = accountName;
        }

        @Override
        public String toString() {
            if (accountName != null && !accountName.isEmpty()) {
                return displayName + " (" + accountName + ")";
            }
            return displayName;
        }
    }

    private CalendarHelper() {
    }

    public static boolean hasCalendarPermissions(Context context) {
        boolean read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
        boolean write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
        return read && write;
    }

    public static List<CalendarInfo> getWritableCalendars(Context context) {
        List<CalendarInfo> result = new ArrayList<>();
        if (!hasCalendarPermissions(context)) {
            return result;
        }

        ContentResolver resolver = context.getContentResolver();
        String[] projection = new String[]{
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.IS_PRIMARY
        };
        String selection = CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + " >= ?";
        String[] selectionArgs = new String[]{
                String.valueOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR)
        };
        String sortOrder = CalendarContract.Calendars.IS_PRIMARY + " DESC, "
                + CalendarContract.Calendars._ID + " ASC";

        try (Cursor cursor = resolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
        )) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(0);
                    String name = cursor.getString(1);
                    String account = cursor.getString(2);
                    if (name == null || name.isEmpty()) {
                        name = "Календарь #" + id;
                    }
                    result.add(new CalendarInfo(id, name, account));
                }
            }
        } catch (SecurityException ignored) {
        }
        return result;
    }

    /**
     * Bonus feature: checks CalendarContract.Instances for overlapping events
     * at the planned watering time.
     *
     * @return conflicting event title, or null if free.
     */
    public static String findConflictingEventTitle(Context context, long startMs, long durationMs) {
        if (!hasCalendarPermissions(context)) {
            return null;
        }
        ContentResolver resolver = context.getContentResolver();
        long endMs = startMs + durationMs;
        String[] projection = new String[]{
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.ALL_DAY
        };
        try (Cursor cursor = CalendarContract.Instances.query(
                resolver, projection, startMs, endMs
        )) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    int allDay = cursor.getInt(1);
                    if (allDay == 1) {
                        continue; // Ignore all-day holidays/events when checking time slot
                    }
                    String title = cursor.getString(0);
                    return (title != null && !title.trim().isEmpty()) ? title : "Другое событие";
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static String buildRRule(int intervalDays) {
        int safeInterval = Math.max(1, intervalDays);
        return "FREQ=DAILY;INTERVAL=" + safeInterval;
    }

    public static long createWateringSeries(Context context, long calendarId, Plant plant,
                                            long firstStartMs, int reminderMinutes) {
        if (!hasCalendarPermissions(context)) {
            return -1L;
        }

        ContentResolver resolver = context.getContentResolver();
        ContentValues ev = new ContentValues();
        ev.put(CalendarContract.Events.CALENDAR_ID, calendarId);
        ev.put(CalendarContract.Events.TITLE, "Полить: " + plant.getName());

        StringBuilder desc = new StringBuilder();
        if (plant.getSpecies() != null && !plant.getSpecies().isEmpty()) {
            desc.append("Вид: ").append(plant.getSpecies()).append("\n");
        }
        if (plant.getWateringNotes() != null && !plant.getWateringNotes().isEmpty()) {
            desc.append("Полив: ").append(plant.getWateringNotes()).append("\n");
        }
        if (plant.getLight() != null && !plant.getLight().isEmpty()) {
            desc.append("Свет: ").append(plant.getLight()).append("\n");
        }
        if (plant.getTemperature() != null && !plant.getTemperature().isEmpty()) {
            desc.append("Температура: ").append(plant.getTemperature());
        }
        ev.put(CalendarContract.Events.DESCRIPTION, desc.toString().trim());
        ev.put(CalendarContract.Events.DTSTART, firstStartMs);
        ev.put(CalendarContract.Events.DURATION, DEFAULT_DURATION_RFC);
        ev.put(CalendarContract.Events.RRULE, buildRRule(plant.getWateringDays()));
        ev.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());

        Uri uri = resolver.insert(CalendarContract.Events.CONTENT_URI, ev);
        if (uri == null || uri.getLastPathSegment() == null) {
            return -1L;
        }

        long eventId = Long.parseLong(uri.getLastPathSegment());

        if (reminderMinutes >= 0) {
            ContentValues rem = new ContentValues();
            rem.put(CalendarContract.Reminders.EVENT_ID, eventId);
            rem.put(CalendarContract.Reminders.MINUTES, reminderMinutes);
            rem.put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT);
            resolver.insert(CalendarContract.Reminders.CONTENT_URI, rem);
        }

        return eventId;
    }

    public static boolean deleteEvent(Context context, long eventId) {
        if (eventId <= 0 || !hasCalendarPermissions(context)) {
            return false;
        }
        try {
            Uri deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId);
            int rows = context.getContentResolver().delete(deleteUri, null, null);
            return rows > 0;
        } catch (SecurityException e) {
            return false;
        }
    }
}
