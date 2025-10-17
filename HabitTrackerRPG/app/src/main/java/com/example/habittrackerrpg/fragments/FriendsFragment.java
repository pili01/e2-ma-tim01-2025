package com.example.habittrackerrpg.fragments;

import android.app.AlertDialog;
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
import com.example.habittrackerrpg.activities.SpecialMissionActivity;
import com.example.habittrackerrpg.adapters.FriendsAdapter;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AllianceViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.FriendsViewModel;
import com.example.habittrackerrpg.viewmodels.NotificationsViewModel;
import com.example.habittrackerrpg.viewmodels.SpecialMissionViewModel;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FriendsFragment extends Fragment {

    private FriendsViewModel friendsViewModel;
    private AllianceViewModel allianceViewModel;
    private FriendsAdapter friendsAdapter;
    private Boolean userSearched = false;
    private SpecialMissionViewModel specialMissionViewModel;
    private AuthViewModel authViewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_friends, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        friendsViewModel = new ViewModelProvider(requireActivity()).get(FriendsViewModel.class);
        friendsViewModel.fetchFriends();
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        allianceViewModel = new ViewModelProvider(requireActivity()).get(AllianceViewModel.class);

        RecyclerView friendsRecycler = view.findViewById(R.id.friends_list);
        friendsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        friendsAdapter = new FriendsAdapter("", this::openUserProfile);
        friendsRecycler.setAdapter(friendsAdapter);

        EditText searchInput = view.findViewById(R.id.search_friends_input);
        Button searchButton = view.findViewById(R.id.search_friends_button);
        ImageView scanQrButton = view.findViewById(R.id.scan_qr_button);
        ImageView createAllianceButton = view.findViewById(R.id.createAllianceButton);
        TextView title = view.findViewById(R.id.friends_list_label);
        title.setText("Prijatelji");

        friendsViewModel.getFriendsLiveData().observe(getViewLifecycleOwner(), users -> {
            if (users != null) {
                friendsAdapter.submitList(users);
                if (users.isEmpty()) {
                    title.setText("Prijatelji nisu pronadjeni. Pretražite prijatelje!");
                } else {
                    title.setText("Prijatelji:");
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
                    title.setText("Rezultati pretrage");
                } else if (userSearched) {
                    Toast.makeText(requireContext(), "Korisnici nisu pronadjeni", Toast.LENGTH_SHORT).show();
                }
            }
        });

        allianceViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
                authViewModel.clearMessages();
            }
        });

        allianceViewModel.getAllianceCreatedLiveData().observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                allianceViewModel.clearMessages();
                Intent missionIntent = new Intent(requireContext(), SpecialMissionActivity.class);
                missionIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                missionIntent.putExtra("open_fragment", "alliance");
                startActivity(missionIntent);
                Toast.makeText(requireContext(), "Savez kreiran!", Toast.LENGTH_SHORT).show();
            }
        });

        scanQrButton.setOnClickListener(v -> {
            IntentIntegrator integrator = IntentIntegrator.forSupportFragment(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Skeniraj QR kod sa profila korisnika");
            integrator.setBeepEnabled(true);
            integrator.setOrientationLocked(true);
            integrator.setCaptureActivity(PortraitCaptureActivity.class);
            integrator.initiateScan();
        });

        createAllianceButton.setOnClickListener(v -> {
            String currentAllianceId = Objects.requireNonNull(authViewModel.getCurrentUser().getValue()).getAllianceId();
            if (currentAllianceId != null && !currentAllianceId.isEmpty()) {
                Toast.makeText(requireContext(), "Prvo napustite postojeći savez!", Toast.LENGTH_SHORT).show();
                return;
            }
            // Prikaz dijaloga za unos imena saveza
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            builder.setTitle("Unesite ime saveza");
            final EditText input = new EditText(requireContext());
            builder.setView(input);
            builder.setPositiveButton("Kreiraj", (dialog, which) -> {
                String allianceName = input.getText().toString().trim();
                if (allianceName.isEmpty()) {
                    Toast.makeText(requireContext(), "Ime saveza ne može biti prazno!", Toast.LENGTH_SHORT).show();
                    return;
                }
                String allianceId = "alliance_" + System.currentTimeMillis();
                allianceViewModel.createAlliance(allianceId, allianceName);
            });
            builder.setNegativeButton("Otkaži", (dialog, which) -> dialog.cancel());
            builder.show();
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

    private void showAlliancePage() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, new AllianceFragment())
                .addToBackStack(null)
                .commit();
    }
}