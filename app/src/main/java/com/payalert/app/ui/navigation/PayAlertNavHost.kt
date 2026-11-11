package com.payalert.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.payalert.app.data.model.GroupMemberInfo
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.data.repository.StorageRepository
import com.payalert.app.ui.screens.auth.ForgotPasswordScreen
import com.payalert.app.ui.screens.auth.LoginScreen
import com.payalert.app.ui.screens.auth.ProfileScreen
import com.payalert.app.ui.screens.auth.RegisterScreen
import com.payalert.app.ui.screens.group.CreateGroupScreen
import com.payalert.app.ui.screens.group.DashboardScreen
import com.payalert.app.ui.screens.group.GroupMembersScreen
import com.payalert.app.ui.screens.group.GroupsScreen
import com.payalert.app.ui.screens.group.JoinGroupScreen
import com.payalert.app.ui.screens.history.RequestDetailScreen
import com.payalert.app.ui.screens.home.HomeScreen
import com.payalert.app.ui.screens.request.RequestsScreen
import com.payalert.app.ui.screens.history.PaymentHistoryScreen
import com.payalert.app.ui.screens.intro.IntroScreen
import com.payalert.app.ui.screens.payer.PayerPaymentScreen
import com.payalert.app.ui.screens.proof.ProofDetailScreen
import com.payalert.app.ui.screens.proof.UploadProofScreen
import com.payalert.app.ui.screens.request.ConfirmRequestScreen
import com.payalert.app.ui.screens.request.CreateRequestFormScreen
import com.payalert.app.ui.screens.request.RequestSuccessScreen
import com.payalert.app.ui.screens.request.ScanQrScreen
import com.payalert.app.ui.screens.request.SelectPayerScreen
import com.payalert.app.ui.screens.settings.NotificationSettingsScreen

@Composable
fun PayAlertNavHost(
    navController: NavHostController,
    authRepository: AuthRepository,
    groupRepository: GroupRepository,
    paymentRepository: PaymentRepository,
    storageRepository: StorageRepository,
    startDestination: String
) {
    // Ephemeral state for the multi-step request creation flow
    var draftGroupId by remember { mutableStateOf("") }
    var draftGroupName by remember { mutableStateOf("Group") }
    var draftMerchantName by remember { mutableStateOf("") }
    var draftMerchantUpiId by remember { mutableStateOf("") }
    var draftAmount by remember { mutableDoubleStateOf(0.0) }
    var draftDescription by remember { mutableStateOf("") }
    var draftTransactionRef by remember { mutableStateOf("") }
    var draftRawUri by remember { mutableStateOf("") }
    var draftSelectedPayer by remember { mutableStateOf<GroupMemberInfo?>(null) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    initialOffset = { it / 6 }
                )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffset = { it / 8 }
                )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffset = { it / 6 }
                )
        }
    ) {
        // --- INTRO / SPLASH ---
        composable(Screen.Intro.route) {
            IntroScreen(
                onIntroFinished = {
                    val nextRoute = if (authRepository.currentUser != null) Screen.Home.route else Screen.Login.route
                    navController.navigate(nextRoute) {
                        popUpTo(Screen.Intro.route) { inclusive = true }
                    }
                }
            )
        }

        // --- AUTH ---
        composable(Screen.Login.route) {
            LoginScreen(
                authRepository = authRepository,
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                authRepository = authRepository,
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                authRepository = authRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                authRepository = authRepository,
                groupRepository = groupRepository,
                onBack = { navController.popBackStack() },
                onSignOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToRequests = { navController.navigate(Screen.Requests.createRoute("ALL")) },
                onNavigateToGroups = { navController.navigate(Screen.Groups.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToNotificationSettings = { navController.navigate(Screen.NotificationSettings.route) }
            )
        }

        composable(Screen.NotificationSettings.route) {
            NotificationSettingsScreen(onBack = { navController.popBackStack() })
        }

        // --- HOME SCREEN (Ocean Blue Theme) ---
        composable(Screen.Home.route) {
            HomeScreen(
                authRepository = authRepository,
                groupRepository = groupRepository,
                paymentRepository = paymentRepository,
                onNavigateToCreateRequest = { groupId ->
                    val targetGroupId = groupId.ifBlank { "default" }
                    draftGroupId = targetGroupId
                    navController.navigate(Screen.ScanQr.createRoute(targetGroupId))
                },
                onNavigateToScanQr = { groupId ->
                    val targetGroupId = groupId.ifBlank { "default" }
                    draftGroupId = targetGroupId
                    navController.navigate(Screen.ScanQr.createRoute(targetGroupId))
                },
                onNavigateToRequests = { navController.navigate(Screen.Requests.createRoute("ALL")) },
                onNavigateToPendingRequests = { navController.navigate(Screen.Requests.createRoute("PENDING")) },
                onNavigateToGroups = { navController.navigate(Screen.Groups.route) },
                onNavigateToCreateGroup = { navController.navigate(Screen.CreateGroup.route) },
                onNavigateToJoinGroup = { navController.navigate(Screen.JoinGroup.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToRequestDetail = { requestId -> navController.navigate(Screen.RequestDetail.createRoute(requestId)) },
                onNavigateToPayerPayment = { requestId -> navController.navigate(Screen.PayerPayment.createRoute(requestId)) }
            )
        }

        // --- REQUESTS HUB (All requests sent or received across all groups) ---
        composable(
            route = Screen.Requests.route,
            arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "ALL" })
        ) { backStackEntry ->
            val initialFilter = backStackEntry.arguments?.getString("filter") ?: "ALL"
            RequestsScreen(
                authRepository = authRepository,
                paymentRepository = paymentRepository,
                groupRepository = groupRepository,
                initialStatusFilter = initialFilter,
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToGroups = { navController.navigate(Screen.Groups.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToPayerPayment = { reqId -> navController.navigate(Screen.PayerPayment.createRoute(reqId)) },
                onNavigateToUploadProof = { reqId -> navController.navigate(Screen.UploadProof.createRoute(reqId)) },
                onNavigateToRequestDetail = { reqId -> navController.navigate(Screen.RequestDetail.createRoute(reqId)) },
                onNavigateToProofDetail = { reqId -> navController.navigate(Screen.ProofDetail.createRoute(reqId)) }
            )
        }

        // --- PAYMENT HISTORY (All completed payments across all groups) ---
        composable(Screen.History.route) {
            PaymentHistoryScreen(
                authRepository = authRepository,
                paymentRepository = paymentRepository,
                groupRepository = groupRepository,
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToRequests = { navController.navigate(Screen.Requests.createRoute("ALL")) },
                onNavigateToGroups = { navController.navigate(Screen.Groups.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToRequestDetail = { reqId -> navController.navigate(Screen.RequestDetail.createRoute(reqId)) }
            )
        }

        // --- GROUPS HUB (All joined groups present at one place first) ---
        composable(Screen.Groups.route) {
            GroupsScreen(
                authRepository = authRepository,
                groupRepository = groupRepository,
                onSelectGroup = { grpId ->
                    draftGroupId = grpId
                    navController.navigate(Screen.Dashboard.createRoute(grpId))
                },
                onCreateGroup = { navController.navigate(Screen.CreateGroup.route) },
                onJoinGroup = { navController.navigate(Screen.JoinGroup.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToRequests = { navController.navigate(Screen.Requests.createRoute("ALL")) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) }
            )
        }

        // --- GROUP DASHBOARD (Payment requests for selected group) ---
        composable(
            route = Screen.Dashboard.route,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            DashboardScreen(
                groupId = groupId,
                authRepository = authRepository,
                groupRepository = groupRepository,
                paymentRepository = paymentRepository,
                onBack = { navController.popBackStack() },
                onViewGroupMembers = { grpId -> navController.navigate(Screen.GroupMembers.createRoute(grpId)) },
                onCreatePaymentRequest = { grpId ->
                    draftGroupId = grpId
                    navController.navigate(Screen.ScanQr.createRoute(grpId))
                },
                onRequestClick = { reqId -> navController.navigate(Screen.RequestDetail.createRoute(reqId)) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) }
            )
        }

        composable(Screen.CreateGroup.route) {
            CreateGroupScreen(
                authRepository = authRepository,
                groupRepository = groupRepository,
                onBack = { navController.popBackStack() },
                onGroupCreated = { grpId ->
                    navController.navigate(Screen.Dashboard.createRoute(grpId)) {
                        popUpTo(Screen.Groups.route)
                    }
                }
            )
        }

        composable(Screen.JoinGroup.route) {
            JoinGroupScreen(
                authRepository = authRepository,
                groupRepository = groupRepository,
                onBack = { navController.popBackStack() },
                onGroupJoined = { grpId ->
                    navController.navigate(Screen.Dashboard.createRoute(grpId)) {
                        popUpTo(Screen.Groups.route)
                    }
                }
            )
        }

        composable(
            route = Screen.GroupMembers.route,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            GroupMembersScreen(
                groupId = groupId,
                authRepository = authRepository,
                groupRepository = groupRepository,
                onBack = { navController.popBackStack() }
            )
        }

        // --- PAYMENT REQUEST FLOW ---
        // Step 1: Scan QR
        composable(
            route = Screen.ScanQr.route,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            ScanQrScreen(
                groupId = groupId,
                onBack = { navController.popBackStack() },
                onQrScanned = { upiData ->
                    draftGroupId = groupId
                    draftRawUri = upiData.rawUri
                    draftMerchantUpiId = upiData.payeeVpa
                    draftMerchantName = upiData.payeeName.ifBlank { upiData.payeeVpa }
                    val amountStr = if (upiData.amount != null && upiData.amount > 0) upiData.amount.toString() else ""
                    navController.navigate(
                        Screen.CreateRequestForm.createRoute(
                            groupId = groupId,
                            upiId = draftMerchantUpiId,
                            name = draftMerchantName,
                            amount = amountStr,
                            note = upiData.transactionNote
                        )
                    )
                }
            )
        }

        // Step 2: Form
        composable(
            route = Screen.CreateRequestForm.route,
            arguments = listOf(
                navArgument("groupId") { type = NavType.StringType },
                navArgument("upiId") { type = NavType.StringType; defaultValue = "" },
                navArgument("name") { type = NavType.StringType; defaultValue = "" },
                navArgument("amount") { type = NavType.StringType; defaultValue = "" },
                navArgument("note") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            val initialUpi = backStackEntry.arguments?.getString("upiId") ?: ""
            val initialName = backStackEntry.arguments?.getString("name") ?: ""
            val initialAmount = backStackEntry.arguments?.getString("amount") ?: ""
            val initialNote = backStackEntry.arguments?.getString("note") ?: ""

            CreateRequestFormScreen(
                groupId = groupId,
                initialUpiId = initialUpi,
                initialMerchantName = initialName,
                initialAmount = initialAmount,
                initialNote = initialNote,
                onBack = { navController.popBackStack() },
                onProceedToSelectPayer = { name, upi, amt, note, ref ->
                    draftMerchantName = name
                    draftMerchantUpiId = upi
                    draftAmount = amt
                    draftDescription = note
                    draftTransactionRef = ref
                    navController.navigate(Screen.SelectPayer.createRoute(groupId))
                }
            )
        }

        // Step 3: Select Payer
        composable(
            route = Screen.SelectPayer.route,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            SelectPayerScreen(
                groupId = groupId,
                authRepository = authRepository,
                groupRepository = groupRepository,
                onBack = { navController.popBackStack() },
                onPayerSelected = { member, selectedGroupId, selectedGroupName ->
                    draftSelectedPayer = member
                    draftGroupId = selectedGroupId
                    draftGroupName = selectedGroupName
                    navController.navigate(Screen.ConfirmRequest.createRoute(selectedGroupId))
                }
            )
        }

        // Step 4: Confirm
        composable(
            route = Screen.ConfirmRequest.route,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            if (draftSelectedPayer != null) {
                ConfirmRequestScreen(
                    groupId = draftGroupId.ifBlank { groupId },
                    groupName = draftGroupName,
                    merchantName = draftMerchantName,
                    merchantUpiId = draftMerchantUpiId,
                    amount = draftAmount,
                    description = draftDescription,
                    transactionRef = draftTransactionRef,
                    rawUri = draftRawUri,
                    selectedPayer = draftSelectedPayer!!,
                    authRepository = authRepository,
                    paymentRepository = paymentRepository,
                    onBack = { navController.popBackStack() },
                    onRequestCreated = { reqId ->
                        navController.navigate(Screen.RequestSuccess.createRoute(reqId)) {
                            popUpTo(Screen.Dashboard.createRoute(groupId))
                        }
                    }
                )
            } else {
                navController.popBackStack()
            }
        }

        // Success Screen
        composable(
            route = Screen.RequestSuccess.route,
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            RequestSuccessScreen(
                requestId = requestId,
                onViewRequest = { navController.navigate(Screen.RequestDetail.createRoute(requestId)) },
                onReturnHome = {
                    navController.navigate(Screen.Groups.route) {
                        popUpTo(Screen.Groups.route) { inclusive = true }
                    }
                }
            )
        }

        // --- PAYER & PROOF SCREENS ---
        composable(
            route = Screen.PayerPayment.route,
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            PayerPaymentScreen(
                requestId = requestId,
                authRepository = authRepository,
                paymentRepository = paymentRepository,
                onBack = { navController.popBackStack() },
                onNavigateToUploadProof = { reqId ->
                    navController.navigate(Screen.UploadProof.createRoute(reqId))
                }
            )
        }

        composable(
            route = Screen.UploadProof.route,
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            UploadProofScreen(
                requestId = requestId,
                authRepository = authRepository,
                paymentRepository = paymentRepository,
                storageRepository = storageRepository,
                onBack = { navController.popBackStack() },
                onProofUploaded = {
                    navController.navigate(Screen.ProofDetail.createRoute(requestId)) {
                        popUpTo(Screen.Groups.route)
                    }
                }
            )
        }

        composable(
            route = Screen.ProofDetail.route,
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            ProofDetailScreen(
                requestId = requestId,
                authRepository = authRepository,
                paymentRepository = paymentRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.RequestDetail.route,
            arguments = listOf(navArgument("requestId") { type = NavType.StringType })
        ) { backStackEntry ->
            val requestId = backStackEntry.arguments?.getString("requestId") ?: ""
            RequestDetailScreen(
                requestId = requestId,
                authRepository = authRepository,
                paymentRepository = paymentRepository,
                onBack = { navController.popBackStack() },
                onNavigateToPayment = { reqId -> navController.navigate(Screen.PayerPayment.createRoute(reqId)) },
                onNavigateToProof = { reqId -> navController.navigate(Screen.ProofDetail.createRoute(reqId)) }
            )
        }
    }
}
