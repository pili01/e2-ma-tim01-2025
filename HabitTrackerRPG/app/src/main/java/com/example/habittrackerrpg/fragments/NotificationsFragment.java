package com.example.habittrackerrpg.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.NotificationsAdapter;
import com.example.habittrackerrpg.dialogs.AllianceInviteDialog;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.repositories.AllianceRepository;
import com.example.habittrackerrpg.repositories.NotificationsRepository;
import com.example.habittrackerrpg.services.AllianceInviteNotificationService;
import com.example.habittrackerrpg.viewmodels.NotificationsViewModel;
import com.google.firebase.auth.FirebaseAuth;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class NotificationsFragment extends Fragment implements AllianceInviteDialog.OnAllianceInviteResponseListener, NotificationsAdapter.OnNotificationClickedListener {

    private NotificationsViewModel notificationsViewModel;
    private NotificationsAdapter notificationsAdapter;
    
    @Inject
    AllianceRepository allianceRepository;
    
    @Inject
    NotificationsRepository notificationsRepository;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        notificationsViewModel = new ViewModelProvider(requireActivity()).get(NotificationsViewModel.class);
        notificationsAdapter = new NotificationsAdapter(notificationsViewModel::markAsRead, this);

        RecyclerView recyclerView = view.findViewById(R.id.notifications_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(notificationsAdapter);

        notificationsViewModel.fetchNotifications();

        notificationsViewModel.getNotificationsLiveData().observe(getViewLifecycleOwner(), notifications -> {
            if (notifications != null) {
                notificationsAdapter.submitList(notifications);
            }
            if (notifications == null || notifications.isEmpty()) {
                TextView no_notifications = view.findViewById(R.id.no_notifications_text);
                no_notifications.setVisibility(View.VISIBLE);
            }
        });

        notificationsViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openUserProfile(String userId) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ProfileFragment.newInstance(userId))
                .addToBackStack(null)
                .commit();
    }
    
    @Override
    public void onNotificationClicked(String notificationId) {
        openUserProfile(notificationId);
    }
    
    @Override
    public void onAllianceInviteClicked(String inviteId, String allianceId, String allianceName, String fromUsername) {
        showAllianceInviteDialog(inviteId, allianceId, allianceName, fromUsername);
    }
    
    private void showAllianceInviteDialog(String inviteId, String allianceId, String allianceName, String fromUsername) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        AllianceInviteDialog dialog = AllianceInviteDialog.newInstance(
            allianceName, fromUsername, inviteId, allianceId, currentUserId);
        dialog.setOnAllianceInviteResponseListener(this);
        dialog.show(getParentFragmentManager(), "AllianceInviteDialog");
    }
    
    @Override
    public void onAcceptInvite(String inviteId, String allianceId, String allianceName, String fromUsername) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        
        allianceRepository.respondToAllianceInvite(inviteId, currentUserId, true, result -> {
            if (result.contains("Uspešno")) {
//                // Send notification to alliance creator
//                allianceRepository.getAllianceCreatorId(allianceId, creatorId -> {
//                    if (creatorId != null) {
//                        notificationsRepository.sendAllianceJoinNotification(creatorId, fromUsername, allianceName);
//                    }
//                });
//                
                // Stop the foreground service if running
                AllianceInviteNotificationService.stopService(requireContext());
                
                Toast.makeText(requireContext(), "Uspešno ste se pridružili savezu!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(requireContext(), result, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    @Override
    public void onDeclineInvite(String inviteId, String allianceId) {
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        
        allianceRepository.respondToAllianceInvite(inviteId, currentUserId, false, result -> {
            // Stop the foreground service if running
            AllianceInviteNotificationService.stopService(requireContext());
            
            Toast.makeText(requireContext(), "Poziv je odbijen", Toast.LENGTH_SHORT).show();
        });
    }
}
