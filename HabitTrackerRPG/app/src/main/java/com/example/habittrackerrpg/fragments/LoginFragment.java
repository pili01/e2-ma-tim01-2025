package com.example.habittrackerrpg.fragments;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.utils.LambdaTextWatcher;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.google.firebase.auth.FirebaseAuth;

public class LoginFragment extends Fragment {

    private AuthViewModel authViewModel;
    private EditText emailInput;
    private EditText passwordInput;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Samo inflate layout i findViewById
        View view = inflater.inflate(R.layout.fragment_login, container, false);
        emailInput = view.findViewById(R.id.email_input);
        passwordInput = view.findViewById(R.id.password_input);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        ScrollView rootView = view.findViewById(R.id.scrollView); // ScrollView u XML-u

        Button loginButton = view.findViewById(R.id.login_button);
        View registerLink = view.findViewById(R.id.register_link);
        ProgressBar progressBar = view.findViewById(R.id.progressBar);
        View progressBarBackground = view.findViewById(R.id.progress_overlay);

        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString();
            String password = passwordInput.getText().toString();
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), requireContext().getString(R.string.Enter_email_and_password), android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            authViewModel.login();
            progressBar.setVisibility(View.VISIBLE);
            progressBarBackground.setVisibility(View.VISIBLE);
            loginButton.setEnabled(false); // da se ne klikće više puta
        });

        authViewModel.getSuccessLoginLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                progressBar.setVisibility(View.GONE);
                progressBarBackground.setVisibility(View.GONE);
                loginButton.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                authViewModel.clearMessages();
                authViewModel.userLoggedIn();
            }
        });

        authViewModel.getErrorLiveData().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                progressBar.setVisibility(View.GONE);
                progressBarBackground.setVisibility(View.GONE);
                loginButton.setEnabled(true);
                FirebaseAuth.getInstance().signOut();
                authViewModel.clearMessages();
                if (!message.equals("No authenticated user.")) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            }
        });

        registerLink.setOnClickListener(v -> {
            authViewModel.setCurrentFragment(new SignUpFragment());
        });

        emailInput.setText(authViewModel.getEmail().getValue());
        emailInput.addTextChangedListener(new LambdaTextWatcher(text -> authViewModel.setEmail(text)));

        passwordInput.setText(authViewModel.getPassword().getValue());
        passwordInput.addTextChangedListener(new LambdaTextWatcher(text -> authViewModel.setPassword(text)));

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

    }
}