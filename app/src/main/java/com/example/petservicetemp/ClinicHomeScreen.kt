package com.example.petservicetemp

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@Composable
fun ClinicHomeScreen(
    clinicsViewModel: ClinicsViewModel,
    navController: NavHostController?
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark
    val backgroundLight = AppTheme.BackgroundLight
    val context = LocalContext.current

    val currentClinic by clinicsViewModel.currentClinic.collectAsState()
    val bookings by clinicsViewModel.clinicBookings.collectAsState()
    val clinicName = currentClinic?.name?.ifBlank { "My Clinic" } ?: "My Clinic"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Home", textAlign = TextAlign.Center) },
                backgroundColor = primary,
                contentColor = Color.White,
                actions = {
                    IconButton(onClick = { navController?.navigate("clinic_profile") }) {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color.White)
                    }
                }
            )
        },
        backgroundColor = backgroundLight
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                elevation = 6.dp,
                backgroundColor = primary
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Welcome back!",
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = clinicName,
                        fontSize = 24.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Bookings (${bookings.size})",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = primaryDark
            )

            if (bookings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No customer bookings yet.",
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bookings, key = { it.id }) { booking ->
                        BookingCard(
                            booking = booking,
                            onStatusChange = { newStatus ->
                                clinicsViewModel.updateBookingStatus(booking.id, newStatus) { ok, err ->
                                    if (!ok) {
                                        Toast.makeText(
                                            context,
                                            err ?: "Failed to update status",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookingCard(
    booking: Booking,
    onStatusChange: (String) -> Unit
) {
    val primaryDark = AppTheme.PrimaryDark

    val statusColor = when (booking.status) {
        "Pending" -> AppTheme.StatusPending
        "Confirmed" -> AppTheme.StatusConfirmed
        "Completed" -> AppTheme.StatusCompleted
        "Cancelled" -> AppTheme.StatusCancelled
        else -> AppTheme.Gray
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = 4.dp,
        backgroundColor = Color.White
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.customerName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryDark
                )
                Card(
                    backgroundColor = statusColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = booking.status,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Divider(color = Color.LightGray)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Service", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = booking.service,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryDark
                    )
                }
                Column {
                    Text(text = "Date", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = booking.date,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryDark
                    )
                }
                Column {
                    Text(text = "Time", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = booking.time,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryDark
                    )
                }
            }

            if (booking.status == "Pending" || booking.status == "Confirmed") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (booking.status == "Pending") {
                        Button(
                            onClick = { onStatusChange("Confirmed") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.StatusConfirmed)
                        ) {
                            Text("Confirm", color = Color.White, fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = { onStatusChange("Completed") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.StatusCompleted)
                        ) {
                            Text("Complete", color = Color.White, fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { onStatusChange("Cancelled") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = AppTheme.StatusCancelled, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
