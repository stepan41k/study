package com.example.plantcatalog.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.plantcatalog.R;
import com.example.plantcatalog.data.PlantDatabaseHelper;
import com.example.plantcatalog.databinding.ActivityMainBinding;
import com.example.plantcatalog.model.Plant;
import com.example.plantcatalog.util.CalendarHelper;
import com.example.plantcatalog.util.ImageStorageHelper;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "plant_catalog_prefs";
    private static final String KEY_GRID_MODE = "is_grid_mode";

    private ActivityMainBinding binding;
    private PlantAdapter adapter;
    private PlantDatabaseHelper dbHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean isGridMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        dbHelper = PlantDatabaseHelper.getInstance(this);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isGridMode = prefs.getBoolean(KEY_GRID_MODE, false);

        adapter = new PlantAdapter(plant -> {
            Intent intent = new Intent(MainActivity.this, PlantDetailActivity.class);
            intent.putExtra(PlantDetailActivity.EXTRA_PLANT_ID, plant.getId());
            startActivity(intent);
        });

        applyLayoutMode(isGridMode);
        binding.recyclerView.setAdapter(adapter);
        attachSwipeToDelete();

        binding.fabAdd.setOnClickListener(v -> openAddPlant());
        binding.btnEmptyAdd.setOnClickListener(v -> openAddPlant());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPlants();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        updateViewToggleIcon(menu.findItem(R.id.action_toggle_view));
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_toggle_view) {
            isGridMode = !isGridMode;
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_GRID_MODE, isGridMode)
                    .apply();
            applyLayoutMode(isGridMode);
            updateViewToggleIcon(item);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void updateViewToggleIcon(MenuItem item) {
        if (item == null) return;
        item.setIcon(isGridMode ? R.drawable.ic_view_list : R.drawable.ic_view_grid);
        item.setTitle(isGridMode ? R.string.view_mode_list : R.string.view_mode_grid);
    }

    private void applyLayoutMode(boolean gridMode) {
        RecyclerView.LayoutManager lm = gridMode
                ? new GridLayoutManager(this, 2)
                : new LinearLayoutManager(this);
        binding.recyclerView.setLayoutManager(lm);
        adapter.setGridMode(gridMode);
    }

    private void openAddPlant() {
        Intent intent = new Intent(this, AddEditPlantActivity.class);
        startActivity(intent);
    }

    private void loadPlants() {
        executor.execute(() -> {
            List<Plant> plants = dbHelper.getAllPlants();
            mainHandler.post(() -> {
                adapter.submitList(plants);
                boolean empty = plants.isEmpty();
                binding.emptyStateLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void attachSwipeToDelete() {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                Plant deletedPlant = adapter.getCurrentList().get(pos);

                executor.execute(() -> {
                    dbHelper.deletePlantById(deletedPlant.getId());
                    List<Plant> updated = dbHelper.getAllPlants();
                    mainHandler.post(() -> {
                        adapter.submitList(updated);
                        boolean empty = updated.isEmpty();
                        binding.emptyStateLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
                        binding.recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
                        showUndoSnackbar(deletedPlant);
                    });
                });
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(binding.recyclerView);
    }

    private void showUndoSnackbar(Plant deletedPlant) {
        Snackbar snackbar = Snackbar.make(
                binding.getRoot(),
                getString(R.string.plant_deleted_msg, deletedPlant.getName()),
                Snackbar.LENGTH_LONG
        );
        snackbar.setAction(R.string.action_undo, v -> executor.execute(() -> {
            dbHelper.restorePlant(deletedPlant);
            List<Plant> restored = dbHelper.getAllPlants();
            mainHandler.post(() -> {
                adapter.submitList(restored);
                binding.emptyStateLayout.setVisibility(View.GONE);
                binding.recyclerView.setVisibility(View.VISIBLE);
            });
        }));
        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                if (event != DISMISS_EVENT_ACTION) {
                    executor.execute(() -> {
                        ImageStorageHelper.deleteImageFile(deletedPlant.getImagePath());
                        if (deletedPlant.hasCalendarEvent()) {
                            CalendarHelper.deleteEvent(MainActivity.this, deletedPlant.getCalendarEventId());
                        }
                    });
                }
            }
        });
        snackbar.show();
    }
}
