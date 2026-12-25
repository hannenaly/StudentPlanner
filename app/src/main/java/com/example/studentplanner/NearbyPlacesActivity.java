package com.example.studentplanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shows the user's location and the nearby libraries or cafes on a map. */
public class NearbyPlacesActivity extends AppCompatActivity {

    private static final int LOCATION_REQUEST_CODE = 100;
    private static final int RADIUS_METERS = 5000;

    // Public OpenStreetMap search servers (the second one is a backup)
    private static final String[] SERVERS = {
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter"
    };

    private static class Place {
        String name;
        double latitude, longitude;
        float distance;
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private FusedLocationProviderClient locationClient;
    private MapView map;
    private TextView tvStatus;
    private LinearLayout placesList;

    private String amenity = "library";
    private int requestNumber = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Map servers require an app name with every request
        Configuration.getInstance().load(getApplicationContext(),
                getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        locationClient = LocationServices.getFusedLocationProviderClient(this);
        buildScreen();
        findPlaces("library");
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(Color.parseColor("#F7F8FC"));
        root.setPadding(dp(16), dp(12), dp(16), 0);

        root.addView(text("Nearby Study Places", 22, "#17365D", true));

        LinearLayout buttons = new LinearLayout(this);
        buttons.addView(button("📚 Libraries", "library"), weighted());
        buttons.addView(button("☕ Cafes", "cafe"), weighted());
        root.addView(buttons);

        map = new MapView(this);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(15.0);
        root.addView(map, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.2f));

        root.addView(text("© OpenStreetMap contributors", 10, "#667085", false));

        tvStatus = text("", 14, "#667085", false);
        tvStatus.setPadding(0, dp(6), 0, dp(6));
        root.addView(tvStatus);

        placesList = new LinearLayout(this);
        placesList.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(placesList);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private void findPlaces(String type) {
        amenity = type;
        int request = ++requestNumber;

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, LOCATION_REQUEST_CODE);
            return;
        }

        placesList.removeAllViews();
        tvStatus.setText("Getting your location...");

        locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (request != requestNumber) return;

                    if (location == null) {
                        tvStatus.setText("Location unavailable. Turn on GPS and try again.");
                        return;
                    }
                    showMyLocation(location);
                    search(location, type, request);
                })
                .addOnFailureListener(this, e ->
                        tvStatus.setText("Unable to get your location."));
    }

    private void showMyLocation(Location location) {
        GeoPoint me = new GeoPoint(location.getLatitude(), location.getLongitude());

        map.getOverlays().clear();
        map.getController().setCenter(me);
        addMarker(me, "You are here");
        map.invalidate();
    }

    // Network work runs in the background, the screen is updated on the UI thread.
    private void search(Location me, String type, int request) {
        tvStatus.setText("Searching nearby...");

        executor.execute(() -> {
            List<Place> places = null;

            for (String server : SERVERS) {
                try {
                    places = download(server, me, type);
                    break;
                } catch (Exception e) {
                    android.util.Log.e("NearbyPlaces", "Search failed: " + server, e);
                }
            }

            List<Place> result = places;

            runOnUiThread(() -> {
                if (isDestroyed() || request != requestNumber) return;

                if (result == null) {
                    tvStatus.setText("Search failed. Check the internet and try again.");
                } else {
                    showPlaces(result);
                }
            });
        });
    }

    private List<Place> download(String server, Location me, String type) throws Exception {
        String query = String.format(Locale.US,
                "[out:json][timeout:20];nwr(around:%d,%f,%f)[amenity=%s];out center 60;",
                RADIUS_METERS, me.getLatitude(), me.getLongitude(), type);

        HttpURLConnection connection = (HttpURLConnection) new URL(server).openConnection();

        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(25000);
            connection.setDoOutput(true);
            connection.setRequestProperty("User-Agent",
                    "StudentPlanner/1.0 (" + getPackageName() + ")");

            try (OutputStream output = connection.getOutputStream()) {
                output.write(("data=" + URLEncoder.encode(query, "UTF-8"))
                        .getBytes(StandardCharsets.UTF_8));
            }

            if (connection.getResponseCode() != 200) {
                throw new Exception("HTTP " + connection.getResponseCode());
            }

            StringBuilder body = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            return parse(body.toString(), me);

        } finally {
            connection.disconnect();
        }
    }

    private List<Place> parse(String json, Location me) throws Exception {
        JSONArray elements = new JSONObject(json).getJSONArray("elements");
        List<Place> places = new ArrayList<>();

        for (int i = 0; i < elements.length(); i++) {
            JSONObject element = elements.getJSONObject(i);
            JSONObject tags = element.optJSONObject("tags");

            // Buildings have their coordinates inside "center"
            JSONObject point = element.has("center")
                    ? element.getJSONObject("center") : element;

            if (tags == null || !tags.has("name") || !point.has("lat")) continue;

            Place place = new Place();
            place.name = tags.getString("name");
            place.latitude = point.getDouble("lat");
            place.longitude = point.getDouble("lon");

            float[] distance = new float[1];
            Location.distanceBetween(me.getLatitude(), me.getLongitude(),
                    place.latitude, place.longitude, distance);
            place.distance = distance[0];

            places.add(place);
        }

        Collections.sort(places, (a, b) -> Float.compare(a.distance, b.distance));
        return places;
    }

    private void showPlaces(List<Place> places) {
        String kind = amenity.equals("library") ? "libraries" : "cafes";

        if (places.isEmpty()) {
            tvStatus.setText("No " + kind + " found within "
                    + RADIUS_METERS / 1000 + " km.");
            return;
        }

        tvStatus.setText(places.size() + " " + kind
                + " found. Tap to show, hold for directions.");

        for (Place place : places) {
            GeoPoint point = new GeoPoint(place.latitude, place.longitude);
            Marker marker = addMarker(point, place.name);

            String distance = place.distance < 1000
                    ? Math.round(place.distance) + " m"
                    : String.format(Locale.US, "%.1f km", place.distance / 1000);

            TextView row = text(place.name + "\n📍 " + distance, 15, "#17365D", false);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));

            GradientDrawable background = new GradientDrawable();
            background.setColor(Color.parseColor("#EAF0FC"));
            background.setCornerRadius(dp(14));
            row.setBackground(background);

            row.setOnClickListener(v -> {
                map.getController().animateTo(point);
                marker.showInfoWindow();
            });
            row.setOnLongClickListener(v -> {
                openDirections(place);
                return true;
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(8);
            placesList.addView(row, params);
        }

        map.invalidate();
    }

    private Marker addMarker(GeoPoint point, String title) {
        Marker marker = new Marker(map);
        marker.setPosition(point);
        marker.setTitle(title);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        map.getOverlays().add(marker);
        return marker;
    }

    private void openDirections(Place place) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(
                "https://www.google.com/maps/dir/?api=1&destination="
                        + place.latitude + "," + place.longitude));
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No application can show directions",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private Button button(String label, String type) {
        MaterialButton view = new MaterialButton(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextColor(Color.WHITE);
        view.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#17365D")));
        view.setOnClickListener(v -> findPlaces(type));
        return view;
    }

    private TextView text(String value, int size, String color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.parseColor(color));
        view.setGravity(Gravity.START);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams weighted() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.setMargins(dp(4), dp(4), dp(4), dp(4));
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != LOCATION_REQUEST_CODE) return;

        for (int result : grantResults) {
            if (result == PackageManager.PERMISSION_GRANTED) {
                findPlaces(amenity);
                return;
            }
        }
        tvStatus.setText("Location permission is required.");
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    protected void onPause() {
        map.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
