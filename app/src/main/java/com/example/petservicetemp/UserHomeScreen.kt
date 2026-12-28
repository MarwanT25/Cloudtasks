package com.example.petservicetemp

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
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
fun UserHomeScreen(
    userViewModel: UserViewModel,
    navController: NavHostController?
) {
    val primary = AppTheme.Primary
    val backgroundLight = AppTheme.BackgroundLight

    val userBookings by userViewModel.userBookings.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<String?>(null) }
    var selectedDateFilter by remember { mutableStateOf<String?>(null) }

    val filteredBookings = remember(userBookings, searchQuery, selectedStatusFilter, selectedDateFilter) {
        userBookings.filter { booking ->
            val matchesSearch = searchQuery.isBlank() ||
                booking.clinicName.contains(searchQuery, ignoreCase = true) ||
                booking.service.contains(searchQuery, ignoreCase = true)
            val matchesStatus = selectedStatusFilter == null || booking.status == selectedStatusFilter
            val matchesDate = selectedDateFilter == null || booking.date == selectedDateFilter
            matchesSearch && matchesStatus && matchesDate
        }
    }

    val statuses = listOf("Pending", "Confirmed", "Completed", "Cancelled")
    val availableDates = remember(userBookings) { userBookings.map { it.date }.distinct() }

    Scaffold(backgroundColor = backgroundLight) { innerPadding ->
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
                        text = "Your Appointments",
                        fontSize = 20.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${filteredBookings.size} bookings found",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") }
                )

                var statusExpanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { statusExpanded = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = primary)
                    }
                    DropdownMenu(
                        expanded = statusExpanded,
                        onDismissRequest = { statusExpanded = false }
                    ) {
                        DropdownMenuItem(onClick = {
                            selectedStatusFilter = null
                            statusExpanded = false
                        }) {
                            Text("All Statuses")
                        }
                        statuses.forEach { status ->
                            DropdownMenuItem(onClick = {
                                selectedStatusFilter = status
                                statusExpanded = false
                            }) {
                                Text(if (selectedStatusFilter == status) "✓ $status" else status)
                            }
                        }
                        Divider()
                        DropdownMenuItem(onClick = {
                            selectedDateFilter = null
                            statusExpanded = false
                        }) {
                            Text("All Dates")
                        }
                        availableDates.forEach { date ->
                            DropdownMenuItem(onClick = {
                                selectedDateFilter = date
                                statusExpanded = false
                            }) {
                                Text(if (selectedDateFilter == date) "✓ $date" else date)
                            }
                        }
                    }
                }
            }

            if (filteredBookings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No appointments yet. Book a clinic from the Clinics tab!",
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
                    items(filteredBookings, key = { it.id }) { booking ->
                        UserBookingCard(
                            booking = booking,
                            onClick = {
                                navController?.navigate("user_booking_details/${booking.id}")
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserBookingCard(
    booking: Booking,
    onClick: () -> Unit = {}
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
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
                    text = booking.clinicName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryDark,
                    modifier = Modifier.weight(1f)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Service", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = booking.service,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryDark
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Date", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = booking.date,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryDark
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Time", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = booking.time,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryDark
                    )
                }
            }
        }
    }
}

@Composable
fun UserBookingDetailsScreen(
    bookingId: String,
    userViewModel: UserViewModel,
    navController: NavHostController
) {
    val bookings by userViewModel.userBookings.collectAsState()
    val booking = remember(bookings, bookingId) { bookings.firstOrNull { it.id == bookingId } }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Booking Details") },
                backgroundColor = AppTheme.Primary,
                contentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
            )
        },
        backgroundColor = AppTheme.BackgroundLight
    ) { innerPadding ->
        if (booking == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Booking not found.", color = Color.Gray)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = booking.clinicName,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.PrimaryDark
                        )
                        Divider()
                        Text("Service: ${booking.service}")
                        Text("Date: ${booking.date}")
                        Text("Time: ${booking.time}")
                        Text("Price: ${booking.price} EGP")
                        Text("Status: ${booking.status}", fontWeight = FontWeight.Bold)
                        if (booking.notes.isNotBlank()) {
                            Text("Notes: ${booking.notes}")
                        }
                    }
                }

                if (booking.status == "Pending" || booking.status == "Confirmed") {
                    Button(
                        onClick = {
                            userViewModel.cancelBooking(booking.id) { success, err ->
                                val msg = if (success) "Booking cancelled" else (err ?: "Failed to cancel")
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (success) navController.popBackStack()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.StatusCancelled)
                    ) {
                        Text("Cancel Booking", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
