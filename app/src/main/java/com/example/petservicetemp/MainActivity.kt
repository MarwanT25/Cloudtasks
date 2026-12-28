package com.example.petservicetemp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.petservicetemp.ui.theme.PetServiceTempTheme
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            Log.d(TAG, "POST_NOTIFICATIONS permission granted: $isGranted")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.createNotificationChannel(this)
        requestNotificationPermissionIfNeeded()
        logFcmToken()

        setContent {
            PetServiceTempTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colors.background
                ) {
                    Navigation()
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun logFcmToken() {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                Log.d(TAG, "FCM Token: $token")
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Fetching FCM registration token failed", e)
            }
    }

    companion object {
        private const val TAG = "CoCoFCM"
    }
}

@Composable
fun Navigation() {
    val navController = rememberNavController()
    // Shared ViewModels scoped to the Activity so logged-in sessions survive screen navigation
    val clinicsViewModel: ClinicsViewModel = viewModel()
    val userViewModel: UserViewModel = viewModel()
    val shopViewModel: ShopViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "choose_account"
    ) {
        composable("choose_account") {
            ChooseAccountTypeScreen(navController = navController)
        }
        composable(
            route = "login_signup/{accountType}",
            arguments = listOf(
                navArgument("accountType") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val accountType = backStackEntry.arguments?.getString("accountType") ?: "user"
            LoginSignupScreen(
                accountType = accountType,
                navController = navController,
                clinicsViewModel = clinicsViewModel,
                userViewModel = userViewModel
            )
        }
        composable("clinics") {
            ClinicScreen(
                navController = navController,
                clinicsViewModel = clinicsViewModel,
                userViewModel = userViewModel,
                shopViewModel = shopViewModel
            )
        }
        composable(
            route = "clinic_details/{clinicId}",
            arguments = listOf(
                navArgument("clinicId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val clinicId = backStackEntry.arguments?.getString("clinicId") ?: ""
            ClinicDetailsScreen(
                clinicId = clinicId,
                clinicsViewModel = clinicsViewModel,
                userViewModel = userViewModel,
                navController = navController
            )
        }
        composable(
            route = "booking/{clinicId}",
            arguments = listOf(
                navArgument("clinicId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val clinicId = backStackEntry.arguments?.getString("clinicId") ?: ""
            BookingScreenStyled(
                clinicId = clinicId,
                clinicsViewModel = clinicsViewModel,
                userViewModel = userViewModel,
                navController = navController
            )
        }
        composable("clinic_home") {
            ClinicHomeScreen(
                clinicsViewModel = clinicsViewModel,
                navController = navController
            )
        }
        composable("clinic_profile") {
            ClinicProfileScreen(
                clinicsViewModel = clinicsViewModel,
                navController = navController
            )
        }
        composable("user_profile") {
            UserProfileScreen(
                userViewModel = userViewModel,
                navController = navController
            )
        }
        composable("user_home") {
            UserHomeScreen(
                userViewModel = userViewModel,
                navController = navController
            )
        }
        composable(
            route = "user_booking_details/{bookingId}",
            arguments = listOf(
                navArgument("bookingId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            UserBookingDetailsScreen(
                bookingId = bookingId,
                userViewModel = userViewModel,
                navController = navController
            )
        }
    }
}
