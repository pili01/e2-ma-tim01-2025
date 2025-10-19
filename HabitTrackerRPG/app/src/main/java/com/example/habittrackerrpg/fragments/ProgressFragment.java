package com.example.habittrackerrpg.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.LevelGridAdapter;
import com.example.habittrackerrpg.models.Level;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.models.UserProgress;
import com.example.habittrackerrpg.models.ZigZagDecoration;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

import java.util.ArrayList;
import java.util.List;

public class ProgressFragment extends Fragment {


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_progress, container, false);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rv = view.findViewById(R.id.levelsRecyclerView);
        GridLayoutManager glm = new GridLayoutManager(getContext(), 2);
        rv.setLayoutManager(glm);

        AuthViewModel authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        User user = authViewModel.getCurrentUser().getValue();
        if (user == null) {
            Toast.makeText(requireContext(), "User not found", Toast.LENGTH_SHORT).show();
            return;
        }

        TextView title = view.findViewById(R.id.titleText);
        title.setText(user.getTitle());

        TextView level = view.findViewById(R.id.levelText);
        level.setText("Level " + user.getLevel());

        TextView ppText = view.findViewById(R.id.ppText);
        ppText.setText("PP: " + user.getPP());

        TextView xpText = view.findViewById(R.id.xpText);
        xpText.setText("XP: " + user.getXP());

        TextView xpProgress = view.findViewById(R.id.xpProgress);
        UserProgress progress = new UserProgress(user.getLevel(), user.getXP(), user.getPP(), user.getTitle());
        xpProgress.setText(" XP: " + user.getXP() + " / " + progress.getXpForNextLevel());

        ProgressBar progressBar = view.findViewById(R.id.xpProgressBar);
        float completed = ((float) user.getXP() / (float) progress.getXpForNextLevel()) * 100;
        progressBar.setProgress((int) completed);
        progressBar.setMax(100);

        List<Level> levels = new ArrayList<>();
        int i = 1;
        for (i = 1; i < user.getLevel(); i++) {
            levels.add(new Level("Level " + i, true, false));
        }
        levels.add(new Level("Level " + i++, false, true));
        levels.add(new Level("Level " + i, false, false));

        LevelGridAdapter adapter = new LevelGridAdapter(levels, getContext(), user.getAvatar());
        rv.setAdapter(adapter);

        rv.addItemDecoration(new ZigZagDecoration(getContext(), levels.size(), 3));


    }
}