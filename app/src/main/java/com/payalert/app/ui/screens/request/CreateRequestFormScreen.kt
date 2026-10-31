package com.payalert.app.ui.screens.request

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.payalert.app.data.upi.UpiUriParser
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.payAlertTextFieldColors
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.SurfaceHighlight
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPlaceholder
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary

@Composable
fun CreateRequestFormScreen(
    groupId: String,
    initialUpiId: String,
    initialMerchantName: String,
    initialAmount: String,
    initialNote: String,
    onBack: () -> Unit,
    onProceedToSelectPayer: (merchantName: String, merchantUpiId: String, amount: Double, note: String, ref: String) -> Unit
) {
    val context = LocalContext.current
    var merchantName by remember { mutableStateOf(initialMerchantName) }
    var merchantUpiId by remember { mutableStateOf(initialUpiId) }
    var amountText by remember { mutableStateOf(initialAmount) }
    var description by remember { mutableStateOf(initialNote) }
    var transactionRef by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isEditingMerchant by remember { mutableStateOf(initialUpiId.isBlank()) }

    val quickAmounts = listOf(50, 100, 200, 500, 1000)
    val quickNotes = listOf("Lunch", "Coffee", "Groceries", "Bills", "Cab", "Medicine")

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val scanner = BarcodeScanning.getClient()
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        var found = false
                        for (barcode in barcodes) {
                            val raw = barcode.rawValue
                            if (!raw.isNullOrBlank()) {
                                val parsed = UpiUriParser.parse(raw)
                                if (parsed.isSuccess) {
                                    val data = parsed.getOrThrow()
                                    merchantUpiId = data.payeeVpa
                                    if (data.payeeName.isNotBlank()) merchantName = data.payeeName
                                    if (data.amount != null && data.amount > 0) amountText = data.amount.toString()
                                    if (data.transactionNote.isNotBlank()) description = data.transactionNote
                                    if (data.transactionRef.isNotBlank()) transactionRef = data.transactionRef
                                    isEditingMerchant = false
                                    found = true
                                    Toast.makeText(context, "QR code detected and details filled", Toast.LENGTH_SHORT).show()
                                    break
                                }
                            }
                        }
                        if (!found) {
                            Toast.makeText(context, "No UPI QR found in image. You can enter details manually.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Could not scan image: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to read image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            PayAlertTopBar(
                title = "Step 2: Enter Amount",
                onBack = onBack,
                actions = {
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = NavyPrimary)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Upload", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (errorMessage != null) {
                    InfoNotice(
                        message = errorMessage!!,
                        bgColor = Color(0x2EEF4444),
                        textColor = Color(0xFFF87171)
                    )
                }

                // 1. Merchant Identity Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(NavyPrimary.copy(alpha = 0.15f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = NavyPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = merchantName.ifBlank { "Merchant / Store" },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (merchantUpiId.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Verified VPA",
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = merchantUpiId.ifBlank { "No UPI ID set" },
                                    fontSize = 13.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(onClick = { isEditingMerchant = !isEditingMerchant }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Merchant",
                                    tint = NavyPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (isEditingMerchant) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = merchantName,
                                onValueChange = {
                                    merchantName = it
                                    errorMessage = null
                                },
                                label = { Text("Store / Merchant Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = merchantUpiId,
                                onValueChange = {
                                    merchantUpiId = it
                                    errorMessage = null
                                },
                                label = { Text("Merchant UPI ID *") },
                                placeholder = { Text("e.g. shop@upi") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 2. Hero Amount Section
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Amount to Request",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Amount Entry Field
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "₹",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NavyPrimary,
                                modifier = Modifier.padding(end = 4.dp)
                            )

                            OutlinedTextField(
                                value = amountText,
                                onValueChange = {
                                    amountText = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        text = "0.00",
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPlaceholder
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(
                                    color = TextPrimary,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.fillMaxWidth(0.85f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Quick Presets
                        Text(
                            text = "Quick Presets",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(quickAmounts) { amt ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(SurfaceMuted)
                                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                                        .clickable {
                                            val current = amountText.toDoubleOrNull() ?: 0.0
                                            val updated = if (current <= 0.0) amt.toDouble() else (current + amt)
                                            amountText = if (updated % 1.0 == 0.0) {
                                                updated.toInt().toString()
                                            } else {
                                                String.format("%.2f", updated)
                                            }
                                            errorMessage = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "+₹$amt",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanLaser
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Payment Purpose & Quick Categories (NO EMOJIS)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Purpose / Description",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(quickNotes) { note ->
                                val isSelected = description.trim().equals(note.trim(), ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) NavyPrimary else SurfaceMuted)
                                        .border(1.dp, if (isSelected) NavyPrimary else CardBorder, RoundedCornerShape(16.dp))
                                        .clickable {
                                            description = note
                                            errorMessage = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = note,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else TextSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                errorMessage = null
                            },
                            placeholder = { Text("What is this payment for?") },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = NavyPrimary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = payAlertTextFieldColors(),
                            textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = transactionRef,
                            onValueChange = { transactionRef = it },
                            label = { Text("Invoice / Ref # (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = payAlertTextFieldColors(),
                            textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 4. Continue Button
                PrimaryButton(
                    text = "NEXT: SELECT PAYER",
                    onClick = {
                        val parsedAmount = amountText.toDoubleOrNull()
                        when {
                            !UpiUriParser.isValidUpiId(merchantUpiId) -> {
                                errorMessage = "Please enter a valid Merchant UPI ID (e.g. shop@bank or name@upi)"
                            }
                            parsedAmount == null || parsedAmount <= 0.0 -> {
                                errorMessage = "Please enter an amount greater than ₹0.00"
                            }
                            description.isBlank() -> {
                                errorMessage = "Please choose or enter the purpose of this payment"
                            }
                            else -> {
                                onProceedToSelectPayer(
                                    merchantName.ifBlank { "Merchant" },
                                    merchantUpiId.trim(),
                                    parsedAmount,
                                    description.trim(),
                                    transactionRef.trim()
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
