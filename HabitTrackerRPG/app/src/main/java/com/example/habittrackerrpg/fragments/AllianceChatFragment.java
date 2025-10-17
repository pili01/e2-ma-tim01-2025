package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.AllianceChatAdapter;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AllianceChatViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

public class AllianceChatFragment extends Fragment {

    private AllianceChatViewModel chatViewModel;
    private AuthViewModel authViewModel;
    private AllianceChatAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_alliance_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        chatViewModel = new ViewModelProvider(requireActivity()).get(AllianceChatViewModel.class);
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        RecyclerView recyclerView = view.findViewById(R.id.recyclerChat);
        EditText input = view.findViewById(R.id.inputMessage);
        Button send = view.findViewById(R.id.buttonSend);

        adapter = new AllianceChatAdapter();
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        recyclerView.setLayoutManager(lm);
        recyclerView.setAdapter(adapter);

        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser == null || currentUser.getAllianceId() == null) {
            return;
        }
        String allianceId = currentUser.getAllianceId();
        chatViewModel.start(allianceId);

        chatViewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
            adapter.submitList(messages);
            recyclerView.scrollToPosition(Math.max(0, adapter.getItemCount() - 1));
        });

        send.setOnClickListener(v -> {
            String text = input.getText().toString();
            if (TextUtils.isEmpty(text)) return;
            chatViewModel.send(allianceId, currentUser.getUid(), currentUser.getUsername(), text);
            input.setText("");
        });
    }
}


