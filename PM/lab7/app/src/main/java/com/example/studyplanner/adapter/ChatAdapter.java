package com.example.studyplanner.adapter;

import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studyplanner.model.ChatMessageEntity;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.Holder> {
    private List<ChatMessageEntity> items = new ArrayList<>();

    public void setItems(List<ChatMessageEntity> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView tv = new TextView(parent.getContext());
        tv.setPadding(16, 12, 16, 12);
        tv.setTextSize(14f);
        return new Holder(tv);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ChatMessageEntity msg = items.get(position);
        TextView tv = (TextView) holder.itemView;
        if ("assistant".equals(msg.getRole())) {
            tv.setText("🤖 ИИ: " + msg.getContent());
            tv.setTextColor(Color.parseColor("#1B5E20")); // Тёмно-зеленый оттенок
        } else {
            tv.setText("👤 Вы: " + msg.getContent());
            tv.setTextColor(Color.parseColor("#0D47A1")); // Синий оттенок
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        Holder(TextView tv) { super(tv); }
    }
}