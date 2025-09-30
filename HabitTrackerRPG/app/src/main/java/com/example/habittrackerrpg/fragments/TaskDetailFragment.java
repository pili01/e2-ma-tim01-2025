package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class TaskDetailFragment extends Fragment {
    
    private static final String ARG_TASK_ID = "task_id";
    
    private TaskViewModel taskViewModel;
    private AuthViewModel authViewModel;
    private Task currentTask;
    
    private TextView textViewTaskName;
    private TextView textViewDescription;
    private TextView textViewDifficulty;
    private TextView textViewPriority;
    private TextView textViewStatus;
    private TextView textViewCreatedAt;
    private TextView textViewFinishDate;
    private TextView textViewExecutionTime;
    private TextView textViewXpValue;
    
    private Button buttonComplete;
    private Button buttonCancel;
    private Button buttonPause;
    private Button buttonActive;
    private Button buttonEdit;
    private Button buttonDelete;
    
    public static TaskDetailFragment newInstance(int taskId) {
        TaskDetailFragment fragment = new TaskDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TASK_ID, taskId);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_detail, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize ViewModels
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        
        // Initialize views
        initViews(view);
        
        // Load task
        loadTask();
        
        // Setup buttons
        setupButtons();
    }
    
    private void initViews(View view) {
        textViewTaskName = view.findViewById(R.id.textViewTaskName);
        textViewDescription = view.findViewById(R.id.textViewDescription);
        textViewDifficulty = view.findViewById(R.id.textViewDifficulty);
        textViewPriority = view.findViewById(R.id.textViewPriority);
        textViewStatus = view.findViewById(R.id.textViewStatus);
        textViewCreatedAt = view.findViewById(R.id.textViewCreatedAt);
        textViewFinishDate = view.findViewById(R.id.textViewFinishDate);
        textViewExecutionTime = view.findViewById(R.id.textViewExecutionTime);
        textViewXpValue = view.findViewById(R.id.textViewXpValue);
        
        buttonComplete = view.findViewById(R.id.buttonComplete);
        buttonCancel = view.findViewById(R.id.buttonCancel);
        buttonPause = view.findViewById(R.id.buttonPause);
        buttonActive = view.findViewById(R.id.buttonActive);
        buttonEdit = view.findViewById(R.id.buttonEdit);
        buttonDelete = view.findViewById(R.id.buttonDelete);
    }
    
    private void loadTask() {
        Bundle args = getArguments();
        if (args != null) {
            int taskId = args.getInt(ARG_TASK_ID);
            
            taskViewModel.getTaskById(taskId).observe(getViewLifecycleOwner(), task -> {
                if (task != null) {
                    currentTask = task;
                    updateUI();
                } else {
                    Toast.makeText(requireContext(), "Zadatak nije pronađen", Toast.LENGTH_SHORT).show();
                    requireActivity().onBackPressed();
                }
            });
        }
    }
    
    private void updateUI() {
        if (currentTask == null) return;
        
        // Set basic info
        textViewTaskName.setText(currentTask.getName());
        
        if (currentTask.getDescription() != null && !currentTask.getDescription().isEmpty()) {
            textViewDescription.setText(currentTask.getDescription());
            textViewDescription.setVisibility(View.VISIBLE);
        } else {
            textViewDescription.setVisibility(View.GONE);
        }
        
        // Set difficulty
        textViewDifficulty.setText(getDifficultyText(currentTask.getDifficulty()));
        textViewDifficulty.setTextColor(getDifficultyColor(currentTask.getDifficulty()));
        
        // Set priority
        textViewPriority.setText(getPriorityText(currentTask.getPriority()));
        textViewPriority.setTextColor(getPriorityColor(currentTask.getPriority()));
        
        // Set status
        textViewStatus.setText(getStatusText(currentTask.getStatus()));
        textViewStatus.setTextColor(getStatusColor(currentTask.getStatus()));
        
        // Set dates
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        textViewCreatedAt.setText("Kreiran: " + sdf.format(new Date(currentTask.getCreatedAt())));
        
        if (currentTask.isRecurring()) {
            textViewFinishDate.setText("Početak: " + sdf.format(new Date(currentTask.getStartDate())));
        } else {
            textViewFinishDate.setText("Rok: " + sdf.format(new Date(currentTask.getFinishDate())));
        }
        
        // Set execution time
        textViewExecutionTime.setText("Vreme izvršenja: " + currentTask.getExecutionTime());
        
        // Set XP value
        textViewXpValue.setText("XP: " + currentTask.getActualXpValue());
        
        // Setup buttons
        setupStatusButtons();
    }
    
    private void setupButtons() {
        buttonComplete.setOnClickListener(v -> completeTask());
        buttonCancel.setOnClickListener(v -> cancelTask());
        buttonPause.setOnClickListener(v -> pauseTask());
        buttonActive.setOnClickListener(v -> activateTask());
        buttonEdit.setOnClickListener(v -> editTask());
        buttonDelete.setOnClickListener(v -> deleteTask());
    }
    
    private void setupStatusButtons() {
        if (currentTask == null) return;
        
        // Import TaskStatusValidator
        com.example.habittrackerrpg.utils.TaskStatusValidator.StatusChangeOptions options = 
            com.example.habittrackerrpg.utils.TaskStatusValidator.getAvailableStatusChanges(currentTask);
        
        // Show/hide buttons based on available options
        buttonComplete.setVisibility(options.canComplete ? View.VISIBLE : View.GONE);
        buttonCancel.setVisibility(options.canCancel ? View.VISIBLE : View.GONE);
        buttonPause.setVisibility(options.canPause ? View.VISIBLE : View.GONE);
        buttonActive.setVisibility(options.canActivate ? View.VISIBLE : View.GONE);
        
        // Check if task can be edited
        com.example.habittrackerrpg.utils.TaskStatusValidator.ValidationResult editResult = 
            com.example.habittrackerrpg.utils.TaskStatusValidator.canEditTask(currentTask);
        buttonEdit.setVisibility(editResult.isValid() ? View.VISIBLE : View.GONE);
        
        // Check if task can be deleted (not completed, incomplete, or cancelled)
        boolean canDelete = currentTask.getStatus() != com.example.habittrackerrpg.enums.TaskStatus.COMPLETED &&
                          currentTask.getStatus() != com.example.habittrackerrpg.enums.TaskStatus.INCOMPLETE &&
                          currentTask.getStatus() != com.example.habittrackerrpg.enums.TaskStatus.CANCELLED;
        buttonDelete.setVisibility(canDelete ? View.VISIBLE : View.GONE);
    }
    
    private void completeTask() {
        if (currentTask == null) return;
        
        User currentUser = authViewModel.getCurrentUser().getValue();
        if (currentUser != null) {
            taskViewModel.completeTask(currentTask, currentUser.getLevel()).observe(getViewLifecycleOwner(), success -> {
                if (success != null && success) {
                    Toast.makeText(requireContext(), "Zadatak označen kao završen!", Toast.LENGTH_SHORT).show();
                    updateUI();
            } else {
                Toast.makeText(requireContext(), "Greška pri označavanju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
        }
    }
    
    private void cancelTask() {
        if (currentTask == null) return;
        
        taskViewModel.cancelTask(currentTask).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Toast.makeText(requireContext(), "Zadatak otkazan!", Toast.LENGTH_SHORT).show();
                updateUI();
            } else {
                Toast.makeText(requireContext(), "Greška pri otkazivanju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void pauseTask() {
        if (currentTask == null) return;
        
        // Calculate remaining time until finishDate
        long currentTime = System.currentTimeMillis();
        long remainingTime = currentTask.getFinishDate() - currentTime;
        
        // If remaining time is negative, set to 0
        if (remainingTime < 0) {
            remainingTime = 0;
        }
        
        Log.d("TaskDetailFragment", "Pausing task with remaining time: " + remainingTime + " ms");
        
        taskViewModel.pauseTask(currentTask, remainingTime).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Toast.makeText(requireContext(), "Zadatak pauziran!", Toast.LENGTH_SHORT).show();
                updateUI();
            } else {
                Toast.makeText(requireContext(), "Greška pri pauziranju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void activateTask() {
        if (currentTask == null) return;
        
        taskViewModel.activateTask(currentTask).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Toast.makeText(requireContext(), "Zadatak aktiviran!", Toast.LENGTH_SHORT).show();
                updateUI();
            } else {
                Toast.makeText(requireContext(), "Greška pri aktiviranju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void editTask() {
        if (currentTask == null) return;
        
        // Navigate to EditTaskFragment
        EditTaskFragment editFragment = EditTaskFragment.newInstance(currentTask.getId());
        requireActivity().getSupportFragmentManager()
            .beginTransaction()
            .replace(R.id.fragmentContainer, editFragment)
            .addToBackStack(null)
            .commit();
    }
    
    private void deleteTask() {
        if (currentTask == null) return;
        
        // Show confirmation dialog
        new android.app.AlertDialog.Builder(requireContext())
            .setTitle("Brisanje zadatka")
            .setMessage("Da li ste sigurni da želite da obrišete zadatak \"" + currentTask.getName() + "\"?")
            .setPositiveButton("Obriši", (dialog, which) -> {
                // Delete task
                taskViewModel.deleteTask(currentTask).observe(getViewLifecycleOwner(), success -> {
                    if (success != null && success) {
                        Toast.makeText(requireContext(), "Zadatak je uspešno obrisan!", Toast.LENGTH_SHORT).show();
                        requireActivity().onBackPressed(); // Go back to previous screen
                    } else {
                        Toast.makeText(requireContext(), "Greška pri brisanju zadatka", Toast.LENGTH_SHORT).show();
                    }
                });
            })
            .setNegativeButton("Otkaži", null)
            .show();
    }
    
    // Helper methods for text and colors
    private String getDifficultyText(int difficulty) {
        switch (difficulty) {
            case 1: return "Veoma lak (1 XP)";
            case 2: return "Lak (3 XP)";
            case 3: return "Težak (7 XP)";
            case 4: return "Ekstremno težak (20 XP)";
            default: return "Nepoznato";
        }
    }
    
    private int getDifficultyColor(int difficulty) {
        switch (difficulty) {
            case 1: return 0xFF4CAF50; // Green
            case 2: return 0xFFFFEB3B; // Yellow
            case 3: return 0xFFFF9800; // Orange
            case 4: return 0xFFF44336; // Red
            default: return 0xFF9E9E9E; // Gray
        }
    }
    
    private String getPriorityText(int priority) {
        switch (priority) {
            case 1: return "Normalan (1 XP)";
            case 2: return "Važan (3 XP)";
            case 3: return "Ekstremno važan (10 XP)";
            case 4: return "Specijalan (100 XP)";
            default: return "Nepoznato";
        }
    }
    
    private int getPriorityColor(int priority) {
        switch (priority) {
            case 1: return 0xFF9E9E9E; // Gray
            case 2: return 0xFF2196F3; // Blue
            case 3: return 0xFF9C27B0; // Purple
            case 4: return 0xFFF44336; // Red
            default: return 0xFF9E9E9E; // Gray
        }
    }
    
    private String getStatusText(TaskStatus status) {
        switch (status) {
            case ACTIVE: return "Aktivan";
            case COMPLETED: return "Završen";
            case CANCELLED: return "Otkazan";
            case PAUSED: return "Pauziran";
            case INCOMPLETE: return "Neurađen";
            default: return "Nepoznato";
        }
    }
    
    private int getStatusColor(TaskStatus status) {
        switch (status) {
            case ACTIVE: return 0xFF4CAF50; // Green
            case COMPLETED: return 0xFF2196F3; // Blue
            case CANCELLED: return 0xFFF44336; // Red
            case PAUSED: return 0xFFFF9800; // Orange
            case INCOMPLETE: return 0xFF9E9E9E; // Gray
            default: return 0xFF9E9E9E; // Gray
        }
    }
}
