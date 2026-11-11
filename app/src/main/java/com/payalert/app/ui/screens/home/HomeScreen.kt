package com.payalert.app.ui.screens.home

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.Group
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.ui.components.PayAlertBrandHeader
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.OceanBlueDark
import com.payalert.app.ui.theme.OceanBlueSurface
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Modern Ocean Blue PayAlert Home Screen
 * Matches the official design specification with:
 * - Brand header + profile button
 * - Hero greeting with 3D UPI smartphone & alert bell graphic
 * - Primary Action Cards ("Create Payment Request" & "Scan QR")
 * - Pending Requests banner card with live badge
 * - Recent Activity transaction feed with status pills
 * - Brand feature promo banner
 * - 5-tab bottom navigation bar
 */
@Composable
fun HomeScreen(
    authRepository: AuthRepository,
    groupRepository: GroupRepository,
    paymentRepository: PaymentRepository,
    onNavigateToCreateRequest: (groupId: String) -> Unit,
    onNavigateToScanQr: (groupId: String) -> Unit,
    onNavigateToRequests: () -> Unit,
    onNavigateToPendingRequests: () -> Unit = onNavigateToRequests,
    onNavigateToGroups: () -> Unit,
    onNavigateToCreateGroup: () -> Unit = onNavigateToGroups,
    onNavigateToJoinGroup: () -> Unit = onNavigateToGroups,
    onNavigateToHistory: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToRequestDetail: (requestId: String) -> Unit,
    onNavigateToPayerPayment: (requestId: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = authRepository.currentUser
    val userUid = currentUser?.uid ?: ""
    val currentFullName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Member"
    val userName = remember(currentUser) {
        val name = currentUser?.displayName?.trim()
        if (!name.isNullOrBlank()) {
            name.split(" ").firstOrNull() ?: name
        } else {
            "Asmit"
        }
    }

    val userGroups by groupRepository.getUserGroupsFlow(userUid).collectAsState(initial = emptyList())
    val allRequests by paymentRepository.getUserAllRequestsFlow(userUid).collectAsState(initial = emptyList())
    var selectedNavTab by remember { mutableIntStateOf(0) }
    var busyRequestId by remember { mutableStateOf<String?>(null) }

    val pendingForMe = remember(allRequests, userUid) {
        allRequests.filter { it.selectedPayerUid == userUid && it.isPendingActive }
    }
    val activePendingRequests = remember(allRequests) {
        allRequests.filter { it.isPendingActive }
    }
    val activePendingCount = activePendingRequests.size
    // Rejected requests disappear from Home page immediately while remaining visible on Requests page
    val recentActivityRequests = remember(allRequests) {
        allRequests.filter { !it.isRejected }.take(15)
    }
    val activityDateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    val firstGroupId = userGroups.firstOrNull()?.groupId ?: ""

    fun handleMarkAsPaid(req: PaymentRequest) {
        if (busyRequestId != null) return
        busyRequestId = req.requestId
        scope.launch {
            val res = paymentRepository.markAsPaid(req.requestId, userUid, currentFullName)
            busyRequestId = null
            if (res.isSuccess) {
                Toast.makeText(context, "Marked as Paid", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    context,
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to update status",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun handleReject(req: PaymentRequest) {
        if (busyRequestId != null) return
        busyRequestId = req.requestId
        scope.launch {
            val res = paymentRepository.rejectRequest(
                requestId = req.requestId,
                payerUid = userUid,
                payerName = currentFullName,
                reason = "Rejected from home screen"
            )
            busyRequestId = null
            if (res.isSuccess) {
                Toast.makeText(context, "Request Rejected", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    context,
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to reject request",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            PayAlertBrandHeader(
                onProfileClick = onNavigateToProfile
            )
        },
        bottomBar = {
            PayAlertBottomNavigation(
                selectedTab = selectedNavTab,
                onTabSelected = { tab ->
                    selectedNavTab = tab
                    when (tab) {
                        0 -> { /* Already on Home */ }
                        1 -> onNavigateToRequests()
                        2 -> onNavigateToGroups()
                        3 -> onNavigateToHistory()
                        4 -> onNavigateToProfile()
                    }
                }
            )
        },
        containerColor = Color.White
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.White)
        ) {
            // 1. HERO GREETING WITH 3D UPI & ALERT BELL
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFEBF2FF),
                                    Color(0xFFF7FAFF),
                                    Color.White
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left typography
                        val dynamicGreeting = remember {
                            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                            when {
                                hour in 5..11 -> "Good morning,"
                                hour in 12..16 -> "Good afternoon,"
                                else -> "Good evening,"
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1.15f)
                        ) {
                            Text(
                                text = dynamicGreeting,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OceanBlue
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$userName!",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "👋",
                                    fontSize = 26.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Send. Request. Pay. Seamlessly.",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF64748B)
                            )
                        }

                        // Right 3D Phone & Alert Bell Graphic
                        Box(
                            modifier = Modifier
                                .weight(0.95f)
                                .height(130.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            HeroPaymentIllustration()
                        }
                    }
                }
            }

            // 2. PRIMARY ACTION CARDS (Two columns)
            item {
                Spacer(modifier = Modifier.height(10.dp))
                val showGroupOnboardingActions = userGroups.isEmpty() && allRequests.isEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (showGroupOnboardingActions) {
                        // Left: "Create Group" (Primary onboarding card for new users without groups/data)
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .weight(1.08f)
                                .height(102.dp)
                                .shadow(8.dp, RoundedCornerShape(22.dp), spotColor = OceanBlue.copy(alpha = 0.35f))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF1E6BFB), Color(0xFF0C55E8))),
                                    RoundedCornerShape(22.dp)
                                )
                                .clickable { onNavigateToCreateGroup() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = OceanBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Create",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Group",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.92f),
                                        lineHeight = 16.sp
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Right: "Join Group" (Secondary onboarding card for new users without groups/data)
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5FD)),
                            border = BorderStroke(1.dp, Color(0xFFE2EDFC)),
                            modifier = Modifier
                                .weight(1.0f)
                                .height(102.dp)
                                .clickable { onNavigateToJoinGroup() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GroupAdd,
                                    contentDescription = null,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(30.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Join",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "Group",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        // Left: "Create Payment Request"
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .weight(1.18f)
                                .height(102.dp)
                                .shadow(8.dp, RoundedCornerShape(22.dp), spotColor = OceanBlue.copy(alpha = 0.35f))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF1E6BFB), Color(0xFF0C55E8))),
                                    RoundedCornerShape(22.dp)
                                )
                                .clickable { onNavigateToCreateRequest(firstGroupId) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Circular white + badge
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = OceanBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Create",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Payment Request",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.92f),
                                        lineHeight = 15.sp
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Right: "Scan QR"
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5FD)),
                            border = BorderStroke(1.dp, Color(0xFFE2EDFC)),
                            modifier = Modifier
                                .weight(0.92f)
                                .height(102.dp)
                                .clickable { onNavigateToScanQr(firstGroupId) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(32.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Scan",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "QR",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. PENDING REQUESTS BANNER CARD
            item {
                Spacer(modifier = Modifier.height(18.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F5FE)),
                    border = BorderStroke(1.dp, Color(0xFFE5ECF9)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable { onNavigateToPendingRequests() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Blue bell box with live count badge
                        Box(modifier = Modifier.size(48.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFDCE6FC))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            if (activePendingCount > 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                ) {
                                    Text(
                                        text = activePendingCount.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pending Requests",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    pendingForMe.isNotEmpty() ->
                                        "${pendingForMe.size} ${if (pendingForMe.size == 1) "request is" else "requests are"} waiting for your approval"
                                    activePendingCount > 0 ->
                                        "$activePendingCount active pending ${if (activePendingCount == 1) "request" else "requests"}"
                                    else -> "All caught up! No pending requests"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF475569)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // View -> Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFD6E4FF))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "View",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OceanBlue
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Pending Requests Cards (disappear immediately when marked as paid or rejected)
            if (activePendingRequests.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                }
                items(
                    count = minOf(activePendingRequests.size, 3),
                    key = { idx -> "pending_${activePendingRequests[idx].requestId}" }
                ) { idx ->
                    val req = activePendingRequests[idx]
                    val reqGroupName = req.groupName.takeIf { it.isNotBlank() && it != "Group" }
                        ?: userGroups.firstOrNull { it.groupId == req.groupId }?.groupName
                        ?: "Group"
                    val formattedTime = req.createdAt?.let { activityDateFormat.format(it) } ?: "Just now"
                    val isPayer = userUid.isNotBlank() && req.selectedPayerUid == userUid
                    ActivityItemCard(
                        avatarText = req.requesterName.take(1).uppercase().ifBlank { "U" },
                        groupName = reqGroupName,
                        status = req.statusEnum,
                        isPayer = isPayer,
                        isActionLoading = busyRequestId == req.requestId,
                        title = if (req.requesterUid == userUid) {
                            "To ${req.merchantName.ifBlank { req.selectedPayerName }}"
                        } else {
                            req.requesterName
                        },
                        subtitle = "₹${req.amount.toInt()} • ${req.description.ifBlank { "Payment Request" }}",
                        time = formattedTime,
                        onPayClick = { onNavigateToPayerPayment(req.requestId) },
                        onMarkAsPaidClick = { handleMarkAsPaid(req) },
                        onRejectClick = { handleReject(req) },
                        onClick = { onNavigateToRequestDetail(req.requestId) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // 4. RECENT ACTIVITY HEADER
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Activity",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigateToHistory() }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "See All",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // 5. ACTIVITY LIST CARDS (Live real-time data, rejected items omitted from Home)
            if (recentActivityRequests.isNotEmpty()) {
                items(
                    count = recentActivityRequests.size,
                    key = { index -> "activity_${recentActivityRequests[index].requestId}" }
                ) { index ->
                    val req = recentActivityRequests[index]
                    val reqGroupName = req.groupName.takeIf { it.isNotBlank() && it != "Group" }
                        ?: userGroups.firstOrNull { it.groupId == req.groupId }?.groupName
                        ?: "Group"
                    val formattedTime = req.createdAt?.let { activityDateFormat.format(it) } ?: "Recent"
                    val isPayer = userUid.isNotBlank() && req.selectedPayerUid == userUid
                    ActivityItemCard(
                        avatarText = req.requesterName.take(1).uppercase().ifBlank { "U" },
                        groupName = reqGroupName,
                        status = req.statusEnum,
                        isPayer = isPayer,
                        isActionLoading = busyRequestId == req.requestId,
                        title = if (req.requesterUid == userUid) "Payment to ${req.merchantName.ifBlank { req.selectedPayerName }}" else req.requesterName,
                        subtitle = "₹${req.amount.toInt()} • ${req.description.ifBlank { "Payment Request" }}",
                        time = formattedTime,
                        onPayClick = { onNavigateToPayerPayment(req.requestId) },
                        onMarkAsPaidClick = { handleMarkAsPaid(req) },
                        onRejectClick = { handleReject(req) },
                        onClick = { onNavigateToRequestDetail(req.requestId) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clickable { onNavigateToCreateRequest(firstGroupId) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No Recent Activity Yet",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap 'Create Payment Request' above to notify a group member in real time.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // 6. PROMO / BRAND FEATURE BANNER
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFE3EDFE),
                                    Color(0xFFCCE0FF)
                                )
                            ),
                            RoundedCornerShape(20.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(
                                text = "Powering Smarter Payments with PayAlert ✨",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                lineHeight = 19.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fast • Secure • Easy",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF475569)
                            )
                        }

                        // Mini Promo Illustration
                        Box(
                            modifier = Modifier
                                .weight(0.7f)
                                .height(56.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            PromoPhoneGraphic()
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Single activity transaction card matching the design specification.
 */
@Composable
fun ActivityItemCard(
    avatarText: String = "",
    groupName: String = "",
    status: PaymentRequestStatus = PaymentRequestStatus.PENDING,
    isPayer: Boolean = false,
    isActionLoading: Boolean = false,
    isGroupIcon: Boolean = false,
    title: String,
    subtitle: String,
    time: String,
    onPayClick: (() -> Unit)? = null,
    onMarkAsPaidClick: (() -> Unit)? = null,
    onRejectClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val isPaid = status == PaymentRequestStatus.VERIFIED_PAID
    val isRejected = status == PaymentRequestStatus.REJECTED || status == PaymentRequestStatus.PAYMENT_FAILED
    val isProofSent = status == PaymentRequestStatus.PROOF_SUBMITTED
    val isPaymentInitiated = status == PaymentRequestStatus.APPROVED
    val showPayerButtons = isPayer && (
        status == PaymentRequestStatus.PENDING ||
            status == PaymentRequestStatus.APPROVED ||
            status == PaymentRequestStatus.PROOF_SUBMITTED
        )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE6EDF9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .animateContentSize()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = if (showPayerButtons) 10.dp else 14.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar
                when {
                    isGroupIcon -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEDE9FE))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = Color(0xFF7C3AED),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    isPaid -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    isRejected -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFEE2E2))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    else -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDBEAFE))
                        ) {
                            Text(
                                text = avatarText.ifBlank { "S" },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = OceanBlue
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Details Column
                Column(modifier = Modifier.weight(1f)) {
                    if (groupName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFEEF4FF))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = OceanBlue,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = groupName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OceanBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Status Pill + Timestamp Column
                Column(horizontalAlignment = Alignment.End) {
                    val (pillBg, pillColor, pillText, pillIcon) = when {
                        isPaid -> Quadruple(
                            Color(0xFFDCFCE7),
                            Color(0xFF16A34A),
                            "Paid",
                            Icons.Default.CheckCircle
                        )
                        isRejected -> Quadruple(
                            Color(0xFFFEE2E2),
                            Color(0xFFDC2626),
                            "Rejected",
                            Icons.Default.Close
                        )
                        isProofSent -> Quadruple(
                            Color(0xFFEDE9FE),
                            Color(0xFF7C3AED),
                            "Proof Sent",
                            Icons.Default.CheckCircle
                        )
                        isPaymentInitiated -> Quadruple(
                            Color(0xFFEBF2FE),
                            OceanBlue,
                            "Paid? Confirm",
                            Icons.Default.Schedule
                        )
                        status == PaymentRequestStatus.EXPIRED -> Quadruple(
                            Color(0xFFF1F5F9),
                            Color(0xFF64748B),
                            "Expired",
                            Icons.Default.Schedule
                        )
                        else -> Quadruple(
                            Color(0xFFEBF2FE),
                            OceanBlue,
                            "Pending",
                            Icons.Default.Schedule
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillBg)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = pillIcon,
                                contentDescription = null,
                                tint = pillColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = pillText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pillColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = time,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // Bottom Payer Action Buttons (1. Pay / Mark as Paid, 2. Reject)
            if (showPayerButtons) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (status == PaymentRequestStatus.PENDING) {
                        Button(
                            onClick = { onPayClick?.invoke() },
                            enabled = !isActionLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBlue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payment,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        Button(
                            onClick = { onMarkAsPaidClick?.invoke() },
                            enabled = !isActionLoading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            if (isActionLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark as Paid", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onRejectClick?.invoke() },
                        enabled = !isActionLoading,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFFEF2F2),
                            contentColor = Color(0xFFDC2626)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reject", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * 3D Smartphone & Alert Bell Illustration in Hero Section
 */
@Composable
fun HeroPaymentIllustration() {
    val heroAnim = rememberInfiniteTransition(label = "heroIllustration")
    val bellBobY by heroAnim.animateFloat(
        initialValue = 13f,
        targetValue = 19f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellBob"
    )
    val chimeAlpha by heroAnim.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chimeAlpha"
    )

    Box(
        modifier = Modifier
            .size(width = 130.dp, height = 120.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft background ambient glow
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFD4E6FE).copy(alpha = 0.8f),
                            Color(0xFFE8F1FE).copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )

        // 3D Tilted Smartphone Graphic
        Box(
            modifier = Modifier
                .graphicsLayer(rotationZ = 16f, translationX = -12f, translationY = -4f)
                .size(width = 68.dp, height = 104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(2.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                .shadow(6.dp, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(4.dp)
            ) {
                // Top camera notch pill
                Box(
                    modifier = Modifier
                        .size(width = 16.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF0F172A))
                )
                Spacer(modifier = Modifier.height(14.dp))

                // UPI Brand Logo Mockup
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "UPI",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    // Orange & Green diagonal tricolor stripes
                    Canvas(modifier = Modifier.size(width = 6.dp, height = 9.dp)) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, size.height * 0.5f)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(path, color = Color(0xFF22C55E))
                    }
                }
            }
        }

        // 3D-styled Blue Alert Bell with animated chime soundwaves
        Box(
            modifier = Modifier
                .graphicsLayer(translationX = 26f, translationY = bellBobY)
                .size(46.dp),
            contentAlignment = Alignment.Center
        ) {
            // Chime lines Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val blue = Color(0xFF1E6BFB).copy(alpha = chimeAlpha)
                // Draw radiating chime wave curves
                drawArc(
                    color = blue,
                    startAngle = -60f,
                    sweepAngle = 40f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.72f, size.height * 0.1f),
                    size = androidx.compose.ui.geometry.Size(14f, 24f),
                    style = Stroke(width = 3f)
                )
                drawArc(
                    color = blue,
                    startAngle = 180f,
                    sweepAngle = 40f,
                    useCenter = false,
                    topLeft = Offset(-4f, size.height * 0.1f),
                    size = androidx.compose.ui.geometry.Size(14f, 24f),
                    style = Stroke(width = 3f)
                )
            }

            // Bell icon in rich 3D Ocean Blue
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF3B82F6),
                                Color(0xFF1E6BFB),
                                Color(0xFF0C55E8)
                            )
                        )
                    )
                    .shadow(8.dp, CircleShape, spotColor = OceanBlue)
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Small promo illustration with Phone & Verified Shield.
 */
@Composable
fun PromoPhoneGraphic() {
    Box(
        modifier = Modifier.size(width = 80.dp, height = 54.dp),
        contentAlignment = Alignment.Center
    ) {
        // Mini Phone
        Box(
            modifier = Modifier
                .graphicsLayer(rotationZ = 12f, translationX = -8f)
                .size(width = 44.dp, height = 50.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.5.dp, Color(0xFF0F172A), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "UPI",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF0F172A)
            )
        }

        // Blue verified shield
        Box(
            modifier = Modifier
                .graphicsLayer(translationX = 14f, translationY = 8f)
                .size(24.dp)
                .clip(CircleShape)
                .background(OceanBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/**
 * Bottom 5-Tab Navigation Bar matching design specification:
 * [Home] [Requests] [Groups] [History] [Profile]
 */
@Composable
fun PayAlertBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = Icons.Default.Home,
                label = "Home",
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) }
            )
            BottomNavItem(
                icon = Icons.Default.SwapHoriz,
                label = "Requests",
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) }
            )
            BottomNavItem(
                icon = Icons.Default.Group,
                label = "Groups",
                isSelected = selectedTab == 2,
                onClick = { onTabSelected(2) }
            )
            BottomNavItem(
                icon = Icons.Default.History,
                label = "History",
                isSelected = selectedTab == 3,
                onClick = { onTabSelected(3) }
            )
            BottomNavItem(
                icon = Icons.Default.Person,
                label = "Profile",
                isSelected = selectedTab == 4,
                onClick = { onTabSelected(4) }
            )
        }
    }
}

@Composable
fun BottomNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = OceanBlue
    val inactiveColor = Color(0xFF64748B)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // Active indicator line
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(activeColor)
            )
            Spacer(modifier = Modifier.height(4.dp))
        } else {
            Spacer(modifier = Modifier.height(7.dp))
        }

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) activeColor else inactiveColor
        )
    }
}

