package com.payalert.app.ui.screens.group

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.Group
import com.payalert.app.data.model.GroupInvitation
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.service.PaymentAlertManager
import com.payalert.app.ui.components.DashboardSkeletonLoading
import com.payalert.app.ui.components.PulsingDot
import com.payalert.app.ui.components.RequestCard
import com.payalert.app.ui.components.TimedLoadingScene
import com.payalert.app.ui.theme.ActionInviteGradient
import com.payalert.app.ui.theme.ActionMembersGradient
import com.payalert.app.ui.theme.ActionScanGradient
import com.payalert.app.ui.theme.ActionUpiGradient
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.HeroCardGradient
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import com.payalert.app.ui.theme.TopBarHeroGradient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun DashboardScreen(
    groupId: String,
    authRepository: AuthRepository,
    groupRepository: GroupRepository,
    paymentRepository: PaymentRepository,
    onBack: () -> Unit,
    onViewGroupMembers: (String) -> Unit,
    onCreatePaymentRequest: (String) -> Unit,
    onRequestClick: (String) -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by authRepository.authStateFlow.collectAsState(initial = authRepository.currentUser)
    val currentUid = currentUser?.uid ?: authRepository.currentUser?.uid ?: ""
    val scope = rememberCoroutineScope()

    val userGroups by remember(currentUid) {
        if (currentUid.isNotBlank()) {
            groupRepository.getUserGroupsFlow(currentUid)
        } else {
            kotlinx.coroutines.flow.flowOf<List<Group>?>(null)
        }
    }.collectAsState(initial = null)

    val currentGroup = remember(userGroups, groupId) {
        userGroups?.find { it.groupId == groupId }
    }

    var activeInvite by remember { mutableStateOf<GroupInvitation?>(null) }
    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var isLoadTimedOut by remember { mutableStateOf(false) }
    var requestToDelete by remember { mutableStateOf<PaymentRequest?>(null) }
    var inviteCopiedRecently by remember { mutableStateOf(false) }

    LaunchedEffect(userGroups, currentUid) {
        if (userGroups == null) {
            delay(4000)
            if (userGroups == null) {
                isLoadTimedOut = true
            }
        } else {
            isLoadTimedOut = false
        }
    }

    LaunchedEffect(groupId) {
        if (groupId.isNotBlank()) {
            val res = groupRepository.getActiveInvitation(groupId)
            activeInvite = res.getOrNull()
        }
    }

    val requests by remember(groupId) {
        if (groupId.isNotBlank()) {
            paymentRepository.getGroupRequestsFlow(groupId)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    // Trigger ring alert when a pending request is directed to the current user
    LaunchedEffect(requests, currentUid) {
        if (currentUid.isNotBlank()) {
            val pendingForMe = requests.filter {
                it.selectedPayerUid == currentUid &&
                        it.statusEnum == PaymentRequestStatus.PENDING &&
                        !it.isExpired
            }
            for (req in pendingForMe) {
                PaymentAlertManager.triggerIncomingAlert(context, req)
            }
        }
    }

    // Active pending request targeted directly at the current user
    val urgentRequestForMe = remember(requests, currentUid) {
        requests.firstOrNull {
            it.selectedPayerUid == currentUid &&
                    it.statusEnum == PaymentRequestStatus.PENDING &&
                    !it.isExpired
        }
    }

    val pendingCount = requests.count { it.statusEnum == PaymentRequestStatus.PENDING }
    val myAlertsCount = requests.count {
        it.selectedPayerUid == currentUid &&
                it.statusEnum in listOf(PaymentRequestStatus.PENDING, PaymentRequestStatus.APPROVED)
    }
    val paidCount = requests.count { it.statusEnum == PaymentRequestStatus.VERIFIED_PAID }

    val filteredRequests = when (selectedFilterIndex) {
        1 -> requests.filter { it.statusEnum == PaymentRequestStatus.PENDING }
        2 -> requests.filter {
            it.selectedPayerUid == currentUid &&
                    it.statusEnum in listOf(PaymentRequestStatus.PENDING, PaymentRequestStatus.APPROVED)
        }
        3 -> requests.filter { it.statusEnum == PaymentRequestStatus.VERIFIED_PAID }
        else -> requests
    }

    fun copyCode(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Group Pass Code", code))
        inviteCopiedRecently = true
        Toast.makeText(context, "Group Pass Code copied: $code", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TopBarHeroGradient)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Back to Groups & Group Name Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SurfaceMuted)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Groups",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = currentGroup?.groupName ?: "Group Dashboard",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PulsingDot(color = EmeraldAccent, size = 6.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${currentGroup?.memberUids?.size ?: 1} members active",
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Right Actions: Members & Profile
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onViewGroupMembers(groupId) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SurfaceMuted)
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = "Group Members",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = onNavigateToProfile,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SurfaceMuted)
                                .border(1.dp, CardBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Profile",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onCreatePaymentRequest(groupId) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White
                    )
                },
                text = {
                    Text(
                        text = "Scan & Request",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                containerColor = NavyPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
        ) {
            if (userGroups == null && !isLoadTimedOut) {
                DashboardSkeletonLoading(onRetry = { isLoadTimedOut = false })
            } else if (userGroups == null && isLoadTimedOut) {
                TimedLoadingScene(
                    primaryMessage = "Connecting to PayAlert Network",
                    onRetry = { isLoadTimedOut = false }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 1. URGENT INCOMING ALERT BANNER (No emojis, sleek dark alert card)
                    if (urgentRequestForMe != null) {
                        item {
                            UrgentIncomingAlertHeroCard(
                                request = urgentRequestForMe,
                                onClick = { onRequestClick(urgentRequestForMe.requestId) }
                            )
                        }
                    }

                    // 2. QUICK ACTIONS HUB
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                QuickActionItem(
                                    title = "Scan QR",
                                    subtitle = "At Counter",
                                    gradient = ActionScanGradient,
                                    icon = Icons.Default.QrCodeScanner,
                                    onClick = { onCreatePaymentRequest(groupId) },
                                    modifier = Modifier.weight(1f)
                                )

                                QuickActionItem(
                                    title = "UPI ID",
                                    subtitle = "Type Manual",
                                    gradient = ActionUpiGradient,
                                    icon = Icons.Default.AlternateEmail,
                                    onClick = { onCreatePaymentRequest(groupId) },
                                    modifier = Modifier.weight(1f)
                                )

                                QuickActionItem(
                                    title = "Invite",
                                    subtitle = "Copy Code",
                                    gradient = ActionInviteGradient,
                                    icon = if (inviteCopiedRecently) Icons.Default.Check else Icons.Default.Share,
                                    onClick = {
                                        val code = activeInvite?.code?.takeIf { it.isNotBlank() && it != "------" }
                                            ?: groupId
                                        if (code.isNotBlank()) copyCode(code)
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                QuickActionItem(
                                    title = "Members",
                                    subtitle = "View All",
                                    gradient = ActionMembersGradient,
                                    icon = Icons.Default.People,
                                    onClick = { onViewGroupMembers(groupId) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 3. GROUP PASS CODE TILE
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HeroCardGradient)
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "GROUP PASS CODE",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CyanLaser,
                                            letterSpacing = 1.sp
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = activeInvite?.code ?: groupId.takeLast(6).uppercase(),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace,
                                            color = Color.White,
                                            letterSpacing = 2.sp,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }

                                    // 1-Tap Copy Button
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceMuted)
                                            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                                            .clickable {
                                                val code = activeInvite?.code?.takeIf { it.isNotBlank() && it != "------" }
                                                    ?: groupId
                                                if (code.isNotBlank()) copyCode(code)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (inviteCopiedRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (inviteCopiedRecently) "Copied" else "Copy",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. FILTER TABS (NO EMOJIS, Professional dark styling)
                    item {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Payment Requests",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${requests.size} total",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val filterTabs = listOf(
                                "All (${requests.size})" to 0,
                                "Pending ($pendingCount)" to 1,
                                "For Me ($myAlertsCount)" to 2,
                                "Paid ($paidCount)" to 3
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filterTabs) { (title, index) ->
                                    val isSelected = selectedFilterIndex == index
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (isSelected) NavyPrimary else SurfaceMuted)
                                            .border(
                                                BorderStroke(1.dp, if (isSelected) NavyPrimary else CardBorder),
                                                RoundedCornerShape(20.dp)
                                            )
                                            .clickable { selectedFilterIndex = index }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = if (isSelected) Color.White else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. TRANSACTION FEED
                    if (filteredRequests.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = CardBackground),
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(NavyPrimary.copy(alpha = 0.12f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = null,
                                            tint = NavyPrimary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = if (selectedFilterIndex == 0) "No Payment Requests Yet" else "No Requests In This Filter",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Are you at a shop counter? Tap below to scan the merchant UPI QR code and notify a group member to pay.",
                                        fontSize = 13.sp,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 18.sp
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = { onCreatePaymentRequest(groupId) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                                    ) {
                                        Icon(
                                            Icons.Default.QrCodeScanner,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Scan QR to Request",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredRequests, key = { it.requestId }) { req ->
                            RequestCard(
                                request = req,
                                currentUid = currentUid,
                                onClick = { onRequestClick(req.requestId) },
                                onDeleteClick = { requestToDelete = req }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(60.dp)) // space for FAB
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (requestToDelete != null) {
        val target = requestToDelete!!
        AlertDialog(
            onDismissRequest = { requestToDelete = null },
            containerColor = CardBackground,
            title = {
                Text(
                    text = "Delete Payment Request",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this payment request for ₹${String.format(Locale.US, "%.2f", target.amount)} at ${target.merchantName}?",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = requestToDelete
                        requestToDelete = null
                        if (toDelete != null) {
                            scope.launch {
                                val res = paymentRepository.deletePaymentRequest(toDelete.requestId)
                                if (res.isSuccess) {
                                    Toast.makeText(context, "Payment request deleted", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to delete: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { requestToDelete = null }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun QuickActionItem(
    title: String,
    subtitle: String,
    gradient: Brush,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(gradient)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitle,
            fontSize = 9.sp,
            color = TextMuted,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun UrgentIncomingAlertHeroCard(
    request: PaymentRequest,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "urgentAlertPulse")
    val pulseBorderAlpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "urgentPulseAlpha"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1708)),
        border = BorderStroke(2.dp, Color(0xFFF59E0B).copy(alpha = pulseBorderAlpha)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF332200))
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsingDot(color = Color(0xFFF59E0B), size = 6.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "PAYMENT REQUEST FOR YOU",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF59E0B),
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${request.requesterName} is at ${request.merchantName}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                Text(
                    text = "Amount: ₹${String.format(Locale.US, "%.2f", request.amount)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFBBF24)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF59E0B))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "PAY NOW",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
    }
}
