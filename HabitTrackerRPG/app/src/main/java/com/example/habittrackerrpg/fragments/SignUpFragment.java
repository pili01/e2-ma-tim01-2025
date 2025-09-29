package com.example.habittrackerrpg.fragments;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.utils.LambdaTextWatcher;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Objects;

public class SignUpFragment extends Fragment {
    private AuthViewModel authViewModel;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText confirmPasswordInput;
    private ScrollView rootView;
    private EditText usernameInput;
    private ImageView avatar;

    public SignUpFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_sign_up, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        rootView = view.findViewById(R.id.scrollViewSignUp);

        emailInput = view.findViewById(R.id.email_input);
        passwordInput = view.findViewById(R.id.password_input);
        confirmPasswordInput = view.findViewById(R.id.confirm_password_input);
        usernameInput = view.findViewById(R.id.username_input);
        Button signUpButton = view.findViewById(R.id.sign_up_button);
        View loginLink = view.findViewById(R.id.login_link);
        avatar = view.findViewById(R.id.avatar);
        Button changeAvatarButton = view.findViewById(R.id.edit_avatar);
        ProgressBar progressBar = view.findViewById(R.id.progressBar);
        View progressBarBackground = view.findViewById(R.id.progress_overlay);

        changeAvatarButton.setOnClickListener(v -> {
            showAvatarPicker();
        });

        avatar.setOnClickListener(v -> {
            showAvatarPicker();
        });

        signUpButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString();
            String password = passwordInput.getText().toString();
            String confirmPassword = confirmPasswordInput.getText().toString();
            String username = usernameInput.getText().toString();
            if (email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() || username.isEmpty()) {
                Toast.makeText(requireContext(), requireContext().getString(R.string.All_fields_required), Toast.LENGTH_SHORT).show();
                return;
            }
            if (!password.equals(confirmPassword)) {
                Toast.makeText(requireContext(), requireContext().getString(R.string.Passwords_do_not_match), Toast.LENGTH_SHORT).show();
                return;
            }
            authViewModel.signUp();
            progressBar.setVisibility(View.VISIBLE);
            progressBarBackground.setVisibility(View.VISIBLE);
            signUpButton.setEnabled(false); // da se ne klikće više puta
        });

        authViewModel.getSuccessSignUpLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                progressBar.setVisibility(View.GONE);
                progressBarBackground.setVisibility(View.GONE);
                signUpButton.setEnabled(true);
                FirebaseAuth.getInstance().signOut();
                authViewModel.clearMessages();
                authViewModel.setCurrentFragment(new LoginFragment());
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });

        authViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                progressBar.setVisibility(View.GONE);
                progressBarBackground.setVisibility(View.GONE);
                signUpButton.setEnabled(true);
                FirebaseAuth.getInstance().signOut();
                authViewModel.clearMessages();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });

        loginLink.setOnClickListener(v -> {
            authViewModel.setCurrentFragment(new LoginFragment());
        });

        setupInputs();
        addFocusListeners();
    }

    private void setupInputs() {
        emailInput.setText(authViewModel.getEmail().getValue());
        emailInput.addTextChangedListener(new LambdaTextWatcher(text -> authViewModel.setEmail(text)));

        passwordInput.setText(authViewModel.getPassword().getValue());
        passwordInput.addTextChangedListener(new LambdaTextWatcher(text -> authViewModel.setPassword(text)));

        confirmPasswordInput.setText(authViewModel.getConfirmPassword().getValue());
        confirmPasswordInput.addTextChangedListener(new LambdaTextWatcher(text -> authViewModel.setConfirmPassword(text)));

        usernameInput.setText(authViewModel.getUsername().getValue());
        usernameInput.addTextChangedListener(new LambdaTextWatcher(text -> authViewModel.setUsername(text)));

        avatar.setImageResource(
                authViewModel.getSelectedAvatar() != -1 ?
                        authViewModel.getSelectedAvatar() :
                        R.drawable.avatar_1
        );
    }

    private void addFocusListeners() {
        emailInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                rootView.post(() -> rootView.smoothScrollTo(0, v.getBottom()));
            }
        });
        passwordInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                rootView.post(() -> rootView.smoothScrollTo(0, v.getBottom()));
            }
        });
        confirmPasswordInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                rootView.post(() -> rootView.smoothScrollTo(0, v.getBottom()));
            }
        });
        usernameInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                rootView.post(() -> rootView.smoothScrollTo(0, v.getBottom()));
            }
        });
    }

    private void showAvatarPicker() {
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_avatar_picker, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        ImageView avatar1 = dialogView.findViewById(R.id.avatar1);
        ImageView avatar2 = dialogView.findViewById(R.id.avatar2);
        ImageView avatar3 = dialogView.findViewById(R.id.avatar3);
        ImageView avatar4 = dialogView.findViewById(R.id.avatar4);
        ImageView avatar5 = dialogView.findViewById(R.id.avatar5);

        // Klik događaji
        avatar1.setOnClickListener(v -> {
            authViewModel.setSelectedAvatar(R.drawable.avatar_1);
            avatar.setImageResource(authViewModel.getSelectedAvatar());
            dialog.dismiss();
        });

        avatar2.setOnClickListener(v -> {
            authViewModel.setSelectedAvatar(R.drawable.avatar_2);
            avatar.setImageResource(authViewModel.getSelectedAvatar());
            dialog.dismiss();
        });

        avatar3.setOnClickListener(v -> {
            authViewModel.setSelectedAvatar(R.drawable.avatar_3);
            avatar.setImageResource(authViewModel.getSelectedAvatar());
            dialog.dismiss();
        });

        avatar4.setOnClickListener(v -> {
            authViewModel.setSelectedAvatar(R.drawable.avatar_4);
            avatar.setImageResource(authViewModel.getSelectedAvatar());
            dialog.dismiss();
        });

        avatar5.setOnClickListener(v -> {
            authViewModel.setSelectedAvatar(R.drawable.avatar_5);
            avatar.setImageResource(authViewModel.getSelectedAvatar());
            dialog.dismiss();
        });

        dialog.show();
    }

}