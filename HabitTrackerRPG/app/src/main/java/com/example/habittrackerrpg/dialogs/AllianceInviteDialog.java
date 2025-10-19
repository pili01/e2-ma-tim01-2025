package com.example.habittrackerrpg.dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.habittrackerrpg.R;

public class AllianceInviteDialog extends DialogFragment {

    private static final String ARG_ALLIANCE_NAME = "alliance_name";
    private static final String ARG_FROM_USERNAME = "from_username";
    private static final String ARG_INVITE_ID = "invite_id";
    private static final String ARG_ALLIANCE_ID = "alliance_id";
    private static final String ARG_FROM_USER_ID = "from_user_id";
    private static final String TAG = "AllianceInviteDialog";

    private OnAllianceInviteResponseListener listener;

    public interface OnAllianceInviteResponseListener {
        void onAcceptInvite(String inviteId, String allianceId, String allianceName, String fromUsername);

        void onDeclineInvite(String inviteId, String allianceId);
    }

    public static AllianceInviteDialog newInstance(String allianceName, String fromUsername,
                                                   String inviteId, String allianceId, String fromUserId) {
        AllianceInviteDialog dialog = new AllianceInviteDialog();
        Bundle args = new Bundle();
        args.putString(ARG_ALLIANCE_NAME, allianceName);
        args.putString(ARG_FROM_USERNAME, fromUsername);
        args.putString(ARG_INVITE_ID, inviteId);
        args.putString(ARG_ALLIANCE_ID, allianceId);
        args.putString(ARG_FROM_USER_ID, fromUserId);
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnAllianceInviteResponseListener) {
            listener = (OnAllianceInviteResponseListener) context;
        } else if (getParentFragment() instanceof OnAllianceInviteResponseListener) {
            listener = (OnAllianceInviteResponseListener) getParentFragment();
        } else {
            // host doesn't implement the listener; keep listener null or set via setter
            Log.w(TAG, "Host does not implement OnAllianceInviteResponseListener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = getArguments();
        if (args == null) {
            throw new IllegalStateException("Arguments cannot be null");
        }

        String allianceName = args.getString(ARG_ALLIANCE_NAME);
        String fromUsername = args.getString(ARG_FROM_USERNAME);
        String inviteId = args.getString(ARG_INVITE_ID);
        String allianceId = args.getString(ARG_ALLIANCE_ID);
        String fromUserId = args.getString(ARG_FROM_USER_ID);

        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_alliance_invite, null);

        TextView messageText = view.findViewById(R.id.dialog_message);
        TextView warningText = view.findViewById(R.id.dialog_warning);
        Button acceptButton = view.findViewById(R.id.btn_accept);
        Button declineButton = view.findViewById(R.id.btn_decline);

        messageText.setText(fromUsername + " vas poziva da se pridružite savezu '" + allianceName + "'");
        messageText.setTextColor(getResources().getColor(R.color.text_primary));
        warningText.setText("Napomena: Ako se trenutno nalazite u savezu, moraćete ga napustiti da biste se pridružili novom.");

        acceptButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAcceptInvite(inviteId, allianceId, allianceName, fromUsername);
            }
            dismiss();
        });

        declineButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeclineInvite(inviteId, allianceId);
            }
            dismiss();
        });

        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        builder.setView(view);
        builder.setTitle("Poziv u savez");
        builder.setCancelable(true);

        return builder.create();
    }

    public void setOnAllianceInviteResponseListener(OnAllianceInviteResponseListener l) {
        this.listener = l;
    }
}
