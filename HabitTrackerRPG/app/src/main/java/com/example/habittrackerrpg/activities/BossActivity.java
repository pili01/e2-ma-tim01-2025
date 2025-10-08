package com.example.habittrackerrpg.activities;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.AnimationDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.EquipmentAdapter;
import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.fragments.ActivateEquipmentFragment;
import com.example.habittrackerrpg.models.Boss;
import com.example.habittrackerrpg.models.Equipment;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.services.TaskService;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.BossViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collector;
import java.util.stream.Collectors;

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
    private List<Equipment> equipmentList = new ArrayList<>();
    private ImageView chestImageView;
    private TextView coinsRewardText;
    private ImageView equipmentRewardImageView;
    private TextView equipmentRewardText;
    private TextView noEquipmentText;
    private TextView shakeInstructionText;
    private Button closeResultButton;
    private int ppAfterEquipmentBonus = 0; // Player PP after equipment bonuses

    // Shake detection
    private static final float SHAKE_THRESHOLD = 25.0f;
    private static final int SHAKE_SLOP_TIME_MS = 1000;
    private long lastShakeTime;
    private boolean isAnimating = false;

    // Chest result state
    private boolean isShowingChestResult = false;
    private boolean isChestOpened = false;
    private int coinsReward = 0;
    private boolean isVictory = false;
    private Equipment receivedEquipment = null;
    private boolean showingEquipment = false;
    private boolean showingCoins = false;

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
            equipmentRewardImageView = findViewById(R.id.equipmentRewardImageView);
            equipmentRewardText = findViewById(R.id.equipmentRewardText);
            noEquipmentText = findViewById(R.id.noEquipmentText);
            shakeInstructionText = findViewById(R.id.shakeInstructionText);
            closeResultButton = findViewById(R.id.closeResultButton);
        } catch (Exception e) {
            Toast.makeText(this, "Views error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    @SuppressLint("SetTextI18n")
    public void showEquipmentDetails(Equipment equipment) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_equipment_details, null);

        ImageView icon = view.findViewById(R.id.equipment_icon);
        TextView name = view.findViewById(R.id.equipment_name);
        TextView type = view.findViewById(R.id.equipment_type);
        TextView description = view.findViewById(R.id.equipment_effect);
        TextView equipment_owned = view.findViewById(R.id.equipment_owned);
        TextView equipment_duration = view.findViewById(R.id.equipment_duration);

        int resId = getResources().getIdentifier(equipment.getImageUrl(), "drawable", this.getPackageName());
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

    private void initializeViewModel() {
        bossViewModel = new ViewModelProvider(this).get(BossViewModel.class);
        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        // TaskService je injectovan kroz Hilt

        RecyclerView recyclerView = findViewById(R.id.boss_equipment_list);
        recyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        );

        authViewModel.fetchUserEquipment(Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getUid(), false);

        authViewModel.getUserEquipmentLiveData().observe(this, equipmentList -> {
            if (equipmentList != null) {
                equipmentList = equipmentList.stream().filter(e -> e.getActivatedQuantity() > 0).collect(Collectors.toList());
                this.equipmentList = equipmentList;
                calculateRewards(equipmentList);
                EquipmentAdapter adapter = new EquipmentAdapter(equipmentList, false, this::showEquipmentDetails);
                recyclerView.setAdapter(adapter);
            }
        });


        // Get current user and set initial values
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser != null) {
            // Set PP with equipment bonuses instead of base PP
            bossViewModel.setPlayerPowerPoints(ppAfterEquipmentBonus);
            bossViewModel.loadCurrentBossForUser(currentUser.getUid(), currentUser.getLevel());
            // Success rate will be calculated in updateTaskSuccessRate()
        } else {
            // Set default PP, success rate will be calculated when user loads
            bossViewModel.setPlayerPowerPoints(40);
            Log.d("BossActivity", "User not available immediately, will calculate success rate when loaded");
        }
    }

    private void calculateRewards(List<Equipment> equipmentList) {
        Boss currentBoss = bossViewModel.getCurrentBoss().getValue();
        if (currentBoss == null) {
            return;
        }

        ppAfterEquipmentBonus = Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getPP();

        Equipment swordEquipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("sword")).findFirst().orElse(null);
        if (swordEquipment != null && swordEquipment.getActivatedQuantity() > 0) {
            double bonusOfSwordPercentage = 5 + (swordEquipment.getQuantity() - 1) * 0.02 + swordEquipment.getQuantityOfHalfUsed() * 0.01;
            Log.d("BONUS", "Bonus of sword: " + bonusOfSwordPercentage + "%");
            ppAfterEquipmentBonus += (int) (ppAfterEquipmentBonus * (bonusOfSwordPercentage / 100.0));
            Log.d("BONUS", "Bonus after sword used: " + ppAfterEquipmentBonus);
        }

        Equipment shieldEquipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("shield")).findFirst().orElse(null);
        if (shieldEquipment != null && shieldEquipment.getActivatedQuantity() > 0) {
            int attackSuccessRateBonus = 10 * shieldEquipment.getQuantity();
            bossViewModel.setTaskSuccessRate(bossViewModel.getTaskSuccessRate() + attackSuccessRateBonus);
            Log.d("BONUS", "Bonus of shield, user get: " + attackSuccessRateBonus + " additional success rate");
        }

        Equipment potion4Equipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("potion4")).findFirst().orElse(null);
        if (potion4Equipment != null && potion4Equipment.getActivatedQuantity() > 0) {
            int ppBonus = 10 * potion4Equipment.getActivatedQuantity();
            ppAfterEquipmentBonus += (int) (ppAfterEquipmentBonus * (ppBonus / 100.0));
            Log.d("BONUS", "Bonus of potion4, user get: " + ppBonus + "% additional PP");
        }

        Equipment potion3Equipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("potion3")).findFirst().orElse(null);
        if (potion3Equipment != null && potion3Equipment.getActivatedQuantity() > 0) {
            int ppBonus = 5 * potion3Equipment.getActivatedQuantity();
            ppAfterEquipmentBonus += (int) (ppAfterEquipmentBonus * (ppBonus / 100.0));
            Log.d("BONUS", "Bonus of potion3, user get: " + ppBonus + "% additional PP");
        }
        int basePP = ppAfterEquipmentBonus;
        Log.d("BONUS", "Base PP: " + basePP);

        Equipment potion2Equipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("potion2")).findFirst().orElse(null);
        if (potion2Equipment != null && potion2Equipment.getActivatedQuantity() > 0) {
            int ppBonus = 40 * potion2Equipment.getActivatedQuantity();
            ppAfterEquipmentBonus += (int) (basePP * (ppBonus / 100.0));
            Log.d("BONUS", "Bonus of potion2, user get: " + ppBonus + "% additional PP");
        }
        Equipment potion1Equipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("potion1")).findFirst().orElse(null);
        if (potion1Equipment != null && potion1Equipment.getActivatedQuantity() > 0) {
            int ppBonus = 20 * potion1Equipment.getActivatedQuantity();
            ppAfterEquipmentBonus += (int) (basePP * (ppBonus / 100.0));
            Log.d("BONUS", "Bonus of potion1, user get: " + ppBonus + "% additional PP");
        }
        Equipment glovesEquipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("gloves")).findFirst().orElse(null);
        if (glovesEquipment != null && glovesEquipment.getActivatedQuantity() > 0) {
            int ppBonus = 10 * glovesEquipment.getActivatedQuantity();
            ppAfterEquipmentBonus += (int) (basePP * (ppBonus / 100.0));
            Log.d("BONUS", "Bonus of gloves, user get: " + ppBonus + "% additional PP");
        }
        playerPpText.setText("PP : " + ppAfterEquipmentBonus);
        
        // Update BossViewModel with new PP value including equipment bonuses
        bossViewModel.setPlayerPowerPoints(ppAfterEquipmentBonus);
    }

    private void calculateRewardsForSaving(List<Equipment> equipmentList) {
        Boss currentBoss = bossViewModel.getCurrentBoss().getValue();
        if (currentBoss == null) {
            return;
        }

        Equipment bowEquipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("bow")).findFirst().orElse(null);
        if (bowEquipment != null && bowEquipment.getActivatedQuantity() > 0) {
            double bonusOfBowPercentage = 5 + (bowEquipment.getQuantity() - 1) * 0.02 + bowEquipment.getQuantityOfHalfUsed() * 0.01;
            Log.d("BONUS", "Bonus of bow: " + bonusOfBowPercentage + "%");
            int coinsReward = currentBoss.getCoinsReward();
            currentBoss.setCoinsReward((int) (coinsReward + coinsReward * (bonusOfBowPercentage / 100.0)));
            Log.d("BONUS", "Bonus coins after bow used: " + currentBoss.getCoinsReward());
        }

        Equipment bootsEquipment = equipmentList.stream().filter(e -> e.getImageUrl().equals("boots")).findFirst().orElse(null);
        if (bootsEquipment != null && bootsEquipment.getActivatedQuantity() > 0) {
            int additionalAttacks = 0;
            for (int i = 0; i < bootsEquipment.getActivatedQuantity(); i++) {
                double chance = Math.random() * 100;
                if (chance < 40) {
                    additionalAttacks++;
                }
            }
            currentBoss.setRemainingAttempts(bossViewModel.getRemainingAttacks() + additionalAttacks);
            Log.d("BONUS", "Bonus of boots, user get: " + additionalAttacks + " additional attacks");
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
                calculateRewards(equipmentList);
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
                isVictory = result; // Save battle result for equipment chance calculation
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

        authViewModel.getRepositoryMessageLiveData().observe(this, message -> {
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                authViewModel.clearMessages();
            }
        });

        authViewModel.getReceivedEquipmentLiveData().observe(this, equipment -> {
            if (equipment != null) {
                receivedEquipment = equipment; // Save equipment for later display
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
            if (currentBoss != null && !currentBoss.getFightStarted()) {
                calculateRewardsForSaving(equipmentList);
                currentBoss.setFightStarted(true);
                bossViewModel.updateBoss(currentBoss);
                return;
            }
            if (currentBoss != null && currentBoss.getRemainingAttempts() > 0) {
                performAttack();
            }
        });

        ImageView manageEquipmentButton = findViewById(R.id.manageEquipmentButton);
        FrameLayout fragmentBossContainer = findViewById(R.id.fragmentBossContainer);
        manageEquipmentButton.setOnClickListener(v -> {
            fragmentBossContainer.setVisibility(View.VISIBLE);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentBossContainer, new ActivateEquipmentFragment())
                    .addToBackStack(null)
                    .commit();
        });

        closeResultButton.setOnClickListener(v -> {
            if (showingEquipment) {
                // Currently showing equipment, switch to coins
                showCoinsInChest();
            } else if (showingCoins) {
                // Currently showing coins, close chest
                closeChestResult();
            } else {
                // Fallback
                closeChestResult();
            }
        });
    }

    private void updateBossDisplay(Boss boss) {
        // Update HP bar
        int hpPercentage = (int) (boss.getHpPercentage() * 100);
        bossHpBar.setProgress(hpPercentage);
        bossHpText.setText(boss.getCurrentHp() + " / " + boss.getMaxHp() + " HP");

        // Update attacks remaining
        attacksRemainingText.setText(boss.getRemainingAttempts() + " / 5");
        if (boss.getFightStarted()) {
            ImageView manageEquipmentButton = findViewById(R.id.manageEquipmentButton);
            manageEquipmentButton.setVisibility(View.GONE);
            attackButton.setText("Napadni");
        } else {
            Button attackButton = findViewById(R.id.attackButton);
            attackButton.setText("Započni borbu");
        }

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
                            !isAnimating && bossViewModel.getCurrentBoss().getValue().getFightStarted()) {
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

        // Show equipment first if received, otherwise show coins
        chestImageView.postDelayed(() -> {
            if (receivedEquipment != null) {
                // Show equipment first
                showEquipmentInChest(receivedEquipment);
                showingEquipment = true;
                showingCoins = false;
                closeResultButton.setVisibility(View.VISIBLE);
            } else {
                // No equipment, show coins directly
                showCoinsInChest();
            }

            Log.d("BossActivity", "Chest opened! Reward: " + coinsReward + " coins");
        }, 2500); // Wait for animation to complete
        bossViewModel.rewardUser(coinsReward, isVictory);
    }

    private void showCoinsInChest() {
        coinsRewardText.setText("You earned " + coinsReward + " coins!");
        coinsRewardText.setVisibility(View.VISIBLE);
        closeResultButton.setVisibility(View.VISIBLE);
        showingCoins = true;
        showingEquipment = false;
        
        // Hide equipment elements
        if (equipmentRewardImageView != null) equipmentRewardImageView.setVisibility(View.GONE);
        if (equipmentRewardText != null) equipmentRewardText.setVisibility(View.GONE);
        if (noEquipmentText != null) noEquipmentText.setVisibility(View.GONE);
    }

    private void showEquipmentInChest(Equipment equipment) {
        if (equipmentRewardImageView != null && equipmentRewardText != null) {
            String imageName = equipment.getImageUrl();
            int resourceId = getResources().getIdentifier(imageName, "drawable", getPackageName());
            if (resourceId != 0) {
                equipmentRewardImageView.setImageResource(resourceId);
            }
            equipmentRewardText.setText("You found: " + equipment.getName() + "!");
            equipmentRewardImageView.setVisibility(View.VISIBLE);
            equipmentRewardText.setVisibility(View.VISIBLE);
            noEquipmentText.setVisibility(View.GONE);
            
            // Hide coins
            coinsRewardText.setVisibility(View.GONE);
        }
    }

    private void showNoEquipment() {
        if (noEquipmentText != null) {
            noEquipmentText.setVisibility(View.VISIBLE);
            equipmentRewardImageView.setVisibility(View.GONE);
            equipmentRewardText.setVisibility(View.GONE);
        }
    }

    private void closeChestResult() {
        isShowingChestResult = false;
        isChestOpened = false;
        chestResultOverlay.setVisibility(View.GONE);

        // Hide all elements
        if (equipmentRewardImageView != null) equipmentRewardImageView.setVisibility(View.GONE);
        if (equipmentRewardText != null) equipmentRewardText.setVisibility(View.GONE);
        if (noEquipmentText != null) noEquipmentText.setVisibility(View.GONE);
        if (coinsRewardText != null) coinsRewardText.setVisibility(View.GONE);

        // Reset state for next battle
        receivedEquipment = null;
        showingEquipment = false;
        showingCoins = false;

        // Reset to normal boss battle view
        Log.d("BossActivity", "Chest result closed");
    }
}
