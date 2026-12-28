package com.example.petservicetemp

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@Composable
fun ClinicProfileScreen(
    clinicsViewModel: ClinicsViewModel,
    navController: NavHostController?
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark
    val backgroundLight = AppTheme.BackgroundLight
    val context = LocalContext.current

    val currentClinic by clinicsViewModel.currentClinic.collectAsState()

    var isEditing by remember { mutableStateOf(false) }
    var clinicNameState by remember(currentClinic) { mutableStateOf(currentClinic?.name ?: "") }
    var location by remember(currentClinic) { mutableStateOf(currentClinic?.location ?: "") }
    var phone by remember(currentClinic) { mutableStateOf(currentClinic?.phoneNumber ?: "") }
    var workingHours by remember(currentClinic) { mutableStateOf(currentClinic?.workingHours ?: "") }
    var aboutClinic by remember(currentClinic) { mutableStateOf(currentClinic?.about ?: "") }
    var servicesText by remember(currentClinic) {
        mutableStateOf(currentClinic?.services?.joinToString(", ") ?: "")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile", textAlign = TextAlign.Center) },
                backgroundColor = primary,
                contentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = { navController?.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { isEditing = !isEditing }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                    }
                }
            )
        },
        backgroundColor = backgroundLight
    ) { innerPadding ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Clinic Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryDark
                    )

                    OutlinedTextField(
                        value = clinicNameState,
                        onValueChange = { if (isEditing) clinicNameState = it },
                        label = { Text("Clinic Name") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing
                    )

                    OutlinedTextField(
                        value = location,
                        onValueChange = { if (isEditing) location = it },
                        label = { Text("Location") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (isEditing) phone = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing
                    )

                    OutlinedTextField(
                        value = workingHours,
                        onValueChange = { if (isEditing) workingHours = it },
                        label = { Text("Working Hours") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "About Clinic",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryDark
                    )

                    OutlinedTextField(
                        value = aboutClinic,
                        onValueChange = { if (isEditing) aboutClinic = it },
                        label = { Text("Description") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        enabled = isEditing,
                        readOnly = !isEditing,
                        maxLines = 5
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Services",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryDark
                    )

                    OutlinedTextField(
                        value = servicesText,
                        onValueChange = { if (isEditing) servicesText = it },
                        label = { Text("Services Offered") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing,
                        placeholder = { Text("e.g., Grooming, Checkup, Vaccine") }
                    )
                }
            }

            if (isEditing) {
                Button(
                    onClick = {
                        val existing = currentClinic
                        if (existing != null) {
                            val updatedServices = servicesText
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                            val updated = existing.copy(
                                name = clinicNameState.trim(),
                                location = location.trim(),
                                phoneNumber = phone.trim(),
                                workingHours = workingHours.trim(),
                                about = aboutClinic.trim(),
                                services = updatedServices
                            )
                            clinicsViewModel.updateCurrentClinic(updated) { success, err ->
                                if (success) {
                                    isEditing = false
                                    Toast.makeText(context, "Clinic profile saved!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, err ?: "Failed to save", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = primary)
                ) {
                    Text(
                        text = "Save Changes",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = {
                    clinicsViewModel.logout()
                    navController?.navigate("choose_account") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.StatusCancelled)
            ) {
                Icon(
                    Icons.Default.Logout,
                    contentDescription = "Logout",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Logout",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
