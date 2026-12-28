package com.example.petservicetemp

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import java.util.*
import kotlin.math.roundToInt

@Composable
fun BookingScreenStyled(
    clinicId: String,
    clinicsViewModel: ClinicsViewModel,
    userViewModel: UserViewModel,
    navController: NavHostController?
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark
    val backgroundLight = AppTheme.BackgroundLight

    val clinics by clinicsViewModel.clinics.collectAsState()
    val clinic = remember(clinics, clinicId) { clinics.firstOrNull { it.id == clinicId } }

    var selectedService by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(clinic?.name ?: "Book Appointment", textAlign = TextAlign.Center) },
                backgroundColor = primary,
                contentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = { navController?.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
            )
        },
        content = { innerPadding ->
            if (clinic == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Clinic not found.", color = Color.Gray)
                }
                return@Scaffold
            }

            val services = remember(clinic.services) {
                if (clinic.services.isNotEmpty()) clinic.services else listOf("Grooming", "Checkup", "Vaccine")
            }
            val filledStars = clinic.rating.roundToInt().coerceIn(0, 5)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundLight)
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Clinic Header Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(25.dp))
                                .background(primaryDark),
                            contentAlignment = Alignment.Center
                        ) {
                            NetworkImage(
                                url = clinic.logoUrl,
                                contentDescription = clinic.name,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    clinic.name.take(2).uppercase().ifBlank { "CL" },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(clinic.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                for (star in 1..5) {
                                    Icon(
                                        imageVector = if (star <= filledStars) Icons.Default.Star else Icons.Outlined.StarBorder,
                                        contentDescription = null,
                                        tint = Color(0xFFFFC107),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${clinic.rating}", fontSize = 12.sp)
                                if (clinic.reviews > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("(${clinic.reviews} reviews)", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                            Text(
                                "${clinic.location}  •  ${if (clinic.isOpen) "Open" else "Closed"}",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // Services Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Select Service:", fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(services) { service ->
                                Button(
                                    onClick = { selectedService = service },
                                    colors = ButtonDefaults.buttonColors(
                                        backgroundColor = if (selectedService == service) primary else Color.LightGray
                                    )
                                ) {
                                    Text(
                                        service,
                                        color = if (selectedService == service) Color.White else Color.Black
                                    )
                                }
                            }
                        }
                    }
                }

                // Date Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Select Date:", fontWeight = FontWeight.Bold)

                        OutlinedButton(
                            onClick = {
                                val calendar = Calendar.getInstance()
                                val datePickerDialog = DatePickerDialog(
                                    context,
                                    { _, selectedYear, selectedMonth, selectedDayOfMonth ->
                                        selectedDate = String.format(
                                            Locale.US,
                                            "%02d/%02d/%04d",
                                            selectedDayOfMonth,
                                            selectedMonth + 1,
                                            selectedYear
                                        )
                                    },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                )
                                datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000
                                datePickerDialog.show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(backgroundColor = Color.LightGray)
                        ) {
                            Text(
                                if (selectedDate.isEmpty()) "Select Date" else selectedDate,
                                color = Color.Black
                            )
                        }
                    }
                }

                // Time Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Select Time:", fontWeight = FontWeight.Bold)

                        OutlinedButton(
                            onClick = {
                                val calendar = Calendar.getInstance()
                                TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        selectedTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                    },
                                    calendar.get(Calendar.HOUR_OF_DAY),
                                    calendar.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(backgroundColor = Color.LightGray)
                        ) {
                            Text(
                                if (selectedTime.isEmpty()) "Select Time" else selectedTime,
                                color = Color.Black
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Summary & Confirm
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Service: $selectedService")
                        Text("Date: $selectedDate — $selectedTime")
                        Text("Price: 250 EGP")
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                isSubmitting = true
                                userViewModel.createBooking(
                                    clinic = clinic,
                                    service = selectedService,
                                    date = selectedDate,
                                    time = selectedTime,
                                    notes = notes
                                ) { success, error ->
                                    isSubmitting = false
                                    if (success) {
                                        Toast.makeText(
                                            context,
                                            "Booking confirmed!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        navController?.popBackStack()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            error ?: "Failed to save booking",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(backgroundColor = primary),
                            enabled = !isSubmitting &&
                                selectedService.isNotEmpty() &&
                                selectedDate.isNotEmpty() &&
                                selectedTime.isNotEmpty()
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("CONFIRM BOOKING", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    )
}
