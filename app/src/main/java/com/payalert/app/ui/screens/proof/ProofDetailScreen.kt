package com.payalert.app.ui.screens.proof

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.ui.util.ImageUtils
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.StatusBadge
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProofDetailScreen(
    requestId: String,
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentUid = authRepository.currentUser?.uid ?: ""
    val currentName = authRepository.currentUser?.displayName ?: "Requester"

    val request by paymentRepository.getPaymentRequestFlow(requestId).collectAsState(initial = null)
    var isVerifying by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    Scaffold(
        topBar = {
            PayAlertTopBar(
                title = "Payment Proof",
                onBack = onBack,
                actions = {
                    request?.proofImageUrl?.let { url ->
                        IconButton(onClick = {
                            val shareText = if (url.startsWith("http")) {
                                "Payment Proof for ${request?.merchantName} (₹${request?.amount}): $url"
                            } else {
                                "Payment Proof for ${request?.merchantName} (₹${request?.amount}) - Verified in PayAlert"
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Payment Proof"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share Proof", tint = TextPrimary)
                        }
                    }
                }
            )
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
                    modifier = Modifier.align(Alignment.Center),
                    color = NavyPrimary
                )
            } else {
                val req = request!!
                val isRequester = req.requesterUid == currentUid

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Status Header
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = req.merchantName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Amount: ₹${String.format("%.2f", req.amount)}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CyanLaser
                                    )
                                }
                                StatusBadge(status = req.statusEnum)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Paid by ${req.selectedPayerName} on ${req.proofSubmittedAt?.let { dateFormat.format(it) } ?: "Recently"}",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }

                    // Distinction notice
                    if (req.statusEnum == PaymentRequestStatus.PROOF_SUBMITTED) {
                        InfoNotice(
                            message = "NOTE: This screenshot was uploaded by the payer. Please verify with the merchant before marking the payment as fully settled.",
                            bgColor = SurfaceMuted,
                            textColor = TextSecondary
                        )
                    } else if (req.statusEnum == PaymentRequestStatus.VERIFIED_PAID) {
                        InfoNotice(
                            message = "VERIFIED: This payment was confirmed with the merchant by ${req.verifiedByName ?: "requester"}.",
                            bgColor = Color(0x2E10B981),
                            textColor = Color(0xFF34D399)
                        )
                    }

                    // Full-Screen Image Display for Shopkeeper
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                        ) {
                            if (!req.proofImageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageUtils.resolveImageModel(req.proofImageUrl),
                                    contentDescription = "Payment Proof Full-Screen",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "No screenshot available",
                                    color = TextMuted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    // Requester Verification Action
                    if (isRequester && req.statusEnum == PaymentRequestStatus.PROOF_SUBMITTED) {
                        PrimaryButton(
                            text = "CONFIRM WITH SHOPKEEPER (MARK AS PAID)",
                            isLoading = isVerifying,
                            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White) },
                            onClick = {
                                isVerifying = true
                                scope.launch {
                                    val res = paymentRepository.verifyPayment(req.requestId, currentUid, currentName)
                                    isVerifying = false
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Payment marked as Verified & Paid", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Error verifying payment", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}
