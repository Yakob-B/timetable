package com.bob.timetablemanager;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import android.annotation.SuppressLint;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DecimalFormat;
import java.time.LocalTime;

@RequiresApi(api = Build.VERSION_CODES.O)
public class TaskEditor extends AppCompatActivity implements EthiopianTimePickerFragment.OnTimeSetListener {

    private Task t;
    private TextView from, to;
    private boolean isSettingFromTime;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_editor);

        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);

        EditText task = findViewById(R.id.task);
        from = findViewById(R.id.from);
        to = findViewById(R.id.to);
        Spinner color = findViewById(R.id.color);
        Button submit = findViewById(R.id.submit);
        TextView delete = findViewById(R.id.delete);

        Database database = new Database(this);
        t = new Task();
        String date = getIntent().getStringExtra("Date");

        String[] colors = {"Rose", "Blue", "Green", "Red", "Yellow", "Orange", "Purple", "Grey"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, colors);
        color.setAdapter(adapter);

        if (getIntent().hasExtra("ID")) { // Check for ID to determine if it's an edit
            t.setID(getIntent().getIntExtra("ID", 0));
            t.setTask(getIntent().getStringExtra("Task"));
            t.setFrom(getIntent().getStringExtra("From"));
            t.setTo(getIntent().getStringExtra("To"));
            t.setColor(getIntent().getStringExtra("Color"));
            color.setSelection(adapter.getPosition(t.getColor()));
            task.setText(t.getTask());
        } else {
            t.setID(database.getNextID(date)); // Only get a new ID for a new task
        }

        updateTimeLabels();

        submit.setOnClickListener(v -> {
            if (task.getText().toString().isEmpty()) {
                task.setError("Task cannot be empty");
                return;
            }
            t.setTask(task.getText().toString());

            boolean success;
            if (getIntent().hasExtra("ID")) {
                database.updateTask(t, date);
                success = true; // Assume update is always successful for now
            } else {
                long result = database.addTask(t, date);
                success = result != -1;
            }

            if (success) {
                sendTaskSavedBroadcast();
                Toast.makeText(this, "Task saved successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Error saving task", Toast.LENGTH_SHORT).show();
            }
        });

        delete.setOnClickListener(v -> {
            if (getIntent().hasExtra("ID")) {
                database.deleteTask(t.getID(), date);
                sendTaskSavedBroadcast();
                Toast.makeText(this, "Task deleted successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                finish();
            }
        });

        if (!getIntent().hasExtra("ID")) {
            delete.setVisibility(View.GONE);
        }

        from.setOnClickListener(v -> {
            isSettingFromTime = true;
            showTimePicker();
        });

        to.setOnClickListener(v -> {
            isSettingFromTime = false;
            showTimePicker();
        });

        color.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                t.setColor(color.getSelectedItem().toString());
                GradientDrawable background = (GradientDrawable) color.getBackground().mutate();
                background.setColor(t.getColorID(TaskEditor.this));
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
            }
        });

    }

    private void showTimePicker() {
        if (sharedPreferences.getBoolean("useEthiopianTime", false)) {
            EthiopianTimePickerFragment ethiopianTimePicker = new EthiopianTimePickerFragment();
            ethiopianTimePicker.setOnTimeSetListener(this);
            ethiopianTimePicker.show(getSupportFragmentManager(), "EthiopianTimePicker");
        } else {
            LocalTime initialTime = isSettingFromTime ? t.getFrom() : t.getTo();
            TimePickerDialog timePickerDialog = new TimePickerDialog(this, (timePicker, hh, mm) -> {
                String timeString = new DecimalFormat("00").format(hh) + ":" + new DecimalFormat("00").format(mm);
                if (isSettingFromTime) {
                    t.setFrom(timeString);
                } else {
                    t.setTo(timeString);
                }
                updateTimeLabels();
            }, initialTime.getHour(), initialTime.getMinute(), true);
            timePickerDialog.show();
        }
    }

    @Override
    public void onTimeSet(int hour, int minute, boolean isDay) {
        LocalTime selectedTime = TimeConverter.fromEthiopian(hour, minute, isDay);
        String timeString = new DecimalFormat("00").format(selectedTime.getHour()) + ":" + new DecimalFormat("00").format(selectedTime.getMinute());
        if (isSettingFromTime) {
            t.setFrom(timeString);
        } else {
            t.setTo(timeString);
        }
        updateTimeLabels();
    }

    private void updateTimeLabels() {
        boolean useEthiopianTime = sharedPreferences.getBoolean("useEthiopianTime", false);
        if (useEthiopianTime) {
            from.setText(TimeConverter.toEthiopian(t.getFrom()));
            to.setText(TimeConverter.toEthiopian(t.getTo()));
        } else {
            from.setText(t.getFromToString());
            to.setText(t.getToToString());
        }
    }

    private void sendTaskSavedBroadcast() {
        Intent intent = new Intent("task-saved");
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }
}
