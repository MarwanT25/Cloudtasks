package com.example.petservicetemp

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UserViewModel : ViewModel() {

    private val repository = UserRepository()
    private val bookingRepository = BookingRepository()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _userBookings = MutableStateFlow<List<Booking>>(emptyList())
    val userBookings: StateFlow<List<Booking>> = _userBookings.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var bookingsJob: Job? = null

    private fun observeUserBookings(userId: String) {
        bookingsJob?.cancel()
        bookingsJob = viewModelScope.launch {
            bookingRepository.getUserBookingsStream(userId).collect { list ->
                _userBookings.value = list
            }
        }
    }

    fun signUpUser(
        context: Context,
        name: String,
        email: String,
        phone: String,
        password: String,
        pets: List<PetFormItem>,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (_isLoading.value) return
        _isLoading.value = true

        val storage = ImageStorageRegistry.provider
        val petInfos = MutableList(pets.size) { index ->
            PetInfo(petType = pets[index].petType.trim(), imageUrl = "")
        }

        fun finishSignUp() {
            val user = User(
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                pets = petInfos,
                favoriteClinics = emptyList()
            )
            repository.signUpUser(email, password, user) { success, savedUser, error ->
                _isLoading.value = false
                if (success && savedUser != null) {
                    _currentUser.value = savedUser
                    observeUserBookings(savedUser.id)
                    onResult(true, null)
                } else {
                    onResult(false, error ?: "Failed to register user")
                }
            }
        }

        val indicesToUpload = if (storage !== UnconfiguredImageStorageProvider) {
            pets.indices.filter { pets[it].imageUri != null }
        } else {
            emptyList()
        }

        if (indicesToUpload.isEmpty()) {
            finishSignUp()
            return
        }

        var remaining = indicesToUpload.size
        var failed = false
        indicesToUpload.forEach { idx ->
            val uri = pets[idx].imageUri!!
            storage.uploadImage(
                context = context,
                imageUri = uri,
                folder = "pet_images",
                onSuccess = { url ->
                    if (failed) return@uploadImage
                    petInfos[idx] = petInfos[idx].copy(imageUrl = url)
                    remaining--
                    if (remaining == 0) finishSignUp()
                },
                onFailure = { err ->
                    if (failed) return@uploadImage
                    failed = true
                    _isLoading.value = false
                    onResult(false, err)
                }
            )
        }
    }

    fun loginUser(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (_isLoading.value) return
        _isLoading.value = true
        repository.loginUser(email, password) { success, user, error ->
            _isLoading.value = false
            if (success && user != null) {
                _currentUser.value = user
                observeUserBookings(user.id)
                onResult(true, null)
            } else {
                onResult(false, error ?: "Invalid email or password")
            }
        }
    }

    fun updateProfile(
        name: String,
        phone: String,
        email: String,
        pets: List<PetInfo>,
        onResult: (Boolean, String?) -> Unit
    ) {
        val current = _currentUser.value ?: run {
            onResult(false, "No user logged in")
            return
        }
        val updated = current.copy(
            name = name.trim(),
            phone = phone.trim(),
            email = email.trim(),
            pets = pets
        )
        repository.updateUser(updated) { success, error ->
            if (success) {
                _currentUser.value = updated
            }
            onResult(success, error)
        }
    }

    fun toggleFavoriteClinic(clinicId: String) {
        val current = _currentUser.value ?: return
        val updatedFavorites = if (current.favoriteClinics.contains(clinicId)) {
            current.favoriteClinics - clinicId
        } else {
            current.favoriteClinics + clinicId
        }
        val updatedUser = current.copy(favoriteClinics = updatedFavorites)
        _currentUser.value = updatedUser
        repository.updateUser(updatedUser) { _, _ -> }
    }

    fun createBooking(
        clinic: Clinic,
        service: String,
        date: String,
        time: String,
        notes: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = _currentUser.value
        val booking = Booking(
            userId = user?.id ?: "",
            customerName = user?.name?.ifBlank { "Guest User" } ?: "Guest User",
            clinicId = clinic.id,
            clinicName = clinic.name,
            service = service,
            date = date,
            time = time,
            notes = notes.trim(),
            price = 250.0,
            status = "Pending"
        )
        bookingRepository.createBooking(booking, onResult)
    }

    fun cancelBooking(bookingId: String, onResult: (Boolean, String?) -> Unit) {
        bookingRepository.updateBookingStatus(bookingId, "Cancelled", onResult)
    }

    fun logout() {
        bookingsJob?.cancel()
        bookingsJob = null
        _currentUser.value = null
        _userBookings.value = emptyList()
        repository.logout()
    }
}
