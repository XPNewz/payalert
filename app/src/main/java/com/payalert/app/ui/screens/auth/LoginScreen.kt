package com.payalert.app.ui.screens.auth

import android.util.Patterns
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.PhoneAuthProvider
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertLogoIcon
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.payAlertTextFieldColors
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.DiscordBlue
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.OceanBlueBorder
import com.payalert.app.ui.theme.OceanBlueLight
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Automatic detection between Email (+ password) and Mobile Number (+ OTP)
    val isPhoneMode = remember(identifier) {
        val trimmed = identifier.trim().replace(" ", "").replace("-", "")
        trimmed.isNotEmpty() && !trimmed.contains("@") &&
            trimmed.removePrefix("+").let { it.isNotEmpty() && it.all { ch -> ch.isDigit() } }
    }

    // Phone OTP state
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var resendSeconds by remember { mutableIntStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val socialAuth = rememberSocialAuthController(
        authRepository = authRepository,
        isExternalBusy = isLoading,
        onSuccess = onLoginSuccess,
        onError = { errorMessage = it }
    )

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000)
            resendSeconds -= 1
        }
    }

    fun triggerPhoneOtp(isResend: Boolean = false) {
        val act = activity
        if (act == null) {
            errorMessage = "Unable to access Activity for SMS verification."
            return
        }
        val cleanDigits = identifier.trim().replace(" ", "").replace("-", "").removePrefix("+")
        if (cleanDigits.length < 10) {
            errorMessage = "Please enter a valid 10-digit mobile number"
            return
        }
        isLoading = true
        errorMessage = null
        authRepository.startPhoneVerification(
            rawPhone = identifier,
            activity = act,
            resendToken = if (isResend) resendToken else null,
            onCodeSent = { verId, token ->
                isLoading = false
                verificationId = verId
                resendToken = token
                resendSeconds = 60
                Toast.makeText(context, "OTP sent to your mobile number", Toast.LENGTH_SHORT).show()
            },
            onAutoVerified = {
                isLoading = false
                onLoginSuccess()
            },
            onFailure = { msg ->
                isLoading = false
                errorMessage = msg
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF1FE),
                        Color(0xFFF8FAFF),
                        Color(0xFFFFFFFF)
                    )
                )
            )
    ) {
        // Subtle decorative top-right ambient circle
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(210.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            DiscordBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Brand Lockup preserving Discord Blue (#5865F2) Logo
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, OceanBlueBorder),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PayAlertLogoIcon(
                        tint = DiscordBlue,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Pay",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    letterSpacing = (-0.6).sp
                )
                Text(
                    text = "Alert",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DiscordBlue,
                    letterSpacing = (-0.6).sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Welcome back! Sign in to continue",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Main Direct Login Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = BorderStroke(1.dp, OceanBlueBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    // Card Header (no manual switch — user simply enters email or phone number)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Direct Login",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isPhoneMode) {
                                "Mobile detected — we'll send an OTP"
                            } else {
                                "Enter your email or mobile number"
                            },
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (errorMessage != null) {
                        InfoNotice(
                            message = errorMessage!!,
                            bgColor = Color(0xFFFEF2F2),
                            textColor = Color(0xFFDC2626)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Unified Email or Mobile Number Input
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            errorMessage = null
                            if (verificationId != null) {
                                verificationId = null
                                otpCode = ""
                            }
                        },
                        enabled = verificationId == null,
                        label = {
                            Text(if (isPhoneMode) "Mobile Number" else "Email or Mobile No.")
                        },
                        placeholder = {
                            Text("name@example.com or 9876543210")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isPhoneMode) Icons.Default.PhoneAndroid else Icons.Default.Email,
                                contentDescription = null,
                                tint = OceanBlue
                            )
                        },
                        prefix = if (isPhoneMode && !identifier.trim().startsWith("+")) {
                            {
                                Text(
                                    text = "+91 ",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = payAlertTextFieldColors(),
                        textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Email Password Flow
                    AnimatedVisibility(
                        visible = !isPhoneMode,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    errorMessage = null
                                },
                                label = { Text("Password") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = null,
                                            tint = TextMuted
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    color = OceanBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onNavigateToForgotPassword() }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Mobile OTP Entry Flow
                    AnimatedVisibility(
                        visible = isPhoneMode && verificationId != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { input ->
                                    if (input.length <= 6 && input.all { it.isDigit() }) {
                                        otpCode = input
                                        errorMessage = null
                                    }
                                },
                                label = { Text("6-Digit Verification OTP") },
                                placeholder = { Text("Enter OTP sent via SMS") },
                                leadingIcon = {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = OceanBlue)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = payAlertTextFieldColors(),
                                textStyle = LocalTextStyle.current.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Change Number",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            verificationId = null
                                            otpCode = ""
                                            errorMessage = null
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                )

                                Text(
                                    text = if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend OTP",
                                    fontSize = 12.sp,
                                    color = if (resendSeconds > 0) TextMuted else OceanBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = resendSeconds == 0 && !isLoading) {
                                            triggerPhoneOtp(isResend = true)
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Primary Direct Sign In / Send OTP / Verify OTP Button
                    PrimaryButton(
                        text = when {
                            isPhoneMode && verificationId != null -> "VERIFY & SIGN IN"
                            isPhoneMode -> "SEND OTP"
                            else -> "SIGN IN"
                        },
                        isLoading = isLoading,
                        enabled = socialAuth.oauthLoadingProvider == null,
                        onClick = {
                            if (isPhoneMode) {
                                if (verificationId == null) {
                                    triggerPhoneOtp(isResend = false)
                                } else {
                                    if (otpCode.trim().length < 6) {
                                        errorMessage = "Please enter the 6-digit OTP"
                                        return@PrimaryButton
                                    }
                                    isLoading = true
                                    errorMessage = null
                                    scope.launch {
                                        val res = authRepository.verifyPhoneOtp(verificationId!!, otpCode)
                                        isLoading = false
                                        if (res.isSuccess) {
                                            onLoginSuccess()
                                        } else {
                                            errorMessage = authRepository.formatAuthError(
                                                res.exceptionOrNull(),
                                                "Invalid OTP"
                                            )
                                        }
                                    }
                                }
                            } else {
                                val cleanEmail = identifier.trim()
                                if (cleanEmail.isBlank() || password.isBlank()) {
                                    errorMessage = "Please enter your email and password"
                                    return@PrimaryButton
                                }
                                if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                    errorMessage = "Please enter a valid email address or mobile number"
                                    return@PrimaryButton
                                }
                                isLoading = true
                                errorMessage = null
                                scope.launch {
                                    val result = authRepository.signIn(cleanEmail, password)
                                    isLoading = false
                                    if (result.isSuccess) {
                                        onLoginSuccess()
                                    } else {
                                        errorMessage = authRepository.formatAuthError(
                                            result.exceptionOrNull(),
                                            "Sign in failed"
                                        )
                                    }
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    OAuthDividerAndButtons(
                        dividerText = "Or continue with",
                        controller = socialAuth,
                        isExternalBusy = isLoading
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Register Link
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Don't have an account?",
                    color = TextMuted,
                    fontSize = 14.sp
                )
                TextButton(onClick = onNavigateToRegister) {
                    Text(
                        text = "Create Account",
                        color = OceanBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Security Trust Footer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(OceanBlueLight)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Secured by Firebase Auth & UPI Verification",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
