package com.example.habittrackerrpg.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.fragments.SpecialMissionProgressFragment;
import com.google.android.material.tabs.TabLayout;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SpecialMissionActivity extends AppCompatActivity {

    private TabLayout tabLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_special_mission);

        tabLayout = findViewById(R.id.tabLayout);

        // Load default fragment (7.3 - Mission Progress)
        if (savedInstanceState == null) {
            loadFragment(new SpecialMissionProgressFragment());
        }

        setupTabLayout();
    }

    private void setupTabLayout() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                Fragment fragment = null;
                
                switch (tab.getPosition()) {
                    case 0: // Alliance (7.1)
                        // TODO: Load AllianceFragment when 7.1 is implemented
                        // fragment = new AllianceFragment();
                        break;
                    case 1: // Chat (7.2)
                        // TODO: Load AllianceChatFragment when 7.2 is implemented
                        // fragment = new AllianceChatFragment();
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
}
