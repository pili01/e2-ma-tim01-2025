package com.example.habittrackerrpg.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.enums.TaskStatus;
import com.example.habittrackerrpg.models.Task;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private List<Task> tasks = new ArrayList<>();
    private OnTaskClickListener listener;

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
        void onTaskComplete(Task task);
        void onTaskCancel(Task task);
        void onTaskPause(Task task);
        void onTaskActive(Task task);
    }

    public TaskAdapter(OnTaskClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task, listener);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    public void updateTasks(List<Task> newTasks) {
        this.tasks = newTasks != null ? newTasks : new ArrayList<>();
        notifyDataSetChanged();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private TextView textViewTaskName;
        private TextView textViewDescription;
        private TextView textViewDifficulty;
        private TextView textViewPriority;
        private TextView textViewStatus;
        private TextView textViewDate;
        private Button buttonComplete;
        private Button buttonCancel;
        private Button buttonPause;
        private Button buttonActive;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewTaskName = itemView.findViewById(R.id.textViewTaskName);
            textViewDescription = itemView.findViewById(R.id.textViewDescription);
            textViewDifficulty = itemView.findViewById(R.id.textViewDifficulty);
            textViewPriority = itemView.findViewById(R.id.textViewPriority);
            textViewStatus = itemView.findViewById(R.id.textViewStatus);
            textViewDate = itemView.findViewById(R.id.textViewDate);
            buttonComplete = itemView.findViewById(R.id.buttonComplete);
            buttonCancel = itemView.findViewById(R.id.buttonCancel);
            buttonPause = itemView.findViewById(R.id.buttonPause);
            buttonActive = itemView.findViewById(R.id.buttonActive);
        }

        public void bind(Task task, OnTaskClickListener listener) {
            textViewTaskName.setText(task.getName());
            
            if (task.getDescription() != null && !task.getDescription().isEmpty()) {
                textViewDescription.setText(task.getDescription());
                textViewDescription.setVisibility(View.VISIBLE);
            } else {
                textViewDescription.setVisibility(View.GONE);
            }

            // Set difficulty text and color
            String difficultyText = getDifficultyText(task.getDifficulty());
            textViewDifficulty.setText(difficultyText);
            textViewDifficulty.setTextColor(getDifficultyColor(task.getDifficulty()));

            // Set priority text and color
            String priorityText = getPriorityText(task.getPriority());
            textViewPriority.setText(priorityText);
            textViewPriority.setTextColor(getPriorityColor(task.getPriority()));

            // Set status
            textViewStatus.setText(getStatusText(task.getStatus()));
            textViewStatus.setTextColor(getStatusColor(task.getStatus()));

            // Set date
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            textViewDate.setText(sdf.format(new Date(task.getCreatedAt())));

            // Setup status change buttons based on task status
            setupStatusButtons(task);

            // Set click listeners
            itemView.setOnClickListener(v -> listener.onTaskClick(task));
            buttonComplete.setOnClickListener(v -> listener.onTaskComplete(task));
            buttonCancel.setOnClickListener(v -> listener.onTaskCancel(task));
            buttonPause.setOnClickListener(v -> listener.onTaskPause(task));
            buttonActive.setOnClickListener(v -> listener.onTaskActive(task));
        }
        
        private void setupStatusButtons(Task task) {
            // Import TaskStatusValidator
            com.example.habittrackerrpg.utils.TaskStatusValidator.StatusChangeOptions options = 
                com.example.habittrackerrpg.utils.TaskStatusValidator.getAvailableStatusChanges(task);
            
            // Debug logging
            android.util.Log.d("TaskAdapter", "Task: " + task.getName() + 
                ", Status: " + task.getStatus() + 
                ", isRecurring: " + task.isRecurring() +
                ", finishDate: " + task.getFinishDate() + 
                ", currentTime: " + System.currentTimeMillis() + 
                ", canComplete: " + options.canComplete + 
                ", canCancel: " + options.canCancel +
                ", canPause: " + options.canPause +
                ", canActivate: " + options.canActivate);
            
            // Show/hide buttons based on available options
            buttonComplete.setVisibility(options.canComplete ? View.VISIBLE : View.GONE);
            buttonCancel.setVisibility(options.canCancel ? View.VISIBLE : View.GONE);
            buttonPause.setVisibility(options.canPause ? View.VISIBLE : View.GONE);
            buttonActive.setVisibility(options.canActivate ? View.VISIBLE : View.GONE);
        }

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
}
