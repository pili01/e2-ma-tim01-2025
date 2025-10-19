package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.enums.EquipmentType;
import com.example.habittrackerrpg.models.Equipment;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.models.UserProgress;
import com.example.habittrackerrpg.models.XPProgress;
import com.example.habittrackerrpg.services.SpecialMissionService;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class UserRepository {
    private static final String TAG = "UserRepository";
    private final FirebaseAuth auth;
    private final StatisticsRepository statisticsRepository;
    private final MutableLiveData<User> currentUserLiveData;
    private final MutableLiveData<User> userProfileLiveData;
    private final MutableLiveData<String> successLoginLiveData;
    private final MutableLiveData<String> successSignUpLiveData;
    private final MutableLiveData<String> successPasswordUpdateLiveData;
    private final MutableLiveData<String> errorLiveData;
    private final MutableLiveData<String> errorUpdateLiveData;
    private final MutableLiveData<Boolean> updateUserLiveData;
    private final MutableLiveData<Boolean> userLevelUpdatedLiveData;
    private final MutableLiveData<List<Equipment>> userEquipmentLiveData;
    private final MutableLiveData<Boolean> userEquipmentUpdatedLiveData;
    private final MutableLiveData<String> repositoryMessageLiveData;
    private final MutableLiveData<Equipment> receivedEquipmentLiveData;
    private final FirebaseFirestore db;
    private final SpecialMissionService specialMissionService;
    private com.google.firebase.firestore.ListenerRegistration currentUserListener;

    @Inject
    public UserRepository(StatisticsRepository statisticsRepository, SpecialMissionService specialMissionService) {
        this.specialMissionService = specialMissionService;
        auth = FirebaseAuth.getInstance();
        currentUserLiveData = new MutableLiveData<>();
        userProfileLiveData = new MutableLiveData<>();
        successLoginLiveData = new MutableLiveData<>();
        successSignUpLiveData = new MutableLiveData<>();
        successPasswordUpdateLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
        errorUpdateLiveData = new MutableLiveData<>();
        updateUserLiveData = new MutableLiveData<>();
        db = FirebaseFirestore.getInstance();
        this.statisticsRepository = statisticsRepository;
        userLevelUpdatedLiveData = new MutableLiveData<>();
        userEquipmentLiveData = new MutableLiveData<>();
        userEquipmentUpdatedLiveData = new MutableLiveData<>();
        repositoryMessageLiveData = new MutableLiveData<>();
        receivedEquipmentLiveData = new MutableLiveData<>();

        // Setup real-time listener for current user
        setupCurrentUserListener();
    }

    // Token za notifikacije
    public void initializeFCMToken(String userId) {
        Log.d(TAG, "=== INITIALIZING FCM TOKEN ===");
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w(TAG, "Fetching FCM registration token failed", task.getException());
                        return;
                    }

                    // Get new FCM registration token
                    String token = task.getResult();
                    Log.d(TAG, "FCM Registration Token: " + token);
                    Log.d(TAG, "Token length: " + (token != null ? token.length() : "null"));

                    // Save token to Firestore for this user
                    saveFCMTokenToFirestore(userId, token);
                    Log.d(TAG, "=== FCM TOKEN INITIALIZATION COMPLETE ===");
                });
    }

    private void saveFCMTokenToFirestore(String userId, String token) {
        // First check if fcmTokens array exists, if not create it
        db.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Map<String, Object> userData = documentSnapshot.getData();
                        List<String> fcmTokens = new ArrayList<>();

                        // Get existing tokens or create new list
                        if (userData != null && userData.containsKey("fcmTokens")) {
                            Object existingTokens = userData.get("fcmTokens");
                            if (existingTokens instanceof List) {
                                fcmTokens.addAll((List<String>) existingTokens);
                            }
                        }

                        // Add new token if not already present
                        if (!fcmTokens.contains(token)) {
                            fcmTokens.add(token);

                            Map<String, Object> updates = new HashMap<>();
                            updates.put("fcmTokens", fcmTokens);

                            db.collection("users").document(userId)
                                    .update(updates)
                                    .addOnSuccessListener(aVoid -> {
                                        removeFCMTokenFromOtherUsers(userId, token);
                                        Log.d(TAG, "FCM token saved to Firestore for user: " + userId + ", total tokens: " + fcmTokens.size());
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error saving FCM token to Firestore", e);
                                    });
                        } else {
                            Log.d(TAG, "FCM token already exists for user: " + userId);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting user document for FCM token update", e);
                });
    }

    private void removeFCMTokenFromOtherUsers(String userId, String token) {
        db.collection("users").whereArrayContains("fcmTokens", token).get()
                .addOnSuccessListener(querySnapshot -> {
                    for (var document : querySnapshot.getDocuments()) {
                        String otherUserId = document.getId();
                        if (!Objects.equals(otherUserId, userId)) {
                            List<String> fcmTokens = (List<String>) document.get("fcmTokens");
                            if (fcmTokens != null && fcmTokens.contains(token)) {
                                fcmTokens.remove(token);
                                Map<String, Object> updates = new HashMap<>();
                                updates.put("fcmTokens", fcmTokens);
                                db.collection("users").document(otherUserId)
                                        .update(updates)
                                        .addOnSuccessListener(aVoid -> {
                                            Log.d(TAG, "Removed FCM token from other user: " + otherUserId);
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.e(TAG, "Error removing FCM token from other user", e);
                                        });
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error querying users for FCM token removal", e);
                });
    }

    private List<Equipment> getDefaultEquipmentList() {
        List<Equipment> defaultEquipment = new ArrayList<>();
        defaultEquipment.add(new Equipment(1, "Mali napitak", EquipmentType.POTION, 50, "Napitak za jednokratnu snagu koja povećava 20% PP", "potion1", 1));
        defaultEquipment.add(new Equipment(2, "Srednji napitak", EquipmentType.POTION, 70, "Napitak za jednokratnu snagu koja povećava 40% PP", "potion2", 1));
        defaultEquipment.add(new Equipment(3, "Veliki napitak", EquipmentType.POTION, 200, "Napitak za trajno povećanje snage od 5%", "potion3", -1));
        defaultEquipment.add(new Equipment(4, "Ekstra napitak", EquipmentType.POTION, 1000, "Napitak za trajno povećanje snage od 10%", "potion4", -1));
        defaultEquipment.add(new Equipment(5, "Rukavice", EquipmentType.CLOTHING, 60, "Rukavice za povećanje snage od 10%", "gloves", 2));
        defaultEquipment.add(new Equipment(6, "Štit", EquipmentType.CLOTHING, 60, "Štit za povećanje šanse uspešnog napada za 10%", "shield", 2));
        defaultEquipment.add(new Equipment(7, "Čizme", EquipmentType.CLOTHING, 80, "Čizme za šansu povećanja broja napada za 40% (korisnik može dobiti jedan dodatni napad po paru čizama)", "boots", 2));
        defaultEquipment.add(new Equipment(8, "Mač", EquipmentType.WEAPON, 60, "Mač za trajno povećanje snage od 5%", "sword", -1));
        defaultEquipment.add(new Equipment(9, "Luk i strijela", EquipmentType.WEAPON, 60, "Luk i strela za stalno povećanje procenta dobijenog novca za 5%", "bow", -1));
        return defaultEquipment;
    }

    private void addDefaultEquipment(String uid) {
        List<Equipment> defaultEquipment = getDefaultEquipmentList();

        WriteBatch batch = db.batch();

        for (Equipment item : defaultEquipment) {
            DocumentReference docRef = db.collection("users")
                    .document(uid)
                    .collection("equipment")
                    .document(item.getImageUrl());
            batch.set(docRef, item);
        }

        batch.commit()
                .addOnSuccessListener(aVoid -> Log.d("Firestore", "Default oprema dodata"))
                .addOnFailureListener(e -> Log.w("Firestore", "Greška pri dodavanju opreme", e));
    }

    public void getUserEquipment(String userId, Boolean all) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("No authenticated user.");
            return;
        }
        String uid = fUser.getUid();
        Query query = db.collection("users").document(userId).collection("equipment");
        if (!uid.equals(userId)) {
            query = query.whereGreaterThan("activatedQuantity", 0);
        } else if (!all) {
            query = query.whereGreaterThan("quantity", 0);
        }

        query.get().addOnCompleteListener(querySnapshot -> {
            if (querySnapshot.isSuccessful()) {
                List<Equipment> equipmentList = new ArrayList<>();
                for (var document : querySnapshot.getResult()) {
                    Equipment equipment = document.toObject(Equipment.class);
                    equipmentList.add(equipment);
                }
                userEquipmentLiveData.setValue(equipmentList);
            } else {
                Exception e = querySnapshot.getException();
                errorLiveData.setValue("Error fetching equipment data: " + (e != null ? e.getMessage() : "Unknown error"));
            }
        });
    }

    public void buyEquipment(Equipment equipment) {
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
                        if (user.getCoins() < equipment.getPrice()) {
                            errorLiveData.setValue("You don't have enough coins to buy this");
                            return;
                        }
                        updateUserEquipment(equipment, true);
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

    public void updateUserEquipment(Equipment equipment, Boolean buying) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("No authenticated user.");
            return;
        }
        String uid = fUser.getUid();

        db.collection("users").document(uid).collection("equipment").document(equipment.getImageUrl()).set(equipment).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (buying) {
                    updateUserCoins(-equipment.getPrice());

                    // SPECIAL MISSION LOGIC: Process shop purchase on main thread
                    processSpecialMissionShopPurchase(uid);
                }
                userEquipmentUpdatedLiveData.setValue(true);
            } else {
                Exception e = task.getException();
                errorLiveData.setValue("Error fetching equipment data: " + (e != null ? e.getMessage() : "Unknown error"));
            }
        });
    }

    // Process special mission shop purchase on main thread
    private void processSpecialMissionShopPurchase(String userId) {
        // Use main thread for LiveData operations
        android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        mainHandler.post(() -> {
            specialMissionService.processShopPurchase(userId);
            Log.d("UserRepository", "Special mission shop purchase processed for user: " + userId);
        });
    }

    public void rewardUserForDefeatingBoss(int coinsReward, boolean isVictory) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("No authenticated user.");
            return;
        }
        String uid = fUser.getUid();

        // Add coins
        updateUserCoins(coinsReward);

        // Equipment chance: 20% for victory, 10% for half reward
        double equipmentChance = isVictory ? 1.0 : 0.10;
        double chance = Math.random();
        Log.d("UserRepository", "Chance for equipment: " + chance + " (threshold: " + equipmentChance + ", isVictory: " + isVictory + ")");
        if (chance <= equipmentChance) {
            EquipmentType type = Math.random() <= 0.95 ? EquipmentType.CLOTHING : EquipmentType.WEAPON;
            Log.d("UserRepository", "Rewarding equipment of type: " + type.getDisplayName());
            Equipment equipment = getRandomEquipmentByType(type);
            if (equipment != null) {
                // Send equipment to UI first
                receivedEquipmentLiveData.setValue(equipment);

                // Then save to Firebase
                db.collection("users").document(uid).collection("equipment")
                        .document(equipment.getImageUrl())
                        .get()
                        .addOnSuccessListener(document -> {
                            Equipment userEquipment = document.toObject(Equipment.class);
                            if (userEquipment != null) {
                                repositoryMessageLiveData.setValue("You have received a " + equipment.getName() + "!");
                                userEquipment.setQuantity(userEquipment.getQuantity() + 1);
                                updateUserEquipment(userEquipment, false);
                            } else {
                                equipment.setQuantity(1);
                                updateUserEquipment(equipment, false);
                            }
                        });
            }
        }
    }

    public void removeUsedEquipmentFromUser() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser == null) {
            errorLiveData.setValue("No authenticated user.");
            return;
        }

        String uid = fUser.getUid();

        db.collection("users").document(uid).collection("equipment")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    WriteBatch batch = db.batch();
                    for (var document : querySnapshot.getDocuments()) {
                        Equipment equipment = document.toObject(Equipment.class);
                        if (equipment == null) continue;
                        int activated = equipment.getActivatedQuantity();
                        if (activated > 0 && equipment.getDuration() > 0) {
                            if (equipment.getType() == EquipmentType.CLOTHING) {
                                int halfUsed = equipment.getQuantityOfHalfUsed();
                                equipment.setQuantity(Math.max(0, equipment.getQuantity() - halfUsed));
                                int newHalfUsed = Math.max(0, activated - halfUsed);
                                equipment.setQuantityOfHalfUsed(newHalfUsed);
                            } else {
                                equipment.setQuantity(Math.max(0, equipment.getQuantity() - activated));
                            }
                            if (equipment.getType() == EquipmentType.CLOTHING) {
                                equipment.setActivatedQuantity(equipment.getQuantityOfHalfUsed());
                            } else if (equipment.getDuration() == 1) {
                                equipment.setActivatedQuantity(0);
                            }
                            DocumentReference docRef = document.getReference();
                            batch.set(docRef, equipment);
                        }
                    }
                    batch.commit()
                            .addOnSuccessListener(aVoid -> Log.d(TAG, "Used equipment removed"))
                            .addOnFailureListener(e -> Log.w(TAG, "Error removing used equipment", e));
                })
                .addOnFailureListener(e -> Log.d("UserRepository", "Error fetching equipment: " + e.getMessage()));
    }

    private Equipment getRandomEquipmentByType(EquipmentType type) {
        List<Equipment> equipmentsForSearch = getDefaultEquipmentList();
        equipmentsForSearch = equipmentsForSearch.stream().filter(e -> e.getType() == type).collect(Collectors.toList());

        if (equipmentsForSearch.isEmpty()) return null;
        int idx = (int) (Math.random() * equipmentsForSearch.size());
        return equipmentsForSearch.get(idx);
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
                                currentUserLiveData.setValue(user);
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
//                                userLiveData.setValue(user);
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
                            currentUserLiveData.setValue(user);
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

    public void fetchUserById(String userId) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {

            db.collection("users").document(userId).get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (task.getResult() != null && task.getResult().exists()) {
                        User user = task.getResult().toObject(User.class);
                        if (user != null) {
                            user.setUid(userId);
                            userProfileLiveData.setValue(user);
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
                    addDefaultEquipment(uid);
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

    public MutableLiveData<User> getCurrentUserLiveData() {
        return currentUserLiveData;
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
        userProfileLiveData.setValue(null);
    }

    public LiveData<String> getSuccessPasswordUpdateLiveData() {
        return successPasswordUpdateLiveData;
    }

    public LiveData<String> getErrorUpdateLiveData() {
        return errorUpdateLiveData;
    }

    public MutableLiveData<Boolean> getUpdateUserLiveData() {
        return updateUserLiveData;
    }

    public LiveData<Boolean> getUserLevelUpdatedLiveData() {
        return userLevelUpdatedLiveData;
    }

    public LiveData<List<Equipment>> getUserEquipmentLiveData() {
        return userEquipmentLiveData;
    }

    public LiveData<Boolean> getUserEquipmentUpdatedLiveData() {
        return userEquipmentUpdatedLiveData;
    }

    public LiveData<User> getUserProfileLiveData() {
        return userProfileLiveData;
    }

    public LiveData<String> getRepositoryMessageLiveData() {
        return repositoryMessageLiveData;
    }

    public LiveData<Equipment> getReceivedEquipmentLiveData() {
        return receivedEquipmentLiveData;
    }

    public void resetValues() {
        successLoginLiveData.setValue(null);
        successSignUpLiveData.setValue(null);
        errorLiveData.setValue(null);
        errorUpdateLiveData.setValue(null);
        updateUserLiveData.setValue(false);
        userLevelUpdatedLiveData.setValue(false);
        userEquipmentUpdatedLiveData.setValue(false);
        repositoryMessageLiveData.setValue(null);
        receivedEquipmentLiveData.setValue(null);
    }

    private void setupCurrentUserListener() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();

            // Remove existing listener if any
            if (currentUserListener != null) {
                currentUserListener.remove();
            }

            // Setup real-time listener for current user
            currentUserListener = db.collection("users").document(uid)
                    .addSnapshotListener((documentSnapshot, e) -> {
                        if (e != null) {
                            Log.e(TAG, "Error listening to current user changes", e);
                            return;
                        }

                        if (documentSnapshot != null && documentSnapshot.exists()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (user != null) {
                                user.setUid(uid);
//                                currentUserLiveData.setValue(user);
                                updateUserLiveData.setValue(true);
                                Log.d(TAG, "Current user data updated via listener: " + user.getSpecialMissionBadges() + " badges");
                            }
                        }
                    });
        }
    }
}
