package com.example.petservicetemp

data class Booking(
    val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val clinicId: String = "",
    val clinicName: String = "",
    val service: String = "",
    val date: String = "",
    val time: String = "",
    val notes: String = "",
    val price: Double = 250.0,
    val status: String = "Pending" // "Pending", "Confirmed", "Completed", "Cancelled"
)
