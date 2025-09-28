package com.example.habittrackerrpg.viewmodels;

import android.content.Context;
import android.widget.Toast;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

import java.util.Objects;

public class AuthViewModel extends ViewModel {
    private final MutableLiveData<Boolean> isLoggedIn = new MutableLiveData<>();
    private final MutableLiveData<String> email = new MutableLiveData<>();
    private final MutableLiveData<String> password = new MutableLiveData<>();
    private final FirebaseAuth auth;

    public AuthViewModel() {
        auth = FirebaseAuth.getInstance();
        isLoggedIn.setValue(auth.getCurrentUser() != null);
    }

    public LiveData<Boolean> isLoggedIn() {
        return isLoggedIn;
    }

    public LiveData<String> getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email.setValue(email);
    }

    public LiveData<String> getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password.setValue(password);
    }

    public void login(String email, String password, Context context) {
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                isLoggedIn.setValue(true);
                FirebaseUser user = auth.getCurrentUser();
                Toast.makeText(context, context.getString(R.string.Welcome) + (user != null ? user.getEmail() : "") + "!", Toast.LENGTH_SHORT).show();
            } else {
                isLoggedIn.setValue(false);
                Exception e = task.getException();
                if (e != null) {
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        Toast.makeText(context,context.getString(R.string.User_do_not_exist), Toast.LENGTH_LONG).show();
                    } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                        Toast.makeText(context, context.getString(R.string.Invalid_credentials), Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(context, context.getString(R.string.Error) + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }
            }
        });
    }
}
