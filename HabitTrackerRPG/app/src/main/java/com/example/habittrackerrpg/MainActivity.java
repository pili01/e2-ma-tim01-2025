package com.example.habittrackerrpg;

import android.Manifest;
import android.app.ComponentCaller;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.activities.SpecialMissionActivity;
import com.example.habittrackerrpg.fragments.NotificationsFragment;
import com.example.habittrackerrpg.fragments.ProfileFragment;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.messaging.FirebaseMessaging;


import java.util.Objects;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private BottomNavigationView bottomNavigationView;
    private Button bossTestButton;
    private Button specialMissionButton;
    private AuthViewModel authViewModel;
    private TaskViewModel taskViewModel;
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private String pendingOpenFragment = null;

    @Override
    public void onNewIntent(@NonNull Intent intent, @NonNull ComponentCaller caller) {
        super.onNewIntent(intent, caller);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Sačuvaj open_fragment flag ako postoji
        Intent intent = getIntent();
        Log.d(TAG, "onCreate: Intent = " + intent);
        if (intent != null) {
            Log.d(TAG, "onCreate: Intent extras = " + intent.getExtras());
            if (intent.hasExtra("open_fragment")) {
                pendingOpenFragment = intent.getStringExtra("open_fragment");
                Log.d(TAG, "onCreate: Pending open fragment: " + pendingOpenFragment);
            } else {
                Log.d(TAG, "onCreate: No open_fragment extra found");
            }
        } else {
            Log.d(TAG, "onCreate: Intent is null");
        }
        Log.d(TAG, "onCreate() pozvan");

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        Log.d(TAG, "Layout postavljen");
        View progress_overlay = findViewById(R.id.progress_overlay);
        ProgressBar progressBar = findViewById(R.id.progressBar);
        progress_overlay.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Log.d(TAG, "Inicijalizujem view-ove");
        initViews();

        // Zatraži dozvolu za notifikacije
        setupNotificationPermissionLauncher();

        Log.d(TAG, "Postavljam bottom navigation");
        setupBottomNavigation();

        Log.d(TAG, "Postavljam boss test dugme");
        setupBossTestButton();

        Log.d(TAG, "Postavljam special mission dugme");
        setupSpecialMissionButton();

        // Load default fragment
        if (savedInstanceState == null) {
            Log.d(TAG, "Učitavam TaskListFragment");
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new com.example.habittrackerrpg.fragments.TaskListFragment())
                    .commit();
        }

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);

        authViewModel.fetchCurrentUser();

        // Ažuriraj Boss dugme stanje kad se korisnik vrati (možda je pobedio bossa)
        if (authViewModel.getCurrentUser().getValue() != null) {
            updateBossButtonState(authViewModel.getCurrentUser().getValue().getLevel());
        }

        authViewModel.isLoggedIn().observe(this, isLoggedIn -> {
            if (isLoggedIn != null && !isLoggedIn) {
                // Navigate to MainActivity
                Log.d(TAG, "Korisnik nije prijavljen, preusmeravam na AuthActivity");
                startActivity(new android.content.Intent(this, AuthActivity.class));
                finish();
            }
        });

        authViewModel.getUpdateUserLiveData().observe(this, updated -> {
            if (updated != null && updated) {
                authViewModel.fetchCurrentUser();
                Log.d(TAG, "Korisnički podaci su ažurirani.");
            }
        });

        authViewModel.getUserLevelUpdatedLiveData().observe(this, isLevelUp -> {
            if (isLevelUp != null && isLevelUp) {
                //OVDJE POZVATI FUNKCIJU ZA AŽURIRANJE STANJA BOSS DUGMETA
                Log.d(TAG, "Korisnik je povecao level.");
            }
        });

        authViewModel.getCurrentUser().observe(this, user -> {
            progress_overlay.setVisibility(View.GONE);
            progressBar.setVisibility(View.GONE);
            if (user == null) {
                Log.d(TAG, "Korisnik nije prijavljen, preusmeravam na AuthActivity");
                Intent newIntent = new Intent(this, AuthActivity.class);
                // Prenesi pending fragment kroz login proces
                if (pendingOpenFragment != null) {
                    newIntent.putExtra("open_fragment", pendingOpenFragment);
                }
                startActivity(newIntent);
                finish();
            } else {
                Log.d(TAG, "Korisnik je prijavljen: " + user.getEmail());
                Log.d(TAG, "Korisnikovi podaci učitani: " + user.getAvatar() + ", " + user.getLevel() + ", " + user.getCreatedAt());

                // Set current user ID for TaskViewModel
                taskViewModel.setCurrentUserId(user.getUid());
                Log.d(TAG, "Set current user ID: " + user.getUid());

                // Zatraži dozvolu za notifikacije i inicijalizuj FCM token
                requestNotificationPermission();
                authViewModel.initializeFCMToken(user.getUid());

                // Omogući/onemogući Boss dugme na osnovu nivoa
                updateBossButtonState(user.getLevel());

                // Obrađuj pending fragment nakon što se korisnik prijavi
                if (pendingOpenFragment != null) {
                    Log.d(TAG, "Processing pending fragment: " + pendingOpenFragment);
                    handlePendingFragment();
                } else {
                    Log.d(TAG, "No pending fragment to process");
                }
            }
        });

        authViewModel.getErrorLiveData().observe(this, message -> {
            progress_overlay.setVisibility(View.GONE);
            progressBar.setVisibility(View.GONE);
            if (message != null) {
                Log.d(TAG, "Korisnik nije prijavljen, preusmeravam na AuthActivity");
                FirebaseAuth.getInstance().signOut();
                authViewModel.clearMessages();
                if (!message.equals("No authenticated user.")) {
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                }
                Intent newIntent = new Intent(this, AuthActivity.class);
                startActivity(newIntent);
                finish();
            }
        });

        // Process auto-incomplete tasks on app start
        processAutoIncompleteTasks();

        Log.d(TAG, "onCreate() završen");
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume() pozvan");
        
        // Proveri da li ima pending fragment kada se aplikacija vrati u fokus
        if (pendingOpenFragment != null && authViewModel != null && authViewModel.getCurrentUser().getValue() != null) {
            Log.d(TAG, "onResume: Processing pending fragment: " + pendingOpenFragment);
            handlePendingFragment();
        }
        
        // Proveri da li ima pending intent kada se aplikacija vrati u fokus
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("open_fragment")) {
            Log.d(TAG, "onResume: Processing intent with open_fragment: " + intent.getStringExtra("open_fragment"));
            handleIntent(intent);
        }
    }

    private void processAutoIncompleteTasks() {
        Log.d(TAG, "Processing auto-incomplete tasks...");

        // Use TaskViewModel like other fragments
        com.example.habittrackerrpg.viewmodels.TaskViewModel taskViewModel =
                new androidx.lifecycle.ViewModelProvider(this).get(com.example.habittrackerrpg.viewmodels.TaskViewModel.class);

        // Process auto-incomplete tasks
        taskViewModel.processAutoIncompleteTasks().observe(this, count -> {
            if (count != null && count > 0) {
                Log.d(TAG, "Auto-marked " + count + " tasks as incomplete");
            }
        });
    }

    private void initViews() {
        bottomNavigationView = findViewById(R.id.bottomNavigationView);
        bossTestButton = findViewById(R.id.bossTestButton);
        specialMissionButton = findViewById(R.id.specialMissionButton);
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment fragment = null;

            if (item.getItemId() == R.id.nav_tasks) {
                fragment = new com.example.habittrackerrpg.fragments.TaskListFragment();
            } else if (item.getItemId() == R.id.nav_calendar) {
                fragment = new com.example.habittrackerrpg.fragments.CalendarFragment();
            } else if (item.getItemId() == R.id.nav_create) {
                fragment = new com.example.habittrackerrpg.fragments.CreateTaskFragment();
            } else if (item.getItemId() == R.id.nav_categories) {
                fragment = new com.example.habittrackerrpg.fragments.CategoryManagementFragment();
            } else if (item.getItemId() == R.id.nav_notifications) {
                fragment = new com.example.habittrackerrpg.fragments.NotificationsFragment();
            } else if (item.getItemId() == R.id.nav_profile) {
                PopupMenu popup = new PopupMenu(this, findViewById(R.id.nav_profile));
                popup.getMenu().add(getString(R.string.Profile));
                popup.getMenu().add(getString(R.string.Logout));
                popup.setOnMenuItemClickListener(menuItem -> {
                    if (Objects.equals(menuItem.getTitle(), getString(R.string.Profile))) {
                        ProfileFragment fragment1 = ProfileFragment.newInstance(Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getUid());
                        getSupportFragmentManager()
                                .beginTransaction()
                                .replace(R.id.fragmentContainer, fragment1)
                                .addToBackStack(null)
                                .commit();
                    } else if (Objects.equals(menuItem.getTitle(), getString(R.string.Logout))) {
                        FirebaseAuth.getInstance().signOut();
                        authViewModel.userLoggedOut();
                    }
                    return true;
                });
                popup.show();
                return true;
            }

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }

            return false;
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }

    private void setupBossTestButton() {
        bossTestButton.setOnClickListener(v -> {
            Log.d(TAG, "Boss test dugme kliknuto");

            // Dodatna provera pre ulaska u BossActivity
            if (authViewModel.getCurrentUser().getValue() != null) {
                int userLevel = authViewModel.getCurrentUser().getValue().getLevel();
                if (userLevel <= 1) {
                    Toast.makeText(this, "Level up to unlock Boss Battle! (Reach Level 2)", Toast.LENGTH_LONG).show();
                    return;
                }
            }

            Intent intent = new Intent(this, com.example.habittrackerrpg.activities.BossActivity.class);
            startActivity(intent);
        });
    }

    /**
     * Omogućava ili onemogućava Boss dugme na osnovu nivoa korisnika.
     * Boss battle je dostupan samo za level 2+ I ako boss nije pobedjen
     */
    private void updateBossButtonState(int userLevel) {
        if (userLevel <= 1) {
            // Level 1 - Boss je zaključan
            bossTestButton.setEnabled(false);
            bossTestButton.setAlpha(0.5f); // Vizuelno onemogućen
            Log.d(TAG, "Boss button disabled - User must reach level 2");
        } else {
            // Level 2+ - Proveri da li je boss pobedjen
            // Privremeno omogući - biće provereno u onClick
            bossTestButton.setEnabled(true);
            bossTestButton.setAlpha(1.0f); // Vizuelno omogućen
            Log.d(TAG, "Boss button enabled - User level: " + userLevel);
        }
    }

    private void setupSpecialMissionButton() {
        specialMissionButton.setOnClickListener(v -> {
            Log.d(TAG, "Special Mission button clicked");
            Intent intent = new Intent(MainActivity.this, SpecialMissionActivity.class);
            startActivity(intent);
        });
    }

    private void setupNotificationPermissionLauncher() {
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        Log.d(TAG, "Notification permission granted");
                        Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.w(TAG, "Notification permission denied");
                        Toast.makeText(this, "Notification permission denied. You won't receive push notifications.", Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void requestNotificationPermission() {
        // Check if we're on Android 13+ (API level 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Check if permission is already granted
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Notification permission already granted");
                return;
            }

            // Request permission
            Log.d(TAG, "Requesting notification permission");
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            // For Android 12 and below, notification permission is granted by default
            Log.d(TAG, "Android version < 13, notification permission granted by default");
        }
    }

    // Otvara NotificationsFragment kada se klikne na notifikaciju
    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String openFragment = intent.getStringExtra("open_fragment");
        Log.d(TAG, "handleIntent called with open_fragment: " + openFragment);
        
        if (openFragment != null) {
            pendingOpenFragment = openFragment;
            Log.d(TAG, "Saved pending fragment from intent: " + openFragment);
            
            // Ako je korisnik već prijavljen, odmah obrađuj fragment
            if (authViewModel != null && authViewModel.getCurrentUser().getValue() != null) {
                Log.d(TAG, "User already logged in, handling fragment immediately");
                handlePendingFragment();
            }
        }
    }

    private void handlePendingFragment() {
        if (pendingOpenFragment == null) return;
        
        Log.d(TAG, "Handling pending fragment: " + pendingOpenFragment);
        
        if ("notifications".equals(pendingOpenFragment)) {
            Log.d(TAG, "Loading NotificationsFragment");
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new NotificationsFragment())
                    .addToBackStack(null)
                    .commit();
        } else if ("chat".equals(pendingOpenFragment)) {
            Log.d(TAG, "Starting SpecialMissionActivity with chat fragment");
            Intent missionIntent = new Intent(this, SpecialMissionActivity.class);
            missionIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            missionIntent.putExtra("open_fragment", "chat");
            startActivity(missionIntent);
        }
        
        // Očisti pending fragment
        pendingOpenFragment = null;
        
        // Očisti intent extra da se ne ponavlja
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("open_fragment")) {
            intent.removeExtra("open_fragment");
            setIntent(intent);
        }
    }
}