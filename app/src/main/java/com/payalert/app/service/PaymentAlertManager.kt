package com.payalert.app.service

import android.content.Context
import android.content.Intent
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.PaymentRequestStatus
import com.payalert.app.data.repository.PaymentRepository
import com.payalert.app.ui.IncomingAlertActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object PaymentAlertManager {

    private const val PREFS_NAME = "payalert_alerts"
    private const val KEY_ALERTED_IDS = "alerted_request_ids"

    private val alertedRequestIds = ConcurrentHashMap.newKeySet<String>()
    private var monitorJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val paymentRepository = PaymentRepository()
    private var isInitialized = false

    private fun initPrefs(context: Context) {
        if (!isInitialized) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getStringSet(KEY_ALERTED_IDS, emptySet()) ?: emptySet()
            alertedRequestIds.addAll(saved)
            isInitialized = true
        }
    }

    private fun markAlerted(context: Context, requestId: String) {
        initPrefs(context)
        alertedRequestIds.add(requestId)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_ALERTED_IDS, HashSet(alertedRequestIds)).apply()
    }

    fun isAlreadyAlerted(context: Context, requestId: String): Boolean {
        initPrefs(context)
        return alertedRequestIds.contains(requestId)
    }

    /**
     * Immediately triggers the full-screen ringing alert and high-priority notification.
     */
    fun triggerIncomingAlert(context: Context, request: PaymentRequest) {
        if (request.requestId.isBlank() || request.isExpired) return
        if (request.statusEnum != PaymentRequestStatus.PENDING) return
        if (isAlreadyAlerted(context, request.requestId)) return

        markAlerted(context, request.requestId)

        // 1. Post High-Priority Full Screen & Heads-Up Notification with sound & vibration
        NotificationHelper.showIncomingPaymentAlert(
            context = context,
            requestId = request.requestId,
            requesterName = request.requesterName.ifBlank { "Group Member" },
            merchantName = request.merchantName.ifBlank { "Merchant" },
            amount = request.amount,
            purpose = request.description.ifBlank { "Payment Request" }
        )

        // 2. Launch IncomingAlertActivity directly
        try {
            val alertIntent = Intent(context, IncomingAlertActivity::class.java).apply {
                putExtra(IncomingAlertActivity.EXTRA_REQUEST_ID, request.requestId)
                putExtra(IncomingAlertActivity.EXTRA_REQUESTER_NAME, request.requesterName.ifBlank { "Group Member" })
                putExtra(IncomingAlertActivity.EXTRA_MERCHANT_NAME, request.merchantName.ifBlank { "Merchant" })
                putExtra(IncomingAlertActivity.EXTRA_AMOUNT, request.amount)
                putExtra(IncomingAlertActivity.EXTRA_PURPOSE, request.description.ifBlank { "Payment Request" })
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            context.startActivity(alertIntent)
        } catch (_: Exception) {
            // Background activity start may be gated by OS; fullScreenIntent in Notification handles it
        }
    }

    /**
     * Checks for pending requests assigned to the payer and alerts if any are found.
     */
    suspend fun checkPendingRequests(context: Context, currentUid: String) {
        if (currentUid.isBlank()) return
        val res = paymentRepository.getPendingRequestsForPayer(currentUid)
        if (res.isSuccess) {
            val requests = res.getOrThrow()
            for (req in requests) {
                if (req.statusEnum == PaymentRequestStatus.PENDING && !req.isExpired) {
                    triggerIncomingAlert(context, req)
                }
            }
        }
    }

    /**
     * Starts continuous polling for incoming alerts while the user is active.
     */
    @Synchronized
    fun startMonitoring(context: Context, currentUid: String) {
        if (currentUid.isBlank()) return
        val appContext = context.applicationContext
        initPrefs(appContext)

        if (monitorJob?.isActive == true) return

        monitorJob = scope.launch {
            while (isActive) {
                try {
                    checkPendingRequests(appContext, currentUid)
                } catch (_: Exception) {}
                delay(2500)
            }
        }
    }

    @Synchronized
    fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
    }
}
