package com.example.studentplanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

public class MainActivity extends AppCompatActivity {

    Button MyTasks, MySubjects, Exams, SmartStudyPlanner;
    TextView tvTasksCount, tvSubjectsCount;

    DrawerLayout drawerLayout;

    TextView btnOpenDrawer;
    TextView navHome, navSubjects, navTasks;
    TextView navExams, navSmartStudyPlanner, navAbout, navTimer;
    TextView navNearbyPlaces;
    TextView navGPA;
    TextView navStatistics;
    TextView navBluetooth;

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

        drawerLayout = findViewById(R.id.drawerLayout);

        btnOpenDrawer = findViewById(R.id.btnOpenDrawer);

        navHome = findViewById(R.id.navHome);
        navSubjects = findViewById(R.id.navSubjects);
        navTasks = findViewById(R.id.navTasks);
        navExams = findViewById(R.id.navExams);
        navSmartStudyPlanner = findViewById(R.id.navSmartStudyPlanner);
        navAbout = findViewById(R.id.navAbout);
        navTimer = findViewById(R.id.navTimer);
        navNearbyPlaces = findViewById(R.id.navNearbyPlaces);
        navGPA = findViewById(R.id.navGPA);
        navStatistics = findViewById(R.id.navStatistics);
        navBluetooth = findViewById(R.id.navBluetooth);

        navBluetooth.setOnClickListener(v -> {
            drawerLayout.closeDrawers();

            Intent intent = new Intent(
                    MainActivity.this,
                    BluetoothActivity.class
            );

            startActivity(intent);
        });

        navGPA.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(MainActivity.this, GPAActivity.class));
        });

        navStatistics.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(MainActivity.this, StatisticsActivity.class));
        });

        btnOpenDrawer.setOnClickListener(v -> {
            drawerLayout.openDrawer(findViewById(R.id.navigationDrawer));
        });

        MyTasks.setOnClickListener(v -> openTasks());

        MySubjects.setOnClickListener(v -> openSubjects());

        Exams.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, Exams.class);
            startActivity(intent);
        });

        SmartStudyPlanner.setOnClickListener(v -> openSmartStudyPlanner(false));

        navHome.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
        });

        navSubjects.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            openSubjects();
        });

        navTasks.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            openTasks();
        });

        navExams.setOnClickListener(v -> {
            drawerLayout.closeDrawer(findViewById(R.id.navigationDrawer));

            Intent intent = new Intent(MainActivity.this, Exams.class);
            startActivity(intent);
        });

        navSmartStudyPlanner.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            openSmartStudyPlanner(false);
        });

        navTimer.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            openSmartStudyPlanner(true);
        });

        navNearbyPlaces.setOnClickListener(v -> {
            drawerLayout.closeDrawers();

            Intent intent = new Intent(
                    MainActivity.this,
                    NearbyPlacesActivity.class
            );

            startActivity(intent);
        });

        navAbout.setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            Toast.makeText(this, "Student Planner App", Toast.LENGTH_SHORT).show();
        });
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
    }
}