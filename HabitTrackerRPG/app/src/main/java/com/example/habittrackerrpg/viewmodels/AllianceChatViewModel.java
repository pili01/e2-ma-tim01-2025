package com.example.habittrackerrpg.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.habittrackerrpg.models.AllianceMessage;
import com.example.habittrackerrpg.repositories.AllianceChatRepository;
import com.example.habittrackerrpg.services.SpecialMissionService;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AllianceChatViewModel extends ViewModel {
    private final AllianceChatRepository repository;
    private final SpecialMissionService specialMissionService;

    @Inject
    public AllianceChatViewModel(AllianceChatRepository repository, SpecialMissionService specialMissionService) {
        this.repository = repository;
        this.specialMissionService = specialMissionService;
    }

    public LiveData<List<AllianceMessage>> getMessages() {
        return repository.getMessagesLiveData();
    }

    public void start(String allianceId) {
        repository.listenForMessages(allianceId);
    }

    public void send(String allianceId, String senderId, String senderUsername, String text) {
        repository.sendMessage(allianceId, senderId, senderUsername, text);
        
        // Pozovi SpecialMissionService za HP damage
        specialMissionService.processAllianceMessage(senderId);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.detachListener();
    }
}


