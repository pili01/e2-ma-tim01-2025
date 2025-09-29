package com.example.habittrackerrpg.activities;

import android.content.Context;
import android.graphics.drawable.AnimationDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.viewmodels.BossViewModel;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class BossActivity extends AppCompatActivity implements SensorEventListener {
    
    private BossViewModel bossViewModel;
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
    
    // Shake detection
    private static final float SHAKE_THRESHOLD = 25.0f;
    private static final int SHAKE_SLOP_TIME_MS = 1000;
    private long lastShakeTime;
    private boolean isAnimating = false;
    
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
            
            // Load current boss or create one if none exists
            bossViewModel.loadCurrentBoss();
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
        } catch (Exception e) {
            Toast.makeText(this, "Views error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }
    
    private void initializeViewModel() {
        bossViewModel = new ViewModelProvider(this).get(BossViewModel.class);
        
        // Set initial player stats (these should come from user profile)
        bossViewModel.setPlayerPowerPoints(40); // Default PP
        bossViewModel.setTaskSuccessRate(67.0); // Default success rate
    }
    
    private void initializeSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
    }
    
    private void setupObservers() {
        bossViewModel.getCurrentBoss().observe(this, boss -> {
            if (boss != null) {
                updateBossDisplay(boss);
            } else {
                // If no boss exists, create one for level 1
                bossViewModel.createBossForLevel(1);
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
                showCoinsReward(coins);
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
                    Toast.makeText(this, "Miss! No animation.", Toast.LENGTH_SHORT).show();
                    // Attack missed - just reset animation flag
                    isAnimating = false;
                }
            }
        });
        
        bossViewModel.getErrorMessage().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void setupClickListeners() {
        attackButton.setOnClickListener(v -> {
            if (bossViewModel.getRemainingAttacks() > 0) {
                performAttack();
            }
        });
    }
    
    private void updateBossDisplay(Boss boss) {
        // Update HP bar
        int hpPercentage = (int) (boss.getHpPercentage() * 100);
        bossHpBar.setProgress(hpPercentage);
        bossHpText.setText(boss.getCurrentHp() + " / " + boss.getMaxHp() + " HP");
        
        // Update attacks remaining
        attacksRemainingText.setText(bossViewModel.getRemainingAttacks() + " / 5");
        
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
        
        isAnimating = true;
        Toast.makeText(this, "Attack performed!", Toast.LENGTH_SHORT).show();
        
        // Perform attack - animation will be handled by observer
        bossViewModel.attackBoss();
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
    
    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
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
                    
                    // Perform attack on shake - same as button click
                    if (bossViewModel.getRemainingAttacks() > 0 && !isAnimating) {
                        // Use same logic as attack button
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
}
