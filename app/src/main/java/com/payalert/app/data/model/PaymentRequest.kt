package com.payalert.app.data.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class PaymentRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    PROOF_SUBMITTED,
    VERIFIED_PAID,
    PAYMENT_FAILED,
    EXPIRED;

    fun isTerminal(): Boolean {
        return this in setOf(REJECTED, VERIFIED_PAID, PAYMENT_FAILED, EXPIRED)
    }

    fun canTransitionTo(next: PaymentRequestStatus): Boolean {
        if (this == next) return true
        return when (this) {
            PENDING -> next in setOf(APPROVED, REJECTED, EXPIRED)
            APPROVED -> next in setOf(PROOF_SUBMITTED, PAYMENT_FAILED, REJECTED)
            PROOF_SUBMITTED -> next in setOf(VERIFIED_PAID, PAYMENT_FAILED)
            REJECTED, VERIFIED_PAID, PAYMENT_FAILED, EXPIRED -> false
        }
    }
}

data class PaymentRequest(
    @PropertyName("requestId") val requestId: String = "",
    @PropertyName("groupId") val groupId: String = "",
    @PropertyName("groupName") val groupName: String = "",
    @PropertyName("requesterUid") val requesterUid: String = "",
    @PropertyName("requesterName") val requesterName: String = "",
    @PropertyName("selectedPayerUid") val selectedPayerUid: String = "",
    @PropertyName("selectedPayerName") val selectedPayerName: String = "",
    @PropertyName("merchantName") val merchantName: String = "",
    @PropertyName("merchantUpiId") val merchantUpiId: String = "",
    @PropertyName("amount") val amount: Double = 0.0,
    @PropertyName("currency") val currency: String = "INR",
    @PropertyName("description") val description: String = "",
    @PropertyName("transactionRef") val transactionRef: String = "",
    @PropertyName("paymentUri") val paymentUri: String = "",
    @PropertyName("status") val status: String = PaymentRequestStatus.PENDING.name,
    @PropertyName("proofId") val proofId: String? = null,
    @PropertyName("proofImageUrl") val proofImageUrl: String? = null,
    @PropertyName("verifiedByUid") val verifiedByUid: String? = null,
    @PropertyName("verifiedByName") val verifiedByName: String? = null,
    @ServerTimestamp @PropertyName("createdAt") val createdAt: Date? = null,
    @PropertyName("expiresAt") val expiresAt: Date? = null,
    @PropertyName("approvedAt") val approvedAt: Date? = null,
    @PropertyName("rejectedAt") val rejectedAt: Date? = null,
    @PropertyName("proofSubmittedAt") val proofSubmittedAt: Date? = null,
    @PropertyName("verifiedAt") val verifiedAt: Date? = null
) {
    val statusEnum: PaymentRequestStatus
        get() = when (status.trim().uppercase()) {
            "PENDING" -> PaymentRequestStatus.PENDING
            "APPROVED" -> PaymentRequestStatus.APPROVED
            "REJECTED", "DECLINED", "CANCELLED" -> PaymentRequestStatus.REJECTED
            "PROOF_SUBMITTED", "PROOF ATTACHED" -> PaymentRequestStatus.PROOF_SUBMITTED
            "VERIFIED_PAID", "VERIFIED", "PAID", "COMPLETED", "DONE" -> PaymentRequestStatus.VERIFIED_PAID
            "PAYMENT_FAILED", "FAILED" -> PaymentRequestStatus.PAYMENT_FAILED
            "EXPIRED" -> PaymentRequestStatus.EXPIRED
            else -> runCatching { PaymentRequestStatus.valueOf(status.trim().uppercase()) }
                .getOrDefault(PaymentRequestStatus.PENDING)
        }

    val isPaidOrDone: Boolean
        get() = statusEnum == PaymentRequestStatus.VERIFIED_PAID

    val isRejected: Boolean
        get() = statusEnum == PaymentRequestStatus.REJECTED

    val isPendingActive: Boolean
        get() = !isPaidOrDone &&
            !isRejected &&
            statusEnum != PaymentRequestStatus.PAYMENT_FAILED &&
            statusEnum != PaymentRequestStatus.EXPIRED &&
            !isExpired &&
            statusEnum in setOf(PaymentRequestStatus.PENDING, PaymentRequestStatus.APPROVED)

    val isExpired: Boolean
        get() = status.trim().equals(PaymentRequestStatus.EXPIRED.name, ignoreCase = true) ||
            (expiresAt != null && Date().after(expiresAt))
}
