package com.example.habittrackerrpg;

import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private BottomNavigationView bottomNavigationView;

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
        
        // Load default fragment
        if (savedInstanceState == null) {
            Log.d(TAG, "Učitavam TaskListFragment");
            loadFragment(new com.example.habittrackerrpg.fragments.TaskListFragment());
        }
        
        Log.d(TAG, "onCreate() završen");
    }

    private void initViews() {
        bottomNavigationView = findViewById(R.id.bottomNavigationView);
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
}