package com.example.habittrackerrpg.activities;

import android.content.Context;
import android.graphics.drawable.AnimationDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.services.TaskService;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.BossViewModel;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class BossActivity extends AppCompatActivity implements SensorEventListener {
    
    private BossViewModel bossViewModel;
    private AuthViewModel authViewModel;
    @Inject
    TaskService taskService;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    
    // UI Components
    private ImageView bossImageView;
    private ProgressBar bossHpBar;
    private ProgressBar playerPpBar;
    private Button attackButton;
    private TextView attacksRemainingText;
    private TextView bossHpText;
    private TextView playerPpText;
    private TextView successChanceText;
    
    // Chest Result UI Components
    private LinearLayout chestResultOverlay;
    private ImageView chestImageView;
    private TextView coinsRewardText;
    private TextView shakeInstructionText;
    private Button closeResultButton;
    
    // Shake detection
    private static final float SHAKE_THRESHOLD = 25.0f;
    private static final int SHAKE_SLOP_TIME_MS = 1000;
    private long lastShakeTime;
    private boolean isAnimating = false;
    
    // Chest result state
    private boolean isShowingChestResult = false;
    private boolean isChestOpened = false;
    private int coinsReward = 0;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_boss);
        
        try {
            initializeViews();
            initializeViewModel();
            initializeSensors();
            setupObservers();
            setupClickListeners();
            
            // Boss will be loaded when user data is available
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
    
    private void initializeViews() {
        try {
            bossImageView = findViewById(R.id.bossImageView);
            bossHpBar = findViewById(R.id.bossHpBar);
            playerPpBar = findViewById(R.id.playerPpBar);
            attackButton = findViewById(R.id.attackButton);
            attacksRemainingText = findViewById(R.id.attacksRemainingText);
            bossHpText = findViewById(R.id.bossHpText);
            playerPpText = findViewById(R.id.playerPpText);
            successChanceText = findViewById(R.id.successChanceText);
            
            // Chest result views
            chestResultOverlay = findViewById(R.id.chestResultOverlay);
            chestImageView = findViewById(R.id.chestImageView);
            coinsRewardText = findViewById(R.id.coinsRewardText);
            shakeInstructionText = findViewById(R.id.shakeInstructionText);
            closeResultButton = findViewById(R.id.closeResultButton);
        } catch (Exception e) {
            Toast.makeText(this, "Views error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
    
    private void initializeViewModel() {
        bossViewModel = new ViewModelProvider(this).get(BossViewModel.class);
        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        // TaskService je injectovan kroz Hilt
        
        // Get current user and set initial values
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser != null) {
            bossViewModel.setPlayerPowerPoints(currentUser.getPP());
            bossViewModel.loadCurrentBossForUser(currentUser.getUid(), currentUser.getLevel());
            // Success rate will be calculated in updateTaskSuccessRate()
        } else {
            // Set default PP, success rate will be calculated when user loads
            bossViewModel.setPlayerPowerPoints(40);
            Log.d("BossActivity", "User not available immediately, will calculate success rate when loaded");
        }
    }
    
    private void initializeSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
    }
    
    private void setupObservers() {
        // Observe current user changes and update task success rate
        authViewModel.getCurrentUser().observe(this, user -> {
            if (user != null) {
                Log.d("BossActivity", "User loaded: " + user.getUid() + ", level: " + user.getLevel());
                updateTaskSuccessRate(user);
            } else {
                Log.d("BossActivity", "User not loaded yet");
            }
        });
        
        bossViewModel.getCurrentBoss().observe(this, boss -> {
            if (boss != null) {
                updateBossDisplay(boss);
            } else {
                // Boss will be created when user loads
                Log.d("BossActivity", "No boss loaded yet, waiting for user data");
            }
        });
        
        bossViewModel.getBattleResult().observe(this, result -> {
            if (result != null) {
                if (result) {
                    showVictoryMessage();
                } else {
                    showDefeatMessage();
                }
            }
        });
        
        bossViewModel.getCoinsReward().observe(this, coins -> {
            if (coins != null) {
                showChestResult(coins); // Show chest result instead of simple toast
            }
        });
        
        bossViewModel.getEquipmentReward().observe(this, hasEquipment -> {
            if (hasEquipment != null && hasEquipment) {
                showEquipmentReward();
            }
        });
        
        // Observe attack result
        bossViewModel.getAttackResult().observe(this, attackSuccessful -> {
            if (attackSuccessful != null) {
                if (attackSuccessful) {
                    Toast.makeText(this, "Hit! Playing animation...", Toast.LENGTH_SHORT).show();
                    // Play hit animation only if attack was successful
                    bossImageView.setImageResource(R.drawable.boss_hit_animation);
                    AnimationDrawable hitAnimation = (AnimationDrawable) bossImageView.getDrawable();
                    if (hitAnimation != null) {
                        hitAnimation.start();
                    }
                    
                    // Reset to idle animation after hit animation
                    bossImageView.postDelayed(() -> {
                        bossImageView.setImageResource(R.drawable.boss_idle_animation);
                        AnimationDrawable idleAnimation = (AnimationDrawable) bossImageView.getDrawable();
                        if (idleAnimation != null) {
                            idleAnimation.start();
                        }
                        isAnimating = false; // Allow next attack
                    }, 500);
                } else {
                    Toast.makeText(this, "Miss! Boss dodged!", Toast.LENGTH_SHORT).show();
                    // Play dodge animation for missed attack
                    bossImageView.setImageResource(R.drawable.boss_dodge_animation);
                    AnimationDrawable dodgeAnimation = (AnimationDrawable) bossImageView.getDrawable();
                    if (dodgeAnimation != null) {
                        dodgeAnimation.start();
                    }
                    
                    // Reset to idle animation after dodge animation
                    bossImageView.postDelayed(() -> {
                        bossImageView.setImageResource(R.drawable.boss_idle_animation);
                        AnimationDrawable idleAnimation = (AnimationDrawable) bossImageView.getDrawable();
                        if (idleAnimation != null) {
                            idleAnimation.start();
                        }
                        isAnimating = false; // Allow next attack
                    }, 800); // Dodge animation lasts ~800ms
                }
            }
        });
        
        bossViewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                
                // Ako je error da boss nije dostupan, zatvori aktivnost
                if (error.contains("Boss already defeated") || 
                    error.contains("only available from level 2") ||
                    error.contains("No attempts remaining")) {
                    finish(); // Vrati se u MainActivity
                }
            }
        });
    }
    
    private void setupClickListeners() {
        attackButton.setOnClickListener(v -> {
            Boss currentBoss = bossViewModel.getCurrentBoss().getValue();
            if (currentBoss != null && currentBoss.getRemainingAttempts() > 0) {
                performAttack();
            }
        });
        
        closeResultButton.setOnClickListener(v -> {
            closeChestResult();
        });
    }
    
    private void updateBossDisplay(Boss boss) {
        // Update HP bar
        int hpPercentage = (int) (boss.getHpPercentage() * 100);
        bossHpBar.setProgress(hpPercentage);
        bossHpText.setText(boss.getCurrentHp() + " / " + boss.getMaxHp() + " HP");
        
        // Update attacks remaining
        attacksRemainingText.setText(boss.getRemainingAttempts() + " / 5");
        
        // Update success chance
        double successChance = bossViewModel.getTaskSuccessRate();
        successChanceText.setText("Success Chance: " + String.format("%.1f", successChance) + "%");
        
        // Enable/disable attack button
        attackButton.setEnabled(bossViewModel.getRemainingAttacks() > 0 && boss.isAlive());
        
        // Start idle animation
        bossImageView.setImageResource(R.drawable.boss_idle_animation);
        AnimationDrawable idleAnimation = (AnimationDrawable) bossImageView.getDrawable();
        if (idleAnimation != null) {
            idleAnimation.start();
        }
    }
    
    private void performAttack() {
        if (isAnimating) {
            Toast.makeText(this, "Animation in progress, please wait...", Toast.LENGTH_SHORT).show();
            return; // Prevent multiple attacks during animation
        }
        
        // Get current user ID
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser == null) {
            Toast.makeText(this, "User not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        isAnimating = true;
        Toast.makeText(this, "Attack performed!", Toast.LENGTH_SHORT).show();
        
        // Perform attack - animation will be handled by observer
        bossViewModel.attackBoss(currentUser.getUid());
    }
    
    private void showVictoryMessage() {
        Toast.makeText(this, "Boss Defeated! Victory!", Toast.LENGTH_LONG).show();
        // Victory message only
    }
    
    private void showDefeatMessage() {
        Toast.makeText(this, "Boss Survived! Try Again Next Level!", Toast.LENGTH_LONG).show();
    }
    
    private void showCoinsReward(int coins) {
        Toast.makeText(this, "You earned " + coins + " coins!", Toast.LENGTH_LONG).show();
    }
    
    private void showEquipmentReward() {
        Toast.makeText(this, "You found equipment!", Toast.LENGTH_LONG).show();
    }
    
    private void updateTaskSuccessRate(User currentUser) {
        Log.d("BossActivity", "updateTaskSuccessRate() called with user: " + currentUser.getUid());
        
        if (currentUser != null) {
            String userId = currentUser.getUid();
            int currentLevel = currentUser.getLevel();
            
            Log.d("BossActivity", "User found: " + userId + ", level: " + currentLevel);
            
            // Učitaj boss za usera
            bossViewModel.loadCurrentBossForUser(userId, currentLevel);
            
            // Calculate task success rate for previous level
            // If we're at level 1, use level 1 (no previous level exists)
            int levelForCalculation = currentLevel > 1 ? currentLevel - 1 : currentLevel;
            Log.d("BossActivity", "Calculating success rate for level: " + levelForCalculation);
            
            double successRate = taskService.calculateTaskSuccessRate(userId, levelForCalculation);
            Log.d("BossActivity", "Calculated success rate: " + successRate + "%");
            
            // Update the boss view model with new success rate
            bossViewModel.setTaskSuccessRate(successRate);
            
            // Update display
            if (bossViewModel.getCurrentBoss().getValue() != null) {
                updateBossDisplay(bossViewModel.getCurrentBoss().getValue());
            }
        } else {
            Log.d("BossActivity", "No current user provided!");
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
        
        // Task success rate will be recalculated when user is loaded via observer
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }
    
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            
            float acceleration = (float) Math.sqrt(x * x + y * y + z * z);
            
            if (acceleration > SHAKE_THRESHOLD) {
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastShakeTime > SHAKE_SLOP_TIME_MS) {
                    lastShakeTime = currentTime;
                    
                    if (isShowingChestResult && !isChestOpened) {
                        // Shake to open chest
                        openChest();
                    } else if (bossViewModel.getCurrentBoss().getValue() != null && 
                               bossViewModel.getCurrentBoss().getValue().getRemainingAttempts() > 0 && 
                               !isAnimating) {
                        // Perform attack on shake - same as button click
                        attackButton.performClick();
                    }
                }
            }
        }
    }
    
    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used
    }
    
    // Chest result methods
    private void showChestResult(int coins) {
        isShowingChestResult = true;
        isChestOpened = false;
        coinsReward = coins;
        
        // Show overlay
        chestResultOverlay.setVisibility(View.VISIBLE);
        
        // Reset chest to closed state
        chestImageView.setImageResource(R.drawable.chest_closed);
        shakeInstructionText.setVisibility(View.VISIBLE);
        closeResultButton.setVisibility(View.GONE);
        coinsRewardText.setVisibility(View.GONE);
        
        Log.d("BossActivity", "Showing chest result for " + coins + " coins");
    }
    
    private void openChest() {
        if (!isShowingChestResult || isChestOpened) {
            return;
        }
        
        isChestOpened = true;
        
        // Play chest opening animation
        chestImageView.setImageResource(R.drawable.chest_animation);
        AnimationDrawable chestAnimation = (AnimationDrawable) chestImageView.getDrawable();
        if (chestAnimation != null) {
            chestAnimation.start();
        }
        
        // Hide shake instruction
        shakeInstructionText.setVisibility(View.GONE);
        
        // Show coins reward after animation
        chestImageView.postDelayed(() -> {
            coinsRewardText.setText("You earned " + coinsReward + " coins!");
            coinsRewardText.setVisibility(View.VISIBLE);
            closeResultButton.setVisibility(View.VISIBLE);
            
            // TODO: Add coins to user's total coins
            Log.d("BossActivity", "Chest opened! Reward: " + coinsReward + " coins");
        }, 2500); // Wait for animation to complete
    }
    
    private void closeChestResult() {
        isShowingChestResult = false;
        isChestOpened = false;
        chestResultOverlay.setVisibility(View.GONE);
        
        // Reset to normal boss battle view
        Log.d("BossActivity", "Chest result closed");
    }
}
