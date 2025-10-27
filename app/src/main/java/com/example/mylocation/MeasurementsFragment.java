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

public class MeasurementsFragment extends Fragment {

    private static final String TAG = "MeasurementsFragment";

    private TextView measurementsTextView;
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
        View view = inflater.inflate(R.layout.fragment_measurements, container, false);
        measurementsTextView = view.findViewById(R.id.measurements_text_view);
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
            measurementsTextView.setText("Press 'Start' to receive GNSS measurements.");
        }
        return view;
    }

    private void startDataCapture() {
        Log.d(TAG, "Starting data capture...");
        isReceivingData = true;
        updateButtonState();
        measurementsTextView.setText("Waiting for GNSS measurements...");
        if (controller != null) {
            controller.startMeasurementsUpdates();
        }
    }

    public void stopDataCapture() {
        Log.d(TAG, "Stopping data capture...");
        isReceivingData = false;
        updateButtonState();
        if (controller != null) {
            controller.stopMeasurementsUpdates();
        }
    }

    public void updateMeasurementsData(String info) {
        if (!isReceivingData || !isAdded()) {
            return;
        }

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> measurementsTextView.setText(info));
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
    public void clearContent() {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (measurementsTextView != null) {
                    measurementsTextView.setText("Press 'Start' to receive GNSS measurements.");
                }
            });
        }
    }
    @Override
    public void onDetach() {
        super.onDetach();
        Log.d(TAG, "onDetach");
        controller = null;
    }
}