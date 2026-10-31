package com.payalert.app.data.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class User(
    @PropertyName("uid") val uid: String = "",
    @PropertyName("displayName") val displayName: String = "",
    @PropertyName("email") val email: String = "",
    @PropertyName("fcmToken") val fcmToken: String? = null,
    @PropertyName("notificationPreferences") val notificationPreferences: NotificationPreferences = NotificationPreferences(),
    @ServerTimestamp @PropertyName("createdAt") val createdAt: Date? = null
)

data class NotificationPreferences(
    @PropertyName("soundEnabled") val soundEnabled: Boolean = true,
    @PropertyName("vibrationEnabled") val vibrationEnabled: Boolean = true,
    @PropertyName("highPriorityAlerts") val highPriorityAlerts: Boolean = true
)
