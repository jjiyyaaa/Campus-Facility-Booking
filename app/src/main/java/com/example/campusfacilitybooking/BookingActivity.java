package com.example.campusfacilitybooking;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class BookingActivity extends AppCompatActivity {

    EditText etBorrowerName, etPurpose;
    Spinner spFacility;
    RadioGroup rgTimeSession;
    CheckBox cbTerms;
    SeekBar sbDuration;
    TextView tvDurationValue;
    Button btnSubmitBooking, btnViewHistory;

    FirestoreHelper firestoreHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        firestoreHelper = new FirestoreHelper();

        etBorrowerName = findViewById(R.id.etBorrowerName);
        etPurpose = findViewById(R.id.etPurpose);
        spFacility = findViewById(R.id.spFacility);
        rgTimeSession = findViewById(R.id.rgTimeSession);
        cbTerms = findViewById(R.id.cbTerms);
        sbDuration = findViewById(R.id.sbDuration);
        tvDurationValue = findViewById(R.id.tvDurationValue);
        btnSubmitBooking = findViewById(R.id.btnSubmitBooking);
        btnViewHistory = findViewById(R.id.btnViewHistory);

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

        sbDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int duration = Math.max(1, progress);
                tvDurationValue.setText("Duration: " + duration + " hour(s)");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnSubmitBooking.setOnClickListener(v -> submitBooking());

        btnViewHistory.setOnClickListener(v -> {
            Intent intent = new Intent(BookingActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
    }

    private void submitBooking() {
        String name = etBorrowerName.getText().toString().trim();
        String purpose = etPurpose.getText().toString().trim();

        if (name.isEmpty() || purpose.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spFacility.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Select a facility", Toast.LENGTH_SHORT).show();
            return;
        }

        int selected = rgTimeSession.getCheckedRadioButtonId();
        if (selected == -1) {
            Toast.makeText(this, "Select a time session", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "Please agree to the rules", Toast.LENGTH_SHORT).show();
            return;
        }

        String session;
        if (selected == R.id.rbMorning) {
            session = "Morning";
        } else if (selected == R.id.rbAfternoon) {
            session = "Afternoon";
        } else {
            session = "Evening";
        }

        String facility = spFacility.getSelectedItem().toString();
        int duration = Math.max(1, sbDuration.getProgress());

        BookingItem newBooking = new BookingItem(
                null,
                name,
                purpose,
                facility,
                session,
                duration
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
        etBorrowerName.setText("");
        etPurpose.setText("");
        spFacility.setSelection(0);
        rgTimeSession.clearCheck();
        cbTerms.setChecked(false);
        sbDuration.setProgress(1);
    }
}