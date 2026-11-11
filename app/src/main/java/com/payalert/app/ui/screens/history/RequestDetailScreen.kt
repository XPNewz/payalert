package com.payalert.app.ui.screens.history

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.StatusRejectedColor
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = authRepository.currentUser
    val currentUid = currentUser?.uid ?: ""
    val currentName = currentUser?.displayName ?: "Member"
    val request by paymentRepository.getPaymentRequestFlow(requestId).collectAsState(initial = null)
    val events by paymentRepository.getRequestEventsFlow(requestId).collectAsState(initial = emptyList())

    var actionInProgress by remember { mutableStateOf<String?>(null) }

    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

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
                val isPayer = currentUid.isNotBlank() && req.selectedPayerUid == currentUid

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = BorderStroke(1.dp, CardBorder),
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
                            ReqRow("Purpose", req.description.ifBlank { "Payment Request" })
                            ReqRow("Requested by", req.requesterName)
                            ReqRow("Selected Payer", req.selectedPayerName)
                            ReqRow("Group", req.groupName.ifBlank { "Payment Group" })
                            if (req.transactionRef.isNotBlank()) {
                                ReqRow("Transaction Ref", req.transactionRef)
                            }
                            ReqRow("Created At", req.createdAt?.let { dateFormat.format(it) } ?: "Recently")
                        }
                    }

                    // Re-open payment screen if payment was already initiated
                    if (isPayer && req.statusEnum == PaymentRequestStatus.APPROVED) {
                        PrimaryButton(
                            text = "Open Payment Screen Again",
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
                        border = BorderStroke(1.dp, CardBorder),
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

                    // Extra space for bottom floating buttons when visible
                    Spacer(modifier = Modifier.height(if (isPayer || req.isPaidOrDone || req.isRejected) 92.dp else 20.dp))
                }

                // Bottom Floating Action Buttons:
                // Pending -> 1. Pay, 2. Reject; After payment done -> 1. Mark as Paid, 2. Reject (Payer window only)
                if (isPayer || req.isPaidOrDone || req.isRejected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        if (isPayer && !req.isPaidOrDone && !req.isRejected) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (req.statusEnum == PaymentRequestStatus.PENDING) {
                                    // 1. Pay Floating Button
                                    Button(
                                        onClick = { onNavigateToPayment(req.requestId) },
                                        enabled = actionInProgress == null,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NavyPrimary,
                                            contentColor = Color.White
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(
                                            defaultElevation = 8.dp,
                                            pressedElevation = 10.dp
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Payment,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Pay",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    // 1. Mark as Paid Floating Button (shown after proceeding to pay)
                                    Button(
                                        onClick = {
                                            if (actionInProgress != null) return@Button
                                            actionInProgress = "PAID"
                                            scope.launch {
                                                val res = paymentRepository.markAsPaid(req.requestId, currentUid, currentName)
                                                actionInProgress = null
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
                                        },
                                        enabled = actionInProgress == null,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldAccent,
                                            contentColor = Color.White,
                                            disabledContainerColor = EmeraldAccent.copy(alpha = 0.6f)
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(
                                            defaultElevation = 8.dp,
                                            pressedElevation = 10.dp
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                    ) {
                                        if (actionInProgress == "PAID") {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Mark as Paid",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                            // 2. Reject Floating Button
                            Button(
                                onClick = {
                                    if (actionInProgress != null) return@Button
                                    actionInProgress = "REJECT"
                                    scope.launch {
                                        val res = paymentRepository.rejectRequest(
                                            requestId = req.requestId,
                                            payerUid = currentUid,
                                            payerName = currentName,
                                            reason = "Rejected from request details"
                                        )
                                        actionInProgress = null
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
                                },
                                enabled = actionInProgress == null,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StatusRejectedColor,
                                    contentColor = Color.White,
                                    disabledContainerColor = StatusRejectedColor.copy(alpha = 0.6f)
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 8.dp,
                                    pressedElevation = 10.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                if (actionInProgress == "REJECT") {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Reject",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        } else {
                            val isPaid = req.isPaidOrDone
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isPaid) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                shadowElevation = 6.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPaid) Color(0xFF86EFAC) else Color(0xFFFCA5A5)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp, horizontal = 16.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.Close,
                                        contentDescription = null,
                                        tint = if (isPaid) EmeraldAccent else StatusRejectedColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isPaid) "Marked as Paid" else "Request Rejected",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPaid) EmeraldAccent else StatusRejectedColor
                                    )
                                }
                            }
                        }
                    }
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
