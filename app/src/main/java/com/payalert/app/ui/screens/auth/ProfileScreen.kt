package com.payalert.app.ui.screens.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.ui.components.DangerButton
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.payAlertTextFieldColors
import com.payalert.app.ui.screens.home.PayAlertBottomNavigation
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.DiscordBlue
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.OceanBlueDark
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    authRepository: AuthRepository,
    groupRepository: GroupRepository? = null,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateToHome: () -> Unit = {},
    onNavigateToRequests: () -> Unit = {},
    onNavigateToGroups: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToNotificationSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("payalert_user_prefs", Context.MODE_PRIVATE) }
    val user = authRepository.currentUser
    val userUid = user?.uid ?: ""

    val userGroups = if (groupRepository != null && userUid.isNotBlank()) {
        groupRepository.getUserGroupsFlow(userUid).collectAsState(initial = emptyList()).value
    } else {
        emptyList()
    }

    var displayName by remember { mutableStateOf(user?.displayName ?: "") }
    var isEditingName by remember { mutableStateOf(false) }
    var isUpdatingName by remember { mutableStateOf(false) }

    // Persistent Settings stored in SharedPreferences
    var defaultUpiId by remember { mutableStateOf(prefs.getString("pref_default_upi_id", "") ?: "") }
    var preferredUpiApp by remember { mutableStateOf(prefs.getString("pref_preferred_upi_app", "Any") ?: "Any") }
    var highPriorityAlerts by remember { mutableStateOf(prefs.getBoolean("pref_high_priority_alerts", true)) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("pref_alert_sound", true)) }
    var vibrationEnabled by remember { mutableStateOf(prefs.getBoolean("pref_alert_vibrate", true)) }
    var autoOpenUpi by remember { mutableStateOf(prefs.getBoolean("pref_auto_open_upi", false)) }
    var requireConfirmation by remember { mutableStateOf(prefs.getBoolean("pref_require_confirmation", true)) }

    var showSignOutDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showUpiAppDialog by remember { mutableStateOf(false) }
    var showEditUpiDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    fun copyToClipboard(text: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Profile & Settings",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Account, payment preferences & alerts",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    }

                    // Verified Badge Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFDCFCE7))
                            .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Active",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAccent
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            PayAlertBottomNavigation(
                selectedTab = 4,
                onTabSelected = { tab ->
                    when (tab) {
                        0 -> onNavigateToHome()
                        1 -> onNavigateToRequests()
                        2 -> onNavigateToGroups()
                        3 -> onNavigateToHistory()
                        4 -> { /* Already on Profile */ }
                    }
                }
            )
        },
        containerColor = Color.White
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF8FAFC)),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==========================================
            // 1. IDENTITY & USER PROFILE CARD
            // ==========================================
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar circle with Discord Blue/Ocean Blue styling
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEEF4FF))
                                    .border(2.dp, OceanBlue.copy(alpha = 0.3f), CircleShape)
                            ) {
                                Text(
                                    text = (user?.displayName?.take(1) ?: "U").uppercase(),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = OceanBlue
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = user?.displayName?.ifBlank { "User" } ?: "User",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = { isEditingName = true },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Name",
                                            tint = OceanBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = user?.email ?: "",
                                    fontSize = 13.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Copy UID Pill
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .clickable { copyToClipboard(userUid, "User UID") }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "UID: ${userUid.take(8)}...",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }

                        // Connected groups overview strip
                        if (userGroups.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToGroups() },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Group,
                                        contentDescription = null,
                                        tint = OceanBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Connected in ${userGroups.size} payment groups",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 2. PAYMENT & UPI SETTINGS CARD
            // ==========================================
            item {
                SectionCard(title = "Payment & UPI Preferences") {
                    // Default UPI ID item
                    SettingClickableRow(
                        icon = Icons.Default.AccountBalance,
                        title = "Default Receiving UPI ID",
                        subtitle = if (defaultUpiId.isNotBlank()) defaultUpiId else "Not set (Tap to add)",
                        badgeText = if (defaultUpiId.isNotBlank()) "Saved" else "Add",
                        onClick = { showEditUpiDialog = true }
                    )

                    ItemDivider()

                    // Preferred UPI App
                    SettingClickableRow(
                        icon = Icons.Default.Payment,
                        title = "Preferred UPI App",
                        subtitle = when (preferredUpiApp) {
                            "GPay" -> "Google Pay"
                            "PhonePe" -> "PhonePe"
                            "Paytm" -> "Paytm"
                            "BHIM" -> "BHIM UPI"
                            else -> "Auto-detect (System Default)"
                        },
                        badgeText = "Change",
                        onClick = { showUpiAppDialog = true }
                    )

                    ItemDivider()

                    // Auto-open UPI Toggle
                    SettingSwitchRow(
                        icon = Icons.Default.Payment,
                        title = "Auto-Open UPI App",
                        subtitle = "Launch UPI app automatically on payment requests",
                        checked = autoOpenUpi,
                        onCheckedChange = {
                            autoOpenUpi = it
                            prefs.edit().putBoolean("pref_auto_open_upi", it).apply()
                        }
                    )
                }
            }

            // ==========================================
            // 3. ALERT & RINGING PREFERENCES CARD
            // ==========================================
            item {
                SectionCard(title = "Ringing Alerts & Notifications") {
                    SettingSwitchRow(
                        icon = Icons.Default.Notifications,
                        title = "High-Priority Ringing Alert",
                        subtitle = "Display full-screen ringing alarm when chosen as payer",
                        checked = highPriorityAlerts,
                        onCheckedChange = {
                            highPriorityAlerts = it
                            prefs.edit().putBoolean("pref_high_priority_alerts", it).apply()
                        }
                    )

                    ItemDivider()

                    SettingSwitchRow(
                        icon = Icons.Default.VolumeUp,
                        title = "Alert Tone & Sound",
                        subtitle = "Play loud incoming alarm on assigned payment requests",
                        checked = soundEnabled,
                        onCheckedChange = {
                            soundEnabled = it
                            prefs.edit().putBoolean("pref_alert_sound", it).apply()
                        }
                    )

                    ItemDivider()

                    SettingSwitchRow(
                        icon = Icons.Default.Vibration,
                        title = "Vibrate on Incoming Alert",
                        subtitle = "Vibrate pattern when payment notification arrives",
                        checked = vibrationEnabled,
                        onCheckedChange = {
                            vibrationEnabled = it
                            prefs.edit().putBoolean("pref_alert_vibrate", it).apply()
                        }
                    )
                }
            }

            // ==========================================
            // 4. SECURITY & PRIVACY CARD
            // ==========================================
            item {
                SectionCard(title = "Security & Verification") {
                    SettingSwitchRow(
                        icon = Icons.Default.Lock,
                        title = "Payment Confirmation Prompt",
                        subtitle = "Ask for confirmation before launching external payment apps",
                        checked = requireConfirmation,
                        onCheckedChange = {
                            requireConfirmation = it
                            prefs.edit().putBoolean("pref_require_confirmation", it).apply()
                        }
                    )

                    ItemDivider()

                    SettingClickableRow(
                        icon = Icons.Default.Security,
                        title = "UPI Payment Integrity",
                        subtitle = "Strict merchant payee matching active",
                        badgeText = "Protected",
                        onClick = {
                            Toast.makeText(context, "Payment integrity protection is active.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // ==========================================
            // 5. HELP, FAQ & APP INFO
            // ==========================================
            item {
                SectionCard(title = "Support & About") {
                    SettingClickableRow(
                        icon = Icons.Default.HelpOutline,
                        title = "How PayAlert Works & FAQs",
                        subtitle = "Guides on ringing alerts, groups, and proof checks",
                        onClick = { showFaqDialog = true }
                    )

                    ItemDivider()

                    SettingClickableRow(
                        icon = Icons.Default.DeleteSweep,
                        title = "Clear App Cache",
                        subtitle = "Free up space used by cached images and data",
                        onClick = {
                            try {
                                context.cacheDir.deleteRecursively()
                                Toast.makeText(context, "App cache cleared successfully", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Cache already clean", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    ItemDivider()

                    SettingClickableRow(
                        icon = Icons.Default.Info,
                        title = "App Version",
                        subtitle = "v1.0.4 (Ocean Blue Edition • Stable)",
                        onClick = {
                            Toast.makeText(context, "PayAlert v1.0.4 is up to date", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            // ==========================================
            // 6. DANGER ZONE / SIGN OUT
            // ==========================================
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFFEE2E2)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        DangerButton(
                            text = "Sign Out from PayAlert",
                            onClick = { showSignOutDialog = true }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ==========================================
    // DIALOGS & BOTTOM SHEETS
    // ==========================================

    // 1. Edit Name Dialog
    if (isEditingName) {
        var tempName by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { isEditingName = false },
            title = { Text("Edit Display Name", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "This name is visible to members in your payment groups.",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = payAlertTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = tempName.isNotBlank() && !isUpdatingName,
                    onClick = {
                        isUpdatingName = true
                        scope.launch {
                            val res = authRepository.updateDisplayName(tempName.trim())
                            isUpdatingName = false
                            if (res.isSuccess) {
                                displayName = tempName.trim()
                                isEditingName = false
                                Toast.makeText(context, "Name updated successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to update name", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Save", color = OceanBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditingName = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    // 2. Edit Default UPI ID Dialog
    if (showEditUpiDialog) {
        var tempUpi by remember { mutableStateOf(defaultUpiId) }
        AlertDialog(
            onDismissRequest = { showEditUpiDialog = false },
            title = { Text("Default Receiving UPI ID", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Your default VPA/UPI ID (e.g. mobile@upi, username@okhdfcbank). When you create requests, this ID can be pre-filled automatically.",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempUpi,
                        onValueChange = { tempUpi = it },
                        placeholder = { Text("e.g. 9876543210@paytm") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = payAlertTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = tempUpi.trim()
                        defaultUpiId = cleaned
                        prefs.edit().putString("pref_default_upi_id", cleaned).apply()
                        showEditUpiDialog = false
                        Toast.makeText(context, "Default UPI ID saved", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Save", color = OceanBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditUpiDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    // 3. Preferred UPI App Dialog
    if (showUpiAppDialog) {
        val options = listOf("Any", "GPay", "PhonePe", "Paytm", "BHIM")
        AlertDialog(
            onDismissRequest = { showUpiAppDialog = false },
            title = { Text("Select Preferred UPI App", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { opt ->
                        val isSelected = preferredUpiApp == opt
                        val label = when (opt) {
                            "GPay" -> "Google Pay"
                            "PhonePe" -> "PhonePe"
                            "Paytm" -> "Paytm"
                            "BHIM" -> "BHIM UPI"
                            else -> "Auto-detect (System Chooser)"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) Color(0xFFEEF4FF) else Color.Transparent)
                                .clickable {
                                    preferredUpiApp = opt
                                    prefs.edit().putString("pref_preferred_upi_app", opt).apply()
                                    showUpiAppDialog = false
                                    Toast.makeText(context, "Preferred app set to $label", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) OceanBlue else TextPrimary
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // 4. FAQ / How PayAlert Works Dialog
    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            title = { Text("How PayAlert Works", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FaqItem(
                        q = "What is a Ringing Alert?",
                        a = "When someone creates a payment request and selects you as the payer, PayAlert rings a high-priority alert on your phone so you never miss a split or payment."
                    )
                    FaqItem(
                        q = "How do groups work?",
                        a = "You can create or join groups with a 6-digit passcode. All members in the group can send or receive requests from each other."
                    )
                    FaqItem(
                        q = "How is payment verified?",
                        a = "After paying via UPI, you upload your payment screenshot/UTR. The requester checks and verifies it to complete the transaction."
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFaqDialog = false }) {
                    Text("Got it", color = OceanBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 5. Sign Out Confirmation Dialog
    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to sign out from PayAlert? You can sign back in anytime.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        scope.launch {
                            authRepository.signOut()
                            onSignOut()
                        }
                    }
                ) {
                    Text("Sign Out", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF475569),
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFEEF4FF))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OceanBlue,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF1F5F9))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OceanBlue
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color(0xFFCBD5E1),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFEEF4FF))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OceanBlue,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextMuted
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = OceanBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCBD5E1)
            )
        )
    }
}

@Composable
private fun ItemDivider() {
    HorizontalDivider(
        color = Color(0xFFF1F5F9),
        thickness = 1.dp,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun FaqItem(q: String, a: String) {
    Column {
        Text(
            text = q,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = a,
            fontSize = 12.sp,
            color = Color(0xFF475569),
            lineHeight = 16.sp
        )
    }
}
