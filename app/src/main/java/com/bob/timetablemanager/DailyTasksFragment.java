package com.bob.timetablemanager;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;

@RequiresApi(api = Build.VERSION_CODES.O)
public class DailyTasksFragment extends Fragment {

    private LocalDate showedDate;
    private ArrayList<Task> allTasksForDay;
    private ArrayList<Task> filteredTasks;
    private final DateTimeFormatter mainDate = DateTimeFormatter.ofPattern("EEEE dd/MM");
    private Database database;
    private TextView date;
    private ListAdapter listAdapter;
    private SharedPreferences sharedPreferences;

    private final BroadcastReceiver taskSavedReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            RefreshData();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_daily_tasks, container, false);

        sharedPreferences = getContext().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        date = view.findViewById(R.id.date);
        ImageView left = view.findViewById(R.id.left);
        ImageView right = view.findViewById(R.id.right);
        ListView listview = view.findViewById(R.id.listview);
        LinearLayout add = view.findViewById(R.id.add);

        allTasksForDay = new ArrayList<>();
        filteredTasks = new ArrayList<>();
        listAdapter = new ListAdapter();
        listview.setAdapter(listAdapter);
        database = new Database(getContext());

        showedDate = LocalDate.now();

        add.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), TaskEditor.class);
            intent.putExtra("Date", showedDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            startActivity(intent);
        });

        // Date navigation listeners
        date.setOnClickListener(v -> {
            // ... (rest of the method is the same)
        });
        left.setOnClickListener(v -> {
            showedDate = showedDate.minusDays(1);
            RefreshData();
        });
        right.setOnClickListener(v -> {
            showedDate = showedDate.plusDays(1);
            RefreshData();
        });

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        LocalBroadcastManager.getInstance(getContext()).registerReceiver(taskSavedReceiver, new IntentFilter("task-saved"));
        RefreshData();
    }

    @Override
    public void onPause() {
        super.onPause();
        LocalBroadcastManager.getInstance(getContext()).unregisterReceiver(taskSavedReceiver);
    }

    private void RefreshData() {
        date.setText(showedDate.format(mainDate));
        allTasksForDay.clear();
        allTasksForDay.addAll(database.getAllTasks(showedDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))));
        Collections.sort(allTasksForDay);
        filterTasks("");
    }

    public void filterTasks(String query) {
        filteredTasks.clear();
        if (query.isEmpty()) {
            filteredTasks.addAll(allTasksForDay);
        } else {
            for (Task task : allTasksForDay) {
                if (task.getTask().toLowerCase().contains(query.toLowerCase())) {
                    filteredTasks.add(task);
                }
            }
        }
        listAdapter.notifyDataSetChanged();
    }

    // ... (rest of the file is the same)
    public class ListAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return filteredTasks.size();
        }

        @Override
        public Object getItem(int i) {
            return filteredTasks.get(i);
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int i, View view, ViewGroup viewGroup) {
            LayoutInflater inflater = getLayoutInflater();
            @SuppressLint({"InflateParams", "ViewHolder"})
            View v = inflater.inflate(R.layout.task, null);

            TextView from = v.findViewById(R.id.from);
            TextView to = v.findViewById(R.id.to);
            TextView taskTextView = v.findViewById(R.id.task);
            CheckBox taskCheckbox = v.findViewById(R.id.task_checkbox);

            Task t = filteredTasks.get(i);

            boolean useEthiopianTime = sharedPreferences.getBoolean("useEthiopianTime", false);

            if (useEthiopianTime) {
                from.setText(TimeConverter.toEthiopian(t.getFrom()));
                to.setText(TimeConverter.toEthiopian(t.getTo()));
            } else {
                from.setText(t.getFromToString());
                to.setText(t.getToToString());
            }

            taskTextView.setText(t.getTask());
            taskCheckbox.setChecked(t.isDone());

            if (t.isDone()) {
                taskTextView.setPaintFlags(taskTextView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                taskTextView.setPaintFlags(taskTextView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            }

            taskCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                t.setDone(isChecked);
                database.updateTask(t, showedDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                if (isChecked) {
                    taskTextView.setPaintFlags(taskTextView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                } else {
                    taskTextView.setPaintFlags(taskTextView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                }
            });

            GradientDrawable newBackground = (GradientDrawable) getContext().getDrawable(R.drawable.box).mutate();
            newBackground.setColor(t.getColorID(getContext()));
            taskTextView.setBackground(newBackground);

            taskTextView.setOnLongClickListener(v2 -> {
                Intent intent = new Intent(getContext(), TaskEditor.class);
                intent.putExtra("ID", t.getID());
                intent.putExtra("Task", t.getTask());
                intent.putExtra("From", t.getFromToString());
                intent.putExtra("To", t.getToToString());
                intent.putExtra("Color", t.getColor());
                intent.putExtra("Date", showedDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                startActivity(intent);
                return true;
            });

            return v;
        }
    }

}
