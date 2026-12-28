package com.example.petservicetemp

import android.util.Log
import com.google.firebase.auth.FirebaseAuth

class UserRepository {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseConfig.getDatabase()
    private val usersRef = db.getReference("users")

    fun signUpUser(
        email: String,
        password: String,
        user: User,
        onComplete: (Boolean, User?, String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onComplete(false, null, "Failed to create authentication account")
                    return@addOnSuccessListener
                }
                val userWithId = user.copy(id = uid, email = email.trim())
                usersRef.child(uid).setValue(userWithId)
                    .addOnSuccessListener {
                        onComplete(true, userWithId, null)
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Failed to save user profile", e)
                        result.user?.delete()
                        onComplete(false, null, e.message ?: "Failed to save user")
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "User sign-up failed", e)
                onComplete(false, null, e.message ?: "Sign-up failed")
            }
    }

    fun loginUser(
        email: String,
        password: String,
        onResult: (Boolean, User?, String?) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onResult(false, null, "Authentication failed")
                    return@addOnSuccessListener
                }
                getUserById(uid) { user ->
                    if (user != null) {
                        onResult(true, user, null)
                    } else {
                        auth.signOut()
                        onResult(false, null, "No user account found for this email")
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "User login failed", e)
                onResult(false, null, e.message ?: "Invalid email or password")
            }
    }

    fun getUserById(userId: String, onResult: (User?) -> Unit) {
        usersRef.child(userId).get()
            .addOnSuccessListener { snapshot ->
                val user = snapshot.getValue(User::class.java)
                onResult(user?.copy(id = snapshot.key ?: userId))
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to fetch user $userId", e)
                onResult(null)
            }
    }

    fun updateUser(user: User, onComplete: (Boolean, String?) -> Unit) {
        if (user.id.isBlank()) {
            onComplete(false, "Missing user ID")
            return
        }
        usersRef.child(user.id).setValue(user)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to update user", e)
                onComplete(false, e.message ?: "Failed to update profile")
            }
    }

    fun getCurrentAuthUid(): String? = auth.currentUser?.uid

    fun logout() {
        auth.signOut()
    }

    companion object {
        private const val TAG = "UserRepository"
    }
}
