package com.payalert.app.ui.screens.history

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.ui.screens.home.PayAlertBottomNavigation
import com.payalert.app.ui.screens.request.TabPill
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Payment History Screen: Displays all completed payments, receipts, and settlements.
 */
@Composable
fun PaymentHistoryScreen(
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    groupRepository: GroupRepository? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToRequests: () -> Unit,
    onNavigateToGroups: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToRequestDetail: (String) -> Unit
) {
    val currentUid = authRepository.currentUser?.uid ?: ""
    val allRequests by paymentRepository.getUserAllRequestsFlow(currentUid).collectAsState(initial = emptyList())
    val userGroups = if (groupRepository != null && currentUid.isNotBlank()) {
        groupRepository.getUserGroupsFlow(currentUid).collectAsState(initial = emptyList()).value
    } else {
        emptyList()
    }

    // Filter to completed/paid payments
    val completedPayments = remember(allRequests) {
        allRequests.filter {
            it.status.equals("COMPLETED", ignoreCase = true) ||
            it.status.equals("APPROVED", ignoreCase = true) ||
            it.status.equals("VERIFIED", ignoreCase = true) ||
            it.proofId != null
        }
    }

    // Tabs: 0 -> All Payments, 1 -> Paid by Me, 2 -> Received by Me
    var selectedTab by remember { mutableIntStateOf(0) }

    val filteredList = remember(completedPayments, selectedTab, currentUid) {
        when (selectedTab) {
            1 -> completedPayments.filter { it.selectedPayerUid == currentUid } // Paid by me
            2 -> completedPayments.filter { it.requesterUid == currentUid } // Received by me
            else -> completedPayments
        }
    }

    val totalPaidAmount = remember(completedPayments, currentUid) {
        completedPayments
            .filter { it.selectedPayerUid == currentUid }
            .sumOf { it.amount }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Payment History",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "All your completed payments and receipts",
                    fontSize = 13.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                // KPI Spending Summary Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFE8F1FE),
                                    Color(0xFFDCFCE7)
                                )
                            ),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Paid by You",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF475569)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "₹${totalPaidAmount.toInt()}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Transactions",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF475569)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${completedPayments.size}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = OceanBlue
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Segmented Tabs: All, Paid by Me, Received
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF1F5FD))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TabPill(
                        title = "All (${completedPayments.size})",
                        isSelected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 }
                    )
                    TabPill(
                        title = "Paid by Me (${completedPayments.count { it.selectedPayerUid == currentUid }})",
                        isSelected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 }
                    )
                    TabPill(
                        title = "Received (${completedPayments.count { it.requesterUid == currentUid }})",
                        isSelected = selectedTab == 2,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 2 }
                    )
                }
            }
        },
        bottomBar = {
            PayAlertBottomNavigation(
                selectedTab = 3, // History Tab
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        1 -> onNavigateToRequests()
                        2 -> onNavigateToGroups()
                        3 -> { /* Already on History */ }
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
                            .background(Color(0xFFDCFCE7))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payment,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Payment History",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Completed UPI payments and settled requests will appear here.",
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(filteredList, key = { it.requestId }) { req ->
                    val reqGroupName = req.groupName.takeIf { it.isNotBlank() && it != "Group" }
                        ?: userGroups.firstOrNull { it.groupId == req.groupId }?.groupName
                        ?: "Payment Group"
                    PaymentHistoryCard(
                        request = req,
                        groupName = reqGroupName,
                        currentUid = currentUid,
                        onClick = { onNavigateToRequestDetail(req.requestId) }
                    )
                }
            }
        }
    }
}

/**
 * Clean Payment History Item Card
 */
@Composable
fun PaymentHistoryCard(
    request: PaymentRequest,
    groupName: String = "",
    currentUid: String,
    onClick: () -> Unit
) {
    val isPayer = request.selectedPayerUid == currentUid
    val displayGroupName = groupName.ifBlank { request.groupName.ifBlank { "Group" } }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }
    val formattedDate = remember(request.createdAt) {
        request.createdAt?.let { dateFormat.format(it) } ?: "Recent"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEF2F8)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Success Checkmark Avatar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDCFCE7))
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPayer) "Payment to ${request.merchantName.ifBlank { request.requesterName }}" else "Received from ${request.selectedPayerName}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFEEF4FF))
                            .border(0.8.dp, Color(0xFFD6E4FF), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = OceanBlue,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = displayGroupName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OceanBlue
                            )
                        }
                    }
                    if (request.transactionRef.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "UTR: ${request.transactionRef.take(10)}...",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isPayer) "-₹${request.amount.toInt()}" else "+₹${request.amount.toInt()}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isPayer) Color(0xFF0F172A) else Color(0xFF16A34A)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFDCFCE7))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Paid",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF16A34A)
                    )
                }
            }
        }
    }
}

