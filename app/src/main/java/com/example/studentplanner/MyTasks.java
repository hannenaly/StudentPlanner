
package com.example.studentplanner;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MyTasks extends AppCompatActivity {

    EditText etTaskName, etTaskCount;

    Spinner spSubject, spTaskType, spRelatedFile, spReminder;

    Button btnSelectDate, btnSaveTask, btnBackHome;

    RadioGroup rgPriority;

    LinearLayout tasksContainer;

    SharedPreferences preferences;
    SharedPreferences subjectPreferences;
    SharedPreferences filePreferences;

    String selectedDate = "";

    ArrayList<String> subjectNames = new ArrayList<>();
    ArrayList<String> fileNames = new ArrayList<>();
    ArrayList<String> fileUris = new ArrayList<>();

    String[] taskTypes = {
            "Lecture",
            "Sheet",
            "Assignment",
            "Revision",
            "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main2);

        NotificationHelper.createChannel(this);

        etTaskName = findViewById(R.id.etTaskName);
        etTaskCount = findViewById(R.id.etTaskCount);

        spSubject = findViewById(R.id.spSubject);
        spTaskType = findViewById(R.id.spTaskType);
        spRelatedFile = findViewById(R.id.spRelatedFile);
        spReminder = findViewById(R.id.spReminder);

        btnSelectDate = findViewById(R.id.btnSelectDate);
        btnSaveTask = findViewById(R.id.btnSaveTask);
        btnBackHome = findViewById(R.id.btnBackHome);

        rgPriority = findViewById(R.id.rgPriority);
        tasksContainer = findViewById(R.id.tasksContainer);

        preferences = getSharedPreferences("MyTasks", MODE_PRIVATE);
        subjectPreferences = getSharedPreferences("MySubjects", MODE_PRIVATE);
        filePreferences = getSharedPreferences("SubjectFiles", MODE_PRIVATE);

        setupTaskTypeSpinner();
        setupReminderSpinner();
        loadSubjects();

        spSubject.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id
                    ) {
                        loadSubjectFiles();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );

        loadTasks();

        btnSelectDate.setOnClickListener(v -> selectDate());

        btnSaveTask.setOnClickListener(v -> saveTask());

        btnBackHome.setOnClickListener(v -> {
            Intent intent = new Intent(MyTasks.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void setupTaskTypeSpinner() {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                taskTypes
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spTaskType.setAdapter(adapter);
    }

    private void setupReminderSpinner() {

        ArrayAdapter<CharSequence> adapter =
                ArrayAdapter.createFromResource(
                        this,
                        R.array.reminder_options,
                        android.R.layout.simple_spinner_item
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spReminder.setAdapter(adapter);
    }

    private void loadSubjects() {

        subjectNames.clear();

        subjectNames.add("Select Subject");

        try {

            JSONArray subjects = new JSONArray(
                    subjectPreferences.getString("subjects", "[]")
            );

            for (int i = 0; i < subjects.length(); i++) {

                JSONObject subject = subjects.getJSONObject(i);

                subjectNames.add(
                        subject.getString("subjectName")
                );
            }

        } catch (JSONException e) {
            e.printStackTrace();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                subjectNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spSubject.setAdapter(adapter);
    }

    private String getSubjectKey(String subjectName) {

        String encoded = Base64.encodeToString(
                subjectName.getBytes(StandardCharsets.UTF_8),
                Base64.URL_SAFE | Base64.NO_WRAP
        );

        return "files_" + encoded;
    }

    private void loadSubjectFiles() {

        fileNames.clear();
        fileUris.clear();

        fileNames.add("No file attached");
        fileUris.add("");

        int position = spSubject.getSelectedItemPosition();

        if (position <= 0 || position >= subjectNames.size()) {
            updateFileSpinner();
            return;
        }

        String subjectName = subjectNames.get(position);

        try {

            JSONArray files = new JSONArray(
                    filePreferences.getString(
                            getSubjectKey(subjectName),
                            "[]"
                    )
            );

            for (int i = 0; i < files.length(); i++) {

                JSONObject file = files.getJSONObject(i);

                fileNames.add(file.getString("name"));
                fileUris.add(file.getString("uri"));
            }

        } catch (JSONException e) {
            e.printStackTrace();
        }

        updateFileSpinner();
    }

    private void updateFileSpinner() {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                fileNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spRelatedFile.setAdapter(adapter);
    }

    private void selectDate() {

        Calendar calendar = Calendar.getInstance();

        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {

                    selectedDate = selectedDay + "/"
                            + (selectedMonth + 1) + "/"
                            + selectedYear;

                    btnSelectDate.setText("📅 " + selectedDate);
                },
                year,
                month,
                day
        );

        datePicker.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000
        );

        datePicker.show();
    }

    private void saveTask() {

        String name = etTaskName.getText().toString().trim();

        String count = etTaskCount.getText().toString().trim();

        if (count.isEmpty()) {
            count = "1";
        }

        int subjectPosition = spSubject.getSelectedItemPosition();

        if (name.isEmpty()) {

            showMessage("Please enter task name");
            return;
        }

        if (subjectPosition <= 0) {

            showMessage("Please select a subject");
            return;
        }

        if (selectedDate.isEmpty()) {

            showMessage("Please select deadline");
            return;
        }

        int selectedId = rgPriority.getCheckedRadioButtonId();

        if (selectedId == -1) {

            showMessage("Please select priority");
            return;
        }

        int countNumber;

        try {

            countNumber = Integer.parseInt(count);

            if (countNumber <= 0) {
                showMessage("Number must be greater than zero");
                return;
            }

        } catch (NumberFormatException e) {

            showMessage("Please enter a valid number");
            return;
        }

        String subject = subjectNames.get(subjectPosition);

        String taskType = spTaskType.getSelectedItem().toString();

        RadioButton selectedRadio = findViewById(selectedId);

        String priority = selectedRadio.getText().toString();

        int filePosition = spRelatedFile.getSelectedItemPosition();

        String relatedFileName = "No file attached";
        String relatedFileUri = "";

        if (filePosition >= 0 && filePosition < fileNames.size()) {

            relatedFileName = fileNames.get(filePosition);
            relatedFileUri = fileUris.get(filePosition);
        }

        try {

            JSONArray tasks = new JSONArray(
                    preferences.getString("tasks", "[]")
            );

            JSONObject task = new JSONObject();

            task.put("name", name);
            task.put("subject", subject);
            task.put("taskType", taskType);
            task.put("count", countNumber);
            task.put("date", selectedDate);
            task.put("priority", priority);
            task.put("relatedFileName", relatedFileName);
            task.put("relatedFileUri", relatedFileUri);
            task.put(
                    "reminderOption",
                    spReminder.getSelectedItemPosition()
            );

            tasks.put(task);

            preferences.edit()
                    .putString("tasks", tasks.toString())
                    .apply();

            long dueDateMillis = convertDateToMillis(selectedDate);

            scheduleReminder(
                    name,
                    dueDateMillis,
                    spReminder.getSelectedItemPosition()
            );

            loadTasks();

            clearForm();

            showMessage("Task Added Successfully");

        } catch (JSONException e) {
            e.printStackTrace();
            showMessage("Error saving task");
        }
    }

    private void clearForm() {

        etTaskName.setText("");
        etTaskCount.setText("");

        selectedDate = "";

        btnSelectDate.setText("📅 Select Due Date");

        rgPriority.check(R.id.rbMedium);

        spSubject.setSelection(0);
        spTaskType.setSelection(0);
        spReminder.setSelection(0);
        spRelatedFile.setSelection(0);
    }

    private void loadTasks() {

        tasksContainer.removeAllViews();

        try {

            JSONArray tasks = new JSONArray(
                    preferences.getString("tasks", "[]")
            );

            JSONArray activeTasks = new JSONArray();

            for (int i = 0; i < tasks.length(); i++) {

                JSONObject task = tasks.getJSONObject(i);

                String date = task.optString("date", "");

                if (!isExpired(date)) {
                    activeTasks.put(task);
                }
            }

            preferences.edit()
                    .putString("tasks", activeTasks.toString())
                    .apply();

            for (int i = 0; i < activeTasks.length(); i++) {

                JSONObject task = activeTasks.getJSONObject(i);

                String name = task.optString("name", "Task");
                String subject = task.optString("subject", "Old Task");
                String taskType = task.optString("taskType", "Task");
                String count = task.optString("count", "1");
                String date = task.optString("date", "");
                String priority = task.optString("priority", "Medium");
                String fileName = task.optString(
                        "relatedFileName",
                        "No file attached"
                );

                addTaskCard(
                        name,
                        subject,
                        taskType,
                        count,
                        date,
                        priority,
                        fileName,
                        i
                );
            }

        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private boolean isExpired(String date) {

        if (date.isEmpty()) {
            return false;
        }

        try {

            SimpleDateFormat format = new SimpleDateFormat(
                    "d/M/yyyy",
                    Locale.getDefault()
            );

            format.setLenient(false);

            Date taskDate = format.parse(date);

            if (taskDate == null) {
                return false;
            }

            Calendar deadline = Calendar.getInstance();

            deadline.setTime(taskDate);
            deadline.set(
                    Calendar.HOUR_OF_DAY,
                    23
            );
            deadline.set(Calendar.MINUTE, 59);
            deadline.set(Calendar.SECOND, 59);
            deadline.set(Calendar.MILLISECOND, 999);

            return deadline.getTimeInMillis()
                    < System.currentTimeMillis();

        } catch (Exception e) {
            return false;
        }
    }

    private void addTaskCard(
            String name,
            String subject,
            String taskType,
            String count,
            String date,
            String priority,
            String fileName,
            int position
    ) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(15), dp(14), dp(15));

        int[] colors = {
                Color.parseColor("#EAF0FC"),
                Color.parseColor("#E8F8F5"),
                Color.parseColor("#FFF6DF"),
                Color.parseColor("#F7EDFC")
        };

        card.setBackground(
                createBackground(
                        colors[position % colors.length],
                        20
                )
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(13));

        card.setLayoutParams(cardParams);

        TextView icon = new TextView(this);

        icon.setText(getTaskIcon(taskType));
        icon.setTextSize(25);
        icon.setGravity(Gravity.CENTER);

        icon.setBackground(
                createBackground(Color.WHITE, 15)
        );

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(48), dp(48));

        iconParams.setMargins(0, 0, dp(12), 0);

        card.addView(icon, iconParams);

        LinearLayout information = new LinearLayout(this);

        information.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams infoParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        information.setLayoutParams(infoParams);

        TextView taskName = new TextView(this);

        taskName.setText(name);
        taskName.setTextSize(17);
        taskName.setTextColor(Color.parseColor("#17365D"));
        taskName.setTypeface(null, android.graphics.Typeface.BOLD);

        information.addView(taskName);

        TextView details = new TextView(this);

        String detailsText =
                "📚 " + subject + "\n"
                        + "📌 " + taskType + "  |  Quantity: " + count + "\n"
                        + "📅 Deadline: " + date + "\n"
                        + "⭐ Priority: " + cleanPriority(priority);

        if (!fileName.equals("No file attached")) {
            detailsText += "\n📎 " + fileName;
        }

        details.setText(detailsText);
        details.setTextSize(12);
        details.setTextColor(Color.parseColor("#667085"));
        details.setLineSpacing(dp(3), 1);

        information.addView(details);

        card.addView(information);

        Button doneButton = new Button(this);

        doneButton.setText("Done");
        doneButton.setTextSize(12);
        doneButton.setAllCaps(false);
        doneButton.setTextColor(Color.parseColor("#267348"));
        doneButton.setPadding(dp(5), 0, dp(5), 0);

        doneButton.setBackground(
                createBackground(Color.WHITE, 25)
        );

        LinearLayout.LayoutParams doneParams =
                new LinearLayout.LayoutParams(dp(65), dp(43));

        doneParams.setMargins(dp(7), 0, 0, 0);

        card.addView(doneButton, doneParams);

        doneButton.setOnClickListener(v -> removeTask(position));

        tasksContainer.addView(card);
    }

    private String getTaskIcon(String taskType) {

        switch (taskType) {

            case "Lecture":
                return "🎓";

            case "Sheet":
                return "📝";

            case "Assignment":
                return "📋";

            case "Revision":
                return "📖";

            default:
                return "📚";
        }
    }

    private String cleanPriority(String priority) {

        return priority
                .replace("🔴", "")
                .replace("🟠", "")
                .replace("🟢", "")
                .trim();
    }

    private void removeTask(int position) {

        try {

            JSONArray tasks = new JSONArray(
                    preferences.getString("tasks", "[]")
            );

            if (position >= 0 && position < tasks.length()) {

                tasks.remove(position);

                preferences.edit()
                        .putString("tasks", tasks.toString())
                        .apply();

                loadTasks();

                showMessage("Task Completed!");
            }

        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void scheduleReminder(
            String taskName,
            long dueDateMillis,
            int reminderOption
    ) {

        long reminderTime = dueDateMillis;

        switch (reminderOption) {

            case 1:
                reminderTime -= 60 * 60 * 1000L;
                break;

            case 2:
                reminderTime -= 3 * 60 * 60 * 1000L;
                break;

            case 3:
                reminderTime -= 24 * 60 * 60 * 1000L;
                break;

            case 4:
                reminderTime -= 2 * 24 * 60 * 60 * 1000L;
                break;
        }

        if (reminderTime <= System.currentTimeMillis()) {
            return;
        }

        Intent intent = new Intent(
                this,
                TaskReminderreceiver.class
        );

        intent.putExtra("taskName", taskName);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                (int) (dueDateMillis % Integer.MAX_VALUE),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

        if (alarmManager != null) {

            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime,
                    pendingIntent
            );
        }
    }

    private long convertDateToMillis(String date) {

        String[] parts = date.split("/");

        int day = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1;
        int year = Integer.parseInt(parts[2]);

        Calendar calendar = Calendar.getInstance();

        calendar.set(year, month, day, 9, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        return calendar.getTimeInMillis();
    }

    private GradientDrawable createBackground(int color, int radius) {

        GradientDrawable background = new GradientDrawable();

        background.setColor(color);
        background.setCornerRadius(dp(radius));

        return background;
    }

    private int dp(int value) {

        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
