package com.payalert.app.data.repository

import com.payalert.app.data.model.PaymentProof
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.model.ProofVerificationStatus
import com.payalert.app.data.model.RequestEvent
import com.payalert.app.data.supabase.SupabaseDatabaseClient
import com.payalert.app.data.upi.UpiUriParser
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.Date
import java.util.UUID

class PaymentRepository(
    private val supabaseClient: SupabaseDatabaseClient = SupabaseDatabaseClient()
) {
    private data class StatusOverride(
        val status: String,
        val updatedAtMs: Long,
        val verifiedByUid: String? = null,
        val verifiedByName: String? = null,
        val proofId: String? = null,
        val proofImageUrl: String? = null
    )

    private val refreshSignal = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 64)
    private val localOverrides = MutableStateFlow<Map<String, StatusOverride>>(emptyMap())
    private val deletedRequestIds = MutableStateFlow<Set<String>>(emptySet())

    /**
     * Immediately wakes up all active real-time streams so backend changes reflect across all screens.
     */
    fun notifyDataChanged() {
        refreshSignal.tryEmit(Unit)
    }

    private fun <T> observeWithRealtime(
        pollIntervalMs: Long = 1500L,
        fetcher: suspend () -> Result<T>
    ): Flow<T> = flow {
        while (currentCoroutineContext().isActive) {
            val res = fetcher()
            if (res.isSuccess) {
                emit(res.getOrThrow())
            }
            withTimeoutOrNull(pollIntervalMs) {
                refreshSignal.first()
            }
        }
    }

    private fun applyOverride(
        req: PaymentRequest,
        override: StatusOverride?,
        nowMs: Long
    ): PaymentRequest {
        if (override == null) return req
        // Keep optimistic override for 5 seconds until backend reflects it
        if ((nowMs - override.updatedAtMs) > 5000L || req.status.equals(override.status, ignoreCase = true)) {
            return req
        }
        return req.copy(
            status = override.status,
            verifiedByUid = override.verifiedByUid ?: req.verifiedByUid,
            verifiedByName = override.verifiedByName ?: req.verifiedByName,
            proofId = override.proofId ?: req.proofId,
            proofImageUrl = override.proofImageUrl ?: req.proofImageUrl
        )
    }

    private fun recordLocalOverride(
        requestId: String,
        status: String,
        verifiedByUid: String? = null,
        verifiedByName: String? = null,
        proofId: String? = null,
        proofImageUrl: String? = null
    ) {
        localOverrides.value = localOverrides.value + (
            requestId to StatusOverride(
                status = status,
                updatedAtMs = System.currentTimeMillis(),
                verifiedByUid = verifiedByUid,
                verifiedByName = verifiedByName,
                proofId = proofId,
                proofImageUrl = proofImageUrl
            )
        )
    }

    private fun clearLocalOverride(requestId: String) {
        localOverrides.value = localOverrides.value - requestId
    }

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
                notifyDataChanged()
                Result.success(request)
            } else {
                Result.failure(res.exceptionOrNull()!!)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Real-time stream of all payment requests for a group.
     * Refreshes immediately on any local mutation and polls backend every 1.5s for external updates.
     */
    fun getGroupRequestsFlow(groupId: String): Flow<List<PaymentRequest>> {
        if (groupId.isBlank()) return flowOf(emptyList())

        return combine(
            observeWithRealtime { supabaseClient.getGroupPaymentRequests(groupId) },
            localOverrides,
            deletedRequestIds
        ) { list, overrides, deleted ->
            val now = System.currentTimeMillis()
            list.filter { it.requestId !in deleted }
                .map { applyOverride(it, overrides[it.requestId], now) }
        }.distinctUntilChanged()
    }

    /**
     * Real-time stream of a single payment request.
     * Refreshes immediately on any local mutation and polls backend every 1.5s for external updates.
     */
    fun getPaymentRequestFlow(requestId: String): Flow<PaymentRequest?> {
        if (requestId.isBlank()) return flowOf(null)

        return combine(
            observeWithRealtime { supabaseClient.getPaymentRequestById(requestId) },
            localOverrides,
            deletedRequestIds
        ) { req, overrides, deleted ->
            if (req == null || req.requestId in deleted) {
                null
            } else {
                applyOverride(req, overrides[req.requestId], System.currentTimeMillis())
            }
        }.distinctUntilChanged()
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
     * Refreshes immediately on any local mutation and polls backend every 1.5s for external updates.
     */
    fun getUserAllRequestsFlow(userUid: String): Flow<List<PaymentRequest>> {
        if (userUid.isBlank()) return flowOf(emptyList())

        return combine(
            observeWithRealtime { supabaseClient.getUserAllRequests(userUid) },
            localOverrides,
            deletedRequestIds
        ) { list, overrides, deleted ->
            val now = System.currentTimeMillis()
            list.filter { it.requestId !in deleted }
                .map { applyOverride(it, overrides[it.requestId], now) }
        }.distinctUntilChanged()
    }

    /**
     * Deletes a payment request by its ID.
     */
    suspend fun deletePaymentRequest(requestId: String): Result<Unit> {
        deletedRequestIds.value = deletedRequestIds.value + requestId
        val res = supabaseClient.deletePaymentRequest(requestId)
        if (res.isSuccess) {
            notifyDataChanged()
        } else {
            deletedRequestIds.value = deletedRequestIds.value - requestId
        }
        return res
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

            recordLocalOverride(requestId, PaymentRequestStatus.APPROVED.name)
            val res = supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.APPROVED.name,
                approvedAt = Date()
            )
            if (res.isSuccess) {
                notifyDataChanged()
            } else {
                clearLocalOverride(requestId)
            }
            res
        } catch (e: Exception) {
            clearLocalOverride(requestId)
            Result.failure(e)
        }
    }

    /**
     * Marks any payment request directly as paid/done (VERIFIED_PAID).
     * Immediately updates all real-time streams and removes it from pending categories.
     */
    suspend fun markAsPaid(
        requestId: String,
        actorUid: String,
        actorName: String
    ): Result<Unit> {
        return verifyPayment(requestId, actorUid, actorName)
    }

    /**
     * Payer or participant rejects payment request: -> REJECTED.
     * Immediately updates all real-time streams and removes it from pending categories.
     */
    suspend fun rejectRequest(
        requestId: String,
        payerUid: String,
        payerName: String,
        reason: String = ""
    ): Result<Unit> {
        return try {
            recordLocalOverride(requestId, PaymentRequestStatus.REJECTED.name)
            val res = supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.REJECTED.name,
                rejectedAt = Date()
            )
            if (res.isSuccess) {
                notifyDataChanged()
            } else {
                clearLocalOverride(requestId)
            }
            res
        } catch (e: Exception) {
            clearLocalOverride(requestId)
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

            recordLocalOverride(
                requestId = requestId,
                status = PaymentRequestStatus.PROOF_SUBMITTED.name,
                proofId = proofId,
                proofImageUrl = downloadUrl
            )
            val updateRes = supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.PROOF_SUBMITTED.name,
                proofId = proofId,
                proofImageUrl = downloadUrl,
                proofSubmittedAt = now
            )

            if (updateRes.isFailure) {
                clearLocalOverride(requestId)
                return Result.failure(updateRes.exceptionOrNull()!!)
            }

            notifyDataChanged()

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
            clearLocalOverride(requestId)
            Result.failure(e)
        }
    }

    /**
     * Confirms verification / payment completion: -> VERIFIED_PAID.
     */
    suspend fun verifyPayment(
        requestId: String,
        verifierUid: String,
        verifierName: String
    ): Result<Unit> {
        return try {
            recordLocalOverride(
                requestId = requestId,
                status = PaymentRequestStatus.VERIFIED_PAID.name,
                verifiedByUid = verifierUid,
                verifiedByName = verifierName
            )
            val res = supabaseClient.updatePaymentRequestStatus(
                requestId = requestId,
                status = PaymentRequestStatus.VERIFIED_PAID.name,
                verifiedByUid = verifierUid,
                verifiedByName = verifierName,
                verifiedAt = Date()
            )
            if (res.isSuccess) {
                notifyDataChanged()
            } else {
                clearLocalOverride(requestId)
            }
            res
        } catch (e: Exception) {
            clearLocalOverride(requestId)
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
