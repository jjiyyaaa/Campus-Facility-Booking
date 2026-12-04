package com.example.campusfacilitybooking;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookingActivity extends AppCompatActivity {

    private static final int OPEN_MINUTES = 7 * 60;       // 07:00
    private static final int CLOSE_MINUTES = 21 * 60;     // 21:00
    private static final int STEP_MINUTES = 15;
    private static final int MAX_DURATION_MINUTES = 840;  // 14 hours

    private EditText etBorrowerName, etPurpose;
    private Spinner spFacility, spStartTime;
    private RadioGroup rgTimeSession;
    private SeekBar sbDuration;
    private TextView tvDurationValue, tvEndTimeInfo;
    private Button btnSubmitBooking, btnViewHistory;

    private FirestoreHelper firestoreHelper;
    private List<String> startTimeSlots;
    private String selectedSession = "Morning";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        firestoreHelper = new FirestoreHelper();

        etBorrowerName = findViewById(R.id.etBorrowerName);
        etPurpose = findViewById(R.id.etPurpose);
        spFacility = findViewById(R.id.spFacility);
        rgTimeSession = findViewById(R.id.rgTimeSession);
        spStartTime = findViewById(R.id.spStartTime);
        sbDuration = findViewById(R.id.sbDuration);
        tvDurationValue = findViewById(R.id.tvDurationValue);
        tvEndTimeInfo = findViewById(R.id.tvEndTimeInfo);
        btnSubmitBooking = findViewById(R.id.btnSubmitBooking);
        btnViewHistory = findViewById(R.id.btnViewHistory);

        setupBorrowerName();
        setupFacilitySpinner();
        setupDurationSeekBar();
        setupSessionRadioGroup();
        updateTimeCalculation();

        btnSubmitBooking.setOnClickListener(v -> submitBooking());

        btnViewHistory.setOnClickListener(v -> {
            Intent intent = new Intent(BookingActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
    }

    private void setupBorrowerName() {
        String fullName = getIntent().getStringExtra(MainActivity.KEY_FULL_NAME);
        if (fullName == null || fullName.trim().isEmpty()) {
            SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
            fullName = prefs.getString(MainActivity.KEY_FULL_NAME, "");
        }
        etBorrowerName.setText(fullName);
        etBorrowerName.setEnabled(false);
        etBorrowerName.setFocusable(false);
        etBorrowerName.setFocusableInTouchMode(false);
    }

    private void setupFacilitySpinner() {
        String[] facilities = {
                "Select Facility",
                "Classroom",
                "Laboratory",
                "Meeting Room",
                "Auditorium"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                facilities
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFacility.setAdapter(adapter);
    }

    private void setupSessionRadioGroup() {
        rgTimeSession.check(R.id.rbMorning);
        loadStartTimesForRange(7 * 60, 11 * 60 + 45);

        rgTimeSession.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbMorning) {
                selectedSession = "Morning";
                loadStartTimesForRange(7 * 60, 11 * 60 + 45);
                sbDuration.setProgress(3); // 60 mins
            } else if (checkedId == R.id.rbAfternoon) {
                selectedSession = "Afternoon";
                loadStartTimesForRange(12 * 60, 16 * 60 + 45);
                sbDuration.setProgress(3); // 60 mins
            } else if (checkedId == R.id.rbEvening) {
                selectedSession = "Evening";
                loadStartTimesForRange(17 * 60, 20 * 60 + 45);
                sbDuration.setProgress(3); // 60 mins
            } else if (checkedId == R.id.rbHalfDay) {
                selectedSession = "Half Day";
                loadStartTimesForRange(7 * 60, 14 * 60);
                sbDuration.setProgress((420 / STEP_MINUTES) - 1); // 420 mins (7 hours)
            } else if (checkedId == R.id.rbFullDay) {
                selectedSession = "Full Day";
                loadStartTimesForRange(7 * 60, 7 * 60);
                sbDuration.setProgress((840 / STEP_MINUTES) - 1); // 840 mins (14 hours)
            }
            updateTimeCalculation();
        });
    }

    private void loadStartTimesForRange(int fromMinutes, int toMinutes) {
        startTimeSlots = new ArrayList<>();
        for (int mins = fromMinutes; mins <= toMinutes; mins += STEP_MINUTES) {
            startTimeSlots.add(formatMinutesToTime(mins));
        }

        ArrayAdapter<String> timeAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                startTimeSlots
        );
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spStartTime.setAdapter(timeAdapter);

        spStartTime.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateTimeCalculation();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupDurationSeekBar() {
        int maxSteps = (MAX_DURATION_MINUTES / STEP_MINUTES) - 1; // 55 steps -> 15..840 mins
        sbDuration.setMax(maxSteps);
        sbDuration.setProgress(3); // default 60 mins

        sbDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateTimeCalculation();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private int getSelectedDurationMinutes() {
        int rawMinutes = (sbDuration.getProgress() + 1) * STEP_MINUTES;
        return Math.min(MAX_DURATION_MINUTES, Math.max(STEP_MINUTES, rawMinutes));
    }

    private int getSelectedStartMinutes() {
        if (startTimeSlots == null || startTimeSlots.isEmpty()) return OPEN_MINUTES;
        String selected = (String) spStartTime.getSelectedItem();
        if (selected == null) return OPEN_MINUTES;
        String[] parts = selected.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private void updateTimeCalculation() {
        int startMins = getSelectedStartMinutes();
        int requestedDuration = getSelectedDurationMinutes();
        int maxAllowedUntilClose = CLOSE_MINUTES - startMins;

        int actualDuration = requestedDuration;
        boolean exceededClosingTime = false;

        if (maxAllowedUntilClose <= 0) {
            actualDuration = STEP_MINUTES;
            exceededClosingTime = true;
            Toast.makeText(this, "Booking is only allowed until 21:00.", Toast.LENGTH_SHORT).show();
        } else if (requestedDuration > maxAllowedUntilClose) {
            actualDuration = maxAllowedUntilClose;
            exceededClosingTime = true;
            Toast.makeText(this, "Booking is only allowed until 21:00.", Toast.LENGTH_SHORT).show();
        }

        int endMins = Math.min(CLOSE_MINUTES, startMins + actualDuration);
        String endTime = formatMinutesToTime(endMins);

        tvDurationValue.setText("Duration: " + actualDuration + " minute(s)");
        if (tvEndTimeInfo != null) {
            if (exceededClosingTime) {
                tvEndTimeInfo.setText("End Time: " + endTime + " (Booking is only allowed until 21:00)");
            } else {
                tvEndTimeInfo.setText("End Time: " + endTime + " (Open until 21:00)");
            }
        }
    }

    private void submitBooking() {
        String borrowerName = etBorrowerName.getText().toString().trim();
        String purpose = etPurpose.getText().toString().trim();

        if (borrowerName.isEmpty()) {
            Toast.makeText(this, "Borrower name is missing. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (purpose.isEmpty()) {
            Toast.makeText(this, "Please fill in the purpose", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spFacility.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Select a facility", Toast.LENGTH_SHORT).show();
            return;
        }

        if (rgTimeSession.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Select a time session", Toast.LENGTH_SHORT).show();
            return;
        }

        int startMins = getSelectedStartMinutes();
        int requestedDuration = getSelectedDurationMinutes();

        if (startMins + requestedDuration > CLOSE_MINUTES) {
            updateTimeCalculation();
            Toast.makeText(this, "Booking is only allowed until 21:00.", Toast.LENGTH_LONG).show();
            return;
        }

        String startTime = formatMinutesToTime(startMins);
        String endTime = formatMinutesToTime(startMins + requestedDuration);
        String facility = spFacility.getSelectedItem().toString();

        BookingItem newBooking = new BookingItem(
                null,
                borrowerName,
                purpose,
                facility,
                selectedSession,
                startTime,
                endTime,
                requestedDuration
        );

        btnSubmitBooking.setEnabled(false);
        btnSubmitBooking.setText("Submitting...");

        firestoreHelper.saveBooking(newBooking, new FirestoreHelper.SaveCallback() {
            @Override
            public void onSuccess(String documentId) {
                Toast.makeText(BookingActivity.this,
                        "Booking submitted successfully!",
                        Toast.LENGTH_LONG).show();
                resetForm();
                btnSubmitBooking.setEnabled(true);
                btnSubmitBooking.setText("Submit Booking");

                Intent intent = new Intent(BookingActivity.this, HistoryActivity.class);
                startActivity(intent);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e("FIRESTORE", "Submit failed", e);
                Toast.makeText(BookingActivity.this,
                        "Failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
                btnSubmitBooking.setEnabled(true);
                btnSubmitBooking.setText("Submit Booking");
            }
        });
    }

    private void resetForm() {
        etPurpose.setText("");
        spFacility.setSelection(0);
        rgTimeSession.check(R.id.rbMorning);
        sbDuration.setProgress(3);
        updateTimeCalculation();
    }

    private String formatMinutesToTime(int totalMinutes) {
        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", hours, minutes);
    }
}