package com.payalert.app.data.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Group(
    @PropertyName("groupId") val groupId: String = "",
    @PropertyName("groupName") val groupName: String = "",
    @PropertyName("createdBy") val createdBy: String = "",
    @PropertyName("memberUids") val memberUids: List<String> = emptyList(),
    @ServerTimestamp @PropertyName("createdAt") val createdAt: Date? = null
)

data class GroupMemberInfo(
    val uid: String,
    val displayName: String,
    val email: String,
    val isCurrentUser: Boolean = false
)
