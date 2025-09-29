package com.example.habittrackerrpg.viewmodels;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.fragments.LoginFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class AuthViewModel extends ViewModel {
    private static final String TAG = "AuthViewModel";
    private final MutableLiveData<Boolean> isLoggedIn = new MutableLiveData<>();
    private final MutableLiveData<String> email = new MutableLiveData<>();
    private final MutableLiveData<String> username = new MutableLiveData<>();
    private final MutableLiveData<String> password = new MutableLiveData<>();
    private final MutableLiveData<String> confirmPassword = new MutableLiveData<>();
    private final FirebaseAuth auth;
    private int selectedAvatar = R.drawable.avatar_1;
    private final MutableLiveData<Fragment> currentFragment = new MutableLiveData<>(new LoginFragment());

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

    public LiveData<String> getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword.setValue(confirmPassword);
    }

    public LiveData<String> getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username.setValue(username);
    }

    public LiveData<Fragment> getCurrentFragment() {
        return currentFragment;
    }

    public void setCurrentFragment(Fragment fragment) {
        clearInputs();
        this.currentFragment.setValue(fragment);
    }

    public int getSelectedAvatar() {
        return selectedAvatar;
    }

    public void setSelectedAvatar(int selectedAvatar) {
        this.selectedAvatar = selectedAvatar;
    }

    private void clearInputs() {
        email.setValue("");
        password.setValue("");
        confirmPassword.setValue("");
        username.setValue("");
        selectedAvatar = R.drawable.avatar_1;
    }

    private String checkUserRegistrationData() {
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
        if (email.getValue() == null || email.getValue().isEmpty()) {
            return "Email is required.";
        }
        if (!email.getValue().matches(emailRegex)) {
            return "Invalid email format.";
        }
        if (password.getValue() == null || password.getValue().isEmpty()) {
            return "Password is required.";
        }
        if (username.getValue() == null || username.getValue().isEmpty()) {
            return "Username is required.";
        }
        if (confirmPassword.getValue() == null || confirmPassword.getValue().isEmpty()) {
            return "Please confirm your password.";
        }
        if (!Objects.equals(password.getValue(), confirmPassword.getValue())) {
            return "Passwords do not match.";
        }
        if (password.getValue().length() < 6) {
            return "Password must be at least 8 characters long.";
        }
        if (selectedAvatar == -1) {
            return "Please select an avatar.";
        }
        return null; // No errors
    }

    public void login(String email, String password, Context context) {
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                FirebaseUser user = auth.getCurrentUser();
                if (user != null) {
                    if (user.isEmailVerified()) {
                        // Korisnik je verifikovan, može nastaviti
                        isLoggedIn.setValue(true);
                        Toast.makeText(context, context.getString(R.string.Welcome) + user.getEmail() + "!", Toast.LENGTH_SHORT).show();
                    } else {
                        // Korisnik nije verifikovan
                        isLoggedIn.setValue(false);
                        FirebaseAuth.getInstance().signOut();
                        Toast.makeText(context, "Please verify your email first.", Toast.LENGTH_LONG).show();
                    }
                }
            } else {
                isLoggedIn.setValue(false);
                Exception e = task.getException();
                if (e != null) {
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        Toast.makeText(context, context.getString(R.string.User_do_not_exist), Toast.LENGTH_LONG).show();
                    } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                        Toast.makeText(context, context.getString(R.string.Invalid_credentials), Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(context, context.getString(R.string.Error) + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }
            }
        });
    }

    public void signUp(Context context) {
        String checkError = checkUserRegistrationData();
        if (checkError != null) {
            Toast.makeText(context, checkError, Toast.LENGTH_LONG).show();
            return;
        }
        checkUsernameUniquenessAndSignUp(context);
    }

    public void checkUsernameUniquenessAndSignUp(Context context) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("users")
                .whereEqualTo("username", username.getValue())
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        if (!task.getResult().isEmpty()) {
                            Toast.makeText(context, "Username is already taken.", Toast.LENGTH_LONG).show();
                        } else {
                            checkEmailAndSignUp(context, db);
                        }
                    } else {
                        Exception e = task.getException();
                        if (e != null) {
                            Toast.makeText(context, "Error checking username." + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    public void checkEmailAndSignUp(Context context, FirebaseFirestore db) {
        auth.createUserWithEmailAndPassword(Objects.requireNonNull(email.getValue()), Objects.requireNonNull(password.getValue()))
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Novi korisnik kreiran, pošalji verifikaciju
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null) {
                            // Šalje email za verifikaciju
                            user.sendEmailVerification()
                                    .addOnCompleteListener(verificationTask -> {
                                        if (verificationTask.isSuccessful()) {
                                            Toast.makeText(context, "Verification email sent!", Toast.LENGTH_LONG).show();
                                            saveUserDataToFirestore(context, db);
                                        } else {
                                            FirebaseAuth.getInstance().signOut();
                                            Toast.makeText(context, "Failed to send verification email.", Toast.LENGTH_LONG).show();
                                        }
                                    });
                        } else {
                            Toast.makeText(context, "Error creating user.", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        Exception e = task.getException();
                        if (e instanceof FirebaseAuthUserCollisionException) {
                            // Email postoji, proveri status verifikacije
                            auth.signInWithEmailAndPassword(Objects.requireNonNull(email.getValue()), Objects.requireNonNull(password.getValue()))
                                    .addOnCompleteListener(signInTask -> {
                                        if (signInTask.isSuccessful()) {
                                            FirebaseUser existingUser = auth.getCurrentUser();
                                            if (existingUser != null && !existingUser.isEmailVerified()) {
                                                // Brisanje korisnika koji nije verifikovan
                                                deleteUser(context, db, existingUser, true);
                                            } else {
                                                FirebaseAuth.getInstance().signOut();
                                                Toast.makeText(context, "Email je već zauzet.", Toast.LENGTH_LONG).show();
                                            }
                                        } else {
                                            Toast.makeText(context, "Ne može se proveriti postojeći korisnik.", Toast.LENGTH_LONG).show();
                                        }
                                    });
                        } else {
                            assert e != null;
                            Toast.makeText(context, "Greška pri registraciji: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });

    }

    private void createNewUser(Context context, FirebaseFirestore db) {
        auth.createUserWithEmailAndPassword(Objects.requireNonNull(getEmail().getValue()), Objects.requireNonNull(getPassword().getValue())).addOnCompleteListener(task_save -> {
            if (task_save.isSuccessful()) {
                FirebaseUser user = auth.getCurrentUser();
                if (user != null) {
                    // Šalje email za verifikaciju
                    user.sendEmailVerification()
                            .addOnCompleteListener(verificationTask -> {
                                if (verificationTask.isSuccessful()) {
                                    Toast.makeText(context, "Verification email sent!", Toast.LENGTH_LONG).show();
                                    saveUserDataToFirestore(context, db);
                                } else {
                                    FirebaseAuth.getInstance().signOut();
                                    Toast.makeText(context, "Failed to send verification email.", Toast.LENGTH_LONG).show();
                                }
                            });
                } else {
                    Toast.makeText(context, "Error creating user.", Toast.LENGTH_LONG).show();
                }
            } else {
                isLoggedIn.setValue(false);
                Exception e = task_save.getException();
                if (e != null) {
                    Toast.makeText(context, context.getString(R.string.Error) + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void deleteUser(Context context, FirebaseFirestore db, FirebaseUser fUser, boolean saveUserAfterDelete) {
        fUser.delete().addOnCompleteListener(deleteTask -> {
            if (deleteTask.isSuccessful()) {
                Log.d(TAG, "Auth nalog obrisan zbog neuspešnog Firestore write");
                if (saveUserAfterDelete) {
                    createNewUser(context, db);
                }
                FirebaseAuth.getInstance().signOut();
            } else {
                FirebaseAuth.getInstance().signOut();
                Log.e(TAG, "Greška pri brisanju Auth naloga", deleteTask.getException());
                Toast.makeText(context, "Error deleting user.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveUserDataToFirestore(Context context, FirebaseFirestore db) {
        FirebaseUser fUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fUser == null) return;
        String uid = fUser.getUid(); // ovo mora da bude document ID

        Map<String, Object> user = new HashMap<>();
        user.put("email", getEmail().getValue());
        user.put("username", getUsername().getValue());
        user.put("avatar", getSelectedAvatar());
        user.put("createdAt", System.currentTimeMillis());
        user.put("level", 1);
        user.put("title", "Novajlija");
        user.put("PP", 0);
        user.put("XP", 0);
        user.put("coins", 0);

        // Add a new document with a generated ID
        db.collection("users")
                .document(uid)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "DocumentSnapshot successfully written with UID: " + uid);
                    Toast.makeText(context, context.getString(R.string.Registration_successful) + context.getString(R.string.Please_verify_your_email), Toast.LENGTH_LONG).show();
                    FirebaseAuth.getInstance().signOut();
                    setCurrentFragment(new LoginFragment());
                })
                .addOnFailureListener(e -> {
                    deleteUser(context, db, fUser, false);
                    Toast.makeText(context, "Error saving user data." + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.w(TAG, "Error writing document", e);
                });
    }
}
