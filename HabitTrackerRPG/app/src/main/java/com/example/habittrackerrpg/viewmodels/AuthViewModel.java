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
import com.example.habittrackerrpg.models.Equipment;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.repositories.UserRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AuthViewModel extends ViewModel {
    private static final String TAG = "AuthViewModel";
    private final MutableLiveData<Boolean> isLoggedIn = new MutableLiveData<>();
    private final MutableLiveData<String> email = new MutableLiveData<>();
    private final MutableLiveData<String> username = new MutableLiveData<>();
    private final MutableLiveData<String> password = new MutableLiveData<>();
    private final MutableLiveData<String> confirmPassword = new MutableLiveData<>();
    private String selectedAvatar = "avatar_1";
    private final MutableLiveData<Fragment> currentFragment = new MutableLiveData<>(new LoginFragment());
    private final LiveData<String> successLoginLiveData;
    private final LiveData<String> successSignUpLiveData;
    private final LiveData<String> successPasswordUpdateLiveData;
    private final LiveData<String> errorLiveData;
    private final LiveData<String> errorUpdateLiveData;
    private final LiveData<User> currentUser;
    private final LiveData<Boolean> updateUserLiveData;
    private final UserRepository userRepository;
    private final LiveData<Boolean> userLevelUpdatedLiveData;
    private final LiveData<List<Equipment>> userEquipmentLiveData;
    private final LiveData<Boolean> userEquipmentUpdatedLiveData;
    private final LiveData<String> repositoryMessageLiveData;
    private final LiveData<Equipment> receivedEquipmentLiveData;

    @Inject
    public AuthViewModel(UserRepository userRepository) {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        isLoggedIn.setValue(auth.getCurrentUser() != null);
        this.userRepository = userRepository;
        successLoginLiveData = userRepository.getSuccessLoginLiveData();
        successSignUpLiveData = userRepository.getSuccessSignUpLiveData();
        successPasswordUpdateLiveData = userRepository.getSuccessPasswordUpdateLiveData();
        errorLiveData = userRepository.getErrorLiveData();
        errorUpdateLiveData = userRepository.getErrorUpdateLiveData();
        currentUser = userRepository.getUserLiveData();
        updateUserLiveData = userRepository.getUpdateUserLiveData();
        userLevelUpdatedLiveData = userRepository.getUserLevelUpdatedLiveData();
        userEquipmentLiveData = userRepository.getUserEquipmentLiveData();
        userEquipmentUpdatedLiveData = userRepository.getUserEquipmentUpdatedLiveData();
        repositoryMessageLiveData = userRepository.getRepositoryMessageLiveData();
        receivedEquipmentLiveData = userRepository.getReceivedEquipmentLiveData();
    }

    public void fetchCurrentUser() {
        userRepository.fetchCurrentUser();
    }

    public void fetchUserEquipment(String uid, Boolean all) {
        userRepository.getUserEquipment(uid, all);
    }

    public void buyEquipment(Equipment equipment) {
        userRepository.buyEquipment(equipment);
    }

    public void updateUserEquipment(Equipment equipment) {
        userRepository.updateUserEquipment(equipment, false);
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

    public String getSelectedAvatar() {
        return selectedAvatar;
    }

    public void setSelectedAvatar(String selectedAvatar) {
        this.selectedAvatar = selectedAvatar;
    }

    public LiveData<String> getSuccessLoginLiveData() {
        return successLoginLiveData;
    }

    public LiveData<String> getSuccessSignUpLiveData() {
        return successSignUpLiveData;
    }

    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    public void clearInputs() {
        email.setValue("");
        password.setValue("");
        confirmPassword.setValue("");
        username.setValue("");
        selectedAvatar = "avatar_1";
    }

    public void userLoggedIn() {
        isLoggedIn.setValue(true);
    }

    public void userLoggedOut() {
        isLoggedIn.setValue(false);
    }

    public void login() {
        userRepository.login(getEmail().getValue(), getPassword().getValue());
    }

    public void signUp() {
        userRepository.signUp(createUserFromData(), getPassword().getValue(), getConfirmPassword().getValue());
    }

    public void updatePassword(String oldPassword, String newPassword, String confirmNewPassword) {
        userRepository.updatePassword(oldPassword, newPassword, confirmNewPassword);
    }

    private User createUserFromData() {
        return new User(getUsername().getValue(), getEmail().getValue(), String.valueOf(getSelectedAvatar()));
    }

    public void clearMessages() {
        userRepository.clearMessages();
    }

    public LiveData<User> getCurrentUser() {
        return currentUser;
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

    public LiveData<List<Equipment>> getUserEquipmentLiveData() {
        return userEquipmentLiveData;
    }

    public LiveData<Boolean> getUserEquipmentUpdatedLiveData() {
        return userEquipmentUpdatedLiveData;
    }

    public LiveData<String> getRepositoryMessageLiveData() {
        return repositoryMessageLiveData;
    }

    public LiveData<Equipment> getReceivedEquipmentLiveData() {
        return receivedEquipmentLiveData;
    }

    public void resetValues() {
        userRepository.resetValues();
    }
}
