package com.example.studentplanner;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private EditText etEmail, etPassword;
    private Button btnLogin, btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();

        if (CloudSync.isReady(this)) {
            openHome();
            return;
        }

        buildScreen();

        // Signed in before, but the data was not restored yet
        if (auth.getCurrentUser() != null) {
            restoreData();
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(20), dp(28), dp(20), dp(24));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.cccc);
        root.addView(logo, new LinearLayout.LayoutParams(dp(120), dp(120)));

        root.addView(text("Student Planner", 26, "#243B64", true), spaced(10));
        root.addView(text("Plan • Study • Achieve", 14, "#667085", false), spaced(4));

        // White card that holds the form
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(22), dp(20), dp(14));
        card.setBackground(rounded("#FFFFFF", "#EAF0FC", 22));
        card.setElevation(dp(4));
        root.addView(card, spaced(26));

        card.addView(text("Welcome!", 20, "#17365D", true), spaced(0));
        card.addView(text("Log in to keep your study plan safe.",
                13, "#667085", false), spaced(4));

        etEmail = field("Email", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(etEmail, spaced(18));

        etPassword = field("Password (6 characters or more)", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(etPassword, spaced(12));

        btnLogin = button("Log in", "#17365D", "#FFFFFF");
        btnLogin.setOnClickListener(v -> submit(false));
        card.addView(btnLogin, spaced(20));

        btnRegister = button("Create account", "#EAF0FC", "#17365D");
        btnRegister.setOnClickListener(v -> submit(true));
        card.addView(btnRegister, spaced(6));

        TextView forgot = text("Forgot password?", 14, "#2457A6", true);
        forgot.setPadding(0, dp(14), 0, dp(10));
        forgot.setOnClickListener(v -> resetPassword());
        card.addView(forgot, spaced(4));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(Color.parseColor("#F7F8FC"));
        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView text(String value, int size, String color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.parseColor(color));
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private EditText field(String hint, int inputType) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setInputType(inputType);
        view.setTextSize(15);
        view.setTextColor(Color.parseColor("#17365D"));
        view.setHintTextColor(Color.parseColor("#667085"));
        view.setBackground(rounded("#F3F6FC", "#B8C8E0", 14));
        view.setPadding(dp(16), dp(15), dp(16), dp(15));
        return view;
    }

    private Button button(String label, String background, String textColor) {
        MaterialButton view = new MaterialButton(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextSize(16);
        view.setTextColor(Color.parseColor(textColor));
        view.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(background)));
        view.setCornerRadius(dp(16));
        view.setMinHeight(dp(54));
        return view;
    }

    private GradientDrawable rounded(String fill, String stroke, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.parseColor(fill));
        shape.setStroke(dp(1), Color.parseColor(stroke));
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private LinearLayout.LayoutParams spaced(int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(top);
        return params;
    }

    private void submit(boolean newAccount) {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty() || password.length() < 6) {
            show("Enter your email and a password of 6 characters or more");
            return;
        }

        setBusy(true);

        (newAccount
                ? auth.createUserWithEmailAndPassword(email, password)
                : auth.signInWithEmailAndPassword(email, password))
                .addOnSuccessListener(result -> restoreData())
                .addOnFailureListener(e -> {
                    setBusy(false);
                    show(e.getMessage());
                });
    }

    private void restoreData() {
        setBusy(true);

        CloudSync.restore(this, (success, error) -> {
            if (success) {
                openHome();
            } else {
                setBusy(false);
                show("Could not load your data. Check the internet and log in again.\n" + error);
            }
        });
    }

    private void resetPassword() {
        String email = etEmail.getText().toString().trim();

        if (email.isEmpty()) {
            show("Enter your email first");
            return;
        }

        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> show("Check your email"))
                .addOnFailureListener(e -> show(e.getMessage()));
    }

    private void openHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setBusy(boolean busy) {
        btnLogin.setEnabled(!busy);
        btnRegister.setEnabled(!busy);
    }

    private void show(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
