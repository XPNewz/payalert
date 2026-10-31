package com.payalert.app.data.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class ProofVerificationStatus {
    UNVERIFIED,
    VERIFIED,
    REJECTED
}

data class PaymentProof(
    @PropertyName("proofId") val proofId: String = "",
    @PropertyName("requestId") val requestId: String = "",
    @PropertyName("groupId") val groupId: String = "",
    @PropertyName("uploadedByUid") val uploadedByUid: String = "",
    @PropertyName("uploadedByName") val uploadedByName: String = "",
    @PropertyName("storagePath") val storagePath: String = "",
    @PropertyName("downloadUrl") val downloadUrl: String = "",
    @PropertyName("verificationStatus") val verificationStatus: String = ProofVerificationStatus.UNVERIFIED.name,
    @PropertyName("verifiedByUid") val verifiedByUid: String? = null,
    @PropertyName("notes") val notes: String = "",
    @ServerTimestamp @PropertyName("submittedAt") val submittedAt: Date? = null,
    @PropertyName("verifiedAt") val verifiedAt: Date? = null
)
