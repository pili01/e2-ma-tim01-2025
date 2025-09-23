package com.example.habittrackerrpg.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.habittrackerrpg.fragments.OneTimeTasksFragment;
import com.example.habittrackerrpg.fragments.RecurringTasksFragment;

public class TaskTabAdapter extends FragmentStateAdapter {

    public TaskTabAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new OneTimeTasksFragment();
            case 1:
                return new RecurringTasksFragment();
            default:
                return new OneTimeTasksFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 2; // Two tabs: One-time and Recurring
    }
}

