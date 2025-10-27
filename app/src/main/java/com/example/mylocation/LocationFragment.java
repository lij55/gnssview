package com.example.mylocation;

import android.content.Context;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Locale;

public class LocationFragment extends Fragment {

    private static final String TAG = "LocationFragment";

    private TextView gpsLocationTextView;
    private TextView fusedLocationTextView;
    private Button toggleButton;

    private boolean isReceivingData = false;
    private LocationUpdateController controller;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        Log.d(TAG, "onAttach");
        if (context instanceof LocationUpdateController) {
            controller = (LocationUpdateController) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement LocationUpdateController");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView");
        View view = inflater.inflate(R.layout.fragment_location, container, false);
        gpsLocationTextView = view.findViewById(R.id.gps_location_text_view);
        fusedLocationTextView = view.findViewById(R.id.fused_location_text_view);
        toggleButton = view.findViewById(R.id.button_toggle);

        toggleButton.setOnClickListener(v -> {
            if (isReceivingData) {
                stopDataCapture();
            } else {
                startDataCapture();
            }
        });

        // 恢复UI状态
        updateButtonState();
        if(!isReceivingData){
            gpsLocationTextView.setText("Press 'Start' to receive GPS location updates.");
            fusedLocationTextView.setText("Press 'Start' to receive Fused location updates.");
        }
        return view;
    }

    private void startDataCapture() {
        Log.d(TAG, "Starting data capture...");
        isReceivingData = true;
        updateButtonState();
        if (controller != null) {
            gpsLocationTextView.setText("Waiting for GPS location updates...");
            fusedLocationTextView.setText("Waiting for Fused location updates...");
            controller.getLastKnownLocation();
            controller.startLocationUpdatesListener();
        }
    }

    public void stopDataCapture() {
        Log.d(TAG, "Stopping data capture...");
        isReceivingData = false;
        updateButtonState();
        if (controller != null) {
            controller.stopLocationUpdatesListener();
        }
    }

    public void updateLocationData(String info, String provider) {
        if (!isReceivingData || !isAdded()) {
            return;
        }

        if (getActivity() != null) {
            if ("gps".equals(provider)) {
                getActivity().runOnUiThread(() -> gpsLocationTextView.setText(info));
            } else if ("fused".equals(provider)) {
                getActivity().runOnUiThread(() -> fusedLocationTextView.setText(info));
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        if (isReceivingData) {
            stopDataCapture();
        }
    }

    private void updateButtonState() {
        if (toggleButton != null) {
            toggleButton.setText(isReceivingData ? "Stop" : "Start");
            toggleButton.setActivated(isReceivingData);
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        Log.d(TAG, "onDetach");
        controller = null;
    }

    public void clearContent() {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (gpsLocationTextView != null) {
                    gpsLocationTextView.setText("Press 'Start' to receive location updates.");
                }
                if (fusedLocationTextView != null) {
                    fusedLocationTextView.setText("Press 'Start' to receive location updates.");
                }
            });
        }
    }

    private String formatLocation(Location location) {
        if (location == null) {
            return "No location available.";
        }
        return String.format(Locale.US,
                "Latitude: %.6f\n" +
                        "Longitude: %.6f\n" +
                        "Altitude: %.2f m\n" +
                        "Accuracy: %.2f m\n" +
                        "Speed: %.2f m/s\n" +
                        "Bearing: %.2f degrees\n" +
                        "Provider: %s\n" +
                        "Time: %s",
                location.getLatitude(),
                location.getLongitude(),
                location.getAltitude(),
                location.getAccuracy(),
                location.getSpeed(),
                location.getBearing(),
                location.getProvider(),
                new java.util.Date(location.getTime()).toString()
        );
    }
}
