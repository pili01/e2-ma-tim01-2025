package com.example.habittrackerrpg.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.models.Alliance;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.repositories.AllianceRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AllianceViewModel extends ViewModel {
    private final AllianceRepository allianceRepository;
    private final MutableLiveData<Alliance> allianceLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> invitedUserLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<User>> allianceMembersLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> allianceActionFinished = new MutableLiveData<>();
    private final MutableLiveData<List<User>> searchResultsLiveData = new MutableLiveData<>();
    private final LiveData<Boolean> allianceCreatedLiveData;
    private final LiveData<String> errorLiveData;

    @Inject
    public AllianceViewModel(AllianceRepository allianceRepository) {
        this.allianceRepository = allianceRepository;
        this.errorLiveData = allianceRepository.getErrorLiveData();
        this.allianceCreatedLiveData = allianceRepository.getAllianceCreatedLiveData();
    }

    public LiveData<Alliance> getAllianceLiveData() {
        return allianceLiveData;
    }

    public LiveData<List<User>> getAllianceMembersLiveData() {
        return allianceMembersLiveData;
    }

    public LiveData<List<User>> getSearchResultsLiveData() {
        return searchResultsLiveData;
    }

    public void fetchAlliance(String allianceId) {
        allianceRepository.getAlliance(allianceId, allianceLiveData::postValue);
    }

    public void fetchAllianceMembers(String allianceId) {
        allianceRepository.getAllianceMembers(allianceId, allianceMembersLiveData::postValue);
    }

    public void searchUsers(String query) {
        allianceRepository.searchUsers(query, searchResultsLiveData::postValue);
    }

    public void inviteToAlliance(String allianceId, String userId) {
        allianceRepository.inviteToAlliance(allianceId, userId, allianceActionFinished::postValue, invitedUserLiveData::postValue);
    }

    public void disbandAlliance(String allianceId) {
        allianceRepository.disbandAlliance(allianceId, allianceActionFinished::postValue);
    }

    public void leaveAlliance(String allianceId, String userId) {
        allianceRepository.leaveAlliance(allianceId, userId, allianceActionFinished::postValue);
    }

    public void createAlliance(String allianceId, String allianceName) {
        allianceRepository.createAlliance(allianceId, allianceName);
    }

    public LiveData<Boolean> getAllianceCreatedLiveData() {
        return allianceCreatedLiveData;
    }

    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public LiveData<String> getAllianceActionFinished() {
        return allianceActionFinished;
    }

    public LiveData<String> getInvitedUserLiveData() {
        return invitedUserLiveData;
    }

    public void clearMessages() {
        invitedUserLiveData.setValue(null);
        allianceLiveData.setValue(null);
        allianceActionFinished.setValue(null);
        searchResultsLiveData.setValue(null);
        allianceRepository.clearMessages();
    }

}

