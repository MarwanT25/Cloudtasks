package com.example.petservicetemp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.google.firebase.messaging.FirebaseMessaging
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter

@Composable
fun ClinicScreen(
    navController: NavHostController?,
    clinicsViewModel: ClinicsViewModel,
    userViewModel: UserViewModel,
    shopViewModel: ShopViewModel
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark
    val secondary = AppTheme.Secondary
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf(0) }
    var showFcmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        clinicsViewModel.refreshClinics()
        shopViewModel.refreshProducts()
    }

    val clinics by clinicsViewModel.clinics.collectAsState()

    val menuModifier = Modifier
        .background(color = primary, shape = RoundedCornerShape(16.dp))
        .border(2.dp, primaryDark, RoundedCornerShape(16.dp))

    var searchQuery by remember { mutableStateOf("") }
    var selectedRatingFilter by remember { mutableStateOf<String?>(null) }
    var selectedServiceFilter by remember { mutableStateOf<String?>(null) }
    var onlyOpenFilter by remember { mutableStateOf(false) }

    val filteredClinics = remember(
        clinics,
        searchQuery,
        selectedRatingFilter,
        selectedServiceFilter,
        onlyOpenFilter
    ) {
        clinics.filter { clinic ->
            val matchesSearch = searchQuery.isBlank() ||
                clinic.name.contains(searchQuery, ignoreCase = true) ||
                clinic.location.contains(searchQuery, ignoreCase = true)

            val matchesOpen = !onlyOpenFilter || clinic.isOpen

            val matchesService = selectedServiceFilter == null || when (selectedServiceFilter) {
                "Basic Care" -> clinic.services.any { s ->
                    s.contains("Checkup", ignoreCase = true) ||
                        s.contains("Vaccin", ignoreCase = true)
                }
                "Grooming Services" -> clinic.services.any { s ->
                    s.contains("Grooming", ignoreCase = true)
                }
                "Boarding & Daycare" -> clinic.services.any { s ->
                    s.contains("Boarding", ignoreCase = true) ||
                        s.contains("Daycare", ignoreCase = true)
                }
                "Medical & Surgical Care" -> clinic.services.any { s ->
                    s.contains("Surgery", ignoreCase = true) ||
                        s.contains("Dental", ignoreCase = true) ||
                        s.contains("Emergency", ignoreCase = true) ||
                        s.contains("Medical", ignoreCase = true)
                }
                else -> true
            }

            matchesSearch && matchesOpen && matchesService
        }.let { filtered ->
            if (selectedRatingFilter == "Low to High") {
                filtered.sortedBy { it.rating }
            } else {
                filtered.sortedByDescending { it.rating }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (selectedTab) {
                            0 -> "Clinics"
                            1 -> "Pet Shop"
                            2 -> "Schedule"
                            3 -> "Map"
                            else -> "Clinics"
                        },
                        textAlign = TextAlign.Center
                    )
                },
                backgroundColor = primary,
                contentColor = Color.White,
                actions = {
                    IconButton(onClick = { showFcmDialog = true }) {
                        Icon(Icons.Default.Notifications, contentDescription = "FCM Token", tint = Color.White)
                    }
                    IconButton(onClick = { navController?.navigate("user_profile") }) {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color.White)
                    }
                }
            )
        },
        content = { padding ->
            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.padding(padding)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var ratingExpanded by remember { mutableStateOf(false) }
                            var expanded by remember { mutableStateOf(false) }
                            var serviceExpanded by remember { mutableStateOf(false) }

                            Box {
                                IconButton(onClick = { expanded = !expanded }) {
                                    Icon(Icons.Filled.FilterList, contentDescription = "Filter", tint = secondary)
                                }

                                DropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false },
                                    modifier = menuModifier
                                ) {
                                    DropdownMenuItem(onClick = {
                                        onlyOpenFilter = !onlyOpenFilter
                                        expanded = false
                                    }) {
                                        Text(
                                            if (onlyOpenFilter) "✓ Open Now" else "Open Now",
                                            color = Color.White
                                        )
                                    }
                                    DropdownMenuItem(onClick = { ratingExpanded = true }) {
                                        Text("Rating", color = Color.White)
                                    }
                                    DropdownMenuItem(onClick = { serviceExpanded = true }) {
                                        Text("Service", color = Color.White)
                                    }
                                    DropdownMenuItem(onClick = {
                                        selectedRatingFilter = null
                                        selectedServiceFilter = null
                                        onlyOpenFilter = false
                                        expanded = false
                                    }) {
                                        Text("Clear Filters", color = Color.White)
                                    }
                                }

                                DropdownMenu(
                                    expanded = ratingExpanded,
                                    onDismissRequest = { ratingExpanded = false },
                                    offset = DpOffset(x = 120.dp, y = 0.dp),
                                    modifier = menuModifier
                                ) {
                                    DropdownMenuItem(onClick = {
                                        selectedRatingFilter = "High to Low"
                                        ratingExpanded = false
                                        expanded = false
                                    }) {
                                        Text(
                                            if (selectedRatingFilter == "High to Low") "✓ High to Low" else "High to Low",
                                            color = Color.White
                                        )
                                    }
                                    DropdownMenuItem(onClick = {
                                        selectedRatingFilter = "Low to High"
                                        ratingExpanded = false
                                        expanded = false
                                    }) {
                                        Text(
                                            if (selectedRatingFilter == "Low to High") "✓ Low to High" else "Low to High",
                                            color = Color.White
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = serviceExpanded,
                                    onDismissRequest = { serviceExpanded = false },
                                    offset = DpOffset(x = 120.dp, y = 80.dp),
                                    modifier = menuModifier
                                ) {
                                    listOf(
                                        "Basic Care",
                                        "Grooming Services",
                                        "Boarding & Daycare",
                                        "Medical & Surgical Care"
                                    ).forEach { category ->
                                        DropdownMenuItem(onClick = {
                                            selectedServiceFilter = category
                                            serviceExpanded = false
                                            expanded = false
                                        }) {
                                            Text(
                                                if (selectedServiceFilter == category) "✓ $category" else category,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search clinics...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                                shape = RoundedCornerShape(20.dp),
                                singleLine = true,
                                colors = TextFieldDefaults.outlinedTextFieldColors(
                                    backgroundColor = Color.White,
                                    focusedBorderColor = primaryDark,
                                    unfocusedBorderColor = secondary
                                ),
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = "Search", tint = secondary)
                                }
                            )
                        }

                        if (filteredClinics.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (clinics.isEmpty()) {
                                        "No clinics registered yet. Sign up as a clinic to add one!"
                                    } else {
                                        "No clinics match your search or filters."
                                    },
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredClinics, key = { it.id }) { clinic ->
                                    CardOfClinics(
                                        clinic = clinic,
                                        onCardClick = {
                                            navController?.navigate("clinic_details/${clinic.id}")
                                        },
                                        onCallNow = {
                                            val intent = Intent(Intent.ACTION_DIAL).apply {
                                                data = Uri.parse("tel:${clinic.phoneNumber}")
                                            }
                                            context.startActivity(intent)
                                        },
                                        onBookAppointment = {
                                            navController?.navigate("booking/${clinic.id}")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Box(modifier = Modifier.padding(padding)) {
                        ShopScreen(shopViewModel = shopViewModel)
                    }
                }
                2 -> {
                    Box(modifier = Modifier.padding(padding)) {
                        UserHomeScreen(
                            userViewModel = userViewModel,
                            navController = navController
                        )
                    }
                }
                3 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Map,
                                contentDescription = "Map",
                                tint = primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Find Clinics Near You",
                                style = MaterialTheme.typography.h5,
                                color = primaryDark
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    val gmmIntentUri = Uri.parse("geo:0,0?q=pet+clinics")
                                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                    mapIntent.setPackage("com.google.android.apps.maps")
                                    try {
                                        context.startActivity(mapIntent)
                                    } catch (e: Exception) {
                                        val webIntent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://www.google.com/maps/search/pet+clinics")
                                        )
                                        context.startActivity(webIntent)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(backgroundColor = primary),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text("Open Maps", color = Color.White)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            BottomNavigation(backgroundColor = primary, contentColor = Color.White) {
                val unselectedColor = primaryDark

                BottomNavigationItem(
                    icon = { Icon(Icons.Default.LocalHospital, contentDescription = "Clinics") },
                    label = { Text("Clinics") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = Color.White,
                    unselectedContentColor = unselectedColor
                )

                BottomNavigationItem(
                    icon = { Icon(Icons.Default.Store, contentDescription = "Shop") },
                    label = { Text("Shop") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = Color.White,
                    unselectedContentColor = unselectedColor
                )

                BottomNavigationItem(
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Schedule") },
                    label = { Text("Schedule") },
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    selectedContentColor = Color.White,
                    unselectedContentColor = unselectedColor
                )

                BottomNavigationItem(
                    icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
                    label = { Text("Map") },
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    selectedContentColor = Color.White,
                    unselectedContentColor = unselectedColor
                )
            }
        }
    )

    if (showFcmDialog) {
        FcmTokenDialog(onDismiss = { showFcmDialog = false })
    }
}

@Composable
fun FcmTokenDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var token by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token = it }
            .addOnFailureListener { errorText = it.message ?: "Failed to fetch FCM token" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("FCM Push Token", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Use this token in Firebase Console → Messaging → Send test message:")
                when {
                    token != null -> {
                        OutlinedTextField(
                            value = token!!,
                            onValueChange = {},
                            readOnly = true,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    errorText != null -> {
                        Text(errorText!!, color = MaterialTheme.colors.error)
                    }
                    else -> {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    token?.let { t ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("FCM Token", t))
                        Toast.makeText(context, "FCM token copied!", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = token != null,
                colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.Primary)
            ) {
                Text("Copy Token", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CardOfClinics(
    clinic: Clinic,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit = {},
    onCallNow: () -> Unit = {},
    onBookAppointment: () -> Unit = {}
) {
    val primary = AppTheme.Primary
    val primaryDark = AppTheme.PrimaryDark

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clickable { onCardClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = 6.dp,
        backgroundColor = Color.White
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    NetworkImage(
                        url = clinic.logoUrl,
                        contentDescription = clinic.name,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = clinic.name.take(2).uppercase().ifBlank { "CL" },
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        clinic.name,
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (clinic.isOpen) "Open" else "Closed",
                        color = if (clinic.isOpen) Color(0xFF4CAF50) else Color.Red,
                        style = MaterialTheme.typography.body2
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = "Rating", tint = Color(0xFFFFC107))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${clinic.rating} (${clinic.reviews} reviews)", style = MaterialTheme.typography.body2)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, contentDescription = "Location", tint = primaryDark)
                Spacer(modifier = Modifier.width(4.dp))
                Text(clinic.location, style = MaterialTheme.typography.body2)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onCallNow,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(backgroundColor = primary)
                ) {
                    Text("Call now", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onBookAppointment,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(backgroundColor = primary)
                ) {
                    Text("Book appointment", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
