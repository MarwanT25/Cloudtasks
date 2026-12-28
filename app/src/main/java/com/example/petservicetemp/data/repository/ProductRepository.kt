package com.example.petservicetemp.data.repository

import android.util.Log
import com.example.petservicetemp.FirebaseConfig
import com.example.petservicetemp.data.model.Product
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ProductRepository {

    private val db = FirebaseConfig.getDatabase()
    private val productsRef = db.getReference("products")

    fun getProductsStream(): Flow<List<Product>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(Product::class.java)?.copy(id = child.key ?: "")
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Products stream cancelled: ${error.message}")
            }
        }
        productsRef.addValueEventListener(listener)
        awaitClose { productsRef.removeEventListener(listener) }
    }

    fun addProduct(product: Product, onComplete: (Boolean, String?) -> Unit) {
        val ref = productsRef.push()
        val id = ref.key ?: run {
            onComplete(false, "Failed to generate product ID")
            return
        }
        val withId = product.copy(id = id)
        ref.setValue(withId)
            .addOnSuccessListener { onComplete(true, null) }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to add product", e)
                onComplete(false, e.message ?: "Failed to save product")
            }
    }

    companion object {
        private const val TAG = "ProductRepository"
    }
}
