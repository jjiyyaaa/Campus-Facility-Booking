package com.example.campusfacilitybooking;

public class BookingItem {
    private String id;
    private String borrowerName;
    private String purpose;
    private String facility;
    private String bookingDate;
    private String timeSession;
    private String startTime;
    private String endTime;
    private int durationMinutes;
    private String status;

    public BookingItem() {
    }

    public BookingItem(String id, String borrowerName, String purpose, String facility,
                       String bookingDate, String timeSession, String startTime, String endTime,
                       int durationMinutes) {
        this.id = id;
        this.borrowerName = borrowerName;
        this.purpose = purpose;
        this.facility = facility;
        this.bookingDate = bookingDate;
        this.timeSession = timeSession;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.status = "Pending";
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getFacility() { return facility; }
    public void setFacility(String facility) { this.facility = facility; }

    public String getBookingDate() { return bookingDate; }
    public void setBookingDate(String bookingDate) { this.bookingDate = bookingDate; }

    public String getTimeSession() { return timeSession; }
    public void setTimeSession(String timeSession) { this.timeSession = timeSession; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}