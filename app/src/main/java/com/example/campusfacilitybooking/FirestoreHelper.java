package com.example.campusfacilitybooking;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class FirestoreHelper {
    private static final String COLLECTION_BOOKINGS = "bookings";
    private final FirebaseFirestore db;

    public interface SaveCallback {
        void onSuccess(String documentId);
        void onFailure(Exception e);
    }

    public interface LoadCallback {
        void onSuccess(List<BookingItem> bookings);
        void onFailure(Exception e);
    }

    public interface DeleteCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public FirestoreHelper() {
        this.db = FirebaseFirestore.getInstance();
    }

    // 1. Simpan data booking baru
    public void saveBooking(@NonNull BookingItem item, @NonNull SaveCallback callback) {
        DocumentReference docRef = db.collection(COLLECTION_BOOKINGS).document();
        item.setId(docRef.getId());

        docRef.set(item)
                .addOnSuccessListener(unused -> callback.onSuccess(docRef.getId()))
                .addOnFailureListener(callback::onFailure);
    }

    // 2. Ambil semua data booking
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

    // 3. Hapus data booking berdasarkan ID dokumen
    public void deleteBooking(@NonNull String bookingId, @NonNull DeleteCallback callback) {
        db.collection(COLLECTION_BOOKINGS)
                .document(bookingId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }
}
