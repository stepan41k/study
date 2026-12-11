package com.example.plantcatalog.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.plantcatalog.model.Plant;

import java.util.ArrayList;
import java.util.List;

public class PlantDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "plant_catalog.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_PLANTS = "plants";
    private static final String COL_ID = "_id";
    private static final String COL_NAME = "name";
    private static final String COL_SPECIES = "species";
    private static final String COL_LIGHT = "light";
    private static final String COL_WATERING_DAYS = "watering_days";
    private static final String COL_WATERING_NOTES = "watering_notes";
    private static final String COL_TEMPERATURE = "temperature";
    private static final String COL_NOTES = "notes";
    private static final String COL_IMAGE_PATH = "image_path";
    private static final String COL_CALENDAR_EVENT_ID = "calendar_event_id";
    private static final String COL_CREATED_AT = "created_at";

    private static volatile PlantDatabaseHelper instance;

    public static PlantDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (PlantDatabaseHelper.class) {
                if (instance == null) {
                    instance = new PlantDatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private PlantDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createSql = "CREATE TABLE " + TABLE_PLANTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_SPECIES + " TEXT, "
                + COL_LIGHT + " TEXT, "
                + COL_WATERING_DAYS + " INTEGER NOT NULL DEFAULT 3, "
                + COL_WATERING_NOTES + " TEXT, "
                + COL_TEMPERATURE + " TEXT, "
                + COL_NOTES + " TEXT, "
                + COL_IMAGE_PATH + " TEXT, "
                + COL_CALENDAR_EVENT_ID + " INTEGER NOT NULL DEFAULT -1, "
                + COL_CREATED_AT + " INTEGER NOT NULL"
                + ")";
        db.execSQL(createSql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLANTS);
        onCreate(db);
    }

    public long insertPlant(Plant plant) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toContentValues(plant);
        long id = db.insert(TABLE_PLANTS, null, values);
        plant.setId(id);
        return id;
    }

    public long restorePlant(Plant plant) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toContentValues(plant);
        if (plant.getId() > 0) {
            values.put(COL_ID, plant.getId());
        }
        long id = db.insertWithOnConflict(TABLE_PLANTS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        plant.setId(id);
        return id;
    }

    public int updatePlant(Plant plant) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toContentValues(plant);
        return db.update(TABLE_PLANTS, values, COL_ID + " = ?",
                new String[]{String.valueOf(plant.getId())});
    }

    public int updateCalendarEventId(long plantId, long eventId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CALENDAR_EVENT_ID, eventId);
        return db.update(TABLE_PLANTS, values, COL_ID + " = ?",
                new String[]{String.valueOf(plantId)});
    }

    public int deletePlantById(long plantId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_PLANTS, COL_ID + " = ?",
                new String[]{String.valueOf(plantId)});
    }

    public Plant getPlantById(long plantId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_PLANTS, null, COL_ID + " = ?",
                new String[]{String.valueOf(plantId)}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return fromCursor(cursor);
            }
        }
        return null;
    }

    public List<Plant> getAllPlants() {
        List<Plant> result = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_PLANTS, null, null, null,
                null, null, COL_CREATED_AT + " DESC")) {
            while (cursor.moveToNext()) {
                result.add(fromCursor(cursor));
            }
        }
        return result;
    }

    private ContentValues toContentValues(Plant plant) {
        ContentValues values = new ContentValues();
        values.put(COL_NAME, plant.getName());
        values.put(COL_SPECIES, plant.getSpecies());
        values.put(COL_LIGHT, plant.getLight());
        values.put(COL_WATERING_DAYS, plant.getWateringDays());
        values.put(COL_WATERING_NOTES, plant.getWateringNotes());
        values.put(COL_TEMPERATURE, plant.getTemperature());
        values.put(COL_NOTES, plant.getNotes());
        values.put(COL_IMAGE_PATH, plant.getImagePath());
        values.put(COL_CALENDAR_EVENT_ID, plant.getCalendarEventId());
        values.put(COL_CREATED_AT, plant.getCreatedAt());
        return values;
    }

    private Plant fromCursor(Cursor c) {
        return new Plant(
                c.getLong(c.getColumnIndexOrThrow(COL_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_NAME)),
                c.getString(c.getColumnIndexOrThrow(COL_SPECIES)),
                c.getString(c.getColumnIndexOrThrow(COL_LIGHT)),
                c.getInt(c.getColumnIndexOrThrow(COL_WATERING_DAYS)),
                c.getString(c.getColumnIndexOrThrow(COL_WATERING_NOTES)),
                c.getString(c.getColumnIndexOrThrow(COL_TEMPERATURE)),
                c.getString(c.getColumnIndexOrThrow(COL_NOTES)),
                c.getString(c.getColumnIndexOrThrow(COL_IMAGE_PATH)),
                c.getLong(c.getColumnIndexOrThrow(COL_CALENDAR_EVENT_ID)),
                c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT))
        );
    }
}
