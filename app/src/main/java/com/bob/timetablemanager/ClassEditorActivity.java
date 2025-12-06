package com.bob.timetablemanager;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Calendar;

@RequiresApi(api = Build.VERSION_CODES.O)
public class ClassEditorActivity extends AppCompatActivity implements EthiopianTimePickerFragment.OnTimeSetListener {

    private EditText editSubject, editTeacher, editRoom, editStartTime, editEndTime;
    private Spinner spinnerDayOfWeek, spinnerColor;
    private Database database;
    private LocalTime startTime, endTime;
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
    private ClassSession existingSession;
    private boolean isSettingStartTime;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_class_editor);

        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);
        database = new Database(this);

        editSubject = findViewById(R.id.edit_subject);
        editTeacher = findViewById(R.id.edit_teacher);
        editRoom = findViewById(R.id.edit_room);
        editStartTime = findViewById(R.id.edit_start_time);
        editEndTime = findViewById(R.id.edit_end_time);
        spinnerDayOfWeek = findViewById(R.id.spinner_day_of_week);
        spinnerColor = findViewById(R.id.spinner_color);
        Button buttonSave = findViewById(R.id.button_save);

        ArrayAdapter<CharSequence> dayAdapter = ArrayAdapter.createFromResource(this,
                R.array.days_of_week, android.R.layout.simple_spinner_item);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDayOfWeek.setAdapter(dayAdapter);

        ArrayAdapter<CharSequence> colorAdapter = ArrayAdapter.createFromResource(this,
                R.array.color_options, android.R.layout.simple_spinner_item);
        colorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerColor.setAdapter(colorAdapter);

        int classId = getIntent().getIntExtra("CLASS_ID", -1);
        if (classId != -1) {
            loadExistingSession(classId);
        }

        editStartTime.setOnClickListener(v -> {
            isSettingStartTime = true;
            showTimePicker();
        });
        editEndTime.setOnClickListener(v -> {
            isSettingStartTime = false;
            showTimePicker();
        });

        buttonSave.setOnClickListener(v -> saveClassSession());
    }

    private void loadExistingSession(int id) {
        existingSession = database.getClassSessionById(id);
        if (existingSession != null) {
            editSubject.setText(existingSession.getSubject());
            editTeacher.setText(existingSession.getTeacher());
            editRoom.setText(existingSession.getRoomNumber());
            spinnerDayOfWeek.setSelection(existingSession.getDayOfWeek() - 1);
            String[] colors = getResources().getStringArray(R.array.color_options);
            spinnerColor.setSelection(Arrays.asList(colors).indexOf(existingSession.getColor()));
            startTime = existingSession.getStartTime();
            endTime = existingSession.getEndTime();
            updateTimes();
        }
    }

    private void showTimePicker() {
        if (sharedPreferences.getBoolean("useEthiopianTime", false)) {
            EthiopianTimePickerFragment ethiopianTimePicker = new EthiopianTimePickerFragment();
            ethiopianTimePicker.setOnTimeSetListener(this);
            ethiopianTimePicker.show(getSupportFragmentManager(), "EthiopianTimePicker");
        } else {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                    (view, hourOfDay, minuteOfHour) -> {
                        if (isSettingStartTime) {
                            startTime = LocalTime.of(hourOfDay, minuteOfHour);
                        } else {
                            endTime = LocalTime.of(hourOfDay, minuteOfHour);
                        }
                        updateTimes();
                    }, hour, minute, true);
            timePickerDialog.show();
        }
    }

    @Override
    public void onTimeSet(int hour, int minute, boolean isDay) {
        LocalTime selectedTime = TimeConverter.fromEthiopian(hour, minute, isDay);
        if (isSettingStartTime) {
            startTime = selectedTime;
        } else {
            endTime = selectedTime;
        }
        updateTimes();
    }

    private void updateTimes() {
        boolean useEthiopianTime = sharedPreferences.getBoolean("useEthiopianTime", false);
        if (useEthiopianTime) {
            if(startTime != null) editStartTime.setText(TimeConverter.toEthiopian(startTime));
            if(endTime != null) editEndTime.setText(TimeConverter.toEthiopian(endTime));
        } else {
            if(startTime != null) editStartTime.setText(startTime.format(timeFormatter));
            if(endTime != null) editEndTime.setText(endTime.format(timeFormatter));
        }
    }

    private void saveClassSession() {
        String subject = editSubject.getText().toString();
        String teacher = editTeacher.getText().toString();
        String room = editRoom.getText().toString();
        int dayOfWeek = spinnerDayOfWeek.getSelectedItemPosition() + 1;
        String color = spinnerColor.getSelectedItem().toString();

        if (subject.isEmpty() || startTime == null || endTime == null) {
            Toast.makeText(this, "Please fill out all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (existingSession == null) {
            existingSession = new ClassSession();
        }

        existingSession.setSubject(subject);
        existingSession.setTeacher(teacher);
        existingSession.setRoomNumber(room);
        existingSession.setDayOfWeek(dayOfWeek);
        existingSession.setColor(color);
        existingSession.setStartTime(startTime);
        existingSession.setEndTime(endTime);

        long id = existingSession.getId();
        if (id == 0) {
            id = database.addClassSession(existingSession);
            existingSession.setId((int) id);
        } else {
            database.updateClassSession(existingSession);
        }

        scheduleClassReminder(existingSession);

        Intent intent = new Intent("class-saved");
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);

        Toast.makeText(this, "Class saved!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void scheduleClassReminder(ClassSession session) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        
        // Check if we can schedule exact alarms on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Toast.makeText(this, "Permission to schedule exact alarms is required for reminders", Toast.LENGTH_LONG).show();
                return;
            }
        }
        
        // Check notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notification permission is required for reminders", Toast.LENGTH_LONG).show();
                return;
            }
        }
        
        Intent intent = new Intent(this, NotificationReceiver.class);
        intent.putExtra("Task", "Class starting soon: " + session.getSubject());
        intent.putExtra("ID", session.getId());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, session.getId(), intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        SharedPreferences sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);
        int reminderTimePosition = sharedPreferences.getInt("reminderTimePosition", 1);
        int reminderMinutes = 30; // Default
        if(reminderTimePosition == 0) reminderMinutes = 15;
        if(reminderTimePosition == 2) reminderMinutes = 60;
        
        // Pass the reminder minutes to the notification receiver
        intent.putExtra("ReminderMinutes", reminderMinutes);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, session.getDayOfWeek() + 1);
        calendar.set(Calendar.HOUR_OF_DAY, session.getStartTime().getHour());
        calendar.set(Calendar.MINUTE, session.getStartTime().getMinute());
        calendar.set(Calendar.SECOND, 0);
        calendar.add(Calendar.MINUTE, -reminderMinutes);

        if(calendar.getTimeInMillis() < System.currentTimeMillis()){
            calendar.add(Calendar.WEEK_OF_YEAR, 1);
        }

        alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY * 7, pendingIntent);
        Toast.makeText(this, "Reminder scheduled " + reminderMinutes + " minutes before class", Toast.LENGTH_SHORT).show();
    }
}
