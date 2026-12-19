package com.example.campusfacilitybooking;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class BookingActivity extends AppCompatActivity {

    private static final int MIN_DURATION = 15;
    private static final int MAX_DAY_MINUTES = 21 * 60;
    private static final int STEP_DURATION = 15;
    private static final int HALF_DAY_DURATION = 420;
    private static final int FULL_DAY_DURATION = 840;

    private static final String[] ALL_FACILITIES = {
            "A424",
            "B104",
            "B208",
            "B311",
            "B409",
            "C202",
            "Charles Himawan Auditorium",
            "D101",
            "Fablab",
            "GINZA 101",
            "LABA215",
            "Theater 3"
    };

    private TextView tvGreeting, tvDurationValue, tvEndTimePreview, tvSelectedSessionBadge, btnViewHistory, tvBookingDate;
    private EditText etBorrowerName, etPurpose;
    private Spinner spFacility, spStartTime;
    private RadioButton rbMorning, rbAfternoon, rbEvening, rbHalfDay, rbFullDay;
    private LinearLayout layoutDurationSection;
    private SeekBar sbDuration;
    private Button btnMinusDuration, btnPlusDuration, btnSubmitBooking;
    private ImageButton btnLogout;
    private CheckBox cbTerms;

    private final Calendar selectedCalendar = Calendar.getInstance();
    private String selectedDateFormatted = "";

    private FirestoreHelper firestoreHelper;
    private String currentUsername = "";
    private String currentFullName = "";
    private String selectedSession = "Morning";
    private int selectedDuration = 120;
    private int currentMaxDuration = 840;
    private final List<String> activeTimeSlots = new ArrayList<>();
    private ArrayAdapter<String> startTimeAdapter;

    private final List<BookingItem> bookingsForSelectedDate = new ArrayList<>();
    private final List<String> availableFacilities = new ArrayList<>();
    private ArrayAdapter<String> facilityAdapter;
    private boolean isLoadingFacilities = true;
    private boolean loadFacilitiesFailed = false;
    private boolean isFacilitySelectable = false;
    private int fetchToken = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        firestoreHelper = new FirestoreHelper();

        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        currentUsername = prefs.getString(MainActivity.KEY_USERNAME, "");
        currentFullName = getIntent().getStringExtra(MainActivity.KEY_FULL_NAME);
        if (TextUtils.isEmpty(currentFullName)) {
            currentFullName = prefs.getString(MainActivity.KEY_FULL_NAME, "Campus Member");
        }

        bindViews();
        initDefaultTomorrowDate();
        setupDatePicker();
        setupGreeting();
        setupFacilities();
        setupStartTimeSpinner();
        setupSessionListeners();
        setupDurationControls();
        setupActions();

        selectSession("Morning");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBookingsForSelectedDate();
    }

    private void initDefaultTomorrowDate() {
        selectedCalendar.add(Calendar.DAY_OF_MONTH, 1);
        selectedCalendar.set(Calendar.HOUR_OF_DAY, 0);
        selectedCalendar.set(Calendar.MINUTE, 0);
        selectedCalendar.set(Calendar.SECOND, 0);
        selectedCalendar.set(Calendar.MILLISECOND, 0);
    }

    private void bindViews() {
        tvGreeting = findViewById(R.id.tvGreeting);
        tvDurationValue = findViewById(R.id.tvDurationValue);
        tvEndTimePreview = findViewById(R.id.tvEndTimePreview);
        tvSelectedSessionBadge = findViewById(R.id.tvSelectedSessionBadge);
        etBorrowerName = findViewById(R.id.etBorrowerName);
        etPurpose = findViewById(R.id.etPurpose);
        spFacility = findViewById(R.id.spFacility);
        spStartTime = findViewById(R.id.spStartTime);
        rbMorning = findViewById(R.id.rbMorning);
        rbAfternoon = findViewById(R.id.rbAfternoon);
        rbEvening = findViewById(R.id.rbEvening);
        rbHalfDay = findViewById(R.id.rbHalfDay);
        rbFullDay = findViewById(R.id.rbFullDay);
        layoutDurationSection = findViewById(R.id.layoutDurationSection);
        sbDuration = findViewById(R.id.sbDuration);
        btnMinusDuration = findViewById(R.id.btnMinusDuration);
        btnPlusDuration = findViewById(R.id.btnPlusDuration);
        cbTerms = findViewById(R.id.cbTerms);
        btnSubmitBooking = findViewById(R.id.btnSubmitBooking);
        btnViewHistory = findViewById(R.id.btnViewHistory);
        btnLogout = findViewById(R.id.btnLogout);
        tvBookingDate = findViewById(R.id.tvBookingDate);
    }

    private void setupDatePicker() {
        updateDateLabel();

        View cardDate = findViewById(R.id.cardBookingDate);
        View.OnClickListener openCalendarDropdown = anchorView -> {
            if (cardDate == null) return;

            View popupView = LayoutInflater.from(BookingActivity.this)
                    .inflate(R.layout.popup_calendar_dropdown, null, false);

            PopupWindow popupWindow = new PopupWindow(
                    popupView,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    true
            );
            popupWindow.setElevation(12f);
            popupWindow.setOutsideTouchable(true);
            popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

            DatePicker datePicker = popupView.findViewById(R.id.dpDropdownCalendar);
            Calendar minTomorrow = Calendar.getInstance();
            minTomorrow.add(Calendar.DAY_OF_MONTH, 1);
            minTomorrow.set(Calendar.HOUR_OF_DAY, 0);
            minTomorrow.set(Calendar.MINUTE, 0);
            minTomorrow.set(Calendar.SECOND, 0);
            minTomorrow.set(Calendar.MILLISECOND, 0);

            if (datePicker != null) {
                datePicker.setMinDate(minTomorrow.getTimeInMillis());
                datePicker.init(
                        selectedCalendar.get(Calendar.YEAR),
                        selectedCalendar.get(Calendar.MONTH),
                        selectedCalendar.get(Calendar.DAY_OF_MONTH),
                        (view, year, monthOfYear, dayOfMonth) -> {
                            selectedCalendar.set(Calendar.YEAR, year);
                            selectedCalendar.set(Calendar.MONTH, monthOfYear);
                            selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                            updateDateLabel();
                            loadBookingsForSelectedDate();
                            popupWindow.dismiss();
                        }
                );
            }

            popupView.setPivotX(0f);
            popupView.setPivotY(0f);
            popupView.setScaleY(0.82f);
            popupView.setScaleX(0.96f);
            popupView.setAlpha(0f);

            popupWindow.showAsDropDown(cardDate, 0, 6);

            popupView.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        };

        if (cardDate != null) {
            cardDate.setOnClickListener(openCalendarDropdown);
        }
    }

    private void updateDateLabel() {
        SimpleDateFormat displayFmt = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String label = displayFmt.format(selectedCalendar.getTime());
        selectedDateFormatted = isoFmt.format(selectedCalendar.getTime());
        if (tvBookingDate != null) {
            tvBookingDate.setText(label);
        }
    }

    private void setupGreeting() {
        if (tvGreeting != null) {
            tvGreeting.setText("Hello, " + currentFullName + "!");
        }
        if (etBorrowerName != null && !TextUtils.isEmpty(currentFullName)) {
            etBorrowerName.setText(currentFullName);
        }
    }

    private void setupFacilities() {
        facilityAdapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_dropdown_item,
                availableFacilities
        );
        facilityAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spFacility.setAdapter(facilityAdapter);
        showFacilityPlaceholder("Checking availability...");
    }

    private void loadBookingsForSelectedDate() {
        final int token = ++fetchToken;
        isLoadingFacilities = true;
        loadFacilitiesFailed = false;
        showFacilityPlaceholder("Checking availability...");

        firestoreHelper.getBookingsByDate(selectedDateFormatted, new FirestoreHelper.LoadCallback() {
            @Override
            public void onSuccess(List<BookingItem> bookings) {
                if (token != fetchToken) return;
                bookingsForSelectedDate.clear();
                if (bookings != null) {
                    bookingsForSelectedDate.addAll(bookings);
                }
                isLoadingFacilities = false;
                loadFacilitiesFailed = false;
                filterAvailableFacilities();
            }

            @Override
            public void onFailure(Exception e) {
                if (token != fetchToken) return;
                isLoadingFacilities = false;
                loadFacilitiesFailed = true;
                showFacilityPlaceholder("Failed to load rooms (tap to retry)");
                Toast.makeText(BookingActivity.this,
                        "Failed to check availability: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterAvailableFacilities() {
        if (isLoadingFacilities || loadFacilitiesFailed || facilityAdapter == null) return;

        int newStart = parseTimeToMinutes(getSelectedStartTime());
        int newEnd = Math.min(MAX_DAY_MINUTES, newStart + getEffectiveDuration());

        Set<String> bookedRooms = new HashSet<>();
        for (BookingItem b : bookingsForSelectedDate) {
            if (TextUtils.isEmpty(b.getFacility())
                    || TextUtils.isEmpty(b.getStartTime())
                    || TextUtils.isEmpty(b.getEndTime())) {
                continue;
            }
            if ("Cancelled".equalsIgnoreCase(b.getStatus())
                    || "Rejected".equalsIgnoreCase(b.getStatus())) {
                continue;
            }
            int exStart = parseTimeToMinutes(b.getStartTime());
            int exEnd = parseTimeToMinutes(b.getEndTime());
            if (newStart < exEnd && newEnd > exStart) {
                bookedRooms.add(b.getFacility().trim().toLowerCase(Locale.ROOT));
            }
        }

        List<String> freeRooms = new ArrayList<>();
        for (String room : ALL_FACILITIES) {
            if (!bookedRooms.contains(room.toLowerCase(Locale.ROOT))) {
                freeRooms.add(room);
            }
        }

        if (freeRooms.isEmpty()) {
            showFacilityPlaceholder("No rooms available for this time");
            return;
        }

        String previousSelection = (isFacilitySelectable && spFacility != null && spFacility.getSelectedItem() != null)
                ? spFacility.getSelectedItem().toString()
                : null;

        boolean listChanged = !freeRooms.equals(availableFacilities) || !isFacilitySelectable;
        if (listChanged) {
            availableFacilities.clear();
            availableFacilities.addAll(freeRooms);
            isFacilitySelectable = true;
            facilityAdapter.notifyDataSetChanged();
        }

        if (spFacility != null) {
            spFacility.setEnabled(true);
            int targetIdx = previousSelection != null ? availableFacilities.indexOf(previousSelection) : 0;
            if (targetIdx < 0) targetIdx = 0;
            if (listChanged || spFacility.getSelectedItemPosition() != targetIdx) {
                spFacility.setSelection(targetIdx);
            }
        }
        if (btnSubmitBooking != null) {
            btnSubmitBooking.setEnabled(true);
        }
    }

    private void showFacilityPlaceholder(String label) {
        isFacilitySelectable = false;
        if (facilityAdapter != null) {
            availableFacilities.clear();
            availableFacilities.add(label);
            facilityAdapter.notifyDataSetChanged();
        }
        if (spFacility != null) {
            spFacility.setEnabled(false);
        }
        if (btnSubmitBooking != null) {
            btnSubmitBooking.setEnabled(false);
        }
    }

    private int getEffectiveDuration() {
        if ("Half Day".equals(selectedSession)) return HALF_DAY_DURATION;
        if ("Full Day".equals(selectedSession)) return FULL_DAY_DURATION;
        return Math.min(selectedDuration, currentMaxDuration);
    }

    private void setupStartTimeSpinner() {
        startTimeAdapter = new ArrayAdapter<>(
                this,
                R.layout.spinner_dropdown_item,
                activeTimeSlots
        );
        startTimeAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spStartTime.setAdapter(startTimeAdapter);

        spStartTime.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recalculateMaxDurationForSelectedStart();
                updateEndTimePreview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        if (spFacility != null && spStartTime != null) {
            spFacility.post(() -> {
                int targetWidth = spFacility.getWidth();
                if (targetWidth > 0) {
                    spStartTime.setDropDownWidth(targetWidth);
                    int offsetX = (spStartTime.getWidth() - targetWidth) / 2;
                    spStartTime.setDropDownHorizontalOffset(offsetX);
                }
            });
        }
    }

    private void populateSlotsForSession(String session) {
        activeTimeSlots.clear();
        int startMin;
        int endSlotMin;

        if ("Morning".equals(session)) {
            startMin = 7 * 60;
            endSlotMin = 11 * 60 + 45;
        } else if ("Afternoon".equals(session)) {
            startMin = 12 * 60;
            endSlotMin = 16 * 60 + 45;
        } else if ("Evening".equals(session)) {
            startMin = 17 * 60;
            endSlotMin = 20 * 60 + 45;
        } else if ("Half Day".equals(session)) {
            startMin = 7 * 60;
            endSlotMin = 14 * 60;
        } else {
            startMin = 7 * 60;
            endSlotMin = 7 * 60;
        }

        for (int m = startMin; m <= endSlotMin; m += STEP_DURATION) {
            activeTimeSlots.add(formatMinutesToTime(m));
        }

        if (startTimeAdapter != null) {
            startTimeAdapter.notifyDataSetChanged();
        }
        if (spStartTime != null && !activeTimeSlots.isEmpty()) {
            spStartTime.setSelection(0);
        }
    }

    private void recalculateMaxDurationForSelectedStart() {
        if ("Half Day".equals(selectedSession)) {
            currentMaxDuration = HALF_DAY_DURATION;
            selectedDuration = HALF_DAY_DURATION;
            if (sbDuration != null) {
                int maxSteps = (HALF_DAY_DURATION - MIN_DURATION) / STEP_DURATION;
                sbDuration.setMax(maxSteps);
                sbDuration.setProgress(maxSteps);
            }
            updateDurationLabel();
            return;
        }
        if ("Full Day".equals(selectedSession)) {
            currentMaxDuration = FULL_DAY_DURATION;
            selectedDuration = FULL_DAY_DURATION;
            if (sbDuration != null) {
                int maxSteps = (FULL_DAY_DURATION - MIN_DURATION) / STEP_DURATION;
                sbDuration.setMax(maxSteps);
                sbDuration.setProgress(maxSteps);
            }
            updateDurationLabel();
            return;
        }

        int startMins = parseTimeToMinutes(getSelectedStartTime());
        int maxUntilNinePm = Math.max(MIN_DURATION, MAX_DAY_MINUTES - startMins);
        int snappedMax = ((maxUntilNinePm - MIN_DURATION) / STEP_DURATION) * STEP_DURATION + MIN_DURATION;
        currentMaxDuration = Math.max(MIN_DURATION, snappedMax);

        if (sbDuration != null) {
            sbDuration.setMax((currentMaxDuration - MIN_DURATION) / STEP_DURATION);
        }

        if (selectedDuration > currentMaxDuration) {
            setDurationValue(currentMaxDuration);
        } else {
            setDurationValue(selectedDuration);
        }
    }

    private void setupSessionListeners() {
        View.OnClickListener sessionClickListener = v -> {
            int id = v.getId();
            if (id == R.id.rbMorning) {
                selectSession("Morning");
            } else if (id == R.id.rbAfternoon) {
                selectSession("Afternoon");
            } else if (id == R.id.rbEvening) {
                selectSession("Evening");
            } else if (id == R.id.rbHalfDay) {
                selectSession("Half Day");
            } else if (id == R.id.rbFullDay) {
                selectSession("Full Day");
            }
        };

        if (rbMorning != null) rbMorning.setOnClickListener(sessionClickListener);
        if (rbAfternoon != null) rbAfternoon.setOnClickListener(sessionClickListener);
        if (rbEvening != null) rbEvening.setOnClickListener(sessionClickListener);
        if (rbHalfDay != null) rbHalfDay.setOnClickListener(sessionClickListener);
        if (rbFullDay != null) rbFullDay.setOnClickListener(sessionClickListener);
    }

    private void selectSession(String session) {
        selectedSession = session;
        updateSessionStyles(session);
        if (tvSelectedSessionBadge != null) {
            tvSelectedSessionBadge.setText(session);
        }

        populateSlotsForSession(session);

        if ("Morning".equals(session) || "Afternoon".equals(session) || "Evening".equals(session)) {
            setDurationSectionVisible(true, true);
            recalculateMaxDurationForSelectedStart();
            setDurationValue(Math.min(120, currentMaxDuration));
        } else if ("Half Day".equals(session)) {
            setDurationSectionVisible(true, false);
            currentMaxDuration = HALF_DAY_DURATION;
            setDurationValue(HALF_DAY_DURATION);
        } else if ("Full Day".equals(session)) {
            setDurationSectionVisible(true, false);
            currentMaxDuration = FULL_DAY_DURATION;
            setDurationValue(FULL_DAY_DURATION);
        }

        updateEndTimePreview();
    }

    private void setDurationSectionVisible(boolean visible, boolean durationEditable) {
        if (layoutDurationSection != null) {
            layoutDurationSection.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        if (sbDuration != null) {
            sbDuration.setEnabled(durationEditable);
        }
        if (btnMinusDuration != null) {
            btnMinusDuration.setEnabled(durationEditable);
        }
        if (btnPlusDuration != null) {
            btnPlusDuration.setEnabled(durationEditable);
        }
        if (spStartTime != null) {
            spStartTime.setEnabled(!"Full Day".equals(selectedSession));
        }
    }

    private void styleSessionRadioButton(RadioButton rb, String title, String subtitle, boolean isSelected) {
        if (rb == null) return;

        rb.setChecked(isSelected);
        rb.setBackgroundResource(isSelected
                ? R.drawable.bg_session_card_selected
                : R.drawable.bg_session_card_unselected);

        String fullText = title + "\n" + subtitle;
        SpannableString spannable = new SpannableString(fullText);

        int titleColor = isSelected ? Color.parseColor("#2563EB") : Color.parseColor("#1E293B");
        int subtitleColor = Color.parseColor("#64748B");

        spannable.setSpan(new ForegroundColorSpan(titleColor), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannable.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        int subStart = title.length() + 1;
        spannable.setSpan(new ForegroundColorSpan(subtitleColor), subStart, fullText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        rb.setText(spannable);
    }

    private void updateSessionStyles(String activeSession) {
        styleSessionRadioButton(rbMorning, "Morning", "07:00–12:00", "Morning".equals(activeSession));
        styleSessionRadioButton(rbAfternoon, "Afternoon", "12:00–17:00", "Afternoon".equals(activeSession));
        styleSessionRadioButton(rbEvening, "Evening", "17:00–21:00", "Evening".equals(activeSession));
        styleSessionRadioButton(rbHalfDay, "Half Day", "07:00–14:00 · 420 min", "Half Day".equals(activeSession));
        styleSessionRadioButton(rbFullDay, "Full Day", "07:00–21:00 · 840 min", "Full Day".equals(activeSession));
    }

    private void setupDurationControls() {
        if (sbDuration != null) {
            sbDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if ("Half Day".equals(selectedSession)) {
                        selectedDuration = HALF_DAY_DURATION;
                    } else if ("Full Day".equals(selectedSession)) {
                        selectedDuration = FULL_DAY_DURATION;
                    } else {
                        int candidate = MIN_DURATION + (progress * STEP_DURATION);
                        selectedDuration = Math.min(candidate, currentMaxDuration);
                    }
                    updateDurationLabel();
                    updateEndTimePreview();
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
        }

        if (btnMinusDuration != null) {
            btnMinusDuration.setOnClickListener(v -> {
                if (!"Half Day".equals(selectedSession) && !"Full Day".equals(selectedSession)) {
                    setDurationValue(selectedDuration - STEP_DURATION);
                }
            });
        }

        if (btnPlusDuration != null) {
            btnPlusDuration.setOnClickListener(v -> {
                if (!"Half Day".equals(selectedSession) && !"Full Day".equals(selectedSession)) {
                    setDurationValue(selectedDuration + STEP_DURATION);
                }
            });
        }
    }

    private void setDurationValue(int duration) {
        if ("Half Day".equals(selectedSession)) {
            selectedDuration = HALF_DAY_DURATION;
            if (sbDuration != null) {
                int maxSteps = (HALF_DAY_DURATION - MIN_DURATION) / STEP_DURATION;
                sbDuration.setMax(maxSteps);
                sbDuration.setProgress(maxSteps);
            }
            updateDurationLabel();
            updateEndTimePreview();
            return;
        }
        if ("Full Day".equals(selectedSession)) {
            selectedDuration = FULL_DAY_DURATION;
            if (sbDuration != null) {
                int maxSteps = (FULL_DAY_DURATION - MIN_DURATION) / STEP_DURATION;
                sbDuration.setMax(maxSteps);
                sbDuration.setProgress(maxSteps);
            }
            updateDurationLabel();
            updateEndTimePreview();
            return;
        }

        int upperBound = currentMaxDuration;
        int clamped = Math.max(MIN_DURATION, Math.min(upperBound, duration));
        int snapped = Math.round((float) (clamped - MIN_DURATION) / STEP_DURATION) * STEP_DURATION + MIN_DURATION;
        selectedDuration = Math.max(MIN_DURATION, Math.min(upperBound, snapped));

        if (sbDuration != null) {
            sbDuration.setMax(Math.max(0, (upperBound - MIN_DURATION) / STEP_DURATION));
            sbDuration.setProgress((selectedDuration - MIN_DURATION) / STEP_DURATION);
        }

        updateDurationLabel();
        updateEndTimePreview();
    }

    private void updateDurationLabel() {
        if (tvDurationValue != null) {
            tvDurationValue.setText(selectedDuration + " min");
        }
    }

    private String getSelectedStartTime() {
        if ("Full Day".equals(selectedSession)) {
            return "07:00";
        }
        Object item = spStartTime != null ? spStartTime.getSelectedItem() : null;
        return item != null ? item.toString() : "07:00";
    }

    private String calculateEndTime(String startTime, int durationMinutes) {
        int startMins = parseTimeToMinutes(startTime);
        int endMins = Math.min(MAX_DAY_MINUTES, startMins + durationMinutes);
        return formatMinutesToTime(endMins);
    }

    private void updateEndTimePreview() {
        if (tvEndTimePreview != null) {
            String start = getSelectedStartTime();
            String end = calculateEndTime(start, selectedDuration);
            tvEndTimePreview.setText(end);
        }
        filterAvailableFacilities();
    }

    private int parseTimeToMinutes(String hhmm) {
        try {
            String[] parts = hhmm.split(":");
            int h = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]);
            return h * 60 + m;
        } catch (Exception e) {
            return 7 * 60;
        }
    }

    private String formatMinutesToTime(int totalMinutes) {
        int wrapped = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60);
        int h = wrapped / 60;
        int m = wrapped % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", h, m);
    }

    private void setupActions() {
        View cardFacility = findViewById(R.id.cardFacility);
        if (cardFacility != null && spFacility != null) {
            cardFacility.setOnClickListener(v -> {
                if (spFacility.isEnabled()) {
                    spFacility.performClick();
                } else if (loadFacilitiesFailed) {
                    loadBookingsForSelectedDate();
                }
            });
        }

        View cardStartTime = findViewById(R.id.cardStartTime);
        if (cardStartTime != null && spStartTime != null) {
            cardStartTime.setOnClickListener(v -> {
                if (spStartTime.isEnabled()) {
                    spStartTime.performClick();
                }
            });
        }

        if (btnSubmitBooking != null) {
            btnSubmitBooking.setOnClickListener(v -> validateAndSubmitBooking());
        }

        if (btnViewHistory != null) {
            btnViewHistory.setOnClickListener(v -> {
                Intent intent = new Intent(BookingActivity.this, HistoryActivity.class);
                intent.putExtra(MainActivity.KEY_FULL_NAME, currentFullName);
                intent.putExtra(MainActivity.KEY_USERNAME, currentUsername);
                startActivity(intent);
            });
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> showLogoutConfirmDialog());
        }
    }

    private void validateAndSubmitBooking() {
        if (!isFacilitySelectable) {
            Toast.makeText(this, "No available facility for the selected time.", Toast.LENGTH_SHORT).show();
            return;
        }

        String borrowerName = etBorrowerName != null ? etBorrowerName.getText().toString().trim() : "";
        if (TextUtils.isEmpty(borrowerName)) {
            borrowerName = currentFullName;
        }
        String purpose = etPurpose != null ? etPurpose.getText().toString().trim() : "";
        String facility = spFacility != null && spFacility.getSelectedItem() != null
                ? spFacility.getSelectedItem().toString()
                : "";

        if (TextUtils.isEmpty(borrowerName)) {
            if (etBorrowerName != null) {
                etBorrowerName.setError("Borrower name is required");
                etBorrowerName.requestFocus();
            }
            Toast.makeText(this, "Please enter borrower name.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(purpose)) {
            if (etPurpose != null) {
                etPurpose.setError("Purpose is required");
                etPurpose.requestFocus();
            }
            Toast.makeText(this, "Please enter booking purpose.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(facility)) {
            Toast.makeText(this, "Please select an available facility.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (cbTerms != null && !cbTerms.isChecked()) {
            Toast.makeText(this, "Please agree to the campus facility terms first.", Toast.LENGTH_SHORT).show();
            return;
        }

        String startTime = getSelectedStartTime();
        int durationToSave = getEffectiveDuration();
        String endTime = calculateEndTime(startTime, durationToSave);

        BookingItem item = new BookingItem();
        item.setBorrowerName(borrowerName);
        item.setPurpose(purpose);
        item.setFacility(facility);
        item.setBookingDate(selectedDateFormatted);
        item.setTimeSession(selectedSession);
        item.setStartTime(startTime);
        item.setEndTime(endTime);
        item.setDurationMinutes(durationToSave);
        item.setStatus("Pending");

        btnSubmitBooking.setEnabled(false);
        btnSubmitBooking.setText("Submitting Booking...");

        firestoreHelper.saveBooking(item, new FirestoreHelper.SaveCallback() {
            @Override
            public void onSuccess(String documentId) {
                btnSubmitBooking.setEnabled(true);
                btnSubmitBooking.setText("Submit Booking  →");

                Intent intent = new Intent(BookingActivity.this, BookingResult.class);
                intent.putExtra(BookingResult.EXTRA_BORROWER, item.getBorrowerName());
                intent.putExtra(BookingResult.EXTRA_PURPOSE, item.getPurpose());
                intent.putExtra(BookingResult.EXTRA_FACILITY, item.getFacility());
                intent.putExtra(BookingResult.EXTRA_DATE, item.getBookingDate());
                intent.putExtra(BookingResult.EXTRA_SESSION, item.getTimeSession());
                intent.putExtra(BookingResult.EXTRA_START_TIME, item.getStartTime());
                intent.putExtra(BookingResult.EXTRA_END_TIME, item.getEndTime());
                intent.putExtra(BookingResult.EXTRA_DURATION, item.getDurationMinutes());
                intent.putExtra(BookingResult.EXTRA_STATUS, item.getStatus());
                startActivity(intent);
            }

            @Override
            public void onFailure(Exception e) {
                btnSubmitBooking.setText("Submit Booking  →");

                String msg = e.getMessage() != null ? e.getMessage() : "Failed to save booking.";
                if (msg.contains("Time slot conflict")) {
                    Toast.makeText(BookingActivity.this,
                            msg + ". Available rooms refreshed.",
                            Toast.LENGTH_LONG).show();
                    loadBookingsForSelectedDate();
                } else {
                    btnSubmitBooking.setEnabled(true);
                    Toast.makeText(BookingActivity.this, msg, Toast.LENGTH_LONG).show();
                }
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

                Intent intent = new Intent(BookingActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }

        dialog.show();
    }
}