package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.models.UserProgress;
import com.example.habittrackerrpg.models.XPProgress;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class UserRepository {
    private static final String TAG = "UserRepository";
    private final FirebaseAuth auth;
    private final StatisticsRepository statisticsRepository;
    private final MutableLiveData<User> userLiveData;
    private final MutableLiveData<String> successLoginLiveData;
    private final MutableLiveData<String> successSignUpLiveData;
    private final MutableLiveData<String> successPasswordUpdateLiveData;
    private final MutableLiveData<String> errorLiveData;
    private final MutableLiveData<String> errorUpdateLiveData;
    private final MutableLiveData<Boolean> updateUserLiveData;
    private final MutableLiveData<Boolean> userLevelUpdatedLiveData;
    private final FirebaseFirestore db;

    @Inject
    public UserRepository(StatisticsRepository statisticsRepository) {
        auth = FirebaseAuth.getInstance();
        userLiveData = new MutableLiveData<>();
        successLoginLiveData = new MutableLiveData<>();
        successSignUpLiveData = new MutableLiveData<>();
        successPasswordUpdateLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
        errorUpdateLiveData = new MutableLiveData<>();
        updateUserLiveData = new MutableLiveData<>();
        db = FirebaseFirestore.getInstance();
        this.statisticsRepository = statisticsRepository;
        userLevelUpdatedLiveData = new MutableLiveData<>();
    }

    public void updateUserXp(int additionalXpForDifficulty, int additionalXpForPriority) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("No authenticated user.");
            return;
        }
        String uid = fUser.getUid();

        db.collection("users").document(uid).get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (task.getResult() != null && task.getResult().exists()) {
                    User user = task.getResult().toObject(User.class);
                    if (user != null) {
                        UserProgress progress = new UserProgress(user.getLevel(), user.getXP(), user.getPP(), user.getTitle());
                        int additionalDifficultyXPCalculated = progress.calculateNewDifficultyForTask(additionalXpForDifficulty);
                        int additionalPriorityXPCalculated = progress.calculateNewPriorityForTask(additionalXpForPriority);
                        int additionalXp = additionalDifficultyXPCalculated + additionalPriorityXPCalculated;
                        progress.addXp(additionalXp);
                        int oldLevel = user.getLevel();

                        user.setXP(progress.getXp());
                        user.setPP(progress.getPp());
                        user.setLevel(progress.getLevel());
                        user.setTitle(progress.getTitle());

                        db.collection("users").document(uid).set(user).addOnCompleteListener(updateTask -> {
                            if (updateTask.isSuccessful()) {
                                userLiveData.setValue(user);
                                updateUserLiveData.setValue(true);
                                if (user.getLevel() > oldLevel) {
                                    userLevelUpdatedLiveData.setValue(true);
                                }
                                Log.d(TAG, "User XP updated successfully. Added XP: " + additionalXp);
                                statisticsRepository.updateUserXPProgress(new XPProgress(uid, additionalXp));
                            } else {
                                Exception e = updateTask.getException();
                                errorLiveData.setValue("Error updating XP: " + (e != null ? e.getMessage() : "Unknown error"));
                            }
                        });
                    } else {
                        errorLiveData.setValue("Failed to parse user data.");
                    }
                } else {
                    errorLiveData.setValue("User data does not exist.");
                }
            } else {
                Exception e = task.getException();
                errorLiveData.setValue("Error fetching user data: " + (e != null ? e.getMessage() : "Unknown error"));
            }
        });
    }

    public void updateUserCoins(int additionalCoins) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("No authenticated user.");
            return;
        }
        String uid = fUser.getUid();

        db.collection("users").document(uid).get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (task.getResult() != null && task.getResult().exists()) {
                    User user = task.getResult().toObject(User.class);
                    if (user != null) {
                        int newCoins = user.getCoins() + additionalCoins;
                        user.setCoins(newCoins);

                        db.collection("users").document(uid).set(user).addOnCompleteListener(updateTask -> {
                            if (updateTask.isSuccessful()) {
                                userLiveData.setValue(user);
                                updateUserLiveData.setValue(true);
                                Log.d(TAG, "User coins updated successfully. Added Coins: " + newCoins);
                            } else {
                                Exception e = updateTask.getException();
                                errorLiveData.setValue("Error updating XP: " + (e != null ? e.getMessage() : "Unknown error"));
                            }
                        });
                    } else {
                        errorLiveData.setValue("Failed to parse user data.");
                    }
                } else {
                    errorLiveData.setValue("User data does not exist.");
                }
            } else {
                Exception e = task.getException();
                errorLiveData.setValue("Error fetching user data: " + (e != null ? e.getMessage() : "Unknown error"));
            }
        });
    }

    public void fetchCurrentUser() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            String email = fUser.getEmail();


            db.collection("users").document(uid).get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (task.getResult() != null && task.getResult().exists()) {
                        User user = task.getResult().toObject(User.class);
                        if (user != null) {
                            user.setUid(uid);
                            userLiveData.setValue(user);
                        } else {
                            errorLiveData.setValue("Failed to parse user data.");
                        }
                    } else {
                        errorLiveData.setValue("User data does not exist.");
                    }
                } else {
                    Exception e = task.getException();
                    errorLiveData.setValue("Error fetching user data: " + (e != null ? e.getMessage() : "Unknown error"));
                }
            });
        } else {
            errorLiveData.setValue("No authenticated user.");
        }
    }

    public void updatePassword(String oldPassword, String newPassword, String confirmNewPassword) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null || fUser.getEmail() == null) {
            errorUpdateLiveData.setValue("No authenticated user.");
            return;
        }
        if (oldPassword.isEmpty() || newPassword.isEmpty() || confirmNewPassword.isEmpty()) {
            errorUpdateLiveData.setValue("All password fields are required.");
            return;
        }
        if (!newPassword.equals(confirmNewPassword)) {
            errorUpdateLiveData.setValue("New passwords do not match.");
            return;
        }
        if (newPassword.length() < 6) {
            errorUpdateLiveData.setValue("New password must be at least 6 characters long.");
            return;
        }

        // Re-authenticate user
        auth.signInWithEmailAndPassword(fUser.getEmail(), oldPassword).addOnCompleteListener(authTask -> {
            if (authTask.isSuccessful()) {
                // Update password
                fUser.updatePassword(newPassword).addOnCompleteListener(updateTask -> {
                    if (updateTask.isSuccessful()) {
                        successPasswordUpdateLiveData.setValue("Password updated successfully.");
                    } else {
                        Exception e = updateTask.getException();
                        errorUpdateLiveData.setValue("Error updating password: " + (e != null ? e.getMessage() : "Unknown error"));
                    }
                });
            } else {
                Exception e = authTask.getException();
                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                    errorUpdateLiveData.setValue("Old password is incorrect.");
                } else {
                    errorUpdateLiveData.setValue("Error re-authenticating: " + (e != null ? e.getMessage() : "Unknown error"));
                }
            }
        });
    }

    public void login(String email, String password) {
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                FirebaseUser user = auth.getCurrentUser();
                if (user != null) {
                    if (user.isEmailVerified()) {
                        successLoginLiveData.setValue("Welcome " + user.getEmail() + "!");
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

        db.collection("users")
                .whereEqualTo("username", user.getUsername())
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        if (!task.getResult().isEmpty()) {
                            errorLiveData.setValue("Username is already taken.");
                        } else {
                            checkEmailAndSignUp(user, password);
                        }
                    } else {
                        Exception e = task.getException();
                        errorLiveData.setValue("Error checking username: " + (e != null ? e.getMessage() : "Unknown error"));
                    }
                });
    }

    public void checkEmailAndSignUp(User user, String password) {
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
                                            saveUserDataToFirestore(user);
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
                                                deleteUser(user, password, existingUser, true);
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

    private void createNewUser(User user, String password) {
        auth.createUserWithEmailAndPassword(Objects.requireNonNull(user.getEmail()), Objects.requireNonNull(password)).addOnCompleteListener(task_save -> {
            if (task_save.isSuccessful()) {
                FirebaseUser fUser = auth.getCurrentUser();
                if (fUser != null) {
                    // Šalje email za verifikaciju
                    fUser.sendEmailVerification()
                            .addOnCompleteListener(verificationTask -> {
                                if (verificationTask.isSuccessful()) {
                                    saveUserDataToFirestore(user);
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

    private void deleteUser(User user, String password, FirebaseUser fUser, boolean saveUserAfterDelete) {
        fUser.delete().addOnCompleteListener(deleteTask -> {
            if (deleteTask.isSuccessful()) {
                Log.d(TAG, "Auth nalog obrisan zbog neuspešnog Firestore write");
                if (saveUserAfterDelete) {
                    createNewUser(user, password);
                }
            } else {
                Log.e(TAG, "Greška pri brisanju Auth naloga", deleteTask.getException());
                errorLiveData.setValue("Error deleting user.");
            }
        });
    }

    private void saveUserDataToFirestore(User user) {
        FirebaseUser fUser = FirebaseAuth.getInstance().getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("Error: User not saved in auth base.");
            return;
        }
        String uid = fUser.getUid(); // ovo mora da bude document ID
        user.setUid(uid);

        // Add a new document with a generated ID
        db.collection("users")
                .document(uid)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "DocumentSnapshot successfully written with UID: " + uid);
                    successSignUpLiveData.setValue("Registration successful. Please verify your email.");
                })
                .addOnFailureListener(e -> {
                    deleteUser(user, "", fUser, false);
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
        if (user.getAvatar().isBlank()) {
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

    public LiveData<String> getSuccessPasswordUpdateLiveData() {
        return successPasswordUpdateLiveData;
    }

    public LiveData<String> getErrorUpdateLiveData() {
        return errorUpdateLiveData;
    }

    public LiveData<Boolean> getUpdateUserLiveData() {
        return updateUserLiveData;
    }

    public LiveData<Boolean> getUserLevelUpdatedLiveData() {
        return userLevelUpdatedLiveData;
    }
}
