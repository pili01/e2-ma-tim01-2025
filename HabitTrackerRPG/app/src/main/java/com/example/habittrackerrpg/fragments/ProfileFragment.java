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
import com.example.habittrackerrpg.adapters.BadgeAdapter;
import com.example.habittrackerrpg.adapters.EquipmentAdapter;
import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.enums.NotificationType;
import com.example.habittrackerrpg.enums.RequestResponseStatus;
import com.example.habittrackerrpg.models.Equipment;
import com.example.habittrackerrpg.viewmodels.FriendsViewModel;
import com.example.habittrackerrpg.viewmodels.NotificationsViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.google.zxing.BarcodeFormat;

import android.text.Layout;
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
import java.util.Objects;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ProfileFragment extends Fragment {

    private static final String ARG_PARAM1 = "user_id";
    private String userId;
    private String myId;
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
        NotificationsViewModel notificationsViewModel = new ViewModelProvider(requireActivity()).get(NotificationsViewModel.class);

        FriendsViewModel friendsViewModel = new ViewModelProvider(requireActivity()).get(FriendsViewModel.class);

        authViewModel.getUserProfileLiveData().observe(getViewLifecycleOwner(), userProfile -> {
            if (userProfile != null) {
                fillProfileData(view, userProfile);
                authViewModel.clearMessages();
            }
        });

        User user = null;
        myId = Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getUid();
        User loggedInUser = authViewModel.getCurrentUser().getValue();
        if (userId.equals(myId)) {
            user = authViewModel.getCurrentUser().getValue();
            isMyProfile = true;
            
            // Observe current user changes to update profile data automatically
            authViewModel.getCurrentUser().observe(getViewLifecycleOwner(), updatedUser -> {
                if (updatedUser != null) {
                    fillProfileData(view, updatedUser);
                }
            });
        } else {
            authViewModel.fetchUserById(userId);
        }

        setupQRCode(view, userId);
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
        ImageView profileActionButton = view.findViewById(R.id.profile_action_icon);
        ImageView friendsButton = view.findViewById(R.id.friends_icon);
        TextView profileActionLabel = view.findViewById(R.id.profile_action_text);
        ImageView storeButton = view.findViewById(R.id.store_icon);
        LinearLayout statisticsLayout = view.findViewById(R.id.statistics_linear);
        LinearLayout storeLayout = view.findViewById(R.id.store_linear);
        LinearLayout friendsLayout = view.findViewById(R.id.friends_linear);
        LinearLayout sendRequestLayout = view.findViewById(R.id.send_request_linear);
        ImageView sendRequestButton = view.findViewById(R.id.send_request_button);
        LinearLayout acceptRequestLayout = view.findViewById(R.id.accept_request_linear);
        ImageView acceptRequestButton = view.findViewById(R.id.accept_request_button);
        LinearLayout requestSentLayout = view.findViewById(R.id.request_sent_linear);
        LinearLayout friends_already_linear = view.findViewById(R.id.friends_already_linear);
        LinearLayout progressLayout = view.findViewById(R.id.progress_layout);

        fillProfileData(view, user);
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
            statisticsLayout.setVisibility(View.GONE);
            storeLayout.setVisibility(View.GONE);
            friendsLayout.setVisibility(View.GONE);
            privateInfoLayout.setVisibility(View.GONE);
            progressLayout.setVisibility(View.GONE);
            friendsViewModel.checkIfRequestSent(userId);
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

        profileActionButton.setOnClickListener(v -> {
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

        friendsButton.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new FriendsFragment())
                    .addToBackStack(null)
                    .commit();
        });

        // Setup equipment RecyclerView
        RecyclerView equipmentRecyclerView = view.findViewById(R.id.profile_equipment_list);
        equipmentRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );

        // Setup badges RecyclerView
        RecyclerView badgesRecyclerView = view.findViewById(R.id.profile_badges_list);
        badgesRecyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        
        BadgeAdapter badgeAdapter = new BadgeAdapter(requireContext());
        badgesRecyclerView.setAdapter(badgeAdapter);

        authViewModel.fetchUserEquipment(userId, false);

        authViewModel.getUserEquipmentLiveData().observe(getViewLifecycleOwner(), equipmentList -> {
            if (equipmentList != null) {
                EquipmentAdapter adapter = new EquipmentAdapter(equipmentList, true, this::showEquipmentDetails);
                equipmentRecyclerView.setAdapter(adapter);
            }
        });

        // Observe user changes to update badges
        authViewModel.getCurrentUser().observe(getViewLifecycleOwner(), updatedUser -> {
            if (updatedUser != null && isMyProfile) {
                int bronzeBadges = updatedUser.getBronzeBadges();
                int silverBadges = updatedUser.getSilverBadges();
                int goldBadges = updatedUser.getGoldBadges();
                badgeAdapter.updateBadges(bronzeBadges, silverBadges, goldBadges);
            }
        });

        friendsViewModel.getRequestSentToUserLiveData().observe(getViewLifecycleOwner(), status -> {
            if (status != null) {
                if (status == RequestResponseStatus.SENT) {
                    requestSentLayout.setVisibility(View.VISIBLE);
                } else if (status == RequestResponseStatus.RECEIVED) {
                    acceptRequestLayout.setVisibility(View.VISIBLE);
                } else {
                    if (isMyProfile) return;
                    if (loggedInUser.getFriends() == null || loggedInUser.getFriends().isEmpty() || !loggedInUser.getFriends().contains(userId)) {
                        sendRequestLayout.setVisibility(View.VISIBLE);
                    } else {
                        friends_already_linear.setVisibility(View.VISIBLE);
                    }
                }
                friendsViewModel.clearMessages();
            }
        });

        sendRequestButton.setOnClickListener(v -> {
            friendsViewModel.sendFriendRequest(userId);
        });

        friendsViewModel.getRequestSentLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                if (message.equals("Friend request accepted.")) {
                    acceptRequestLayout.setVisibility(View.GONE);
                    friends_already_linear.setVisibility(View.VISIBLE);
                    notificationsViewModel.sendNotification(userId, loggedInUser.getUsername(), "Zahtjev za prijateljstvo prihvaćen", NotificationType.FRIEND_REQUEST);
                } else if (message.equals("Friend request sent.")) {
                    sendRequestLayout.setVisibility(View.GONE);
                    requestSentLayout.setVisibility(View.VISIBLE);
                    notificationsViewModel.sendNotification(userId, loggedInUser.getUsername(), "Novi zahtjev za prijateljstvo", NotificationType.FRIEND_REQUEST);
                }
                friendsViewModel.clearMessages();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });

        acceptRequestButton.setOnClickListener(v -> {
            friendsViewModel.acceptFriendRequest(userId);
        });

    }

    @SuppressLint("SetTextI18n")
    private void fillProfileData(View view, User user) {
        if (user == null) {
            user = new User();
            user.CreateEmptyUser();
        }
        ImageView profileImageView = view.findViewById(R.id.profile_avatar);
        TextView usernameText = view.findViewById(R.id.profile_username);
        TextView titleText = view.findViewById(R.id.profile_title);
        TextView levelText = view.findViewById(R.id.profile_level);
        TextView xpText = view.findViewById(R.id.profile_xp);
        TextView badgesText = view.findViewById(R.id.profile_badges_count);
        TextView ppText = view.findViewById(R.id.profile_power_points);
        TextView coinsText = view.findViewById(R.id.profile_coins);
        int resId = getResources().getIdentifier(user.getAvatar(), "drawable", requireContext().getPackageName());

        profileImageView.setImageResource(resId == 0 ? R.drawable.avatar_1 : resId);
        usernameText.setText(user.getUsername());
        titleText.setText(getString(R.string.title) + user.getTitle());
        levelText.setText(getString(R.string.level) + ": " + String.valueOf(user.getLevel()));
        xpText.setText(getString(R.string.xp) + ": " + String.valueOf(user.getXP()));
        int totalBadges = user.getBronzeBadges() + user.getSilverBadges() + user.getGoldBadges();
        badgesText.setText(getString(R.string.badges) + ": " + String.valueOf(totalBadges));
        ppText.setText(getString(R.string.PP) + ": " + String.valueOf(user.getPP()));
        coinsText.setText(getString(R.string.coins) + ": " + String.valueOf(user.getCoins()));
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

    public void setupQRCode(View view, String userId) {
        ImageView qrImageView = view.findViewById(R.id.profile_qr_code);
        if (userId == null) {
            Log.e("ProfileFragment", "User data for QR code is null");
            Toast.makeText(requireContext(), "Unable to generate qr code", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(userId, BarcodeFormat.QR_CODE, 400, 400);
            qrImageView.setImageBitmap(bitmap);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(requireContext(), "Error generating QR code", Toast.LENGTH_SHORT).show();
        }
    }
}