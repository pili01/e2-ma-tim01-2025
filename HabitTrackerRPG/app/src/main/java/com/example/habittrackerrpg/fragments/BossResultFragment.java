package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.habittrackerrpg.R;

public class BossResultFragment extends Fragment {
    
    private static final String ARG_VICTORY = "victory";
    private static final String ARG_COINS = "coins";
    private static final String ARG_HAS_EQUIPMENT = "has_equipment";
    
    private boolean isVictory;
    private int coinsReward;
    private boolean hasEquipmentReward;
    
    private OnBossResultListener listener;
    
    public interface OnBossResultListener {
        void onContinue();
        void onRetry();
    }
    
    public static BossResultFragment newInstance(boolean victory, int coins, boolean hasEquipment) {
        BossResultFragment fragment = new BossResultFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_VICTORY, victory);
        args.putInt(ARG_COINS, coins);
        args.putBoolean(ARG_HAS_EQUIPMENT, hasEquipment);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            isVictory = getArguments().getBoolean(ARG_VICTORY);
            coinsReward = getArguments().getInt(ARG_COINS);
            hasEquipmentReward = getArguments().getBoolean(ARG_HAS_EQUIPMENT);
        }
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_boss_result, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        ImageView resultImageView = view.findViewById(R.id.resultImageView);
        TextView resultTitleText = view.findViewById(R.id.resultTitleText);
        TextView coinsText = view.findViewById(R.id.coinsText);
        TextView equipmentText = view.findViewById(R.id.equipmentText);
        Button continueButton = view.findViewById(R.id.continueButton);
        Button retryButton = view.findViewById(R.id.retryButton);
        
        if (isVictory) {
            resultImageView.setImageResource(R.drawable.ic_launcher_foreground); // Default icon
            resultTitleText.setText("Victory!");
            resultTitleText.setTextColor(getResources().getColor(R.color.success));
            
            coinsText.setText("You earned " + coinsReward + " coins!");
            coinsText.setVisibility(View.VISIBLE);
            
            if (hasEquipmentReward) {
                equipmentText.setText("You found new equipment!");
                equipmentText.setVisibility(View.VISIBLE);
            } else {
                equipmentText.setVisibility(View.GONE);
            }
            
            continueButton.setVisibility(View.VISIBLE);
            retryButton.setVisibility(View.GONE);
            
        } else {
            resultImageView.setImageResource(R.drawable.ic_launcher_foreground); // Default icon
            resultTitleText.setText("Defeat!");
            resultTitleText.setTextColor(getResources().getColor(R.color.error));
            
            coinsText.setVisibility(View.GONE);
            equipmentText.setVisibility(View.GONE);
            
            continueButton.setVisibility(View.VISIBLE);
            retryButton.setVisibility(View.VISIBLE);
        }
        
        continueButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onContinue();
            }
        });
        
        retryButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRetry();
            }
        });
    }
    
    public void setOnBossResultListener(OnBossResultListener listener) {
        this.listener = listener;
    }
}
