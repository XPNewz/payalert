package com.payalert.app.data.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class RequestEvent(
    @PropertyName("eventId") val eventId: String = "",
    @PropertyName("requestId") val requestId: String = "",
    @PropertyName("groupId") val groupId: String = "",
    @PropertyName("actorUid") val actorUid: String = "",
    @PropertyName("actorName") val actorName: String = "",
    @PropertyName("eventType") val eventType: String = "",
    @PropertyName("details") val details: String = "",
    @ServerTimestamp @PropertyName("timestamp") val timestamp: Date? = null
)
