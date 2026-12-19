package com.example.campusfacilitybooking;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FirestoreHelper {
    private static final String COLLECTION_BOOKINGS = "bookings";
    private static final String COLLECTION_USERS = "users";
    private final FirebaseFirestore db;

    public interface SaveCallback {
        void onSuccess(String documentId);
        void onFailure(Exception e);
    }

    public interface LoadCallback {
        void onSuccess(List<BookingItem> bookings);
        void onFailure(Exception e);
    }

    public interface UpdateCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface DeleteCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface AuthCallback {
        void onSuccess(String fullName);
        void onFailure(Exception e);
    }

    public FirestoreHelper() {
        this.db = FirebaseFirestore.getInstance();
    }

    public void registerUser(@NonNull String fullName, @NonNull String studentId,
                             @NonNull String email, @NonNull String password,
                             @NonNull AuthCallback callback) {
        String idKey = studentId.trim();
        String emailKey = email.trim().toLowerCase(Locale.ROOT);
        DocumentReference userRef = db.collection(COLLECTION_USERS).document(idKey);

        userRef.get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                callback.onFailure(new Exception("Student ID is already registered. Please log in."));
                return;
            }

            db.collection(COLLECTION_USERS)
                    .whereEqualTo("email", emailKey)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (!snapshot.isEmpty()) {
                            callback.onFailure(new Exception("Email is already registered. Please log in."));
                            return;
                        }

                        Map<String, Object> userData = new HashMap<>();
                        userData.put("fullName", fullName.trim());
                        userData.put("studentId", idKey);
                        userData.put("email", emailKey);
                        userData.put("password", password);

                        userRef.set(userData)
                                .addOnSuccessListener(unused -> callback.onSuccess(fullName.trim()))
                                .addOnFailureListener(callback::onFailure);
                    })
                    .addOnFailureListener(callback::onFailure);
        }).addOnFailureListener(callback::onFailure);
    }

    public void loginUser(@NonNull String identifier, @NonNull String password,
                          @NonNull AuthCallback callback) {
        String raw = identifier.trim();

        if (raw.matches("^\\d{12}$")) {
            db.collection(COLLECTION_USERS).document(raw).get()
                    .addOnSuccessListener(doc -> {
                        if (!doc.exists()) {
                            callback.onFailure(new Exception("Account not found. Please register first."));
                            return;
                        }
                        verifyUserDoc(doc, password, raw, callback);
                    })
                    .addOnFailureListener(callback::onFailure);
        } else {
            String emailKey = raw.toLowerCase(Locale.ROOT);
            db.collection(COLLECTION_USERS)
                    .whereEqualTo("email", emailKey)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.isEmpty()) {
                            callback.onFailure(new Exception("Account not found. Please register first."));
                            return;
                        }
                        verifyUserDoc(snapshot.getDocuments().get(0), password, emailKey, callback);
                    })
                    .addOnFailureListener(callback::onFailure);
        }
    }

    private void verifyUserDoc(DocumentSnapshot doc, String password,
                               String fallbackName, AuthCallback callback) {
        String savedPass = doc.getString("password");
        if (savedPass == null || !savedPass.equals(password)) {
            callback.onFailure(new Exception("Incorrect password."));
            return;
        }
        String fullName = doc.getString("fullName");
        callback.onSuccess(fullName != null ? fullName : fallbackName);
    }

    public void saveBooking(@NonNull BookingItem item, @NonNull SaveCallback callback) {
        int newStart = toMinutes(item.getStartTime());
        int newEnd = toMinutes(item.getEndTime());
        String targetDate = item.getBookingDate() != null ? item.getBookingDate() : "";

        db.collection(COLLECTION_BOOKINGS)
                .whereEqualTo("facility", item.getFacility())
                .get()
                .addOnSuccessListener(snapshot -> {
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        BookingItem existing = doc.toObject(BookingItem.class);
                        if (existing != null
                                && existing.getStartTime() != null
                                && existing.getEndTime() != null
                                && !"Cancelled".equalsIgnoreCase(existing.getStatus())
                                && !"Rejected".equalsIgnoreCase(existing.getStatus())) {
                            String exDate = existing.getBookingDate() != null ? existing.getBookingDate() : "";
                            boolean sameDate = targetDate.isEmpty() || exDate.isEmpty() || targetDate.equals(exDate);
                            if (sameDate) {
                                int exStart = toMinutes(existing.getStartTime());
                                int exEnd = toMinutes(existing.getEndTime());
                                if (newStart < exEnd && newEnd > exStart) {
                                    callback.onFailure(new Exception(
                                            "Time slot conflict! " + item.getFacility()
                                                    + " is already booked from " + existing.getStartTime()
                                                    + " to " + existing.getEndTime()
                                    ));
                                    return;
                                }
                            }
                        }
                    }

                    DocumentReference docRef = db.collection(COLLECTION_BOOKINGS).document();
                    item.setId(docRef.getId());
                    docRef.set(item)
                            .addOnSuccessListener(unused -> callback.onSuccess(docRef.getId()))
                            .addOnFailureListener(callback::onFailure);
                })
                .addOnFailureListener(callback::onFailure);
    }

    public void getBookings(@NonNull LoadCallback callback) {
        db.collection(COLLECTION_BOOKINGS)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<BookingItem> list = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        BookingItem item = doc.toObject(BookingItem.class);
                        if (item != null) {
                            if (item.getId() == null || item.getId().isEmpty()) {
                                item.setId(doc.getId());
                            }
                            list.add(item);
                        }
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(callback::onFailure);
    }

    public void getBookingsByDate(@NonNull String bookingDate, @NonNull LoadCallback callback) {
        db.collection(COLLECTION_BOOKINGS)
                .whereEqualTo("bookingDate", bookingDate)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<BookingItem> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        BookingItem item = doc.toObject(BookingItem.class);
                        if (item != null) {
                            if (item.getId() == null || item.getId().isEmpty()) {
                                item.setId(doc.getId());
                            }
                            list.add(item);
                        }
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(callback::onFailure);
    }

    public void updateBookingStatus(@NonNull String bookingId, @NonNull String newStatus,
                                    @NonNull UpdateCallback callback) {
        db.collection(COLLECTION_BOOKINGS)
                .document(bookingId)
                .update("status", newStatus)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    public void deleteBooking(@NonNull String bookingId, @NonNull DeleteCallback callback) {
        db.collection(COLLECTION_BOOKINGS)
                .document(bookingId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }

    private int toMinutes(String time) {
        if (time == null || !time.contains(":")) return 0;
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    public void loginAdmin(@NonNull String username, @NonNull String password,
                           @NonNull AuthCallback callback) {
        String key = username.trim().toLowerCase(Locale.ROOT);
        boolean isDefaultAdminEmail = "admin@president.ac.id".equals(key);
        boolean isDefaultAdminId = "admin".equals(key) || isDefaultAdminEmail;

        db.collection(COLLECTION_USERS).document(key).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        verifyAdminDoc(doc, password, callback);
                        return;
                    }

                    if (isDefaultAdminEmail) {
                        db.collection(COLLECTION_USERS)
                                .whereEqualTo("email", key)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(snapshot -> {
                                    if (!snapshot.isEmpty()) {
                                        verifyAdminDoc(snapshot.getDocuments().get(0), password, callback);
                                    } else if ("admin123".equals(password)) {
                                        callback.onSuccess("Facility Admin");
                                    } else {
                                        callback.onFailure(new Exception("Admin account not found or invalid credentials."));
                                    }
                                })
                                .addOnFailureListener(callback::onFailure);
                        return;
                    }

                    if (isDefaultAdminId && "admin123".equals(password)) {
                        callback.onSuccess("Facility Admin");
                    } else {
                        callback.onFailure(new Exception("Admin account not found or invalid credentials."));
                    }
                })
                .addOnFailureListener(callback::onFailure);
    }

    private void verifyAdminDoc(DocumentSnapshot doc, String password, AuthCallback callback) {
        String role = doc.getString("role");
        String savedPass = doc.getString("password");
        if (!"admin".equalsIgnoreCase(role)) {
            callback.onFailure(new Exception("Account does not have admin privileges."));
            return;
        }
        if (savedPass == null || !savedPass.equals(password)) {
            callback.onFailure(new Exception("Incorrect admin password."));
            return;
        }
        String fullName = doc.getString("fullName");
        callback.onSuccess(fullName != null && !fullName.trim().isEmpty()
                ? fullName.trim() : "Facility Admin");
    }
}