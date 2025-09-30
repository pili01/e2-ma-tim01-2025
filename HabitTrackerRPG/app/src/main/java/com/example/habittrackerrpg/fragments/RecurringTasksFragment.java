package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.adapters.TaskAdapter;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RecurringTasksFragment extends Fragment {

    private TaskViewModel taskViewModel;
    private AuthViewModel authViewModel;
    private RecyclerView recyclerViewTasks;
    private TaskAdapter taskAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_recurring_tasks, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize ViewModel
        taskViewModel = new ViewModelProvider(requireActivity()).get(TaskViewModel.class);
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        
        // Set current user ID (just store it, don't change existing logic)
        if (authViewModel.getCurrentUser().getValue() != null) {
            taskViewModel.setCurrentUserId(authViewModel.getCurrentUser().getValue().getUid());
        }
        
        // Observe user changes
        authViewModel.getCurrentUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                taskViewModel.setCurrentUserId(user.getUid());
            }
        });
        
        // Initialize views
        initViews(view);
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Observe recurring tasks
        observeRecurringTasks();
    }

    private void initViews(View view) {
        recyclerViewTasks = view.findViewById(R.id.recyclerViewRecurringTasks);
    }

    private void setupRecyclerView() {
        taskAdapter = new TaskAdapter(new TaskAdapter.OnTaskClickListener() {
            @Override
            public void onTaskClick(Task task) {
                // Navigate to task details
                navigateToTaskDetail(task);
            }

            @Override
            public void onTaskComplete(Task task) {
                User currentUser = authViewModel.getCurrentUser().getValue();
                if (currentUser != null) {
                    taskViewModel.completeTask(task, currentUser.getLevel()).observe(getViewLifecycleOwner(), success -> {
                        if (success != null && success) {
                            Toast.makeText(requireContext(), "Zadatak označen kao završen!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(requireContext(), "Greška pri označavanju zadatka", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }

            @Override
            public void onTaskCancel(Task task) {
                taskViewModel.cancelTask(task).observe(getViewLifecycleOwner(), success -> {
                    if (success != null && success) {
                        Toast.makeText(requireContext(), "Zadatak otkazan!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Greška pri otkazivanju zadatka", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            
            @Override
            public void onTaskPause(Task task) {
                // Calculate remaining time (finishDate - currentTime)
                long remainingTime = task.getFinishDate() - System.currentTimeMillis();
                taskViewModel.pauseTask(task, remainingTime).observe(getViewLifecycleOwner(), success -> {
                    if (success != null && success) {
                        Toast.makeText(requireContext(), "Zadatak pauziran!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Greška pri pauziranju zadatka", Toast.LENGTH_SHORT).show();
                    }
                });
            }
            
            @Override
            public void onTaskActive(Task task) {
                taskViewModel.activateTask(task).observe(getViewLifecycleOwner(), success -> {
                    if (success != null && success) {
                        Toast.makeText(requireContext(), "Zadatak aktiviran!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Greška pri aktiviranju zadatka", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });

        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerViewTasks.setAdapter(taskAdapter);
    }

    private void observeRecurringTasks() {
        android.util.Log.d("RecurringTasksFragment", "Observing recurring tasks");
        
        taskViewModel.getRecurringTasks().observe(getViewLifecycleOwner(), tasks -> {
            if (tasks != null) {
                android.util.Log.d("RecurringTasksFragment", "Received " + tasks.size() + " recurring tasks");
                for (Task task : tasks) {
                    android.util.Log.d("RecurringTasksFragment", "Task: " + task.getName() + ", isRecurring: " + task.isRecurring() + ", status: " + task.getStatus());
                }
                taskAdapter.updateTasks(tasks);
            }
        });
    }
    
    private void navigateToTaskDetail(Task task) {
        // Open task detail fragment
        TaskDetailFragment detailFragment = TaskDetailFragment.newInstance(task.getId());
        requireActivity().getSupportFragmentManager()
            .beginTransaction()
            .replace(R.id.fragmentContainer, detailFragment)
            .addToBackStack(null)
            .commit();
    }
}
