package com.example.studentplanner;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    Button MyTasks, MySubjects, Exams, SmartStudyPlanner;
    TextView tvTasksCount, tvSubjectsCount;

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

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setSelectedItemId(R.id.nav_home);
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_services) {
                startActivity(new Intent(this, MenuActivity.class));
            } else if (item.getItemId() == R.id.nav_tasks) {
                startActivity(new Intent(this, FocusModeActivity.class));
            }
            // Home stays selected on this screen
            return item.getItemId() == R.id.nav_home;
        });

        MyTasks.setOnClickListener(v -> openTasks());

        MySubjects.setOnClickListener(v -> openSubjects());

        Exams.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, Exams.class);
            startActivity(intent);
        });

        SmartStudyPlanner.setOnClickListener(v -> openSmartStudyPlanner(false));

        findViewById(R.id.btnAddNote).setOnClickListener(v -> addNote());
        showNotes();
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

    // ---------- Quick Notes ----------

    // كل حساب ليه النوتات بتاعته (على نفس الموبايل)
    private SharedPreferences notesPrefs() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String id = user == null ? "guest" : user.getUid();
        return getSharedPreferences("notes_" + id, MODE_PRIVATE);
    }

    private JSONArray loadNotes() {
        try {
            return new JSONArray(notesPrefs().getString("notes", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void saveNotes(JSONArray notes) {
        notesPrefs().edit().putString("notes", notes.toString()).apply();
    }

    private void addNote() {
        EditText etTitle = findViewById(R.id.etNoteTitle);
        EditText etContent = findViewById(R.id.etNoteContent);

        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (title.isEmpty() && content.isEmpty()) {
            Toast.makeText(this, "Write something first", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject note = new JSONObject();
            note.put("title", title);
            note.put("content", content);

            JSONArray notes = loadNotes();
            notes.put(note);
            saveNotes(notes);
        } catch (JSONException e) {
            Toast.makeText(this, "Could not save note", Toast.LENGTH_SHORT).show();
            return;
        }

        etTitle.setText("");
        etContent.setText("");
        showNotes();
    }

    private void showNotes() {
        LinearLayout container = findViewById(R.id.notesContainer);
        container.removeAllViews();

        JSONArray notes = loadNotes();
        float density = getResources().getDisplayMetrics().density;
        int padding = (int) (16 * density);

        // الأحدث فوق
        for (int i = notes.length() - 1; i >= 0; i--) {
            JSONObject note = notes.optJSONObject(i);
            if (note == null) continue;

            android.graphics.drawable.GradientDrawable background =
                    new android.graphics.drawable.GradientDrawable();
            background.setColor(android.graphics.Color.WHITE);
            background.setCornerRadius(22 * density);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(padding, padding, padding, padding);
            card.setBackground(background);

            String title = note.optString("title");
            String content = note.optString("content");

            TextView text = new TextView(this);
            text.setText(title.isEmpty() ? content : title + "\n" + content);
            text.setTextSize(15);
            text.setTextColor(android.graphics.Color.parseColor("#2B2647"));
            card.addView(text);

            TextView delete = new TextView(this);
            delete.setText("Delete");
            delete.setTextSize(13);
            delete.setTextColor(android.graphics.Color.parseColor("#D64550"));
            delete.setGravity(android.view.Gravity.END);
            delete.setPadding(padding, padding / 2, 0, 0);
            card.addView(delete);

            int index = i;
            delete.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setMessage("Delete this note?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            JSONArray all = loadNotes();
                            all.remove(index);
                            saveNotes(all);
                            showNotes();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = (int) (10 * density);
            container.addView(card, params);
        }
    }

    // ---------- Overview ----------

    private void updateTaskCount() {
        int count = databaseHelper.getTasksCount();
        tvTasksCount.setText(String.valueOf(count));
    }

    private void updateSubjectCount() {
        int count = databaseHelper.getSubjectsCount();
        tvSubjectsCount.setText(String.valueOf(count));
    }

    private void updateProgress() {
        int total = 0, done = 0;
        try (Cursor cursor = databaseHelper.getAllTasks()) {
            int column = cursor.getColumnIndexOrThrow("completed");
            while (cursor.moveToNext()) {
                total++;
                if (cursor.getInt(column) == 1) done++;
            }
        }
        int percent = total == 0 ? 0 : done * 100 / total;
        ((ProgressBar) findViewById(R.id.progressTasks)).setProgress(percent);
        ((TextView) findViewById(R.id.tvProgress)).setText(total == 0
                ? "No tasks yet"
                : percent + "% of your tasks completed");
    }

    @Override
    protected void onResume() {
        super.onResume();

        updateTaskCount();
        updateSubjectCount();
        updateProgress();

        // Save the latest changes online
        CloudSync.upload(this, null);
    }
}