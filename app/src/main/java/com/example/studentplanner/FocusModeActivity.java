package com.example.studentplanner;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.Vibrator;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FocusModeActivity extends AppCompatActivity implements SensorEventListener {

    private TextView tvFocusTime, tvFocusStatus;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Vibrator vibrator;
    private DatabaseHelper databaseHelper;

    private final FlipDetector flipDetector = new FlipDetector();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean running = false;
    private long startedAt = 0;
    private long elapsedBefore = 0;
    private int savedMinutes = 0;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            showTime();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_focus_mode);

        tvFocusTime = findViewById(R.id.tvFocusTime);
        tvFocusStatus = findViewById(R.id.tvFocusStatus);
        Button btnNewSession = findViewById(R.id.btnNewSession);

        databaseHelper = new DatabaseHelper(this);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        if (savedInstanceState != null) {
            elapsedBefore = savedInstanceState.getLong("elapsed");
            savedMinutes = savedInstanceState.getInt("savedMinutes");
        }

        if (accelerometer == null) {
            tvFocusStatus.setText("This device has no accelerometer, so Focus Mode cannot run.");
        }

        btnNewSession.setOnClickListener(v -> {
            pauseTimer();
            flipDetector.reset();
            elapsedBefore = 0;
            savedMinutes = 0;
            showTime();
        });

        showTime();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The sensor stops if the screen sleeps, so keep it awake on this screen.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        sensorManager.unregisterListener(this);
        flipDetector.reset();
        pauseTimer();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong("elapsed", elapsed());
        outState.putInt("savedMinutes", savedMinutes);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        boolean faceDown = flipDetector.update(
                event.values[0], event.values[1], event.values[2],
                SystemClock.elapsedRealtime());

        if (faceDown && !running) {
            startTimer();
        } else if (!faceDown && running) {
            pauseTimer();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void startTimer() {
        running = true;
        startedAt = SystemClock.elapsedRealtime();
        tvFocusStatus.setText("Focusing... lift the phone to pause.");
        setBrightness(0.01f);
        vibrate(150);
        handler.post(tick);
    }

    private void pauseTimer() {
        if (!running) {
            return;
        }

        elapsedBefore = elapsed();
        running = false;
        handler.removeCallbacks(tick);
        tvFocusStatus.setText("Paused. Place the phone face down to continue.");
        setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE);
        vibrate(400);
        showTime();
        saveStudyTime();
    }

    private long elapsed() {
        return running
                ? elapsedBefore + SystemClock.elapsedRealtime() - startedAt
                : elapsedBefore;
    }

    // Adds only the whole minutes that were not saved yet to Study Statistics.
    private void saveStudyTime() {
        int totalMinutes = (int) (elapsedBefore / 60000);

        if (totalMinutes > savedMinutes) {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            databaseHelper.addStudyMinutes(today, totalMinutes - savedMinutes);
            savedMinutes = totalMinutes;
        }
    }

    private void showTime() {
        long seconds = elapsed() / 1000;
        tvFocusTime.setText(String.format(Locale.US, "%02d:%02d:%02d",
                seconds / 3600, (seconds / 60) % 60, seconds % 60));
    }

    private void setBrightness(float value) {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.screenBrightness = value;
        getWindow().setAttributes(params);
    }

    @SuppressWarnings("deprecation")
    private void vibrate(long milliseconds) {
        if (vibrator != null) {
            vibrator.vibrate(milliseconds);
        }
    }
}