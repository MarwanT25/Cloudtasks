package com.example.petservicetemp

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClinicsViewModel : ViewModel() {

    private val repository = ClinicRepository()
    private val bookingRepository = BookingRepository()

    private val _clinics = MutableStateFlow<List<Clinic>>(emptyList())
    val clinics: StateFlow<List<Clinic>> = _clinics.asStateFlow()

    private val _currentClinic = MutableStateFlow<Clinic?>(null)
    val currentClinic: StateFlow<Clinic?> = _currentClinic.asStateFlow()

    private val _clinicBookings = MutableStateFlow<List<Booking>>(emptyList())
    val clinicBookings: StateFlow<List<Booking>> = _clinicBookings.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var clinicsJob: Job? = null
    private var bookingsJob: Job? = null

    init {
        refreshClinics()
    }

    fun refreshClinics() {
        clinicsJob?.cancel()
        clinicsJob = viewModelScope.launch {
            repository.getClinicsStream().collect { updatedList ->
                _clinics.value = updatedList
            }
        }
    }

    private fun observeClinicBookings(clinicId: String) {
        bookingsJob?.cancel()
        bookingsJob = viewModelScope.launch {
            bookingRepository.getClinicBookingsStream(clinicId).collect { list ->
                _clinicBookings.value = list
            }
        }
    }

    fun getClinicById(clinicId: String): Clinic? {
        return _clinics.value.firstOrNull { it.id == clinicId }
    }

    fun getReviewsStream(clinicId: String) = repository.getReviewsStream(clinicId)

    fun addReview(
        clinicId: String,
        userId: String,
        userName: String,
        comment: String,
        rating: Double,
        onResult: (Boolean, String?) -> Unit
    ) {
        val review = Review(
            clinicId = clinicId,
            userId = userId,
            userName = userName,
            comment = comment.trim(),
            rating = rating
        )
        repository.addReview(review, onResult)
    }

    fun signUpClinic(
        context: Context,
        email: String,
        password: String,
        clinicName: String,
        phone: String,
        address: String,
        city: String,
        workingHours: String,
        selectedServices: List<String>,
        logoUri: Uri?,
        licenseUri: Uri?,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (_isLoading.value) return
        _isLoading.value = true

        fun finishSignUp(logoUrl: String, licenseUrl: String) {
            val clinic = Clinic(
                name = clinicName.trim(),
                email = email.trim(),
                phoneNumber = phone.trim(),
                location = "${address.trim()}, ${city.trim()}",
                workingHours = workingHours.trim(),
                services = selectedServices,
                logoUrl = logoUrl,
                licenseUrl = licenseUrl,
                isOpen = true
            )
            repository.signUpClinic(email, password, clinic) { success, savedClinic, error ->
                _isLoading.value = false
                if (success && savedClinic != null) {
                    _currentClinic.value = savedClinic
                    observeClinicBookings(savedClinic.id)
                    onResult(true, null)
                } else {
                    onResult(false, error ?: "Failed to register clinic")
                }
            }
        }

        val storage = ImageStorageRegistry.provider
        if (logoUri != null && storage !== UnconfiguredImageStorageProvider) {
            storage.uploadImage(
                context = context,
                imageUri = logoUri,
                folder = "clinic_logos",
                onSuccess = { logoUrl ->
                    if (licenseUri != null) {
                        storage.uploadImage(
                            context = context,
                            imageUri = licenseUri,
                            folder = "clinic_licenses",
                            onSuccess = { licenseUrl -> finishSignUp(logoUrl, licenseUrl) },
                            onFailure = { err ->
                                _isLoading.value = false
                                onResult(false, err)
                            }
                        )
                    } else {
                        finishSignUp(logoUrl, "")
                    }
                },
                onFailure = { err ->
                    _isLoading.value = false
                    onResult(false, err)
                }
            )
        } else {
            finishSignUp("", "")
        }
    }

    fun loginClinic(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (_isLoading.value) return
        _isLoading.value = true
        repository.loginClinic(email, password) { success, clinic, error ->
            _isLoading.value = false
            if (success && clinic != null) {
                _currentClinic.value = clinic
                observeClinicBookings(clinic.id)
                onResult(true, null)
            } else {
                onResult(false, error ?: "Clinic not found or wrong credentials")
            }
        }
    }

    fun updateCurrentClinic(updated: Clinic, onResult: (Boolean, String?) -> Unit) {
        repository.updateClinic(updated) { success, error ->
            if (success) {
                _currentClinic.value = updated
            }
            onResult(success, error)
        }
    }

    fun updateBookingStatus(
        bookingId: String,
        newStatus: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        bookingRepository.updateBookingStatus(bookingId, newStatus, onResult)
    }

    fun logout() {
        bookingsJob?.cancel()
        bookingsJob = null
        _currentClinic.value = null
        _clinicBookings.value = emptyList()
        repository.logout()
    }
}
