package com.example.gymtracker.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.gymtracker.R;
import com.example.gymtracker.data.entity.MuscleGroup;
import com.example.gymtracker.data.projection.EquipmentWithMaxSet;
import com.example.gymtracker.databinding.ItemEquipmentBinding;
import com.example.gymtracker.util.UiFormat;

import java.util.ArrayList;
import java.util.List;

/** Список тренажёров с аналитикой. */
public class EquipmentAdapter extends RecyclerView.Adapter<EquipmentAdapter.ViewHolder> {
    public interface OnEquipmentClick {
        void onClick(EquipmentWithMaxSet item);
    }

    public interface OnAddSetClick {
        void onAddSet(EquipmentWithMaxSet item);
    }

    private final OnEquipmentClick clickListener;
    private final OnAddSetClick addSetListener;
    private final List<EquipmentWithMaxSet> items = new ArrayList<>();

    public EquipmentAdapter(OnEquipmentClick clickListener, OnAddSetClick addSetListener) {
        this.clickListener = clickListener;
        this.addSetListener = addSetListener;
    }

    public void submitList(List<EquipmentWithMaxSet> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEquipmentBinding binding = ItemEquipmentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), clickListener, addSetListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemEquipmentBinding binding;

        ViewHolder(ItemEquipmentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(EquipmentWithMaxSet item, OnEquipmentClick clickListener, OnAddSetClick addSetListener) {
            binding.itemName.setText(item.name);
            MuscleGroup muscle = MuscleGroup.fromCode(item.muscleGroup);
            binding.itemMuscle.setText(muscle != null ? muscle.title : item.muscleGroup);
            if (item.lastTrainedMs == null) {
                binding.itemLastTrained.setText(R.string.item_no_sets);
            } else {
                binding.itemLastTrained.setText(binding.getRoot().getContext().getString(
                        R.string.item_last_trained, UiFormat.date(item.lastTrainedMs)));
            }
            if (item.maxWeightKg == null) {
                binding.itemPr.setText(R.string.item_no_sets);
            } else {
                binding.itemPr.setText(binding.getRoot().getContext().getString(
                        R.string.item_pr, UiFormat.volume(item.maxWeightKg), item.maxWeightReps));
            }
            binding.itemSets.setText(binding.getRoot().getContext().getString(
                    R.string.item_sets, item.setCount));
            binding.itemRoot.setOnClickListener(v -> clickListener.onClick(item));
            binding.itemAddButton.setOnClickListener(v -> addSetListener.onAddSet(item));
        }
    }
}
