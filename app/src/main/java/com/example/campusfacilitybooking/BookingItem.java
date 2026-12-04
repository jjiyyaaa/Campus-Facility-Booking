package com.example.campusfacilitybooking;

public class BookingItem {
    private String id;
    private String borrowerName;
    private String purpose;
    private String facility;
    private String timeSession;
    private int durationHours;
    private boolean termsAccepted;
    private String status;

    public BookingItem() {
    }

    public BookingItem(String id, String borrowerName, String purpose, String facility, String timeSession, int durationHours) {
        this.id = id;
        this.borrowerName = borrowerName;
        this.purpose = purpose;
        this.facility = facility;
        this.timeSession = timeSession;
        this.durationHours = durationHours;
        this.termsAccepted = true;
        this.status = "Pending";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBorrowerName() {
        return borrowerName;
    }

    public void setBorrowerName(String borrowerName) {
        this.borrowerName = borrowerName;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public String getFacility() {
        return facility;
    }

    public void setFacility(String facility) {
        this.facility = facility;
    }

    public String getTimeSession() {
        return timeSession;
    }

    public void setTimeSession(String timeSession) {
        this.timeSession = timeSession;
    }

    public int getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(int durationHours) {
        this.durationHours = durationHours;
    }

    public boolean isTermsAccepted() {
        return termsAccepted;
    }

    public void setTermsAccepted(boolean termsAccepted) {
        this.termsAccepted = termsAccepted;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}