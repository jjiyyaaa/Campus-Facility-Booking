package com.example.campusfacilitybooking;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

public class HistoryActivity extends AppCompatActivity {

    TextView tvHistorySummary;
    Button btnBackToBooking;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = FirebaseFirestore.getInstance();

        tvHistorySummary = findViewById(R.id.tvHistorySummary);
        btnBackToBooking = findViewById(R.id.btnBackToBooking);

        loadBookingHistory();

        btnBackToBooking.setOnClickListener(v -> finish());
    }

    private void loadBookingHistory() {

        db.collection("bookings")
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (querySnapshot.isEmpty()) {
                        tvHistorySummary.setText("No booking history yet.");
                        return;
                    }

                    StringBuilder history = new StringBuilder();

                    for (var document : querySnapshot) {

                        history.append("Borrower: ")
                                .append(document.getString("borrowerName"))
                                .append("\n");

                        history.append("Purpose: ")
                                .append(document.getString("purpose"))
                                .append("\n");

                        history.append("Facility: ")
                                .append(document.getString("facility"))
                                .append("\n");

                        history.append("Session: ")
                                .append(document.getString("timeSession"))
                                .append("\n");

                        history.append("Duration: ")
                                .append(document.getLong("durationHours"))
                                .append(" hour(s)\n");

                        history.append("Status: ")
                                .append(document.getString("status"))
                                .append("\n\n----------------------\n\n");
                    }

                    tvHistorySummary.setText(history.toString());
                })
                .addOnFailureListener(e ->
                        tvHistorySummary.setText(
                                "Failed to load history: " + e.getMessage()
                        )
                );
    }
}