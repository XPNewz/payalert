package com.payalert.app.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.model.RequestEvent
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.SecondaryButton
import com.payalert.app.ui.components.StatusBadge
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RequestDetailScreen(
    requestId: String,
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    onBack: () -> Unit,
    onNavigateToPayment: (String) -> Unit,
    onNavigateToProof: (String) -> Unit
) {
    val currentUid = authRepository.currentUser?.uid ?: ""
    val request by paymentRepository.getPaymentRequestFlow(requestId).collectAsState(initial = null)
    val events by paymentRepository.getRequestEventsFlow(requestId).collectAsState(initial = emptyList())

    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Request Details", onBack = onBack)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
        ) {
            if (request == null) {
                CircularProgressIndicator(
                    color = CyanLaser,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val req = request!!
                val isPayer = req.selectedPayerUid == currentUid

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = String.format("₹%.2f", req.amount),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = CyanLaser
                                )
                                StatusBadge(status = req.statusEnum)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            ReqRow("Merchant", req.merchantName)
                            ReqRow("Merchant UPI ID", req.merchantUpiId)
                            ReqRow("Purpose", req.description)
                            ReqRow("Requested by", req.requesterName)
                            ReqRow("Selected Payer", req.selectedPayerName)
                            ReqRow("Group", req.groupName.ifBlank { "Payment Group" })
                            if (req.transactionRef.isNotBlank()) {
                                ReqRow("Transaction Ref", req.transactionRef)
                            }
                            ReqRow("Created At", req.createdAt?.let { dateFormat.format(it) } ?: "Recently")
                        }
                    }

                    // Action Buttons depending on role & status
                    if (isPayer && req.statusEnum in listOf(PaymentRequestStatus.PENDING, PaymentRequestStatus.APPROVED)) {
                        PrimaryButton(
                            text = "Open Payment Screen",
                            icon = { Icon(Icons.Default.Payment, contentDescription = null, tint = Color.White) },
                            onClick = { onNavigateToPayment(req.requestId) }
                        )
                    }

                    if (req.proofImageUrl != null) {
                        SecondaryButton(
                            text = "View Submitted Payment Proof",
                            onClick = { onNavigateToProof(req.requestId) }
                        )
                    }

                    // Event History Audit Trail
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.History, contentDescription = null, tint = CyanLaser)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Audit Trail & Timeline",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (events.isEmpty()) {
                                Text(
                                    text = "No history events recorded yet",
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                            } else {
                                events.forEachIndexed { index, event ->
                                    TimelineItem(event = event, dateFormat = dateFormat, isLast = index == events.lastIndex)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun TimelineItem(event: RequestEvent, dateFormat: SimpleDateFormat, isLast: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(NavyPrimary)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(CardBorder)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 12.dp)) {
            Text(
                text = event.details.ifBlank { event.eventType },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Row {
                Text(
                    text = event.actorName,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                Text(
                    text = " • ${event.timestamp?.let { dateFormat.format(it) } ?: "Just now"}",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun ReqRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextMuted,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
