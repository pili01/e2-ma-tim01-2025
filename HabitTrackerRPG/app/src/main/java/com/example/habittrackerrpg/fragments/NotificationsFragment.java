package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.NotificationsAdapter;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.NotificationsViewModel;

public class NotificationsFragment extends Fragment {

    private NotificationsViewModel notificationsViewModel;
    private NotificationsAdapter notificationsAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        notificationsViewModel = new ViewModelProvider(requireActivity()).get(NotificationsViewModel.class);
        notificationsAdapter = new NotificationsAdapter(notificationsViewModel::markAsRead, this::openUserProfile);

        RecyclerView recyclerView = view.findViewById(R.id.notifications_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(notificationsAdapter);

        notificationsViewModel.fetchNotifications();

        notificationsViewModel.getNotificationsLiveData().observe(getViewLifecycleOwner(), notifications -> {
            if (notifications != null) {
                notificationsAdapter.submitList(notifications);
            }
            if (notifications == null || notifications.isEmpty()) {
                TextView no_notifications = view.findViewById(R.id.no_notifications_text);
                no_notifications.setVisibility(View.VISIBLE);
            }
        });

        notificationsViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openUserProfile(String userId) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ProfileFragment.newInstance(userId))
                .addToBackStack(null)
                .commit();
    }
}
