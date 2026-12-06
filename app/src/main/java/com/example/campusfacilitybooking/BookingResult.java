package com.example.campusfacilitybooking;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class BookingResult extends AppCompatActivity {

    public static final String EXTRA_BORROWER = "extra_borrower";
    public static final String EXTRA_PURPOSE = "extra_purpose";
    public static final String EXTRA_FACILITY = "extra_facility";
    public static final String EXTRA_DATE = "extra_date";
    public static final String EXTRA_SESSION = "extra_session";
    public static final String EXTRA_START_TIME = "extra_start_time";
    public static final String EXTRA_END_TIME = "extra_end_time";
    public static final String EXTRA_DURATION = "extra_duration";
    public static final String EXTRA_STATUS = "extra_status";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_result);

        TextView tvFacility = findViewById(R.id.tvResultFacility);
        TextView tvWindow = findViewById(R.id.tvResultWindow);
        TextView tvBorrower = findViewById(R.id.tvResultBorrower);
        TextView tvPurpose = findViewById(R.id.tvResultPurpose);
        TextView tvDate = findViewById(R.id.tvResultDate);
        TextView tvSession = findViewById(R.id.tvResultSession);
        TextView tvStartTime = findViewById(R.id.tvResultStartTime);
        TextView tvEndTime = findViewById(R.id.tvResultEndTime);
        TextView tvDuration = findViewById(R.id.tvResultDuration);
        TextView tvStatus = findViewById(R.id.tvResultStatus);
        Button btnViewHistory = findViewById(R.id.btnResultViewHistory);
        Button btnBackToBooking = findViewById(R.id.btnBackToBooking);
        View btnBackTop = findViewById(R.id.btnBackFromResultTop);

        Intent intent = getIntent();
        String borrower = intent.getStringExtra(EXTRA_BORROWER);
        String purpose = intent.getStringExtra(EXTRA_PURPOSE);
        String facility = intent.getStringExtra(EXTRA_FACILITY);
        String date = intent.getStringExtra(EXTRA_DATE);
        String session = intent.getStringExtra(EXTRA_SESSION);
        String startTime = intent.getStringExtra(EXTRA_START_TIME);
        String endTime = intent.getStringExtra(EXTRA_END_TIME);
        int duration = intent.getIntExtra(EXTRA_DURATION, 0);
        String status = intent.getStringExtra(EXTRA_STATUS);

        if (tvFacility != null && !TextUtils.isEmpty(facility)) tvFacility.setText(facility);
        if (tvWindow != null && !TextUtils.isEmpty(startTime) && !TextUtils.isEmpty(endTime)) {
            tvWindow.setText(startTime + " - " + endTime);
        }
        if (tvBorrower != null && !TextUtils.isEmpty(borrower)) tvBorrower.setText(borrower);
        if (tvPurpose != null && !TextUtils.isEmpty(purpose)) tvPurpose.setText(purpose);
        if (tvDate != null && !TextUtils.isEmpty(date)) tvDate.setText(date);
        if (tvSession != null && !TextUtils.isEmpty(session)) tvSession.setText(session);
        if (tvStartTime != null && !TextUtils.isEmpty(startTime)) tvStartTime.setText(startTime);
        if (tvEndTime != null && !TextUtils.isEmpty(endTime)) tvEndTime.setText(endTime);
        if (tvDuration != null && duration > 0) tvDuration.setText(duration + " minutes");
        if (tvStatus != null && !TextUtils.isEmpty(status)) tvStatus.setText(status);

        if (btnViewHistory != null) {
            btnViewHistory.setOnClickListener(v -> {
                startActivity(new Intent(BookingResult.this, HistoryActivity.class));
                finish();
            });
        }

        View.OnClickListener backToBooking = v -> finish();
        if (btnBackToBooking != null) btnBackToBooking.setOnClickListener(backToBooking);
        if (btnBackTop != null) btnBackTop.setOnClickListener(backToBooking);
    }
}