
package com.example.studentplanner;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Exams extends AppCompatActivity {

    Spinner spExamSubject;

    Button btnExamDate, btnExamTime, btnAddExam;

    TextView btnBackExams, tvUpcomingExamsCount, tvNoExams;

    EditText etExamRoom;

    LinearLayout examsContainer;

    DatabaseHelper databaseHelper;

    ArrayList<String> subjectNames = new ArrayList<>();

    String selectedDate = "";
    String selectedTime = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exams);

        spExamSubject = findViewById(R.id.spExamSubject);

        btnExamDate = findViewById(R.id.btnExamDate);
        btnExamTime = findViewById(R.id.btnExamTime);
        btnAddExam = findViewById(R.id.btnAddExam);

        btnBackExams = findViewById(R.id.btnBackExams);

        tvUpcomingExamsCount = findViewById(R.id.tvUpcomingExamsCount);
        tvNoExams = findViewById(R.id.tvNoExams);

        etExamRoom = findViewById(R.id.etExamRoom);

        examsContainer = findViewById(R.id.examsContainer);

        databaseHelper = new DatabaseHelper(this);

        loadSubjectNames();

        btnBackExams.setOnClickListener(v -> finish());

        btnExamDate.setOnClickListener(v -> chooseDate());

        btnExamTime.setOnClickListener(v -> chooseTime());

        btnAddExam.setOnClickListener(v -> addExam());

        loadExams();
    }

    private void loadSubjectNames() {

        subjectNames.clear();

        Cursor cursor = databaseHelper.getAllSubjects();

        if (cursor != null) {

            while (cursor.moveToNext()) {

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("subjectName"));

                if (!subjectNames.contains(name)) {
                    subjectNames.add(name);
                }
            }

            cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                subjectNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spExamSubject.setAdapter(adapter);

        if (subjectNames.isEmpty()) {

            Toast.makeText(this,
                    "Please add subjects first in My Subjects",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void chooseDate() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    selectedDate = String.format(
                            Locale.getDefault(),
                            "%04d-%02d-%02d",
                            year, month + 1, day
                    );

                    btnExamDate.setText(
                            String.format(
                                    Locale.getDefault(),
                                    "%02d/%02d/%04d",
                                    day, month + 1, year
                            )
                    );
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000);

        dialog.show();
    }

    private void chooseTime() {

        Calendar calendar = Calendar.getInstance();

        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hour, minute) -> {

                    selectedTime = String.format(
                            Locale.getDefault(),
                            "%02d:%02d",
                            hour, minute
                    );

                    btnExamTime.setText(
                            new SimpleDateFormat(
                                    "hh:mm a",
                                    Locale.getDefault()
                            ).format(calendarTime(hour, minute).getTime())
                    );
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                false
        );

        dialog.show();
    }

    private Calendar calendarTime(int hour, int minute) {

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);

        return calendar;
    }

    private void addExam() {

        if (subjectNames.isEmpty() || spExamSubject.getSelectedItem() == null) {

            Toast.makeText(this,
                    "Please add a subject first",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        String subject = spExamSubject.getSelectedItem().toString();

        String room = etExamRoom.getText().toString().trim();

        if (selectedDate.isEmpty() || selectedTime.isEmpty()
                || room.isEmpty()) {

            Toast.makeText(this,
                    "Please fill in all exam details",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        if (!isUpcoming(selectedDate, selectedTime)) {

            Toast.makeText(this,
                    "Please select a future exam date and time",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        long result = databaseHelper.addExam(
                subject,
                selectedDate,
                selectedTime,
                room
        );

        if (result != -1) {

            etExamRoom.setText("");

            selectedDate = "";
            selectedTime = "";

            btnExamDate.setText("Select Date");
            btnExamTime.setText("Select Time");

            loadExams();

            Toast.makeText(this,
                    "Exam Added Successfully",
                    Toast.LENGTH_SHORT).show();

        } else {

            Toast.makeText(this,
                    "Error adding exam",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void loadExams() {

        examsContainer.removeAllViews();

        int upcomingCount = 0;

        Cursor cursor = databaseHelper.getAllExams();

        if (cursor != null) {

            while (cursor.moveToNext()) {

                int examId = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id"));

                String subject = cursor.getString(
                        cursor.getColumnIndexOrThrow("subject"));

                String date = cursor.getString(
                        cursor.getColumnIndexOrThrow("date"));

                String time = cursor.getString(
                        cursor.getColumnIndexOrThrow("time"));

                String room = cursor.getString(
                        cursor.getColumnIndexOrThrow("room"));

                if (isUpcoming(date, time)) {

                    upcomingCount++;

                    addExamCard(
                            subject,
                            date,
                            time,
                            room,
                            examId
                    );
                }
            }

            cursor.close();
        }

        tvUpcomingExamsCount.setText(
                String.valueOf(upcomingCount));

        tvNoExams.setVisibility(
                upcomingCount == 0
                        ? TextView.VISIBLE
                        : TextView.GONE
        );
    }

    private boolean isUpcoming(String date, String time) {

        try {

            SimpleDateFormat format = new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm",
                    Locale.getDefault()
            );

            format.setLenient(false);

            Date examDate = format.parse(date + " " + time);

            return examDate != null
                    && examDate.getTime() > System.currentTimeMillis();

        } catch (Exception e) {

            return false;
        }
    }

    private void addExamCard(
            String subject,
            String date,
            String time,
            String room,
            int examId) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(16), dp(17), dp(16));
        card.setBackground(createBackground(0xFFEAF0FC, 18));
        card.setElevation(dp(3));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(params);

        TextView name = new TextView(this);

        name.setText("📘  " + subject);
        name.setTextSize(18);
        name.setTextColor(Color.rgb(23, 54, 93));
        name.setTypeface(null, Typeface.BOLD);

        card.addView(name);

        TextView details = new TextView(this);

        details.setText(
                "📅  " + date +
                        "\n⏰  " + formatTime(time) +
                        "\n📍  " + room
        );

        details.setTextSize(14);
        details.setTextColor(Color.DKGRAY);
        details.setLineSpacing(dp(5), 1);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        detailsParams.topMargin = dp(10);

        details.setLayoutParams(detailsParams);

        card.addView(details);

        Button deleteButton = new Button(this);

        deleteButton.setText("Delete Exam");
        deleteButton.setAllCaps(false);
        deleteButton.setTextColor(Color.WHITE);

        deleteButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(190, 65, 65)
                )
        );

        LinearLayout.LayoutParams deleteParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(45)
                );

        deleteParams.gravity = Gravity.END;
        deleteParams.topMargin = dp(8);

        deleteButton.setLayoutParams(deleteParams);

        deleteButton.setOnClickListener(v -> {

            new AlertDialog.Builder(this)
                    .setTitle("Delete Exam")
                    .setMessage("Are you sure you want to delete this exam?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        deleteExam(examId);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        card.addView(deleteButton);

        examsContainer.addView(card);
    }

    private void deleteExam(int examId) {

        int result = databaseHelper.deleteExam(examId);

        if (result > 0) {

            loadExams();

            Toast.makeText(this,
                    "Exam Deleted",
                    Toast.LENGTH_SHORT).show();

        } else {

            Toast.makeText(this,
                    "Error deleting exam",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private String formatTime(String time) {

        try {

            SimpleDateFormat input = new SimpleDateFormat(
                    "HH:mm", Locale.getDefault());

            SimpleDateFormat output = new SimpleDateFormat(
                    "hh:mm a", Locale.getDefault());

            Date date = input.parse(time);

            return output.format(date);

        } catch (Exception e) {

            return time;
        }
    }

    private GradientDrawable createBackground(
            int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {

        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();

        loadSubjectNames();
        loadExams();
    }
}
