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

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class EditTaskFragment extends Fragment {
    
    private static final String ARG_TASK_ID = "task_id";
    
    private TaskViewModel taskViewModel;
    private Task currentTask;
    private int taskId;
    
    // Views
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
    private Button buttonSaveTask;
    private Button buttonCancel;
    
    // Date variables
    private Calendar startDate = Calendar.getInstance();
    private Calendar endDate = Calendar.getInstance();
    private Calendar finishDate = Calendar.getInstance();
    
    public static EditTaskFragment newInstance(int taskId) {
        EditTaskFragment fragment = new EditTaskFragment();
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
        return inflater.inflate(R.layout.fragment_edit_task, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // Initialize ViewModel
        taskViewModel = new ViewModelProvider(this).get(TaskViewModel.class);
        
        // Initialize views
        initViews(view);
        
        // Setup category spinner
        setupCategorySpinner();
        
        // Setup recurring options
        setupRecurringOptions();
        
        // Setup date pickers
        setupDatePickers();
        
        // Setup buttons
        setupButtons();
        
        // Load task details
        loadTaskDetails();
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
        buttonSaveTask = view.findViewById(R.id.buttonSaveTask);
        buttonCancel = view.findViewById(R.id.buttonCancel);
    }
    
    private void setupCategorySpinner() {
        // Observe categories from ViewModel
        taskViewModel.getCategories().observe(getViewLifecycleOwner(), categories -> {
            if (categories != null) {
                List<TaskCategory> categoryList = new ArrayList<>(categories);
                ArrayAdapter<TaskCategory> adapter = new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_spinner_item, categoryList);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerCategory.setAdapter(adapter);
                
                // Set selected category if task is loaded
                if (currentTask != null) {
                    setSelectedCategory(currentTask.getCategoryId());
                }
            }
        });
    }
    
    private void setupRecurringOptions() {
        // Setup recurring checkbox listener
        checkBoxRecurring.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutRecurringOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        
        // Setup recurrence unit spinner
        String[] units = {"Dan", "Nedelja"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), 
            android.R.layout.simple_spinner_item, units);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRecurrenceUnit.setAdapter(adapter);
    }
    
    private void setupDatePickers() {
        buttonStartDate.setOnClickListener(v -> showDatePickerDialog(true));
        buttonEndDate.setOnClickListener(v -> showDatePickerDialog(false));
        buttonFinishDate.setOnClickListener(v -> showDatePickerDialog(false, true));
    }
    
    private void setupButtons() {
        buttonSaveTask.setOnClickListener(v -> saveTask());
        buttonCancel.setOnClickListener(v -> requireActivity().onBackPressed());
    }
    
    private void loadTaskDetails() {
        taskViewModel.getTaskById(taskId).observe(getViewLifecycleOwner(), task -> {
            if (task != null) {
                currentTask = task;
                populateForm();
            } else {
                Toast.makeText(requireContext(), "Zadatak nije pronađen", Toast.LENGTH_SHORT).show();
                requireActivity().onBackPressed();
            }
        });
    }
    
    private void populateForm() {
        if (currentTask == null) return;
        
        // Check if task can be edited
        if (!canEditTask(currentTask)) {
            Toast.makeText(requireContext(), "Zadatak se ne može menjati", Toast.LENGTH_SHORT).show();
            requireActivity().onBackPressed();
            return;
        }
        
        // Populate basic fields
        editTextTaskName.setText(currentTask.getName());
        editTextDescription.setText(currentTask.getDescription());
        
        // Set difficulty
        setSelectedDifficulty(currentTask.getDifficulty());
        
        // Set priority
        setSelectedPriority(currentTask.getPriority());
        
        // Set finish date
        if (currentTask.getFinishDate() > 0) {
            finishDate.setTimeInMillis(currentTask.getFinishDate());
        }
        updateFinishDateButton();
        
        // Set recurring options
        checkBoxRecurring.setChecked(currentTask.isRecurring());
        if (currentTask.isRecurring()) {
            editTextInterval.setText(String.valueOf(currentTask.getRecurrenceInterval()));
            setSelectedRecurrenceUnit(currentTask.getRecurrenceUnit());
            
            startDate.setTimeInMillis(currentTask.getStartDate());
            endDate.setTimeInMillis(currentTask.getEndDate());
            updateDateButtons();
        }
        
        // Set category (will be set when categories are loaded)
        setSelectedCategory(currentTask.getCategoryId());
    }
    
    private boolean canEditTask(Task task) {
        // Cannot edit completed or cancelled tasks
        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            return false;
        }
        
        // For recurring tasks, can only edit future occurrences
        if (task.isRecurring()) {
            long currentTime = System.currentTimeMillis();
            return currentTime < task.getStartDate();
        }
        
        return true;
    }
    
    private void setSelectedCategory(int categoryId) {
        if (spinnerCategory.getAdapter() != null) {
            ArrayAdapter<TaskCategory> adapter = (ArrayAdapter<TaskCategory>) spinnerCategory.getAdapter();
            for (int i = 0; i < adapter.getCount(); i++) {
                TaskCategory category = adapter.getItem(i);
                if (category != null && category.getId() == categoryId) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }
        }
    }
    
    private void setSelectedDifficulty(int difficulty) {
        int radioId = -1;
        switch (difficulty) {
            case 1: radioId = R.id.radioVeryEasy; break;
            case 2: radioId = R.id.radioEasy; break;
            case 3: radioId = R.id.radioHard; break;
            case 4: radioId = R.id.radioExtreme; break;
        }
        if (radioId != -1) {
            radioGroupDifficulty.check(radioId);
        }
    }
    
    private void setSelectedPriority(int priority) {
        int radioId = -1;
        switch (priority) {
            case 1: radioId = R.id.radioNormal; break;
            case 2: radioId = R.id.radioImportant; break;
            case 3: radioId = R.id.radioVeryImportant; break;
            case 4: radioId = R.id.radioSpecial; break;
        }
        if (radioId != -1) {
            radioGroupPriority.check(radioId);
        }
    }
    
    private void setSelectedRecurrenceUnit(String unit) {
        if ("dan".equals(unit)) {
            spinnerRecurrenceUnit.setSelection(0);
        } else if ("nedelja".equals(unit)) {
            spinnerRecurrenceUnit.setSelection(1);
        }
    }
    
    private void showDatePickerDialog(boolean isStartDate) {
        showDatePickerDialog(isStartDate, false);
    }
    
    private void showDatePickerDialog(boolean isStartDate, boolean isFinishDate) {
        Calendar calendar;
        if (isFinishDate) {
            calendar = finishDate;
        } else {
            calendar = isStartDate ? startDate : endDate;
        }
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
            (view, year, month, dayOfMonth) -> {
                calendar.set(year, month, dayOfMonth);
                if (isFinishDate) {
                    updateFinishDateButton();
                } else {
                    updateDateButtons();
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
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
    }
    
    private void updateFinishDateButton() {
        String finishDateText = String.format("%d.%d.%d.", 
            finishDate.get(Calendar.DAY_OF_MONTH),
            finishDate.get(Calendar.MONTH) + 1,
            finishDate.get(Calendar.YEAR));
        buttonFinishDate.setText(finishDateText);
    }
    
    private void saveTask() {
        if (!validateInput()) {
            return;
        }
        
        // Get form data
        String taskName = editTextTaskName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();
        TaskCategory selectedCategory = (TaskCategory) spinnerCategory.getSelectedItem();
        int difficulty = getSelectedDifficulty();
        int priority = getSelectedPriority();
        boolean isRecurring = checkBoxRecurring.isChecked();
        
        // Update task
        currentTask.setName(taskName);
        currentTask.setDescription(description.isEmpty() ? null : description);
        currentTask.setCategoryId(selectedCategory.getId());
        currentTask.setDifficulty(difficulty);
        currentTask.setPriority(priority);
        currentTask.setRecurring(isRecurring);
        currentTask.setFinishDate(finishDate.getTimeInMillis());
        
        if (isRecurring) {
            int interval = Integer.parseInt(editTextInterval.getText().toString());
            String unit = spinnerRecurrenceUnit.getSelectedItem().toString().toLowerCase();
            currentTask.setRecurrenceInterval(interval);
            currentTask.setRecurrenceUnit(unit);
            currentTask.setStartDate(startDate.getTimeInMillis());
            currentTask.setEndDate(endDate.getTimeInMillis());
        }
        
        // Recalculate XP
        currentTask.calculateXpValue();
        
        // Save task
        taskViewModel.updateTask(currentTask).observe(getViewLifecycleOwner(), success -> {
            if (success != null && success) {
                Toast.makeText(requireContext(), "Zadatak je uspešno ažuriran!", Toast.LENGTH_SHORT).show();
                requireActivity().onBackPressed();
            } else {
                Toast.makeText(requireContext(), "Greška pri ažuriranju zadatka", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private boolean validateInput() {
        if (editTextTaskName.getText().toString().trim().isEmpty()) {
            Toast.makeText(requireContext(), "Unesite naziv zadatka", Toast.LENGTH_SHORT).show();
            return false;
        }
        
        if (checkBoxRecurring.isChecked()) {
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
        }
        
        return true;
    }
    
    private int getSelectedDifficulty() {
        int selectedId = radioGroupDifficulty.getCheckedRadioButtonId();
        if (selectedId == R.id.radioVeryEasy) return 1;
        if (selectedId == R.id.radioEasy) return 2;
        if (selectedId == R.id.radioHard) return 3;
        if (selectedId == R.id.radioExtreme) return 4;
        return 1;
    }
    
    private int getSelectedPriority() {
        int selectedId = radioGroupPriority.getCheckedRadioButtonId();
        if (selectedId == R.id.radioNormal) return 1;
        if (selectedId == R.id.radioImportant) return 2;
        if (selectedId == R.id.radioVeryImportant) return 3;
        if (selectedId == R.id.radioSpecial) return 4;
        return 1;
    }
}
