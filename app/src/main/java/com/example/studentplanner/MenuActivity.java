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

    private void styleMenu() {
        style(R.id.navSubjects, "Courses and files");
        style(R.id.navTasks, "Your to-do list");
        style(R.id.navExams, "Dates and reminders");
        style(R.id.navSmartStudyPlanner, "Build your weekly plan");
        style(R.id.navGPA, "Calculate your grades");
        style(R.id.navTimer, "Focus mode");
        style(R.id.navStatistics, "Track your progress");
        style(R.id.navNearbyPlaces, "Places to study");
        style(R.id.navBluetooth, "Connect devices");
        style(R.id.navNotes, "Write it down");
        style(R.id.navAbout, "App information");
        style(R.id.navSettings, "App preferences");

        // ألوان خفيفة للكروت
        tint(R.id.navSubjects, "#F1ECFE");          // بنفسجي
        tint(R.id.navTasks, "#E8EFFF");             // أزرق
        tint(R.id.navExams, "#FCE8ED");             // بمبي
        tint(R.id.navSmartStudyPlanner, "#FFF4CC"); // أصفر
        tint(R.id.navGPA, "#E8F5EC");               // أخضر
        tint(R.id.navTimer, "#FFF4CC");
        tint(R.id.navStatistics, "#F1ECFE");
        tint(R.id.navNearbyPlaces, "#E8F5EC");
        tint(R.id.navBluetooth, "#E8EFFF");
        tint(R.id.navNotes, "#FCE8ED");
        tint(R.id.navAbout, "#F1ECFE");
        tint(R.id.navSettings, "#E8EFFF");
    }

    private void tint(int viewId, String color) {
        MaterialButton button = findViewById(viewId);
        button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(color)));
    }

    private void style(int viewId, String subtitle) {
        MaterialButton button = findViewById(viewId);

        android.graphics.drawable.Drawable icon = button.getIcon().mutate();
        icon.setTint(Color.parseColor("#1D1160"));
        button.setIcon(null);

        // الأيقونة جوه مربع بنفسجي فاتح
        android.graphics.drawable.LayerDrawable left =
                new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[]{
                                box("#F1ECFE", 16), icon});
        left.setLayerInset(1, dp(12), dp(12), dp(12), dp(12));
        left.setBounds(0, 0, dp(50), dp(50));

        // مربع السهم البنفسجي
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(10, 18);
        path.lineTo(26, 18);
        path.moveTo(20, 12);
        path.lineTo(26, 18);
        path.lineTo(20, 24);
        android.graphics.drawable.ShapeDrawable arrow =
                new android.graphics.drawable.ShapeDrawable(
                        new android.graphics.drawable.shapes.PathShape(path, 36, 36));
        arrow.getPaint().setColor(Color.WHITE);
        arrow.getPaint().setAntiAlias(true);
        arrow.getPaint().setStyle(android.graphics.Paint.Style.STROKE);
        arrow.getPaint().setStrokeWidth(2.4f);

        android.graphics.drawable.LayerDrawable right =
                new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[]{
                                box("#7C3EF5", 11), arrow});
        right.setBounds(0, 0, dp(36), dp(36));

        String title = button.getText().toString();
        SpannableString text = new SpannableString(title + "\n" + subtitle);
        text.setSpan(new RelativeSizeSpan(0.8f), title.length(), text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new android.text.style.ForegroundColorSpan(
                        Color.parseColor("#9D99AE")),
                title.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(text);
        button.setTextColor(Color.parseColor("#2B2647"));
        button.setTextSize(16);

        button.setCompoundDrawablesRelative(left, null, right, null);
        button.setCompoundDrawablePadding(dp(16));
        button.setPaddingRelative(dp(16), 0, dp(16), 0);
        button.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        button.setCornerRadius(dp(22));
        button.getLayoutParams().height = dp(96);
    }

    private android.graphics.drawable.GradientDrawable box(String color, int radius) {
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setColor(Color.parseColor(color));
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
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