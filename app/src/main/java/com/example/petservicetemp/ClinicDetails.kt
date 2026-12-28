package com.example.petservicetemp

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import kotlin.math.roundToInt

@Composable
fun ClinicDetailsScreen(
    clinicId: String,
    clinicsViewModel: ClinicsViewModel,
    userViewModel: UserViewModel,
    navController: NavHostController
) {
    val clinics by clinicsViewModel.clinics.collectAsState()
    val clinic = remember(clinics, clinicId) { clinics.firstOrNull { it.id == clinicId } }
    val currentUser by userViewModel.currentUser.collectAsState()
    val isFavorite = currentUser?.favoriteClinics?.contains(clinicId) == true

    val reviews by remember(clinicId) {
        clinicsViewModel.getReviewsStream(clinicId)
    }.collectAsState(initial = emptyList())

    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(clinic?.name ?: "Clinic Details", textAlign = TextAlign.Center) },
                backgroundColor = AppTheme.Primary,
                contentColor = Color.White,
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (clinic != null) {
                            userViewModel.toggleFavoriteClinic(clinic.id)
                        }
                    }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color.Red else Color.White
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (clinic == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Clinic not found.", color = Color.Gray)
            }
        } else {
            ClinicBody(
                clinic = clinic,
                reviews = reviews,
                onBookClick = { navController.navigate("booking/${clinic.id}") },
                onSubmitReview = { comment, rating ->
                    clinicsViewModel.addReview(
                        clinicId = clinic.id,
                        userId = currentUser?.id ?: "",
                        userName = currentUser?.name?.ifBlank { "Anonymous" } ?: "Anonymous",
                        comment = comment,
                        rating = rating
                    ) { success, err ->
                        val msg = if (success) "Review added!" else (err ?: "Failed to add review")
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
fun ClinicBody(
    clinic: Clinic,
    reviews: List<Review>,
    onBookClick: () -> Unit,
    onSubmitReview: (String, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val filledStars = clinic.rating.roundToInt().coerceIn(0, 5)

    Column(modifier = modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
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
                        .size(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(AppTheme.Primary),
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
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        clinic.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (star in 1..5) {
                            Icon(
                                imageVector = if (star <= filledStars) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Rating",
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${clinic.rating}", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${clinic.reviews} Reviews", fontSize = 12.sp, color = Color.Gray)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onBookClick,
                    modifier = Modifier.height(40.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.Primary)
                ) {
                    Text(
                        "Book",
                        color = Color.White,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        var selectedTab by remember { mutableStateOf(0) }
        val tabs = listOf("About", "Reviews")

        Card(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                        .background(Color.White, RoundedCornerShape(12.dp)),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(4.dp)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) AppTheme.PrimaryDark else Color.White)
                                .border(
                                    width = if (isSelected) 0.dp else 1.dp,
                                    color = Color(0xFFCCCCCC),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedTab = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (isSelected) Color.White else Color.Black,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (selectedTab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            Text("About Clinic", fontWeight = FontWeight.Bold)
                            Text(
                                clinic.about.ifBlank { "Professional veterinary and pet care services." }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Working Hours", fontWeight = FontWeight.Bold)
                            Text(clinic.workingHours.ifBlank { "Not specified" })
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Location", fontWeight = FontWeight.Bold)
                            Text(clinic.location.ifBlank { "Not specified" })
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Contact", fontWeight = FontWeight.Bold)
                            Text("Phone: ${clinic.phoneNumber.ifBlank { "N/A" }}")
                            if (clinic.email.isNotBlank()) {
                                Text("Email: ${clinic.email}")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Text("Services", fontWeight = FontWeight.Bold)
                            Text(
                                if (clinic.services.isNotEmpty()) {
                                    clinic.services.joinToString(", ")
                                } else {
                                    "General Pet Care"
                                }
                            )

                            if (clinic.licenseUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Divider()
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Clinic License", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppTheme.Primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    NetworkImage(
                                        url = clinic.licenseUrl,
                                        contentDescription = "Clinic License",
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text("License unavailable", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        var reviewText by remember { mutableStateOf("") }
                        var reviewRating by remember { mutableStateOf(5) }
                        var isWritingReview by remember { mutableStateOf(false) }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Rating:", fontWeight = FontWeight.Medium)
                                    for (star in 1..5) {
                                        Icon(
                                            imageVector = if (star <= reviewRating) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Rate $star",
                                            tint = Color(0xFFFFC107),
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clickable { reviewRating = star }
                                        )
                                    }
                                }
                            }

                            item {
                                OutlinedTextField(
                                    value = reviewText,
                                    onValueChange = {
                                        reviewText = it
                                        isWritingReview = it.isNotBlank()
                                    },
                                    label = { Text("Write your review") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp),
                                    placeholder = { Text("Type your review here...") },
                                    maxLines = 4,
                                    colors = TextFieldDefaults.outlinedTextFieldColors(
                                        focusedBorderColor = AppTheme.Primary,
                                        cursorColor = AppTheme.PrimaryDark
                                    )
                                )
                            }

                            if (isWritingReview) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Button(
                                            onClick = {
                                                onSubmitReview(reviewText, reviewRating.toDouble())
                                                reviewText = ""
                                                isWritingReview = false
                                            },
                                            modifier = Modifier.padding(end = 8.dp),
                                            colors = ButtonDefaults.buttonColors(backgroundColor = AppTheme.Primary)
                                        ) {
                                            Text("Add Review", color = Color.White)
                                        }
                                        Button(
                                            onClick = {
                                                reviewText = ""
                                                isWritingReview = false
                                            },
                                            colors = ButtonDefaults.buttonColors(backgroundColor = Color.Gray)
                                        ) {
                                            Text("Cancel", color = Color.White)
                                        }
                                    }
                                }
                            }

                            if (reviews.isEmpty()) {
                                item {
                                    Text(
                                        "No reviews yet.",
                                        color = Color.Gray,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                items(reviews, key = { it.id }) { review ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        elevation = 4.dp,
                                        backgroundColor = Color.White
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = review.userName.ifBlank { "Anonymous" },
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppTheme.PrimaryDark
                                                )
                                                Text(
                                                    text = "★ ${review.rating}",
                                                    color = Color(0xFFFFC107),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(review.comment, color = AppTheme.PrimaryDark)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
