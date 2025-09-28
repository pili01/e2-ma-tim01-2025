package com.example.habittrackerrpg.fragments;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.utils.LambdaTextWatcher;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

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

        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString();
            String password = passwordInput.getText().toString();
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter email and password.", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            authViewModel.login(email, password, requireContext());
        });

        registerLink.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new LoginFragment())
                    .addToBackStack(null)
                    .commit();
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