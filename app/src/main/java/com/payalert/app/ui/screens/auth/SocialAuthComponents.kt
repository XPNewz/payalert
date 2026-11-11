package com.payalert.app.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import kotlinx.coroutines.launch

@Stable
class SocialAuthController(
    val oauthLoadingProvider: String?,
    val launchGoogle: () -> Unit,
    val launchOutlook: () -> Unit
)

/**
 * Coordinates Google Sign-In (native Google Account Picker when configured in google-services.json,
 * with automatic Firebase OAuth browser fallback) and Microsoft Outlook OAuth sign-in/signup.
 */
@Composable
fun rememberSocialAuthController(
    authRepository: AuthRepository,
    isExternalBusy: Boolean,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
): SocialAuthController {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    var oauthLoadingProvider by remember { mutableStateOf<String?>(null) }

    // Recover any in-flight OAuth redirect if Activity recreated during browser authentication
    LaunchedEffect(Unit) {
        val pending = authRepository.checkPendingOAuthResult()
        if (pending.isSuccess) {
            if (pending.getOrNull() != null) {
                onSuccess()
            }
        } else {
            onError(authRepository.formatAuthError(pending.exceptionOrNull(), "Sign-in failed"))
        }
    }

    fun launchFederatedOAuth(providerId: String, label: String) {
        val act = activity
        if (act == null) {
            oauthLoadingProvider = null
            onError("Unable to launch $label authentication from this screen.")
            return
        }
        oauthLoadingProvider = providerId
        scope.launch {
            val result = authRepository.signInWithOAuthProvider(providerId, act)
            oauthLoadingProvider = null
            if (result.isSuccess) {
                onSuccess()
            } else {
                onError(authRepository.formatAuthError(result.exceptionOrNull(), "$label sign-in"))
            }
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        scope.launch {
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(activityResult.data)
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                if (!idToken.isNullOrBlank()) {
                    val res = authRepository.signInWithGoogleIdToken(idToken)
                    oauthLoadingProvider = null
                    if (res.isSuccess) {
                        onSuccess()
                    } else {
                        onError(authRepository.formatAuthError(res.exceptionOrNull(), "Google sign-in"))
                    }
                } else {
                    launchFederatedOAuth("google.com", "Google")
                }
            } catch (apiEx: ApiException) {
                val canceled = apiEx.statusCode == GoogleSignInStatusCodes.SIGN_IN_CANCELLED ||
                    apiEx.statusCode == CommonStatusCodes.CANCELED
                if (canceled) {
                    oauthLoadingProvider = null
                } else {
                    // Fallback cleanly to Firebase Web OAuth (e.g., if SHA-1 / native client isn't synced yet)
                    launchFederatedOAuth("google.com", "Google")
                }
            } catch (e: Exception) {
                oauthLoadingProvider = null
                onError(authRepository.formatAuthError(e, "Google sign-in"))
            }
        }
    }

    val launchGoogle: () -> Unit = {
        val act = activity
        if (act == null) {
            onError("Unable to launch Google authentication from this screen.")
        } else if (!isExternalBusy && oauthLoadingProvider == null) {
            oauthLoadingProvider = "google.com"
            val webClientIdResId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            val webClientId = if (webClientIdResId != 0) {
                runCatching { context.getString(webClientIdResId) }.getOrDefault("")
            } else {
                ""
            }

            if (webClientId.isNotBlank()) {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(webClientId)
                    .requestEmail()
                    .requestProfile()
                    .build()
                val googleClient = GoogleSignIn.getClient(act, gso)
                // Signing out the cached GMS client allows picking any Google account or creating a new one
                googleClient.signOut().addOnCompleteListener {
                    runCatching {
                        googleSignInLauncher.launch(googleClient.signInIntent)
                    }.onFailure {
                        launchFederatedOAuth("google.com", "Google")
                    }
                }
            } else {
                // default_web_client_id not present in google-services.json yet: use Firebase OAuth web flow
                launchFederatedOAuth("google.com", "Google")
            }
        }
    }

    val launchOutlook: () -> Unit = {
        if (!isExternalBusy && oauthLoadingProvider == null) {
            launchFederatedOAuth("microsoft.com", "Outlook")
        }
    }

    return remember(oauthLoadingProvider, isExternalBusy) {
        SocialAuthController(
            oauthLoadingProvider = oauthLoadingProvider,
            launchGoogle = launchGoogle,
            launchOutlook = launchOutlook
        )
    }
}

@Composable
fun OAuthDividerAndButtons(
    dividerText: String,
    controller: SocialAuthController,
    isExternalBusy: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = CardBorder,
                thickness = 1.dp
            )
            Text(
                text = dividerText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = CardBorder,
                thickness = 1.dp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = controller.launchGoogle,
                enabled = !isExternalBusy && controller.oauthLoadingProvider == null,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = TextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                if (controller.oauthLoadingProvider == "google.com") {
                    CircularProgressIndicator(
                        color = OceanBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    GoogleBrandIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Google",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }

            OutlinedButton(
                onClick = controller.launchOutlook,
                enabled = !isExternalBusy && controller.oauthLoadingProvider == null,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = TextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                if (controller.oauthLoadingProvider == "microsoft.com") {
                    CircularProgressIndicator(
                        color = Color(0xFF0078D4),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    OutlookBrandIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Outlook",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleBrandIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.94f, size.height * 0.5f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun OutlookBrandIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color(0xFF28A8EA),
            topLeft = Offset(w * 0.30f, h * 0.16f),
            size = Size(w * 0.64f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f)
        )
        val flapPath = Path().apply {
            moveTo(w * 0.32f, h * 0.22f)
            lineTo(w * 0.62f, h * 0.48f)
            lineTo(w * 0.92f, h * 0.22f)
        }
        drawPath(
            path = flapPath,
            color = Color(0xFF0364B8),
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = Color(0xFF0078D4),
            topLeft = Offset(w * 0.06f, h * 0.22f),
            size = Size(w * 0.52f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.14f,
            center = Offset(w * 0.32f, h * 0.50f),
            style = Stroke(width = w * 0.07f)
        )
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

