package com.example.habittrackerrpg.fragments;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.models.TaskCategory;
import com.example.habittrackerrpg.viewmodels.TaskViewModel;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class CategoryManagementFragment extends Fragment {
    
    private TaskViewModel taskViewModel;
    private AuthViewModel authViewModel;
    private RecyclerView recyclerViewCategories;
    private CategoryAdapter categoryAdapter;
    private Button buttonAddCategory;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_category_management, container, false);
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
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup button
        setupAddButton();
        
        // Load categories
        loadCategories();
    }
    
    private void initViews(View view) {
        recyclerViewCategories = view.findViewById(R.id.recyclerViewCategories);
        buttonAddCategory = view.findViewById(R.id.buttonAddCategory);
    }
    
    private void setupRecyclerView() {
        categoryAdapter = new CategoryAdapter();
        recyclerViewCategories.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerViewCategories.setAdapter(categoryAdapter);
    }
    
    private void setupAddButton() {
        buttonAddCategory.setOnClickListener(v -> showAddCategoryDialog());
    }
    
    private void loadCategories() {
        taskViewModel.getCategories().observe(getViewLifecycleOwner(), categories -> {
            if (categories != null) {
                categoryAdapter.updateCategories(new ArrayList<>(categories));
            }
        });
    }
    
    private void showAddCategoryDialog() {
        View dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_category, null);
        
        EditText editTextName = dialogView.findViewById(R.id.editTextCategoryName);
        ImageView imageViewColor = dialogView.findViewById(R.id.imageViewColorPreview);
        Button buttonChooseColor = dialogView.findViewById(R.id.buttonChooseColor);
        
        // Default color
        String[] selectedColor = {"#FF0000"}; // Use array to make it effectively final
        imageViewColor.setBackgroundColor(Color.parseColor(selectedColor[0]));
        
        // Color picker
        buttonChooseColor.setOnClickListener(v -> showColorPickerDialog(imageViewColor, color -> {
            selectedColor[0] = colorToHex(color);
            imageViewColor.setBackgroundColor(color);
        }));
        
        new AlertDialog.Builder(requireContext())
            .setTitle("Dodaj kategoriju")
            .setView(dialogView)
            .setPositiveButton("Dodaj", (dialog, which) -> {
                String name = editTextName.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Unesite naziv kategorije", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Check if color is already used
                if (isColorAlreadyUsed(selectedColor[0])) {
                    Toast.makeText(requireContext(), "Ova boja je već korišćena", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Create category
                Log.d("CategoryManagement", "Creating category: " + name + " with color: " + selectedColor[0]);
                TaskCategory category = new TaskCategory(name, selectedColor[0]);
                Log.d("CategoryManagement", "Category object created successfully");
                
                taskViewModel.createCategory(category).observe(getViewLifecycleOwner(), success -> {
                    Log.d("CategoryManagement", "Create category result: " + success);
                    if (success != null && success) {
                        Toast.makeText(requireContext(), "Kategorija je uspešno dodana!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(requireContext(), "Greška pri dodavanju kategorije", Toast.LENGTH_SHORT).show();
                    }
                });
            })
            .setNegativeButton("Otkaži", null)
            .show();
    }
    
    private void showColorPickerDialog(ImageView colorPreview, ColorPickerCallback callback) {
        View dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_color_picker, null);
        
        // Predefined colors
        int[] colors = {
            Color.RED, Color.BLUE, Color.GREEN, Color.YELLOW,
            Color.MAGENTA, Color.CYAN, Color.GRAY, Color.DKGRAY,
            Color.parseColor("#FF5722"), Color.parseColor("#9C27B0"),
            Color.parseColor("#3F51B5"), Color.parseColor("#009688"),
            Color.parseColor("#FF9800"), Color.parseColor("#795548"),
            Color.parseColor("#607D8B"), Color.parseColor("#E91E63")
        };
        
        // Create color buttons
        ViewGroup colorContainer = dialogView.findViewById(R.id.colorContainer);
        
        AlertDialog colorPickerDialog = new AlertDialog.Builder(requireContext())
            .setTitle("Izaberite boju")
            .setView(dialogView)
            .create();
        
        for (int color : colors) {
            Button colorButton = new Button(requireContext());
            colorButton.setBackgroundColor(color);
            colorButton.setLayoutParams(new ViewGroup.LayoutParams(100, 100));
            colorButton.setOnClickListener(v -> {
                callback.onColorSelected(color);
                // Close dialog
                colorPickerDialog.dismiss();
            });
            colorContainer.addView(colorButton);
        }
        
        colorPickerDialog.show();
    }
    
    private boolean isColorAlreadyUsed(String colorHex) {
        List<TaskCategory> categories = categoryAdapter.getCategories();
        for (TaskCategory category : categories) {
            if (category.getColor().equals(colorHex)) {
                return true;
            }
        }
        return false;
    }
    
    // Category Adapter
    private class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
        private List<TaskCategory> categories = new ArrayList<>();
        
        public void updateCategories(List<TaskCategory> newCategories) {
            this.categories = newCategories;
            notifyDataSetChanged();
        }
        
        public List<TaskCategory> getCategories() {
            return categories;
        }
        
        @NonNull
        @Override
        public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
            return new CategoryViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
            TaskCategory category = categories.get(position);
            holder.bind(category);
        }
        
        @Override
        public int getItemCount() {
            return categories.size();
        }
        
        class CategoryViewHolder extends RecyclerView.ViewHolder {
            private TextView textViewName;
            private ImageView imageViewColor;
            private Button buttonEdit;
            private Button buttonDelete;
            
            public CategoryViewHolder(@NonNull View itemView) {
                super(itemView);
                textViewName = itemView.findViewById(R.id.textViewCategoryName);
                imageViewColor = itemView.findViewById(R.id.imageViewCategoryColor);
                buttonEdit = itemView.findViewById(R.id.buttonEditCategory);
                buttonDelete = itemView.findViewById(R.id.buttonDeleteCategory);
            }
            
            public void bind(TaskCategory category) {
                textViewName.setText(category.getName());
                imageViewColor.setBackgroundColor(category.getColorInt());
                
                buttonEdit.setOnClickListener(v -> showEditCategoryDialog(category));
                buttonDelete.setOnClickListener(v -> showDeleteCategoryDialog(category));
            }
            
            private void showEditCategoryDialog(TaskCategory category) {
                View dialogView = LayoutInflater.from(requireContext())
                    .inflate(R.layout.dialog_add_category, null);
                
                EditText editTextName = dialogView.findViewById(R.id.editTextCategoryName);
                ImageView imageViewColor = dialogView.findViewById(R.id.imageViewColorPreview);
                Button buttonChooseColor = dialogView.findViewById(R.id.buttonChooseColor);
                
                // Set current values
                editTextName.setText(category.getName());
                imageViewColor.setBackgroundColor(category.getColorInt());
                
                // Color picker
                buttonChooseColor.setOnClickListener(v -> showColorPickerDialog(imageViewColor, color -> {
                    imageViewColor.setBackgroundColor(color);
                }));
                
                new AlertDialog.Builder(requireContext())
                    .setTitle("Izmeni kategoriju")
                    .setView(dialogView)
                    .setPositiveButton("Sačuvaj", (dialog, which) -> {
                        String name = editTextName.getText().toString().trim();
                        if (name.isEmpty()) {
                            Toast.makeText(requireContext(), "Unesite naziv kategorije", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        
                        // Get current color from ImageView background
                        int currentColorInt = getColorFromImageView(imageViewColor);
                        String currentColorHex = colorToHex(currentColorInt);
                        
                        // Check if color is already used (excluding current category)
                        if (isColorAlreadyUsedExcluding(category.getColor(), currentColorHex)) {
                            Toast.makeText(requireContext(), "Ova boja je već korišćena", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        
                        // Update category
                        category.setName(name);
                        category.setColor(currentColorHex);
                        
                        taskViewModel.updateCategory(category).observe(getViewLifecycleOwner(), success -> {
                            if (success != null && success) {
                                Toast.makeText(requireContext(), "Kategorija je uspešno ažurirana!", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(requireContext(), "Greška pri ažuriranju kategorije", Toast.LENGTH_SHORT).show();
                            }
                        });
                    })
                    .setNegativeButton("Otkaži", null)
                    .show();
            }
            
            private void showDeleteCategoryDialog(TaskCategory category) {
                new AlertDialog.Builder(requireContext())
                    .setTitle("Brisanje kategorije")
                    .setMessage("Da li ste sigurni da želite da obrišete kategoriju \"" + category.getName() + "\"?")
                    .setPositiveButton("Obriši", (dialog, which) -> {
                        // Check if category has active tasks
                        taskViewModel.hasActiveTasksInCategory(category.getId()).observe(getViewLifecycleOwner(), hasActiveTasks -> {
                            if (hasActiveTasks != null && hasActiveTasks) {
                                Toast.makeText(requireContext(), "Ne možete obrisati kategoriju koja ima aktivne zadatke", Toast.LENGTH_SHORT).show();
                            } else {
                                taskViewModel.deleteCategory(category).observe(getViewLifecycleOwner(), success -> {
                                    if (success != null && success) {
                                        Toast.makeText(requireContext(), "Kategorija je uspešno obrisana!", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(requireContext(), "Greška pri brisanju kategorije", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        });
                    })
                    .setNegativeButton("Otkaži", null)
                    .show();
            }
            
            private boolean isColorAlreadyUsedExcluding(String currentColorHex, String newColorHex) {
                if (currentColorHex.equals(newColorHex)) return false; // Same color, no conflict
                
                List<TaskCategory> categories = CategoryAdapter.this.categories;
                for (TaskCategory cat : categories) {
                    if (cat.getColor().equals(newColorHex)) {
                        return true;
                    }
                }
                return false;
            }
        }
    }
    
    // Helper method to get color from ImageView background
    private int getColorFromImageView(ImageView imageView) {
        // Get the background drawable and extract color
        if (imageView.getBackground() instanceof android.graphics.drawable.ColorDrawable) {
            return ((android.graphics.drawable.ColorDrawable) imageView.getBackground()).getColor();
        }
        return Color.RED; // Default fallback
    }
    
    // Helper method to convert int color to hex string
    private String colorToHex(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }
    
    // Color picker callback interface
    private interface ColorPickerCallback {
        void onColorSelected(int color);
    }
}
