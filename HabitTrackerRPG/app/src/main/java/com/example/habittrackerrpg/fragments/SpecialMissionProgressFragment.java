package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.AllianceMemberAdapter;
import com.example.habittrackerrpg.models.Alliance;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AllianceViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.SpecialMissionViewModel;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SpecialMissionProgressFragment extends Fragment {

    private static final String TAG = "SpecialMissionFragment";

    // ViewModels
    private SpecialMissionViewModel specialMissionViewModel;
    private AllianceViewModel allianceViewModel;
    private AuthViewModel authViewModel;

    // UI Components
    private TextView missionTitleText;
    private TextView missionTimerText;
    private ProgressBar bossHpBar;
    private TextView bossHpText;
    
    // Your Progress
    private TextView shopPurchasesText;
    private TextView bossAttacksText;
    private TextView easyTasksText;
    private TextView hardTasksText;
    private TextView messageDaysText;
    private TextView noUnfinishedText;
    private TextView totalDamageText;
    
    // Alliance Progress
    private RecyclerView membersRecyclerView;
    private AllianceMemberAdapter membersAdapter;
    
    // Mission Control
    private Button startMissionButton;
    private TextView noMissionText;
    
    // State
    private String currentAllianceId;
    private boolean isUserLeader = false;
    private boolean isCreatingMission = false;
    private String lastCompletedMissionIdShown = null;
    private boolean showingCompletedMission = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_special_mission_progress, container, false);
        
        initializeViewModels();
        initializeViews(view);
        setupRecyclerView();
        setupClickListeners();
        loadUserData();
        
        // Initialize UI with default values
        showDefaultProgress();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "Fragment resumed, checking mission status");
        
        // Reset creating flag and check mission status when returning to screen
        isCreatingMission = false;
        
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser != null && currentUser.getAllianceId() != null) {
            // Re-check if user has active mission as leader
            checkIfLeaderHasActiveMission(currentUser.getUid());

            // Check and process mission expiration (–10 HP bonus per member without unfinished tasks)
            String allianceId = currentUser.getAllianceId();
            specialMissionViewModel.checkAndProcessMissionExpirationForAlliance(allianceId);
        }
    }

    private void initializeViewModels() {
        specialMissionViewModel = new ViewModelProvider(requireActivity()).get(SpecialMissionViewModel.class);
        allianceViewModel = new ViewModelProvider(requireActivity()).get(AllianceViewModel.class);
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
    }

    private void initializeViews(View view) {
        missionTitleText = view.findViewById(R.id.missionTitleText);
        missionTimerText = view.findViewById(R.id.missionTimerText);
        bossHpBar = view.findViewById(R.id.bossHpBar);
        bossHpText = view.findViewById(R.id.bossHpText);
        
        shopPurchasesText = view.findViewById(R.id.shopPurchasesText);
        bossAttacksText = view.findViewById(R.id.bossAttacksText);
        easyTasksText = view.findViewById(R.id.easyTasksText);
        hardTasksText = view.findViewById(R.id.hardTasksText);
        messageDaysText = view.findViewById(R.id.messageDaysText);
        noUnfinishedText = view.findViewById(R.id.noUnfinishedText);
        totalDamageText = view.findViewById(R.id.totalDamageText);
        
        membersRecyclerView = view.findViewById(R.id.membersRecyclerView);
        
        // Mission Control
        startMissionButton = view.findViewById(R.id.startMissionButton);
        noMissionText = view.findViewById(R.id.noMissionText);
    }

    private void setupRecyclerView() {
        membersRecyclerView.setLayoutManager(
            new LinearLayoutManager(requireContext())
        );
        
        // Initialize adapter
        membersAdapter = new AllianceMemberAdapter(requireContext());
        membersRecyclerView.setAdapter(membersAdapter);
    }

    private void setupClickListeners() {
        startMissionButton.setOnClickListener(v -> {
            if (currentAllianceId != null && isUserLeader && !isCreatingMission) {
                Log.d(TAG, "Starting mission for alliance: " + currentAllianceId);
                isCreatingMission = true;
                startMissionButton.setEnabled(false);
                startMissionButton.setText("Creating Mission...");
                specialMissionViewModel.createMissionForAlliance(currentAllianceId);
            }
        });
    }

    private void loadUserData() {
        // Get current user and check alliance
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser == null || currentUser.getAllianceId() == null) {
            Log.d(TAG, "User not in alliance");
            showNoAllianceMessage();
            return;
        }

        currentAllianceId = currentUser.getAllianceId();
        Log.d(TAG, "User in alliance: " + currentAllianceId);

        // FIRST: Check if user already has an active mission as leader
        checkIfLeaderHasActiveMission(currentUser.getUid());

        // Load alliance to check if user is leader
        allianceViewModel.fetchAlliance(currentAllianceId);
        setupObservers();
    }

    private void setupObservers() {
        // Observe alliance data
        allianceViewModel.getAllianceLiveData().observe(getViewLifecycleOwner(), alliance -> {
            if (alliance != null) {
                User currentUser = authViewModel.getCurrentUser().getValue();
                if (currentUser != null) {
                    isUserLeader = alliance.getLeaderId().equals(currentUser.getUid());
                    Log.d(TAG, "User is leader: " + isUserLeader);
                    
                    // Load mission for this alliance
                    specialMissionViewModel.loadMissionForAlliance(currentAllianceId);
                }
            }
        });

        // Observe mission data
        specialMissionViewModel.getCurrentMission().observe(getViewLifecycleOwner(), mission -> {
            if (mission != null) {
                Log.d(TAG, "Mission found: " + mission.getMissionId() + ", active: " + mission.isActive() + ", completed: " + mission.isCompleted());
                
                // FIRST: Check if mission is expired and process it
                if (mission.isActive() && !mission.isCompleted()) {
                    long now = System.currentTimeMillis();
                    long endDate = mission.getEndDate();
                    long remainingTime = endDate - now;
                    
                    Log.d(TAG, "Mission time check - Now: " + now + ", EndDate: " + endDate + ", Remaining: " + remainingTime + "ms");
                    Log.d(TAG, "Mission time check - Now: " + new java.util.Date(now) + ", EndDate: " + new java.util.Date(endDate));
                    
                    if (now >= endDate) {
                        Log.d(TAG, "Mission expired, processing...");
                        specialMissionViewModel.checkAndProcessMissionExpirationForAlliance(currentAllianceId);
                        return; // Don't show UI yet, wait for completion
                    } else {
                        Log.d(TAG, "Mission not expired yet, remaining: " + (remainingTime / (1000 * 60 * 60)) + " hours");
                    }
                }
                
                if (!mission.isActive() && mission.isCompleted()) {
                    // Mission just completed – show summary dialog once per mission
                    if (lastCompletedMissionIdShown == null || !lastCompletedMissionIdShown.equals(mission.getMissionId())) {
                        showCompletedMissionDialog(mission);
                        lastCompletedMissionIdShown = mission.getMissionId();
                    }
                    // Show completed mission UI (not reset to zeros)
                    showingCompletedMission = true;
                    showCompletedMissionUI(mission);
                } else {
                    showingCompletedMission = false;
                    showMissionUI(mission);
                    updateUI();
                }
            } else {
                Log.d(TAG, "No active mission found");
                if (!isCreatingMission && !showingCompletedMission) {
                    showNoMissionUI();
                }
            }
        });

        // Observe mission creation result
        specialMissionViewModel.getMissionCreated().observe(getViewLifecycleOwner(), created -> {
            if (created != null) {
                if (created) {
                    Toast.makeText(requireContext(), "Special mission started!", Toast.LENGTH_SHORT).show();
                    // Reload mission data
                    specialMissionViewModel.loadMissionForAlliance(currentAllianceId);
                } else {
                    // Mission creation failed, re-enable button
                    resetStartButton();
                }
            }
        });

        // Observe leader mission status
        specialMissionViewModel.getLeaderHasActiveMission().observe(getViewLifecycleOwner(), hasMission -> {
            if (hasMission != null) {
                Log.d(TAG, "Leader has active mission: " + hasMission);
                if (hasMission) {
                    // Leader has mission, don't show start button
                    startMissionButton.setVisibility(View.GONE);
                    noMissionText.setVisibility(View.VISIBLE);
                    noMissionText.setText("You already have an active mission running!");
                }
            }
        });

        // Observe mission updates
        specialMissionViewModel.getMissionUpdated().observe(getViewLifecycleOwner(), updated -> {
            if (updated != null && updated) {
                Log.d(TAG, "Mission updated, refreshing UI");
                updateUI(); // Update progress when mission is updated
            }
        });

        // Observe errors
        specialMissionViewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                // Re-enable button on error
                resetStartButton();
            }
        });
    }

    private void showMissionUI(com.example.habittrackerrpg.models.SpecialMission mission) {
        // Hide start button and no mission message
        startMissionButton.setVisibility(View.GONE);
        noMissionText.setVisibility(View.GONE);
        
        // Show mission data
        missionTitleText.setText("Special Mission - " + mission.getAllianceName());
        
        // Calculate time remaining
        long timeRemaining = mission.getEndDate() - System.currentTimeMillis();
        long daysRemaining = timeRemaining / (1000 * 60 * 60 * 24);
        missionTimerText.setText("Time Remaining: " + daysRemaining + " days");
        
        // Boss HP
        bossHpBar.setMax(mission.getTotalBossHp());
        bossHpBar.setProgress(mission.getCurrentBossHp());
        bossHpText.setText(mission.getCurrentBossHp() + " / " + mission.getTotalBossHp() + " HP");
        
        // Update progress with real data
        updateUI();
    }

    private void showNoMissionUI() {
        if (isUserLeader && !isCreatingMission) {
            // Show start button for leader only if not creating mission
            startMissionButton.setVisibility(View.VISIBLE);
            noMissionText.setVisibility(View.GONE);
        } else {
            // Show no mission message for members or when creating mission
            startMissionButton.setVisibility(View.GONE);
            noMissionText.setVisibility(View.VISIBLE);
            if (isCreatingMission) {
                noMissionText.setText("Creating mission...");
            } else {
                noMissionText.setText("No active mission for your alliance");
            }
        }

        // Show default UI
        missionTitleText.setText("Special Mission");
        missionTimerText.setText("No active mission");
        bossHpBar.setProgress(0);
        bossHpText.setText("0 / 0 HP");

        // IMPORTANT: Show default progress when no mission
        showDefaultProgress();
    }

    private void showCompletedMissionUI(com.example.habittrackerrpg.models.SpecialMission mission) {
        // Hide start button and no mission message
        startMissionButton.setVisibility(View.GONE);
        noMissionText.setVisibility(View.GONE);

        // Show completed mission data
        missionTitleText.setText("Special Mission - " + mission.getAllianceName() + " (COMPLETED)");
        missionTimerText.setText("Mission completed - " + (mission.isSuccessful() ? "SUCCESS" : "FAILED"));

        // Boss HP (final state)
        bossHpBar.setMax(mission.getTotalBossHp());
        bossHpBar.setProgress(mission.getCurrentBossHp());
        bossHpText.setText(mission.getCurrentBossHp() + " / " + mission.getTotalBossHp() + " HP");

        // Update progress with real data from completed mission
        updateUI();
    }

    private void showNoAllianceMessage() {
        startMissionButton.setVisibility(View.GONE);
        noMissionText.setVisibility(View.VISIBLE);
        noMissionText.setText("You are not in an alliance");

        missionTitleText.setText("Special Mission");
        missionTimerText.setText("Join an alliance first");
        bossHpBar.setProgress(0);
        bossHpText.setText("0 / 0 HP");
        
        // Show default progress when no alliance
        showDefaultProgress();
    }

    private void checkIfLeaderHasActiveMission(String leaderId) {
        Log.d(TAG, "Checking if leader has active mission: " + leaderId);
        specialMissionViewModel.checkLeaderHasActiveMission(leaderId);
    }

    private void resetStartButton() {
        isCreatingMission = false;
        startMissionButton.setEnabled(true);
        startMissionButton.setText("Start Special Mission");
    }

    private void updateUI() {
        // Get current user's progress from mission
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser != null) {
            com.example.habittrackerrpg.models.SpecialMission mission = specialMissionViewModel.getCurrentMission().getValue();
            if (mission != null) {
                com.example.habittrackerrpg.models.MemberProgress userProgress = mission.getMemberProgressById(currentUser.getUid());
                if (userProgress != null) {
                    // Update UI with real progress data
                    shopPurchasesText.setText("Shop Purchases: " + userProgress.getShopPurchases() + "/5");
                    bossAttacksText.setText("Boss Attacks: " + userProgress.getSuccessfulBossAttacks() + "/10");
                    easyTasksText.setText("Easy Tasks: " + userProgress.getEasyTasksCompleted() + "/10");
                    hardTasksText.setText("Hard Tasks: " + userProgress.getHardTasksCompleted() + "/6");
                    // Check if message was sent today
                    boolean messageSentToday = checkIfMessageSentToday(userProgress);
                    if (messageSentToday) {
                        messageDaysText.setText("Message Sent Today: ✓");
                        messageDaysText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                    } else {
                        messageDaysText.setText("Message Sent Today: ✗");
                        messageDaysText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    }
                    
                    if (userProgress.isNoUnfinishedTasksBonus()) {
                        noUnfinishedText.setText("No Unfinished Tasks: ✓");
                        noUnfinishedText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                    } else {
                        noUnfinishedText.setText("No Unfinished Tasks: ✗");
                        noUnfinishedText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    }
                    
                    totalDamageText.setText("Total Damage: " + userProgress.getTotalDamageDealt() + " HP");
                } else {
                    // No progress found - show zeros
                    showDefaultProgress();
                }
                
                // Update alliance members progress (exclude current user)
                if (membersAdapter != null) {
                    java.util.List<com.example.habittrackerrpg.models.MemberProgress> otherMembers = new java.util.ArrayList<>();
                    for (com.example.habittrackerrpg.models.MemberProgress member : mission.getMemberProgress().values()) {
                        if (!member.getUserId().equals(currentUser.getUid())) {
                            otherMembers.add(member);
                        }
                    }
                    membersAdapter.updateMembers(otherMembers);
                }
            } else {
                // No mission - show default
                showDefaultProgress();
                if (membersAdapter != null) {
                    membersAdapter.updateMembers(new java.util.ArrayList<>());
                }
            }
        } else {
            // No user - show default
            showDefaultProgress();
            if (membersAdapter != null) {
                membersAdapter.updateMembers(new java.util.ArrayList<>());
            }
        }
    }

    private boolean checkIfMessageSentToday(com.example.habittrackerrpg.models.MemberProgress userProgress) {
        long currentTime = System.currentTimeMillis();
        long lastMessageTime = userProgress.getLastMessageTimestamp();
        long oneDayInMillis = 24 * 60 * 60 * 1000; // 24 hours in milliseconds
        
        if (lastMessageTime == 0) {
            return false; // No message ever sent
        }
        
        // Check if message was sent within last 24 hours
        return (currentTime - lastMessageTime) < oneDayInMillis;
    }

    private void showDefaultProgress() {
        shopPurchasesText.setText("Shop Purchases: 0/5");
        bossAttacksText.setText("Boss Attacks: 0/10");
        easyTasksText.setText("Easy Tasks: 0/10");
        hardTasksText.setText("Hard Tasks: 0/6");
        messageDaysText.setText("Message Sent Today: ✗");
        messageDaysText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        noUnfinishedText.setText("No Unfinished Tasks: ✗");
        noUnfinishedText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        totalDamageText.setText("Total Damage: 0 HP");
    }

    private void showCompletedMissionDialog(com.example.habittrackerrpg.models.SpecialMission mission) {
        StringBuilder message = new StringBuilder();
        message.append("Uspeh: ").append(mission.getCurrentBossHp() <= 0 ? "DA" : "NE").append("\n");
        message.append("Boss HP: ").append(mission.getCurrentBossHp()).append(" / ").append(mission.getTotalBossHp()).append("\n\n");
        message.append("Napredak članova:\n");

        if (mission.getMemberProgress() != null) {
            for (java.util.Map.Entry<String, com.example.habittrackerrpg.models.MemberProgress> entry : mission.getMemberProgress().entrySet()) {
                String memberId = entry.getKey();
                com.example.habittrackerrpg.models.MemberProgress p = entry.getValue();
                message.append("- ").append(memberId).append("\n")
                        .append("  • Shop kupovine: ").append(p.getShopPurchases()).append("/5\n")
                        .append("  • Udarci na regularnog bossa: ").append(p.getSuccessfulBossAttacks()).append("/10\n")
                        .append("  • Easy zadaci: ").append(p.getEasyTasksCompleted()).append("/10\n")
                        .append("  • Hard zadaci: ").append(p.getHardTasksCompleted()).append("/6\n")
                        .append("  • Dani poruka: ").append(p.getMessageDaysCount()).append("\n")
                        .append("  • Bez nedovršenih zadataka: ").append(p.isNoUnfinishedTasksBonus() ? "DA" : "NE").append("\n")
                        .append("  • Ukupna šteta: ").append(p.getTotalDamageDealt()).append(" HP\n\n");
            }
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Specijalna misija je završena")
                .setMessage(message.toString())
                .setCancelable(false)
                .setPositiveButton("U redu", (d, w) -> d.dismiss())
                .show();
    }
}
