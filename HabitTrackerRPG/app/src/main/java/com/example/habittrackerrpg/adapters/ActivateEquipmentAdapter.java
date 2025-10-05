package com.example.habittrackerrpg.adapters;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.models.Equipment;

import java.util.List;

public class ActivateEquipmentAdapter extends RecyclerView.Adapter<ActivateEquipmentAdapter.ViewHolder> {
    private final List<Equipment> equipmentList;
    private final Context context;
    private final OnBuyClickListener buyClickListener;
    private EquipmentAdapter.OnEquipmentClickListener listener;

    public interface OnBuyClickListener {
        void onBuy(Equipment equipment);
    }

    public interface OnEquipmentClickListener {
        void onEquipmentClick(Equipment equipment);
    }

    public ActivateEquipmentAdapter(Context context, List<Equipment> equipmentList, OnBuyClickListener listener, EquipmentAdapter.OnEquipmentClickListener eqListener) {
        this.context = context;
        this.equipmentList = equipmentList;
        this.buyClickListener = listener;
        this.listener = eqListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_store_equipment, parent, false);
        return new ViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Equipment equipment = equipmentList.get(position);
        int resId = context.getResources().getIdentifier(equipment.getImageUrl(), "drawable", context.getPackageName());
        holder.icon.setImageResource(resId);
        holder.quantity.setText("x" + equipment.getQuantity());
        holder.price.setTextSize(10f);
        holder.price.setText("Aktivirano: " + equipment.getActivatedQuantity());
        holder.buyButton.setText("Aktiviraj");

        holder.buyButton.setOnClickListener(v -> {
            if (equipment.getActivatedQuantity() > 0) {
                new AlertDialog.Builder(context)
                        .setTitle("Potvrda reaktivacije")
                        .setMessage("Reaktiviraj:  " + equipment.getEffect())
                        .setPositiveButton("Reaktiviraj", (dialog, which) -> buyClickListener.onBuy(equipment))
                        .setNegativeButton("Otkaži", null)
                        .show();
            } else {
                new AlertDialog.Builder(context)
                        .setTitle("Potvrda aktivacije")
                        .setMessage("Aktiviraj: " + equipment.getEffect())
                        .setPositiveButton("Aktiviraj", (dialog, which) -> buyClickListener.onBuy(equipment))
                        .setNegativeButton("Otkaži", null)
                        .show();
            }
        });

        if (equipment.getActivatedQuantity() > 0) {
            holder.buyButton.setText("Reaktiviraj");
            holder.buyButton.setTextSize(12f);
        }

        if (equipment.getQuantity() < 1 || equipment.getQuantity() <= equipment.getActivatedQuantity()) {
            holder.buyButton.setEnabled(false);
            holder.buyButton.setTextSize(12f);
            holder.buyButton.setText("Kupi u prodavnici");
        } else {
            holder.buyButton.setEnabled(true);
        }

        if (equipment.getType() == EquipmentType.WEAPON && equipment.getQuantity() < 1) {
            holder.buyButton.setEnabled(false);
            holder.buyButton.setTextSize(11f);
            holder.buyButton.setText("Nedostupno");
        }

        if (equipment.getType() == EquipmentType.WEAPON && equipment.getActivatedQuantity() > 0) {
            holder.buyButton.setEnabled(false);
            holder.buyButton.setTextSize(12f);
            holder.price.setText("Oružje je trajno aktivno");
            holder.buyButton.setText("Aktivirano");
        }

        if (equipment.getActivatedQuantity() > 0) {
            holder.itemView.setBackgroundResource(R.drawable.activated_equipment_item_background);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEquipmentClick(equipment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return equipmentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView quantity, price;
        Button buyButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.equipment_icon_store);
            quantity = itemView.findViewById(R.id.equipment_quantity_store);
            price = itemView.findViewById(R.id.equipment_price_store);
            buyButton = itemView.findViewById(R.id.buy_button);
        }
    }
}

