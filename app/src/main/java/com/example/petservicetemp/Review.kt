package com.example.petservicetemp

data class Review(
    val id: String = "",
    val clinicId: String = "",
    val userId: String = "",
    val userName: String = "",
    val comment: String = "",
    val rating: Double = 5.0,
    val timestamp: Long = System.currentTimeMillis()
)
