package com.example.habittrackerrpg;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.PopupMenu;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private BottomNavigationView bottomNavigationView;
    private Button bossTestButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate() pozvan");

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        Log.d(TAG, "Layout postavljen");

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Log.d(TAG, "Inicijalizujem view-ove");
        initViews();

        Log.d(TAG, "Postavljam bottom navigation");
        setupBottomNavigation();
        
        Log.d(TAG, "Postavljam boss test dugme");
        setupBossTestButton();

        // Load default fragment
        if (savedInstanceState == null) {
            Log.d(TAG, "Učitavam TaskListFragment");
            loadFragment(new com.example.habittrackerrpg.fragments.TaskListFragment());
        }

        // Process auto-incomplete tasks on app start
        processAutoIncompleteTasks();

        Log.d(TAG, "onCreate() završen");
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
            } else if (item.getItemId() == R.id.nav_profile) {
                PopupMenu popup = new PopupMenu(this, findViewById(R.id.nav_profile));
                popup.getMenu().add(getString(R.string.Profile));
                popup.getMenu().add(getString(R.string.Logout));
                popup.setOnMenuItemClickListener(menuItem -> {
                    if (menuItem.getTitle().equals(getString(R.string.Profile))) {
                        Intent intent = new Intent(MainActivity.this, AuthActivity.class);
                        startActivity(intent);
                        finish();
                    } else if (menuItem.getTitle().equals(getString(R.string.Logout))) {
                        FirebaseAuth.getInstance().signOut();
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
                .commit();
    }
    
    private void setupBossTestButton() {
        bossTestButton.setOnClickListener(v -> {
            Log.d(TAG, "Boss test dugme kliknuto");
            Intent intent = new Intent(this, com.example.habittrackerrpg.activities.BossActivity.class);
            startActivity(intent);
        });
    }
}