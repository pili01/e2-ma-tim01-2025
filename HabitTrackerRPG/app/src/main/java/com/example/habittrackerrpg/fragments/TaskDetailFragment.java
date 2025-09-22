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
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.example.habittrackerrpg.utils.TaskStatusValidator;
import com.example.habittrackerrpg.utils.XpManager;
import androidx.appcompat.app.AlertDialog;

import dagger.hilt.android.AndroidEntryPoint;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@AndroidEntryPoint
public class TaskDetailFragment extends Fragment {
    
    private static final String ARG_TASK_ID = "task_id";
    
    private TaskViewModel taskViewModel;
    private Task currentTask;
    private int taskId;
    
    // Views
    private TextView textViewTaskName;
    private TextView textViewTaskDescription;
    private TextView textViewTaskCategory;
    private TextView textViewTaskDifficulty;
    private TextView textViewTaskPriority;
    private TextView textViewTaskStatus;
    private TextView textViewTaskCreatedAt;
    private TextView textViewTaskXpValue;
    private TextView textViewTaskRecurring;
    
    // Buttons
    private Button buttonMarkCompleted;
    private Button buttonMarkCancelled;
    private Button buttonMarkPaused;
    private Button buttonMarkActive;
    private Button buttonEditTask;
    private Button buttonDeleteTask;
    
    public static TaskDetailFragment newInstance(int taskId) {
        TaskDetailFragment fragment = new TaskDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TASK_ID, taskId);
        fragment.setArguments(args);
        return fragment;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            taskId = getArguments().getInt(ARG_TASK_ID);
        }
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_task_detail, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize ViewModel
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        
        // Initialize views
        initViews(view);
        
        // Setup buttons
        setupButtons();
        
        // Load task details
        loadTaskDetails();
    }
    
    private void initViews(View view) {
        textViewTaskName = view.findViewById(R.id.textViewTaskName);
        textViewTaskDescription = view.findViewById(R.id.textViewTaskDescription);
        textViewTaskCategory = view.findViewById(R.id.textViewTaskCategory);
        textViewTaskDifficulty = view.findViewById(R.id.textViewTaskDifficulty);
        textViewTaskPriority = view.findViewById(R.id.textViewTaskPriority);
        textViewTaskStatus = view.findViewById(R.id.textViewTaskStatus);
        textViewTaskCreatedAt = view.findViewById(R.id.textViewTaskCreatedAt);
        textViewTaskXpValue = view.findViewById(R.id.textViewTaskXpValue);
        textViewTaskRecurring = view.findViewById(R.id.textViewTaskRecurring);
        
        buttonMarkCompleted = view.findViewById(R.id.buttonMarkCompleted);
        buttonMarkCancelled = view.findViewById(R.id.buttonMarkCancelled);
        buttonMarkPaused = view.findViewById(R.id.buttonMarkPaused);
        buttonMarkActive = view.findViewById(R.id.buttonMarkActive);
        buttonEditTask = view.findViewById(R.id.buttonEditTask);
        buttonDeleteTask = view.findViewById(R.id.buttonDeleteTask);
    }
    
    private void setupButtons() {
        buttonMarkCompleted.setOnClickListener(v -> changeTaskStatus(TaskStatus.COMPLETED));
        buttonMarkCancelled.setOnClickListener(v -> changeTaskStatus(TaskStatus.CANCELLED));
        buttonMarkPaused.setOnClickListener(v -> changeTaskStatus(TaskStatus.PAUSED));
        buttonMarkActive.setOnClickListener(v -> changeTaskStatus(TaskStatus.ACTIVE));
        
        buttonEditTask.setOnClickListener(v -> {
            if (currentTask != null && canEditTask(currentTask)) {
                EditTaskFragment editFragment = EditTaskFragment.newInstance(currentTask.getId());
                requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, editFragment)
                    .addToBackStack(null)
                    .commit();
            } else {
                Toast.makeText(requireContext(), "Zadatak se ne može menjati", Toast.LENGTH_SHORT).show();
            }
        });
        
        buttonDeleteTask.setOnClickListener(v -> {
            if (currentTask != null && canDeleteTask(currentTask)) {
                showDeleteConfirmationDialog();
            } else {
                Toast.makeText(requireContext(), "Zadatak se ne može brisati", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void loadTaskDetails() {
        // Get task by ID
        taskViewModel.getTaskById(taskId).observe(getViewLifecycleOwner(), task -> {
            if (task != null) {
                currentTask = task;
                updateTaskDetails();
            } else {
                Toast.makeText(requireContext(), "Zadatak nije pronađen", Toast.LENGTH_SHORT).show();
                requireActivity().onBackPressed();
            }
        });
    }
    
    private void updateTaskDetails() {
        if (currentTask == null) return;
        
        textViewTaskName.setText(currentTask.getName());
        textViewTaskDescription.setText(currentTask.getDescription() != null ? 
            currentTask.getDescription() : "Nema opisa");
        textViewTaskCategory.setText("Kategorija ID: " + currentTask.getCategoryId());
        textViewTaskDifficulty.setText("Težina: " + currentTask.getDifficultyText());
        textViewTaskPriority.setText("Prioritet: " + currentTask.getPriorityText());
        textViewTaskStatus.setText("Status: " + getStatusText(currentTask.getStatus()));
        textViewTaskXpValue.setText("XP vrednost: " + currentTask.getXpValue());
        
        // Format creation date
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        textViewTaskCreatedAt.setText("Kreiran: " + sdf.format(new Date(currentTask.getCreatedAt())));
        
        // Show recurring info
        if (currentTask.isRecurring()) {
            textViewTaskRecurring.setText("Ponavljajući: " + currentTask.getRecurrenceInterval() + 
                " " + currentTask.getRecurrenceUnit());
        } else {
            textViewTaskRecurring.setText("Jednokratni zadatak");
        }
        
        // Update button visibility based on current status
        updateButtonVisibility();
    }
    
    private String getStatusText(TaskStatus status) {
        switch (status) {
            case ACTIVE: return "Aktivan";
            case COMPLETED: return "Završen";
            case CANCELLED: return "Otkazan";
            case PAUSED: return "Pauziran";
            case INCOMPLETE: return "Nezavršen";
            default: return "Nepoznato";
        }
    }
    
    private void updateButtonVisibility() {
        TaskStatus currentStatus = currentTask.getStatus();
        
        // Get available status changes
        TaskStatusValidator.StatusChangeOptions options = 
            TaskStatusValidator.getAvailableStatusChanges(currentTask);
        
        // Show/hide buttons based on available options
        buttonMarkCompleted.setVisibility(options.canComplete ? View.VISIBLE : View.GONE);
        buttonMarkCancelled.setVisibility(options.canCancel ? View.VISIBLE : View.GONE);
        buttonMarkPaused.setVisibility(options.canPause ? View.VISIBLE : View.GONE);
        buttonMarkActive.setVisibility(options.canActivate ? View.VISIBLE : View.GONE);
        
        // Update button texts based on current status
        if (currentTask.getStatus() == TaskStatus.PAUSED) {
            buttonMarkActive.setText("Aktiviraj zadatak");
        } else {
            buttonMarkActive.setText("Označi kao aktivan");
        }
    }
    
    private void changeTaskStatus(TaskStatus newStatus) {
        if (currentTask == null) return;
        
        // Validate status change
        TaskStatusValidator.ValidationResult validation = validateStatusChange(newStatus);
        if (!validation.isValid()) {
            Toast.makeText(requireContext(), validation.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Handle XP for completed tasks
        if (newStatus == TaskStatus.COMPLETED) {
            boolean xpAwarded = XpManager.awardXpForTask(requireContext(), currentTask);
            if (xpAwarded) {
                int xpGained = currentTask.getXpValue();
                Toast.makeText(requireContext(), 
                    "Zadatak označen kao urađen! Osvojili ste " + xpGained + " XP!", 
                    Toast.LENGTH_LONG).show();
            }
        } else if (currentTask.getStatus() == TaskStatus.COMPLETED && newStatus != TaskStatus.COMPLETED) {
            // Remove XP if uncompleting a task
            XpManager.removeXpForTask(requireContext(), currentTask);
        }
        
        currentTask.setStatus(newStatus);
        
        taskViewModel.updateTask(currentTask).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                String statusText = getStatusText(newStatus);
                Toast.makeText(requireContext(), "Zadatak označen kao: " + statusText, Toast.LENGTH_SHORT).show();
                updateTaskDetails();
            } else {
                Toast.makeText(requireContext(), "Greška pri promeni statusa", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private TaskStatusValidator.ValidationResult validateStatusChange(TaskStatus newStatus) {
        switch (newStatus) {
            case COMPLETED:
                return TaskStatusValidator.canMarkAsCompleted(currentTask);
            case CANCELLED:
                return TaskStatusValidator.canMarkAsCancelled(currentTask);
            case PAUSED:
                return TaskStatusValidator.canMarkAsPaused(currentTask);
            case ACTIVE:
                return TaskStatusValidator.canMarkAsActive(currentTask);
            default:
                return new TaskStatusValidator.ValidationResult(false, "Nepoznat status");
        }
    }
    
    private boolean canEditTask(Task task) {
        // Cannot edit completed, cancelled, or incomplete tasks
        if (task.getStatus() == TaskStatus.COMPLETED || 
            task.getStatus() == TaskStatus.CANCELLED || 
            task.getStatus() == TaskStatus.INCOMPLETE) {
            return false;
        }
        
        // For recurring tasks, can only edit future occurrences
        if (task.isRecurring()) {
            long currentTime = System.currentTimeMillis();
            return currentTime < task.getStartDate();
        }
        
        return true;
    }
    
    private boolean canDeleteTask(Task task) {
        // Cannot delete completed or incomplete tasks
        return task.getStatus() != TaskStatus.COMPLETED && 
               task.getStatus() != TaskStatus.INCOMPLETE;
    }
    
    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(requireContext())
            .setTitle("Brisanje zadatka")
            .setMessage("Da li ste sigurni da želite da obrišete zadatak \"" + currentTask.getName() + "\"?")
            .setPositiveButton("Obriši", (dialog, which) -> deleteTask())
            .setNegativeButton("Otkaži", null)
            .show();
    }
    
    private void deleteTask() {
        if (currentTask == null) return;
        
        taskViewModel.deleteTask(currentTask).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Toast.makeText(requireContext(), "Zadatak je uspešno obrisan!", Toast.LENGTH_SHORT).show();
                requireActivity().onBackPressed();
            } else {
                Toast.makeText(requireContext(), "Greška pri brisanju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
