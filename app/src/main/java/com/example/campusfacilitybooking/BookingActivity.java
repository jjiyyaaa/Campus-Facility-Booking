package com.example.campusfacilitybooking;

import android.os.Bundle;
import android.content.Intent;
import android.util.Log;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

public class BookingActivity extends AppCompatActivity {

    EditText etBorrowerName, etPurpose;
    Spinner spFacility;
    RadioGroup rgTimeSession;
    CheckBox cbTerms;
    SeekBar sbDuration;
    TextView tvDurationValue;
    Button btnSubmitBooking, btnViewHistory;

    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        db = FirebaseFirestore.getInstance();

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

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spFacility.setAdapter(adapter);

        sbDuration.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar, int progress, boolean fromUser) {
                        int duration = Math.max(1, progress);
                        tvDurationValue.setText(
                                "Duration: " + duration + " hour(s)"
                        );
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {}
                }
        );

        btnSubmitBooking.setOnClickListener(v -> submitBooking());

        btnViewHistory.setOnClickListener(v -> {
            Intent intent = new Intent(
                    BookingActivity.this,
                    HistoryActivity.class
            );
            startActivity(intent);
        });
    }

    private void submitBooking() {

        String name = etBorrowerName.getText().toString().trim();
        String purpose = etPurpose.getText().toString().trim();

        if (name.isEmpty() || purpose.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (spFacility.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Select a facility",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        int selected = rgTimeSession.getCheckedRadioButtonId();

        if (selected == -1) {
            Toast.makeText(this, "Select a time session",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "Please agree to the rules",
                    Toast.LENGTH_SHORT).show();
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

        Map<String, Object> booking = new HashMap<>();
        booking.put("borrowerName", name);
        booking.put("purpose", purpose);
        booking.put("facility", spFacility.getSelectedItem().toString());
        booking.put("timeSession", session);
        booking.put("durationHours",
                Math.max(1, sbDuration.getProgress()));
        booking.put("termsAccepted", true);
        booking.put("status", "Pending");
        booking.put("createdAt", FieldValue.serverTimestamp());

        btnSubmitBooking.setEnabled(false);

        db.collection("bookings")
                .add(booking)
                .addOnSuccessListener(document -> {
                    Toast.makeText(this,
                            "Booking submitted successfully!",
                            Toast.LENGTH_LONG).show();

                    btnSubmitBooking.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    Log.e("FIRESTORE", "Submit failed", e);

                    Toast.makeText(this,
                            "Failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();

                    btnSubmitBooking.setEnabled(true);
                });
    }
}