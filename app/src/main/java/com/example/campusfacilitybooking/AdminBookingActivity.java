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

import java.util.ArrayList;
import java.util.List;

public class AdminBookingActivity extends AppCompatActivity {

    public static final String EXTRA_ADMIN_NAME = "extra_admin_name";

    private TextView tvAdminSubtitle, tvAdminTotalSummary, tvAdminBreakdown, tvAdminStatusMessage, btnExitAdminSession;
    private LinearLayout layoutAdminBookingList;
    private Button btnBackFromAdmin;

    private FirestoreHelper firestoreHelper;
    private String adminName = "Facility Admin";
    private String activeFilter = "All";
    private final List<BookingItem> allBookings = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_booking);

        firestoreHelper = new FirestoreHelper();

        String passedName = getIntent().getStringExtra(EXTRA_ADMIN_NAME);
        if (!TextUtils.isEmpty(passedName)) {
            adminName = passedName;
        }

        bindViews();
        setupFilterChips();
        loadAllBookings();

        if (btnBackFromAdmin != null) {
            btnBackFromAdmin.setOnClickListener(v -> finish());
        }

        if (btnExitAdminSession != null) {
            btnExitAdminSession.setOnClickListener(v -> showLogoutConfirmDialog());
        }
    }

    private void bindViews() {
        tvAdminSubtitle = findViewById(R.id.tvAdminSubtitle);
        tvAdminTotalSummary = findViewById(R.id.tvAdminTotalSummary);
        tvAdminBreakdown = findViewById(R.id.tvAdminBreakdown);
        tvAdminStatusMessage = findViewById(R.id.tvAdminStatusMessage);
        layoutAdminBookingList = findViewById(R.id.layoutAdminBookingList);
        btnBackFromAdmin = findViewById(R.id.btnBackFromAdmin);
        btnExitAdminSession = findViewById(R.id.btnExitAdminSession);

        if (tvAdminSubtitle != null) {
            tvAdminSubtitle.setText("Signed in as " + adminName);
        }
    }

    private void setupFilterChips() {
        int[] chipIds = {
                R.id.chipFilterAll,
                R.id.chipFilterPending,
                R.id.chipFilterApproved,
                R.id.chipFilterRejected,
                R.id.chipFilterCancelled
        };
        String[] filters = {"All", "Pending", "Approved", "Rejected", "Cancelled"};

        for (int i = 0; i < chipIds.length; i++) {
            TextView chip = findViewById(chipIds[i]);
            final String filterValue = filters[i];
            if (chip != null) {
                chip.setOnClickListener(v -> {
                    activeFilter = filterValue;
                    refreshChipStyles();
                    renderFilteredBookings();
                });
            }
        }
        refreshChipStyles();
    }

    private void refreshChipStyles() {
        int[] chipIds = {
                R.id.chipFilterAll,
                R.id.chipFilterPending,
                R.id.chipFilterApproved,
                R.id.chipFilterRejected,
                R.id.chipFilterCancelled
        };
        String[] filters = {"All", "Pending", "Approved", "Rejected", "Cancelled"};

        for (int i = 0; i < chipIds.length; i++) {
            TextView chip = findViewById(chipIds[i]);
            if (chip != null) {
                boolean isSelected = activeFilter.equalsIgnoreCase(filters[i]);
                chip.setSelected(isSelected);
                chip.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#6E7E98"));
            }
        }
    }

    private void loadAllBookings() {
        tvAdminStatusMessage.setVisibility(View.VISIBLE);
        tvAdminStatusMessage.setText("Loading bookings...");
        layoutAdminBookingList.removeAllViews();

        firestoreHelper.getBookings(new FirestoreHelper.LoadCallback() {
            @Override
            public void onSuccess(List<BookingItem> bookings) {
                allBookings.clear();
                if (bookings != null) {
                    allBookings.addAll(bookings);
                }
                updateSummaryCounters();
                renderFilteredBookings();
            }

            @Override
            public void onFailure(Exception e) {
                tvAdminStatusMessage.setVisibility(View.VISIBLE);
                tvAdminStatusMessage.setText("Failed to load bookings: " + e.getMessage());
            }
        });
    }

    private void updateSummaryCounters() {
        int pending = 0;
        int approved = 0;
        int rejected = 0;
        int cancelled = 0;

        for (BookingItem b : allBookings) {
            String st = (b.getStatus() != null && !b.getStatus().isEmpty()) ? b.getStatus() : "Pending";
            if ("Approved".equalsIgnoreCase(st)) {
                approved++;
            } else if ("Rejected".equalsIgnoreCase(st)) {
                rejected++;
            } else if ("Cancelled".equalsIgnoreCase(st)) {
                cancelled++;
            } else {
                pending++;
            }
        }

        if (tvAdminTotalSummary != null) {
            tvAdminTotalSummary.setText(allBookings.size() + " total booking(s)");
        }
        if (tvAdminBreakdown != null) {
            tvAdminBreakdown.setText("Pending: " + pending
                    + " · Approved: " + approved
                    + " · Rejected: " + rejected
                    + " · Cancelled: " + cancelled);
        }
    }

    private void renderFilteredBookings() {
        List<BookingItem> filtered = new ArrayList<>();
        for (BookingItem b : allBookings) {
            String st = (b.getStatus() != null && !b.getStatus().isEmpty()) ? b.getStatus() : "Pending";
            if ("All".equalsIgnoreCase(activeFilter) || activeFilter.equalsIgnoreCase(st)) {
                filtered.add(b);
            }
        }

        layoutAdminBookingList.removeAllViews();
        if (filtered.isEmpty()) {
            tvAdminStatusMessage.setVisibility(View.VISIBLE);
            tvAdminStatusMessage.setText("No bookings in " + activeFilter + " status.");
            return;
        }

        tvAdminStatusMessage.setVisibility(View.GONE);
        for (BookingItem item : filtered) {
            layoutAdminBookingList.addView(createManagedBookingCard(item));
        }
    }

    private View createManagedBookingCard(BookingItem item) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(dp(4), 0, dp(4), dp(12));
        card.setLayoutParams(cardParams);
        card.setRadius(dp(17));
        card.setCardElevation(dp(2));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.parseColor("#E5EBF5"));
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(16), dp(16), dp(16), dp(16));

        // Facility + Status Badge
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvFacility = new TextView(this);
        tvFacility.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        tvFacility.setText(item.getFacility() != null ? item.getFacility() : "-");
        tvFacility.setTextColor(Color.parseColor("#102B5C"));
        tvFacility.setTextSize(15);
        tvFacility.setTypeface(null, Typeface.BOLD);

        String status = (item.getStatus() != null && !item.getStatus().isEmpty())
                ? item.getStatus() : "Pending";
        TextView tvStatus = new TextView(this);
        tvStatus.setText(status);
        tvStatus.setTextSize(10);
        tvStatus.setTypeface(null, Typeface.BOLD);
        tvStatus.setPadding(dp(10), dp(4), dp(10), dp(4));

        if ("Approved".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.parseColor("#18775F"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_approved);
        } else if ("Rejected".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.parseColor("#DC2626"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_rejected);
        } else if ("Cancelled".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.parseColor("#6E7E98"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_cancelled);
        } else {
            tvStatus.setTextColor(Color.parseColor("#93651C"));
            tvStatus.setBackgroundResource(R.drawable.bg_notice_pending);
        }

        topRow.addView(tvFacility);
        topRow.addView(tvStatus);
        container.addView(topRow);

        // Purpose & Borrower
        TextView tvPurpose = new TextView(this);
        tvPurpose.setText(item.getPurpose() != null ? item.getPurpose() : "-");
        tvPurpose.setTextColor(Color.parseColor("#6E7E98"));
        tvPurpose.setTextSize(12);
        tvPurpose.setPadding(0, dp(4), 0, 0);
        container.addView(tvPurpose);

        TextView tvBorrower = new TextView(this);
        tvBorrower.setText("Borrower: " + (item.getBorrowerName() != null ? item.getBorrowerName() : "-"));
        tvBorrower.setTextColor(Color.parseColor("#6E7E98"));
        tvBorrower.setTextSize(11);
        tvBorrower.setPadding(0, dp(2), 0, 0);
        container.addView(tvBorrower);

        // Date & Duration
        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        dateRow.setGravity(Gravity.CENTER_VERTICAL);
        dateRow.setPadding(0, dp(10), 0, 0);

        ImageView ivCal = new ImageView(this);
        ivCal.setLayoutParams(new LinearLayout.LayoutParams(dp(15), dp(15)));
        ivCal.setImageResource(R.drawable.outline_calendar_month_24);
        ivCal.setColorFilter(Color.parseColor("#6E7E98"));

        TextView tvDate = new TextView(this);
        tvDate.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        tvDate.setText(item.getBookingDate() != null && !item.getBookingDate().isEmpty()
                ? item.getBookingDate() : "-");
        tvDate.setTextColor(Color.parseColor("#6E7E98"));
        tvDate.setTextSize(11);
        tvDate.setPadding(dp(6), 0, dp(8), 0);

        TextView tvDuration = new TextView(this);
        tvDuration.setText(item.getDurationMinutes() + "  min");
        tvDuration.setTextColor(Color.parseColor("#102B5C"));
        tvDuration.setTextSize(11);
        tvDuration.setTypeface(null, Typeface.BOLD);

        dateRow.addView(ivCal);
        dateRow.addView(tvDate);
        dateRow.addView(tvDuration);
        container.addView(dateRow);

        // Time & Management Actions
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        actionRow.setPadding(0, dp(10), 0, 0);

        ImageView ivClock = new ImageView(this);
        ivClock.setLayoutParams(new LinearLayout.LayoutParams(dp(15), dp(15)));
        ivClock.setImageResource(R.drawable.ic_clock_session);
        ivClock.setColorFilter(Color.parseColor("#3978F6"));

        TextView tvTime = new TextView(this);
        tvTime.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        tvTime.setText(item.getStartTime() + " - " + item.getEndTime());
        tvTime.setTextColor(Color.parseColor("#102B5C"));
        tvTime.setTextSize(11);
        tvTime.setTypeface(null, Typeface.BOLD);
        tvTime.setPadding(dp(6), 0, dp(8), 0);

        actionRow.addView(ivClock);
        actionRow.addView(tvTime);

        if ("Pending".equalsIgnoreCase(status)) {
            TextView btnApprove = new TextView(this);
            btnApprove.setText("Approve");
            btnApprove.setTextColor(Color.parseColor("#18775F"));
            btnApprove.setBackgroundResource(R.drawable.bg_notice_approved);
            btnApprove.setTextSize(11);
            btnApprove.setTypeface(null, Typeface.BOLD);
            btnApprove.setPadding(dp(10), dp(4), dp(10), dp(4));
            btnApprove.setClickable(true);
            btnApprove.setFocusable(true);
            LinearLayout.LayoutParams appParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            appParams.rightMargin = dp(8);
            btnApprove.setLayoutParams(appParams);

            btnApprove.setOnClickListener(v -> confirmStatusChange(
                    item,
                    "Approve Booking",
                    "Approve this request so the borrower can use the facility?",
                    "Approve",
                    "Approved",
                    btnApprove,
                    "Approving..."
            ));

            TextView btnReject = new TextView(this);
            btnReject.setText("Reject");
            btnReject.setTextColor(Color.parseColor("#DC2626"));
            btnReject.setBackgroundResource(R.drawable.bg_notice_rejected);
            btnReject.setTextSize(11);
            btnReject.setTypeface(null, Typeface.BOLD);
            btnReject.setPadding(dp(10), dp(4), dp(10), dp(4));
            btnReject.setClickable(true);
            btnReject.setFocusable(true);

            btnReject.setOnClickListener(v -> confirmStatusChange(
                    item,
                    "Reject Booking",
                    "Are you sure you want to reject this booking request?",
                    "Reject",
                    "Rejected",
                    btnReject,
                    "Rejecting..."
            ));

            actionRow.addView(btnApprove);
            actionRow.addView(btnReject);
        } else if ("Cancelled".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status)) {
            TextView btnDelete = new TextView(this);
            btnDelete.setText("Delete");
            btnDelete.setTextColor(Color.parseColor("#6E7E98"));
            btnDelete.setTextSize(11);
            btnDelete.setTypeface(null, Typeface.BOLD);
            btnDelete.setGravity(Gravity.CENTER_VERTICAL);
            btnDelete.setPadding(dp(6), dp(4), dp(4), dp(4));
            btnDelete.setClickable(true);
            btnDelete.setFocusable(true);

            Drawable trash = ContextCompat.getDrawable(this, R.drawable.outline_delete_24);
            if (trash != null) {
                trash = DrawableCompat.wrap(trash.mutate());
                DrawableCompat.setTint(trash, Color.parseColor("#6E7E98"));
                int iconPx = dp(14);
                trash.setBounds(0, 0, iconPx, iconPx);
                btnDelete.setCompoundDrawables(trash, null, null, null);
                btnDelete.setCompoundDrawablePadding(dp(4));
            }

            btnDelete.setOnClickListener(v -> confirmDeleteBooking(item, btnDelete));

            actionRow.addView(btnDelete);
        } else {
            TextView btnCancel = new TextView(this);
            btnCancel.setText("Cancel");
            btnCancel.setTextColor(Color.parseColor("#B45C58"));
            btnCancel.setTextSize(11);
            btnCancel.setTypeface(null, Typeface.BOLD);
            btnCancel.setPadding(dp(6), dp(4), dp(4), dp(4));
            btnCancel.setClickable(true);
            btnCancel.setFocusable(true);

            btnCancel.setOnClickListener(v -> confirmStatusChange(
                    item,
                    "Cancel Booking",
                    "Cancel this approved booking? The time slot will become available again.",
                    "Yes, Cancel",
                    "Cancelled",
                    btnCancel,
                    "Cancelling..."
            ));
            actionRow.addView(btnCancel);
        }

        container.addView(actionRow);
        card.addView(container);
        return card;
    }

    private void confirmStatusChange(BookingItem item, String title, String message,
                                     String positiveLabel, String targetStatus,
                                     TextView actionView, String loadingText) {
        if (TextUtils.isEmpty(item.getId())) {
            Toast.makeText(this, "Booking ID not found.", Toast.LENGTH_SHORT).show();
            return;
        }

        int badgeBg;
        int iconRes;
        int iconTint;
        int btnBg;

        if ("Approved".equalsIgnoreCase(targetStatus)) {
            badgeBg = Color.parseColor("#E6F7F1");
            iconRes = R.drawable.ic_check_white;
            iconTint = Color.parseColor("#18775F");
            btnBg = Color.parseColor("#18775F");
        } else if ("Rejected".equalsIgnoreCase(targetStatus)) {
            badgeBg = Color.parseColor("#FEE2E2");
            iconRes = R.drawable.ic_warning_outline;
            iconTint = Color.parseColor("#DC2626");
            btnBg = Color.parseColor("#DC2626");
        } else {
            badgeBg = Color.parseColor("#FFF1D8");
            iconRes = R.drawable.ic_warning_outline;
            iconTint = Color.parseColor("#C28A27");
            btnBg = Color.parseColor("#B45309");
        }

        showActionConfirmDialog(
                item,
                badgeBg,
                iconRes,
                iconTint,
                title,
                message,
                positiveLabel,
                btnBg,
                () -> updateStatusInstantly(item, targetStatus, actionView, loadingText)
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
                "Permanently delete this " + safeText(item.getStatus()).toLowerCase()
                        + " booking record? This cannot be undone.",
                "Delete",
                Color.parseColor("#DC2626"),
                () -> {
                    btnDelete.setEnabled(false);
                    btnDelete.setText("Deleting...");
                    firestoreHelper.deleteBooking(item.getId(), new FirestoreHelper.DeleteCallback() {
                        @Override
                        public void onSuccess() {
                            allBookings.remove(item);
                            updateSummaryCounters();
                            renderFilteredBookings();
                            Toast.makeText(AdminBookingActivity.this, "Booking deleted.", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Exception e) {
                            btnDelete.setEnabled(true);
                            btnDelete.setText("Delete");
                            Toast.makeText(AdminBookingActivity.this, "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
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

    private void updateStatusInstantly(BookingItem item, String targetStatus, TextView actionView, String loadingText) {
        String oldText = actionView.getText().toString();
        actionView.setEnabled(false);
        actionView.setText(loadingText);

        firestoreHelper.updateBookingStatus(item.getId(), targetStatus, new FirestoreHelper.UpdateCallback() {
            @Override
            public void onSuccess() {
                item.setStatus(targetStatus);
                updateSummaryCounters();
                renderFilteredBookings();
                Toast.makeText(AdminBookingActivity.this, "Status updated to " + targetStatus, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(Exception e) {
                actionView.setEnabled(true);
                actionView.setText(oldText);
                Toast.makeText(AdminBookingActivity.this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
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

    private void showLogoutConfirmDialog() {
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

                Intent intent = new Intent(AdminBookingActivity.this, MainActivity.class);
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