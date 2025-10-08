package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SpecialMissionProgressFragment extends Fragment {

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, 
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_special_mission_progress, container, false);
        
        initializeViews(view);
        setupRecyclerView();
        loadMissionData();
        
        return view;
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
    }

    private void setupRecyclerView() {
        membersRecyclerView.setLayoutManager(
            new LinearLayoutManager(requireContext())
        );
        // Adapter će biti dodat kasnije
    }

    private void loadMissionData() {
        // TODO: Load mission data from Firebase via ViewModel
        // Za sada hardcoded za testiranje
        updateUI();
    }

    private void updateUI() {
        // TODO: Update UI with real data from ViewModel
        missionTitleText.setText("Special Mission");
        missionTimerText.setText("Time Remaining: 13 days");
        
        // Boss HP
        bossHpBar.setMax(300);
        bossHpBar.setProgress(225);
        bossHpText.setText("225 / 300 HP");
        
        // Your Progress
        shopPurchasesText.setText("Shop Purchases: 3/5");
        bossAttacksText.setText("Boss Attacks: 7/10");
        easyTasksText.setText("Easy Tasks: 5/10");
        hardTasksText.setText("Hard Tasks: 2/6");
        messageDaysText.setText("Message Days: 8");
        noUnfinishedText.setText("No Unfinished Tasks: ✓");
        totalDamageText.setText("Total Damage: 45 HP");
    }
}
