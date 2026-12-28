package com.example.petservicetemp

import android.util.Log
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage

object FirebaseConfig {
    private const val TAG = "FirebaseConfig"


    const val FALLBACK_RTDB_URL = "https://cocoproject-58e99-default-rtdb.europe-west1.firebasedatabase.app"


    const val USE_STORAGE_EMULATOR = true
    const val STORAGE_EMULATOR_HOST = "10.0.2.2"
    const val STORAGE_EMULATOR_PORT = 9199

    private val storageInstance: FirebaseStorage by lazy {
        FirebaseStorage.getInstance().apply {
            if (USE_STORAGE_EMULATOR) {
                Log.d(TAG, "Using Firebase Storage Emulator at $STORAGE_EMULATOR_HOST:$STORAGE_EMULATOR_PORT")
                useEmulator(STORAGE_EMULATOR_HOST, STORAGE_EMULATOR_PORT)
            }
        }
    }

    fun getDatabase(): FirebaseDatabase {
        return try {
            FirebaseDatabase.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "Default FirebaseDatabase URL missing in google-services.json, using fallback URL", e)
            FirebaseDatabase.getInstance(FALLBACK_RTDB_URL)
        }
    }

    fun getStorage(): FirebaseStorage = storageInstance
}
