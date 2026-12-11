package com.example.gymtracker.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.gymtracker.R;
import com.example.gymtracker.data.projection.WorkoutSetWithEquipmentName;
import com.example.gymtracker.databinding.ItemHistoryEntryBinding;
import com.example.gymtracker.util.UiFormat;

import java.util.ArrayList;
import java.util.List;

/** История подходов. */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
    public interface OnDeleteClick {
        void onDelete(WorkoutSetWithEquipmentName item);
    }

    private final OnDeleteClick deleteListener;
    private final List<WorkoutSetWithEquipmentName> items = new ArrayList<>();

    public HistoryAdapter(OnDeleteClick deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void submitList(List<WorkoutSetWithEquipmentName> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistoryEntryBinding binding = ItemHistoryEntryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), deleteListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemHistoryEntryBinding binding;

        ViewHolder(ItemHistoryEntryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(WorkoutSetWithEquipmentName item, OnDeleteClick deleteListener) {
            binding.historyDate.setText(UiFormat.dateTime(item.dateMs));
            binding.historySummary.setText(binding.getRoot().getContext().getString(
                    R.string.item_pr, UiFormat.volume(item.weightKg), item.reps));
            binding.historyVolume.setText(UiFormat.volume(item.weightKg * item.reps));
            binding.historyPhoto.setVisibility(item.photoPath == null ? View.GONE : View.VISIBLE);
            if (item.photoPath != null) {
                try {
                    binding.historyPhoto.setImageURI(android.net.Uri.fromFile(new java.io.File(item.photoPath)));
                } catch (Exception ignored) {
                }
            }
            binding.historyPrBadge.setVisibility(item.isPr ? View.VISIBLE : View.GONE);
            binding.historyDeleteButton.setOnClickListener(v -> deleteListener.onDelete(item));
        }
    }
}
