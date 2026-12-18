
package com.example.studentplanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class NearbyPlacesActivity extends AppCompatActivity {

    private static final int LOCATION_REQUEST_CODE = 100;

    private FusedLocationProviderClient locationClient;

    private String selectedPlace = "";

    private Button btnLibraries, btnCafes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_places);

        btnLibraries = findViewById(R.id.btnLibraries);
        btnCafes = findViewById(R.id.btnCafes);

        locationClient = LocationServices
                .getFusedLocationProviderClient(this);

        btnLibraries.setOnClickListener(v -> {
            selectedPlace = "libraries";
            getCurrentLocation();
        });

        btnCafes.setOnClickListener(v -> {
            selectedPlace = "cafes";
            getCurrentLocation();
        });
    }

    private void getCurrentLocation() {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_REQUEST_CODE
            );

            return;
        }

        Toast.makeText(this,
                "Getting your location...",
                Toast.LENGTH_SHORT).show();

        locationClient.getLastLocation()
                .addOnSuccessListener(location -> {

                    if (location != null) {
                        openGoogleMaps(location);
                    } else {
                        Toast.makeText(this,
                                "Location unavailable. Please turn on GPS.",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Unable to get your location",
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void openGoogleMaps(Location location) {

        String latitude = String.valueOf(location.getLatitude());
        String longitude = String.valueOf(location.getLongitude());

        String url = "https://www.google.com/maps/search/?api=1"
                + "&query=" + Uri.encode(selectedPlace)
                + "&center=" + latitude + "," + longitude;

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(url)
        );

        intent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(intent);
        } catch (Exception e) {
            intent.setPackage(null);
            startActivity(intent);
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == LOCATION_REQUEST_CODE) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                getCurrentLocation();

            } else {
                Toast.makeText(this,
                        "Location permission is required",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
