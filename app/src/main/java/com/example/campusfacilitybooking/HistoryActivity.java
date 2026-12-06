package com.example.campusfacilitybooking;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private static final String ADMIN_PIN = "1234";

    private TextView tvHistorySummary, tvBookingCount, tvAdminToggle;
    private LinearLayout layoutBookingList;
    private Button btnBackToBooking;
    private View btnLogoutHistory, btnLogoutHistoryBottom;
    private FirestoreHelper firestoreHelper;
    private boolean isAdminMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        firestoreHelper = new FirestoreHelper();

        tvBookingCount = findViewById(R.id.tvBookingCount);
        tvHistorySummary = findViewById(R.id.tvHistorySummary);
        layoutBookingList = findViewById(R.id.layoutBookingList);
        btnBackToBooking = findViewById(R.id.btnBackToBooking);
        btnLogoutHistoryBottom = findViewById(R.id.btnLogoutHistoryBottom);

        setupAdminToggle();
        loadBookingHistory();

        if (btnBackToBooking != null) {
            btnBackToBooking.setOnClickListener(v -> finish());
        }

        View.OnClickListener logoutClick = v -> showLogoutDialog();
        if (btnLogoutHistory != null) btnLogoutHistory.setOnClickListener(logoutClick);
        if (btnLogoutHistoryBottom != null) btnLogoutHistoryBottom.setOnClickListener(logoutClick);
    }

    private void setupAdminToggle() {
        tvAdminToggle = new TextView(this);
        updateAdminToggleLabel();
        tvAdminToggle.setTextSize(11);
        tvAdminToggle.setTypeface(null, Typeface.BOLD);
        tvAdminToggle.setPadding(dp(10), dp(5), dp(10), dp(5));
        tvAdminToggle.setClickable(true);
        tvAdminToggle.setFocusable(true);

        tvAdminToggle.setOnClickListener(v -> {
            if (isAdminMode) {
                isAdminMode = false;
                updateAdminToggleLabel();
                Toast.makeText(this, "Admin mode off", Toast.LENGTH_SHORT).show();
                loadBookingHistory();
                return;
            }

            EditText input = new EditText(this);
            input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            input.setHint("Enter Admin PIN (1234)");

            new AlertDialog.Builder(this)
                    .setTitle("Admin Access")
                    .setMessage("Enter PIN to approve bookings:")
                    .setView(input)
                    .setPositiveButton("Unlock", (dialog, which) -> {
                        String pin = input.getText() != null ? input.getText().toString().trim() : "";
                        if (ADMIN_PIN.equals(pin)) {
                            isAdminMode = true;
                            updateAdminToggleLabel();
                            Toast.makeText(this, "Admin mode active", Toast.LENGTH_SHORT).show();
                            loadBookingHistory();
                        } else {
                            Toast.makeText(this, "Invalid PIN", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        ViewGroup rootParent = (ViewGroup) layoutBookingList.getParent();
        if (rootParent != null) {
            int idx = rootParent.indexOfChild(tvHistorySummary);
            if (idx >= 0) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                params.gravity = Gravity.END;
                params.bottomMargin = dp(8);
                tvAdminToggle.setLayoutParams(params);
                rootParent.addView(tvAdminToggle, idx);
            }
        }
    }

    private void updateAdminToggleLabel() {
        if (tvAdminToggle == null) return;
        if (isAdminMode) {
            tvAdminToggle.setText("Admin: ON");
            tvAdminToggle.setTextColor(Color.parseColor("#15803D"));
            tvAdminToggle.setBackgroundColor(Color.parseColor("#DCFCE7"));
        } else {
            tvAdminToggle.setText("Admin Mode");
            tvAdminToggle.setTextColor(Color.parseColor("#3B82F6"));
            tvAdminToggle.setBackgroundColor(Color.parseColor("#EFF6FF"));
        }
    }

    private void loadBookingHistory() {
        tvHistorySummary.setVisibility(View.VISIBLE);
        tvHistorySummary.setText("Loading bookings...");
        layoutBookingList.removeAllViews();

        firestoreHelper.getBookings(new FirestoreHelper.LoadCallback() {
            @Override
            public void onSuccess(List<BookingItem> bookings) {
                if (bookings == null || bookings.isEmpty()) {
                    if (tvBookingCount != null) {
                        tvBookingCount.setText("0 bookings · your campus plans");
                    }
                    tvHistorySummary.setVisibility(View.VISIBLE);
                    tvHistorySummary.setText("No booking history yet.");
                    return;
                }

                if (tvBookingCount != null) {
                    tvBookingCount.setText(bookings.size() + " bookings · your campus plans");
                }
                tvHistorySummary.setVisibility(View.GONE);
                layoutBookingList.removeAllViews();

                for (BookingItem item : bookings) {
                    layoutBookingList.addView(createBookingCard(item));
                }
            }

            @Override
            public void onFailure(Exception e) {
                tvHistorySummary.setVisibility(View.VISIBLE);
                tvHistorySummary.setText("Failed to load history: " + e.getMessage());
            }
        });
    }

    private View createBookingCard(BookingItem item) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(dp(4), 0, dp(4), dp(12));
        card.setLayoutParams(cardParams);
        card.setRadius(dp(16));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.parseColor("#E2E8F0"));
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvFacility = new TextView(this);
        tvFacility.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        tvFacility.setText(item.getFacility() != null ? item.getFacility() : "-");
        tvFacility.setTextColor(Color.parseColor("#102B5C"));
        tvFacility.setTextSize(16);
        tvFacility.setTypeface(null, Typeface.BOLD);

        String status = (item.getStatus() != null && !item.getStatus().isEmpty())
                ? item.getStatus() : "Pending";
        TextView tvStatus = new TextView(this);
        tvStatus.setText(status);
        tvStatus.setTextSize(11);
        tvStatus.setTypeface(null, Typeface.BOLD);
        tvStatus.setPadding(dp(10), dp(4), dp(10), dp(4));

        if ("Approved".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.parseColor("#15803D"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_approved);
        } else if ("Cancelled".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.parseColor("#64748B"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_cancelled);
        } else {
            tvStatus.setTextColor(Color.parseColor("#B45309"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_pending);
        }

        topRow.addView(tvFacility);
        topRow.addView(tvStatus);
        container.addView(topRow);

        TextView tvPurpose = new TextView(this);
        tvPurpose.setText(item.getPurpose() != null ? item.getPurpose() : "-");
        tvPurpose.setTextColor(Color.parseColor("#64748B"));
        tvPurpose.setTextSize(13);
        tvPurpose.setPadding(0, dp(4), 0, 0);
        container.addView(tvPurpose);

        if (item.getBorrowerName() != null && !item.getBorrowerName().trim().isEmpty()) {
            TextView tvBorrower = new TextView(this);
            tvBorrower.setText("Borrower: " + item.getBorrowerName().trim());
            tvBorrower.setTextColor(Color.parseColor("#64748B"));
            tvBorrower.setTextSize(11);
            tvBorrower.setPadding(0, dp(2), 0, 0);
            container.addView(tvBorrower);
        }

        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        dateRow.setGravity(Gravity.CENTER_VERTICAL);
        dateRow.setPadding(0, dp(10), 0, 0);

        ImageView ivCal = new ImageView(this);
        ivCal.setLayoutParams(new LinearLayout.LayoutParams(dp(15), dp(15)));
        ivCal.setImageResource(R.drawable.outline_calendar_month_24);
        ivCal.setColorFilter(Color.parseColor("#94A3B8"));

        TextView tvDate = new TextView(this);
        tvDate.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        tvDate.setText(item.getBookingDate() != null && !item.getBookingDate().isEmpty()
                ? item.getBookingDate() : "-");
        tvDate.setTextColor(Color.parseColor("#64748B"));
        tvDate.setTextSize(12);
        tvDate.setPadding(dp(6), 0, dp(8), 0);

        TextView tvDuration = new TextView(this);
        tvDuration.setText(item.getDurationMinutes() + "  min");
        tvDuration.setTextColor(Color.parseColor("#1E3369"));
        tvDuration.setTextSize(12);
        tvDuration.setTypeface(null, Typeface.BOLD);

        dateRow.addView(ivCal);
        dateRow.addView(tvDate);
        dateRow.addView(tvDuration);
        container.addView(dateRow);

        LinearLayout timeActionRow = new LinearLayout(this);
        timeActionRow.setOrientation(LinearLayout.HORIZONTAL);
        timeActionRow.setGravity(Gravity.CENTER_VERTICAL);
        timeActionRow.setPadding(0, dp(8), 0, 0);

        ImageView ivClock = new ImageView(this);
        ivClock.setLayoutParams(new LinearLayout.LayoutParams(dp(15), dp(15)));
        ivClock.setImageResource(R.drawable.ic_clock_session);
        ivClock.setColorFilter(Color.parseColor("#3B82F6"));

        TextView tvTime = new TextView(this);
        tvTime.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        tvTime.setText(item.getStartTime() + " - " + item.getEndTime());
        tvTime.setTextColor(Color.parseColor("#1E3369"));
        tvTime.setTextSize(12);
        tvTime.setTypeface(null, Typeface.BOLD);
        tvTime.setPadding(dp(6), 0, dp(8), 0);

        if (isAdminMode && "Pending".equalsIgnoreCase(status)) {
            TextView btnApprove = new TextView(this);
            btnApprove.setText("Approve");
            btnApprove.setTextColor(Color.parseColor("#15803D"));
            btnApprove.setBackgroundColor(Color.parseColor("#DCFCE7"));
            btnApprove.setTextSize(12);
            btnApprove.setTypeface(null, Typeface.BOLD);
            btnApprove.setPadding(dp(10), dp(4), dp(10), dp(4));
            btnApprove.setClickable(true);
            btnApprove.setFocusable(true);

            LinearLayout.LayoutParams approveParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            approveParams.rightMargin = dp(10);
            btnApprove.setLayoutParams(approveParams);

            btnApprove.setOnClickListener(v -> {
                if (item.getId() == null || item.getId().isEmpty()) {
                    Toast.makeText(this, "Booking ID not found.", Toast.LENGTH_SHORT).show();
                    return;
                }
                btnApprove.setEnabled(false);
                firestoreHelper.updateBookingStatus(item.getId(), "Approved", new FirestoreHelper.UpdateCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(HistoryActivity.this, "Booking approved.", Toast.LENGTH_SHORT).show();
                        loadBookingHistory();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        btnApprove.setEnabled(true);
                        Toast.makeText(HistoryActivity.this,
                                "Failed to approve: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            });
            timeActionRow.addView(btnApprove);
        }

        boolean isCancelled = "Cancelled".equalsIgnoreCase(status);
        TextView btnAction = new TextView(this);
        btnAction.setTextSize(12);
        btnAction.setTypeface(null, Typeface.BOLD);
        btnAction.setGravity(Gravity.CENTER_VERTICAL);
        btnAction.setClickable(true);
        btnAction.setFocusable(true);

        if (isCancelled) {
            btnAction.setText("Delete");
            btnAction.setTextColor(Color.parseColor("#64748B"));
            btnAction.setPadding(dp(6), dp(4), dp(4), dp(4));

            Drawable trash = ContextCompat.getDrawable(this, R.drawable.outline_delete_24);
            if (trash != null) {
                trash = DrawableCompat.wrap(trash.mutate());
                DrawableCompat.setTint(trash, Color.parseColor("#64748B"));
                int iconPx = dp(15);
                trash.setBounds(0, 0, iconPx, iconPx);
                btnAction.setCompoundDrawables(trash, null, null, null);
                btnAction.setCompoundDrawablePadding(dp(4));
            }

            btnAction.setOnClickListener(v -> {
                if (item.getId() == null || item.getId().isEmpty()) {
                    Toast.makeText(this, "Booking ID not found.", Toast.LENGTH_SHORT).show();
                    return;
                }
                btnAction.setEnabled(false);
                btnAction.setText("Deleting...");

                firestoreHelper.deleteBooking(item.getId(), new FirestoreHelper.DeleteCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(HistoryActivity.this, "Booking deleted.", Toast.LENGTH_SHORT).show();
                        loadBookingHistory();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        btnAction.setEnabled(true);
                        btnAction.setText("Delete");
                        Toast.makeText(HistoryActivity.this,
                                "Failed to delete: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            });
        } else {
            btnAction.setText("Cancel");
            btnAction.setTextColor(Color.parseColor("#C2410C"));
            btnAction.setPadding(dp(6), dp(4), dp(4), dp(4));

            btnAction.setOnClickListener(v -> {
                if (item.getId() == null || item.getId().isEmpty()) {
                    Toast.makeText(this, "Booking ID not found.", Toast.LENGTH_SHORT).show();
                    return;
                }
                btnAction.setEnabled(false);
                btnAction.setText("Cancelling...");

                firestoreHelper.updateBookingStatus(item.getId(), "Cancelled", new FirestoreHelper.UpdateCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(HistoryActivity.this, "Booking cancelled.", Toast.LENGTH_SHORT).show();
                        loadBookingHistory();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        btnAction.setEnabled(true);
                        btnAction.setText("Cancel");
                        Toast.makeText(HistoryActivity.this,
                                "Failed to cancel: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            });
        }

        timeActionRow.addView(ivClock);
        timeActionRow.addView(tvTime);
        timeActionRow.addView(btnAction);
        container.addView(timeActionRow);

        card.addView(container);
        return card;
    }

    private void showLogoutDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_logout_confirm);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#091D3D")));
            window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.parseColor("#091D3D"));
            window.setNavigationBarColor(Color.parseColor("#091D3D"));
        }

        Button btnStay = dialog.findViewById(R.id.btnStay);
        Button btnLogoutConfirm = dialog.findViewById(R.id.btnLogoutConfirm);

        if (btnStay != null) {
            btnStay.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnLogoutConfirm != null) {
            btnLogoutConfirm.setOnClickListener(v -> {
                dialog.dismiss();
                SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
                prefs.edit().clear().apply();

                Intent intent = new Intent(HistoryActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }

        dialog.show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}