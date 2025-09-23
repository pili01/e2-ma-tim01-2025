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
import androidx.lifecycle.ViewModelProvider;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.example.habittrackerrpg.utils.TaskStatusValidator;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class EditTaskFragment extends Fragment {

    private static final String ARG_TASK_ID = "task_id";
    
    private TaskViewModel taskViewModel;
    private Task currentTask;
    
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
    private Button buttonFinishDate;
    private Button buttonExecutionTime;
    private Button buttonSaveTask;
    
    // Date variables
    private Calendar startDate = Calendar.getInstance();
    private Calendar endDate = Calendar.getInstance();
    private Calendar finishDate = Calendar.getInstance();
    private Calendar executionTime = Calendar.getInstance();

    public static EditTaskFragment newInstance(int taskId) {
        EditTaskFragment fragment = new EditTaskFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TASK_ID, taskId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_edit_task, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize ViewModel
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        
        // Initialize views
        initViews(view);
        
        // Load task
        loadTask();
        
        // Setup listeners
        setupListeners();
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
        buttonSaveTask = view.findViewById(R.id.buttonSaveTask);
    }
    
    private void loadTask() {
        Bundle args = getArguments();
        if (args != null) {
            int taskId = args.getInt(ARG_TASK_ID);
            
            taskViewModel.getTaskById(taskId).observe(getViewLifecycleOwner(), task -> {
                if (task != null) {
                    currentTask = task;
                    
                    // Check if task can be edited
                    TaskStatusValidator.ValidationResult editResult = TaskStatusValidator.canEditTask(task);
                    if (!editResult.isValid()) {
                        Toast.makeText(requireContext(), editResult.getMessage(), Toast.LENGTH_LONG).show();
                        requireActivity().onBackPressed();
                        return;
                    }
                    
                    populateFields();
                    setupCategorySpinner();
                } else {
                    Toast.makeText(requireContext(), "Zadatak nije pronađen", Toast.LENGTH_SHORT).show();
                    requireActivity().onBackPressed();
                }
            });
        }
    }
    
    private void populateFields() {
        if (currentTask == null) return;
        
        // Basic info
        editTextTaskName.setText(currentTask.getName());
        editTextDescription.setText(currentTask.getDescription());
        
        // Difficulty
        switch (currentTask.getDifficulty()) {
            case 1: radioGroupDifficulty.check(R.id.radioVeryEasy); break;
            case 2: radioGroupDifficulty.check(R.id.radioEasy); break;
            case 3: radioGroupDifficulty.check(R.id.radioHard); break;
            case 4: radioGroupDifficulty.check(R.id.radioExtreme); break;
        }
        
        // Priority
        switch (currentTask.getPriority()) {
            case 1: radioGroupPriority.check(R.id.radioNormal); break;
            case 2: radioGroupPriority.check(R.id.radioImportant); break;
            case 3: radioGroupPriority.check(R.id.radioVeryImportant); break;
            case 4: radioGroupPriority.check(R.id.radioSpecial); break;
        }
        
        // Recurring - DISABLE EDITING
        checkBoxRecurring.setChecked(currentTask.isRecurring());
        checkBoxRecurring.setEnabled(false); // Cannot change recurring status
        layoutRecurringOptions.setVisibility(currentTask.isRecurring() ? View.VISIBLE : View.GONE);
        
        if (currentTask.isRecurring()) {
            editTextInterval.setText(String.valueOf(currentTask.getRecurrenceInterval()));
            editTextInterval.setEnabled(false); // Cannot change interval
            
            // Set recurrence unit spinner
            String[] units = {"Dan", "Nedelja"};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), 
                android.R.layout.simple_spinner_item, units);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerRecurrenceUnit.setAdapter(adapter);
            spinnerRecurrenceUnit.setEnabled(false); // Cannot change unit
            
            // Set selected unit
            String unit = currentTask.getRecurrenceUnit();
            if ("dan".equals(unit)) {
                spinnerRecurrenceUnit.setSelection(0);
            } else if ("nedelja".equals(unit)) {
                spinnerRecurrenceUnit.setSelection(1);
            }
            
            // Set dates - DISABLE EDITING
            startDate.setTimeInMillis(currentTask.getStartDate());
            endDate.setTimeInMillis(currentTask.getEndDate());
            finishDate.setTimeInMillis(currentTask.getFinishDate());
            
            buttonFinishDate.setVisibility(View.GONE);
            buttonStartDate.setVisibility(View.VISIBLE);
            buttonEndDate.setVisibility(View.VISIBLE);
            buttonStartDate.setEnabled(false); // Cannot change start date
            buttonEndDate.setEnabled(false); // Cannot change end date
        } else {
            finishDate.setTimeInMillis(currentTask.getFinishDate());
            
            buttonFinishDate.setVisibility(View.VISIBLE);
            buttonStartDate.setVisibility(View.GONE);
            buttonEndDate.setVisibility(View.GONE);
            buttonFinishDate.setEnabled(false); // Cannot change finish date
        }
        
        // Execution time
        String executionTimeStr = currentTask.getExecutionTime();
        if (executionTimeStr != null && !executionTimeStr.isEmpty()) {
            try {
                String[] timeParts = executionTimeStr.split(":");
                int hour = Integer.parseInt(timeParts[0]);
                int minute = Integer.parseInt(timeParts[1]);
                executionTime.set(Calendar.HOUR_OF_DAY, hour);
                executionTime.set(Calendar.MINUTE, minute);
            } catch (Exception e) {
                Log.e("EditTaskFragment", "Error parsing execution time: " + executionTimeStr, e);
            }
        }
        
        updateDateButtons();
        updateExecutionTimeButton();
    }
    
    private void setupListeners() {
        // Recurring checkbox
        checkBoxRecurring.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutRecurringOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            buttonFinishDate.setVisibility(isChecked ? View.GONE : View.VISIBLE);
            buttonStartDate.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            buttonEndDate.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        
        // Date pickers
        buttonStartDate.setOnClickListener(v -> showDatePickerDialog(true));
        buttonEndDate.setOnClickListener(v -> showDatePickerDialog(false));
        buttonFinishDate.setOnClickListener(v -> showFinishDatePickerDialog());
        
        // Time picker
        buttonExecutionTime.setOnClickListener(v -> showTimePickerDialog());
        
        // Save button
        buttonSaveTask.setOnClickListener(v -> saveTask());
    }
    
    private void setupCategorySpinner() {
        taskViewModel.getCategories().observe(getViewLifecycleOwner(), categories -> {
            if (categories != null) {
                ArrayAdapter<TaskCategory> adapter = new ArrayAdapter<TaskCategory>(
                    requireContext(), android.R.layout.simple_spinner_item, categories);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerCategory.setAdapter(adapter);
                
                // Set selected category
                for (int i = 0; i < categories.size(); i++) {
                    if (categories.get(i).getId() == currentTask.getCategoryId()) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }
            }
        });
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
    
    private void showTimePickerDialog() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(),
            (view, hourOfDay, minute) -> {
                executionTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                executionTime.set(Calendar.MINUTE, minute);
                updateExecutionTimeButton();
            },
            executionTime.get(Calendar.HOUR_OF_DAY),
            executionTime.get(Calendar.MINUTE),
            true
        );
        timePickerDialog.show();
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
    
    private void updateExecutionTimeButton() {
        String timeText = String.format("%02d:%02d", 
            executionTime.get(Calendar.HOUR_OF_DAY), 
            executionTime.get(Calendar.MINUTE));
        buttonExecutionTime.setText("Vreme izvršenja: " + timeText);
    }
    
    private void saveTask() {
        if (currentTask == null) return;
        
        // Validate inputs
        String taskName = editTextTaskName.getText().toString().trim();
        if (taskName.isEmpty()) {
            Toast.makeText(requireContext(), "Unesite naziv zadatka", Toast.LENGTH_SHORT).show();
            return;
        }
        
        String description = editTextDescription.getText().toString().trim();
        
        // Get selected category
        TaskCategory selectedCategory = (TaskCategory) spinnerCategory.getSelectedItem();
        if (selectedCategory == null) {
            Toast.makeText(requireContext(), "Odaberite kategoriju", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Get difficulty
        int difficulty = -1;
        if (radioGroupDifficulty.getCheckedRadioButtonId() == R.id.radioVeryEasy) difficulty = 1;
        else if (radioGroupDifficulty.getCheckedRadioButtonId() == R.id.radioEasy) difficulty = 2;
        else if (radioGroupDifficulty.getCheckedRadioButtonId() == R.id.radioHard) difficulty = 3;
        else if (radioGroupDifficulty.getCheckedRadioButtonId() == R.id.radioExtreme) difficulty = 4;
        
        if (difficulty == -1) {
            Toast.makeText(requireContext(), "Odaberite težinu zadatka", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Get priority
        int priority = -1;
        if (radioGroupPriority.getCheckedRadioButtonId() == R.id.radioNormal) priority = 1;
        else if (radioGroupPriority.getCheckedRadioButtonId() == R.id.radioImportant) priority = 2;
        else if (radioGroupPriority.getCheckedRadioButtonId() == R.id.radioVeryImportant) priority = 3;
        else if (radioGroupPriority.getCheckedRadioButtonId() == R.id.radioSpecial) priority = 4;
        
        if (priority == -1) {
            Toast.makeText(requireContext(), "Odaberite važnost zadatka", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Update task
        currentTask.setName(taskName);
        currentTask.setDescription(description);
        currentTask.setCategoryId(selectedCategory.getId());
        currentTask.setDifficulty(difficulty);
        currentTask.setPriority(priority);
        
        // Set execution time
        String executionTimeStr = String.format("%02d:%02d", 
            executionTime.get(Calendar.HOUR_OF_DAY), 
            executionTime.get(Calendar.MINUTE));
        currentTask.setExecutionTime(executionTimeStr);
        
        // Recalculate XP
        currentTask.calculateXpValue();
        
        // Recalculate finish date based on new execution time
        recalculateFinishDate();
        
        // Save task
        taskViewModel.updateTask(currentTask).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Toast.makeText(requireContext(), "Zadatak je uspešno izmenjen!", Toast.LENGTH_SHORT).show();
                requireActivity().onBackPressed();
            } else {
                Toast.makeText(requireContext(), "Greška pri čuvanju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void recalculateFinishDate() {
        if (currentTask == null) return;
        
        // Parse execution time
        String executionTimeStr = currentTask.getExecutionTime();
        if (executionTimeStr == null || executionTimeStr.isEmpty()) {
            executionTimeStr = "00:00";
        }
        
        String[] timeParts = executionTimeStr.split(":");
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);
        
        if (!currentTask.isRecurring()) {
            // For one-time tasks: finishDate = original finish date with new execution time
            Calendar originalFinishDate = Calendar.getInstance();
            originalFinishDate.setTimeInMillis(currentTask.getFinishDate());
            
            // Set the execution time on the original finish date
            Calendar newFinishDate = Calendar.getInstance();
            newFinishDate.set(originalFinishDate.get(Calendar.YEAR), 
                            originalFinishDate.get(Calendar.MONTH), 
                            originalFinishDate.get(Calendar.DAY_OF_MONTH), 
                            hour, minute, 0);
            newFinishDate.set(Calendar.MILLISECOND, 0);
            
            currentTask.setFinishDate(newFinishDate.getTimeInMillis());
            
            Log.d("EditTaskFragment", "One-time task finish date recalculated: " + 
                new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(newFinishDate.getTime()));
        } else {
            // For recurring tasks: finishDate = startDate + execution time + 3 days
            Calendar startDateCalendar = Calendar.getInstance();
            startDateCalendar.setTimeInMillis(currentTask.getStartDate());
            
            // Set execution time on start date
            Calendar executionDateTime = Calendar.getInstance();
            executionDateTime.set(startDateCalendar.get(Calendar.YEAR), 
                                startDateCalendar.get(Calendar.MONTH), 
                                startDateCalendar.get(Calendar.DAY_OF_MONTH), 
                                hour, minute, 0);
            executionDateTime.set(Calendar.MILLISECOND, 0);
            
            // Add 3 days for grace period
            executionDateTime.add(Calendar.DAY_OF_MONTH, 3);
            
            currentTask.setFinishDate(executionDateTime.getTimeInMillis());
            
            Log.d("EditTaskFragment", "Recurring task finish date recalculated: " + 
                new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(executionDateTime.getTime()));
        }
    }
}
