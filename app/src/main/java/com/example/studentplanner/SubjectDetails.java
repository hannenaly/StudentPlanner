
package com.example.studentplanner;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.ClipData;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class SubjectDetails extends AppCompatActivity {

    private TextView tvSubjectName, tvDoctorName, tvCreditHours;
    private TextView tvSection, tvRoom;

    private Button btnBack, btnAddLectures;
    private Button btnAddSheets, btnAddReferences;
    private Button btnTakePhoto, btnTakeVideo;

    private LinearLayout lecturesContainer;
    private LinearLayout sheetsContainer;
    private LinearLayout referencesContainer;

    private SharedPreferences filePreferences;

    private String subjectName;
    private String selectedCategory;

    private static final int PICK_FILE = 100;

    private Uri photoUri;

    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<Intent> videoLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_subject_details);

        // Bind views
        tvSubjectName = findViewById(R.id.tvSubjectName);
        tvDoctorName = findViewById(R.id.tvDoctorName);
        tvCreditHours = findViewById(R.id.tvCreditHours);
        tvSection = findViewById(R.id.tvSection);
        tvRoom = findViewById(R.id.tvRoom);

        btnBack = findViewById(R.id.btnBack);
        btnAddLectures = findViewById(R.id.btnAddLectures);
        btnAddSheets = findViewById(R.id.btnAddSheets);
        btnAddReferences = findViewById(R.id.btnAddReferences);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnTakeVideo = findViewById(R.id.btnTakeVideo);

        lecturesContainer = findViewById(R.id.lecturesContainer);
        sheetsContainer = findViewById(R.id.sheetsContainer);
        referencesContainer = findViewById(R.id.referencesContainer);

        // Get subject information
        subjectName = getIntent().getStringExtra("subjectName");

        String doctorName = getIntent().getStringExtra("doctorName");
        String creditHours = getIntent().getStringExtra("creditHours");
        String section = getIntent().getStringExtra("section");
        String room = getIntent().getStringExtra("room");

        if (subjectName == null) {
            subjectName = "";
        }

        tvSubjectName.setText(subjectName);
        tvDoctorName.setText("Doctor: " + safeText(doctorName));
        tvCreditHours.setText("Credit Hours: " + safeText(creditHours));
        tvSection.setText("Section: " + safeText(section));
        tvRoom.setText("Room: " + safeText(room));

        filePreferences = getSharedPreferences(
                "SubjectFiles",
                MODE_PRIVATE
        );

        // Photo camera launcher
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && photoUri != null) {

                        String photoName = "Photo_" +
                                getTimestamp() + ".jpg";

                        saveFile(
                                photoUri,
                                photoName,
                                "References"
                        );

                    } else {
                        Toast.makeText(
                                this,
                                "Photo was not saved",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        // Video camera launcher
        videoLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK &&
                            photoUri != null) {

                        String videoName = "Video_" +
                                getTimestamp() + ".mp4";

                        saveFile(
                                photoUri,
                                videoName,
                                "References"
                        );

                    } else {
                        Toast.makeText(
                                this,
                                "Video was not saved",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );

        // Button listeners
        btnBack.setOnClickListener(v -> finish());

        btnAddLectures.setOnClickListener(v ->
                openFilePicker("Lectures"));

        btnAddSheets.setOnClickListener(v ->
                openFilePicker("Sheets"));

        btnAddReferences.setOnClickListener(v ->
                openFilePicker("References"));

        btnTakePhoto.setOnClickListener(v -> takePhoto());

        btnTakeVideo.setOnClickListener(v -> takeVideo());

        loadFiles();
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    private String getTimestamp() {
        return new SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.getDefault()
        ).format(new Date());
    }

    // Get a unique key for each subject
    private String getSubjectKey() {

        String encoded = android.util.Base64.encodeToString(
                subjectName.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                ),
                android.util.Base64.URL_SAFE |
                        android.util.Base64.NO_WRAP
        );

        return "files_" + encoded;
    }

    // Open file picker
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

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION |
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        );

        startActivityForResult(intent, PICK_FILE);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FILE &&
                resultCode == RESULT_OK &&
                data != null) {

            Uri uri = data.getData();

            if (uri != null) {

                String fileName = getFileName(uri);

                if (isSupportedFile(fileName)) {

                    try {
                        getContentResolver().takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (Exception ignored) {
                    }

                    saveFile(uri, fileName, selectedCategory);

                } else {
                    Toast.makeText(
                            this,
                            "Only PDF, PPTX and DOCX files are supported",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        }
    }

    // Get file name
    private String getFileName(Uri uri) {

        String result = "Unknown File";

        Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null
        );

        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {

                    int nameIndex = cursor.getColumnIndex(
                            OpenableColumns.DISPLAY_NAME
                    );

                    if (nameIndex >= 0) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } finally {
                cursor.close();
            }
        }

        return result;
    }

    // Check supported document types
    private boolean isSupportedFile(String fileName) {

        if (fileName == null) {
            return false;
        }

        String name = fileName.toLowerCase(Locale.ROOT);

        return name.endsWith(".pdf") ||
                name.endsWith(".pptx") ||
                name.endsWith(".docx");
    }

    // Save file information
    private void saveFile(
            Uri uri,
            String fileName,
            String category
    ) {

        try {
            JSONArray files = new JSONArray(
                    filePreferences.getString(
                            getSubjectKey(),
                            "[]"
                    )
            );

            JSONObject fileObject = new JSONObject();

            fileObject.put("id", UUID.randomUUID().toString());
            fileObject.put("name", fileName);
            fileObject.put("uri", uri.toString());
            fileObject.put("category", category);

            String mimeType = getContentResolver().getType(uri);

            if (mimeType == null) {
                mimeType = getMimeTypeFromName(fileName);
            }

            fileObject.put("mimeType", mimeType);

            files.put(fileObject);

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

            Toast.makeText(
                    this,
                    "Error saving file",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Load saved files
    private void loadFiles() {

        lecturesContainer.removeAllViews();
        sheetsContainer.removeAllViews();
        referencesContainer.removeAllViews();

        String savedFiles = filePreferences.getString(
                getSubjectKey(),
                "[]"
        );

        try {
            JSONArray files = new JSONArray(savedFiles);

            for (int i = 0; i < files.length(); i++) {

                JSONObject file = files.getJSONObject(i);

                String id = file.optString("id");
                String name = file.optString("name");
                String uri = file.optString("uri");
                String category = file.optString("category");
                String mimeType = file.optString("mimeType");

                if (category.equals("Lectures")) {

                    addFileCard(
                            lecturesContainer,
                            name,
                            uri,
                            mimeType,
                            id
                    );

                } else if (category.equals("Sheets")) {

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

        } catch (JSONException e) {
            e.printStackTrace();
        }

        showEmptyMessages();
    }

    // Show empty category messages
    private void showEmptyMessages() {

        if (lecturesContainer.getChildCount() == 0) {
            addEmptyMessage(
                    lecturesContainer,
                    "No lectures added yet"
            );
        }

        if (sheetsContainer.getChildCount() == 0) {
            addEmptyMessage(
                    sheetsContainer,
                    "No sheets added yet"
            );
        }

        if (referencesContainer.getChildCount() == 0) {
            addEmptyMessage(
                    referencesContainer,
                    "No references added yet"
            );
        }
    }

    private void addEmptyMessage(
            LinearLayout container,
            String message
    ) {

        TextView textView = new TextView(this);

        textView.setText(message);
        textView.setTextColor(Color.GRAY);
        textView.setTextSize(13);
        textView.setGravity(Gravity.CENTER);
        textView.setPadding(10, 15, 10, 10);

        container.addView(textView);
    }

    // Create file card
    private void addFileCard(
            LinearLayout container,
            String fileName,
            String uri,
            String mimeType,
            String id
    ) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), Color.LTGRAY);

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, dp(10), 0, 0);
        card.setLayoutParams(cardParams);

        TextView nameText = new TextView(this);

        nameText.setText(getFileIcon(fileName) + "  " + fileName);
        nameText.setTextColor(Color.rgb(40, 40, 40));
        nameText.setTextSize(15);
        nameText.setTypeface(null, Typeface.BOLD);

        card.addView(nameText);

        TextView typeText = new TextView(this);

        typeText.setText(
                getFileExtension(fileName).toUpperCase(Locale.ROOT)
        );
        typeText.setTextColor(Color.GRAY);
        typeText.setTextSize(12);
        typeText.setPadding(0, dp(5), 0, dp(8));

        card.addView(typeText);

        LinearLayout buttonsLayout = new LinearLayout(this);
        buttonsLayout.setOrientation(LinearLayout.HORIZONTAL);

        Button openButton = new Button(this);
        openButton.setText("Open");
        openButton.setAllCaps(false);
        openButton.setTextColor(Color.WHITE);
        openButton.setBackgroundTintList(
                ColorStateList.valueOf(Color.rgb(23, 54, 93))
        );

        LinearLayout.LayoutParams openParams =
                new LinearLayout.LayoutParams(0, dp(42), 1);

        buttonsLayout.addView(openButton, openParams);

        TextView deleteButton = new TextView(this);

        deleteButton.setText("Delete");
        deleteButton.setTextColor(Color.RED);
        deleteButton.setTextSize(14);
        deleteButton.setGravity(Gravity.CENTER);
        deleteButton.setPadding(dp(15), 0, dp(15), 0);

        buttonsLayout.addView(
                deleteButton,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(42)
                )
        );

        card.addView(buttonsLayout);

        openButton.setOnClickListener(v ->
                openFile(uri, mimeType)
        );

        deleteButton.setOnClickListener(v ->
                confirmDelete(id)
        );

        container.addView(card);
    }

    // Get file icon
    private String getFileIcon(String fileName) {

        String extension = getFileExtension(fileName)
                .toLowerCase(Locale.ROOT);

        if (extension.equals("pdf")) return "📕";
        if (extension.equals("pptx")) return "📊";
        if (extension.equals("docx")) return "📘";

        if (extension.equals("jpg") ||
                extension.equals("jpeg") ||
                extension.equals("png")) {
            return "🖼️";
        }

        if (extension.equals("mp4")) return "🎥";

        return "📄";
    }

    // Get file extension
    private String getFileExtension(String fileName) {

        if (fileName == null || !fileName.contains(".")) {
            return "";
        }

        return fileName.substring(
                fileName.lastIndexOf(".") + 1
        );
    }

    // Get MIME type
    private String getMimeTypeFromName(String fileName) {

        String extension = getFileExtension(fileName)
                .toLowerCase(Locale.ROOT);

        if (extension.equals("pdf")) {
            return "application/pdf";
        }

        if (extension.equals("pptx")) {
            return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        }

        if (extension.equals("docx")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }

        if (extension.equals("jpg") ||
                extension.equals("jpeg")) {
            return "image/jpeg";
        }

        if (extension.equals("png")) {
            return "image/png";
        }

        if (extension.equals("mp4")) {
            return "video/mp4";
        }

        return "*/*";
    }

    // Open file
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
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Confirm deletion
    private void confirmDelete(String id) {

        new AlertDialog.Builder(this)
                .setTitle("Delete File")
                .setMessage("Are you sure you want to delete this file?")
                .setPositiveButton("Delete", (dialog, which) ->
                        deleteFile(id)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Delete file record
    public boolean deleteFile(String id) {

        try {
            JSONArray oldFiles = new JSONArray(
                    filePreferences.getString(
                            getSubjectKey(),
                            "[]"
                    )
            );

            JSONArray newFiles = new JSONArray();

            for (int i = 0; i < oldFiles.length(); i++) {

                JSONObject file = oldFiles.getJSONObject(i);

                if (!file.optString("id").equals(id)) {
                    newFiles.put(file);
                } else {

                    try {
                        Uri uri = Uri.parse(file.optString("uri"));

                        getContentResolver().releasePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (Exception ignored) {
                    }
                }
            }

            filePreferences.edit()
                    .putString(getSubjectKey(), newFiles.toString())
                    .apply();

            loadFiles();

            Toast.makeText(
                    this,
                    "File removed",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (JSONException e) {
            e.printStackTrace();
        }
        return false;
    }

    // Take photo
    private void takePhoto() {

        try {
            File picturesDirectory = new File(
                    getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "SubjectPhotos"
            );

            if (!picturesDirectory.exists() &&
                    !picturesDirectory.mkdirs()) {

                Toast.makeText(
                        this,
                        "Could not create photo folder",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            File photoFile = new File(
                    picturesDirectory,
                    "IMG_" + getTimestamp() + ".jpg"
            );

            if (!photoFile.createNewFile()) {
                Toast.makeText(
                        this,
                        "Could not create photo file",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            photoUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".provider",
                    photoFile
            );

            cameraLauncher.launch(photoUri);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Could not open camera",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Record video
    private void takeVideo() {

        try {
            File videoDirectory = new File(
                    getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                    "SubjectVideos"
            );

            if (!videoDirectory.exists() &&
                    !videoDirectory.mkdirs()) {

                Toast.makeText(
                        this,
                        "Could not create video folder",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            File videoFile = new File(
                    videoDirectory,
                    "VID_" + getTimestamp() + ".mp4"
            );

            if (!videoFile.createNewFile()) {
                Toast.makeText(
                        this,
                        "Could not create video file",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            photoUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".provider",
                    videoFile
            );

            Intent intent = new Intent(
                    android.provider.MediaStore.ACTION_VIDEO_CAPTURE
            );

            intent.putExtra(
                    android.provider.MediaStore.EXTRA_OUTPUT,
                    photoUri
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION |
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            );

            intent.setClipData(
                    ClipData.newUri(
                            getContentResolver(),
                            "Video",
                            photoUri
                    )
            );

            videoLauncher.launch(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Could not open video camera",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Convert dp to pixels
    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}
