package com.example.studentplanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        findViewById(R.id.navHome).setOnClickListener(v -> finish());

        open(R.id.navSubjects, MySubjects.class);
        open(R.id.navTasks, MyTasks.class);
        open(R.id.navExams, Exams.class);
        open(R.id.navSmartStudyPlanner, SmartStudyPlanner.class);
        open(R.id.navGPA, GPAActivity.class);
        open(R.id.navBluetooth, BluetoothActivity.class);
        open(R.id.navTimer, FocusModeActivity.class);
        open(R.id.navStatistics, StatisticsActivity.class);
        open(R.id.navNearbyPlaces, NearbyPlacesActivity.class);

        findViewById(R.id.navAbout).setOnClickListener(v ->
                Toast.makeText(this, "Student Planner App", Toast.LENGTH_SHORT).show());
    }

    // Opens the screen and closes the menu, so Back returns to Home.
    private void open(int viewId, Class<?> screen) {
        findViewById(viewId).setOnClickListener(v -> {
            startActivity(new Intent(this, screen));
            finish();
        });
    }
}
