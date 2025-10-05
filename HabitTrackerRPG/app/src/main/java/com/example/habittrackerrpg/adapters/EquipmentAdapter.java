package com.example.habittrackerrpg.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.Equipment;

import java.util.List;

public class EquipmentAdapter extends RecyclerView.Adapter<EquipmentAdapter.EquipmentViewHolder> {

    private List<Equipment> equipments;
    private OnEquipmentClickListener listener;
    private Boolean profile;

    public interface OnEquipmentClickListener {
        void onEquipmentClick(Equipment equipment);
    }

    public EquipmentAdapter(List<Equipment> equipments, Boolean profile, OnEquipmentClickListener listener) {
        this.listener = listener;
        this.equipments = equipments;
        this.profile = profile;
    }

    @NonNull
    @Override
    public EquipmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.boss_item_equipment, parent, false);
        if (profile) {
            view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_equipment, parent, false);
        }
        return new EquipmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EquipmentViewHolder holder, int position) {
        Equipment equipment = equipments.get(position);

        holder.icon.setImageResource(
                holder.itemView.getContext().getResources()
                        .getIdentifier(equipment.getImageUrl(), "drawable", holder.itemView.getContext().getPackageName())
        );
        if (profile) {
            holder.quantityTextView.setText(String.valueOf(equipment.getQuantity()));
        } else {
            holder.quantityTextView.setText(String.valueOf(equipment.getActivatedQuantity()));
        }
        if (equipment.getActivatedQuantity() > 0) {
            holder.icon.setBackgroundResource(R.drawable.activated_equipment_item_background);
        }
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEquipmentClick(equipment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return equipments.size();
    }

    public static class EquipmentViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView quantityTextView;

        public EquipmentViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.equipment_icon);
            quantityTextView = itemView.findViewById(R.id.equipment_item_quantity);
        }
    }
}

