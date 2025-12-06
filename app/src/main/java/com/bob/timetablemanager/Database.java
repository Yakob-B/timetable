package com.bob.timetablemanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

@RequiresApi(api = Build.VERSION_CODES.O)
public class Database extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "TimetableDatabase";
    private static final int DATABASE_VERSION = 6; // Force upgrade for the self-healing check.

    // Timetable table
    private static final String TABLE_TIMETABLE = "timetable";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_SUBJECT = "subject";
    private static final String COLUMN_TEACHER = "teacher";
    private static final String COLUMN_ROOM = "room";
    private static final String COLUMN_DAY_OF_WEEK = "day_of_week";
    private static final String COLUMN_START_TIME = "start_time";
    private static final String COLUMN_END_TIME = "end_time";
    private static final String COLUMN_COLOR = "color";

    public Database(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TIMETABLE_TABLE = "CREATE TABLE " + TABLE_TIMETABLE + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_SUBJECT + " TEXT,"
                + COLUMN_TEACHER + " TEXT,"
                + COLUMN_ROOM + " TEXT,"
                + COLUMN_DAY_OF_WEEK + " INTEGER,"
                + COLUMN_START_TIME + " TEXT,"
                + COLUMN_END_TIME + " TEXT,"
                + COLUMN_COLOR + " TEXT" + ")";
        db.execSQL(CREATE_TIMETABLE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // This is now a failsafe. The primary logic is in checkTable.
        if (oldVersion < 6) {
            ArrayList<String> tableNames = new ArrayList<>();
            Cursor c = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'android_metadata' AND name NOT LIKE 'sqlite_sequence'", null);
            if (c.moveToFirst()) {
                while (!c.isAfterLast()) {
                    tableNames.add(c.getString(0));
                    c.moveToNext();
                }
            }
            c.close();

            for (String table : tableNames) {
                try {
                    db.execSQL("ALTER TABLE `" + table + "` ADD COLUMN Color TEXT;");
                } catch (Exception e) {
                    // Column probably already exists, which is fine.
                }
            }
        }
    }

    public void checkTable(String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("CREATE TABLE IF NOT EXISTS `" + date + "` (`ID` INTEGER, `TASK` TEXT, `From` TEXT, `To` TEXT, `Color` TEXT, `IS_DONE` INTEGER DEFAULT 0)");

        // Self-healing: Check for the 'Color' column and add it if it's missing.
        try {
            Cursor cursor = db.rawQuery("SELECT * FROM `" + date + "` LIMIT 1", null);
            int colorIndex = cursor.getColumnIndex("Color");
            cursor.close();

            if (colorIndex == -1) {
                db.execSQL("ALTER TABLE `" + date + "` ADD COLUMN Color TEXT;");
            }
        } catch (Exception e) {
            // Failsafe for a truly malformed table.
            db.execSQL("DROP TABLE IF EXISTS `" + date + "`");
            db.execSQL("CREATE TABLE IF NOT EXISTS `" + date + "` (`ID` INTEGER, `TASK` TEXT, `From` TEXT, `To` TEXT, `Color` TEXT, `IS_DONE` INTEGER DEFAULT 0)");
        }
    }

    public long addTask(Task t, String date) {
        checkTable(date);
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("INSERT INTO `" + date + "` (ID, TASK, `From`, `To`, Color, IS_DONE) VALUES (?, ?, ?, ?, ?, ?)",
                    new Object[]{t.getID(), t.getTask(), t.getFromToString(), t.getToToString(), t.getColor(), t.isDone() ? 1 : 0});
            return 1; // Success
        } catch (Exception e) {
            e.printStackTrace();
            return -1; // Failure
        }
    }

    public ArrayList<Task> getAllTasks(String date) {
        checkTable(date);
        SQLiteDatabase db = this.getReadableDatabase();
        ArrayList<Task> tasks = new ArrayList<>();
        Cursor cursor = db.rawQuery("SELECT * FROM `" + date + "`", null);
        if (cursor.moveToFirst()) {
            do {
                Task t = new Task();
                t.setID(cursor.getInt(0));
                t.setTask(cursor.getString(1));

                String fromString = cursor.getString(2);
                if (fromString != null && !fromString.isEmpty()) {
                    t.setFrom(fromString);
                }

                String toString = cursor.getString(3);
                if (toString != null && !toString.isEmpty()) {
                    t.setTo(toString);
                }

                int colorColumnIndex = cursor.getColumnIndex("Color");
                if (colorColumnIndex != -1) {
                    t.setColor(cursor.getString(colorColumnIndex));
                } else {
                    t.setColor("Rose");
                }

                int isDoneIndex = cursor.getColumnIndex("IS_DONE");
                if(isDoneIndex != -1) {
                    t.setDone(cursor.getInt(isDoneIndex) == 1);
                } else {
                    t.setDone(false);
                }
                tasks.add(t);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return tasks;
    }

    public int getNextID(String date) {
        checkTable(date);
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT MAX(ID) FROM `" + date + "`", null);
        int id = 0;
        if (cursor != null && cursor.moveToFirst()) {
            id = cursor.getInt(0);
        }
        if (cursor != null) {
            cursor.close();
        }
        return id + 1;
    }

    public void updateTask(Task t, String date) {
        checkTable(date);
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("UPDATE `" + date + "` SET TASK = ?, `From` = ?, `To` = ?, Color = ?, IS_DONE = ? WHERE ID = ?",
                new Object[]{t.getTask(), t.getFromToString(), t.getToToString(), t.getColor(), t.isDone() ? 1 : 0, t.getID()});
    }

    public void deleteTask(int id, String date) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM `" + date + "` WHERE ID = ?", new Object[]{id});
    }

    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    public long addClassSession(ClassSession session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT, session.getSubject());
        values.put(COLUMN_TEACHER, session.getTeacher());
        values.put(COLUMN_ROOM, session.getRoomNumber());
        values.put(COLUMN_DAY_OF_WEEK, session.getDayOfWeek());
        values.put(COLUMN_START_TIME, session.getStartTime().format(timeFormatter));
        values.put(COLUMN_END_TIME, session.getEndTime().format(timeFormatter));
        values.put(COLUMN_COLOR, session.getColor());
        return db.insert(TABLE_TIMETABLE, null, values);
    }

    @NonNull
    public ArrayList<ClassSession> getAllClassSessions() {
        ArrayList<ClassSession> sessionList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_TIMETABLE, null);
        if (cursor.moveToFirst()) {
            do {
                ClassSession session = new ClassSession();
                session.setId(cursor.getInt(0));
                session.setSubject(cursor.getString(1));
                session.setTeacher(cursor.getString(2));
                session.setRoomNumber(cursor.getString(3));
                session.setDayOfWeek(cursor.getInt(4));
                session.setStartTime(LocalTime.parse(cursor.getString(5), timeFormatter));
                session.setEndTime(LocalTime.parse(cursor.getString(6), timeFormatter));
                session.setColor(cursor.getString(7));
                sessionList.add(session);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return sessionList;
    }

    @Nullable
    public ClassSession getClassSessionById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.query(TABLE_TIMETABLE, null, COLUMN_ID + "=?", new String[]{String.valueOf(id)}, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                ClassSession session = new ClassSession();
                session.setId(cursor.getInt(0));
                session.setSubject(cursor.getString(1));
                session.setTeacher(cursor.getString(2));
                session.setRoomNumber(cursor.getString(3));
                session.setDayOfWeek(cursor.getInt(4));
                session.setStartTime(LocalTime.parse(cursor.getString(5), timeFormatter));
                session.setEndTime(LocalTime.parse(cursor.getString(6), timeFormatter));
                session.setColor(cursor.getString(7));
                return session;
            }
        } catch (Exception e) {
            // Log error if needed
            e.printStackTrace();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }

    public int updateClassSession(ClassSession session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT, session.getSubject());
        values.put(COLUMN_TEACHER, session.getTeacher());
        values.put(COLUMN_ROOM, session.getRoomNumber());
        values.put(COLUMN_DAY_OF_WEEK, session.getDayOfWeek());
        values.put(COLUMN_START_TIME, session.getStartTime().format(timeFormatter));
        values.put(COLUMN_END_TIME, session.getEndTime().format(timeFormatter));
        values.put(COLUMN_COLOR, session.getColor());
        return db.update(TABLE_TIMETABLE, values, COLUMN_ID + " = ?", new String[]{String.valueOf(session.getId())});
    }

    public void deleteClassSession(ClassSession session) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_TIMETABLE, COLUMN_ID + " = ?", new String[]{String.valueOf(session.getId())});
    }
}
