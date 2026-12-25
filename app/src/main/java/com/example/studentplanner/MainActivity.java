package com.example.studentplanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    Button MyTasks, MySubjects, Exams, SmartStudyPlanner;
    TextView tvTasksCount, tvSubjectsCount;

    TextView btnOpenDrawer;

    DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        databaseHelper = new DatabaseHelper(this);

        MyTasks = findViewById(R.id.MyTasks);
        MySubjects = findViewById(R.id.MySubjects);
        Exams = findViewById(R.id.Exams);
        SmartStudyPlanner = findViewById(R.id.StudyHub);

        tvTasksCount = findViewById(R.id.tvTasksCount);
        tvSubjectsCount = findViewById(R.id.tvSubjectsCount);

        btnOpenDrawer = findViewById(R.id.btnOpenDrawer);

        btnOpenDrawer.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, MenuActivity.class)));

        MyTasks.setOnClickListener(v -> openTasks());

        MySubjects.setOnClickListener(v -> openSubjects());

        Exams.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, Exams.class);
            startActivity(intent);
        });

        SmartStudyPlanner.setOnClickListener(v -> openSmartStudyPlanner(false));
    }

    private void openTasks() {
        Intent intent = new Intent(MainActivity.this, MyTasks.class);
        startActivity(intent);
    }

    private void openSubjects() {
        Intent intent = new Intent(MainActivity.this, MySubjects.class);
        startActivity(intent);
    }

    private void openSmartStudyPlanner(boolean openTimer) {
        Intent intent = new Intent(MainActivity.this, SmartStudyPlanner.class);
        intent.putExtra("open_timer", openTimer);
        startActivity(intent);
    }

    private void updateTaskCount() {
        int count = databaseHelper.getTasksCount();
        tvTasksCount.setText(String.valueOf(count));
    }

    private void updateSubjectCount() {
        int count = databaseHelper.getSubjectsCount();
        tvSubjectsCount.setText(String.valueOf(count));
    }

    @Override
    protected void onResume() {
        super.onResume();

        updateTaskCount();
        updateSubjectCount();

        // Save the latest changes online
        CloudSync.upload(this, null);
    }
}