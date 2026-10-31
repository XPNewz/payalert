package com.payalert.app.ui.screens.group

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.GroupInvitation
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.SecondaryButton
import com.payalert.app.ui.components.payAlertTextFieldColors
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.CyanLaser
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun CreateGroupScreen(
    authRepository: AuthRepository,
    groupRepository: GroupRepository,
    onBack: () -> Unit,
    onGroupCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUid = authRepository.currentUser?.uid ?: ""
    var groupName by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var createdInvitation by remember { mutableStateOf<GroupInvitation?>(null) }

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Create New Group", onBack = onBack)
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
            if (createdInvitation == null) {
                // Form State
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(NavyPrimary.copy(alpha = 0.15f))
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = NavyPrimary)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Group Details",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Text(
                            text = "Create a shared payment group for your family, roommates, or team.",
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
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = groupName,
                            onValueChange = {
                                groupName = it
                                errorMessage = null
                            },
                            label = { Text("Group Name (e.g. Household, Travel)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = payAlertTextFieldColors(),
                            textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        PrimaryButton(
                            text = "CREATE GROUP",
                            isLoading = isLoading,
                            onClick = {
                                if (groupName.isBlank()) {
                                    errorMessage = "Please enter a group name"
                                    return@PrimaryButton
                                }
                                isLoading = true
                                scope.launch {
                                    val result = groupRepository.createGroup(groupName, currentUid)
                                    isLoading = false
                                    if (result.isSuccess) {
                                        val (_, invitation) = result.getOrThrow()
                                        createdInvitation = invitation
                                    } else {
                                        errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to create group"
                                    }
                                }
                            }
                        )
                    }
                }
            } else {
                // Success State with Invite Code
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Group Created",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldAccent
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Share this 6-character pass code with your members to let them join:",
                            fontSize = 14.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(NavyPrimary.copy(alpha = 0.15f))
                                .border(1.dp, NavyPrimary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                .padding(vertical = 20.dp)
                        ) {
                            Text(
                                text = createdInvitation!!.code,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                color = CyanLaser,
                                letterSpacing = 6.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            SecondaryButton(
                                text = "Copy Code",
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Group Code", createdInvitation!!.code))
                                    Toast.makeText(context, "Code copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            SecondaryButton(
                                text = "Share",
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my group '${createdInvitation!!.groupName}' on PayAlert using invitation code: ${createdInvitation!!.code}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Group Code"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        PrimaryButton(
                            text = "Go to Group Dashboard",
                            onClick = { onGroupCreated(createdInvitation!!.groupId) }
                        )
                    }
                }
            }
        }
    }
}
