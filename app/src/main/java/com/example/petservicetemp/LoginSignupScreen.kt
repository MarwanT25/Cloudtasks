package com.example.petservicetemp

import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter

@Composable
fun LoginSignupScreen(
    accountType: String,
    navController: NavHostController?,
    clinicsViewModel: ClinicsViewModel,
    userViewModel: UserViewModel
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark
    val backgroundLight = AppTheme.BackgroundLight
    val context = LocalContext.current

    val isClinicLoading by clinicsViewModel.isLoading.collectAsState()
    val isUserLoading by userViewModel.isLoading.collectAsState()
    val isLoading = isClinicLoading || isUserLoading

    var isLogin by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Clinic signup fields
    var clinicName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var workingHours by remember { mutableStateOf("") }
    var selectedServices by remember { mutableStateOf(setOf<String>()) }
    var clinicImageUri by remember { mutableStateOf<Uri?>(null) }
    var licenseImageUri by remember { mutableStateOf<Uri?>(null) }

    // User signup fields
    var userName by remember { mutableStateOf("") }
    var userPhone by remember { mutableStateOf("") }
    var numberOfPets by remember { mutableStateOf("") }
    var pets by remember { mutableStateOf<List<PetFormItem>>(emptyList()) }

    val availableServices = remember {
        listOf(
            "Grooming",
            "Checkup",
            "Vaccine",
            "Surgery",
            "Boarding",
            "Daycare",
            "Emergency Care",
            "Dental Care",
            "X-Ray",
            "Laboratory Tests"
        )
    }

    // Preserve existing pet entries when count changes
    LaunchedEffect(numberOfPets) {
        if (accountType == "user") {
            val count = (numberOfPets.toIntOrNull() ?: 0).coerceAtMost(20)
            pets = if (count <= 0) {
                emptyList()
            } else {
                List(count) { idx -> pets.getOrNull(idx) ?: PetFormItem() }
            }
        }
    }

    val clinicImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        clinicImageUri = uri
    }

    val licenseImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        licenseImageUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (accountType == "clinic") "Clinic Account" else "User Account",
                        textAlign = TextAlign.Center
                    )
                },
                backgroundColor = primary,
                contentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = { navController?.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
            )
        },
        backgroundColor = backgroundLight
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.good_doggy_bro_1),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(
                        onClick = {
                            isLogin = true
                            validationError = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = if (isLogin) primary else Color.LightGray
                        ),
                        shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)
                    ) {
                        Text("Login", color = if (isLogin) Color.White else Color.Black)
                    }

                    Button(
                        onClick = {
                            isLogin = false
                            validationError = null
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = if (!isLogin) primary else Color.LightGray
                        ),
                        shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)
                    ) {
                        Text("Signup", color = if (!isLogin) Color.White else Color.Black)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Common credentials fields
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        validationError = null
                    },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        validationError = null
                    },
                    label = { Text("Password (min 6 chars)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )

                if (!isLogin) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            validationError = null
                        },
                        label = { Text("Confirm Password") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }

                if (!isLogin && accountType == "clinic") {
                    OutlinedTextField(
                        value = clinicName,
                        onValueChange = { clinicName = it },
                        label = { Text("Clinic Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = workingHours,
                        onValueChange = { workingHours = it },
                        label = { Text("Working Hours") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("e.g., 9am - 8pm") }
                    )

                    Text(
                        text = "Services *",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        elevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            availableServices.forEach { service ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedServices = if (selectedServices.contains(service)) {
                                                selectedServices - service
                                            } else {
                                                selectedServices + service
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = selectedServices.contains(service),
                                        onCheckedChange = { checked ->
                                            selectedServices = if (checked) {
                                                selectedServices + service
                                            } else {
                                                selectedServices - service
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(service)
                                }
                            }
                        }
                    }

                    Text(
                        text = "Clinic Logo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    ImagePickerBox(
                        imageUri = clinicImageUri,
                        placeholder = "Tap to select clinic logo",
                        onClick = { clinicImageLauncher.launch("image/*") }
                    )

                    Text(
                        text = "License Image",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    ImagePickerBox(
                        imageUri = licenseImageUri,
                        placeholder = "Tap to select license image",
                        onClick = { licenseImageLauncher.launch("image/*") }
                    )
                }

                if (!isLogin && accountType != "clinic") {
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = userPhone,
                        onValueChange = { userPhone = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = numberOfPets,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 2) {
                                numberOfPets = input
                            }
                        },
                        label = { Text("Number of Pets (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Enter number of pets") }
                    )

                    if (pets.isNotEmpty()) {
                        Text(
                            text = "Pet Information",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryDark,
                            modifier = Modifier.padding(top = 8.dp)
                        )

                        pets.forEachIndexed { index, pet ->
                            UserPetCard(
                                pet = pet,
                                index = index,
                                onPetTypeChanged = { newType ->
                                    pets = pets.toMutableList().also {
                                        it[index] = pet.copy(petType = newType)
                                    }
                                },
                                onImageSelected = { uri ->
                                    pets = pets.toMutableList().also {
                                        it[index] = pet.copy(imageUri = uri)
                                    }
                                },
                                primaryDark = primaryDark
                            )
                        }
                    }
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colors.error,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val formFilled = if (isLogin) {
                    email.isNotBlank() && password.isNotBlank()
                } else if (accountType == "clinic") {
                    email.isNotBlank() && password.isNotBlank() && confirmPassword.isNotBlank() &&
                        clinicName.isNotBlank() && address.isNotBlank() && city.isNotBlank() &&
                        phone.isNotBlank() && workingHours.isNotBlank() && selectedServices.isNotEmpty()
                } else {
                    val petsValid = pets.isEmpty() || pets.all { it.petType.isNotBlank() }
                    email.isNotBlank() && password.isNotBlank() && confirmPassword.isNotBlank() &&
                        userName.isNotBlank() && userPhone.isNotBlank() && petsValid
                }

                Button(
                    onClick = {
                        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                            validationError = "Please enter a valid email address"
                            return@Button
                        }
                        if (password.length < 6) {
                            validationError = "Password must be at least 6 characters"
                            return@Button
                        }
                        if (!isLogin && password != confirmPassword) {
                            validationError = "Passwords do not match"
                            return@Button
                        }
                        validationError = null

                        if (isLogin) {
                            if (accountType == "clinic") {
                                clinicsViewModel.loginClinic(email, password) { success, error ->
                                    if (success) {
                                        navController?.navigate("clinic_home") {
                                            popUpTo("choose_account") { inclusive = true }
                                        }
                                    } else {
                                        Toast.makeText(context, error ?: "Login failed", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                userViewModel.loginUser(email, password) { success, error ->
                                    if (success) {
                                        navController?.navigate("clinics") {
                                            popUpTo("choose_account") { inclusive = true }
                                        }
                                    } else {
                                        Toast.makeText(context, error ?: "Login failed", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        } else {
                            if (accountType == "clinic") {
                                clinicsViewModel.signUpClinic(
                                    context = context,
                                    email = email,
                                    password = password,
                                    clinicName = clinicName,
                                    phone = phone,
                                    address = address,
                                    city = city,
                                    workingHours = workingHours,
                                    selectedServices = selectedServices.toList(),
                                    logoUri = clinicImageUri,
                                    licenseUri = licenseImageUri
                                ) { success, error ->
                                    if (success) {
                                        navController?.navigate("clinic_home") {
                                            popUpTo("choose_account") { inclusive = true }
                                        }
                                    } else {
                                        Toast.makeText(context, error ?: "Registration failed", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                userViewModel.signUpUser(
                                    context = context,
                                    name = userName,
                                    email = email,
                                    phone = userPhone,
                                    password = password,
                                    pets = pets
                                ) { success, error ->
                                    if (success) {
                                        navController?.navigate("clinics") {
                                            popUpTo("choose_account") { inclusive = true }
                                        }
                                    } else {
                                        Toast.makeText(context, error ?: "Registration failed", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(40.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = primary),
                    enabled = formFilled && !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isLogin) "Login" else "Signup",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImagePickerBox(
    imageUri: Uri?,
    placeholder: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .border(
                width = 2.dp,
                color = if (imageUri == null) Color.Gray else AppTheme.Primary,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (imageUri != null) {
            Image(
                painter = rememberAsyncImagePainter(imageUri),
                contentDescription = placeholder,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(placeholder, color = Color.Gray)
        }
    }
}

@Composable
fun UserPetCard(
    pet: PetFormItem,
    index: Int,
    onPetTypeChanged: (String) -> Unit,
    onImageSelected: (Uri?) -> Unit,
    primaryDark: Color
) {
    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        onImageSelected(uri)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = 4.dp,
        backgroundColor = Color.White
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pet ${index + 1}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = primaryDark
            )

            OutlinedTextField(
                value = pet.petType,
                onValueChange = onPetTypeChanged,
                label = { Text("Pet Type") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Cat, Dog...") }
            )

            Text(
                text = "Pet Image (Optional)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = primaryDark
            )

            ImagePickerBox(
                imageUri = pet.imageUri,
                placeholder = "Click to add pet image",
                onClick = { imageLauncher.launch("image/*") }
            )
        }
    }
}
