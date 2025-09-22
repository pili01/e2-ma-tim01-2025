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

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class CreateTaskFragment extends Fragment {

    private TaskViewModel taskViewModel;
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
    private Button buttonExecutionTime;
    private Button buttonCreateTask;
    
    // Date variables
    private Calendar startDate = Calendar.getInstance();
    private Calendar endDate = Calendar.getInstance();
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
        buttonExecutionTime = view.findViewById(R.id.buttonExecutionTime);
        buttonCreateTask = view.findViewById(R.id.buttonCreateTask);
        
        // Setup recurring checkbox listener
        checkBoxRecurring.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutRecurringOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE);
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

        // Create task
        Task task;
        if (isRecurring) {
            // Validate recurring task inputs
            if (!validateRecurringInput()) {
                return;
            }
            
            int interval = Integer.parseInt(editTextInterval.getText().toString());
            String unit = spinnerRecurrenceUnit.getSelectedItem().toString().toLowerCase();
            
            task = new Task(taskName, description, categoryId, difficulty, priority,
                true, interval, unit, startDate.getTimeInMillis(), endDate.getTimeInMillis());
        } else {
            task = new Task(taskName, description, categoryId, difficulty, priority);
        }
        
        task.setStatus(TaskStatus.ACTIVE);
        
        // Set finishDate
        if (!isRecurring) {
            // For non-recurring tasks, set finishDate to tomorrow
            long tomorrow = System.currentTimeMillis() + (24 * 60 * 60 * 1000); // +1 day
            long danas=System.currentTimeMillis();
            task.setFinishDate(tomorrow);
        } else {
            // For recurring tasks, set finishDate to endDate
            task.setFinishDate(endDate.getTimeInMillis());
        }
        
        // Set execution time
        String executionTimeStr = String.format("%02d:%02d", 
            executionTime.get(Calendar.HOUR_OF_DAY), 
            executionTime.get(Calendar.MINUTE));
        task.setExecutionTime(executionTimeStr);
        
        // Calculate XP value
        task.calculateXpValue();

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
    
    private void setupRecurrenceUnitSpinner() {
        String[] units = {"Dan", "Nedelja"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), 
            android.R.layout.simple_spinner_item, units);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRecurrenceUnit.setAdapter(adapter);
    }
    
    private void setupDatePickers() {
        // Set default dates (today and 30 days from now)
        endDate.add(Calendar.DAY_OF_MONTH, 30);
        updateDateButtons();
        
        buttonStartDate.setOnClickListener(v -> showDatePickerDialog(true));
        buttonEndDate.setOnClickListener(v -> showDatePickerDialog(false));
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
        endDate.add(Calendar.DAY_OF_MONTH, 30);
        updateDateButtons();
        
        // Reset execution time to default
        executionTime = Calendar.getInstance();
        updateExecutionTimeText();
    }
}
