
package com.example.studentplanner;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MySubjects extends AppCompatActivity {

    EditText etSubjectName, etDoctorName;
    EditText etCreditHours, etSection, etRoom;

    Button btnAddSubject, btnBackHome;
    LinearLayout subjectsContainer;

    DatabaseHelper databaseHelper;

    int[] cardColors = {
            0xFFEAF0FC,
            0xFFE8F8F5,
            0xFFFFF6DF,
            0xFFF7EDFC
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_subjects);

        etSubjectName = findViewById(R.id.etSubjectName);
        etDoctorName = findViewById(R.id.etDoctorName);
        etCreditHours = findViewById(R.id.etCreditHours);
        etSection = findViewById(R.id.etSection);
        etRoom = findViewById(R.id.etRoom);

        btnAddSubject = findViewById(R.id.btnAddSubject);
        btnBackHome = findViewById(R.id.btnBackHome);

        subjectsContainer = findViewById(R.id.subjectsContainer);

        databaseHelper = new DatabaseHelper(this);

        loadSubjects();

        btnAddSubject.setOnClickListener(v -> addSubject());

        btnBackHome.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MySubjects.this,
                    MainActivity.class
            );

            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null) {
            loadSubjects();
        }
    }

    private void addSubject() {

        String subjectName = etSubjectName.getText().toString().trim();
        String doctorName = etDoctorName.getText().toString().trim();
        String creditHours = etCreditHours.getText().toString().trim();
        String section = etSection.getText().toString().trim();
        String room = etRoom.getText().toString().trim();

        if (subjectName.isEmpty() || doctorName.isEmpty()
                || creditHours.isEmpty() || section.isEmpty()
                || room.isEmpty()) {

            Toast.makeText(this, "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        databaseHelper.addSubject(
                subjectName,
                doctorName,
                creditHours,
                section,
                room
        );

        loadSubjects();

        etSubjectName.setText("");
        etDoctorName.setText("");
        etCreditHours.setText("");
        etSection.setText("");
        etRoom.setText("");

        Toast.makeText(this, "Subject Added Successfully",
                Toast.LENGTH_SHORT).show();
    }

    private void loadSubjects() {

        subjectsContainer.removeAllViews();

        Cursor cursor = databaseHelper.getAllSubjects();

        if (cursor != null) {

            while (cursor.moveToNext()) {

                int subjectId = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id"));

                String subjectName = cursor.getString(
                        cursor.getColumnIndexOrThrow("subjectName"));

                String doctorName = cursor.getString(
                        cursor.getColumnIndexOrThrow("doctorName"));

                String creditHours = cursor.getString(
                        cursor.getColumnIndexOrThrow("creditHours"));

                String section = cursor.getString(
                        cursor.getColumnIndexOrThrow("section"));

                String room = cursor.getString(
                        cursor.getColumnIndexOrThrow("room"));

                addSubjectCard(
                        subjectId,
                        subjectName,
                        doctorName,
                        creditHours,
                        section,
                        room
                );
            }

            cursor.close();
        }
    }

    private void addSubjectCard(int subjectId,
                                String subjectName,
                                String doctorName,
                                String creditHours,
                                String section,
                                String room) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        card.setBackground(createBackground(
                cardColors[subjectsContainer.getChildCount() % cardColors.length],
                20
        ));

        card.setElevation(dp(3));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(cardParams);

        TextView icon = new TextView(this);
        icon.setText("📚");
        icon.setTextSize(25);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(createBackground(Color.WHITE, 14));

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(55), dp(55));

        iconParams.setMargins(0, 0, dp(14), 0);
        icon.setLayoutParams(iconParams);

        card.addView(icon);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        details.setLayoutParams(detailsParams);

        TextView name = new TextView(this);
        name.setText(subjectName);
        name.setTextSize(18);
        name.setTextColor(Color.rgb(23, 54, 93));
        name.setTypeface(null, android.graphics.Typeface.BOLD);

        details.addView(name);

        TextView doctor = new TextView(this);
        doctor.setText("Doctor: " + doctorName);
        doctor.setTextSize(14);
        doctor.setTextColor(Color.rgb(90, 90, 90));

        LinearLayout.LayoutParams doctorParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        doctorParams.topMargin = dp(5);
        doctor.setLayoutParams(doctorParams);

        details.addView(doctor);

        TextView hours = new TextView(this);
        hours.setText("Credit Hours: " + creditHours);
        hours.setTextSize(14);
        hours.setTextColor(Color.rgb(90, 90, 90));

        details.addView(hours);

        TextView sectionRoom = new TextView(this);
        sectionRoom.setText(
                "Section: " + section + "   |   Room: " + room
        );
        sectionRoom.setTextSize(13);
        sectionRoom.setTextColor(Color.rgb(100, 100, 100));

        details.addView(sectionRoom);

        TextView tap = new TextView(this);
        tap.setText("Tap to view details  →");
        tap.setTextSize(12);
        tap.setTextColor(Color.rgb(23, 54, 93));

        LinearLayout.LayoutParams tapParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        tapParams.topMargin = dp(7);
        tap.setLayoutParams(tapParams);

        details.addView(tap);

        card.addView(details);

        card.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MySubjects.this,
                    SubjectDetails.class
            );

            intent.putExtra("subjectName", subjectName);
            intent.putExtra("doctorName", doctorName);
            intent.putExtra("creditHours", creditHours);
            intent.putExtra("section", section);
            intent.putExtra("room", room);

            startActivity(intent);
        });

        // Long press on a subject to delete it
        card.setOnLongClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Delete Subject")
                    .setMessage("Delete \"" + subjectName + "\"? Its tasks and exams will stay.")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        databaseHelper.deleteSubject(subjectId);
                        loadSubjects();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });

        subjectsContainer.addView(card);
    }

    private GradientDrawable createBackground(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }
}
