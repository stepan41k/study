package com.example.plantcatalog.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.plantcatalog.R;
import com.example.plantcatalog.data.PlantDatabaseHelper;
import com.example.plantcatalog.databinding.ActivityPlantDetailBinding;
import com.example.plantcatalog.model.Plant;
import com.example.plantcatalog.util.CalendarHelper;
import com.example.plantcatalog.util.ImageStorageHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.text.DateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlantDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PLANT_ID = "extra_plant_id";
    private static final int DEFAULT_REMINDER_MINUTES = 60;

    private ActivityPlantDetailBinding binding;
    private PlantDatabaseHelper dbHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private long plantId = -1L;
    private Plant currentPlant;
    private boolean calendarPermissionDenied = false;

    private final ActivityResultLauncher<String[]> calendarPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean readGranted = Boolean.TRUE.equals(result.get(Manifest.permission.READ_CALENDAR));
                boolean writeGranted = Boolean.TRUE.equals(result.get(Manifest.permission.WRITE_CALENDAR));
                if (readGranted && writeGranted) {
                    calendarPermissionDenied = false;
                    updateCalendarSection();
                    startScheduleWateringFlow();
                } else {
                    calendarPermissionDenied = true;
                    updateCalendarSection();
                    Toast.makeText(this, R.string.calendar_permission_denied_msg, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPlantDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = PlantDatabaseHelper.getInstance(this);
        plantId = getIntent().getLongExtra(EXTRA_PLANT_ID, -1L);
        if (plantId <= 0) {
            finish();
            return;
        }

        binding.ivDetailPhoto.setOnClickListener(v -> {
            if (currentPlant != null && currentPlant.getImagePath() != null
                    && !currentPlant.getImagePath().isEmpty()) {
                Intent intent = new Intent(this, PhotoViewerActivity.class);
                intent.putExtra(PhotoViewerActivity.EXTRA_IMAGE_PATH, currentPlant.getImagePath());
                intent.putExtra(PhotoViewerActivity.EXTRA_TITLE, currentPlant.getName());
                startActivity(intent);
            }
        });

        binding.btnScheduleCalendar.setOnClickListener(v -> onScheduleCalendarClicked());
        binding.btnRemoveCalendar.setOnClickListener(v -> confirmRemoveCalendarEvent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPlant();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_edit) {
            Intent intent = new Intent(this, AddEditPlantActivity.class);
            intent.putExtra(AddEditPlantActivity.EXTRA_PLANT_ID, plantId);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_delete) {
            confirmDeletePlant();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadPlant() {
        executor.execute(() -> {
            Plant plant = dbHelper.getPlantById(plantId);
            mainHandler.post(() -> {
                if (plant == null) {
                    Toast.makeText(this, R.string.plant_not_found, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                currentPlant = plant;
                bindPlant(plant);
            });
        });
    }

    private void bindPlant(Plant plant) {
        setTitle(plant.getName());
        binding.tvDetailName.setText(plant.getName());

        setTextOrDash(binding.tvDetailSpecies, plant.getSpecies());
        setTextOrDash(binding.tvDetailLight, plant.getLight());
        setTextOrDash(binding.tvDetailTemperature, plant.getTemperature());
        setTextOrDash(binding.tvDetailNotes, plant.getNotes());

        String wateringText = "Каждые " + plant.getWateringDays() + " дн.";
        if (plant.getWateringNotes() != null && !plant.getWateringNotes().trim().isEmpty()) {
            wateringText += " (" + plant.getWateringNotes().trim() + ")";
        }
        binding.tvDetailWatering.setText(wateringText);

        String imagePath = plant.getImagePath();
        if (imagePath != null && !imagePath.isEmpty()) {
            Glide.with(this)
                    .load(new File(imagePath))
                    .centerCrop()
                    .placeholder(R.drawable.ic_plant_placeholder)
                    .error(R.drawable.ic_plant_placeholder)
                    .into(binding.ivDetailPhoto);
            String sizeInfo = ImageStorageHelper.formatFileSize(imagePath);
            if (!sizeInfo.isEmpty()) {
                binding.tvPhotoHint.setText(getString(R.string.photo_zoom_hint_with_size, sizeInfo));
            } else {
                binding.tvPhotoHint.setText(R.string.photo_zoom_hint);
            }
            binding.tvPhotoHint.setVisibility(View.VISIBLE);
        } else {
            binding.ivDetailPhoto.setImageResource(R.drawable.ic_plant_placeholder);
            binding.tvPhotoHint.setVisibility(View.GONE);
        }

        updateCalendarSection();
    }

    private void setTextOrDash(android.widget.TextView tv, String value) {
        if (value != null && !value.trim().isEmpty()) {
            tv.setText(value.trim());
        } else {
            tv.setText("—");
        }
    }

    private void updateCalendarSection() {
        if (currentPlant == null) return;
        boolean hasPerm = CalendarHelper.hasCalendarPermissions(this);

        if (!hasPerm && calendarPermissionDenied) {
            binding.tvCalendarStatus.setText(R.string.calendar_permission_denied_banner);
            binding.btnScheduleCalendar.setText(R.string.btn_grant_calendar_permission);
            binding.btnRemoveCalendar.setVisibility(View.GONE);
            return;
        }

        if (currentPlant.hasCalendarEvent()) {
            String rrule = CalendarHelper.buildRRule(currentPlant.getWateringDays());
            binding.tvCalendarStatus.setText(getString(
                    R.string.calendar_status_active,
                    currentPlant.getWateringDays(),
                    DEFAULT_REMINDER_MINUTES,
                    rrule,
                    currentPlant.getCalendarEventId()
            ));
            binding.btnScheduleCalendar.setText(R.string.btn_reschedule_watering);
            binding.btnRemoveCalendar.setVisibility(View.VISIBLE);
        } else {
            binding.tvCalendarStatus.setText(getString(
                    R.string.calendar_status_inactive,
                    currentPlant.getWateringDays()
            ));
            binding.btnScheduleCalendar.setText(R.string.btn_schedule_watering);
            binding.btnRemoveCalendar.setVisibility(View.GONE);
        }
    }

    private void onScheduleCalendarClicked() {
        if (!CalendarHelper.hasCalendarPermissions(this)) {
            calendarPermissionLauncher.launch(new String[]{
                    Manifest.permission.READ_CALENDAR,
                    Manifest.permission.WRITE_CALENDAR
            });
            return;
        }
        startScheduleWateringFlow();
    }

    private void startScheduleWateringFlow() {
        if (currentPlant == null) return;

        // Default start: tomorrow at 09:00
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 9);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            cal.set(Calendar.YEAR, year);
            cal.set(Calendar.MONTH, month);
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(this, (timeView, hourOfDay, minute) -> {
                cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                cal.set(Calendar.MINUTE, minute);
                prepareCalendarPreview(cal.getTimeInMillis());
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();

        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void prepareCalendarPreview(long startMs) {
        executor.execute(() -> {
            List<CalendarHelper.CalendarInfo> calendars = CalendarHelper.getWritableCalendars(this);
            String conflictTitle = CalendarHelper.findConflictingEventTitle(
                    this, startMs, CalendarHelper.DEFAULT_DURATION_MS);

            mainHandler.post(() -> {
                if (calendars.isEmpty()) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.calendar_no_writable_title)
                            .setMessage(R.string.calendar_no_writable_msg)
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                    return;
                }
                showSeriesPreviewDialog(calendars, startMs, conflictTitle);
            });
        });
    }

    private void showSeriesPreviewDialog(List<CalendarHelper.CalendarInfo> calendars,
                                         long startMs, String conflictTitle) {
        if (currentPlant == null) return;

        String formattedStart = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(startMs);
        String rrule = CalendarHelper.buildRRule(currentPlant.getWateringDays());

        StringBuilder msg = new StringBuilder();
        msg.append("Событие: «Полить: ").append(currentPlant.getName()).append("»\n");
        msg.append("Начало: ").append(formattedStart).append("\n");
        msg.append("Повтор: каждые ").append(currentPlant.getWateringDays())
                .append(" дн. (").append(rrule).append(")\n");
        msg.append("Напоминание: за ").append(DEFAULT_REMINDER_MINUTES).append(" мин.\n");
        msg.append("Календарь: ").append(calendars.get(0).toString());

        if (conflictTitle != null) {
            msg.append("\n\n⚠ Внимание: в это время уже запланировано «")
                    .append(conflictTitle).append("».");
        }

        final int[] selectedIndex = {0};
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.calendar_preview_title);

        if (calendars.size() > 1) {
            String[] names = new String[calendars.size()];
            for (int i = 0; i < calendars.size(); i++) {
                names[i] = calendars.get(i).toString();
            }
            // Show preview message + calendar choice
            msg.append("\n\nВыберите календарь:");
            builder.setMessage(msg.toString());
            builder.setPositiveButton(R.string.btn_choose_calendar_and_create, (d, w) ->
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.select_calendar_title)
                            .setSingleChoiceItems(names, 0, (d2, which) -> selectedIndex[0] = which)
                            .setPositiveButton(R.string.btn_create_series, (d2, w2) ->
                                    createCalendarSeries(calendars.get(selectedIndex[0]).id, startMs))
                            .setNegativeButton(android.R.string.cancel, null)
                            .show()
            );
        } else {
            builder.setMessage(msg.toString());
            builder.setPositiveButton(R.string.btn_create_series, (d, w) ->
                    createCalendarSeries(calendars.get(0).id, startMs));
        }

        builder.setNegativeButton(android.R.string.cancel, null).show();
    }

    private void createCalendarSeries(long calendarId, long startMs) {
        if (currentPlant == null) return;
        binding.btnScheduleCalendar.setEnabled(false);

        executor.execute(() -> {
            if (currentPlant.hasCalendarEvent()) {
                CalendarHelper.deleteEvent(this, currentPlant.getCalendarEventId());
            }
            long eventId = CalendarHelper.createWateringSeries(
                    this, calendarId, currentPlant, startMs, DEFAULT_REMINDER_MINUTES);
            if (eventId > 0) {
                dbHelper.updateCalendarEventId(currentPlant.getId(), eventId);
                currentPlant.setCalendarEventId(eventId);
            }
            mainHandler.post(() -> {
                binding.btnScheduleCalendar.setEnabled(true);
                if (eventId > 0) {
                    Toast.makeText(this, R.string.calendar_series_created, Toast.LENGTH_SHORT).show();
                    updateCalendarSection();
                } else {
                    Toast.makeText(this, R.string.calendar_series_error, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void confirmRemoveCalendarEvent() {
        if (currentPlant == null || !currentPlant.hasCalendarEvent()) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.calendar_remove_title)
                .setMessage(R.string.calendar_remove_msg)
                .setPositiveButton(R.string.action_delete, (d, w) -> executor.execute(() -> {
                    CalendarHelper.deleteEvent(this, currentPlant.getCalendarEventId());
                    dbHelper.updateCalendarEventId(currentPlant.getId(), -1L);
                    currentPlant.setCalendarEventId(-1L);
                    mainHandler.post(() -> {
                        Toast.makeText(this, R.string.calendar_event_removed, Toast.LENGTH_SHORT).show();
                        updateCalendarSection();
                    });
                }))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void confirmDeletePlant() {
        if (currentPlant == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_plant_title)
                .setMessage(getString(R.string.delete_plant_msg, currentPlant.getName()))
                .setPositiveButton(R.string.action_delete, (d, w) -> deletePlantAndAssets())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void deletePlantAndAssets() {
        Plant target = currentPlant;
        if (target == null) return;
        executor.execute(() -> {
            dbHelper.deletePlantById(target.getId());
            ImageStorageHelper.deleteImageFile(target.getImagePath());
            if (target.hasCalendarEvent()) {
                CalendarHelper.deleteEvent(this, target.getCalendarEventId());
            }
            mainHandler.post(() -> {
                Toast.makeText(this,
                        getString(R.string.plant_deleted_msg, target.getName()),
                        Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
