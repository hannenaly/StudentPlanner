package com.example.studentplanner;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;

public class StudyScheduleActivity extends AppCompatActivity {

    private LinearLayout scheduleContainer;
    private TextView tvTotalStudyHours, tvCompletedSessions, tvRemainingHours;
    private Button btnBackToPlanner;
    private SharedPreferences preferences;
    private JSONArray schedule;

    private final String[] days = {
            "Saturday", "Sunday", "Monday", "Tuesday",
            "Wednesday", "Thursday", "Friday"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_schedule);

        scheduleContainer = findViewById(R.id.scheduleContainer);
        tvTotalStudyHours = findViewById(R.id.tvTotalStudyHours);
        tvCompletedSessions = findViewById(R.id.tvCompletedSessions);
        tvRemainingHours = findViewById(R.id.tvRemainingHours);
        btnBackToPlanner = findViewById(R.id.btnBackToPlanner);

        preferences = getSharedPreferences("SmartPlanner", MODE_PRIVATE);
        btnBackToPlanner.setOnClickListener(v -> finish());
        loadSchedule();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (preferences != null) loadSchedule();
    }

    private void loadSchedule() {
        try {
            schedule = new JSONArray(preferences.getString("generated_schedule", "[]"));
            displaySchedule();
        } catch (Exception e) {
            Toast.makeText(this, "Could not load study schedule",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void displaySchedule() {
        scheduleContainer.removeAllViews();

        int totalMinutes = 0;
        int completed = 0;
        int pendingMinutes = 0;

        if (schedule.length() == 0) {
            TextView empty = createText(
                    "No study sessions found.\nGenerate your plan first.",
                    16, "#64748B");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(20, 40, 20, 40);
            scheduleContainer.addView(empty);
        }

        String currentDate = "";
        for (int i = 0; i < schedule.length(); i++) {
            JSONObject session = schedule.optJSONObject(i);
            if (session == null) continue;

            String date = session.optString("date", "");
            String name = session.optString("name", "Study Session");
            String type = session.optString("type", "Task");
            String start = session.optString("start", "");
            String end = session.optString("end", "");
            String status = session.optString("status", "PENDING");
            int duration = session.optInt("duration", 0);

            totalMinutes += duration;
            if (status.equals("DONE")) completed++;
            else if (!status.equals("MISSED")) pendingMinutes += duration;

            if (!date.equals(currentDate)) {
                currentDate = date;
                TextView dayTitle = createText(formatDate(date), 18, "#172554");
                dayTitle.setTypeface(null, Typeface.BOLD);
                dayTitle.setPadding(2, 18, 0, 9);
                scheduleContainer.addView(dayTitle);
            }

            addSessionCard(i, name, type, date, start, end, duration, status);
        }

        tvTotalStudyHours.setText(String.format(Locale.getDefault(),
                "%.1f hrs", totalMinutes / 60.0));
        tvCompletedSessions.setText(String.valueOf(completed));
        tvRemainingHours.setText(buildRemainingText(pendingMinutes));
    }

    private void addSessionCard(int position, String name, String type,
                                String date, String start, String end,
                                int duration, String status) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(13));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);

        int bgColor;
        if (status.equals("DONE")) bgColor = Color.parseColor("#E8F5EC");
        else if (status.equals("PENDING_RESCHEDULE")) bgColor = Color.parseColor("#FFF3DC");
        else if (status.equals("MISSED")) bgColor = Color.parseColor("#FCE8E8");
        else if (type.equalsIgnoreCase("Exam")) bgColor = Color.parseColor("#E8F6F0");
        else bgColor = Color.parseColor("#EAF0FF");

        GradientDrawable background = new GradientDrawable();
        background.setColor(bgColor);
        background.setCornerRadius(dp(18));
        background.setStroke(dp(1), Color.parseColor("#E0E7F2"));
        card.setBackground(background);
        card.setElevation(dp(2));

        TextView title = createText(
                (type.equalsIgnoreCase("Exam") ? "🎓  " : "📝  ") + name,
                16, "#172554");
        title.setTypeface(null, Typeface.BOLD);
        card.addView(title);

        TextView typeText = createText(
                type.equalsIgnoreCase("Exam") ? "Exam preparation" : "Task",
                12, type.equalsIgnoreCase("Exam") ? "#267348" : "#2457A6");
        typeText.setPadding(0, dp(4), 0, dp(4));
        card.addView(typeText);

        TextView time = createText("🕒  " + start + " - " + end, 14, "#475569");
        card.addView(time);

        TextView durationText = createText(
                String.format(Locale.getDefault(), "⏳  %.1f hours", duration / 60.0),
                13, "#64748B");
        durationText.setPadding(0, dp(5), 0, dp(8));
        card.addView(durationText);

        if (status.equals("DONE")) {
            TextView done = createText("✓  Completed", 14, "#267348");
            done.setTypeface(null, Typeface.BOLD);
            card.addView(done);
        } else if (status.equals("MISSED")) {
            TextView missed = createText("✕  Marked as missed", 14, "#B45353");
            missed.setTypeface(null, Typeface.BOLD);
            card.addView(missed);
        } else {
            LinearLayout buttons = new LinearLayout(this);
            buttons.setOrientation(LinearLayout.HORIZONTAL);

            Button doneButton = makeButton("✓  Done", "#16804A");
            Button moveButton = makeButton(
                    status.equals("PENDING_RESCHEDULE") ? "Find New Time" : "↻  Reschedule",
                    "#D97706");

            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    0, dp(45), 1);
            buttonParams.setMargins(dp(3), dp(7), dp(3), 0);
            buttons.addView(doneButton, buttonParams);

            LinearLayout.LayoutParams moveParams = new LinearLayout.LayoutParams(
                    0, dp(45), 1);
            moveParams.setMargins(dp(3), dp(7), dp(3), 0);
            buttons.addView(moveButton, moveParams);
            card.addView(buttons);

            doneButton.setOnClickListener(v -> markAsDone(position));
            moveButton.setOnClickListener(v -> askToReschedule(position));
        }

        scheduleContainer.addView(card);
    }

    private void markAsDone(int position) {
        try {
            JSONObject session = schedule.getJSONObject(position);
            session.put("status", "DONE");
            saveSchedule();
            displaySchedule();
            Toast.makeText(this, "Session completed!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not update session", Toast.LENGTH_SHORT).show();
        }
    }

    private void askToReschedule(int position) {
        try {
            JSONObject session = schedule.getJSONObject(position);
            session.put("status", "PENDING_RESCHEDULE");
            saveSchedule();
            displaySchedule();

            Slot slot = findAlternativeSlot(position, session);
            if (slot == null) {
                new AlertDialog.Builder(this)
                        .setTitle("No Available Time")
                        .setMessage("I couldn't find a free slot for this session before its deadline. "
                                + "You can increase your availability or adjust fixed events, then generate the plan again.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }

            String message = "Suggested new time:\n\n"
                    + formatDate(slot.date) + "\n"
                    + slot.startText + " - " + slot.endText
                    + "\n\nDo you want to move this session to this time?";

            new AlertDialog.Builder(this)
                    .setTitle("New Study Time")
                    .setMessage(message)
                    .setPositiveButton("Approve", (dialog, which) ->
                            approveNewTime(position, slot))
                    .setNegativeButton("Reject", (dialog, which) ->
                            rejectNewTime(position))
                    .setNeutralButton("Cancel", null)
                    .show();

        } catch (Exception e) {
            Toast.makeText(this, "Could not suggest a new time", Toast.LENGTH_SHORT).show();
        }
    }

    private Slot findAlternativeSlot(int movingPosition, JSONObject movingSession) {
        String deadline = movingSession.optString("deadline",
                movingSession.optString("date", ""));
        int duration = movingSession.optInt("duration", 0);
        String type = movingSession.optString("type", "Task");
        String name = movingSession.optString("name", "");
        if (deadline.length() != 8 || duration <= 0) return null;

        Calendar today = Calendar.getInstance();
        clearTime(today);
        Calendar lastDay = parseDate(deadline);
        if (lastDay == null || lastDay.before(today)) return null;

        Calendar day = (Calendar) today.clone();
        while (!day.after(lastDay)) {
            String dateText = dateKey(day);
            int dayIndex = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7;

            if (!preferences.getBoolean("off_" + dayIndex, false)) {
                int start = preferences.getInt("start_" + dayIndex, 17 * 60);
                int end = preferences.getInt("end_" + dayIndex, 21 * 60);

                if (sameDay(day, today)) {
                    Calendar now = Calendar.getInstance();
                    start = Math.max(start,
                            now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE));
                }

                if (type.equalsIgnoreCase("Exam") && dateText.equals(deadline)) {
                    int examTime = movingSession.optInt("examTime",
                            getExamTime(name, deadline));
                    end = Math.min(end, examTime);
                }

                if (start < end) {
                    ArrayList<int[]> free = getFreeIntervals(dayIndex, start, end,
                            dateText, movingPosition);

                    for (int[] interval : free) {
                        if (interval[1] - interval[0] >= duration) {
                            Slot slot = new Slot();
                            slot.date = dateText;
                            slot.start = interval[0];
                            slot.end = interval[0] + duration;
                            slot.startText = formatTime(slot.start);
                            slot.endText = formatTime(slot.end);
                            return slot;
                        }
                    }
                }
            }
            day.add(Calendar.DAY_OF_YEAR, 1);
        }
        return null;
    }

    private ArrayList<int[]> getFreeIntervals(int dayIndex, int start, int end,
                                              String dateText, int movingPosition) {
        ArrayList<int[]> busy = new ArrayList<>();
        ArrayList<int[]> free = new ArrayList<>();

        try {
            JSONArray events = new JSONArray(preferences.getString("fixed_events", "[]"));
            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.getJSONObject(i);
                if (event.optInt("dayIndex", -1) == dayIndex) {
                    int eventStart = event.optInt("start", 0);
                    int eventEnd = event.optInt("end", 0);
                    if (eventEnd > start && eventStart < end) {
                        busy.add(new int[]{Math.max(start, eventStart),
                                Math.min(end, eventEnd)});
                    }
                }
            }
        } catch (Exception ignored) { }

        for (int i = 0; i < schedule.length(); i++) {
            if (i == movingPosition) continue;
            JSONObject other = schedule.optJSONObject(i);
            if (other == null) continue;
            if (!dateText.equals(other.optString("date"))) continue;

            String status = other.optString("status", "PENDING");
            if (status.equals("DONE") || status.equals("MISSED")) continue;

            int otherStart = parseTime(other.optString("start", ""));
            int otherEnd = parseTime(other.optString("end", ""));
            if (otherEnd > start && otherStart < end) {
                busy.add(new int[]{Math.max(start, otherStart),
                        Math.min(end, otherEnd)});
            }
        }

        Collections.sort(busy, (a, b) -> Integer.compare(a[0], b[0]));
        int current = start;
        for (int[] interval : busy) {
            if (interval[0] > current) free.add(new int[]{current, interval[0]});
            current = Math.max(current, interval[1]);
        }
        if (current < end) free.add(new int[]{current, end});
        return free;
    }

    private void approveNewTime(int position, Slot slot) {
        try {
            JSONObject session = schedule.getJSONObject(position);
            session.put("date", slot.date);
            session.put("start", slot.startText);
            session.put("end", slot.endText);
            session.put("status", "PENDING");
            session.put("rescheduled", true);
            saveSchedule();
            sortSchedule();
            displaySchedule();
            Toast.makeText(this, "New study time saved!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not save new time", Toast.LENGTH_SHORT).show();
        }
    }

    private void rejectNewTime(int position) {
        try {
            JSONObject session = schedule.getJSONObject(position);
            session.put("status", "MISSED");
            saveSchedule();
            displaySchedule();
            Toast.makeText(this, "Alternative rejected. Session marked as missed.",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not update session", Toast.LENGTH_SHORT).show();
        }
    }

    private void sortSchedule() {
        ArrayList<JSONObject> items = new ArrayList<>();
        for (int i = 0; i < schedule.length(); i++) {
            JSONObject item = schedule.optJSONObject(i);
            if (item != null) items.add(item);
        }

        Collections.sort(items, (a, b) -> {
            int dateCompare = a.optString("date").compareTo(b.optString("date"));
            if (dateCompare != 0) return dateCompare;
            return Integer.compare(parseTime(a.optString("start")),
                    parseTime(b.optString("start")));
        });

        JSONArray sorted = new JSONArray();
        for (JSONObject item : items) sorted.put(item);
        schedule = sorted;
        saveSchedule();
    }

    private String buildRemainingText(int pendingMinutes) {
        StringBuilder result = new StringBuilder();
        result.append(String.format(Locale.getDefault(),
                "Scheduled but not completed: %.1f hours",
                pendingMinutes / 60.0));

        try {
            JSONArray unscheduled = new JSONArray(
                    preferences.getString("unscheduled_hours", "[]"));
            if (unscheduled.length() > 0) {
                result.append("\n\nWork that could not fit in the plan:\n");
                for (int i = 0; i < unscheduled.length(); i++) {
                    JSONObject item = unscheduled.getJSONObject(i);
                    result.append("• ")
                            .append(item.optString("name", "Study item"))
                            .append(" — ")
                            .append(String.format(Locale.getDefault(), "%.1f",
                                    item.optInt("remainingMinutes", 0) / 60.0))
                            .append(" hrs");
                    String reason = item.optString("reason", "");
                    if (!reason.isEmpty()) result.append(" (").append(reason).append(")");
                    result.append("\n");
                }
            }
        } catch (Exception ignored) { }

        if (pendingMinutes == 0
                && preferences.getString("unscheduled_hours", "[]").equals("[]")) {
            result.append("\n\nGreat! Nothing is left unscheduled.");
        }
        return result.toString();
    }

    private int getExamTime(String subject, String dateKey) {
        android.database.Cursor cursor = new DatabaseHelper(this).getAllExams();
        int result = 23 * 60 + 59;
        while (cursor.moveToNext()) {
            String examSubject = cursor.getString(cursor.getColumnIndexOrThrow("subject"));
            String examDate = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            if (subject.equalsIgnoreCase(examSubject)
                    && examDate != null
                    && dateKey.equals(examDate.replace("-", ""))) {
                result = parse24HourTime(
                        cursor.getString(cursor.getColumnIndexOrThrow("time")));
                break;
            }
        }
        cursor.close();
        return result;
    }

    private int parse24HourTime(String value) {
        try {
            String[] parts = value.split(":");
            return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        } catch (Exception e) {
            return 23 * 60 + 59;
        }
    }

    private int parseTime(String value) {
        try {
            SimpleDateFormat format = new SimpleDateFormat("hh:mm a", Locale.US);
            Date date = format.parse(value);
            if (date == null) return 0;
            Calendar c = Calendar.getInstance();
            c.setTime(date);
            return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        } catch (Exception e) {
            return 0;
        }
    }

    private String formatTime(int minutes) {
        int hour = minutes / 60;
        int minute = minutes % 60;
        return String.format(Locale.US, "%02d:%02d %s",
                (hour % 12 == 0) ? 12 : hour % 12,
                minute, hour >= 12 ? "PM" : "AM");
    }

    private String dateKey(Calendar calendar) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(calendar.getTime());
    }

    private Calendar parseDate(String value) {
        try {
            Date date = new SimpleDateFormat("yyyyMMdd", Locale.US).parse(value);
            if (date == null) return null;
            Calendar c = Calendar.getInstance();
            c.setTime(date);
            clearTime(c);
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private void clearTime(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private String formatDate(String date) {
        try {
            Date parsed = new SimpleDateFormat("yyyyMMdd", Locale.US).parse(date);
            if (parsed != null) {
                return new SimpleDateFormat("EEEE, dd MMMM", Locale.getDefault())
                        .format(parsed);
            }
        } catch (Exception ignored) { }
        return date;
    }

    private void saveSchedule() {
        preferences.edit().putString("generated_schedule", schedule.toString()).apply();
    }

    private TextView createText(String value, int size, String color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(Color.parseColor(color));
        return text;
    }

    private Button makeButton(String value, String color) {
        Button button = new Button(this);
        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(12);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                Color.parseColor(color)));
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class Slot {
        String date, startText, endText;
        int start, end;
    }
}