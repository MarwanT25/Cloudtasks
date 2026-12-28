package com.example.petservicetemp

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ClinicRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseConfig.getDatabase()
    private val clinicsRef = db.getReference("clinics")
    private val reviewsRef = db.getReference("reviews")

    fun signUpClinic(
        email: String,
        password: String,
        clinic: Clinic,
        onComplete: (Boolean, Clinic?, String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onComplete(false, null, "Failed to create authentication account")
                    return@addOnSuccessListener
                }
                val clinicWithId = clinic.copy(id = uid, email = email.trim())
                clinicsRef.child(uid).setValue(clinicWithId)
                    .addOnSuccessListener {
                        onComplete(true, clinicWithId, null)
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Failed to save clinic profile", e)
                        result.user?.delete()
                        onComplete(false, null, e.message ?: "Failed to save clinic")
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Clinic sign-up failed", e)
                onComplete(false, null, e.message ?: "Sign-up failed")
            }
    }

    fun loginClinic(
        email: String,
        password: String,
        onResult: (Boolean, Clinic?, String?) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onResult(false, null, "Authentication failed")
                    return@addOnSuccessListener
                }
                getClinicById(uid) { clinic ->
                    if (clinic != null) {
                        onResult(true, clinic, null)
                    } else {
                        auth.signOut()
                        onResult(false, null, "No clinic account found for this email")
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Clinic login failed", e)
                onResult(false, null, e.message ?: "Invalid email or password")
            }
    }

    fun getClinicById(clinicId: String, onResult: (Clinic?) -> Unit) {
        clinicsRef.child(clinicId).get()
            .addOnSuccessListener { snapshot ->
                val clinic = snapshot.getValue(Clinic::class.java)
                onResult(clinic?.copy(id = snapshot.key ?: clinicId))
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to fetch clinic $clinicId", e)
                onResult(null)
            }
    }

    fun updateClinic(clinic: Clinic, onComplete: (Boolean, String?) -> Unit) {
        if (clinic.id.isBlank()) {
            onComplete(false, "Missing clinic ID")
            return
        }
        clinicsRef.child(clinic.id).setValue(clinic)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to update clinic", e)
                onComplete(false, e.message ?: "Failed to update clinic")
            }
    }

    fun getClinicsStream(): Flow<List<Clinic>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(Clinic::class.java)?.copy(id = child.key ?: "")
                }.sortedByDescending { it.rating }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Clinics stream cancelled: ${error.message}")
            }
        }
        clinicsRef.addValueEventListener(listener)
        awaitClose { clinicsRef.removeEventListener(listener) }
    }

    fun getReviewsStream(clinicId: String): Flow<List<Review>> = callbackFlow {
        val ref = reviewsRef.child(clinicId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(Review::class.java)?.copy(id = child.key ?: "")
                }.sortedByDescending { it.timestamp }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Reviews stream cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun addReview(review: Review, onComplete: (Boolean, String?) -> Unit) {
        if (review.clinicId.isBlank()) {
            onComplete(false, "Missing clinic ID")
            return
        }
        val ref = reviewsRef.child(review.clinicId).push()
        val key = ref.key ?: run {
            onComplete(false, "Failed to generate review ID")
            return
        }
        val reviewWithId = review.copy(id = key)
        ref.setValue(reviewWithId)
            .addOnSuccessListener {
                // Recompute clinic review count and average rating
                reviewsRef.child(review.clinicId).get().addOnSuccessListener { snap ->
                    val all = snap.children.mapNotNull { it.getValue(Review::class.java) }
                    val avg = if (all.isNotEmpty()) all.map { it.rating }.average() else 0.0
                    val updates = mapOf<String, Any>(
                        "reviews" to all.size,
                        "rating" to (Math.round(avg * 10.0) / 10.0)
                    )
                    clinicsRef.child(review.clinicId).updateChildren(updates)
                }
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to add review", e)
                onComplete(false, e.message ?: "Failed to add review")
            }
    }

    fun getCurrentAuthUid(): String? = auth.currentUser?.uid

    fun logout() {
        auth.signOut()
    }

    companion object {
        private const val TAG = "ClinicRepository"
    }
}
