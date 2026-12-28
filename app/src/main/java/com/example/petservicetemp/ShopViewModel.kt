package com.example.petservicetemp

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.petservicetemp.data.model.Product
import com.example.petservicetemp.data.repository.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ShopViewModel : ViewModel() {

    private val repository = ProductRepository()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var productsJob: Job? = null

    init {
        refreshProducts()
    }

    fun refreshProducts() {
        productsJob?.cancel()
        productsJob = viewModelScope.launch {
            repository.getProductsStream().collect { list ->
                _products.value = list
            }
        }
    }

    fun addProduct(
        context: Context,
        name: String,
        price: Double,
        description: String,
        imageUri: Uri?,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (_isSaving.value) return
        _isSaving.value = true

        fun saveRecord(imageUrl: String) {
            val product = Product(
                name = name.trim(),
                price = price,
                description = description.trim(),
                imageUrl = imageUrl,
                inStock = true
            )
            repository.addProduct(product) { success, error ->
                _isSaving.value = false
                onResult(success, error)
            }
        }

        val storage = ImageStorageRegistry.provider
        if (imageUri != null && storage !== UnconfiguredImageStorageProvider) {
            storage.uploadImage(
                context = context,
                imageUri = imageUri,
                folder = "product_images",
                onSuccess = { url -> saveRecord(url) },
                onFailure = { err ->
                    _isSaving.value = false
                    onResult(false, err)
                }
            )
        } else {
            saveRecord("")
        }
    }
}
