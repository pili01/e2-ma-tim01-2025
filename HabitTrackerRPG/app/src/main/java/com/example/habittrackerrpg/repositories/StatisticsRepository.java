package com.example.habittrackerrpg.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.habittrackerrpg.models.Statistic;
import com.example.habittrackerrpg.models.XPProgress;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class StatisticsRepository {
    private static final String TAG = "StatisticsRepository";
    private final FirebaseAuth auth;
    private final MutableLiveData<Statistic> statisticsLiveData;
    private final MutableLiveData<Map<String, Integer>> xpProgressLiveData;
    private final MutableLiveData<String> errorStatisticsLiveData;
    private final MutableLiveData<Map<String, Integer>> specialMissionsCountLiveData;
    private final FirebaseFirestore db;

    @Inject
    public StatisticsRepository() {
        auth = FirebaseAuth.getInstance();
        statisticsLiveData = new MutableLiveData<>();
        xpProgressLiveData = new MutableLiveData<>();
        errorStatisticsLiveData = new MutableLiveData<>();
        specialMissionsCountLiveData = new MutableLiveData<>();
        db = FirebaseFirestore.getInstance();
    }

    public void fetchStatisticsData() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();


            db.collection("statistics").document(uid).get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (task.getResult() != null && task.getResult().exists()) {
                        Statistic statistic = task.getResult().toObject(Statistic.class);
                        if (statistic != null) {
                            statisticsLiveData.setValue(prepareUserStatistics(statistic));
                        } else {
                            statisticsLiveData.setValue(new Statistic(""));
                        }
                    } else {
                        statisticsLiveData.setValue(new Statistic(""));
                    }
                } else {
                    Exception e = task.getException();
                    errorStatisticsLiveData.setValue("Error fetching statistic data: " + (e != null ? e.getMessage() : "Unknown error"));
                }
            });
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void getSpecialMissionsStatistics() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();

            db.collection("special_missions")
                    .whereArrayContains("memberIds", uid)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Map<String, Integer> missionCounts = new HashMap<>();
                            missionCounts.put("started", 0);
                            missionCounts.put("completed", 0);

                            if (task.getResult() != null && !task.getResult().isEmpty()) {
                                AtomicInteger finishedMissions = new AtomicInteger();
                                AtomicInteger startedMissions = new AtomicInteger();
                                task.getResult().forEach(document -> {
                                    Boolean completed = document.getBoolean("completed");
                                    if (completed != null && completed) {
                                        finishedMissions.getAndIncrement();
                                    }
                                    startedMissions.getAndIncrement();
                                });
                                missionCounts.put("started", startedMissions.get());
                                missionCounts.put("completed", finishedMissions.get());
                                specialMissionsCountLiveData.setValue(missionCounts);
                            } else {
                                specialMissionsCountLiveData.setValue(missionCounts);
                            }
                        } else {
                            Exception e = task.getException();
                            errorStatisticsLiveData.setValue("Error fetching special missions data: " + (e != null ? e.getMessage() : "Unknown error"));
                        }
                    });
        }
    }

    private Statistic prepareUserStatistics(Statistic statistic) {
        if (statistic == null) {
            return new Statistic("");
        }
        if (statistic.getLastTimeAppUsed() == null) {
            return new Statistic("");
        }
        if (statistic.getOldestTimeTaskCompleted() == null) {
            statistic.setNumberOfDaysWithoutTaskMissed(0);
        } else {
            LocalDate lastTaskCompleted = statistic.getOldestTimeTaskCompleted().toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate today = LocalDate.now();
            if (lastTaskCompleted.isBefore(today)) {
                long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(lastTaskCompleted, today);
                statistic.setNumberOfDaysWithoutTaskMissed((int) daysBetween);
            }
        }

        LocalDate lastUsed = statistic.getLastTimeAppUsed().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate today = LocalDate.now();
        if (statistic.getLastTimeAppUsed() == null || statistic.getNumberOfActiveDays() < 0 || lastUsed.isBefore(today.minusDays(1))) {
            statistic.setNumberOfActiveDays(0);
        }
        return statistic;
    }

    public void fetchXPProgressData() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();

            db.collection("xp_progress")
                    .whereEqualTo("userId", uid)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            if (task.getResult() != null && !task.getResult().isEmpty()) {
                                List<XPProgress> xpProgressList = task.getResult().toObjects(XPProgress.class);
                                xpProgressLiveData.setValue(summarizeXpByDay(xpProgressList));
                            } else {
                                xpProgressLiveData.setValue(new HashMap<>());
                            }
                        } else {
                            Exception e = task.getException();
                            errorStatisticsLiveData.setValue("Error fetching XP progress data: " + (e != null ? e.getMessage() : "Unknown error"));
                        }
                    });
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void updateUserActivityStatus() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();


            db.collection("statistics").document(uid).get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (task.getResult() != null && task.getResult().exists()) {
                        Statistic statistic = task.getResult().toObject(Statistic.class);
                        if (statistic != null) {
                            LocalDate lastUsed = statistic.getLastTimeAppUsed().toInstant()
                                    .atZone(ZoneId.systemDefault()).toLocalDate();
                            LocalDate today = LocalDate.now();
                            if (statistic.getLastTimeAppUsed() != null && statistic.getNumberOfActiveDays() > -1 && !lastUsed.isBefore(today.minusDays(1))) {
                                if (!lastUsed.isEqual(today)) {
                                    statistic.setNumberOfActiveDays(statistic.getNumberOfActiveDays() + 1);
                                }
                            } else {
                                statistic.setNumberOfActiveDays(0);
                            }
                            updateUserStatisticsAboutLastActivity(statistic);
                        } else {
                            updateUserStatisticsAboutLastActivity(new Statistic());
                        }
                    } else {
                        updateUserStatisticsAboutLastActivity(new Statistic());
                    }
                } else {
                    Exception e = task.getException();
                    errorStatisticsLiveData.setValue("Error fetching statistic data: " + (e != null ? e.getMessage() : "Unknown error"));
                }
            });
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void updateUserStatisticsAboutLastActivity(Statistic statistic) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            statistic.setUserId(uid);
            statistic.setLastTimeAppUsed(new java.util.Date(System.currentTimeMillis()));

            db.collection("statistics").document(uid).set(statistic)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "User last activity time updated successfully"))
                    .addOnFailureListener(e -> Log.w(TAG, "Error updating user last activity time", e));
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void markTaskAsUncompleted() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            db.collection("statistics").document(uid).get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (task.getResult() != null && task.getResult().exists()) {
                        Statistic statistic = task.getResult().toObject(Statistic.class);
                        updateUserStatisticsAboutTaskCompletion(Objects.requireNonNullElseGet(statistic, () -> new Statistic(uid)));
                    } else {
                        updateUserStatisticsAboutTaskCompletion(new Statistic(uid));
                    }
                } else {
                    Exception e = task.getException();
                    errorStatisticsLiveData.setValue("Error fetching statistic data: " + (e != null ? e.getMessage() : "Unknown error"));
                }
            });
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void markTaskAsCompleted() {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            db.collection("statistics").document(uid).get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    if (task.getResult() != null && task.getResult().exists()) {
                        Statistic statistic = task.getResult().toObject(Statistic.class);
                        updateUserStatisticsTaskCompleted(Objects.requireNonNullElseGet(statistic, () -> new Statistic(uid)));
                    } else {
                        updateUserStatisticsTaskCompleted(new Statistic(uid));
                    }
                } else {
                    Exception e = task.getException();
                    errorStatisticsLiveData.setValue("Error fetching statistic data: " + (e != null ? e.getMessage() : "Unknown error"));
                }
            });
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void updateUserStatisticsTaskCompleted(Statistic statistic) {
        if (statistic.getOldestTimeTaskCompleted() != null) {
            return;
        }
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            statistic.setUserId(uid);
            statistic.setOldestTimeTaskCompleted(new java.util.Date(System.currentTimeMillis()));

            db.collection("statistics").document(uid).set(statistic)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "User task completion statistics updated successfully"))
                    .addOnFailureListener(e -> Log.w(TAG, "Error updating user task completion statistics", e));
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void updateUserStatisticsAboutTaskCompletion(Statistic statistic) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            statistic.setUserId(uid);
            statistic.setOldestTimeTaskCompleted(null);

            db.collection("statistics").document(uid).set(statistic)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "User task completion statistics updated successfully"))
                    .addOnFailureListener(e -> Log.w(TAG, "Error updating user task completion statistics", e));
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public void updateUserXPProgress(XPProgress xpProgress) {
        FirebaseUser fUser = auth.getCurrentUser();
        if (fUser != null) {
            String uid = fUser.getUid();
            xpProgress.setUserId(uid);
            xpProgress.setDateUpdated(new java.util.Date(System.currentTimeMillis()));

            db.collection("xp_progress").document().set(xpProgress)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "User XP progress updated successfully"))
                    .addOnFailureListener(e -> Log.w(TAG, "Error updating user XP progress", e));
        } else {
            errorStatisticsLiveData.setValue("No authenticated user.");
        }
    }

    public Map<String, Integer> summarizeXpByDay(List<XPProgress> xpProgressList) {
        Map<String, Integer> xpByDay = new HashMap<>();
        LocalDate today = LocalDate.now();

        for (XPProgress xp : xpProgressList) {
            LocalDate date = xp.getDateUpdated().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if (!date.isBefore(today.minusDays(6)) && !date.isAfter(today)) {
                String dayName = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.getDefault());
                int current = xpByDay.getOrDefault(dayName, Integer.valueOf(0));
                xpByDay.put(dayName, current + xp.getCurrentXP());
            }
        }
        return xpByDay;
    }

    public void clearMessages() {
        statisticsLiveData.setValue(null);
        xpProgressLiveData.setValue(null);
        errorStatisticsLiveData.setValue(null);
    }

    public LiveData<Statistic> getStatisticsLiveData() {
        return statisticsLiveData;
    }

    public LiveData<Map<String, Integer>> getXpProgressLiveData() {
        return xpProgressLiveData;
    }

    public LiveData<String> getErrorStatisticsLiveData() {
        return errorStatisticsLiveData;
    }

    public LiveData<Map<String, Integer>> getSpecialMissionsCountLiveData() {
        return specialMissionsCountLiveData;
    }
}
