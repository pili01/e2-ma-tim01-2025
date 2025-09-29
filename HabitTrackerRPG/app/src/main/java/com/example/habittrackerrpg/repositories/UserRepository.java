package com.example.habittrackerrpg.repositories;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.fragments.LoginFragment;
import com.example.habittrackerrpg.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class UserRepository {
    private static final String TAG = "UserRepository";
    private final FirebaseAuth auth;
    private final MutableLiveData<User> userLiveData;
    private final MutableLiveData<String> successLoginLiveData;
    private final MutableLiveData<String> successSignUpLiveData;
    private final MutableLiveData<String> errorLiveData;

    public UserRepository() {
        auth = FirebaseAuth.getInstance();
        userLiveData = new MutableLiveData<>();
        successLoginLiveData = new MutableLiveData<>();
        successSignUpLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
    }

    public void login(String email, String password) {
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                FirebaseUser user = auth.getCurrentUser();
                if (user != null) {
                    if (user.isEmailVerified()) {
                        successLoginLiveData.setValue("Welcome" + user.getEmail() + "!");
                    } else {
                        errorLiveData.setValue("Please verify your email first.");
                    }
                } else {
                    errorLiveData.setValue("Login failed. Please try again.");
                }
            } else {
                Exception e = task.getException();
                if (e != null) {
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        errorLiveData.setValue("User does not exist.");
                    } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                        errorLiveData.setValue("Invalid credentials.");
                    } else {
                        errorLiveData.setValue("Login failed: " + e.getMessage());
                    }
                } else {
                    errorLiveData.setValue("Login failed. Please try again.");
                }
            }
        });
    }

    public void signUp(User user, String password, String confirmPassword) {
        String checkError = checkUserRegistrationData(user, password, confirmPassword);
        if (checkError != null) {
            errorLiveData.setValue(checkError);
            return;
        }
        checkUsernameUniquenessAndSignUp(user, password);
    }

    public void checkUsernameUniquenessAndSignUp(User user, String password) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("users")
                .whereEqualTo("username", user.getUsername())
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        if (!task.getResult().isEmpty()) {
                            errorLiveData.setValue("Username is already taken.");
                        } else {
                            checkEmailAndSignUp(user, password, db);
                        }
                    } else {
                        Exception e = task.getException();
                        errorLiveData.setValue("Error checking username: " + (e != null ? e.getMessage() : "Unknown error"));
                    }
                });
    }

    public void checkEmailAndSignUp(User user, String password, FirebaseFirestore db) {
        auth.createUserWithEmailAndPassword(Objects.requireNonNull(user.getEmail()), Objects.requireNonNull(password))
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Novi korisnik kreiran, pošalji verifikaciju
                        FirebaseUser fUser = auth.getCurrentUser();
                        if (fUser != null) {
                            // Šalje email za verifikaciju
                            fUser.sendEmailVerification()
                                    .addOnCompleteListener(verificationTask -> {
                                        if (verificationTask.isSuccessful()) {
                                            saveUserDataToFirestore(user, db);
                                        } else {
                                            errorLiveData.setValue("Failed to send verification email.");
                                        }
                                    });
                        } else {
                            errorLiveData.setValue("Error creating user.");
                        }
                    } else {
                        Exception e = task.getException();
                        if (e instanceof FirebaseAuthUserCollisionException) {
                            // Email postoji, proveri status verifikacije
                            auth.signInWithEmailAndPassword(Objects.requireNonNull(user.getEmail()), Objects.requireNonNull(password))
                                    .addOnCompleteListener(signInTask -> {
                                        if (signInTask.isSuccessful()) {
                                            FirebaseUser existingUser = auth.getCurrentUser();
                                            if (existingUser != null && !existingUser.isEmailVerified()) {
                                                // Brisanje korisnika koji nije verifikovan
                                                deleteUser(user, password, db, existingUser, true);
                                            } else {
                                                errorLiveData.setValue("Email is already in use and verified. Please log in.");
                                            }
                                        } else {
                                            errorLiveData.setValue("Error signing in existing user: " + (signInTask.getException() != null ? signInTask.getException().getMessage() : "Unknown error"));
                                        }
                                    });
                        } else {
                            errorLiveData.setValue("Registration failed: " + (e != null ? e.getMessage() : "Unknown error"));
                        }
                    }
                });

    }

    private void createNewUser(User user, String password, FirebaseFirestore db) {
        auth.createUserWithEmailAndPassword(Objects.requireNonNull(user.getEmail()), Objects.requireNonNull(password)).addOnCompleteListener(task_save -> {
            if (task_save.isSuccessful()) {
                FirebaseUser fUser = auth.getCurrentUser();
                if (fUser != null) {
                    // Šalje email za verifikaciju
                    fUser.sendEmailVerification()
                            .addOnCompleteListener(verificationTask -> {
                                if (verificationTask.isSuccessful()) {
                                    saveUserDataToFirestore(user, db);
                                } else {
                                    errorLiveData.setValue("Failed to send verification email.");
                                }
                            });
                } else {
                    errorLiveData.setValue("Error creating user.");
                }
            } else {
                Exception e = task_save.getException();
                errorLiveData.setValue("Error recreating user: " + (e != null ? e.getMessage() : "Unknown error"));
            }
        });
    }

    private void deleteUser(User user, String password, FirebaseFirestore db, FirebaseUser fUser, boolean saveUserAfterDelete) {
        fUser.delete().addOnCompleteListener(deleteTask -> {
            if (deleteTask.isSuccessful()) {
                Log.d(TAG, "Auth nalog obrisan zbog neuspešnog Firestore write");
                if (saveUserAfterDelete) {
                    createNewUser(user, password, db);
                }
            } else {
                Log.e(TAG, "Greška pri brisanju Auth naloga", deleteTask.getException());
                errorLiveData.setValue("Error deleting user.");
            }
        });
    }

    private void saveUserDataToFirestore(User user, FirebaseFirestore db) {
        FirebaseUser fUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("Error: User not saved in auth base.");
            return;
        }
        String uid = fUser.getUid(); // ovo mora da bude document ID
        user.setUid(uid);

//        Map<String, Object> user = new HashMap<>();
//        user.put("email", getEmail().getValue());
//        user.put("username", getUsername().getValue());
//        user.put("avatar", getSelectedAvatar());
//        user.put("createdAt", System.currentTimeMillis());
//        user.put("level", 1);
//        user.put("title", "Novajlija");
//        user.put("PP", 0);
//        user.put("XP", 0);
//        user.put("coins", 0);

        // Add a new document with a generated ID
        db.collection("users")
                .document(uid)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "DocumentSnapshot successfully written with UID: " + uid);
                    successSignUpLiveData.setValue("Registration successful. Please verify your email.");
                })
                .addOnFailureListener(e -> {
                    deleteUser(user, "", db, fUser, false);
                    errorLiveData.setValue("Error saving user data: " + e.getMessage());
                    Log.w(TAG, "Error writing document", e);
                });
    }

    private String checkUserRegistrationData(User user, String password, String confirmPassword) {
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
        if (user.getEmail() == null || user.getEmail().isEmpty()) {
            return "Email is required.";
        }
        if (!user.getEmail().matches(emailRegex)) {
            return "Invalid email format.";
        }
        if (password == null || password.isEmpty()) {
            return "Password is required.";
        }
        if (user.getUsername() == null || user.getUsername().isEmpty()) {
            return "Username is required.";
        }
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return "Please confirm your password.";
        }
        if (!Objects.equals(password, confirmPassword)) {
            return "Passwords do not match.";
        }
        if (password.length() < 6) {
            return "Password must be at least 6 characters long.";
        }
        if (user.getAvatar() == -1) {
            return "Please select an avatar.";
        }
        return null; // No errors
    }

    public MutableLiveData<User> getUserLiveData() {
        return userLiveData;
    }

    public MutableLiveData<String> getSuccessLoginLiveData() {
        return successLoginLiveData;
    }

    public MutableLiveData<String> getSuccessSignUpLiveData() {
        return successSignUpLiveData;
    }

    public MutableLiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public void clearMessages() {
        successLoginLiveData.setValue(null);
        successSignUpLiveData.setValue(null);
        errorLiveData.setValue(null);
    }
}
