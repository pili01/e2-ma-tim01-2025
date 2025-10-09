package com.example.habittrackerrpg.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.activities.PortraitCaptureActivity;
import com.example.habittrackerrpg.adapters.FriendsAdapter;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.FriendsViewModel;
import com.example.habittrackerrpg.viewmodels.NotificationsViewModel;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.util.ArrayList;
import java.util.List;

public class FriendsFragment extends Fragment {

    private FriendsViewModel friendsViewModel;
    private FriendsAdapter friendsAdapter;
    private Boolean userSearched = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_friends, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        friendsViewModel = new ViewModelProvider(requireActivity()).get(FriendsViewModel.class);
        friendsViewModel.fetchFriends();

        RecyclerView friendsRecycler = view.findViewById(R.id.friends_list);
        friendsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        friendsAdapter = new FriendsAdapter(this::openUserProfile);
        friendsRecycler.setAdapter(friendsAdapter);

        EditText searchInput = view.findViewById(R.id.search_friends_input);
        Button searchButton = view.findViewById(R.id.search_friends_button);
        ImageView scanQrButton = view.findViewById(R.id.scan_qr_button);
        TextView title = view.findViewById(R.id.friends_list_label);
        title.setText("Your Friends");

        friendsViewModel.getFriendsLiveData().observe(getViewLifecycleOwner(), users -> {
            if (users != null) {
                friendsAdapter.submitList(users);
                if (users.isEmpty()) {
                    title.setText("No friends found. Search to add friends!");
                } else {
                    title.setText("Your Friends");
                }
            }
        });

        searchButton.setOnClickListener(v -> {
            String query = searchInput.getText().toString();
            friendsViewModel.searchUsers(query);
            userSearched = true;
        });

        friendsViewModel.getSearchLiveData().observe(getViewLifecycleOwner(), users -> {
            if (users != null) {
                if (!users.isEmpty()) {
                    friendsAdapter.submitList(users);
                    title.setText("Search Results");
                } else if (userSearched) {
                    Toast.makeText(requireContext(), "No users found", Toast.LENGTH_SHORT).show();
                }
            }
        });

        scanQrButton.setOnClickListener(v -> {
            IntentIntegrator integrator = IntentIntegrator.forSupportFragment(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Scan user QR code");
            integrator.setBeepEnabled(true);
            integrator.setOrientationLocked(true);
            integrator.setCaptureActivity(PortraitCaptureActivity.class);
            integrator.initiateScan();
        });

    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null && result.getContents() != null) {
            String userId = result.getContents();
            User user = new User();
            user.setUid(userId);
            openUserProfile(user);
        }
    }

    private void openUserProfile(User user) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ProfileFragment.newInstance(user.getUid()))
                .addToBackStack(null)
                .commit();
    }
}