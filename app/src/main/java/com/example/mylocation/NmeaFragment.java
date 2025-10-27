package com.example.mylocation; // 确保这是您的包名

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.Layout;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class NmeaFragment extends Fragment {

    private static final String TAG = "NmeaFragment";
    private static final int MAX_LINES = 200;

    private TextView nmeaTextView;
    private Button toggleButton;
    private ScrollView scrollView;
    private EditText filterEditText;
    private Spinner presetFilterSpinner;

    private boolean isReceivingData = false;
    private boolean isDisplayingInitialMessage = false;
    private LocationUpdateController controller;

    private final List<String> allNmeaMessages = new ArrayList<>();
    private String currentFilter = "*";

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
        View view = inflater.inflate(R.layout.fragment_nmea, container, false);
        nmeaTextView = view.findViewById(R.id.nmea_text_view);
        toggleButton = view.findViewById(R.id.button_toggle);
        scrollView = view.findViewById(R.id.scroll_view_nmea);
        filterEditText = view.findViewById(R.id.filter_edit_text);
        presetFilterSpinner = view.findViewById(R.id.preset_filter_spinner);

        nmeaTextView.setTextIsSelectable(true);

        toggleButton.setOnClickListener(v -> {
            if (isReceivingData) {
                stopDataCapture();
            } else {
                startDataCapture();
            }
        });

        filterEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String newFilter = s.toString();
                if (newFilter.isEmpty()) {
                    currentFilter = "*";
                } else {
                    currentFilter = newFilter;
                }
                applyFilter();
            }
        });

        setupPresetSpinner();
        updateButtonState();
        return view;
    }

    private void setupPresetSpinner() {
        if (getContext() == null) return;
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(),
                R.array.preset_filters,
                android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        presetFilterSpinner.setAdapter(adapter);

        presetFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedFilter = parent.getItemAtPosition(position).toString();
                filterEditText.setText(selectedFilter);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
    }

    public void appendNmeaData(String message) {
        if (!isReceivingData || !isAdded() || getActivity() == null) {
            return;
        }

        allNmeaMessages.add(message);
        if (allNmeaMessages.size() > MAX_LINES) {
            allNmeaMessages.remove(0);
        }

        if (matchesFilter(message)) {
            getActivity().runOnUiThread(() -> {
                if (isDisplayingInitialMessage) {
                    nmeaTextView.setText("");
                    isDisplayingInitialMessage = false;
                }
                nmeaTextView.append(message + "\n");
                Layout layout = nmeaTextView.getLayout();
                if (layout != null) {
                    int lineCount = layout.getLineCount();
                    if (lineCount > MAX_LINES) {
                        int lineEnd = layout.getLineEnd(0);
                        Editable text = (Editable) nmeaTextView.getText();
                        text.delete(0, lineEnd);
                    }
                }
                if (!filterEditText.hasFocus()) {
                    scrollView.post(() -> scrollView.smoothScrollTo(0, nmeaTextView.getBottom()));
                }
            });
        }
    }

    private void applyFilter() {
        nmeaTextView.setText("");
        isDisplayingInitialMessage = false;
        StringBuilder filteredNmeaData = new StringBuilder();
        for (String message : allNmeaMessages) {
            if (matchesFilter(message)) {
                filteredNmeaData.append(message).append("\n");
            }
        }
        nmeaTextView.setText(filteredNmeaData.toString());
        if (!filterEditText.hasFocus()) {
            scrollView.post(() -> scrollView.smoothScrollTo(0, nmeaTextView.getBottom()));
        }
    }

    private boolean matchesFilter(String message) {
        if (currentFilter == null || currentFilter.isEmpty() || currentFilter.equals("*")) {
            return true;
        }
        String[] parts = message.split(",");
        if (parts.length > 0) {
            String messageType = parts[0].substring(1);
            
            String filterToUse = currentFilter;
            if (!currentFilter.contains("*")) {
                filterToUse = "*" + currentFilter + "*";
            }

            String regex = filterToUse.replace("*", ".*");
            return Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(messageType).matches();
        }
        return false;
    }

    private void startDataCapture() {
        Log.d(TAG, "Starting data capture...");
        isReceivingData = true;
        updateButtonState();
        allNmeaMessages.clear();
        nmeaTextView.setText(getString(R.string.waiting_for_nmea_messages));
        isDisplayingInitialMessage = true;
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
