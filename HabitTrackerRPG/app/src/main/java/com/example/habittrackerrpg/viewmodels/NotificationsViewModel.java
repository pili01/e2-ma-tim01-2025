package com.example.habittrackerrpg.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.enums.NotificationType;
import com.example.habittrackerrpg.models.Notification;
import com.example.habittrackerrpg.repositories.NotificationsRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class NotificationsViewModel extends ViewModel {
    private final NotificationsRepository notificationsRepository;
    private final LiveData<List<Notification>> notificationsLiveData;
    private final LiveData<String> errorLiveData;

    @Inject
    public NotificationsViewModel(NotificationsRepository notificationsRepository) {
        this.notificationsRepository = notificationsRepository;
        this.notificationsLiveData = notificationsRepository.getNotificationsLiveData();
        this.errorLiveData = notificationsRepository.getErrorLiveData();
    }

    public void sendNotification(String toUserId, String fromUsername, String message, NotificationType type) {
        notificationsRepository.sendNotification(toUserId, fromUsername, message, type);
    }

    public void fetchNotifications() {
        notificationsRepository.fetchNotifications();
    }

    public void markAsRead(String notificationId) {
        notificationsRepository.markAsRead(notificationId);
    }

    public LiveData<List<Notification>> getNotificationsLiveData() {
        return notificationsLiveData;
    }

    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }
}
