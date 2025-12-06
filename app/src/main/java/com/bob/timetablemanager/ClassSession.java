package com.bob.timetablemanager;

import android.content.Context;
import androidx.core.content.res.ResourcesCompat;

import java.time.LocalTime;

public class ClassSession {
    private int id;
    private String subject;
    private String teacher;
    private String roomNumber;
    private int dayOfWeek; // 1 for Monday, 7 for Sunday
    private LocalTime startTime;
    private LocalTime endTime;
    private String color;

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public int getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(int dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public int getColorID(Context context) {
        int c;
        if (color == null) {
            return ResourcesCompat.getColor(context.getResources(), R.color.rose, null);
        }
        switch (color) {
            case "Blue":
                c = ResourcesCompat.getColor(context.getResources(), R.color.blue, null);
                break;
            case "Green":
                c = ResourcesCompat.getColor(context.getResources(), R.color.green, null);
                break;
            case "Red":
                c = ResourcesCompat.getColor(context.getResources(), R.color.red, null);
                break;
            case "Yellow":
                c = ResourcesCompat.getColor(context.getResources(), R.color.yellow, null);
                break;
            case "Orange":
                c = ResourcesCompat.getColor(context.getResources(), R.color.orange, null);
                break;
            case "Purple":
                c = ResourcesCompat.getColor(context.getResources(), R.color.purple, null);
                break;
            case "Grey":
                c = ResourcesCompat.getColor(context.getResources(), R.color.grey, null);
                break;
            default:
                c = ResourcesCompat.getColor(context.getResources(), R.color.rose, null);
        }
        return c;
    }
}
