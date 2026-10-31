package com.payalert.app.ui.screens.proof

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.data.repository.StorageRepository
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.SecondaryButton
import com.payalert.app.ui.components.payAlertTextFieldColors
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun UploadProofScreen(
    requestId: String,
    authRepository: AuthRepository,
    paymentRepository: PaymentRepository,
    storageRepository: StorageRepository,
    onBack: () -> Unit,
    onProofUploaded: () -> Unit
) {
    val context = LocalContext.current
    val currentUid = authRepository.currentUser?.uid ?: ""
    val currentName = authRepository.currentUser?.displayName ?: "Payer"

    val request by paymentRepository.getPaymentRequestFlow(requestId).collectAsState(initial = null)

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var note by remember { mutableStateOf("") }
    var isUploading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                selectedBitmap = bitmap
                errorMessage = null
            } catch (e: Exception) {
                errorMessage = "Failed to load image: ${e.message}"
            }
        }
    }

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Upload Payment Proof", onBack = onBack)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (request == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = NavyPrimary
                )
            } else {
                val req = request!!

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Submit Proof for ₹${String.format("%.2f", req.amount)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Text(
                            text = "Merchant: ${req.merchantName} (${req.merchantUpiId})",
                            fontSize = 13.sp,
                            color = TextMuted
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (errorMessage != null) {
                            InfoNotice(
                                message = errorMessage!!,
                                bgColor = Color(0x2EEF4444),
                                textColor = Color(0xFFF87171)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Image Picker / Preview Area
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, CardBorder, RoundedCornerShape(16.dp))
                                .background(SurfaceMuted)
                                .clickable { imagePickerLauncher.launch("image/*") }
                        ) {
                            if (selectedBitmap != null) {
                                Image(
                                    bitmap = selectedBitmap!!.asImageBitmap(),
                                    contentDescription = "Payment Screenshot",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = NavyPrimary,
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Tap to choose payment screenshot from gallery",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NavyPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Supports JPEG & PNG up to 5MB",
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (selectedBitmap != null) {
                            SecondaryButton(
                                text = "Change Screenshot",
                                onClick = { imagePickerLauncher.launch("image/*") }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        // Optional Note / Reference
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Note / UPI Transaction ID (Optional)") },
                            placeholder = { Text("e.g. UPI Ref: 328491028471") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = payAlertTextFieldColors(),
                            textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        PrimaryButton(
                            text = "SUBMIT PAYMENT PROOF",
                            isLoading = isUploading,
                            enabled = selectedBitmap != null,
                            icon = { Icon(Icons.Default.Upload, contentDescription = null, tint = Color.White) },
                            onClick = {
                                if (selectedBitmap == null) {
                                    errorMessage = "Please select a payment screenshot"
                                    return@PrimaryButton
                                }
                                isUploading = true
                                scope.launch {
                                    val uploadResult = storageRepository.uploadProofScreenshot(
                                        bitmap = selectedBitmap!!,
                                        groupId = req.groupId,
                                        requestId = req.requestId,
                                        uploaderUid = currentUid
                                    )

                                    if (uploadResult.isSuccess) {
                                        val (storagePath, downloadUrl) = uploadResult.getOrThrow()
                                        val submitResult = paymentRepository.submitPaymentProof(
                                            requestId = req.requestId,
                                            uploaderUid = currentUid,
                                            uploaderName = currentName,
                                            storagePath = storagePath,
                                            downloadUrl = downloadUrl,
                                            note = note.trim()
                                        )

                                        isUploading = false
                                        if (submitResult.isSuccess) {
                                            onProofUploaded()
                                        } else {
                                            errorMessage = submitResult.exceptionOrNull()?.localizedMessage ?: "Failed to record proof"
                                        }
                                    } else {
                                        isUploading = false
                                        errorMessage = uploadResult.exceptionOrNull()?.localizedMessage ?: "Failed to upload image"
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
