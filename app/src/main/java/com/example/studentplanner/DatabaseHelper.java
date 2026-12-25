
package com.example.studentplanner;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "StudentPlanner.db";
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        migrateOldData(context);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE Subjects (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "subjectName TEXT NOT NULL," +
                "doctorName TEXT," +
                "creditHours INTEGER," +
                "section TEXT," +
                "room TEXT)");

        db.execSQL("CREATE TABLE Tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "subject TEXT," +
                "taskType TEXT," +
                "duration TEXT," +
                "count INTEGER DEFAULT 0," +
                "date TEXT," +
                "priority TEXT," +
                "startTime TEXT," +
                "endTime TEXT," +
                "reminderOption TEXT," +
                "relatedFileName TEXT," +
                "relatedFileUri TEXT," +
                "completed INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE Exams (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "subject TEXT NOT NULL," +
                "date TEXT," +
                "time TEXT," +
                "room TEXT)");

        db.execSQL("CREATE TABLE GPA (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "courseName TEXT NOT NULL," +
                "creditHours INTEGER NOT NULL," +
                "grade TEXT," +
                "gradePoint REAL)");

        db.execSQL("CREATE TABLE StudyStats (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "studyDate TEXT UNIQUE," +
                "studyMinutes INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE Settings (" +
                "settingKey TEXT PRIMARY KEY," +
                "settingValue TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add database upgrade instructions here when the schema changes.
    }

    // =========================
    // SUBJECTS
    // =========================

    public long addSubject(String name, String doctor,
                           String hours, String section, String room) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("subjectName", name);
        values.put("doctorName", doctor);
        values.put("creditHours", hours);
        values.put("section", section);
        values.put("room", room);

        return db.insert("Subjects", null, values);
    }

    public Cursor getAllSubjects() {
        SQLiteDatabase db = getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM Subjects ORDER BY id DESC",
                null
        );
    }

    public int updateSubject(int id, String name, String doctor,
                             int hours, String section, String room) {

        ContentValues values = new ContentValues();
        values.put("subjectName", name);
        values.put("doctorName", doctor);
        values.put("creditHours", hours);
        values.put("section", section);
        values.put("room", room);

        return getWritableDatabase().update(
                "Subjects", values, "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    public int deleteSubject(int id) {
        return getWritableDatabase().delete(
                "Subjects", "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    public int getSubjectsCount() {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM Subjects", null
        );

        int count = 0;

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        return count;
    }

    // =========================
    // TASKS
    // =========================

    public long addTask(String name, String subject, String taskType,
                        String duration, int count, String date,
                        String priority, String startTime, String endTime,
                        String reminderOption, String fileName,
                        String fileUri) {

        ContentValues values = new ContentValues();

        values.put("name", name);
        values.put("subject", subject);
        values.put("taskType", taskType);
        values.put("duration", duration);
        values.put("count", count);
        values.put("date", date);
        values.put("priority", priority);
        values.put("startTime", startTime);
        values.put("endTime", endTime);
        values.put("reminderOption", reminderOption);
        values.put("relatedFileName", fileName);
        values.put("relatedFileUri", fileUri);
        values.put("completed", 0);

        return getWritableDatabase().insert("Tasks", null, values);
    }

    public Cursor getAllTasks() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM Tasks ORDER BY id DESC",
                null
        );
    }

    public Cursor getActiveTasks() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM Tasks WHERE completed=0 ORDER BY id DESC",
                null
        );
    }

    public Cursor getCompletedTasks() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM Tasks WHERE completed=1 ORDER BY id DESC",
                null
        );
    }

    public int completeTask(int id) {

        ContentValues values = new ContentValues();
        values.put("completed", 1);

        return getWritableDatabase().update(
                "Tasks", values, "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    public int deleteTask(int id) {
        return getWritableDatabase().delete(
                "Tasks", "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    public int getTasksCount() {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM Tasks", null
        );

        int count = 0;

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        return count;
    }

    public int getCompletedTasksCount() {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM Tasks WHERE completed=1",
                null
        );

        int count = 0;

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        return count;
    }

    // =========================
    // EXAMS
    // =========================

    public long addExam(String subject, String date,
                        String time, String room) {

        ContentValues values = new ContentValues();

        values.put("subject", subject);
        values.put("date", date);
        values.put("time", time);
        values.put("room", room);

        return getWritableDatabase().insert(
                "Exams", null, values
        );
    }

    public Cursor getAllExams() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM Exams ORDER BY date ASC, time ASC",
                null
        );
    }

    public int updateExam(int id, String subject, String date,
                          String time, String room) {

        ContentValues values = new ContentValues();

        values.put("subject", subject);
        values.put("date", date);
        values.put("time", time);
        values.put("room", room);

        return getWritableDatabase().update(
                "Exams", values, "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    public int deleteExam(int id) {
        return getWritableDatabase().delete(
                "Exams", "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    // =========================
    // GPA
    // =========================

    public long addGpaCourse(String name, int hours,
                             String grade, double points) {

        ContentValues values = new ContentValues();

        values.put("courseName", name);
        values.put("creditHours", hours);
        values.put("grade", grade);
        values.put("gradePoint", points);

        return getWritableDatabase().insert(
                "GPA", null, values
        );
    }

    public Cursor getAllGpaCourses() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM GPA ORDER BY id DESC",
                null
        );
    }

    public int deleteGpaCourse(int id) {
        return getWritableDatabase().delete(
                "GPA", "id=?",
                new String[]{String.valueOf(id)}
        );
    }

    public double calculateGPA() {

        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT SUM(gradePoint * creditHours), " +
                        "SUM(creditHours) FROM GPA",
                null
        );

        double result = 0;

        if (cursor.moveToFirst()) {

            double totalPoints = cursor.getDouble(0);
            int totalHours = cursor.getInt(1);

            if (totalHours > 0) {
                result = totalPoints / totalHours;
            }
        }

        cursor.close();
        return result;
    }

    // =========================
    // STUDY STATISTICS
    // =========================

    public void addStudyMinutes(String date, int minutes) {

        SQLiteDatabase db = getWritableDatabase();

        db.execSQL(
                "INSERT OR IGNORE INTO StudyStats (studyDate, studyMinutes) VALUES (?, 0)",
                new Object[]{date}
        );
        db.execSQL(
                "UPDATE StudyStats SET studyMinutes = studyMinutes + ? WHERE studyDate = ?",
                new Object[]{minutes, date}
        );
    }

    public int getTotalStudyMinutes() {

        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT SUM(studyMinutes) FROM StudyStats",
                null
        );

        int total = 0;

        if (cursor.moveToFirst()) {
            total = cursor.getInt(0);
        }

        cursor.close();
        return total;
    }

    // =========================
    // OLD DATA MIGRATION
    // =========================

    private void migrateOldData(Context context) {

        SQLiteDatabase db = getWritableDatabase();

        Cursor check = db.rawQuery(
                "SELECT settingValue FROM Settings " +
                        "WHERE settingKey='old_data_migrated'",
                null
        );

        boolean alreadyMigrated = check.moveToFirst();
        check.close();

        if (alreadyMigrated) {
            return;
        }

        db.beginTransaction();

        try {

            // SUBJECTS

            SharedPreferences subjectPrefs =
                    context.getSharedPreferences(
                            "MySubjects", Context.MODE_PRIVATE
                    );

            JSONArray subjects = new JSONArray(
                    subjectPrefs.getString("subjects", "[]")
            );

            for (int i = 0; i < subjects.length(); i++) {

                JSONObject obj = subjects.getJSONObject(i);

                ContentValues values = new ContentValues();

                values.put("subjectName",
                        obj.optString("subjectName"));

                values.put("doctorName",
                        obj.optString("doctorName"));

                values.put("creditHours",
                        obj.optInt("creditHours"));

                values.put("section",
                        obj.optString("section"));

                values.put("room",
                        obj.optString("room"));

                db.insert("Subjects", null, values);
            }

            // TASKS

            SharedPreferences taskPrefs =
                    context.getSharedPreferences(
                            "MyTasks", Context.MODE_PRIVATE
                    );

            JSONArray tasks = new JSONArray(
                    taskPrefs.getString("tasks", "[]")
            );

            for (int i = 0; i < tasks.length(); i++) {

                JSONObject obj = tasks.getJSONObject(i);

                ContentValues values = new ContentValues();

                values.put("name", obj.optString("name"));
                values.put("subject", obj.optString("subject"));
                values.put("taskType", obj.optString("taskType"));
                values.put("duration", obj.optString("duration"));
                values.put("count", obj.optInt("count"));
                values.put("date", obj.optString("date"));
                values.put("priority", obj.optString("priority"));
                values.put("startTime", obj.optString("startTime"));
                values.put("endTime", obj.optString("endTime"));
                values.put("reminderOption", obj.optString("reminderOption"));
                values.put("relatedFileName", obj.optString("relatedFileName"));
                values.put("relatedFileUri", obj.optString("relatedFileUri"));
                values.put("completed", obj.optInt("completed", 0));

                db.insert("Tasks", null, values);
            }

            // EXAMS

            SharedPreferences examPrefs =
                    context.getSharedPreferences(
                            "Exams", Context.MODE_PRIVATE
                    );

            JSONArray exams = new JSONArray(
                    examPrefs.getString("exams", "[]")
            );

            for (int i = 0; i < exams.length(); i++) {

                JSONObject obj = exams.getJSONObject(i);

                ContentValues values = new ContentValues();

                values.put("subject", obj.optString("subject"));
                values.put("date", obj.optString("date"));
                values.put("time", obj.optString("time"));
                values.put("room", obj.optString("room"));

                db.insert("Exams", null, values);
            }

            // STUDY TIME

            SharedPreferences studyPrefs =
                    context.getSharedPreferences(
                            "StudyStats", Context.MODE_PRIVATE
                    );

            int oldMinutes = studyPrefs.getInt(
                    "totalStudyMinutes", 0
            );

            if (oldMinutes > 0) {

                ContentValues values = new ContentValues();

                values.put("studyDate", "legacy_total");
                values.put("studyMinutes", oldMinutes);

                db.insert("StudyStats", null, values);
            }

            ContentValues migration = new ContentValues();

            migration.put("settingKey", "old_data_migrated");
            migration.put("settingValue", "yes");

            db.insert("Settings", null, migration);

            db.setTransactionSuccessful();

        } catch (Exception e) {
            e.printStackTrace();

        } finally {
            db.endTransaction();
        }
    }
}
