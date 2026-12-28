package com.example.petservicetemp

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.storage.StorageMetadata
import java.util.UUID

/**
 * Abstraction for uploading images so the storage backend can be swapped cleanly.
 */
interface ImageStorageProvider {
    fun uploadImage(
        context: Context,
        imageUri: Uri,
        folder: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    )
}

object ImageStorageRegistry {
    @Volatile
    var provider: ImageStorageProvider = FirebaseStorageProvider
}

object UnconfiguredImageStorageProvider : ImageStorageProvider {
    override fun uploadImage(
        context: Context,
        imageUri: Uri,
        folder: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        onFailure("Image storage provider is not configured.")
    }
}

object FirebaseStorageProvider : ImageStorageProvider {
    private const val TAG = "FirebaseStorageProvider"

    override fun uploadImage(
        context: Context,
        imageUri: Uri,
        folder: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val storage = FirebaseConfig.getStorage()
        val mimeType = context.contentResolver.getType(imageUri) ?: "image/jpeg"
        val ext = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            else -> "jpg"
        }
        val filename = "${UUID.randomUUID()}.$ext"
        val ref = storage.reference.child("$folder/$filename")
        val metadata = StorageMetadata.Builder()
            .setContentType(mimeType)
            .build()

        ref.putFile(imageUri, metadata)
            .addOnSuccessListener {
                ref.downloadUrl
                    .addOnSuccessListener { downloadUri ->
                        Log.d(TAG, "Image uploaded: $downloadUri")
                        onSuccess(downloadUri.toString())
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Failed to get download URL", e)
                        onFailure(e.message ?: "Failed to retrieve uploaded image URL")
                    }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Image upload failed", e)
                val hint = if (FirebaseConfig.USE_STORAGE_EMULATOR) {
                    " (Make sure Firebase Storage Emulator is running on port ${FirebaseConfig.STORAGE_EMULATOR_PORT})"
                } else {
                    ""
                }
                onFailure((e.message ?: "Image upload failed") + hint)
            }
    }
}
