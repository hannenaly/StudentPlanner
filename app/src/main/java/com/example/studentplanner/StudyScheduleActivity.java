package com.example.studentplanner;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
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
    private LinearLayout dayStrip;
    private HorizontalScrollView dayScroll;
    private TextView tvMonth;
    private String selectedDate;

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

        dayStrip = findViewById(R.id.dayStrip);
        dayScroll = findViewById(R.id.dayScroll);
        tvMonth = findViewById(R.id.tvMonth);
        findViewById(R.id.btnAddPlan).setOnClickListener(v -> finish());
        tvMonth.setOnClickListener(v -> {
            selectedDate = dateKey(Calendar.getInstance());
            displaySchedule();
        });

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

        for (int i = 0; i < schedule.length(); i++) {
            JSONObject session = schedule.optJSONObject(i);
            if (session == null) continue;
            String status = session.optString("status", "PENDING");
            int duration = session.optInt("duration", 0);
            totalMinutes += duration;
            if (status.equals("DONE")) completed++;
            else if (!status.equals("MISSED")) pendingMinutes += duration;
        }

        if (selectedDate == null) selectedDate = firstDateToShow();
        showDayStrip();
        showTimeline();

        tvTotalStudyHours.setText(String.format(Locale.getDefault(),
                "%.1f hrs planned", totalMinutes / 60.0));
        tvCompletedSessions.setText(completed + " completed");
        tvRemainingHours.setText(buildRemainingText(pendingMinutes));
    }

    /** Today if it has sessions, otherwise the next day that has one. */
    private String firstDateToShow() {
        String today = dateKey(Calendar.getInstance());
        String next = null;
        for (int i = 0; i < schedule.length(); i++) {
            JSONObject session = schedule.optJSONObject(i);
            if (session == null) continue;
            String date = session.optString("date", "");
            if (date.compareTo(today) >= 0 && (next == null || date.compareTo(next) < 0)) {
                next = date;
            }
        }
        return next != null ? next : today;
    }

    private void showDayStrip() {
        dayStrip.removeAllViews();

        Calendar day = Calendar.getInstance();
        clearTime(day);
        Calendar last = (Calendar) day.clone();
        last.add(Calendar.DAY_OF_YEAR, 6);

        for (int i = 0; i < schedule.length(); i++) {
            JSONObject session = schedule.optJSONObject(i);
            if (session == null) continue;
            Calendar date = parseDate(session.optString("date", ""));
            if (date == null) continue;
            if (date.before(day)) day = (Calendar) date.clone();
            if (date.after(last)) last = (Calendar) date.clone();
        }

        View selectedView = null;
        while (!day.after(last)) {
            String key = dateKey(day);
            boolean selected = key.equals(selectedDate);
            int count = sessionsOn(key).size();

            LinearLayout pill = new LinearLayout(this);
            pill.setOrientation(LinearLayout.VERTICAL);
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(rounded(selected ? "#1D1160" : "#FFFFFF", 30));

            pill.addView(createText(new SimpleDateFormat("EEE", Locale.US).format(day.getTime()),
                    12, selected ? "#DCD6F5" : "#9D99AE"));
            TextView number = createText(String.valueOf(day.get(Calendar.DAY_OF_MONTH)),
                    21, selected ? "#FFFFFF" : "#2B2647");
            number.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            pill.addView(number);
            pill.addView(createText(count + (count == 1 ? " task" : " tasks"),
                    11, selected ? "#FFC815" : "#9D99AE"));

            pill.setOnClickListener(v -> {
                selectedDate = key;
                displaySchedule();
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(56), dp(88));
            params.setMarginEnd(dp(7));
            dayStrip.addView(pill, params);
            if (selected) {
                selectedView = pill;
                tvMonth.setText(new SimpleDateFormat("MMM yyyy", Locale.US).format(day.getTime()));
            }
            day.add(Calendar.DAY_OF_YEAR, 1);
        }

        View target = selectedView;
        if (target != null) {
            dayScroll.post(() -> dayScroll.scrollTo(Math.max(0, target.getLeft() - dp(120)), 0));
        }
    }

    private ArrayList<Integer> sessionsOn(String date) {
        ArrayList<Integer> positions = new ArrayList<>();
        for (int i = 0; i < schedule.length(); i++) {
            JSONObject session = schedule.optJSONObject(i);
            if (session != null && date.equals(session.optString("date"))) positions.add(i);
        }
        Collections.sort(positions, (a, b) -> Integer.compare(
                parseTime(schedule.optJSONObject(a).optString("start")),
                parseTime(schedule.optJSONObject(b).optString("start"))));
        return positions;
    }

    /** Session cards and free time of the selected day, ordered by start time. */
    private void showTimeline() {
        ArrayList<int[]> rows = new ArrayList<>(); // {start minute, position or -1}
        for (int position : sessionsOn(selectedDate)) {
            rows.add(new int[]{parseTime(schedule.optJSONObject(position).optString("start")),
                    position});
        }

        if (rows.isEmpty()) {
            TextView empty = createText(schedule.length() == 0
                            ? "No study sessions yet.\nGenerate your plan first."
                            : "No study sessions on this day.",
                    15, "#6F6B85");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(36), dp(20), dp(36));
            scheduleContainer.addView(empty);
            return;
        }

        for (int[] gap : openSlots(selectedDate)) rows.add(new int[]{gap[0], -1});
        Collections.sort(rows, (a, b) -> Integer.compare(a[0], b[0]));

        for (int[] row : rows) {
            if (row[1] < 0) addOpenSlot(row[0]);
            else addSessionCard(row[1]);
        }
    }

    private ArrayList<int[]> openSlots(String date) {
        ArrayList<int[]> open = new ArrayList<>();
        Calendar day = parseDate(date);
        Calendar today = Calendar.getInstance();
        clearTime(today);
        if (day == null || day.before(today)) return open;

        int dayIndex = (day.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        if (preferences.getBoolean("off_" + dayIndex, false)) return open;
        int start = preferences.getInt("start_" + dayIndex, 17 * 60);
        int end = preferences.getInt("end_" + dayIndex, 21 * 60);
        if (sameDay(day, today)) {
            Calendar now = Calendar.getInstance();
            start = Math.max(start,
                    now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE));
        }
        if (start >= end) return open;

        // -1: keep every session busy, then drop gaps used by finished or missed ones
        for (int[] gap : getFreeIntervals(dayIndex, start, end, date, -1)) {
            boolean used = false;
            for (int position : sessionsOn(date)) {
                JSONObject s = schedule.optJSONObject(position);
                if (parseTime(s.optString("start")) < gap[1]
                        && parseTime(s.optString("end")) > gap[0]) used = true;
            }
            if (!used && gap[1] - gap[0] >= 30) open.add(gap);
        }
        return open;
    }

    private LinearLayout addTimeRow(int minutes, boolean faded) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        String[] time = formatTime(minutes).split(" ");
        LinearLayout timeColumn = new LinearLayout(this);
        timeColumn.setOrientation(LinearLayout.VERTICAL);
        timeColumn.setPadding(0, dp(12), 0, 0);
        TextView hour = createText(time[0], 16, faded ? "#9D99AE" : "#2B2647");
        hour.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        timeColumn.addView(hour);
        timeColumn.addView(createText(time[1], 12, "#9D99AE"));
        row.addView(timeColumn, new LinearLayout.LayoutParams(dp(62),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        scheduleContainer.addView(row, params);
        return row;
    }

    private void addOpenSlot(int start) {
        LinearLayout row = addTimeRow(start, true);
        TextView slot = createText("+   Open slot, free to study", 14, "#6F6B85");
        slot.setGravity(Gravity.CENTER_VERTICAL);
        slot.setPadding(dp(18), 0, dp(12), 0);
        GradientDrawable dashed = rounded("#00000000", 22);
        dashed.setStroke(dp(1), Color.parseColor("#CFC9E6"), dp(5), dp(4));
        slot.setBackground(dashed);
        row.addView(slot, new LinearLayout.LayoutParams(0, dp(58), 1));
    }

    private void addSessionCard(int position) {
        JSONObject session = schedule.optJSONObject(position);
        String name = session.optString("name", "Study Session");
        boolean exam = session.optString("type", "Task").equalsIgnoreCase("Exam");
        String status = session.optString("status", "PENDING");
        int duration = session.optInt("duration", 0);

        LinearLayout row = addTimeRow(parseTime(session.optString("start")), false);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(12));
        card.setBackground(rounded("#FFFFFF", 22));
        row.addView(card, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(exam ? R.drawable.ic_schedule_exam : R.drawable.ic_schedule_task);
        icon.setPadding(dp(12), dp(12), dp(12), dp(12));
        icon.setBackground(rounded(exam ? "#FFF4CC" : "#F1ECFE", 24));
        top.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, 0, 0);
        TextView title = createText(name, 16, "#2B2647");
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        texts.addView(title);
        texts.addView(createText((exam ? "Exam prep" : "Task") + " · "
                + String.format(Locale.getDefault(), "%.1f hrs", duration / 60.0)
                + " · until " + session.optString("end"), 12, "#9D99AE"));
        top.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        card.addView(top);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(0, dp(10), 0, 0);

        TextView badge;
        if (status.equals("DONE")) badge = chip("Completed", "#1D1160", "#FFFFFF");
        else if (status.equals("MISSED")) badge = chip("Missed", "#D64550", "#FFFFFF");
        else if (status.equals("PENDING_RESCHEDULE")) badge = chip("Needs new time", "#FFC815", "#1D1160");
        else badge = chip("●  Scheduled", "#F4F3F8", "#2B2647");
        bottom.addView(badge, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(30)));

        if (!status.equals("DONE") && !status.equals("MISSED")) {
            LinearLayout actions = new LinearLayout(this);
            actions.setGravity(Gravity.END);
            TextView done = chip("✓ Done", "#F1ECFE", "#1D1160");
            TextView move = chip(status.equals("PENDING_RESCHEDULE")
                    ? "Find new time" : "↻ Reschedule", "#F1ECFE", "#7C3EF5");
            done.setOnClickListener(v -> markAsDone(position));
            move.setOnClickListener(v -> askToReschedule(position));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
            params.setMarginStart(dp(8));
            actions.addView(done, params);
            actions.addView(move, params);
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            actionParams.topMargin = dp(8);
            bottom.addView(actions, actionParams);
        }
        card.addView(bottom);
    }

    private TextView chip(String value, String fill, String textColor) {
        TextView chip = createText(value, 12, textColor);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(13), 0, dp(13), 0);
        chip.setBackground(rounded(fill, 20));
        return chip;
    }

    private GradientDrawable rounded(String color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.parseColor(color));
        shape.setCornerRadius(dp(radius));
        return shape;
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
            selectedDate = slot.date;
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

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class Slot {
        String date, startText, endText;
        int start, end;
    }
}