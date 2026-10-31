package com.payalert.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.google.firebase.messaging.FirebaseMessaging
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.data.repository.StorageRepository
import com.payalert.app.service.PaymentAlertManager
import com.payalert.app.service.PaymentAlertService
import com.payalert.app.ui.navigation.PayAlertNavHost
import com.payalert.app.ui.navigation.Screen
import com.payalert.app.ui.theme.PayAlertTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val authRepository by lazy { AuthRepository() }
    private val groupRepository by lazy { GroupRepository() }
    private val paymentRepository by lazy { PaymentRepository() }
    private val storageRepository by lazy { StorageRepository() }

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Notification permission handled
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request POST_NOTIFICATIONS permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val currentUser = authRepository.currentUser
        val startDestination = Screen.Intro.route

        // Start real-time incoming alert monitor & background service
        if (currentUser != null) {
            PaymentAlertService.start(this)
            PaymentAlertManager.startMonitoring(this, currentUser.uid)

            // Ensure active FCM token is synced to Supabase profile
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful && !task.result.isNullOrBlank()) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        authRepository.updateFcmToken(currentUser.uid, task.result)
                    }
                }
            }
        }

        setContent {
            PayAlertTheme {
                val navController = rememberNavController()

                PayAlertNavHost(
                    navController = navController,
                    authRepository = authRepository,
                    groupRepository = groupRepository,
                    paymentRepository = paymentRepository,
                    storageRepository = storageRepository,
                    startDestination = startDestination
                )

                // Handle intent navigation if launched from notification or deep link
                androidx.compose.runtime.LaunchedEffect(intent) {
                    val routeExtra = intent.getStringExtra("route")
                    if (!routeExtra.isNullOrBlank()) {
                        navController.navigate(routeExtra)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val user = authRepository.currentUser
        if (user != null) {
            PaymentAlertManager.startMonitoring(this, user.uid)
            PaymentAlertService.start(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}
