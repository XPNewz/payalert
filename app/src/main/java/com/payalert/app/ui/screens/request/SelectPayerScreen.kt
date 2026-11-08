package com.payalert.app.ui.screens.request

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.data.model.Group
import com.payalert.app.data.model.GroupMemberInfo
import com.payalert.app.data.repository.AuthRepository
import com.payalert.app.data.repository.GroupRepository
import com.payalert.app.ui.components.InfoNotice
import com.payalert.app.ui.components.PayAlertTopBar
import com.payalert.app.ui.components.PrimaryButton
import com.payalert.app.ui.components.ShimmerBox
import com.payalert.app.ui.components.payAlertTextFieldColors
import com.payalert.app.ui.theme.CardBackground
import com.payalert.app.ui.theme.CardBorder
import com.payalert.app.ui.theme.DarkBackground
import com.payalert.app.ui.theme.NavyPrimary
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.SurfaceHighlight
import com.payalert.app.ui.theme.SurfaceMuted
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary

@Composable
fun SelectPayerScreen(
    groupId: String,
    authRepository: AuthRepository,
    groupRepository: GroupRepository,
    onBack: () -> Unit,
    onPayerSelected: (member: GroupMemberInfo, selectedGroupId: String, selectedGroupName: String) -> Unit
) {
    val currentUid = authRepository.currentUser?.uid ?: ""
    val userGroups by groupRepository.getUserGroupsFlow(currentUid).collectAsState(initial = emptyList())

    // 1. Group Selection state: defaults to initial groupId or the first available group
    var activeGroupId by remember(groupId, userGroups) {
        val initialMatch = userGroups.firstOrNull { it.groupId == groupId }?.groupId
        mutableStateOf(initialMatch ?: userGroups.firstOrNull()?.groupId ?: groupId)
    }

    val activeGroup = remember(activeGroupId, userGroups) {
        userGroups.firstOrNull { it.groupId == activeGroupId }
    }
    val activeGroupName = activeGroup?.groupName ?: "Group"

    // 2. Members state for the chosen group
    var members by remember { mutableStateOf<List<GroupMemberInfo>?>(null) }
    var selectedMember by remember { mutableStateOf<GroupMemberInfo?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoadingMembers by remember { mutableStateOf(true) }

    LaunchedEffect(activeGroupId) {
        if (activeGroupId.isNotBlank()) {
            isLoadingMembers = true
            selectedMember = null
            val result = groupRepository.getGroupMembers(activeGroupId, currentUid)
            members = result.getOrNull()
            isLoadingMembers = false
        } else {
            members = emptyList()
            isLoadingMembers = false
        }
    }

    val filteredMembers = (members ?: emptyList()).filter { member ->
        member.displayName.contains(searchQuery, ignoreCase = true) ||
                member.email.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            PayAlertTopBar(title = "Step 3: Select Payer", onBack = onBack)
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = CardBorder, thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkBackground)
                        .padding(16.dp)
                ) {
                    val proceedText = when {
                        selectedMember != null -> "Proceed with ${selectedMember!!.displayName.take(16)}"
                        activeGroupName.isNotBlank() && activeGroupName != "Group" -> "Select a Payer from $activeGroupName"
                        else -> "Select a Payer"
                    }
                    PrimaryButton(
                        text = proceedText,
                        enabled = selectedMember != null && activeGroupId.isNotBlank(),
                        onClick = {
                            selectedMember?.let { member ->
                                onPayerSelected(member, activeGroupId, activeGroupName)
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(paddingValues)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Intro text
                item {
                    Text(
                        text = "Who should pay for this?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "First select your group, then choose the member who will receive the payment request alert.",
                        fontSize = 13.sp,
                        color = TextMuted,
                        lineHeight = 18.sp
                    )
                }

                // ==========================================
                // 1. GROUP SELECTION SECTION
                // ==========================================
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. Select Payment Group",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (userGroups.isNotEmpty()) {
                            Text(
                                text = "${userGroups.size} ${if (userGroups.size == 1) "group" else "groups"}",
                                fontSize = 12.sp,
                                color = OceanBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (userGroups.isEmpty()) {
                        InfoNotice(
                            message = "You haven't joined any payment groups yet. Please join or create a group to assign payment requests.",
                            bgColor = SurfaceMuted,
                            textColor = TextSecondary
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(userGroups, key = { it.groupId }) { grp ->
                                val isSelected = grp.groupId == activeGroupId
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) Color(0xFFEBF2FE) else CardBackground
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) OceanBlue else CardBorder
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            activeGroupId = grp.groupId
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) OceanBlue else SurfaceMuted)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Group,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else TextPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = grp.groupName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) OceanBlue else TextPrimary
                                            )
                                            Text(
                                                text = "${grp.memberUids.size} members",
                                                fontSize = 11.sp,
                                                color = if (isSelected) OceanBlue.copy(alpha = 0.8f) else TextMuted
                                            )
                                        }
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = OceanBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 2. MEMBER SELECTION SECTION
                // ==========================================
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "2. Select Member from $activeGroupName",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search members in $activeGroupName...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = payAlertTextFieldColors(),
                        textStyle = LocalTextStyle.current.copy(color = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isLoadingMembers) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        ShimmerBox(modifier = Modifier.size(44.dp), shape = CircleShape)
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            ShimmerBox(modifier = Modifier.width(140.dp).height(16.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            ShimmerBox(modifier = Modifier.width(100.dp).height(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (filteredMembers.isEmpty()) {
                    item {
                        InfoNotice(
                            message = if (searchQuery.isNotBlank())
                                "No members found matching \"$searchQuery\" in $activeGroupName."
                            else
                                "No other members found in $activeGroupName. Invite friends or roommates to this group to assign requests.",
                            bgColor = SurfaceMuted,
                            textColor = TextSecondary
                        )
                    }
                } else {
                    items(filteredMembers, key = { it.uid }) { member ->
                        val isSelected = selectedMember?.uid == member.uid

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) SurfaceHighlight else CardBackground
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) OceanBlue else CardBorder
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMember = member }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) OceanBlue else SurfaceMuted
                                        )
                                ) {
                                    Text(
                                        text = member.displayName.take(1).uppercase().ifBlank { "U" },
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else TextPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = member.displayName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (member.isCurrentUser) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "(You)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                    Text(
                                        text = member.email,
                                        fontSize = 12.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) OceanBlue else TextMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
