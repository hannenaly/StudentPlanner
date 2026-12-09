
package com.example.studentplanner;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

public class SubjectDetails extends AppCompatActivity {

    TextView tvSubjectName, tvDoctorName;
    TextView tvCreditHours, tvSection, tvRoom;

    Button btnBack;
    Button btnAddLectures, btnAddSheets, btnAddReferences;

    LinearLayout lecturesContainer;
    LinearLayout sheetsContainer;
    LinearLayout referencesContainer;

    SharedPreferences filePreferences;

    String subjectName;
    String selectedCategory;

    private static final int PICK_FILE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_subject_details);

        tvSubjectName = findViewById(R.id.tvSubjectName);
        tvDoctorName = findViewById(R.id.tvDoctorName);
        tvCreditHours = findViewById(R.id.tvCreditHours);
        tvSection = findViewById(R.id.tvSection);
        tvRoom = findViewById(R.id.tvRoom);

        btnBack = findViewById(R.id.btnBack);

        btnAddLectures = findViewById(R.id.btnAddLectures);
        btnAddSheets = findViewById(R.id.btnAddSheets);
        btnAddReferences = findViewById(R.id.btnAddReferences);

        lecturesContainer = findViewById(R.id.lecturesContainer);
        sheetsContainer = findViewById(R.id.sheetsContainer);
        referencesContainer = findViewById(R.id.referencesContainer);

        subjectName = getIntent().getStringExtra("subjectName");

        String doctorName = getIntent().getStringExtra("doctorName");
        String creditHours = getIntent().getStringExtra("creditHours");
        String section = getIntent().getStringExtra("section");
        String room = getIntent().getStringExtra("room");

        if (subjectName == null) {
            subjectName = "Subject";
        }

        tvSubjectName.setText(subjectName);
        tvDoctorName.setText("👨‍🏫 Doctor: " + doctorName);
        tvCreditHours.setText("⏰ Credit Hours: " + creditHours);
        tvSection.setText("📖 Section: " + section);
        tvRoom.setText("📍 Room: " + room);

        filePreferences = getSharedPreferences(
                "SubjectFiles",
                MODE_PRIVATE
        );

        btnBack.setOnClickListener(v -> finish());

        btnAddLectures.setOnClickListener(v -> openFilePicker("Lectures"));

        btnAddSheets.setOnClickListener(v ->
                openFilePicker("Sheets & Assignments"));

        btnAddReferences.setOnClickListener(v ->
                openFilePicker("References"));

        loadFiles();
    }

    private String getSubjectKey() {

        String encoded = Base64.encodeToString(
                subjectName.getBytes(StandardCharsets.UTF_8),
                Base64.URL_SAFE | Base64.NO_WRAP
        );

        return "files_" + encoded;
    }

    private void openFilePicker(String category) {

        selectedCategory = category;

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        intent.putExtra(
                Intent.EXTRA_MIME_TYPES,
                new String[]{
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                }
        );

        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent, PICK_FILE);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FILE && resultCode == RESULT_OK
                && data != null) {

            Uri fileUri = data.getData();

            if (fileUri == null) {
                return;
            }

            String fileName = getFileName(fileUri);

            if (!isSupportedFile(fileName)) {

                Toast.makeText(
                        this,
                        "Please select PDF, PPTX or DOCX",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            try {

                getContentResolver().takePersistableUriPermission(
                        fileUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

            } catch (SecurityException e) {
                e.printStackTrace();
            }

            saveFile(fileUri, fileName, selectedCategory);
        }
    }

    private String getFileName(Uri uri) {

        String result = "Unknown File";

        android.database.Cursor cursor = getContentResolver()
                .query(uri, null, null, null, null);

        if (cursor != null) {

            try {

                if (cursor.moveToFirst()) {

                    int index = cursor.getColumnIndex(
                            android.provider.OpenableColumns.DISPLAY_NAME
                    );

                    if (index != -1) {
                        result = cursor.getString(index);
                    }
                }

            } finally {
                cursor.close();
            }
        }

        return result;
    }

    private boolean isSupportedFile(String fileName) {

        String name = fileName.toLowerCase(Locale.ROOT);

        return name.endsWith(".pdf")
                || name.endsWith(".pptx")
                || name.endsWith(".docx");
    }

    private void saveFile(
            Uri uri,
            String fileName,
            String category
    ) {

        try {

            JSONArray files = new JSONArray(
                    filePreferences.getString(getSubjectKey(), "[]")
            );

            JSONObject file = new JSONObject();

            file.put("id", UUID.randomUUID().toString());
            file.put("name", fileName);
            file.put("uri", uri.toString());
            file.put("category", category);

            String mimeType = getContentResolver().getType(uri);

            file.put("mimeType", mimeType == null ? "*/*" : mimeType);

            files.put(file);

            filePreferences.edit()
                    .putString(getSubjectKey(), files.toString())
                    .apply();

            loadFiles();

            Toast.makeText(
                    this,
                    "File added successfully",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void loadFiles() {

        lecturesContainer.removeAllViews();
        sheetsContainer.removeAllViews();
        referencesContainer.removeAllViews();

        try {

            JSONArray files = new JSONArray(
                    filePreferences.getString(getSubjectKey(), "[]")
            );

            for (int i = 0; i < files.length(); i++) {

                JSONObject file = files.getJSONObject(i);

                String name = file.getString("name");
                String uri = file.getString("uri");
                String category = file.getString("category");
                String mimeType = file.optString("mimeType", "*/*");
                String id = file.optString("id", "");

                if (category.equals("Lectures")) {

                    addFileCard(
                            lecturesContainer,
                            name,
                            uri,
                            mimeType,
                            id
                    );

                } else if (category.equals("Sheets & Assignments")) {

                    addFileCard(
                            sheetsContainer,
                            name,
                            uri,
                            mimeType,
                            id
                    );

                } else if (category.equals("References")) {

                    addFileCard(
                            referencesContainer,
                            name,
                            uri,
                            mimeType,
                            id
                    );
                }
            }

            showEmptyMessages();

        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void showEmptyMessages() {

        if (lecturesContainer.getChildCount() == 0) {
            addEmptyMessage(lecturesContainer);
        }

        if (sheetsContainer.getChildCount() == 0) {
            addEmptyMessage(sheetsContainer);
        }

        if (referencesContainer.getChildCount() == 0) {
            addEmptyMessage(referencesContainer);
        }
    }

    private void addEmptyMessage(LinearLayout container) {

        TextView empty = new TextView(this);

        empty.setText("No files added yet");
        empty.setTextSize(13);
        empty.setTextColor(Color.GRAY);
        empty.setPadding(dp(8), dp(8), dp(8), dp(8));

        container.addView(empty);
    }

    private void addFileCard(
            LinearLayout container,
            String fileName,
            String uri,
            String mimeType,
            String id
    ) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        card.setBackground(createBackground(Color.WHITE, 14));
        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(10));

        card.setLayoutParams(cardParams);

        TextView icon = new TextView(this);

        icon.setText(getFileIcon(fileName));
        icon.setTextSize(25);
        icon.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(42), dp(42));

        iconParams.setMargins(0, 0, dp(10), 0);

        icon.setLayoutParams(iconParams);

        card.addView(icon);

        LinearLayout details = new LinearLayout(this);

        details.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        details.setLayoutParams(detailsParams);

        TextView name = new TextView(this);

        name.setText(fileName);
        name.setTextColor(Color.rgb(23, 54, 93));
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);

        details.addView(name);

        TextView type = new TextView(this);

        type.setText(getFileExtension(fileName) + " File");
        type.setTextColor(Color.GRAY);
        type.setTextSize(12);

        details.addView(type);

        card.addView(details);

        Button openButton = new Button(this);

        openButton.setText("Open");
        openButton.setTextSize(11);
        openButton.setAllCaps(false);
        openButton.setTextColor(Color.WHITE);
        openButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.rgb(23, 54, 93)
                )
        );

        card.addView(openButton);

        openButton.setOnClickListener(v -> openFile(uri, mimeType));

        TextView deleteButton = new TextView(this);

        deleteButton.setText("🗑️");
        deleteButton.setTextSize(19);
        deleteButton.setGravity(Gravity.CENTER);
        deleteButton.setPadding(dp(10), 0, dp(4), 0);

        card.addView(deleteButton);

        deleteButton.setOnClickListener(v ->
                confirmDelete(id, uri)
        );

        container.addView(card);
    }

    private String getFileIcon(String fileName) {

        String extension = getFileExtension(fileName);

        if (extension.equals("PDF")) {
            return "📕";
        }

        if (extension.equals("PPTX")) {
            return "📊";
        }

        if (extension.equals("DOCX")) {
            return "📘";
        }

        return "📄";
    }

    private String getFileExtension(String fileName) {

        int dot = fileName.lastIndexOf(".");

        if (dot == -1) {
            return "FILE";
        }

        return fileName.substring(dot + 1).toUpperCase(Locale.ROOT);
    }

    private void openFile(String uriString, String mimeType) {

        try {

            Uri uri = Uri.parse(uriString);

            Intent intent = new Intent(Intent.ACTION_VIEW);

            intent.setDataAndType(uri, mimeType);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "No application found to open this file",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void confirmDelete(String id, String uriString) {

        new AlertDialog.Builder(this)
                .setTitle("Delete File")
                .setMessage("Are you sure you want to delete this file?")
                .setPositiveButton("Delete", (dialog, which) ->
                        deleteFile(id, uriString))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteFile(String id, String uriString) {

        try {

            JSONArray oldFiles = new JSONArray(
                    filePreferences.getString(getSubjectKey(), "[]")
            );

            JSONArray newFiles = new JSONArray();

            for (int i = 0; i < oldFiles.length(); i++) {

                JSONObject file = oldFiles.getJSONObject(i);

                if (!file.optString("id", "").equals(id)) {
                    newFiles.put(file);
                }
            }

            filePreferences.edit()
                    .putString(getSubjectKey(), newFiles.toString())
                    .apply();

            try {

                getContentResolver().releasePersistableUriPermission(
                        Uri.parse(uriString),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

            } catch (SecurityException e) {
                e.printStackTrace();
            }

            loadFiles();

            Toast.makeText(
                    this,
                    "File removed",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private GradientDrawable createBackground(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {

        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }
}
