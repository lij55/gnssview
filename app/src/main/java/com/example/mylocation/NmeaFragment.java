package com.example.mylocation; // 确保这是您的包名

import android.content.Context;
import android.os.Bundle;
import android.text.Editable; // 导入 Editable
import android.text.Layout; // 导入 Layout
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class NmeaFragment extends Fragment {

    private static final String TAG = "NmeaFragment";
    private static final int MAX_LINES = 200;

    private TextView nmeaTextView;
    private Button toggleButton;
    private ScrollView scrollView;

    private boolean isReceivingData = false;
    private LocationUpdateController controller;

    // 我们不再需要 StringBuilder 了
    // private StringBuilder nmeaDataBuilder = new StringBuilder();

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
        View view = inflater.inflate(R.layout.fragment_nmea, container, false);
        nmeaTextView = view.findViewById(R.id.nmea_text_view);
        toggleButton = view.findViewById(R.id.button_toggle);
        scrollView = view.findViewById(R.id.scroll_view_nmea);

        toggleButton.setOnClickListener(v -> {
            if (isReceivingData) {
                stopDataCapture();
            } else {
                startDataCapture();
            }
        });

        updateButtonState();
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 如果有已缓存的数据（例如屏幕旋转），可以保留，但我们现在逻辑是清空
    }


    /**
     * [核心优化] 由 MainActivity 调用，用于向此 Fragment 推送新的 NMEA 消息。
     * @param message 原始 NMEA 字符串。
     */
    public void appendNmeaData(String message) {
        if (!isReceivingData || !isAdded() || getActivity() == null) {
            return;
        }

        // 我们将所有UI操作都放在一个 runOnUiThread 块中，以确保线程安全
        getActivity().runOnUiThread(() -> {
            // 1. 直接向TextView追加新消息，非常高效
            nmeaTextView.append(message + "\n");

            // 2. 检查并移除超出限制的旧行
            Layout layout = nmeaTextView.getLayout();
            if (layout != null) {
                int lineCount = layout.getLineCount();
                if (lineCount > MAX_LINES) {
                    // 计算要删除的字符数（即第一行的内容）
                    int lineEnd = layout.getLineEnd(0);
                    Editable text = (Editable) nmeaTextView.getText();
                    text.delete(0, lineEnd);
                }
            }

            // 3. 滚动到底部
            scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
        });
    }


    private void startDataCapture() {
        Log.d(TAG, "Starting data capture...");
        isReceivingData = true;
        updateButtonState();
        // 清空旧数据
        nmeaTextView.setText("Starting to receive NMEA data...\n");
        if (controller != null) {
            controller.startNmeaUpdates();
        }
    }

    public void stopDataCapture() {
        Log.d(TAG, "Stopping data capture...");
        isReceivingData = false;
        updateButtonState();
        if (controller != null) {
            controller.stopNmeaUpdates();
        }
    }
    public void clearContent() {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (nmeaTextView != null) {
                    nmeaTextView.setText("Press 'Start' to receive NMEA data.");
                }
            });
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
}
