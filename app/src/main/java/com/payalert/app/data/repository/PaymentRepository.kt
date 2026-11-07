package com.payalert.app.data.repository

import com.payalert.app.data.model.PaymentProof
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.model.ProofVerificationStatus
import com.payalert.app.data.model.RequestEvent
import com.payalert.app.data.supabase.SupabaseDatabaseClient
import com.payalert.app.data.upi.UpiUriParser
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import java.util.Calendar
import java.util.Date
import java.util.UUID

class PaymentRepository(
    private val supabaseClient: SupabaseDatabaseClient = SupabaseDatabaseClient()
) {

    /**
     * Creates a new payment request in Supabase.
     */
    suspend fun createPaymentRequest(
        groupId: String,
        groupName: String,
        requesterUid: String,
        requesterName: String,
        selectedPayerUid: String,
        selectedPayerName: String,
        merchantName: String,
        merchantUpiId: String,
        amount: Double,
        description: String,
        transactionRef: String = "",
        rawUri: String = ""
    ): Result<PaymentRequest> {
        // Validation checks
        if (amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Amount must be greater than zero"))
        }
        if (!UpiUriParser.isValidUpiId(merchantUpiId)) {
            return Result.failure(IllegalArgumentException("Invalid merchant UPI ID: $merchantUpiId"))
        }
        if (selectedPayerUid.isBlank()) {
            return Result.failure(IllegalArgumentException("A group member must be selected as the payer"))
        }

        return try {
            val requestId = "req_" + UUID.randomUUID().toString().replace("-", "").take(16)

            val paymentUri = UpiUriParser.buildOrUpdateUri(
                baseUri = rawUri,
                payeeVpa = merchantUpiId,
                payeeName = merchantName,
                amount = amount
            )

            val expiresAt = Calendar.getInstance().apply {
                add(Calendar.MINUTE, 30)
            }.time

            val request = PaymentRequest(
                requestId = requestId,
                groupId = groupId,
                groupName = groupName,
                requesterUid = requesterUid,
                requesterName = requesterName,
                selectedPayerUid = selectedPayerUid,
                selectedPayerName = selectedPayerName,
                merchantName = merchantName.ifBlank { "Merchant" },
                merchantUpiId = merchantUpiId.trim(),
                amount = amount,
                currency = "INR",
                description = description.trim(),
                transactionRef = transactionRef.trim(),
                paymentUri = paymentUri,
                status = PaymentRequestStatus.PENDING.name,
                createdAt = Date(),
                expiresAt = expiresAt
            )

            val res = supabaseClient.createPaymentRequest(request)
            if (res.isSuccess) {
                Result.success(request)
            } else {
                Result.failure(res.exceptionOrNull()!!)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Real-time stream of all payment requests for a group via background polling.
     */
    fun getGroupRequestsFlow(groupId: String): Flow<List<PaymentRequest>> = flow {
        if (groupId.isBlank()) {
            emit(emptyList())
            return@flow
        }

        while (currentCoroutineContext().isActive) {
            val res = supabaseClient.getGroupPaymentRequests(groupId)
            if (res.isSuccess) {
                emit(res.getOrThrow())
            }
            delay(3000) // Poll every 3 seconds
        }
    }

    /**
     * Real-time stream of a single payment request via background polling.
     */
    fun getPaymentRequestFlow(requestId: String): Flow<PaymentRequest?> = flow {
        if (requestId.isBlank()) {
            emit(null)
            return@flow
        }

        while (currentCoroutineContext().isActive) {
            val res = supabaseClient.getPaymentRequestById(requestId)
            if (res.isSuccess) {
                emit(res.getOrThrow())
            }
            delay(3000)
        }
    }

    /**
     * Checks for pending payment requests targeted to the specific payer.
     */
    suspend fun getPendingRequestsForPayer(payerUid: String): Result<List<PaymentRequest>> {
        return supabaseClient.getPendingRequestsForPayer(payerUid)
    }

    /**
     * Fetches recent payment requests for the user (as requester or payer).
     */
    suspend fun getUserRecentRequests(userUid: String): Result<List<PaymentRequest>> {
        return supabaseClient.getUserRecentRequests(userUid)
    }

    /**
     * Fetches all payment requests for the user (sent or received across all groups).
     */
    suspend fun getUserAllRequests(userUid: String): Result<List<PaymentRequest>> {
        return supabaseClient.getUserAllRequests(userUid)
    }

    /**
     * Real-time stream of all payment requests for the user across all groups.
     */
    fun getUserAllRequestsFlow(userUid: String): Flow<List<PaymentRequest>> = flow {
        if (userUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        while (currentCoroutineContext().isActive) {
            val res = supabaseClient.getUserAllRequests(userUid)
            if (res.isSuccess) {
                emit(res.getOrThrow())
            }
            delay(3000)
        }
    }
    /**
     * Deletes a payment request by its ID.
     */
    suspend fun deletePaymentRequest(requestId: String): Result<Unit> {
        return supabaseClient.deletePaymentRequest(requestId)
    }

    /**
     * Enforces that a group only retains the 5 most recent requests.
     */
    suspend fun enforceGroupCapacity(groupId: String, maxCapacity: Int = 5): Result<Unit> {
        return supabaseClient.enforceGroupCapacity(groupId, maxCapacity)
    }

    /**
     * Payer accepts responsibility: PENDING -> APPROVED.
     */
    suspend fun approveRequest(requestId: String, payerUid: String, payerName: String): Result<Unit> {
        return try {
            val existing = supabaseClient.getPaymentRequestById(requestId).getOrNull()
                ?: return Result.failure(IllegalArgumentException("Request not found"))

            if (existing.selectedPayerUid.isNotBlank() && existing.selectedPayerUid != payerUid) {
                return Result.failure(IllegalStateException("Only the selected payer can approve this request"))
            }

            supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.APPROVED.name,
                approvedAt = Date()
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Payer rejects payment request: PENDING/APPROVED -> REJECTED.
     */
    suspend fun rejectRequest(
        requestId: String,
        payerUid: String,
        payerName: String,
        reason: String = ""
    ): Result<Unit> {
        return try {
            supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.REJECTED.name,
                rejectedAt = Date()
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Submits payment proof screenshot: APPROVED -> PROOF_SUBMITTED.
     */
    suspend fun submitPaymentProof(
        requestId: String,
        uploaderUid: String,
        uploaderName: String,
        storagePath: String,
        downloadUrl: String,
        note: String = ""
    ): Result<PaymentProof> {
        return try {
            val proofId = "prf_" + UUID.randomUUID().toString().replace("-", "").take(16)
            val now = Date()

            val updateRes = supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.PROOF_SUBMITTED.name,
                proofId = proofId,
                proofImageUrl = downloadUrl,
                proofSubmittedAt = now
            )

            if (updateRes.isFailure) {
                return Result.failure(updateRes.exceptionOrNull()!!)
            }

            val proof = PaymentProof(
                proofId = proofId,
                requestId = requestId,
                groupId = "",
                uploadedByUid = uploaderUid,
                uploadedByName = uploaderName,
                storagePath = storagePath,
                downloadUrl = downloadUrl,
                verificationStatus = ProofVerificationStatus.UNVERIFIED.name,
                notes = note,
                submittedAt = now
            )

            Result.success(proof)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Requester confirms verification: PROOF_SUBMITTED -> VERIFIED_PAID.
     */
    suspend fun verifyPayment(
        requestId: String,
        verifierUid: String,
        verifierName: String
    ): Result<Unit> {
        return try {
            supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.VERIFIED_PAID.name,
                verifiedByUid = verifierUid,
                verifiedByName = verifierName,
                verifiedAt = Date()
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Real-time stream of audit events for a request.
     */
    fun getRequestEventsFlow(requestId: String): Flow<List<RequestEvent>> = flow {
        emit(emptyList())
    }
}
