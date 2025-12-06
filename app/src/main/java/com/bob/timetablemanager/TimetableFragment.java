package com.bob.timetablemanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.stream.Collectors;

@RequiresApi(api = Build.VERSION_CODES.O)
public class TimetableFragment extends Fragment {

    private Database database;
    private GridLayout timetableGrid;
    private ArrayList<ClassSession> allSessions;
    private SharedPreferences sharedPreferences;

    private final BroadcastReceiver classSavedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            onResume();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_timetable, container, false);

        sharedPreferences = getContext().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        database = new Database(getContext());
        timetableGrid = view.findViewById(R.id.timetable_grid);
        allSessions = new ArrayList<>();

        FloatingActionButton fab = view.findViewById(R.id.fab_add_class);
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), ClassEditorActivity.class);
            startActivity(intent);
        });

        LocalBroadcastManager.getInstance(getContext()).registerReceiver(classSavedReceiver, new IntentFilter("class-saved"));

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(classSavedReceiver);
    }

    @Override
    public void onResume() {
        super.onResume();
        allSessions = database.getAllClassSessions();
        refreshTimetable(allSessions);
    }

    public void filterTimetable(String query) {
        if (allSessions == null) {
            return; // No sessions to filter
        }
        
        if (query.isEmpty()) {
            refreshTimetable(allSessions);
        } else {
            ArrayList<ClassSession> filteredSessions = (ArrayList<ClassSession>) allSessions.stream()
                    .filter(session -> session.getSubject().toLowerCase().contains(query.toLowerCase()) ||
                            session.getTeacher().toLowerCase().contains(query.toLowerCase()) ||
                            session.getRoomNumber().toLowerCase().contains(query.toLowerCase()))
                    .collect(Collectors.toList());
            refreshTimetable(filteredSessions);
        }
    }

    private void refreshTimetable(ArrayList<ClassSession> sessions) {
        if (sessions == null) {
            sessions = new ArrayList<>(); // Use empty list if null
        }
        
        timetableGrid.removeAllViews();

        boolean useEthiopianTime = sharedPreferences.getBoolean("useEthiopianTime", false);

        // Add header row
        String[] days = {"Time", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (int i = 0; i < days.length; i++) {
            TextView header = new TextView(getContext());
            header.setText(days[i]);
            header.setGravity(Gravity.CENTER);
            header.setPadding(16, 16, 16, 16);
            header.setTextAppearance(android.R.style.TextAppearance_Material_Body1);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.rowSpec = GridLayout.spec(0);
            params.columnSpec = GridLayout.spec(i);
            timetableGrid.addView(header, params);
        }

        // Add time slots
        for (int i = 8; i < 18; i++) { // 8 AM to 5 PM
            TextView time = new TextView(getContext());
            if (useEthiopianTime) {
                time.setText(TimeConverter.toEthiopian(java.time.LocalTime.of(i, 0)));
            } else {
                time.setText(String.format("%02d:00", i));
            }
            time.setGravity(Gravity.CENTER);
            time.setPadding(16, 16, 16, 16);
            time.setTextAppearance(android.R.style.TextAppearance_Material_Body1);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.rowSpec = GridLayout.spec(i - 7);
            params.columnSpec = GridLayout.spec(0);
            timetableGrid.addView(time, params);
        }

        LayoutInflater inflater = LayoutInflater.from(getContext());

        for (ClassSession session : sessions) {
            int startHour = session.getStartTime().getHour();
            if (startHour < 8 || startHour >= 18) {
                continue; // Skip classes outside the visible time range
            }

            int row = startHour - 7;
            int col = session.getDayOfWeek();
            int rowSpan = session.getEndTime().getHour() - session.getStartTime().getHour();
            if (rowSpan <= 0) rowSpan = 1; // Ensure a minimum of 1-hour block

            View sessionView = inflater.inflate(R.layout.timetable_cell, timetableGrid, false);

            TextView subject = sessionView.findViewById(R.id.cell_subject);
            TextView teacher = sessionView.findViewById(R.id.cell_teacher);
            TextView room = sessionView.findViewById(R.id.cell_room);

            subject.setText(session.getSubject());
            teacher.setText(session.getTeacher());
            room.setText(session.getRoomNumber());

            Drawable newBackground = getContext().getDrawable(R.drawable.box).mutate();
            if (newBackground instanceof GradientDrawable) {
                ((GradientDrawable) newBackground).setColor(session.getColorID(getContext()));
            }
            sessionView.setBackground(newBackground);

            sessionView.setOnLongClickListener(v -> {
                new AlertDialog.Builder(getContext())
                        .setTitle("Edit or Delete Class")
                        .setItems(new CharSequence[]{"Edit", "Delete"}, (dialog, which) -> {
                            if (which == 0) { // Edit
                                Intent intent = new Intent(getActivity(), ClassEditorActivity.class);
                                intent.putExtra("CLASS_ID", session.getId());
                                startActivity(intent);
                            } else { // Delete
                                database.deleteClassSession(session);
                                onResume(); // Refresh the view
                            }
                        })
                        .show();
                return true;
            });

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.rowSpec = GridLayout.spec(row, rowSpan);
            params.columnSpec = GridLayout.spec(col);
            params.setGravity(Gravity.FILL);
            params.width = 200; // Adjust width as needed

            timetableGrid.addView(sessionView, params);
        }
    }
}
