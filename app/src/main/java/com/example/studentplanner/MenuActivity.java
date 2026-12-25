package com.example.studentplanner;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

public class MenuActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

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

        findViewById(R.id.navNotes).setOnClickListener(v ->
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show());

        findViewById(R.id.navSettings).setOnClickListener(v ->
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show());

        styleMenu();
        setupLogoutButton();
        setupBottomNav();
    }

    // نفس ألوان وأيقونات المنيو القديمة
    private void styleMenu() {
        style(R.id.navSubjects, "📚", "#EAF0FC");
        style(R.id.navTasks, "📋", "#E8F8F5");
        style(R.id.navExams, "📝", "#FCE8ED");
        style(R.id.navSmartStudyPlanner, "📅", "#F0EAFE");
        style(R.id.navGPA, "🎓", "#EAF0FC");
        style(R.id.navTimer, "⏱️", "#FFF0D6");
        style(R.id.navStatistics, "📈", "#EAF0FC");
        style(R.id.navNearbyPlaces, "📍", "#DDF5F3");
        style(R.id.navBluetooth, "ᛒ", "#E8F8F5");
        style(R.id.navNotes, "📝", "#F0EAFE");
        style(R.id.navAbout, "ℹ️", "#EAF0FC");
        style(R.id.navSettings, "⚙️", "#E5EAF2");
    }

    private void style(int viewId, String emoji, String hex) {
        MaterialButton button = findViewById(viewId);
        button.setIcon(null);

        // حجم الأيقونة بالنسبة للكلام
        SpannableString text =
                new SpannableString(emoji + "   " + button.getText());
        text.setSpan(new RelativeSizeSpan(1.6f), 0, emoji.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(text);

        button.setBackgroundTintList(
                ColorStateList.valueOf(Color.parseColor(hex)));

        // تخانة الكارت وحجم الكلام
        button.getLayoutParams().height =
                (int) (100 * getResources().getDisplayMetrics().density);
        button.setTextSize(18);
    }

    private void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_services);

        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_home) {
                finish();
            } else if (item.getItemId() == R.id.nav_tasks) {
                startActivity(new Intent(this, FocusModeActivity.class));
                finish();
            }
            return true;
        });
    }

    private void setupLogoutButton() {
        View logout = findViewById(R.id.btnLogout);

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