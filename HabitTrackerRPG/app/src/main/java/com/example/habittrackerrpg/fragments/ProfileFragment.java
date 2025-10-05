package com.example.habittrackerrpg.fragments;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.AuthActivity;
import com.example.habittrackerrpg.adapters.EquipmentAdapter;
import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.models.Equipment;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.google.zxing.BarcodeFormat;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

import java.lang.reflect.Array;
import java.util.ArrayList;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ProfileFragment extends Fragment {

    private static final String ARG_PARAM1 = "user_id";
    private String userId;
    private Boolean isMyProfile = false;
    private Boolean passwordChangeVisible = false;

    public ProfileFragment() {
        // Required empty public constructor
    }

    public static ProfileFragment newInstance(String userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getString(ARG_PARAM1);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Initialize AuthViewModel and other UI components here

        AuthViewModel authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        User user = null;
        if (userId.equals(authViewModel.getCurrentUser().getValue().getUid())) {
            user = authViewModel.getCurrentUser().getValue();
            isMyProfile = true;
        }
        if (user == null) {
            // Handle the case where user is null (e.g., redirect to login)
            Toast.makeText(getContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }
        int resId = getResources().getIdentifier(user.getAvatar(), "drawable", requireContext().getPackageName());

        Button showPasswordChangeButton = view.findViewById(R.id.show_password_change);
        Button cancelPasswordChangeButton = view.findViewById(R.id.cancel_password_change);
        Button confirmPasswordChangeButton = view.findViewById(R.id.change_password_button);
        LinearLayout privateInfoLayout = view.findViewById(R.id.profile_private_info);
        LinearLayout passwordChangeContainer = view.findViewById(R.id.change_password_section);
        ProgressBar progressBar = view.findViewById(R.id.progressBar);
        View progressBarBackground = view.findViewById(R.id.progress_overlay);

        TextView oldPasswordInput = view.findViewById(R.id.old_password_input);
        TextView newPasswordInput = view.findViewById(R.id.new_password_input);
        TextView confirmNewPasswordInput = view.findViewById(R.id.confirm_new_password_input);
        ImageView statisticsButton = view.findViewById(R.id.statistics_icon);
        ImageView progressButton = view.findViewById(R.id.progress_icon);
        ImageView storeButton = view.findViewById(R.id.store_icon);

        if (isMyProfile) {
            showPasswordChangeButton.setVisibility(View.VISIBLE);
            showPasswordChangeButton.setOnClickListener(v -> {
                if (passwordChangeVisible) {
                    passwordChangeVisible = false;
                    passwordChangeContainer.setVisibility(View.GONE);
                } else {
                    passwordChangeVisible = true;
                    passwordChangeContainer.setVisibility(View.VISIBLE);
                }
            });
        } else {
            privateInfoLayout.setVisibility(View.GONE);
        }

        cancelPasswordChangeButton.setOnClickListener(v -> {
            passwordChangeVisible = false;
            passwordChangeContainer.setVisibility(View.GONE);
        });

        confirmPasswordChangeButton.setOnClickListener(v -> {
            String oldPassword = oldPasswordInput.getText().toString();
            String newPassword = newPasswordInput.getText().toString();
            String confirmNewPassword = confirmNewPasswordInput.getText().toString();
            if (oldPassword.isEmpty() || newPassword.isEmpty() || confirmNewPassword.isEmpty()) {
                Toast.makeText(requireContext(), requireContext().getString(R.string.All_fields_required), Toast.LENGTH_SHORT).show();
                return;
            }
            if (!newPassword.equals(confirmNewPassword)) {
                Toast.makeText(requireContext(), requireContext().getString(R.string.Passwords_do_not_match), Toast.LENGTH_SHORT).show();
                return;
            }
            progressBar.setVisibility(View.VISIBLE);
            progressBarBackground.setVisibility(View.VISIBLE);
            confirmPasswordChangeButton.setEnabled(false);
            authViewModel.updatePassword(oldPassword, newPassword, confirmNewPassword);
        });

        authViewModel.getSuccessPasswordUpdateLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                FirebaseAuth.getInstance().signOut();
                progressBar.setVisibility(View.GONE);
                progressBarBackground.setVisibility(View.GONE);
                confirmPasswordChangeButton.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                authViewModel.clearMessages();
                authViewModel.userLoggedOut();
            }
        });

        authViewModel.getErrorUpdateLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                progressBar.setVisibility(View.GONE);
                progressBarBackground.setVisibility(View.GONE);
                confirmPasswordChangeButton.setEnabled(true);
                authViewModel.clearMessages();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });

        statisticsButton.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new StatisticsFragment())
                    .addToBackStack(null)
                    .commit();
        });

        progressButton.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new ProgressFragment())
                    .addToBackStack(null)
                    .commit();
        });

        storeButton.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new StoreFragment())
                    .addToBackStack(null)
                    .commit();
        });

        ImageView profileImageView = view.findViewById(R.id.profile_avatar);
        profileImageView.setImageResource(resId == 0 ? R.drawable.avatar_1 : resId);

        TextView usernameText = view.findViewById(R.id.profile_username);
        usernameText.setText(user.getUsername());

        TextView titleText = view.findViewById(R.id.profile_title);
        titleText.setText(getString(R.string.title) + user.getTitle());

        TextView levelText = view.findViewById(R.id.profile_level);
        levelText.setText(getString(R.string.level) + ": " + String.valueOf(user.getLevel()));

        TextView xpText = view.findViewById(R.id.profile_xp);
        xpText.setText(getString(R.string.xp) + ": " + String.valueOf(user.getXP()));

        TextView ppText = view.findViewById(R.id.profile_power_points);
        ppText.setText(getString(R.string.PP) + ": " + String.valueOf(user.getPP()));

        TextView coinsText = view.findViewById(R.id.profile_coins);
        coinsText.setText(getString(R.string.coins) + ": " + String.valueOf(user.getCoins()));

        RecyclerView recyclerView = view.findViewById(R.id.profile_equipment_list);
        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );

        authViewModel.fetchUserEquipment(userId, false);

        authViewModel.getUserEquipmentLiveData().observe(getViewLifecycleOwner(), equipmentList -> {
            if (equipmentList != null) {
                EquipmentAdapter adapter = new EquipmentAdapter(equipmentList, true, this::showEquipmentDetails);
                recyclerView.setAdapter(adapter);
            }
        });

        setupQRCode(view, user);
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
        equipment_owned.setText("  Komada: " + equipment.getQuantity());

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

    public void setupQRCode(View view, User user) {
        ImageView qrImageView = view.findViewById(R.id.profile_qr_code);
        String userData = user.getUid();
        if (userData == null) {
            Log.e("ProfileFragment", "User data for QR code is null");
            Toast.makeText(requireContext(), "Unable to generate qr code", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(userData, BarcodeFormat.QR_CODE, 400, 400);
            qrImageView.setImageBitmap(bitmap);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(requireContext(), "Error generating QR code", Toast.LENGTH_SHORT).show();
        }
    }
}