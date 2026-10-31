package com.payalert.app.service

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.payalert.app.data.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PayAlertFcmService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val authRepository by lazy { AuthRepository() }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            serviceScope.launch {
                authRepository.updateFcmToken(uid, token)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val eventType = data["type"] ?: return

        when (eventType) {
            "PAYMENT_REQUEST" -> {
                val requestId = data["requestId"] ?: ""
                val requesterName = data["requesterName"] ?: "A group member"
                val merchantName = data["merchantName"] ?: "Merchant"
                val amount = data["amount"]?.toDoubleOrNull() ?: 0.0
                val purpose = data["purpose"] ?: "Payment"

                NotificationHelper.showIncomingPaymentAlert(
                    context = applicationContext,
                    requestId = requestId,
                    requesterName = requesterName,
                    merchantName = merchantName,
                    amount = amount,
                    purpose = purpose
                )
            }

            "PROOF_SUBMITTED" -> {
                val requestId = data["requestId"] ?: ""
                val payerName = data["payerName"] ?: "Payer"
                val amount = data["amount"] ?: ""
                val title = "Payment Proof Submitted"
                val body = "$payerName uploaded payment proof for ₹$amount. Tap to view and show shopkeeper."

                NotificationHelper.showUpdateNotification(
                    context = applicationContext,
                    notificationId = (requestId.hashCode() and 0x7FFFFFFF) % 1000 + 3000,
                    title = title,
                    body = body,
                    requestId = requestId
                )
            }

            "PAYMENT_APPROVED" -> {
                val requestId = data["requestId"] ?: ""
                val payerName = data["payerName"] ?: "Payer"
                val title = "Payment Request Accepted"
                val body = "$payerName has accepted your payment request and is proceeding with UPI."

                NotificationHelper.showUpdateNotification(
                    context = applicationContext,
                    notificationId = (requestId.hashCode() and 0x7FFFFFFF) % 1000 + 4000,
                    title = title,
                    body = body,
                    requestId = requestId
                )
            }

            "PAYMENT_REJECTED" -> {
                val requestId = data["requestId"] ?: ""
                val payerName = data["payerName"] ?: "Payer"
                val title = "Payment Request Rejected"
                val body = "$payerName rejected the payment request."

                NotificationHelper.showUpdateNotification(
                    context = applicationContext,
                    notificationId = (requestId.hashCode() and 0x7FFFFFFF) % 1000 + 5000,
                    title = title,
                    body = body,
                    requestId = requestId
                )
            }

            "PAYMENT_VERIFIED" -> {
                val requestId = data["requestId"] ?: ""
                val verifierName = data["verifierName"] ?: "Requester"
                val title = "Payment Verified & Paid"
                val body = "Payment has been confirmed with the merchant by $verifierName."

                NotificationHelper.showUpdateNotification(
                    context = applicationContext,
                    notificationId = (requestId.hashCode() and 0x7FFFFFFF) % 1000 + 6000,
                    title = title,
                    body = body,
                    requestId = requestId
                )
            }
        }
    }
}
