package com.example.habittrackerrpg.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.ActivateEquipmentAdapter;
import com.example.habittrackerrpg.adapters.StoreEquipmentAdapter;
import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.models.Equipment;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class ActivateEquipmentFragment extends Fragment {
    AuthViewModel authViewModel;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_activate_equipment, container, false);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        authViewModel.fetchUserEquipment(Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getUid(), true);

        LinearLayout store = view.findViewById(R.id.store_button_activate);
        store.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentBossContainer, new StoreFragment())
                    .addToBackStack(null)
                    .commit();
        });

        RecyclerView grid = view.findViewById(R.id.activate_equipment_grid);
        grid.setLayoutManager(new GridLayoutManager(requireContext(), 3));


        authViewModel.getUserEquipmentLiveData().observe(getViewLifecycleOwner(), equipmentList -> {
            if (equipmentList != null) {
                equipmentList = prepareEquipmentList(equipmentList);
                ActivateEquipmentAdapter adapter = new ActivateEquipmentAdapter(requireContext(), equipmentList, equipment -> {
                    if (equipment.getQuantity() > equipment.getActivatedQuantity()) {
                        equipment.setActivatedQuantity(equipment.getActivatedQuantity() + 1);
                        authViewModel.updateUserEquipment(equipment);
                    } else {
                        Toast.makeText(requireContext(), "Aktivirali ste svu dostupnu opremu", Toast.LENGTH_SHORT).show();
                    }
                }, this::showEquipmentDetails);
                grid.setAdapter(adapter);
            }
        });

        authViewModel.getUserEquipmentUpdatedLiveData().observe(getViewLifecycleOwner(), updated -> {
            if (updated) {
                authViewModel.fetchUserEquipment(Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getUid(), true);
                Toast.makeText(requireContext(), "Oprema uspješno aktivirana", Toast.LENGTH_SHORT).show();
                authViewModel.resetValues();
            }
        });

        authViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
                authViewModel.clearMessages();
            }
        });

    }

    @SuppressLint("SetTextI18n")
    public void showEquipmentDetails(Equipment equipment) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_equipment_details, null);

        ImageView icon = view.findViewById(R.id.equipment_icon);
        TextView name = view.findViewById(R.id.equipment_name);
        TextView type = view.findViewById(R.id.equipment_type);
        TextView description = view.findViewById(R.id.equipment_effect);
        TextView equipment_owned = view.findViewById(R.id.equipment_owned);
        TextView equipment_duration = view.findViewById(R.id.equipment_duration);

        int resId = getResources().getIdentifier(equipment.getImageUrl(), "drawable", requireContext().getPackageName());
        icon.setImageResource(resId);
        name.setText(equipment.getName());
        type.setText(equipment.getType().getDisplayName());
        description.setText(equipment.getEffect());
        equipment_owned.setText("  Aktivirano: " + equipment.getActivatedQuantity());
        if (equipment.getType() == EquipmentType.WEAPON && equipment.getActivatedQuantity() > 0) {
            equipment_owned.setText("  Aktivirano");
        }

        ArrayList<String> equipmentWithoutDuration = new ArrayList<>();
        equipmentWithoutDuration.add("potion3");
        equipmentWithoutDuration.add("potion4");
        equipmentWithoutDuration.add("bow");
        equipmentWithoutDuration.add("sword");
        if (equipmentWithoutDuration.contains(equipment.getImageUrl())) {
            equipment_duration.setText("  Neograničeno trajanje");
        } else {
            equipment_duration.setText("  Trajanje borbi: " + equipment.getDuration());
        }
        description.setText(equipment.getEffect());

        dialog.setContentView(view);
        dialog.show();

    }

    public List<Equipment> prepareEquipmentList(List<Equipment> equipmentList) {
        for (var equipment : equipmentList) {
            equipment.countPriceBasedOnLevel(Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getLevel());
        }
        return equipmentList;
    }
}