package com.example.habittrackerrpg.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.enums.RequestResponseStatus;
import com.example.habittrackerrpg.models.FriendRequest;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.repositories.FriendsRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class FriendsViewModel extends ViewModel {

    private final LiveData<List<FriendRequest>> requestsLiveData;
    private final LiveData<List<User>> searchLiveData;
    private final LiveData<List<User>> friendsLiveData;
    private final LiveData<RequestResponseStatus> requestSentToUserLiveData;
    private final LiveData<String> requestSentLiveData;
    private final LiveData<String> errorLiveData;
    private final FriendsRepository friendsRepository;

    @Inject
    public FriendsViewModel(FriendsRepository friendsRepository) {
        this.friendsRepository = friendsRepository;
        this.requestsLiveData = friendsRepository.getRequestsLiveData();
        this.searchLiveData = friendsRepository.getSearchLiveData();
        this.friendsLiveData = friendsRepository.getFriendsLiveData();
        this.requestSentLiveData = friendsRepository.getRequestSentLiveData();
        this.errorLiveData = friendsRepository.getErrorLiveData();
        this.requestSentToUserLiveData = friendsRepository.getRequestSentToUserLiveData();
    }

    public void searchUsers(String query) {
        friendsRepository.searchForUsers(query);
    }

    public void loadFriendRequests() {
        friendsRepository.fetchFriendRequests();
    }

    public void checkIfRequestSent(String toUserId) {
        friendsRepository.checkIfRequestPending(toUserId);
    }

    public void sendFriendRequest(String toUserId) {
        friendsRepository.sendFriendRequest(toUserId);
    }

    public void acceptFriendRequest(String requestId) {
        friendsRepository.acceptFriendRequest(requestId);
    }

    public void fetchFriends() {
        friendsRepository.fetchFriends();
    }

    public LiveData<List<FriendRequest>> getRequestsLiveData() {
        return requestsLiveData;
    }

    public LiveData<List<User>> getSearchLiveData() {
        return searchLiveData;
    }

    public LiveData<List<User>> getFriendsLiveData() {
        return friendsLiveData;
    }

    public LiveData<String> getRequestSentLiveData() {
        return requestSentLiveData;
    }

    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public LiveData<RequestResponseStatus> getRequestSentToUserLiveData() {
        return requestSentToUserLiveData;
    }

    public void clearMessages() {
        friendsRepository.clearMessages();
    }
}