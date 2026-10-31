package com.payalert.app.ui.screens.group

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.GroupInvitation
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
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
fun JoinGroupScreen(
    authRepository: AuthRepository,
    groupRepository: GroupRepository,
    onBack: () -> Unit,
    onGroupJoined: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUid = authRepository.currentUser?.uid ?: ""
    var inviteCode by remember { mutableStateOf("") }
    var previewInvitation by remember { mutableStateOf<GroupInvitation?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Join Group", onBack = onBack)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Enter Invitation Code",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Enter the 6-character pass code or Group ID shared by the group creator.",
                        fontSize = 14.sp,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    if (errorMessage != null) {
                        InfoNotice(
                            message = errorMessage!!,
                            bgColor = Color(0x2EEF4444),
                            textColor = Color(0xFFF87171)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { input ->
                            val sanitized = input.trim().replace(" ", "").replace("-", "")
                            if (sanitized.length <= 40) {
                                inviteCode = sanitized
                                errorMessage = null
                                previewInvitation = null
                            }
                        },
                        label = { Text("Invitation Pass Code or Group ID") },
                        placeholder = { Text("e.g. 7X8K2M or Group ID") },
                        leadingIcon = {
                            Icon(Icons.Default.Key, contentDescription = null, tint = NavyPrimary)
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()?.trim() ?: ""
                                if (clipText.isNotBlank()) {
                                    val sanitized = clipText.replace(" ", "").replace("-", "")
                                    inviteCode = sanitized
                                    errorMessage = null
                                    previewInvitation = null
                                }
                            }) {
                                Icon(
                                    Icons.Default.ContentPaste,
                                    contentDescription = "Paste Code",
                                    tint = NavyPrimary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = payAlertTextFieldColors(),
                        textStyle = LocalTextStyle.current.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            letterSpacing = 1.sp
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Confirmation Preview if code validated
                    if (previewInvitation != null) {
                        InfoNotice(
                            message = "Group Found: \"${previewInvitation!!.groupName}\"\nTap confirm to join this group.",
                            bgColor = SurfaceMuted,
                            textColor = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        PrimaryButton(
                            text = "CONFIRM & JOIN GROUP",
                            isLoading = isLoading,
                            onClick = {
                                val clean = inviteCode.trim().replace(" ", "").replace("-", "")
                                isLoading = true
                                scope.launch {
                                    val result = groupRepository.joinGroupWithCode(clean, currentUid)
                                    isLoading = false
                                    if (result.isSuccess) {
                                        onGroupJoined(result.getOrThrow().groupId)
                                    } else {
                                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to join group"
                                    }
                                }
                            }
                        )
                    } else {
                        PrimaryButton(
                            text = "LOOKUP & JOIN",
                            isLoading = isLoading,
                            onClick = {
                                val clean = inviteCode.trim().replace(" ", "").replace("-", "")
                                if (clean.length < 4) {
                                    errorMessage = "Please enter a valid invitation code or Group ID"
                                    return@PrimaryButton
                                }
                                isLoading = true
                                scope.launch {
                                    val previewRes = groupRepository.getInvitationPreview(clean)
                                    if (previewRes.isSuccess) {
                                        previewInvitation = previewRes.getOrThrow()
                                        isLoading = false
                                    } else {
                                        isLoading = false
                                        errorMessage = previewRes.exceptionOrNull()?.localizedMessage ?: "Invalid invitation code or Group ID"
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
