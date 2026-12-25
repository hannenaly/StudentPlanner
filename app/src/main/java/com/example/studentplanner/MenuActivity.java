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

        addLogoutButton();
    }

    private void addLogoutButton() {
        // The list that holds the menu rows
        android.view.ViewGroup list = (android.view.ViewGroup)
                findViewById(R.id.navAbout).getParent().getParent();

        android.widget.Button logout = new android.widget.Button(this);
        logout.setText("Log out");
        list.addView(logout);

        logout.setOnClickListener(v -> {
            logout.setEnabled(false);
            Toast.makeText(this, "Saving your data... (needs internet)",
                    Toast.LENGTH_LONG).show();

            // Sign out only after the data is safely online
            CloudSync.upload(this, (success, error) -> {
                if (success) {
                    CloudSync.signOut(this);
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                } else {
                    logout.setEnabled(true);
                    Toast.makeText(this, "Could not save: " + error,
                            Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    // Opens the screen and closes the menu, so Back returns to Home.
    private void open(int viewId, Class<?> screen) {
        findViewById(viewId).setOnClickListener(v -> {
            startActivity(new Intent(this, screen));
            finish();
        });
    }
}
