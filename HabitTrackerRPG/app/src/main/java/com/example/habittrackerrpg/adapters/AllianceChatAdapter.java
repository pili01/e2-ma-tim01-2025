package com.example.habittrackerrpg.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.AllianceMessage;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AllianceChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int VIEW_OUTGOING = 1;
    private static final int VIEW_INCOMING = 2;

    private final List<AllianceMessage> items = new ArrayList<>();
    private final String currentUserId;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

    public AllianceChatAdapter() {
        String uid = null;
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        currentUserId = uid;
    }

    public void submitList(List<AllianceMessage> messages) {
        items.clear();
        if (messages != null) items.addAll(messages);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        AllianceMessage m = items.get(position);
        if (currentUserId != null && currentUserId.equals(m.getSenderId())) return VIEW_OUTGOING;
        return VIEW_INCOMING;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_OUTGOING) {
            View v = inflater.inflate(R.layout.item_chat_outgoing, parent, false);
            return new OutgoingVH(v);
        } else {
            View v = inflater.inflate(R.layout.item_chat_incoming, parent, false);
            return new IncomingVH(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        AllianceMessage m = items.get(position);
        String time = m.getTimestamp() != null ? timeFormat.format(m.getTimestamp().toDate()) : "";
        if (holder instanceof OutgoingVH) {
            ((OutgoingVH) holder).message.setText(m.getText());
            ((OutgoingVH) holder).meta.setText(time);
        } else if (holder instanceof IncomingVH) {
            ((IncomingVH) holder).message.setText(m.getText());
            ((IncomingVH) holder).meta.setText(m.getSenderUsername() + " · " + time);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class OutgoingVH extends RecyclerView.ViewHolder {
        final TextView message;
        final TextView meta;
        OutgoingVH(@NonNull View itemView) {
            super(itemView);
            message = itemView.findViewById(R.id.textMessage);
            meta = itemView.findViewById(R.id.textMeta);
        }
    }

    static class IncomingVH extends RecyclerView.ViewHolder {
        final TextView message;
        final TextView meta;
        IncomingVH(@NonNull View itemView) {
            super(itemView);
            message = itemView.findViewById(R.id.textMessage);
            meta = itemView.findViewById(R.id.textMeta);
        }
    }
}


