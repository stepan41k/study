package com.example.plantcatalog.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.plantcatalog.R;
import com.example.plantcatalog.model.Plant;

import java.io.File;

public class PlantAdapter extends ListAdapter<Plant, PlantAdapter.PlantViewHolder> {

    public interface OnPlantClickListener {
        void onPlantClick(Plant plant);
    }

    private static final int VIEW_TYPE_LIST = 0;
    private static final int VIEW_TYPE_GRID = 1;

    private final OnPlantClickListener listener;
    private boolean isGridMode = false;

    public PlantAdapter(OnPlantClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    public void setGridMode(boolean gridMode) {
        if (this.isGridMode != gridMode) {
            this.isGridMode = gridMode;
            notifyItemRangeChanged(0, getItemCount());
        }
    }

    public boolean isGridMode() {
        return isGridMode;
    }

    @Override
    public int getItemViewType(int position) {
        return isGridMode ? VIEW_TYPE_GRID : VIEW_TYPE_LIST;
    }

    @NonNull
    @Override
    public PlantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutId = (viewType == VIEW_TYPE_GRID)
                ? R.layout.item_plant_grid
                : R.layout.item_plant_list;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false);
        return new PlantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlantViewHolder holder, int position) {
        Plant plant = getItem(position);
        holder.bind(plant, listener);
    }

    static class PlantViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivPhoto;
        private final TextView tvName;
        private final TextView tvSpecies;
        private final TextView tvCareSummary;
        private final TextView tvCalendarBadge;

        PlantViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPlantPhoto);
            tvName = itemView.findViewById(R.id.tvPlantName);
            tvSpecies = itemView.findViewById(R.id.tvPlantSpecies);
            tvCareSummary = itemView.findViewById(R.id.tvCareSummary);
            tvCalendarBadge = itemView.findViewById(R.id.tvCalendarBadge);
        }

        void bind(Plant plant, OnPlantClickListener listener) {
            tvName.setText(plant.getName());

            String species = plant.getSpecies();
            if (species != null && !species.trim().isEmpty()) {
                tvSpecies.setText(species);
                tvSpecies.setVisibility(View.VISIBLE);
            } else {
                tvSpecies.setVisibility(View.GONE);
            }

            String wateringText = "Полив: каждые " + plant.getWateringDays() + " дн.";
            if (plant.getLight() != null && !plant.getLight().trim().isEmpty()) {
                tvCareSummary.setText(wateringText + " · " + plant.getLight());
            } else {
                tvCareSummary.setText(wateringText);
            }

            tvCalendarBadge.setVisibility(plant.hasCalendarEvent() ? View.VISIBLE : View.GONE);

            String imagePath = plant.getImagePath();
            if (imagePath != null && !imagePath.isEmpty()) {
                Glide.with(ivPhoto)
                        .load(new File(imagePath))
                        .override(300, 300)
                        .centerCrop()
                        .placeholder(R.drawable.ic_plant_placeholder)
                        .error(R.drawable.ic_plant_placeholder)
                        .into(ivPhoto);
            } else {
                Glide.with(ivPhoto).clear(ivPhoto);
                ivPhoto.setImageResource(R.drawable.ic_plant_placeholder);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPlantClick(plant);
                }
            });
        }
    }

    private static final DiffUtil.ItemCallback<Plant> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Plant>() {
                @Override
                public boolean areItemsTheSame(@NonNull Plant oldItem, @NonNull Plant newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Plant oldItem, @NonNull Plant newItem) {
                    return oldItem.equals(newItem);
                }
            };
}
