package com.example.campusfacilitybooking;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    TextView tvHistorySummary;
    Button btnBackToBooking;
    FirestoreHelper firestoreHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        firestoreHelper = new FirestoreHelper();

        tvHistorySummary = findViewById(R.id.tvHistorySummary);
        btnBackToBooking = findViewById(R.id.btnBackToBooking);

        loadBookingHistory();

        btnBackToBooking.setOnClickListener(v -> finish());
    }

    private void loadBookingHistory() {
        tvHistorySummary.setText("Loading bookings...");
        firestoreHelper.getBookings(new FirestoreHelper.LoadCallback() {
            @Override
            public void onSuccess(List<BookingItem> bookings) {
                if (bookings == null || bookings.isEmpty()) {
                    tvHistorySummary.setText("No booking history yet.");
                    return;
                }

                StringBuilder history = new StringBuilder();
                for (BookingItem item : bookings) {
                    String status = (item.getStatus() != null && !item.getStatus().isEmpty())
                            ? item.getStatus()
                            : "Pending";

                    history.append("Borrower: ").append(item.getBorrowerName()).append("\n");
                    history.append("Purpose: ").append(item.getPurpose()).append("\n");
                    history.append("Facility: ").append(item.getFacility()).append("\n");
                    history.append("Session: ").append(item.getTimeSession()).append("\n");
                    history.append("Time: ").append(item.getStartTime())
                            .append(" - ").append(item.getEndTime()).append("\n");
                    history.append("Duration: ").append(item.getDurationMinutes()).append(" minute(s)\n");
                    history.append("Status: ").append(status).append("\n\n----------------------\n\n");
                }

                tvHistorySummary.setText(history.toString());
            }

            @Override
            public void onFailure(Exception e) {
                tvHistorySummary.setText("Failed to load history: " + e.getMessage());
            }
        });
    }
}