package com.example.campusfacilitybooking;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.Locale;
import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    private TextView tvHistorySummary, tvBookingCount;
    private LinearLayout layoutBookingList;
    private Button btnBackToBooking;
    private View btnLogoutHistoryBottom;
    private FirestoreHelper firestoreHelper;
    private String currentUsername = "";
    private String currentFullName = "";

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
        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        currentUsername = prefs.getString(MainActivity.KEY_USERNAME, "");
        currentFullName = prefs.getString(MainActivity.KEY_FULL_NAME, "");

        loadBookingHistory();

        if (btnBackToBooking != null) {
            btnBackToBooking.setOnClickListener(v -> finish());
        }

        View.OnClickListener logoutClick = v -> showLogoutDialog();
        if (btnLogoutHistoryBottom != null) btnLogoutHistoryBottom.setOnClickListener(logoutClick);
    }

    private void loadBookingHistory() {
        tvHistorySummary.setVisibility(View.VISIBLE);
        tvHistorySummary.setText("Loading bookings...");
        layoutBookingList.removeAllViews();

        firestoreHelper.getBookings(new FirestoreHelper.LoadCallback() {
            @Override
            public void onSuccess(List<BookingItem> bookings) {
                java.util.List<BookingItem> mine = new java.util.ArrayList<>();
                if (bookings != null) {
                    for (BookingItem b : bookings) {
                        String borrower = b.getBorrowerName() != null ? b.getBorrowerName().trim() : "";
                        boolean matchName = !currentFullName.isEmpty() && borrower.equalsIgnoreCase(currentFullName.trim());
                        boolean matchId = !currentUsername.isEmpty() && borrower.equalsIgnoreCase(currentUsername.trim());
                        if (matchName || matchId) {
                            mine.add(b);
                        }
                    }
                }

                layoutBookingList.removeAllViews();
                if (mine.isEmpty()) {
                    if (tvBookingCount != null) {
                        tvBookingCount.setText("0 bookings · your campus plans");
                    }
                    tvHistorySummary.setVisibility(View.VISIBLE);
                    tvHistorySummary.setText("No booking history yet.");
                    return;
                }

                if (tvBookingCount != null) {
                    tvBookingCount.setText(mine.size() + " bookings · your campus plans");
                }
                tvHistorySummary.setVisibility(View.GONE);

                for (BookingItem item : mine) {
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
        } else if ("Rejected".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.parseColor("#DC2626"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_rejected);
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

        timeActionRow.addView(ivClock);
        timeActionRow.addView(tvTime);

        boolean isApproved = "Approved".equalsIgnoreCase(status);
        boolean isClosed = "Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status);

        if (isClosed) {
            TextView btnDelete = new TextView(this);
            btnDelete.setText("Delete");
            btnDelete.setTextColor(Color.parseColor("#64748B"));
            btnDelete.setTextSize(12);
            btnDelete.setTypeface(null, Typeface.BOLD);
            btnDelete.setGravity(Gravity.CENTER_VERTICAL);
            btnDelete.setPadding(dp(6), dp(4), dp(4), dp(4));
            btnDelete.setClickable(true);
            btnDelete.setFocusable(true);

            Drawable trash = ContextCompat.getDrawable(this, R.drawable.outline_delete_24);
            if (trash != null) {
                trash = DrawableCompat.wrap(trash.mutate());
                DrawableCompat.setTint(trash, Color.parseColor("#64748B"));
                int iconPx = dp(15);
                trash.setBounds(0, 0, iconPx, iconPx);
                btnDelete.setCompoundDrawables(trash, null, null, null);
                btnDelete.setCompoundDrawablePadding(dp(4));
            }

            btnDelete.setOnClickListener(v -> confirmDeleteBooking(item, btnDelete));
            timeActionRow.addView(btnDelete);
        } else if (isApproved) {
            TextView tvLocked = new TextView(this);
            tvLocked.setTextColor(Color.parseColor("#94A3B8"));
            tvLocked.setTextSize(11);
            tvLocked.setPadding(dp(6), dp(4), dp(4), dp(4));
            timeActionRow.addView(tvLocked);
        } else {
            TextView btnCancel = new TextView(this);
            btnCancel.setText("Cancel");
            btnCancel.setTextColor(Color.parseColor("#C2410C"));
            btnCancel.setTextSize(12);
            btnCancel.setTypeface(null, Typeface.BOLD);
            btnCancel.setGravity(Gravity.CENTER_VERTICAL);
            btnCancel.setPadding(dp(6), dp(4), dp(4), dp(4));
            btnCancel.setClickable(true);
            btnCancel.setFocusable(true);

            btnCancel.setOnClickListener(v -> confirmCancelBooking(item, btnCancel));
            timeActionRow.addView(btnCancel);
        }

        container.addView(timeActionRow);
        card.addView(container);
        return card;
    }

    private void confirmCancelBooking(BookingItem item, TextView btnCancel) {
        if (TextUtils.isEmpty(item.getId())) {
            Toast.makeText(this, "Booking ID not found.", Toast.LENGTH_SHORT).show();
            return;
        }

        showActionConfirmDialog(
                item,
                Color.parseColor("#FFF1D8"),
                R.drawable.ic_warning_outline,
                Color.parseColor("#C28A27"),
                "Cancel Booking",
                "Are you sure you want to cancel this booking? The time slot will become available again.",
                "Yes, Cancel",
                Color.parseColor("#B45309"),
                () -> {
                    btnCancel.setEnabled(false);
                    btnCancel.setText("Cancelling...");

                    firestoreHelper.updateBookingStatus(item.getId(), "Cancelled", new FirestoreHelper.UpdateCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(HistoryActivity.this, "Booking cancelled.", Toast.LENGTH_SHORT).show();
                            loadBookingHistory();
                        }

                        @Override
                        public void onFailure(Exception e) {
                            btnCancel.setEnabled(true);
                            btnCancel.setText("Cancel");
                            Toast.makeText(HistoryActivity.this,
                                    "Failed to cancel: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
        );
    }

    private void confirmDeleteBooking(BookingItem item, TextView btnDelete) {
        if (TextUtils.isEmpty(item.getId())) {
            Toast.makeText(this, "Booking ID not found.", Toast.LENGTH_SHORT).show();
            return;
        }

        showActionConfirmDialog(
                item,
                Color.parseColor("#FEE2E2"),
                R.drawable.outline_delete_24,
                Color.parseColor("#DC2626"),
                "Delete Booking",
                "Permanently delete this " + safeText(item.getStatus()).toLowerCase(Locale.ROOT)
                        + " booking from your history? This cannot be undone.",
                "Delete",
                Color.parseColor("#DC2626"),
                () -> {
                    btnDelete.setEnabled(false);
                    btnDelete.setText("Deleting...");

                    firestoreHelper.deleteBooking(item.getId(), new FirestoreHelper.DeleteCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(HistoryActivity.this, "Booking deleted.", Toast.LENGTH_SHORT).show();
                            loadBookingHistory();
                        }

                        @Override
                        public void onFailure(Exception e) {
                            btnDelete.setEnabled(true);
                            btnDelete.setText("Delete");
                            Toast.makeText(HistoryActivity.this,
                                    "Failed to delete: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
        );
    }

    private void showActionConfirmDialog(BookingItem item, int badgeColor, int iconRes, int iconTint,
                                         String title, String message, String confirmText,
                                         int confirmBtnColor, Runnable onConfirm) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_action_confirm);
        applyFullScreenDialog(dialog);

        MaterialCardView cardBadge = dialog.findViewById(R.id.cardActionIconBadge);
        ImageView ivIcon = dialog.findViewById(R.id.ivActionIcon);
        TextView tvTitle = dialog.findViewById(R.id.tvActionTitle);
        TextView tvMessage = dialog.findViewById(R.id.tvActionMessage);
        TextView tvBookingTitle = dialog.findViewById(R.id.tvActionBookingTitle);
        TextView tvBookingMeta = dialog.findViewById(R.id.tvActionBookingMeta);
        Button btnConfirm = dialog.findViewById(R.id.btnActionConfirm);
        Button btnBack = dialog.findViewById(R.id.btnActionBack);

        if (cardBadge != null) {
            cardBadge.setCardBackgroundColor(badgeColor);
        }
        if (ivIcon != null) {
            Drawable icon = ContextCompat.getDrawable(this, iconRes);
            if (icon != null) {
                icon = DrawableCompat.wrap(icon.mutate());
                DrawableCompat.setTint(icon, iconTint);
                ivIcon.setImageDrawable(icon);
            }
        }
        if (tvTitle != null) tvTitle.setText(title);
        if (tvMessage != null) tvMessage.setText(message);
        if (tvBookingTitle != null) tvBookingTitle.setText(safeText(item.getFacility()));
        if (tvBookingMeta != null) {
            tvBookingMeta.setText(
                    safeText(item.getBorrowerName())
                            + " · " + safeText(item.getBookingDate())
                            + " · " + safeText(item.getStartTime()) + " - " + safeText(item.getEndTime())
            );
        }
        if (btnConfirm != null) {
            btnConfirm.setText(confirmText);
            btnConfirm.setBackgroundTintList(ColorStateList.valueOf(confirmBtnColor));
            btnConfirm.setOnClickListener(v -> {
                dialog.dismiss();
                onConfirm.run();
            });
        }
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.show();
    }

    private void applyFullScreenDialog(Dialog dialog) {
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
    }

    private void showLogoutDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_logout_confirm);
        applyFullScreenDialog(dialog);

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

    private String safeText(String val) {
        return val != null && !val.trim().isEmpty() ? val.trim() : "-";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}