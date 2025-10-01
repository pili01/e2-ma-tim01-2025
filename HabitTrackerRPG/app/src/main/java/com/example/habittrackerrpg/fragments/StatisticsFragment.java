package com.example.habittrackerrpg.fragments;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.example.habittrackerrpg.R;
import com.example.habittrackerrpg.viewmodels.AuthViewModel;
import com.example.habittrackerrpg.viewmodels.StatisticsViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.LegendEntry;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.firebase.auth.FirebaseAuth;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public class StatisticsFragment extends Fragment {
    private PieChart pieChart;
    private BarChart barChart;
    private LineChart lineChart;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_statistics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pieChart = view.findViewById(R.id.tasks_donut_chart);
        barChart = view.findViewById(R.id.tasks_category_bar_chart);
        lineChart = view.findViewById(R.id.xp_last7_line_chart);
        TextView averageDifficultyTextView = view.findViewById(R.id.avg_task_difficulty);
        TextView average_difficulty_textview_label = view.findViewById(R.id.avg_task_difficulty_label);
        TextView active_days = view.findViewById(R.id.active_days);
        TextView longest_streak = view.findViewById(R.id.longest_streak);
        TextView special_missions_started = view.findViewById(R.id.special_missions_started);
        TextView special_missions_completed = view.findViewById(R.id.special_missions_completed);

        String userId = Objects.requireNonNull(FirebaseAuth.getInstance().getCurrentUser()).getUid();

        StatisticsViewModel statisticsViewModel = new ViewModelProvider(requireActivity()).get(StatisticsViewModel.class);
        AuthViewModel authViewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);
        statisticsViewModel.fetchTaskCounts(userId);
        statisticsViewModel.fetchStatistics();
        AtomicReference<Map<Integer, Integer>> completedMap = new AtomicReference<>(new HashMap<>());

        statisticsViewModel.getTaskCountsLiveData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                createTasksChart(data);
            }
        });

        statisticsViewModel.getTasksCompletedByCategoryLiveData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                completedMap.set(data);
                statisticsViewModel.fetchCategoryNamesForUser(userId);
            }
        });

        statisticsViewModel.getCategoriesLiveData().observe(getViewLifecycleOwner(), categories -> {
            Map<String, Integer> namedCompletedMap = new HashMap<>();
            if (categories != null && completedMap.get() != null) {
                for (var category : categories) {
                    namedCompletedMap.put(category.getName(), completedMap.get().getOrDefault(category.getId(), 0));
                }
                createFinishedTasksChart(namedCompletedMap);
            }
        });

        statisticsViewModel.getAverageDifficultyOfCompletedTasks().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                String difficultyText = "";
                if (data < 1.5f) difficultyText = "Veoma lake";
                else if (data < 2.5f) difficultyText = "Lake";
                else if (data < 3.5f) difficultyText = "Teške";
                else difficultyText = "Ekstremno teške";
                average_difficulty_textview_label.setText(difficultyText);
                averageDifficultyTextView.setText(String.format(Locale.getDefault(), "%.2f", data));
            }
        });

        statisticsViewModel.getErrorStatisticsLiveData().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show();
                Log.e("StatisticsFragment", "Error fetching statistics: " + error);
                statisticsViewModel.clearMessages();
            }
        });

        statisticsViewModel.getStatisticsLiveData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                active_days.setText(String.valueOf(data.getNumberOfActiveDays()));
                longest_streak.setText(String.valueOf(data.getNumberOfDaysWithoutTaskMissed()));
            }
        });

        statisticsViewModel.getXpProgressLiveData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                createXPChart(data);
            }
        });

        statisticsViewModel.getSpecialMissionsCountLiveData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                special_missions_started.setText(String.valueOf(data.get("started")));
                special_missions_completed.setText(String.valueOf(data.get("completed")));
            }
        });
    }

    public void createTasksChart(Map<String, Integer> taskCounts) {

        ArrayList<PieEntry> entries = new ArrayList<>();
        ArrayList<LegendEntry> legendaryEntries = new ArrayList<>();

        for (var task : taskCounts.entrySet()) {
            int colorIndex = legendaryEntries.size() % ColorTemplate.MATERIAL_COLORS.length;
            legendaryEntries.add(new LegendEntry(
                    task.getKey(),
                    Legend.LegendForm.DEFAULT,
                    10f,
                    2f,
                    null,
                    ColorTemplate.MATERIAL_COLORS[colorIndex]
            ));
            entries.add(new PieEntry(task.getValue(), " "));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        dataSet.setValueTextSize(18f);
        dataSet.setSliceSpace(2f);
        dataSet.setValueLineColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getPieLabel(float value, PieEntry pieEntry) {
                return String.valueOf((int) value); // Only value on chart
            }
        });

        pieChart.getLegend().setEnabled(true);
        pieChart.getLegend().setTextSize(13f);
        pieChart.getLegend().setCustom(legendaryEntries);
        pieChart.getLegend().setOrientation(Legend.LegendOrientation.HORIZONTAL);
        pieChart.getLegend().setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        pieChart.getLegend().setHorizontalAlignment(Legend.LegendHorizontalAlignment.LEFT);
        pieChart.getLegend().setDirection(Legend.LegendDirection.LEFT_TO_RIGHT);
        pieChart.getLegend().setWordWrapEnabled(true);

        PieData pieData = new PieData(dataSet);
        pieChart.setData(pieData);

        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleRadius(55f);
        pieChart.setTransparentCircleRadius(70f);
        pieChart.setHoleColor(ContextCompat.getColor(requireContext(), R.color.background_color));
        pieChart.getDescription().setEnabled(false);
        pieChart.getLegend().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        pieChart.setEntryLabelColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        pieChart.setEntryLabelTextSize(14f);

        pieChart.animateY(1200);
        pieChart.invalidate();

    }

    public void createFinishedTasksChart(Map<String, Integer> completedMap) {
        List<String> categories = new ArrayList<>(completedMap.keySet());
        List<Integer> completedCounts = new ArrayList<>(completedMap.values());

        ArrayList<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < completedCounts.size(); i++) {
            entries.add(new BarEntry(i, completedCounts.get(i)));
        }

        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        dataSet.setValueTextSize(14f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value); // Only value on chart
            }
        });


        BarData barData = new BarData(dataSet);

        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(categories));
        barChart.getXAxis().setGranularity(1f);
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getXAxis().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        barChart.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        barChart.getAxisRight().setEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.animateY(1000);
        barChart.invalidate();

    }

    public void createXPChart(Map<String, Integer> xpProgress) {
        List<String> days = new ArrayList<>();
        List<Integer> xpValues = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String dayName = date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.getDefault());
            days.add(dayName);
            Integer xp = xpProgress.get(dayName);
            xpValues.add(xp != null ? xp : 0);
        }

        ArrayList<Entry> entries = new ArrayList<>();
        for (int i = 0; i < xpValues.size(); i++) {
            entries.add(new Entry(i, xpValues.get(i)));
        }

        LineDataSet dataSet = new LineDataSet(entries, "XP Progress");
        dataSet.setColor(ContextCompat.getColor(requireContext(), R.color.primary_color));
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.primary_color));
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        dataSet.setValueTextSize(12f);
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(true);

        LineData lineData = new LineData(dataSet);

        lineChart.setData(lineData);
        lineChart.getDescription().setEnabled(false);
        lineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(days));
        lineChart.getXAxis().setGranularity(1f);
        lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        lineChart.getXAxis().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        lineChart.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getLegend().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        lineChart.animateX(1000);
        lineChart.invalidate();

    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        pieChart = null;
        barChart = null;
        lineChart = null;
    }
}