
package com.example.studentplanner;

import android.database.Cursor;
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

public class GPAActivity extends AppCompatActivity {

    EditText etCourseName, etCreditHours;

    Spinner spGrade;

    LinearLayout coursesContainer;

    TextView tvGPAResult;

    DatabaseHelper databaseHelper;

    String[] grades = {
            "A (4.0)",
            "A- (3.7)",
            "B+ (3.3)",
            "B (3.0)",
            "B- (2.7)",
            "C+ (2.3)",
            "C (2.0)",
            "C- (1.7)",
            "D+ (1.3)",
            "D (1.0)",
            "F (0.0)"
    };

    double[] points = {
            4.0, 3.7, 3.3, 3.0, 2.7,
            2.3, 2.0, 1.7, 1.3, 1.0, 0.0
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gpaactivity);

        etCourseName = findViewById(R.id.etCourseName);
        etCreditHours = findViewById(R.id.etCreditHours);

        spGrade = findViewById(R.id.spGrade);

        coursesContainer = findViewById(R.id.coursesContainer);

        tvGPAResult = findViewById(R.id.tvGPAResult);

        Button btnAddCourse = findViewById(R.id.btnAddCourse);

        databaseHelper = new DatabaseHelper(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                grades
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spGrade.setAdapter(adapter);

        btnAddCourse.setOnClickListener(v -> addCourse());

        loadCourses();
    }

    private void addCourse() {

        String name = etCourseName.getText().toString().trim();

        String hoursText = etCreditHours.getText().toString().trim();

        if (name.isEmpty() || hoursText.isEmpty()) {

            Toast.makeText(this,
                    "Please enter course name and credit hours",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        int hours;

        try {

            hours = Integer.parseInt(hoursText);

        } catch (NumberFormatException e) {

            Toast.makeText(this,
                    "Invalid credit hours",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        if (hours <= 0) {

            Toast.makeText(this,
                    "Credit hours must be greater than zero",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        int selectedGrade = spGrade.getSelectedItemPosition();

        double gradePoint = points[selectedGrade];

        String grade = grades[selectedGrade];

        long result = databaseHelper.addGpaCourse(
                name,
                hours,
                grade,
                gradePoint
        );

        if (result != -1) {

            loadCourses();

            etCourseName.setText("");
            etCreditHours.setText("");
            spGrade.setSelection(0);

            Toast.makeText(this,
                    "Course Added Successfully",
                    Toast.LENGTH_SHORT).show();

        } else {

            Toast.makeText(this,
                    "Error adding course",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void loadCourses() {

        coursesContainer.removeAllViews();

        Cursor cursor = databaseHelper.getAllGpaCourses();

        if (cursor != null) {

            while (cursor.moveToNext()) {

                int courseId = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id"));

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("courseName"));

                int hours = cursor.getInt(
                        cursor.getColumnIndexOrThrow("creditHours"));

                String grade = cursor.getString(
                        cursor.getColumnIndexOrThrow("grade"));

                TextView courseView = new TextView(this);

                courseView.setText(
                        name + "  |  " + hours + " Hours  |  " + grade
                );

                courseView.setTextColor(0xFF17365D);
                courseView.setTextSize(16);
                courseView.setPadding(16, 16, 16, 16);
                courseView.setBackgroundColor(0xFFEAF0FC);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                params.setMargins(0, 8, 0, 8);

                // Long press on a course to delete it
                courseView.setOnLongClickListener(v -> {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("Delete Course")
                            .setMessage("Delete \"" + name + "\"?")
                            .setPositiveButton("Delete", (dialog, which) -> {
                                databaseHelper.deleteGpaCourse(courseId);
                                loadCourses();
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    return true;
                });

                coursesContainer.addView(courseView, params);
            }

            cursor.close();
        }

        calculateGPA();
    }

    private void calculateGPA() {

        double gpa = databaseHelper.calculateGPA();

        tvGPAResult.setText(
                String.format("Your GPA: %.2f", gpa)
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCourses();
    }
}
