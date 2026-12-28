package com.example.petservicetemp

data class Clinic(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val location: String = "",
    val workingHours: String = "",
    val about: String = "",
    val logoUrl: String = "",
    val licenseUrl: String = "",
    val services: List<String> = emptyList(),
    val rating: Double = 0.0,
    val isOpen: Boolean = true,
    val reviews: Int = 0
)
