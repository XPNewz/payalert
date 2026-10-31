package com.payalert.app.ui.screens.request

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.LocalTextStyle
import com.payalert.app.ui.components.payAlertTextFieldColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.TealAccent
import com.payalert.app.data.upi.ParsedUpiData
import com.payalert.app.data.upi.UpiUriParser
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.theme.NavyPrimary
import java.util.concurrent.Executors

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun ScanQrScreen(
    groupId: String,
    onBack: () -> Unit,
    onQrScanned: (ParsedUpiData) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputImage = com.google.mlkit.vision.common.InputImage.fromFilePath(context, uri)
                val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient()
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        var found = false
                        for (barcode in barcodes) {
                            val raw = barcode.rawValue
                            if (!raw.isNullOrBlank()) {
                                val parsed = UpiUriParser.parse(raw)
                                if (parsed.isSuccess) {
                                    found = true
                                    onQrScanned(parsed.getOrThrow())
                                    break
                                }
                            }
                        }
                        if (!found) {
                            Toast.makeText(
                                context,
                                "No valid UPI QR code found in the selected image. Please choose a clear QR code image.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "Failed to analyze image: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not open selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var manualEntryVisible by remember { mutableStateOf(false) }
    var manualUpiId by remember { mutableStateOf("") }
    var manualMerchantName by remember { mutableStateOf("") }
    var scanError by remember { mutableStateOf<String?>(null) }
    var isProcessingQr by remember { mutableStateOf(false) }
    var cameraControl by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }
    var isTorchOn by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PayAlertTopBar(
                title = "Step 1: Scan Merchant QR",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Upload QR from Gallery", tint = NavyPrimary)
                    }
                    IconButton(onClick = { manualEntryVisible = !manualEntryVisible }) {
                        Icon(Icons.Default.Edit, contentDescription = "Manual Entry", tint = NavyPrimary)
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (hasCameraPermission && !manualEntryVisible) {
                // CameraX Preview & ML Kit Analyzer
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        val cameraExecutor = Executors.newSingleThreadExecutor()
                        val barcodeScanner = BarcodeScanning.getClient()

                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setTargetResolution(Size(1280, 720))
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage != null && !isProcessingQr) {
                                    val inputImage = InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )
                                    barcodeScanner.process(inputImage)
                                        .addOnSuccessListener { barcodes ->
                                            for (barcode in barcodes) {
                                                val rawValue = barcode.rawValue
                                                if (!rawValue.isNullOrBlank() && !isProcessingQr) {
                                                    val parseResult = UpiUriParser.parse(rawValue)
                                                    if (parseResult.isSuccess) {
                                                        isProcessingQr = true
                                                        imageProxy.close()
                                                        onQrScanned(parseResult.getOrThrow())
                                                        return@addOnSuccessListener
                                                    } else {
                                                        scanError = parseResult.exceptionOrNull()?.message
                                                    }
                                                }
                                            }
                                        }
                                        .addOnCompleteListener {
                                            imageProxy.close()
                                        }
                                } else {
                                    imageProxy.close()
                                }
                            }

                            try {
                                cameraProvider.unbindAll()
                                val camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalysis
                                )
                                cameraControl = camera.cameraControl
                                hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                            } catch (e: Exception) {
                                scanError = "Camera error: ${e.message}"
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Dark Scrim around scanner & Viewfinder Frame Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    QrScannerViewfinder(
                        scannerSize = 270.dp,
                        laserColor = CyanLaser,
                        bracketColor = Color.White
                    )

                    // Flashlight toggle button floating near top-center/right of viewfinder
                    if (hasFlashUnit) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 24.dp, top = 20.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val next = !isTorchOn
                                    cameraControl?.enableTorch(next)
                                    isTorchOn = next
                                },
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (isTorchOn) Color(0xFFFBBF24) else Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = if (isTorchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                    contentDescription = "Toggle Torch",
                                    tint = if (isTorchOn) Color.Black else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Instruction Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(Color(0xFF0B132B).copy(alpha = 0.90f))
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (scanError != null) {
                        Text(
                            text = scanError!!,
                            color = Color(0xFFF87171),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Text(
                        text = "Align merchant UPI QR code inside the frame",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { galleryLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload QR", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { manualEntryVisible = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Type UPI ID", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (!hasCameraPermission && !manualEntryVisible) {
                // Permission Denied UI
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Camera Permission Required",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = com.payalert.app.ui.theme.TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "PayAlert needs camera access to scan the merchant's UPI QR code.",
                        fontSize = 14.sp,
                        color = com.payalert.app.ui.theme.TextMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    PrimaryButton(
                        text = "Grant Permission",
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload QR from Photos / Gallery", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { manualEntryVisible = true },
                        colors = ButtonDefaults.buttonColors(containerColor = com.payalert.app.ui.theme.SurfaceMuted, contentColor = com.payalert.app.ui.theme.TextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Enter UPI ID Manually")
                    }
                }
            } else {
                // Manual UPI ID Entry Sheet
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.payalert.app.ui.theme.DarkBackground)
                        .padding(24.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = com.payalert.app.ui.theme.CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, com.payalert.app.ui.theme.CardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Text(
                                text = "Manual UPI ID Entry",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = com.payalert.app.ui.theme.TextPrimary
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Enter the merchant's UPI ID or upload their QR code image directly.",
                                fontSize = 14.sp,
                                color = com.payalert.app.ui.theme.TextMuted
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = com.payalert.app.ui.theme.SurfaceMuted, contentColor = NavyPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upload QR from Gallery instead", fontWeight = FontWeight.SemiBold)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (scanError != null) {
                                InfoNotice(
                                    message = scanError!!,
                                    bgColor = Color(0x2EEF4444),
                                    textColor = Color(0xFFF87171)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            OutlinedTextField(
                                value = manualUpiId,
                                onValueChange = {
                                    manualUpiId = it
                                    scanError = null
                                },
                                label = { Text("Merchant UPI ID *") },
                                placeholder = { Text("e.g. abcstore@upi") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(color = com.payalert.app.ui.theme.TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = manualMerchantName,
                                onValueChange = { manualMerchantName = it },
                                label = { Text("Merchant / Store Name (Optional)") },
                                placeholder = { Text("e.g. ABC Stationery") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(color = com.payalert.app.ui.theme.TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            PrimaryButton(
                                text = "Continue to Amount",
                                onClick = {
                                    if (!UpiUriParser.isValidUpiId(manualUpiId)) {
                                        scanError = "Please enter a valid UPI ID (e.g. name@bank or shop@upi)"
                                        return@PrimaryButton
                                    }
                                    onQrScanned(
                                        ParsedUpiData(
                                            payeeVpa = manualUpiId.trim(),
                                            payeeName = manualMerchantName.trim().ifBlank { manualUpiId.trim() },
                                            currency = "INR",
                                            rawUri = UpiUriParser.buildUpiUri(manualUpiId, manualMerchantName)
                                        )
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { manualEntryVisible = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = NavyPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Back to Camera Scanner")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QrScannerViewfinder(
    modifier: Modifier = Modifier,
    scannerSize: Dp = 270.dp,
    laserColor: Color = CyanLaser,
    bracketColor: Color = Color.White
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserProgress"
    )

    Box(
        modifier = modifier.size(scannerSize),
        contentAlignment = Alignment.TopCenter
    ) {
        // Corner brackets drawn with Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 4.dp.toPx()
            val cornerLength = 36.dp.toPx()
            val cornerRadius = 16.dp.toPx()
            val w = size.width
            val h = size.height

            // Top-Left
            val tlPath = Path().apply {
                moveTo(0f, cornerLength)
                lineTo(0f, cornerRadius)
                quadraticBezierTo(0f, 0f, cornerRadius, 0f)
                lineTo(cornerLength, 0f)
            }
            drawPath(tlPath, bracketColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))

            // Top-Right
            val trPath = Path().apply {
                moveTo(w - cornerLength, 0f)
                lineTo(w - cornerRadius, 0f)
                quadraticBezierTo(w, 0f, w, cornerRadius)
                lineTo(w, cornerLength)
            }
            drawPath(trPath, bracketColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))

            // Bottom-Left
            val blPath = Path().apply {
                moveTo(0f, h - cornerLength)
                lineTo(0f, h - cornerRadius)
                quadraticBezierTo(0f, h, cornerRadius, h)
                lineTo(cornerLength, h)
            }
            drawPath(blPath, bracketColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))

            // Bottom-Right
            val brPath = Path().apply {
                moveTo(w - cornerLength, h)
                lineTo(w - cornerRadius, h)
                quadraticBezierTo(w, h, w, h - cornerRadius)
                lineTo(w, h - cornerLength)
            }
            drawPath(brPath, bracketColor, style = Stroke(strokeWidth, cap = StrokeCap.Round))
        }

        // Animated Laser Beam
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(28.dp)
                .offset(y = scannerSize * laserProgress - 14.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            laserColor.copy(alpha = 0.35f),
                            laserColor,
                            laserColor.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(4.dp)
                )
        ) {
            // Bright center beam
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.Center)
                    .background(Color.White, shape = RoundedCornerShape(1.dp))
            )
        }
    }
}
