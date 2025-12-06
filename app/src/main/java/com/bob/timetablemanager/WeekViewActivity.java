package com.bob.timetablemanager;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;

@RequiresApi(api = Build.VERSION_CODES.O)
public class WeekViewActivity extends AppCompatActivity {

    private Database database;
    private LinearLayout weekDaysContainer;
    private final DateTimeFormatter dayFormatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_week_view);

        database = new Database(this);
        weekDaysContainer = findViewById(R.id.week_days_container);

        displayWeekTasks();
    }

    private void displayWeekTasks() {
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.with(DayOfWeek.MONDAY);

        for (int i = 0; i < 7; i++) {
            LocalDate day = startOfWeek.plusDays(i);
            ArrayList<Task> tasks = database.getAllTasks(day.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            Collections.sort(tasks);

            addDayView(day, tasks);
        }
    }

    private void addDayView(LocalDate day, ArrayList<Task> tasks) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View dayView = inflater.inflate(R.layout.day_view, weekDaysContainer, false);

        TextView dayTitle = dayView.findViewById(R.id.day_title);
        LinearLayout tasksContainer = dayView.findViewById(R.id.tasks_container);

        dayTitle.setText(day.format(dayFormatter));

        if (tasks.isEmpty()) {
            TextView noTaskView = new TextView(this);
            noTaskView.setText("No tasks for this day.");
            noTaskView.setPadding(16, 8, 16, 8);
            tasksContainer.addView(noTaskView);
        } else {
            for (Task task : tasks) {
                TextView taskView = new TextView(this);
                String taskDetails = task.getFromToString() + " - " + task.getToToString() + ": " + task.getTask();
                taskView.setText(taskDetails);
                taskView.setPadding(16, 8, 16, 8);
                tasksContainer.addView(taskView);
            }
        }

        weekDaysContainer.addView(dayView);
    }
}
