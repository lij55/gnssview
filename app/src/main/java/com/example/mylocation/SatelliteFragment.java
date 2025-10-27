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

public class SatelliteFragment extends Fragment {

    private static final String TAG = "SatelliteFragment";

    private TextView satelliteTextView;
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
        View view = inflater.inflate(R.layout.fragment_satellite, container, false);
        satelliteTextView = view.findViewById(R.id.satellite_text_view);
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
            satelliteTextView.setText("Press 'Start' to receive satellite data.");
        }
        return view;
    }

    private void startDataCapture() {
        Log.d(TAG, "Starting data capture...");
        isReceivingData = true;
        updateButtonState();
        satelliteTextView.setText("Waiting for satellite data...");
        if (controller != null) {
            controller.startStatusUpdates();
        }
    }

    public void stopDataCapture() {
        Log.d(TAG, "Stopping data capture...");
        isReceivingData = false;
        updateButtonState();
        if (controller != null) {
            controller.stopStatusUpdates();
        }
    }

    public void updateSatelliteData(String info) {
        if (!isReceivingData || !isAdded()) {
            return;
        }

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> satelliteTextView.setText(info));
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
                if (satelliteTextView != null) {
                    satelliteTextView.setText("Press 'Start' to receive satellite data.");
                }
            });
        }
    }
}