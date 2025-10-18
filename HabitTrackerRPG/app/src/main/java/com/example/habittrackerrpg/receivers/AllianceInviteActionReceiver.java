package com.example.habittrackerrpg.receivers;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.example.habittrackerrpg.services.AllianceInviteNotificationService;

import com.example.habittrackerrpg.repositories.AllianceRepository;
import com.example.habittrackerrpg.repositories.NotificationsRepository;
import com.google.firebase.auth.FirebaseAuth;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AllianceInviteActionReceiver extends BroadcastReceiver {
    private static final String TAG = "AllianceInviteAction";
    
    @Inject
    AllianceRepository allianceRepository;
    
    @Inject
    NotificationsRepository notificationsRepository;

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "=== ALLIANCE INVITE ACTION RECEIVED ===");
        Log.d(TAG, "Action: " + intent.getAction());
        
        String action = intent.getAction();
        String inviteId = intent.getStringExtra("inviteId");
        String allianceId = intent.getStringExtra("allianceId");
        String allianceName = intent.getStringExtra("allianceName");
        String fromUsername = intent.getStringExtra("fromUsername");
        
        Log.d(TAG, "Invite ID: " + inviteId);
        Log.d(TAG, "Alliance ID: " + allianceId);
        Log.d(TAG, "Alliance Name: " + allianceName);
        Log.d(TAG, "From Username: " + fromUsername);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Log.e(TAG, "No authenticated user");
            Toast.makeText(context, "Niste prijavljeni", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        
        // Null check for required data
        if (inviteId == null || inviteId.isEmpty()) {
            Log.e(TAG, "Invite ID is null or empty");
            Toast.makeText(context, "Greška: ID poziva nije validan", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if ("ACCEPT_INVITE".equals(action)) {
            handleAcceptInvite(context, currentUserId, inviteId, allianceId, allianceName, fromUsername);
        } else if ("DECLINE_INVITE".equals(action)) {
            handleDeclineInvite(context, currentUserId, inviteId, allianceId);
        }
        
        Log.d(TAG, "=== END ALLIANCE INVITE ACTION ===");
    }

    private void handleAcceptInvite(Context context, String userId, String inviteId, String allianceId, String allianceName, String fromUsername) {
        Log.d(TAG, "Handling accept invite for user: " + userId);
        
        allianceRepository.respondToAllianceInvite(inviteId, userId, true, result -> {
            Log.d(TAG, "Accept invite result: " + result);
            
            if (result.contains("Uspešno")) {
                // Send notification to alliance creator
                notificationsRepository.sendAllianceJoinNotification(getCreatorUserId(allianceId), fromUsername, allianceName);
                
                // Stop the foreground service after successful action
                AllianceInviteNotificationService.stopService(context);
                
                Toast.makeText(context, "Uspešno ste se pridružili savezu!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(context, result, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleDeclineInvite(Context context, String userId, String inviteId, String allianceId) {
        Log.d(TAG, "Handling decline invite for user: " + userId);
        
        allianceRepository.respondToAllianceInvite(inviteId, userId, false, result -> {
            Log.d(TAG, "Decline invite result: " + result);
            
            // Stop the foreground service after successful action
            AllianceInviteNotificationService.stopService(context);
            
            Toast.makeText(context, "Poziv je odbijen", Toast.LENGTH_SHORT).show();
        });
    }
    
    private String getCreatorUserId(String allianceId) {
        // This should ideally be passed as parameter or fetched from the intent
        // For now, we'll need to implement this properly
        return null; // TODO: Implement proper creator ID retrieval
    }
    
}
