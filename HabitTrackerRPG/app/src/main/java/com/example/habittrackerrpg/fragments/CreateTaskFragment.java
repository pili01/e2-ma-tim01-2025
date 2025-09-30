package com.example.habittrackerrpg.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.LinearLayout;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import java.util.Calendar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.models.User;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class CreateTaskFragment extends Fragment {

    private TaskViewModel taskViewModel;
    private AuthViewModel authViewModel;
    private EditText editTextTaskName;
    private EditText editTextDescription;
    private Spinner spinnerCategory;
    private RadioGroup radioGroupDifficulty;
    private RadioGroup radioGroupPriority;
    private CheckBox checkBoxRecurring;
    private LinearLayout layoutRecurringOptions;
    private EditText editTextInterval;
    private Spinner spinnerRecurrenceUnit;
    private Button buttonStartDate;
    private Button buttonEndDate;
    private Button buttonFinishDate; // Novi button za finishDate jednokratnih taskova
    private Button buttonExecutionTime;
    private Button buttonCreateTask;
    
    // Date variables
    private Calendar startDate = Calendar.getInstance();
    private Calendar endDate = Calendar.getInstance();
    private Calendar finishDate = Calendar.getInstance(); // Novi Calendar za finishDate
    private Calendar executionTime = Calendar.getInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_create_task, container, false);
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
        
        // Setup category spinner
        setupCategorySpinner();
        
        // Setup create button
        setupCreateButton();
    }
    
    private void setupTimePicker() {
        buttonExecutionTime.setOnClickListener(v -> {
            TimePickerDialog timePickerDialog = new TimePickerDialog(
                requireContext(),
                (view, hourOfDay, minute) -> {
                    executionTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    executionTime.set(Calendar.MINUTE, minute);
                    updateExecutionTimeText();
                },
                executionTime.get(Calendar.HOUR_OF_DAY),
                executionTime.get(Calendar.MINUTE),
                true // 24-hour format
            );
            timePickerDialog.show();
        });
        
        // Set initial time
        updateExecutionTimeText();
    }
    
    private void updateExecutionTimeText() {
        String timeText = String.format("%02d:%02d", 
            executionTime.get(Calendar.HOUR_OF_DAY), 
            executionTime.get(Calendar.MINUTE));
        buttonExecutionTime.setText("Vreme izvršenja: " + timeText);
    }

    private void initViews(View view) {
        editTextTaskName = view.findViewById(R.id.editTextTaskName);
        editTextDescription = view.findViewById(R.id.editTextDescription);
        spinnerCategory = view.findViewById(R.id.spinnerCategory);
        radioGroupDifficulty = view.findViewById(R.id.radioGroupDifficulty);
        radioGroupPriority = view.findViewById(R.id.radioGroupPriority);
        checkBoxRecurring = view.findViewById(R.id.checkBoxRecurring);
        layoutRecurringOptions = view.findViewById(R.id.layoutRecurringOptions);
        editTextInterval = view.findViewById(R.id.editTextInterval);
        spinnerRecurrenceUnit = view.findViewById(R.id.spinnerRecurrenceUnit);
        buttonStartDate = view.findViewById(R.id.buttonStartDate);
        buttonEndDate = view.findViewById(R.id.buttonEndDate);
        buttonFinishDate = view.findViewById(R.id.buttonFinishDate);
        buttonExecutionTime = view.findViewById(R.id.buttonExecutionTime);
        buttonCreateTask = view.findViewById(R.id.buttonCreateTask);
        
        // Setup recurring checkbox listener
        checkBoxRecurring.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutRecurringOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            // Za jednokratne taskove prikaži finishDate, za ponavljajuće prikaži startDate/endDate
            buttonFinishDate.setVisibility(isChecked ? View.GONE : View.VISIBLE);
            buttonStartDate.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            buttonEndDate.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        
        // Setup recurrence unit spinner
        setupRecurrenceUnitSpinner();
        
        // Setup date pickers
        setupDatePickers();
        
        // Setup time picker
        setupTimePicker();
    }

    private void setupCategorySpinner() {
        // Observe categories from ViewModel
        taskViewModel.getCategories().observe(getViewLifecycleOwner(), categories -> {
            Log.d("CreateTaskFragment", "Kategorije primljene: " + (categories != null ? categories.size() : "null"));
            if (categories != null) {
                for (TaskCategory category : categories) {
                    Log.d("CreateTaskFragment", "Kategorija: " + category.getName() + " (ID: " + category.getId() + ")");
                }
                
                ArrayAdapter<TaskCategory> adapter = new ArrayAdapter<TaskCategory>(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    categories
                ) {
                    @Override
                    public View getView(int position, View convertView, ViewGroup parent) {
                        View view = super.getView(position, convertView, parent);
                        TextView textView = (TextView) view.findViewById(android.R.id.text1);
                        textView.setText(categories.get(position).getName());
                        return view;
                    }
                    
                    @Override
                    public View getDropDownView(int position, View convertView, ViewGroup parent) {
                        View view = super.getDropDownView(position, convertView, parent);
                        TextView textView = (TextView) view.findViewById(android.R.id.text1);
                        textView.setText(categories.get(position).getName());
                        return view;
                    }
                };
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerCategory.setAdapter(adapter);
            }
        });
    }

    private void setupCreateButton() {
        buttonCreateTask.setOnClickListener(v -> createTask());
    }

    private void createTask() {
        // Validate input
        if (!validateInput()) {
            return;
        }

        // Get input values
        String taskName = editTextTaskName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();
        boolean isRecurring = checkBoxRecurring.isChecked();
        
        // Get difficulty
        int difficulty = getSelectedDifficulty();
        if (difficulty == -1) {
            Toast.makeText(requireContext(), "Odaberite težinu zadatka", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Get priority
        int priority = getSelectedPriority();
        if (priority == -1) {
            Toast.makeText(requireContext(), "Odaberite važnost zadatka", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get category ID from selected category object
        TaskCategory selectedCategory = (TaskCategory) spinnerCategory.getSelectedItem();
        int categoryId = selectedCategory.getId();
        Log.d("CreateTaskFragment", "Izabrana kategorija: " + selectedCategory.getName() + " (ID: " + categoryId + ")");

        if (isRecurring) {
            // Validate recurring task inputs
            if (!validateRecurringInput()) {
                return;
            }
            
            // Create multiple tasks for recurring task
            createRecurringTasks(taskName, description, categoryId, difficulty, priority);
        } else {
            // Create single task
            Task task = new Task(taskName, description, categoryId, difficulty, priority);
            task.setStatus(TaskStatus.ACTIVE);
            task.setStartDate(System.currentTimeMillis()); // startDate = kada je kreiran
            task.setFinishDate(finishDate.getTimeInMillis());
            
            // Set execution time
            String executionTimeStr = String.format("%02d:%02d", 
                executionTime.get(Calendar.HOUR_OF_DAY), 
                executionTime.get(Calendar.MINUTE));
            task.setExecutionTime(executionTimeStr);
            
            // Set userId and createdAtUserLevel for current user
            if (authViewModel.getCurrentUser().getValue() != null) {
                User currentUser = authViewModel.getCurrentUser().getValue();
                task.setUserId(currentUser.getUid());
                task.setCreatedAtUserLevel(currentUser.getLevel());
            } else {
                Toast.makeText(requireContext(), "Niste ulogovani!", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // XP will be calculated in TaskService based on quotas

            // Create task through ViewModel
            Log.d("CreateTaskFragment", "Pozivam taskViewModel.createTask()");
            taskViewModel.createTask(task).observe(getViewLifecycleOwner(), success -> {
                Log.d("CreateTaskFragment", "Dobio rezultat: " + success);
                if (success != null && success) {
                    Toast.makeText(requireContext(), "Zadatak je uspešno kreiran!", Toast.LENGTH_SHORT).show();
                    clearForm();
                } else {
                    Toast.makeText(requireContext(), "Greška pri kreiranju zadatka", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
    
    private void createRecurringTasks(String taskName, String description, int categoryId, int difficulty, int priority) {
        int interval = Integer.parseInt(editTextInterval.getText().toString());
        String unit = spinnerRecurrenceUnit.getSelectedItem().toString().toLowerCase();
        
        // Calculate dates for each occurrence
        List<Task> recurringTasks = new ArrayList<>();
        Calendar currentDate = Calendar.getInstance();
        currentDate.setTimeInMillis(startDate.getTimeInMillis());
        Calendar endDateCalendar = Calendar.getInstance();
        endDateCalendar.setTimeInMillis(endDate.getTimeInMillis());
        
        // Create tasks for each occurrence
        while (currentDate.before(endDateCalendar) || currentDate.equals(endDateCalendar)) {
            Task task = new Task(taskName, description, categoryId, difficulty, priority);
            task.setStatus(TaskStatus.ACTIVE);
            task.setRecurring(true);
            task.setRecurrenceInterval(interval);
            task.setRecurrenceUnit(unit);
            task.setStartDate(currentDate.getTimeInMillis()); // Svaki task ima svoj startDate
            task.setEndDate(endDate.getTimeInMillis());
            
            // Set finishDate for this occurrence (startDate + 3 days for recurring tasks)
            Calendar finishCalendar = Calendar.getInstance();
            finishCalendar.setTimeInMillis(currentDate.getTimeInMillis());
            finishCalendar.add(Calendar.DAY_OF_MONTH, 3);
            task.setFinishDate(finishCalendar.getTimeInMillis());
            
            // Set execution time
            String executionTimeStr = String.format("%02d:%02d", 
                executionTime.get(Calendar.HOUR_OF_DAY), 
                executionTime.get(Calendar.MINUTE));
            task.setExecutionTime(executionTimeStr);
            
            // Set userId and createdAtUserLevel for current user
            if (authViewModel.getCurrentUser().getValue() != null) {
                User currentUser = authViewModel.getCurrentUser().getValue();
                task.setUserId(currentUser.getUid());
                task.setCreatedAtUserLevel(currentUser.getLevel());
            } else {
                Toast.makeText(requireContext(), "Niste ulogovani!", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // XP will be calculated in TaskService based on quotas
            
            recurringTasks.add(task);
            
            // Move to next occurrence
            if (unit.equals("dan")) {
                currentDate.add(Calendar.DAY_OF_MONTH, interval);
            } else if (unit.equals("nedelja")) {
                currentDate.add(Calendar.WEEK_OF_YEAR, interval);
            }
        }
        
        Log.d("CreateTaskFragment", "Kreiram " + recurringTasks.size() + " ponavljajućih taskova");
        
        // Create tasks one by one
        createRecurringTasksSequentially(recurringTasks, 0, null);
    }
    
    private void createRecurringTasksSequentially(List<Task> tasks, int index, Integer parentTaskId) {
        if (index >= tasks.size()) {
            // All tasks created successfully
            Toast.makeText(requireContext(), "Kreirano " + tasks.size() + " ponavljajućih zadataka!", Toast.LENGTH_SHORT).show();
            clearForm();
            return;
        }
        
        Task task = tasks.get(index);
        
        // Set parentTaskId
        if (index == 0) {
            // First task will get its own ID as parentTaskId after creation
            task.setParentTaskId(null); // Temporary, will be updated after creation
        } else {
            task.setParentTaskId(parentTaskId); // Others reference parent
        }
        
        Log.d("CreateTaskFragment", "Kreiram task " + (index + 1) + "/" + tasks.size() + 
            ", parentTaskId: " + task.getParentTaskId() + 
            ", startDate: " + new java.util.Date(task.getStartDate()));
        
        taskViewModel.createTask(task).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                // If this is the first task, get its ID for remaining tasks
                Integer newParentTaskId = parentTaskId;
                if (index == 0) {
                    newParentTaskId = task.getId();
                    Log.d("CreateTaskFragment", "Prvi task kreiran sa ID: " + newParentTaskId);
                    
                    // Update first task to have its own ID as parentTaskId
                    task.setParentTaskId(newParentTaskId);
                    taskViewModel.updateTask(task).observe(getViewLifecycleOwner(), updateSuccess -> {
                        if (updateSuccess != null && updateSuccess) {
                            //Log.d("CreateTaskFragment", "Prvi task ažuriran sa parentTaskId: " + newParentTaskId);
                        }
                    });
                }
                
                // Create next task
                createRecurringTasksSequentially(tasks, index + 1, newParentTaskId);
            } else {
                Toast.makeText(requireContext(), "Greška pri kreiranju ponavljajućeg zadatka " + (index + 1), Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void setupRecurrenceUnitSpinner() {
        String[] units = {"Dan", "Nedelja"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), 
            android.R.layout.simple_spinner_item, units);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRecurrenceUnit.setAdapter(adapter);
    }
    
    private void setupDatePickers() {
        // Set default dates
        finishDate.add(Calendar.DAY_OF_MONTH, 1); // Sutra za jednokratne taskove
        endDate.add(Calendar.DAY_OF_MONTH, 30);   // 30 dana za ponavljajuće taskove
        updateDateButtons();
        
        buttonStartDate.setOnClickListener(v -> showDatePickerDialog(true));
        buttonEndDate.setOnClickListener(v -> showDatePickerDialog(false));
        buttonFinishDate.setOnClickListener(v -> showFinishDatePickerDialog());
    }
    
    private void showDatePickerDialog(boolean isStartDate) {
        Calendar calendar = isStartDate ? startDate : endDate;
        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
            (view, year, month, dayOfMonth) -> {
                calendar.set(year, month, dayOfMonth);
                updateDateButtons();
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }
    
    private void showFinishDatePickerDialog() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
            (view, year, month, dayOfMonth) -> {
                finishDate.set(year, month, dayOfMonth);
                updateDateButtons();
            },
            finishDate.get(Calendar.YEAR),
            finishDate.get(Calendar.MONTH),
            finishDate.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }
    
    private void updateDateButtons() {
        String startDateText = String.format("%d.%d.%d.", 
            startDate.get(Calendar.DAY_OF_MONTH),
            startDate.get(Calendar.MONTH) + 1,
            startDate.get(Calendar.YEAR));
        buttonStartDate.setText(startDateText);
        
        String endDateText = String.format("%d.%d.%d.", 
            endDate.get(Calendar.DAY_OF_MONTH),
            endDate.get(Calendar.MONTH) + 1,
            endDate.get(Calendar.YEAR));
        buttonEndDate.setText(endDateText);
        
        String finishDateText = String.format("%d.%d.%d.", 
            finishDate.get(Calendar.DAY_OF_MONTH),
            finishDate.get(Calendar.MONTH) + 1,
            finishDate.get(Calendar.YEAR));
        buttonFinishDate.setText("Dan: " + finishDateText);
    }

    private boolean validateInput() {
        if (editTextTaskName.getText().toString().trim().isEmpty()) {
            Toast.makeText(requireContext(), "Unesite naziv zadatka", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }
    
    private boolean validateRecurringInput() {
        if (editTextInterval.getText().toString().trim().isEmpty()) {
            Toast.makeText(requireContext(), "Unesite interval ponavljanja", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        try {
            int interval = Integer.parseInt(editTextInterval.getText().toString());
            if (interval < 1) {
                Toast.makeText(requireContext(), "Interval mora biti veći od 0", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Unesite validan broj za interval", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        if (startDate.getTimeInMillis() >= endDate.getTimeInMillis()) {
            Toast.makeText(requireContext(), "Datum završetka mora biti posle datuma početka", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        return true;
    }

    private int getSelectedDifficulty() {
        int selectedId = radioGroupDifficulty.getCheckedRadioButtonId();
        if (selectedId == R.id.radioVeryEasy) return 1;
        if (selectedId == R.id.radioEasy) return 2;
        if (selectedId == R.id.radioHard) return 3;
        if (selectedId == R.id.radioExtreme) return 4;
        return -1;
    }

    private int getSelectedPriority() {
        int selectedId = radioGroupPriority.getCheckedRadioButtonId();
        if (selectedId == R.id.radioNormal) return 1;
        if (selectedId == R.id.radioImportant) return 2;
        if (selectedId == R.id.radioVeryImportant) return 3;
        if (selectedId == R.id.radioSpecial) return 4;
        return -1;
    }

    private void clearForm() {
        editTextTaskName.setText("");
        editTextDescription.setText("");
        radioGroupDifficulty.clearCheck();
        radioGroupPriority.clearCheck();
        checkBoxRecurring.setChecked(false);
        layoutRecurringOptions.setVisibility(View.GONE);
        editTextInterval.setText("");
        spinnerRecurrenceUnit.setSelection(0);
        spinnerCategory.setSelection(0);
        
        // Reset dates to default
        startDate = Calendar.getInstance();
        endDate = Calendar.getInstance();
        finishDate = Calendar.getInstance();
        endDate.add(Calendar.DAY_OF_MONTH, 30);
        finishDate.add(Calendar.DAY_OF_MONTH, 1); // Sutra za jednokratne taskove
        updateDateButtons();
        
        // Reset execution time to default
        executionTime = Calendar.getInstance();
        updateExecutionTimeText();
    }
}
