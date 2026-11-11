package com.payalert.app.ui.screens.request

import android.widget.Toast
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.ui.screens.home.PayAlertBottomNavigation
import com.payalert.app.ui.theme.DiscordBlue
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Requests Screen: Shows all payment requests sent or received across all groups.
 */
@Composable
fun RequestsScreen(
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    groupRepository: GroupRepository,
    initialStatusFilter: String = "ALL",
    onNavigateToHome: () -> Unit,
    onNavigateToGroups: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToPayerPayment: (String) -> Unit,
    onNavigateToUploadProof: (String) -> Unit,
    onNavigateToRequestDetail: (String) -> Unit,
    onNavigateToProofDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = authRepository.currentUser
    val currentUid = currentUser?.uid ?: ""
    val currentName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Payer"
    val allRequests by paymentRepository.getUserAllRequestsFlow(currentUid).collectAsState(initial = emptyList())
    val userGroups by groupRepository.getUserGroupsFlow(currentUid).collectAsState(initial = emptyList())
    var busyRequestId by remember { mutableStateOf<String?>(null) }

    // Tabs: 0 -> All, 1 -> Received (To Pay), 2 -> Sent (Requested)
    var selectedTab by remember { mutableIntStateOf(0) }
    // Status Filter: "ALL", "PENDING", "APPROVED", "COMPLETED", "REJECTED"
    var selectedStatusFilter by remember(initialStatusFilter) { mutableStateOf(initialStatusFilter) }
    // Group Filter: "" for all groups, or specific groupId
    var selectedGroupFilter by remember { mutableStateOf("") }

    val filteredList = remember(allRequests, selectedTab, selectedStatusFilter, selectedGroupFilter, currentUid) {
        allRequests.filter { req ->
            val matchesTab = when (selectedTab) {
                1 -> req.selectedPayerUid == currentUid // Received
                2 -> req.requesterUid == currentUid // Sent
                else -> true // All
            }
            val matchesStatus = when (selectedStatusFilter.uppercase()) {
                "ALL" -> true
                "PENDING" -> req.isPendingActive
                "COMPLETED" -> req.isPaidOrDone
                "REJECTED" -> req.isRejected
                "APPROVED" -> req.statusEnum == PaymentRequestStatus.APPROVED
                else -> req.status.equals(selectedStatusFilter, ignoreCase = true)
            }
            val matchesGroup = if (selectedGroupFilter.isBlank()) {
                true
            } else {
                req.groupId == selectedGroupFilter
            }
            matchesTab && matchesStatus && matchesGroup
        }
    }

    val receivedCount = remember(allRequests, currentUid) {
        allRequests.count { it.selectedPayerUid == currentUid && it.isPendingActive }
    }
    val sentCount = remember(allRequests, currentUid) {
        allRequests.count { it.requesterUid == currentUid }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Requests Hub",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Sent & received across all your groups",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    }

                    if (receivedCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFFEF2F2))
                                .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(20.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$receivedCount pending to pay",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Segmented Tabs: All, Received, Sent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF1F5FD))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TabPill(
                        title = "All (${allRequests.size})",
                        isSelected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 }
                    )
                    TabPill(
                        title = "Received (${allRequests.count { it.selectedPayerUid == currentUid }})",
                        isSelected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 }
                    )
                    TabPill(
                        title = "Sent ($sentCount)",
                        isSelected = selectedTab == 2,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 2 }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Status Filter Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    val filters = listOf("ALL", "PENDING", "APPROVED", "COMPLETED", "REJECTED")
                    items(filters) { f ->
                        val isSelected = selectedStatusFilter == f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) OceanBlue else Color(0xFFF8FAFC))
                                .border(
                                    1.dp,
                                    if (isSelected) OceanBlue else Color(0xFFE2E8F0),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedStatusFilter = f }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (f == "ALL") "All Status" else f.lowercase().replaceFirstChar { it.uppercase() },
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF475569)
                            )
                        }
                    }
                }

                // Optional Group Filter Chips if user has multiple groups
                if (userGroups.size > 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item {
                            val isAllGroups = selectedGroupFilter.isBlank()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isAllGroups) Color(0xFFEEF4FF) else Color(0xFFF8FAFC))
                                    .border(0.8.dp, if (isAllGroups) OceanBlue else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable { selectedGroupFilter = "" }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "All Groups",
                                    fontSize = 11.sp,
                                    fontWeight = if (isAllGroups) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isAllGroups) OceanBlue else Color(0xFF64748B)
                                )
                            }
                        }

                        items(userGroups, key = { it.groupId }) { grp ->
                            val isSelected = selectedGroupFilter == grp.groupId
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Color(0xFFEEF4FF) else Color(0xFFF8FAFC))
                                    .border(0.8.dp, if (isSelected) OceanBlue else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable { selectedGroupFilter = if (isSelected) "" else grp.groupId }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = grp.groupName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) OceanBlue else Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            PayAlertBottomNavigation(
                selectedTab = 1, // Requests Tab
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        1 -> { /* Already on Requests */ }
                        2 -> onNavigateToGroups()
                        3 -> onNavigateToHistory()
                        4 -> onNavigateToProfile()
                    }
                }
            )
        },
        containerColor = Color(0xFFF8FAFD)
    ) { innerPadding ->
        if (filteredList.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEEF4FF))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = OceanBlue,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Requests Found",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (selectedTab) {
                            1 -> "You don't have any pending requests to pay."
                            2 -> "You haven't sent any payment requests yet."
                            else -> "No requests match the selected filters."
                        },
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(filteredList, key = { it.requestId }) { req ->
                    val reqGroupName = req.groupName.takeIf { it.isNotBlank() && it != "Group" }
                        ?: userGroups.firstOrNull { it.groupId == req.groupId }?.groupName
                        ?: "Payment Group"
                    RequestCardHub(
                        request = req,
                        groupName = reqGroupName,
                        currentUid = currentUid,
                        isActionLoading = busyRequestId == req.requestId,
                        onPayNow = { onNavigateToPayerPayment(req.requestId) },
                        onMarkAsPaid = {
                            if (busyRequestId != null) return@RequestCardHub
                            busyRequestId = req.requestId
                            scope.launch {
                                val res = paymentRepository.markAsPaid(req.requestId, currentUid, currentName)
                                busyRequestId = null
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "Marked as Paid" else (res.exceptionOrNull()?.localizedMessage ?: "Failed to update"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onReject = {
                            if (busyRequestId != null) return@RequestCardHub
                            busyRequestId = req.requestId
                            scope.launch {
                                val res = paymentRepository.rejectRequest(
                                    requestId = req.requestId,
                                    payerUid = currentUid,
                                    payerName = currentName,
                                    reason = "Rejected from requests page"
                                )
                                busyRequestId = null
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "Request Rejected" else (res.exceptionOrNull()?.localizedMessage ?: "Failed to reject"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onViewDetails = { onNavigateToRequestDetail(req.requestId) },
                        onVerifyProof = { onNavigateToProofDetail(req.requestId) }
                    )
                }
            }
        }
    }
}

@Composable
fun TabPill(
    title: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color.White else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) OceanBlue else Color(0xFF64748B)
        )
    }
}

/**
 * Detailed Request Card in Requests Hub
 */
@Composable
fun RequestCardHub(
    request: PaymentRequest,
    groupName: String = "",
    currentUid: String,
    isActionLoading: Boolean = false,
    onPayNow: () -> Unit,
    onMarkAsPaid: () -> Unit,
    onReject: () -> Unit,
    onViewDetails: () -> Unit,
    onVerifyProof: () -> Unit
) {
    val isReceived = currentUid.isNotBlank() && request.selectedPayerUid == currentUid
    val isCompleted = request.isPaidOrDone
    val isRejected = request.isRejected
    val isProofSubmitted = request.statusEnum == PaymentRequestStatus.PROOF_SUBMITTED
    val isPaymentInitiated = request.statusEnum == PaymentRequestStatus.APPROVED
    val isPending = request.isPendingActive
    val displayGroupName = groupName.ifBlank { request.groupName.ifBlank { "Group" } }

    val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val formattedDate = remember(request.createdAt) {
        request.createdAt?.let { dateFormat.format(it) } ?: "Recent"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE6EDF9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { onViewDetails() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Group Tag + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Group badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFEEF4FF))
                        .border(1.dp, Color(0xFFD6E4FF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = null,
                        tint = OceanBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Group: $displayGroupName",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = OceanBlue
                    )
                }

                // Direction Pill (Received vs Sent)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isReceived) Color(0xFFFEF3C7) else Color(0xFFF1F5F9))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isReceived) Icons.Default.CallReceived else Icons.Default.CallMade,
                        contentDescription = null,
                        tint = if (isReceived) Color(0xFFD97706) else Color(0xFF64748B),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isReceived) "To Pay" else "Requested",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isReceived) Color(0xFFD97706) else Color(0xFF475569)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Body: Merchant & Requester Info + Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.merchantName.ifBlank { "Merchant" },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isReceived) "Requested by ${request.requesterName}" else "Assigned to ${request.selectedPayerName}",
                        fontSize = 13.sp,
                        color = Color(0xFF475569)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "From Group: $displayGroupName",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OceanBlue
                    )
                    if (request.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "\"${request.description}\"",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formattedDate,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${request.amount.toInt()}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Status Badge
                    when {
                        isCompleted -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFDCFCE7))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Paid",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A)
                                )
                            }
                        }
                        isProofSubmitted -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEDE9FE))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Proof Attached",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7C3AED)
                                )
                            }
                        }
                        isPaymentInitiated -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEBF2FE))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Paid? Confirm",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OceanBlue
                                )
                            }
                        }
                        isPending -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFEF3C7))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Pending",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706)
                                )
                            }
                        }
                        isRejected -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFEE2E2))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Rejected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = request.status,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons (Payer only for Pay / Mark as Paid / Reject)
            if (isReceived && (isPending || isProofSubmitted)) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (request.statusEnum == PaymentRequestStatus.PENDING) {
                        Button(
                            onClick = onPayNow,
                            enabled = !isActionLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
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
                            onClick = onMarkAsPaid,
                            enabled = !isActionLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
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
                        onClick = onReject,
                        enabled = !isActionLoading,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFFEF2F2),
                            contentColor = Color(0xFFDC2626)
                        ),
                        modifier = Modifier.weight(1f)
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
            } else if (!isReceived && isProofSubmitted) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onVerifyProof,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verify Payment Proof", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}
