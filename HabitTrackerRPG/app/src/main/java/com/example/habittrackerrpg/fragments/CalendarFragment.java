package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

import dagger.hilt.android.AndroidEntryPoint;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@AndroidEntryPoint
public class CalendarFragment extends Fragment {
    
    private TaskViewModel taskViewModel;
    private AuthViewModel authViewModel;
    private CalendarView calendarView;
    private RecyclerView recyclerViewTasks;
    private TextView textViewSelectedDate;
    private TextView textViewNoTasks;
    
    private TaskAdapter taskAdapter;
    private List<Task> tasksForSelectedDate = new ArrayList<>();
    private long selectedDateMillis = System.currentTimeMillis();
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_calendar, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize ViewModel
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        
        // Set current user ID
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
        
        // Setup calendar
        setupCalendar();
        
        // Setup recycler view
        setupRecyclerView();
        
        // VAŽNO: Prvo učitaj kategorije, PA ONDA taskove
        // Inače taskovi se prikazuju pre nego što se kategorije učitaju
        observeCategories();
        
        // Load tasks for today
        loadTasksForDate(selectedDateMillis);
    }
    
    private void initViews(View view) {
        calendarView = view.findViewById(R.id.calendarView);
        recyclerViewTasks = view.findViewById(R.id.recyclerViewTasks);
        textViewSelectedDate = view.findViewById(R.id.textViewSelectedDate);
        textViewNoTasks = view.findViewById(R.id.textViewNoTasks);
    }
    
    private void setupCalendar() {
        // Set date change listener
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            Calendar calendar = Calendar.getInstance();
            calendar.set(year, month, dayOfMonth);
            selectedDateMillis = calendar.getTimeInMillis();
            updateSelectedDateText();
            loadTasksForDate(selectedDateMillis);
        });
        
        // Set initial date
        updateSelectedDateText();
    }
    
    private void setupRecyclerView() {
        try {
            if (tasksForSelectedDate == null) {
                tasksForSelectedDate = new ArrayList<>();
            }
            
            taskAdapter = new TaskAdapter(tasksForSelectedDate, new OnTaskClickListener() {
                @Override
                public void onTaskClick(Task task) {
                    CalendarFragment.this.onTaskClick(task);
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
        } catch (Exception e) {
            Log.e("CalendarFragment", "Error setting up RecyclerView: " + e.getMessage());
        }
    }
    
    private void updateSelectedDateText() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        String dateText = sdf.format(new Date(selectedDateMillis));
        textViewSelectedDate.setText("Zadaci za " + dateText);
    }
    
    private void loadTasksForDate(long dateMillis) {
        try {
            if (taskViewModel == null) {
                Log.e("CalendarFragment", "TaskViewModel is null");
                return;
            }
            
            // Get all tasks for calendar (including past tasks)
            taskViewModel.getAllTasksForCalendar().observe(getViewLifecycleOwner(), allTasks -> {
                try {
                    if (allTasks != null) {
                        if (tasksForSelectedDate == null) {
                            tasksForSelectedDate = new ArrayList<>();
                        }
                        tasksForSelectedDate.clear();
                        
                        Calendar selectedCalendar = Calendar.getInstance();
                        selectedCalendar.setTimeInMillis(dateMillis);
                        
                        for (Task task : allTasks) {
                            if (task != null && isTaskForDate(task, selectedCalendar)) {
                                tasksForSelectedDate.add(task);
                            }
                        }
                        
                        updateTaskList();
                    } else {
                        Log.d("CalendarFragment", "All tasks is null");
                        if (tasksForSelectedDate != null) {
                            tasksForSelectedDate.clear();
                        }
                        updateTaskList();
                    }
                } catch (Exception e) {
                    Log.e("CalendarFragment", "Error in loadTasksForDate observer: " + e.getMessage());
                }
            });
        } catch (Exception e) {
            Log.e("CalendarFragment", "Error in loadTasksForDate: " + e.getMessage());
        }
    }
    
    private boolean isTaskForDate(Task task, Calendar selectedCalendar) {
        // For non-recurring tasks, check if task finishDate matches selected date
        if (!task.isRecurring()) {
            Calendar taskCalendar = Calendar.getInstance();
            taskCalendar.setTimeInMillis(task.getFinishDate());
            return isSameDay(taskCalendar, selectedCalendar);
        }
        
        // For recurring tasks, check if task startDate matches selected date
        Calendar taskCalendar = Calendar.getInstance();
        taskCalendar.setTimeInMillis(task.getStartDate());
        return isSameDay(taskCalendar, selectedCalendar);
    }
    
    
    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
    
    private void updateTaskList() {
        try {
            if (taskAdapter != null) {
                taskAdapter.notifyDataSetChanged();
            }
            
            if (tasksForSelectedDate == null || tasksForSelectedDate.isEmpty()) {
                if (textViewNoTasks != null) {
                    textViewNoTasks.setVisibility(View.VISIBLE);
                }
                if (recyclerViewTasks != null) {
                    recyclerViewTasks.setVisibility(View.GONE);
                }
            } else {
                if (textViewNoTasks != null) {
                    textViewNoTasks.setVisibility(View.GONE);
                }
                if (recyclerViewTasks != null) {
                    recyclerViewTasks.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception e) {
            Log.e("CalendarFragment", "Error in updateTaskList: " + e.getMessage());
        }
    }
    
    private void observeCategories() {
        taskViewModel.getCategories().observe(getViewLifecycleOwner(), categories -> {
            Log.d("CalendarFragment", "Categories loaded: " + (categories != null ? categories.size() : "null"));
            if (categories != null) {
                for (TaskCategory category : categories) {
                    Log.d("CalendarFragment", "Category: " + category.getName() + " (ID: " + category.getId() + ", Color: " + category.getColor() + ")");
                }
                // Refresh task list to apply colors
                updateTaskList();
            }
        });
    }
    
    private void onTaskClick(Task task) {
        // Open task detail fragment
        TaskDetailFragment detailFragment = TaskDetailFragment.newInstance(task.getId());
        requireActivity().getSupportFragmentManager()
            .beginTransaction()
            .replace(R.id.fragmentContainer, detailFragment)
            .addToBackStack(null)
            .commit();
    }
    
    /**
     * Get category by ID (synchronous lookup)
     * VAŽNO: Koristi direktan query iz baze, ne filtrira po userId
     * Ovo omogućava prikaz kategorija koje pripadaju drugim korisnicima
     */
    private TaskCategory getCategoryById(int categoryId) {
        try {
            if (taskViewModel == null) {
                Log.e("CalendarFragment", "TaskViewModel is null");
                return null;
            }
            
            // Prvo pokušaj iz keširanih kategorija (brže)
            List<TaskCategory> categories = taskViewModel.getCategories().getValue();
            if (categories != null) {
                for (TaskCategory category : categories) {
                    if (category != null && category.getId() == categoryId) {
                        Log.d("CalendarFragment", "Found category in cache: " + category.getName());
                        return category;
                    }
                }
            }
            
            // Ako nije u kešu, dobavi direktno iz baze (bez userId filtera)
            // NAPOMENA: Ovo je synchronous poziv, ali je OK jer se izvršava u UI thread-u za prikaz
            TaskCategory category = taskViewModel.getCategoryByIdDirectly(categoryId);
            if (category != null) {
                Log.d("CalendarFragment", "Found category in database: " + category.getName() + " (userId: " + category.getUserId() + ")");
                return category;
            }
            
            Log.w("CalendarFragment", "Category with ID " + categoryId + " not found anywhere");
        } catch (Exception e) {
            Log.e("CalendarFragment", "Error getting category by ID: " + e.getMessage());
        }
        return null; // Return null if category not found
    }
    
    // Interface for task click listener
    interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onTaskComplete(Task task);
        void onTaskCancel(Task task);
        void onTaskPause(Task task);
        void onTaskActive(Task task);
    }
    
    // Task adapter for recycler view
    private class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {
        
        private List<Task> tasks;
        private OnTaskClickListener listener;
        
        public TaskAdapter(List<Task> tasks, OnTaskClickListener listener) {
            this.tasks = tasks;
            this.listener = listener;
        }
        
        @NonNull
        @Override
        public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task_calendar, parent, false);
            return new TaskViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
            Task task = tasks.get(position);
            holder.bind(task);
        }
        
        @Override
        public int getItemCount() {
            return tasks.size();
        }
        
        class TaskViewHolder extends RecyclerView.ViewHolder {
            private TextView textViewTaskName;
            private TextView textViewTaskTime;
            private TextView textViewTaskCategory;
            private LinearLayout layoutTaskItem;
            private LinearLayout layoutStatusButtons;
            private Button buttonComplete;
            private Button buttonCancel;
            private Button buttonPause;
            private Button buttonActive;
            
            public TaskViewHolder(@NonNull View itemView) {
                super(itemView);
                textViewTaskName = itemView.findViewById(R.id.textViewTaskName);
                textViewTaskTime = itemView.findViewById(R.id.textViewTaskTime);
                textViewTaskCategory = itemView.findViewById(R.id.textViewTaskCategory);
                layoutTaskItem = itemView.findViewById(R.id.layoutTaskItem);
                layoutStatusButtons = itemView.findViewById(R.id.layoutStatusButtons);
                buttonComplete = itemView.findViewById(R.id.buttonComplete);
                buttonCancel = itemView.findViewById(R.id.buttonCancel);
                buttonPause = itemView.findViewById(R.id.buttonPause);
                buttonActive = itemView.findViewById(R.id.buttonActive);
                
                itemView.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onTaskClick(tasks.get(position));
                    }
                });
                
                // Status change button listeners
                buttonComplete.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onTaskComplete(tasks.get(position));
                    }
                });
                
                buttonCancel.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onTaskCancel(tasks.get(position));
                    }
                });
                
                buttonPause.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onTaskPause(tasks.get(position));
                    }
                });
                
                buttonActive.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onTaskActive(tasks.get(position));
                    }
                });
            }
            
        public void bind(Task task) {
            try {
                if (task == null) {
                    Log.e("CalendarFragment", "Task is null in bind method");
                    return;
                }
                
                // Set task name safely
                if (task.getName() != null) {
                    textViewTaskName.setText(task.getName());
                } else {
                    textViewTaskName.setText("Nepoznat zadatak");
                }
                
                // Get category and set name safely
                TaskCategory category = CalendarFragment.this.getCategoryById(task.getCategoryId());
                Log.d("CalendarFragment", "bind: task categoryId=" + task.getCategoryId() + ", category=" + (category != null ? category.getName() : "null"));
                
                if (category != null && category.getName() != null) {
                    textViewTaskCategory.setText("Kategorija: " + category.getName());
                    
                    // Set background color based on category color
                    try {
                        if (category.getColor() != null && !category.getColor().isEmpty()) {
                            int color = android.graphics.Color.parseColor(category.getColor());
                            Log.d("CalendarFragment", "Setting background color: " + category.getColor() + " -> " + color);
                            layoutTaskItem.setBackgroundColor(color);
                        } else {
                            Log.w("CalendarFragment", "Category color is null or empty, using green fallback");
                            layoutTaskItem.setBackgroundColor(0xFF4CAF50); // Green fallback
                        }
                    } catch (IllegalArgumentException e) {
                        Log.e("CalendarFragment", "Error parsing color: " + e.getMessage());
                        layoutTaskItem.setBackgroundColor(0xFF4CAF50); // Green fallback
                    }
                } else {
                    Log.w("CalendarFragment", "Category not found for task " + task.getName() + 
                           " with categoryId=" + task.getCategoryId() + 
                           ". Available categories: " + (taskViewModel.getCategories().getValue() != null ? 
                               taskViewModel.getCategories().getValue().size() : "null"));
                    textViewTaskCategory.setText("Kategorija: Nepoznata (ID: " + task.getCategoryId() + ")");
                    layoutTaskItem.setBackgroundColor(0xFF9E9E9E); // Gray fallback
                }
                
                // Set time based on task execution time (vremenski slot)
                if (task.getExecutionTime() != null && !task.getExecutionTime().isEmpty()) {
                    textViewTaskTime.setText(task.getExecutionTime());
                } else {
                    // Fallback to start date if execution time is not set
                    try {
                        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                        textViewTaskTime.setText(timeFormat.format(new Date(task.getStartDate())));
                    } catch (Exception e) {
                        Log.e("CalendarFragment", "Error formatting time: " + e.getMessage());
                        textViewTaskTime.setText("--:--");
                    }
                }
                
                // Setup status change buttons based on task status
                setupStatusButtons(task);
                
            } catch (Exception e) {
                Log.e("CalendarFragment", "Error in bind method: " + e.getMessage());
                // Set safe defaults
                textViewTaskName.setText("Greška");
                textViewTaskCategory.setText("Kategorija: Greška");
                textViewTaskTime.setText("--:--");
                layoutTaskItem.setBackgroundColor(0xFF9E9E9E);
            }
        }
        
        private void setupStatusButtons(Task task) {
            // Import TaskStatusValidator
            com.example.habittrackerrpg.utils.TaskStatusValidator.StatusChangeOptions options = 
                com.example.habittrackerrpg.utils.TaskStatusValidator.getAvailableStatusChanges(task);
            
            // Show/hide buttons based on available options
            buttonComplete.setVisibility(options.canComplete ? View.VISIBLE : View.GONE);
            buttonCancel.setVisibility(options.canCancel ? View.VISIBLE : View.GONE);
            buttonPause.setVisibility(options.canPause ? View.VISIBLE : View.GONE);
            buttonActive.setVisibility(options.canActivate ? View.VISIBLE : View.GONE);
            
            // Show status buttons layout if any button is visible
            layoutStatusButtons.setVisibility(options.hasAnyOption() ? View.VISIBLE : View.GONE);
        }
        }
    }
}
