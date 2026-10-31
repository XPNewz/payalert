package com.payalert.app.data.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class InvitationStatus {
    ACTIVE,
    EXPIRED,
    REVOKED
}

data class GroupInvitation(
    @PropertyName("invitationId") val invitationId: String = "",
    @PropertyName("groupId") val groupId: String = "",
    @PropertyName("groupName") val groupName: String = "",
    @PropertyName("code") val code: String = "",
    @PropertyName("createdBy") val createdBy: String = "",
    @PropertyName("status") val status: String = InvitationStatus.ACTIVE.name,
    @PropertyName("expiresAt") val expiresAt: Date? = null,
    @PropertyName("usedBy") val usedBy: List<String> = emptyList(),
    @ServerTimestamp @PropertyName("createdAt") val createdAt: Date? = null
) {
    fun isValid(): Boolean {
        if (status != InvitationStatus.ACTIVE.name) return false
        val now = Date()
        return expiresAt == null || expiresAt.after(now)
    }
}
