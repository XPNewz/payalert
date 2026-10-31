package com.payalert.app.ui.screens.request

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.GroupMemberInfo
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.data.upi.UpiUriParser
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.QrCodeView
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ConfirmRequestScreen(
    groupId: String,
    groupName: String,
    merchantName: String,
    merchantUpiId: String,
    amount: Double,
    description: String,
    transactionRef: String,
    rawUri: String = "",
    selectedPayer: GroupMemberInfo,
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    onBack: () -> Unit,
    onRequestCreated: (String) -> Unit
) {
    val currentUser = authRepository.currentUser
    val requesterUid = currentUser?.uid ?: ""
    val requesterName = currentUser?.displayName ?: "Requester"

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    val generatedUri = remember(merchantUpiId, merchantName, amount, rawUri) {
        UpiUriParser.buildOrUpdateUri(
            baseUri = rawUri,
            payeeVpa = merchantUpiId,
            payeeName = merchantName,
            amount = amount
        )
    }

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Step 4: Confirm Request", onBack = onBack)
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = CardBorder, thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkBackground)
                        .padding(16.dp)
                ) {
                    PrimaryButton(
                        text = "SEND PAYMENT REQUEST",
                        isLoading = isSubmitting,
                        onClick = {
                            if (isSubmitting) return@PrimaryButton
                            isSubmitting = true
                            scope.launch {
                                val result = paymentRepository.createPaymentRequest(
                                    groupId = groupId,
                                    groupName = groupName,
                                    requesterUid = requesterUid,
                                    requesterName = requesterName,
                                    selectedPayerUid = selectedPayer.uid,
                                    selectedPayerName = selectedPayer.displayName,
                                    merchantName = merchantName,
                                    merchantUpiId = merchantUpiId,
                                    amount = amount,
                                    description = description,
                                    transactionRef = transactionRef,
                                    rawUri = rawUri
                                )
                                isSubmitting = false
                                if (result.isSuccess) {
                                    onRequestCreated(result.getOrThrow().requestId)
                                } else {
                                    errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to submit payment request"
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (errorMessage != null) {
                    InfoNotice(
                        message = errorMessage!!,
                        bgColor = Color(0x2EEF4444),
                        textColor = Color(0xFFF87171)
                    )
                }

                // QR Preview Card
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    QrCodeView(
                        qrContent = generatedUri,
                        merchantName = merchantName,
                        amountText = String.format("₹%.2f", amount)
                    )
                }

                // Summary Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        DetailRow("Merchant", merchantName)
                        DetailRow("Merchant UPI ID", merchantUpiId)
                        DetailRow("Amount", String.format("₹%.2f", amount), isBold = true, isAmount = true)
                        DetailRow("Purpose", description)
                        if (transactionRef.isNotBlank()) {
                            DetailRow("Ref / Invoice", transactionRef)
                        }
                        DetailRow("Assigned Payer", selectedPayer.displayName, isBold = true)
                        DetailRow("Target Alert", "Will ring ${selectedPayer.displayName}'s device")
                    }
                }

                InfoNotice(
                    message = "Upon sending, ${selectedPayer.displayName} will immediately receive a prominent payment alert on their device. All group members can view the request in the group dashboard.",
                    bgColor = SurfaceMuted,
                    textColor = TextSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    isAmount: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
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
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isAmount) CyanLaser else TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
