package com.bob.timetablemanager;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.NumberPicker;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

public class EthiopianTimePickerFragment extends DialogFragment {

    public interface OnTimeSetListener {
        void onTimeSet(int hour, int minute, boolean isDay);
    }

    private OnTimeSetListener listener;

    public void setOnTimeSetListener(OnTimeSetListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_ethiopian_time_picker, container, false);

        NumberPicker hourPicker = view.findViewById(R.id.picker_hour);
        NumberPicker minutePicker = view.findViewById(R.id.picker_minute);
        NumberPicker periodPicker = view.findViewById(R.id.picker_period);
        Button setButton = view.findViewById(R.id.button_set_time);

        hourPicker.setMinValue(1);
        hourPicker.setMaxValue(12);

        minutePicker.setMinValue(0);
        minutePicker.setMaxValue(59);
        minutePicker.setFormatter(i -> String.format("%02d", i));

        periodPicker.setMinValue(0);
        periodPicker.setMaxValue(1);
        periodPicker.setDisplayedValues(new String[]{"Day", "Night"});

        setButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTimeSet(hourPicker.getValue(), minutePicker.getValue(), periodPicker.getValue() == 0);
            }
            dismiss();
        });

        return view;
    }
}
