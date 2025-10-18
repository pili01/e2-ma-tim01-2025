package com.example.habittrackerrpg.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.FriendsAdapter;
import com.example.habittrackerrpg.enums.NotificationType;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AllianceViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.NotificationsViewModel;

import java.util.List;
import java.util.stream.Collectors;

public class AllianceFragment extends Fragment {
    private AllianceViewModel allianceViewModel;
    private AuthViewModel authViewModel;
    private FriendsAdapter membersAdapter;
    private FriendsAdapter searchAdapter;
    private String allianceId;
    private boolean isOwner;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_alliance, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        allianceViewModel = new ViewModelProvider(requireActivity()).get(AllianceViewModel.class);
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        NotificationsViewModel notificationsViewModel = new ViewModelProvider(requireActivity()).get(NotificationsViewModel.class);

        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser == null || currentUser.getAllianceId() == null) {
            Toast.makeText(requireContext(), "Niste u savezu!", Toast.LENGTH_SHORT).show();
            return;
        }
        allianceId = currentUser.getAllianceId();
        allianceViewModel.fetchAlliance(allianceId);

        TextView allianceNameText = view.findViewById(R.id.alliance_name);
        RecyclerView membersRecycler = view.findViewById(R.id.alliance_members_list);
        membersRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        membersAdapter = new FriendsAdapter("", user -> {
        });
        membersRecycler.setAdapter(membersAdapter);

        allianceViewModel.getAllianceLiveData().observe(getViewLifecycleOwner(), alliance -> {
            if (alliance != null) {
                allianceNameText.setText(alliance.getName());
                isOwner = alliance.getLeaderId().equals(currentUser.getUid());
                allianceViewModel.fetchAllianceMembers(allianceId);
                membersAdapter.submitAlliance(alliance);
                if (isOwner) {
                    view.findViewById(R.id.owner_label).setVisibility(View.VISIBLE);
                    view.findViewById(R.id.search_alliance_container).setVisibility(View.VISIBLE);
                    view.findViewById(R.id.disband_alliance_button).setVisibility(View.VISIBLE);
                    view.findViewById(R.id.leave_alliance_button).setVisibility(View.GONE);
                } else {
                    view.findViewById(R.id.owner_label).setVisibility(View.GONE);
                    view.findViewById(R.id.search_alliance_container).setVisibility(View.GONE);
                    view.findViewById(R.id.disband_alliance_button).setVisibility(View.GONE);
                    view.findViewById(R.id.leave_alliance_button).setVisibility(View.VISIBLE);
                }
            }
        });

        allianceViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), "Greška: " + error, Toast.LENGTH_SHORT).show();
                allianceViewModel.clearMessages();
            }
        });

        allianceViewModel.getAllianceMembersLiveData().observe(getViewLifecycleOwner(), members -> {
            membersAdapter.submitList(members);
        });

        EditText searchInput = view.findViewById(R.id.search_alliance_input);
        Button searchButton = view.findViewById(R.id.search_alliance_button);
        RecyclerView searchRecycler = view.findViewById(R.id.alliance_search_list);
        searchRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        searchAdapter = new FriendsAdapter(allianceId, user -> {
        });
        searchRecycler.setAdapter(searchAdapter);

        searchButton.setOnClickListener(v -> {
            String query = searchInput.getText().toString();
            allianceViewModel.searchUsers(query);
        });

        allianceViewModel.getSearchResultsLiveData().observe(getViewLifecycleOwner(), users -> {
            @SuppressLint("CutPasteId") View searchList = view.findViewById(R.id.alliance_search_list);
            if (users != null && !users.isEmpty()) {
                // Null check for friends list
                if (currentUser.getFriends() != null) {
                    users = users.stream().filter(user -> currentUser.getFriends().contains(user.getUid())).collect(Collectors.toList());
                }
                searchAdapter.submitList(users);
                searchList.setVisibility(View.VISIBLE);
            } else {
                searchList.setVisibility(View.GONE);
            }
        });

        allianceViewModel.getAllianceActionFinished().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                allianceViewModel.clearMessages();
            }
        });

        allianceViewModel.getInvitedUserLiveData().observe(getViewLifecycleOwner(), invitedUser -> {
            if (invitedUser != null) {
//                String notificationMessage = "Korisnik " + currentUser.getUsername() + " vas je pozvao u savez: " + allianceNameText.getText().toString();
//                notificationsViewModel.sendNotification(
//                        invitedUser,
//                        currentUser.getUsername(),
//                        notificationMessage,
//                        NotificationType.ALLIANCE_INVITE
//                );
                allianceViewModel.clearMessages();
            }
        });

        // Pozovi u savez
        searchAdapter.setInviteListener(user -> {
            allianceViewModel.inviteToAlliance(allianceId, user.getUid());
        });

        // Ukini savez
        view.findViewById(R.id.disband_alliance_button).setOnClickListener(v -> {
            allianceViewModel.disbandAlliance(allianceId);
            requireActivity().onBackPressed();
        });

        // Napusti savez
        view.findViewById(R.id.leave_alliance_button).setOnClickListener(v -> {
            allianceViewModel.leaveAlliance(allianceId, currentUser.getUid());
            requireActivity().onBackPressed();
        });
    }
}
