package com.example.petservicetemp

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@Composable
fun UserProfileScreen(
    userViewModel: UserViewModel,
    navController: NavHostController?
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark
    val backgroundLight = AppTheme.BackgroundLight
    val context = LocalContext.current

    val currentUser by userViewModel.currentUser.collectAsState()

    var isEditing by remember { mutableStateOf(false) }
    var userName by remember(currentUser) { mutableStateOf(currentUser?.name ?: "") }
    var userPhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var userEmail by remember(currentUser) { mutableStateOf(currentUser?.email ?: "") }
    var numberOfPets by remember(currentUser) {
        mutableStateOf((currentUser?.pets?.size ?: 0).toString())
    }
    var pets by remember(currentUser) {
        mutableStateOf(currentUser?.pets ?: emptyList())
    }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(numberOfPets) {
        val count = (numberOfPets.toIntOrNull() ?: 0).coerceAtMost(20)
        if (pets.size != count) {
            pets = List(count) { idx -> pets.getOrNull(idx) ?: PetInfo() }
        }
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = "User Avatar",
                    tint = Color.White,
                    modifier = Modifier.size(60.dp)
                )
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
                        text = "Personal Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryDark
                    )

                    OutlinedTextField(
                        value = userName,
                        onValueChange = { if (isEditing) userName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing
                    )

                    OutlinedTextField(
                        value = userPhone,
                        onValueChange = { if (isEditing) userPhone = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing
                    )

                    OutlinedTextField(
                        value = userEmail,
                        onValueChange = { if (isEditing) userEmail = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        readOnly = true
                    )

                    OutlinedTextField(
                        value = numberOfPets,
                        onValueChange = { input ->
                            if (isEditing && input.all { it.isDigit() } && input.length <= 2) {
                                numberOfPets = input
                            }
                        },
                        label = { Text("Number of Pets") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEditing,
                        readOnly = !isEditing,
                        placeholder = { Text("Enter number of pets") }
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
                        text = "My Pets",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryDark
                    )

                    if (pets.isEmpty()) {
                        Text("No pets added yet.", color = Color.Gray)
                    } else {
                        pets.forEachIndexed { index, pet ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (pet.imageUrl.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        NetworkImage(
                                            url = pet.imageUrl,
                                            contentDescription = "Pet ${index + 1}",
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Text("No Image", color = Color.White)
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = pet.petType,
                                    onValueChange = { newType ->
                                        if (isEditing) {
                                            pets = pets.toMutableList().also {
                                                it[index] = pet.copy(petType = newType)
                                            }
                                        }
                                    },
                                    label = { Text("Pet ${index + 1} Type") },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = isEditing,
                                    readOnly = !isEditing
                                )
                            }
                        }
                    }
                }
            }

            if (isEditing) {
                Button(
                    onClick = {
                        userViewModel.updateProfile(
                            name = userName,
                            phone = userPhone,
                            email = userEmail,
                            pets = pets
                        ) { success, err ->
                            if (success) {
                                isEditing = false
                                Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, err ?: "Failed to update", Toast.LENGTH_SHORT).show()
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
                onClick = { showLogoutDialog = true },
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

            if (showLogoutDialog) {
                AlertDialog(
                    onDismissRequest = { showLogoutDialog = false },
                    title = { Text("Logout", fontWeight = FontWeight.Bold) },
                    text = { Text("Are you sure you want to logout?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                showLogoutDialog = false
                                userViewModel.logout()
                                Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                                navController?.navigate("choose_account") {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.StatusCancelled)
                        ) {
                            Text("Logout", color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showLogoutDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}
