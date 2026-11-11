package com.payalert.app.ui.screens.payer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.data.upi.UpiAppInfo
import com.payalert.app.data.upi.UpiPaymentManager
import com.payalert.app.data.upi.UpiPaymentResult
import com.payalert.app.data.upi.UpiTransactionStatus
import com.payalert.app.data.upi.UpiUriParser
import com.payalert.app.ui.components.DangerButton
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.QrCodeView
import com.payalert.app.ui.components.StatusBadge
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun PayerPaymentScreen(
    requestId: String,
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    onBack: () -> Unit,
    onNavigateToUploadProof: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUid = authRepository.currentUser?.uid ?: ""
    val currentName = authRepository.currentUser?.displayName ?: "Payer"

    val request by paymentRepository.getPaymentRequestFlow(requestId).collectAsState(initial = null)
    var isActionInProgress by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Redirecting state
    var redirectingPackage by remember { mutableStateOf<String?>(null) }
    var redirectingAppName by remember { mutableStateOf("") }
    var isRedirecting by remember { mutableStateOf(false) }

    // Payment Result Dialog States
    var paymentSuccessResult by remember { mutableStateOf<UpiPaymentResult?>(null) }
    var paymentNoticeMessage by remember { mutableStateOf<String?>(null) }

    // Toggle for manual copy fallback accordion
    var isManualCopyExpanded by remember { mutableStateOf(false) }

    // Query installed UPI apps across Android 11, 12, 13, 14, 15
    val installedUpiApps = remember(context) {
        UpiPaymentManager.getInstalledUpiApps(context)
    }

    val scope = rememberCoroutineScope()

    // Clean NPCI-compliant payment URI
    val cleanPaymentUri = remember(request?.merchantUpiId, request?.merchantName, request?.amount, request?.paymentUri) {
        val r = request ?: return@remember ""
        val built = UpiUriParser.buildOrUpdateUri(
            baseUri = r.paymentUri,
            payeeVpa = r.merchantUpiId,
            payeeName = r.merchantName,
            amount = r.amount
        )
        if (built.isNotBlank()) built else UpiUriParser.sanitizeUri(r.paymentUri, fallbackVpa = r.merchantUpiId, fallbackAmount = r.amount)
    }

    // Modern ActivityResultLauncher to catch responses from UPI apps
    val upiPaymentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isRedirecting = false
        redirectingPackage = null

        val upiResult = UpiPaymentManager.parseUpiResponse(result.data, result.resultCode)

        when (upiResult.status) {
            UpiTransactionStatus.SUCCESS -> {
                paymentSuccessResult = upiResult
                scope.launch {
                    paymentRepository.approveRequest(requestId, currentUid, currentName)
                }
            }
            UpiTransactionStatus.SUBMITTED -> {
                paymentNoticeMessage = "Payment submitted for processing. Please upload payment proof once confirmed."
            }
            UpiTransactionStatus.FAILURE -> {
                paymentNoticeMessage = "Payment could not be completed. You can try another UPI app or copy the UPI ID directly."
            }
            UpiTransactionStatus.CANCELLED -> {
                Toast.makeText(context, "Payment session finished. If paid, please upload proof screenshot.", Toast.LENGTH_SHORT).show()
            }
            UpiTransactionStatus.UNKNOWN -> {
                Toast.makeText(context, "Returned from UPI app. Please upload proof screenshot if paid.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun copyToClipboard(label: String, text: String, toastMsg: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText(label, text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {}
    }

    /**
     * Universal UPI launch method supporting Android 11, 12, 13, 14, and 15.
     * Uses targeted direct intents, falls back to direct activity launch, and system chooser.
     */
    fun launchPayment(targetPackage: String? = null, appName: String = "UPI App") {
        val r = request ?: return
        val paymentUri = cleanPaymentUri.ifBlank {
            UpiUriParser.buildUpiUri(
                payeeVpa = r.merchantUpiId,
                payeeName = r.merchantName,
                amount = r.amount
            ).ifBlank { r.paymentUri }
        }

        isRedirecting = true
        redirectingPackage = targetPackage
        redirectingAppName = appName

        // Mark as approved if currently pending
        if (r.statusEnum == PaymentRequestStatus.PENDING) {
            scope.launch {
                paymentRepository.approveRequest(requestId, currentUid, currentName)
            }
        }

        if (targetPackage.isNullOrBlank()) {
            // Chooser flow: "OPEN WITH ANY OTHER UPI APP"
            val chooserIntent = UpiPaymentManager.createChooserUpiIntent(paymentUri, "Pay via UPI Application")
            try {
                upiPaymentLauncher.launch(chooserIntent)
            } catch (e: Exception) {
                try {
                    val directChooser = UpiPaymentManager.createChooserUpiIntent(paymentUri, "Pay via UPI Application").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(directChooser)
                } catch (ex2: Exception) {
                    isRedirecting = false
                    redirectingPackage = null
                    errorMessage = "No UPI application could be opened on this device. Please copy the UPI ID (${r.merchantUpiId}) and pay directly."
                }
            }
        } else {
            // Direct targeted flow (Navi, PhonePe, Google Pay, Paytm, etc.)
            val directIntent = UpiPaymentManager.createDirectUpiIntent(paymentUri, targetPackage)
            try {
                upiPaymentLauncher.launch(directIntent)
            } catch (e: Exception) {
                // Fallback 1: Direct activity start with FLAG_ACTIVITY_NEW_TASK (bypasses singleTask/singleInstance issues on Android 12/15)
                try {
                    val fallbackIntent = UpiPaymentManager.createDirectUpiIntent(paymentUri, targetPackage).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallbackIntent)
                } catch (ex2: Exception) {
                    // Fallback 2: Open system chooser
                    try {
                        val fallbackChooser = UpiPaymentManager.createChooserUpiIntent(paymentUri, "Pay with $appName").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(fallbackChooser)
                    } catch (fallbackEx: Exception) {
                        isRedirecting = false
                        redirectingPackage = null
                        errorMessage = "Could not open $appName. Please copy the UPI ID (${r.merchantUpiId}) and pay directly."
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Payment Request", onBack = onBack)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
        ) {
            if (request == null) {
                com.payalert.app.ui.components.PayerScreenSkeletonLoading()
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
                    if (errorMessage != null) {
                        InfoNotice(
                            message = errorMessage!!,
                            bgColor = Color(0x2EEF4444),
                            textColor = Color(0xFFF87171)
                        )
                    }

                    // QR Preview Card (Optical scan container with white inner canvas)
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        QrCodeView(
                            qrContent = cleanPaymentUri.ifBlank { req.paymentUri },
                            merchantName = req.merchantName,
                            amountText = String.format(Locale.US, "₹%.2f", req.amount)
                        )
                    }

                    // Request Details Card with 1-Tap Copy buttons
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        text = "AMOUNT DUE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextMuted,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = String.format(Locale.US, "₹%.2f", req.amount),
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Black,
                                        color = CyanLaser
                                    )
                                }
                                StatusBadge(status = req.statusEnum)
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = CardBorder)
                            Spacer(modifier = Modifier.height(12.dp))

                            PayerDetailRow("Merchant", req.merchantName, isBold = true)
                            PayerDetailRowWithCopy(
                                label = "Merchant UPI ID",
                                value = req.merchantUpiId,
                                isBold = true,
                                onCopy = { copyToClipboard("Merchant UPI ID", req.merchantUpiId, "UPI ID copied!") }
                            )
                            PayerDetailRow("Purpose", req.description)
                            PayerDetailRow("Requested by", req.requesterName)
                            PayerDetailRow("Group", req.groupName)
                            if (req.transactionRef.isNotBlank()) {
                                PayerDetailRowWithCopy(
                                    label = "Reference / Invoice #",
                                    value = req.transactionRef,
                                    onCopy = { copyToClipboard("Reference", req.transactionRef, "Reference copied!") }
                                )
                            }
                        }
                    }

                    // UPI Payment Options Card
                    if (isPayer && req.statusEnum in listOf(PaymentRequestStatus.PENDING, PaymentRequestStatus.APPROVED)) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = "Pay via UPI",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Direct Bank Transfer | Verified NPCI Gateway",
                                            fontSize = 11.sp,
                                            color = TextMuted
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = CyanLaser,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // List detected UPI apps with icons and instant Pay buttons
                                if (installedUpiApps.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        installedUpiApps.forEach { app ->
                                            val isThisRedirecting = isRedirecting && redirectingPackage == app.packageName
                                            EcommerceUpiAppRow(
                                                app = app,
                                                amountText = String.format(Locale.US, "₹%.2f", req.amount),
                                                isLoading = isThisRedirecting,
                                                onClick = {
                                                    launchPayment(app.packageName, app.appName)
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No popular UPI app detected automatically. You can open any installed app using the button below.",
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = CardBorder)
                                Spacer(modifier = Modifier.height(12.dp))

                                // Universal Chooser Button (Works across all Android versions)
                                OutlinedButton(
                                    onClick = { launchPayment(null, "UPI Application") },
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = CyanLaser
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "OPEN WITH ANY OTHER UPI APP",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = CyanLaser
                                    )
                                }
                            }
                        }

                        // Expandable Manual Transfer / Copy UPI ID Card
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isManualCopyExpanded = !isManualCopyExpanded }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Prefer paying by copying UPI ID?",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = TextPrimary
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isManualCopyExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = TextMuted
                                    )
                                }

                                AnimatedVisibility(visible = isManualCopyExpanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "1. Copy the merchant UPI ID: ${req.merchantUpiId}\n" +
                                                    "2. Open your UPI app (PhonePe, GPay, Paytm, Navi) and paste the UPI ID\n" +
                                                    "3. Enter the exact amount: ₹${String.format(Locale.US, "%.2f", req.amount)}\n" +
                                                    "4. Return here and upload the screenshot proof below.",
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            lineHeight = 18.sp
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    copyToClipboard("Merchant UPI ID", req.merchantUpiId, "UPI ID copied!")
                                                    if (req.statusEnum == PaymentRequestStatus.PENDING) {
                                                        scope.launch {
                                                            paymentRepository.approveRequest(requestId, currentUid, currentName)
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Copy UPI ID", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    val amtStr = String.format(Locale.US, "%.2f", req.amount)
                                                    copyToClipboard("Amount", amtStr, "Amount copied!")
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Copy Amount", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Mark as Paid button appears once payment has been initiated / completed
                        if (req.statusEnum == PaymentRequestStatus.APPROVED) {
                            Button(
                                onClick = {
                                    if (isActionInProgress) return@Button
                                    isActionInProgress = true
                                    scope.launch {
                                        val res = paymentRepository.markAsPaid(req.requestId, currentUid, currentName)
                                        isActionInProgress = false
                                        if (res.isSuccess) {
                                            Toast.makeText(context, "Marked as Paid", Toast.LENGTH_SHORT).show()
                                            onBack()
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Failed to mark as paid"
                                        }
                                    }
                                },
                                enabled = !isActionInProgress,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("MARK AS PAID", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }

                        // Upload Payment Proof Button
                        PrimaryButton(
                            text = "UPLOAD PAYMENT PROOF",
                            icon = { Icon(Icons.Default.Image, contentDescription = null, tint = Color.White) },
                            onClick = {
                                onNavigateToUploadProof(req.requestId)
                            }
                        )

                        // Reject Payment Request Button
                        DangerButton(
                            text = "REJECT PAYMENT",
                            isLoading = isActionInProgress,
                            onClick = {
                                isActionInProgress = true
                                scope.launch {
                                    val res = paymentRepository.rejectRequest(req.requestId, currentUid, currentName)
                                    isActionInProgress = false
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Payment request rejected", Toast.LENGTH_SHORT).show()
                                        onBack()
                                    } else {
                                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Failed to reject"
                                    }
                                }
                            }
                        )
                    } else if (req.statusEnum == PaymentRequestStatus.PROOF_SUBMITTED) {
                        InfoNotice(
                            message = "Payment proof screenshot has been submitted. You can confirm and mark it as Paid below.",
                            bgColor = Color(0x2E3B82F6),
                            textColor = CyanLaser
                        )
                        if (isPayer) {
                            Button(
                                onClick = {
                                    if (isActionInProgress) return@Button
                                    isActionInProgress = true
                                    scope.launch {
                                        val res = paymentRepository.markAsPaid(req.requestId, currentUid, currentName)
                                        isActionInProgress = false
                                        if (res.isSuccess) {
                                            Toast.makeText(context, "Marked as Paid", Toast.LENGTH_SHORT).show()
                                            onBack()
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Failed to mark as paid"
                                        }
                                    }
                                },
                                enabled = !isActionInProgress,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("MARK AS PAID", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    } else if (req.statusEnum == PaymentRequestStatus.VERIFIED_PAID) {
                        InfoNotice(
                            message = "Payment has been verified with the merchant and marked as Paid.",
                            bgColor = Color(0x2E10B981),
                            textColor = EmeraldAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Payment Success Dialog
                if (paymentSuccessResult != null) {
                    val res = paymentSuccessResult!!
                    AlertDialog(
                        onDismissRequest = { paymentSuccessResult = null },
                        containerColor = CardBackground,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(48.dp)
                            )
                        },
                        title = {
                            Text(
                                text = "Payment Completed",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = TextPrimary
                            )
                        },
                        text = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = String.format(Locale.US, "₹%.2f successfully paid to %s", req.amount, req.merchantName),
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    color = TextPrimary
                                )
                                if (!res.transactionId.isNullOrBlank()) {
                                    Text(
                                        text = "Txn ID: ${res.transactionId}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CyanLaser
                                    )
                                }
                                Text(
                                    text = "You can mark this request as Paid now or upload a confirmation screenshot.",
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    color = TextMuted
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    paymentSuccessResult = null
                                    scope.launch {
                                        val paidRes = paymentRepository.markAsPaid(req.requestId, currentUid, currentName)
                                        if (paidRes.isSuccess) {
                                            Toast.makeText(context, "Marked as Paid", Toast.LENGTH_SHORT).show()
                                            onBack()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldAccent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("MARK AS PAID", fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = {
                                    paymentSuccessResult = null
                                    onNavigateToUploadProof(req.requestId)
                                }) {
                                    Text("UPLOAD PROOF", fontWeight = FontWeight.SemiBold, color = CyanLaser)
                                }
                                TextButton(onClick = { paymentSuccessResult = null; onBack() }) {
                                    Text("DONE", fontWeight = FontWeight.Bold, color = TextMuted)
                                }
                            }
                        }
                    )
                }

                // Payment Notice Dialog
                if (paymentNoticeMessage != null) {
                    AlertDialog(
                        onDismissRequest = { paymentNoticeMessage = null },
                        containerColor = CardBackground,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(42.dp)
                            )
                        },
                        title = {
                            Text(text = "Payment Notice", fontWeight = FontWeight.Bold, color = TextPrimary)
                        },
                        text = {
                            Text(
                                text = paymentNoticeMessage!!,
                                fontSize = 13.sp,
                                color = TextSecondary,
                                lineHeight = 18.sp
                            )
                        },
                        confirmButton = {
                            PrimaryButton(
                                text = "TRY AGAIN",
                                onClick = { paymentNoticeMessage = null }
                            )
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    paymentNoticeMessage = null
                                    copyToClipboard("Merchant UPI ID", req.merchantUpiId, "UPI ID copied!")
                                }
                            ) {
                                Text("COPY UPI ID", fontWeight = FontWeight.Bold, color = CyanLaser)
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Modern UPI App Row showing the real app icon, brand badge, and instant Pay button.
 */
@Composable
private fun EcommerceUpiAppRow(
    app: UpiAppInfo,
    amountText: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val bitmap = remember(app.icon) {
        UpiPaymentManager.drawableToBitmap(app.icon)
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceMuted),
        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoading, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Real App Icon from package manager or branded placeholder
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardBackground),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = app.appName,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(app.brandColorHex), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.appName.take(1).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.appName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!app.badge.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CyanLaser.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = app.badge,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanLaser
                                )
                            }
                        }
                    }
                    Text(
                        text = "Instant redirection",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }

            // Direct Action Button
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = CyanLaser
                )
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NavyPrimary)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "PAY $amountText",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PayerDetailRow(label: String, value: String, isBold: Boolean = false) {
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
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PayerDetailRowWithCopy(
    label: String,
    value: String,
    isBold: Boolean = false,
    onCopy: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextMuted,
            modifier = Modifier.padding(end = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false)
            )
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(28.dp).padding(start = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = CyanLaser,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
