package com.example.habittrackerrpg;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.fragments.LoginFragment;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.google.firebase.Firebase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AuthActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_auth);

        AuthViewModel authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);


        authViewModel.isLoggedIn().observe(this, isLoggedIn -> {
            if (isLoggedIn != null && isLoggedIn) {
                // Navigate to MainActivity
                Intent intent = new Intent(this, MainActivity.class);
                // Prenesi open_fragment flag ako postoji
                if (getIntent() != null && getIntent().hasExtra("open_fragment")) {
                    String openFragment = getIntent().getStringExtra("open_fragment");
                    intent.putExtra("open_fragment", openFragment);
                    Log.d("AuthActivity", "Passing open_fragment to MainActivity: " + openFragment);
                } else {
                    Log.d("AuthActivity", "No open_fragment to pass to MainActivity");
                }
                startActivity(intent);
                finish();
            }
        });

        authViewModel.getCurrentFragment().observe(this, fragment -> {
            if (fragment != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .commit();
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.auth_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}