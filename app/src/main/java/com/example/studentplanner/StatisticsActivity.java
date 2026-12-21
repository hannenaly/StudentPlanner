
package com.example.studentplanner;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class StatisticsActivity extends AppCompatActivity {

    TextView tvSubjectsStat, tvTasksStat;
    TextView tvStudyTime, tvOverview;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        tvSubjectsStat = findViewById(R.id.tvSubjectsStat);
        tvTasksStat = findViewById(R.id.tvTasksStat);
        tvStudyTime = findViewById(R.id.tvStudyTime);
        tvOverview = findViewById(R.id.tvOverview);

        databaseHelper = new DatabaseHelper(this);

        loadStatistics();
    }

    private void loadStatistics() {

        int subjectsCount = databaseHelper.getSubjectsCount();

        int tasksCount = databaseHelper.getTasksCount();

        int studyMinutes = databaseHelper.getTotalStudyMinutes();

        tvSubjectsStat.setText(String.valueOf(subjectsCount));

        tvTasksStat.setText(String.valueOf(tasksCount));

        int hours = studyMinutes / 60;
        int minutes = studyMinutes % 60;

        tvStudyTime.setText(
                hours + " Hours " + minutes + " Minutes"
        );

        if (subjectsCount == 0 && tasksCount == 0) {

            tvOverview.setText(
                    "Start adding subjects and tasks to track your academic activity."
            );

        } else {

            tvOverview.setText(
                    "You have " + subjectsCount + " subjects and "
                            + tasksCount + " tasks registered.\n\n"
                            + "Total study time: " + hours + " hours and "
                            + minutes + " minutes.\n\n"
                            + "Keep going!"
            );
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null) {
            loadStatistics();
        }
    }
}
