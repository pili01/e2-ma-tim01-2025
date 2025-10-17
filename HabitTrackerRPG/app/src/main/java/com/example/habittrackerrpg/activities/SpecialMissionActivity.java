package com.example.habittrackerrpg.activities;

import android.app.ComponentCaller;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.fragments.AllianceFragment;
import com.example.habittrackerrpg.fragments.NotificationsFragment;
import com.example.habittrackerrpg.fragments.SpecialMissionProgressFragment;
import com.example.habittrackerrpg.fragments.AllianceChatFragment;
import com.google.android.material.tabs.TabLayout;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SpecialMissionActivity extends AppCompatActivity {
    private static final String TAG = "SpecialMissionActivity";
    private static final String KEY_SELECTED_TAB = "selected_tab";
    private static final int DEFAULT_TAB_INDEX = 2; // Mission tab
    private TabLayout tabLayout;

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
        setContentView(R.layout.activity_special_mission);

        tabLayout = findViewById(R.id.tabLayout);

        setupTabLayout();

        // restore selected tab (which will load the corresponding fragment)
        if (savedInstanceState == null) {
            loadFragment(new SpecialMissionProgressFragment());
            TabLayout.Tab missionTab = tabLayout.getTabAt(DEFAULT_TAB_INDEX);
            if (missionTab != null) missionTab.select();
        } else {
            int restoredIndex = savedInstanceState.getInt(KEY_SELECTED_TAB, DEFAULT_TAB_INDEX);
            TabLayout.Tab restoredTab = tabLayout.getTabAt(restoredIndex);
            if (restoredTab != null) restoredTab.select();
        }

        // handle incoming intent after view and tabs are ready
        handleIntent(getIntent());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Proveri da li ima pending intent kada se aplikacija vrati u fokus
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("open_fragment")) {
            Log.d(TAG, "onResume: Processing intent with open_fragment: " + intent.getStringExtra("open_fragment"));
            handleIntent(intent);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (tabLayout != null) {
            outState.putInt(KEY_SELECTED_TAB, tabLayout.getSelectedTabPosition());
        }
    }

    private void setupTabLayout() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                Fragment fragment = null;

                switch (tab.getPosition()) {
                    case 0: // Alliance (7.1)
                        fragment = new AllianceFragment();
                        break;
                    case 1: // Chat (7.2)
                        fragment = new AllianceChatFragment();
                        break;
                    case 2: // Mission (7.3)
                        fragment = new SpecialMissionProgressFragment();
                        break;
                }

                if (fragment != null) {
                    loadFragment(fragment);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                // Not used
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // Not used
            }
        });

        // Select Mission tab by default
        TabLayout.Tab missionTab = tabLayout.getTabAt(2);
        if (missionTab != null) {
            missionTab.select();
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String openFragment = intent.getStringExtra("open_fragment");
        Log.d(TAG, "handleIntent called with open_fragment: " + openFragment);
        
        if ("chat".equals(openFragment)) {
            Log.d(TAG, "Loading AllianceChatFragment and selecting chat tab");
            loadFragment(new AllianceChatFragment());
            TabLayout.Tab chatTab = tabLayout.getTabAt(1);
            if (chatTab != null) chatTab.select();
        } else if ("alliance".equals(openFragment)) {
            Log.d(TAG, "Loading AllianceFragment and selecting alliance tab");
            loadFragment(new AllianceFragment());
            TabLayout.Tab allianceTab = tabLayout.getTabAt(0);
            if (allianceTab != null) allianceTab.select();
        }
        
        // Očisti intent extra da se ne ponavlja
        if (intent.hasExtra("open_fragment")) {
            intent.removeExtra("open_fragment");
            setIntent(intent);
        }
    }
}
