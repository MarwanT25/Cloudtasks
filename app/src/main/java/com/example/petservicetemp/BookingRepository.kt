package com.example.petservicetemp

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BookingRepository {

    private val db = FirebaseConfig.getDatabase()
    private val bookingsRef = db.getReference("bookings")

    fun createBooking(booking: Booking, onComplete: (Boolean, String?) -> Unit) {
        val ref = bookingsRef.push()
        val id = ref.key ?: run {
            onComplete(false, "Failed to generate booking ID")
            return
        }
        val withId = booking.copy(id = id)
        ref.setValue(withId)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to create booking", e)
                onComplete(false, e.message ?: "Failed to save booking")
            }
    }

    fun getUserBookingsStream(userId: String): Flow<List<Booking>> = callbackFlow {
        val query = bookingsRef.orderByChild("userId").equalTo(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(Booking::class.java)?.copy(id = child.key ?: "")
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "User bookings stream cancelled: ${error.message}")
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    fun getClinicBookingsStream(clinicId: String): Flow<List<Booking>> = callbackFlow {
        val query = bookingsRef.orderByChild("clinicId").equalTo(clinicId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(Booking::class.java)?.copy(id = child.key ?: "")
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Clinic bookings stream cancelled: ${error.message}")
            }
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    fun updateBookingStatus(
        bookingId: String,
        newStatus: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        bookingsRef.child(bookingId).child("status").setValue(newStatus)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to update booking status", e)
                onComplete(false, e.message ?: "Failed to update status")
            }
    }

    companion object {
        private const val TAG = "BookingRepository"
    }
}
