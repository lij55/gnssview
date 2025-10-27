package com.example.mylocation;

import android.content.Context;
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
            throw new RuntimeException(context + " must implement LocationUpdateController");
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

        gpsLocationTextView.setTextIsSelectable(true);
        fusedLocationTextView.setTextIsSelectable(true);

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
            gpsLocationTextView.setText(R.string.press_start_to_receive_gps_location_updates);
            fusedLocationTextView.setText(R.string.press_start_to_receive_fused_location_updates);
        }
        return view;
    }

    private void startDataCapture() {
        Log.d(TAG, "Starting data capture...");
        isReceivingData = true;
        updateButtonState();
        if (controller != null) {
            gpsLocationTextView.setText(R.string.waiting_for_gps_location_updates);
            fusedLocationTextView.setText(R.string.waiting_for_fused_location_updates);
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

    private void updateButtonState() {
        if (toggleButton != null) {
            toggleButton.setText(isReceivingData ? R.string.stop : R.string.start);
            toggleButton.setActivated(isReceivingData);
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        Log.d(TAG, "onDetach");
        controller = null;
    }
}
