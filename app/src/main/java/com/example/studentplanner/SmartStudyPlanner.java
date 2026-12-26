package com.example.studentplanner;

import androidx.appcompat.app.AppCompatActivity;

import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

public class SmartStudyPlanner extends AppCompatActivity {

    private LinearLayout daysContainer, eventsContainer;
    private EditText eventName;
    private Spinner eventDaySpinner;
    private Button eventStartButton, eventEndButton, addEventButton;
    private Button saveAvailabilityButton, btnReadData;
    private TextView plannerResult;

    private final String[] days = {
            "Saturday", "Sunday", "Monday", "Tuesday",
            "Wednesday", "Thursday", "Friday"
    };

    private int selectedEventStart = 9 * 60;
    private int selectedEventEnd = 10 * 60;

    private final int[] startTimes = new int[7];
    private final int[] endTimes = new int[7];

    private final CheckBox[] dayOffChecks = new CheckBox[7];
    private final Button[] startButtons = new Button[7];
    private final Button[] endButtons = new Button[7];

    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_smart_study_planner);

        preferences = getSharedPreferences("SmartPlanner", MODE_PRIVATE);

        daysContainer = findViewById(R.id.daysContainer);
        eventsContainer = findViewById(R.id.eventsContainer);
        eventName = findViewById(R.id.eventName);
        eventDaySpinner = findViewById(R.id.eventDaySpinner);
        eventStartButton = findViewById(R.id.eventStartButton);
        eventEndButton = findViewById(R.id.eventEndButton);
        addEventButton = findViewById(R.id.addEventButton);
        saveAvailabilityButton = findViewById(R.id.saveAvailabilityButton);
        btnReadData = findViewById(R.id.btnReadData);
        plannerResult = findViewById(R.id.plannerResult);

        setupSpinner();
        displayDays();
        loadAvailability();
        displayEvents();

        eventStartButton.setOnClickListener(v ->
                showTimePicker(selectedEventStart, time -> {
                    selectedEventStart = time;
                    eventStartButton.setText("Start: " + formatTime(time));
                }));

        eventEndButton.setOnClickListener(v ->
                showTimePicker(selectedEventEnd, time -> {
                    selectedEventEnd = time;
                    eventEndButton.setText("End: " + formatTime(time));
                }));

        addEventButton.setOnClickListener(v -> addFixedEvent());
        saveAvailabilityButton.setOnClickListener(v -> saveAvailability());
        btnReadData.setOnClickListener(v -> generateStudyPlan());
    }

    private void setupSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, days);

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        eventDaySpinner.setAdapter(adapter);
    }

    private void displayDays() {
        daysContainer.removeAllViews();

        for (int i = 0; i < 7; i++) {
            final int dayIndex = i;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(10), dp(14), dp(14));

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#F4F3F8"));
            bg.setCornerRadius(dp(22));
            card.setBackground(bg);

            LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);

            cardParams.bottomMargin = dp(9);
            card.setLayoutParams(cardParams);

            LinearLayout header = new LinearLayout(this);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.addView(makeText(days[i], 16, "#2B2647", true),
                    new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            CheckBox dayOff = new CheckBox(this);
            dayOff.setText("Day Off");
            dayOff.setTextColor(Color.parseColor("#6F6B85"));
            dayOff.setTextSize(13);
            dayOff.setButtonTintList(android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#1D1160")));
            dayOffChecks[i] = dayOff;
            header.addView(dayOff);
            card.addView(header);

            LinearLayout times = new LinearLayout(this);
            times.setOrientation(LinearLayout.HORIZONTAL);
            times.setGravity(Gravity.CENTER_VERTICAL);

            Button start = makeSmallButton("Start: 05:00 PM", "#FFFFFF");
            Button end = makeSmallButton("End: 09:00 PM", "#FFFFFF");

            startButtons[i] = start;
            endButtons[i] = end;

            LinearLayout.LayoutParams buttonParams =
                    new LinearLayout.LayoutParams(0, dp(46), 1);

            buttonParams.setMargins(0, dp(3), dp(4), 0);
            times.addView(start, buttonParams);

            LinearLayout.LayoutParams endParams =
                    new LinearLayout.LayoutParams(0, dp(46), 1);

            endParams.setMargins(dp(4), dp(3), 0, 0);
            times.addView(end, endParams);

            card.addView(times);

            start.setOnClickListener(v ->
                    showTimePicker(startTimes[dayIndex], time -> {
                        startTimes[dayIndex] = time;
                        start.setText("Start: " + formatTime(time));
                    }));

            end.setOnClickListener(v ->
                    showTimePicker(endTimes[dayIndex], time -> {
                        endTimes[dayIndex] = time;
                        end.setText("End: " + formatTime(time));
                    }));

            dayOff.setOnCheckedChangeListener((buttonView, checked) -> {
                start.setEnabled(!checked);
                end.setEnabled(!checked);
                start.setAlpha(checked ? 0.45f : 1f);
                end.setAlpha(checked ? 0.45f : 1f);
            });

            daysContainer.addView(card);
        }
    }

    private void loadAvailability() {
        for (int i = 0; i < 7; i++) {
            startTimes[i] = preferences.getInt("start_" + i, 17 * 60);
            endTimes[i] = preferences.getInt("end_" + i, 21 * 60);

            boolean off = preferences.getBoolean("off_" + i, false);

            dayOffChecks[i].setChecked(off);

            startButtons[i].setText("Start: " + formatTime(startTimes[i]));
            endButtons[i].setText("End: " + formatTime(endTimes[i]));

            startButtons[i].setEnabled(!off);
            endButtons[i].setEnabled(!off);

            startButtons[i].setAlpha(off ? 0.45f : 1f);
            endButtons[i].setAlpha(off ? 0.45f : 1f);
        }

        eventStartButton.setText("Start: " + formatTime(selectedEventStart));
        eventEndButton.setText("End: " + formatTime(selectedEventEnd));
    }

    private boolean saveAvailability(boolean showMessage) {
        SharedPreferences.Editor editor = preferences.edit();

        for (int i = 0; i < 7; i++) {
            if (!dayOffChecks[i].isChecked()
                    && endTimes[i] <= startTimes[i]) {

                Toast.makeText(this,
                        "End time must be after start time on " + days[i],
                        Toast.LENGTH_LONG).show();

                return false;
            }

            editor.putInt("start_" + i, startTimes[i]);
            editor.putInt("end_" + i, endTimes[i]);
            editor.putBoolean("off_" + i, dayOffChecks[i].isChecked());
        }

        editor.apply();

        if (showMessage) {
            Toast.makeText(this,
                    "Weekly availability saved!",
                    Toast.LENGTH_SHORT).show();
        }

        return true;
    }

    private void saveAvailability() {
        saveAvailability(true);
    }

    private void addFixedEvent() {
        String name = eventName.getText().toString().trim();

        if (name.isEmpty()) {
            eventName.setError("Enter event name");
            return;
        }

        if (selectedEventEnd <= selectedEventStart) {
            Toast.makeText(this,
                    "End time must be after start time",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int dayIndex = eventDaySpinner.getSelectedItemPosition();

        try {
            JSONArray events = new JSONArray(
                    preferences.getString("fixed_events", "[]"));

            JSONObject event = new JSONObject();
            event.put("name", name);
            event.put("dayIndex", dayIndex);
            event.put("start", selectedEventStart);
            event.put("end", selectedEventEnd);

            events.put(event);

            preferences.edit()
                    .putString("fixed_events", events.toString())
                    .apply();

            eventName.setText("");

            selectedEventStart = 9 * 60;
            selectedEventEnd = 10 * 60;

            eventStartButton.setText("Start: " + formatTime(selectedEventStart));
            eventEndButton.setText("End: " + formatTime(selectedEventEnd));

            displayEvents();

            Toast.makeText(this,
                    "Fixed event added!",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Could not add event",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void displayEvents() {
        eventsContainer.removeAllViews();

        try {
            JSONArray events = new JSONArray(
                    preferences.getString("fixed_events", "[]"));

            if (events.length() == 0) {
                TextView empty = makeText(
                        "No fixed events added yet.",
                        13, "#9D99AE", false);

                empty.setPadding(4, 8, 4, 8);
                eventsContainer.addView(empty);
                return;
            }

            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.getJSONObject(i);

                String name = event.optString("name", "Event");
                int dayIndex = event.optInt("dayIndex", 0);
                int start = event.optInt("start", 0);
                int end = event.optInt("end", 0);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(10), dp(10), dp(10));

                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.parseColor("#F4F3F8"));
                bg.setCornerRadius(dp(22));
                row.setBackground(bg);

                LinearLayout info = new LinearLayout(this);
                info.setOrientation(LinearLayout.VERTICAL);

                TextView title = makeText(
                        name, 15, "#2B2647", true);

                TextView details = makeText(
                        days[Math.max(0, Math.min(6, dayIndex))]
                                + " • " + formatTime(start)
                                + " - " + formatTime(end),
                        12, "#6F6B85", false);

                info.addView(title);
                info.addView(details);

                Button delete = makeSmallButton("Delete", "#D64550");
                delete.setTextSize(11);
                delete.setMinWidth(dp(72));

                LinearLayout.LayoutParams infoParams =
                        new LinearLayout.LayoutParams(
                                0,
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                1);

                row.addView(info, infoParams);
                row.addView(delete);

                final int position = i;
                delete.setOnClickListener(v -> deleteEvent(position));

                LinearLayout.LayoutParams rowParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);

                rowParams.bottomMargin = dp(7);
                eventsContainer.addView(row, rowParams);
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Could not load fixed events",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteEvent(int position) {
        try {
            JSONArray oldEvents = new JSONArray(
                    preferences.getString("fixed_events", "[]"));

            JSONArray newEvents = new JSONArray();

            for (int i = 0; i < oldEvents.length(); i++) {
                if (i != position) {
                    newEvents.put(oldEvents.getJSONObject(i));
                }
            }

            preferences.edit()
                    .putString("fixed_events", newEvents.toString())
                    .apply();

            displayEvents();

            Toast.makeText(this,
                    "Event deleted",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Could not delete event",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void generateStudyPlan() {
        if (!saveAvailability(false)) return;

        ArrayList<StudyItem> items = new ArrayList<>();

        Calendar today = startOfDay(Calendar.getInstance());

        SimpleDateFormat dateKey =
                new SimpleDateFormat("yyyyMMdd", Locale.US);

        readTasks(items, today, dateKey);

        readExams(items, today, dateKey);

        if (items.isEmpty()) {
            plannerResult.setText(
                    "No upcoming tasks or exams were found.");

            preferences.edit()
                    .putString("generated_schedule", "[]")
                    .putString("unscheduled_hours", "[]")
                    .apply();

            openStudySchedule();
            return;
        }

        Collections.sort(items, new Comparator<StudyItem>() {
            @Override
            public int compare(StudyItem a, StudyItem b) {

                int dateCompare = a.deadline.compareTo(b.deadline);

                if (dateCompare != 0) return dateCompare;

                if (a.priority != b.priority) {
                    return Integer.compare(b.priority, a.priority);
                }

                if (!a.type.equals(b.type)) {
                    return a.type.equals("Exam") ? -1 : 1;
                }

                return a.name.compareToIgnoreCase(b.name);
            }
        });

        JSONArray generated = new JSONArray();
        JSONArray unscheduled = new JSONArray();

        for (StudyItem item : items) {
            if (item.deadline.compareTo(dateKey.format(today.getTime())) < 0) {
                addUnscheduled(unscheduled, item, "Deadline has passed");
            }
        }

        Calendar day = (Calendar) today.clone();

        for (int d = 0; d < 7; d++) {

            int dayIndex = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7;

            String currentDate = dateKey.format(day.getTime());

            if (preferences.getBoolean("off_" + dayIndex, false)) {
                day.add(Calendar.DAY_OF_YEAR, 1);
                continue;
            }

            int start = startTimes[dayIndex];
            int end = endTimes[dayIndex];

            if (d == 0) {
                Calendar now = Calendar.getInstance();

                int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60
                        + now.get(Calendar.MINUTE);

                start = Math.max(start, nowMinutes);
            }

            if (start < end) {

                ArrayList<int[]> freeIntervals =
                        getFreeIntervals(dayIndex, start, end);

                for (int[] interval : freeIntervals) {

                    int current = interval[0];
                    int intervalEnd = interval[1];

                    while (current < intervalEnd) {

                        StudyItem item =
                                findBestItem(items, currentDate, current);

                        if (item == null) break;

                        int available = intervalEnd - current;

                        if (item.type.equals("Exam")
                                && item.deadline.equals(currentDate)) {

                            available = Math.min(
                                    available,
                                    item.examTime - current);
                        }

                        if (available <= 0) {
                            item.blockedToday = true;
                            break;
                        }

                        int duration = Math.min(
                                60,
                                Math.min(item.remainingMinutes, available));

                        if (duration <= 0) break;

                        int finish = current + duration;

                        try {
                            JSONObject session = new JSONObject();

                            session.put("name", item.name);
                            session.put("type", item.type);
                            session.put("date", currentDate);
                            session.put("deadline", item.deadline);
                            session.put("start", formatTime(current));
                            session.put("end", formatTime(finish));
                            session.put("duration", duration);
                            session.put("status", "PENDING");
                            session.put("priority", item.priority);

                            if (item.type.equals("Exam")) {
                                session.put("examTime", item.examTime);
                            }

                            generated.put(session);

                        } catch (Exception ignored) {
                        }

                        item.remainingMinutes -= duration;
                        current = finish;
                    }
                }
            }

            day.add(Calendar.DAY_OF_YEAR, 1);
        }

        for (StudyItem item : items) {
            if (item.remainingMinutes > 0
                    && item.deadline.compareTo(
                    dateKey.format(today.getTime())) >= 0) {

                addUnscheduled(
                        unscheduled,
                        item,
                        "Not enough available time before deadline");
            }
        }

        preferences.edit()
                .putString("generated_schedule", generated.toString())
                .putString("unscheduled_hours", unscheduled.toString())
                .apply();

        int totalMinutes = 0;

        for (int i = 0; i < generated.length(); i++) {
            totalMinutes += generated.optJSONObject(i)
                    .optInt("duration", 0);
        }

        plannerResult.setText(
                "Plan generated successfully!\n"
                        + "Study sessions: " + generated.length()
                        + "\nPlanned study time: "
                        + String.format(Locale.getDefault(),
                        "%.1f hours", totalMinutes / 60.0)
                        + "\nItems needing more time: "
                        + unscheduled.length());

        openStudySchedule();
    }

    private void readTasks(ArrayList<StudyItem> items,
                           Calendar today,
                           SimpleDateFormat dateKey) {

        SimpleDateFormat taskFormat =
                new SimpleDateFormat("d/M/yyyy", Locale.getDefault());

        taskFormat.setLenient(false);

        try {
            JSONArray tasks = rowsToJson(
                    new com.example.studentplanner.DatabaseHelper(this).getActiveTasks());

            for (int i = 0; i < tasks.length(); i++) {

                JSONObject task = tasks.getJSONObject(i);

                String name = task.optString("name", "Task").trim();
                String subject = task.optString("subject", "").trim();
                String taskType = task.optString("taskType", "").trim();

                String dateText = task.optString("date", "");

                Date dueDate = taskFormat.parse(dateText);

                if (dueDate == null) continue;

                Calendar due = Calendar.getInstance();
                due.setTime(dueDate);

                String deadline = dateKey.format(due.getTime());

                int count = task.optInt("count", 1);

                if (count <= 0) count = 1;

                int estimatedMinutes;

                if (taskType.isEmpty() && task.has("duration")) {

                    double oldHours = task.optDouble("duration", 0);

                    estimatedMinutes = (int) Math.ceil(oldHours * 60);

                } else {

                    estimatedMinutes =
                            estimateTaskMinutes(taskType, count);
                }

                if (estimatedMinutes <= 0) continue;

                String priorityText = task.optString(
                        "priority", "Medium").toLowerCase(Locale.US);

                int priority = 2;

                if (priorityText.contains("high")) {
                    priority = 3;
                } else if (priorityText.contains("low")) {
                    priority = 1;
                }

                String displayName = name;

                if (!subject.isEmpty()) {
                    displayName = subject + " - " + name;
                }

                if (!taskType.isEmpty()) {
                    displayName += " (" + count + " " + taskType + ")";
                }

                items.add(new StudyItem(
                        displayName,
                        "Task",
                        deadline,
                        estimatedMinutes,
                        priority,
                        -1
                ));
            }

        } catch (Exception e) {

            Toast.makeText(this,
                    "Could not read tasks. Check task information.",
                    Toast.LENGTH_LONG).show();

            items.clear();
        }
    }

    // Reads database rows into the same JSON shape the planner already uses
    private JSONArray rowsToJson(android.database.Cursor cursor) throws org.json.JSONException {
        JSONArray rows = new JSONArray();
        while (cursor.moveToNext()) {
            JSONObject row = new JSONObject();
            for (int c = 0; c < cursor.getColumnCount(); c++) {
                row.put(cursor.getColumnName(c), cursor.getString(c));
            }
            rows.put(row);
        }
        cursor.close();
        return rows;
    }

    private int estimateTaskMinutes(String taskType, int count) {

        int minutesPerUnit = 45;

        switch (taskType.toLowerCase(Locale.US)) {

            case "lecture":
                minutesPerUnit = 60;
                break;

            case "sheet":
                minutesPerUnit = 45;
                break;

            case "assignment":
                minutesPerUnit = 90;
                break;

            case "revision":
                minutesPerUnit = 40;
                break;

            case "other":
                minutesPerUnit = 45;
                break;
        }

        return minutesPerUnit * count;
    }

    private void readExams(ArrayList<StudyItem> items,
                           Calendar today,
                           SimpleDateFormat dateKey) {

        SimpleDateFormat examFormat =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        examFormat.setLenient(false);

        try {
            JSONArray exams = rowsToJson(
                    new com.example.studentplanner.DatabaseHelper(this).getAllExams());

            for (int i = 0; i < exams.length(); i++) {

                JSONObject exam = exams.getJSONObject(i);

                String subject = exam.optString(
                        "subject", "Exam").trim();

                Date date = examFormat.parse(
                        exam.optString("date", ""));

                if (date == null) continue;

                Calendar due = Calendar.getInstance();
                due.setTime(date);

                String deadline = dateKey.format(due.getTime());

                int estimatedMinutes = 120;

                int examTime = parseExamTime(
                        exam.optString("time", "23:59"));

                items.add(new StudyItem(
                        subject,
                        "Exam",
                        deadline,
                        estimatedMinutes,
                        4,
                        examTime
                ));
            }

        } catch (Exception e) {

            Toast.makeText(this,
                    "Could not read exams. Check exam dates.",
                    Toast.LENGTH_LONG).show();

            items.clear();
        }
    }

    private StudyItem findBestItem(ArrayList<StudyItem> items,
                                   String currentDate,
                                   int currentTime) {

        for (StudyItem item : items) {

            if (item.remainingMinutes <= 0) continue;

            if (item.deadline.compareTo(currentDate) < 0) continue;

            if (item.type.equals("Exam")
                    && item.deadline.equals(currentDate)
                    && currentTime >= item.examTime) {

                continue;
            }

            return item;
        }

        return null;
    }

    private void addUnscheduled(JSONArray array,
                                StudyItem item,
                                String reason) {

        try {
            JSONObject remaining = new JSONObject();

            remaining.put("name", item.name);
            remaining.put("type", item.type);
            remaining.put("deadline", item.deadline);
            remaining.put("remainingMinutes", item.remainingMinutes);
            remaining.put("reason", reason);

            array.put(remaining);

        } catch (Exception ignored) {
        }
    }

    private ArrayList<int[]> getFreeIntervals(int dayIndex,
                                              int start,
                                              int end) {

        ArrayList<int[]> busy = new ArrayList<>();
        ArrayList<int[]> free = new ArrayList<>();

        try {
            JSONArray events = new JSONArray(
                    preferences.getString("fixed_events", "[]"));

            for (int i = 0; i < events.length(); i++) {

                JSONObject event = events.getJSONObject(i);

                if (event.optInt("dayIndex", -1) == dayIndex) {

                    int eventStart = event.optInt("start", 0);
                    int eventEnd = event.optInt("end", 0);

                    if (eventEnd > start && eventStart < end) {

                        busy.add(new int[]{
                                Math.max(start, eventStart),
                                Math.min(end, eventEnd)
                        });
                    }
                }
            }

        } catch (Exception ignored) {
        }

        Collections.sort(busy,
                (a, b) -> Integer.compare(a[0], b[0]));

        int current = start;

        for (int[] interval : busy) {

            if (interval[0] > current) {
                free.add(new int[]{current, interval[0]});
            }

            current = Math.max(current, interval[1]);
        }

        if (current < end) {
            free.add(new int[]{current, end});
        }

        return free;
    }

    private void openStudySchedule() {
        startActivity(new android.content.Intent(
                SmartStudyPlanner.this,
                StudyScheduleActivity.class));
    }

    private Calendar startOfDay(Calendar source) {

        Calendar result = (Calendar) source.clone();

        result.set(Calendar.HOUR_OF_DAY, 0);
        result.set(Calendar.MINUTE, 0);
        result.set(Calendar.SECOND, 0);
        result.set(Calendar.MILLISECOND, 0);

        return result;
    }

    private void showTimePicker(int currentTime,
                                TimeSelectedListener listener) {

        int hour = currentTime / 60;
        int minute = currentTime % 60;

        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, selectedHour, selectedMinute) ->
                        listener.onTimeSelected(
                                selectedHour * 60 + selectedMinute),
                hour,
                minute,
                false
        );

        dialog.show();
    }

    private String formatTime(int totalMinutes) {

        int hour = totalMinutes / 60;
        int minute = totalMinutes % 60;

        return String.format(Locale.US,
                "%02d:%02d %s",
                (hour % 12 == 0) ? 12 : hour % 12,
                minute,
                hour >= 12 ? "PM" : "AM");
    }

    private int parseExamTime(String time) {

        try {
            String[] parts = time.split(":");

            return Integer.parseInt(parts[0]) * 60
                    + Integer.parseInt(parts[1]);

        } catch (Exception e) {
            return 23 * 60 + 59;
        }
    }

    private TextView makeText(String value,
                              int size,
                              String color,
                              boolean bold) {

        TextView text = new TextView(this);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(Color.parseColor(color));

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    private Button makeSmallButton(String value, String color) {

        Button button = new Button(this);

        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(12);
        button.setTextColor(Color.parseColor(
                color.equals("#FFFFFF") ? "#1D1160" : "#FFFFFF"));

        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor(color)));

        return button;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class StudyItem {

        String name, type, deadline;

        int remainingMinutes, priority, examTime;

        boolean blockedToday;

        StudyItem(String name,
                  String type,
                  String deadline,
                  int remainingMinutes,
                  int priority,
                  int examTime) {

            this.name = name;
            this.type = type;
            this.deadline = deadline;
            this.remainingMinutes = remainingMinutes;
            this.priority = priority;
            this.examTime = examTime;
        }
    }

    interface TimeSelectedListener {
        void onTimeSelected(int time);
    }
}