package com.payalert.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.payalert.app.R
import com.payalert.app.ui.IncomingAlertActivity
import com.payalert.app.ui.MainActivity

object NotificationHelper {

    const val CHANNEL_PAYMENT_ALERTS = "channel_payment_alerts_v2"
    const val CHANNEL_UPDATES = "channel_payment_updates_v2"
    const val CHANNEL_SERVICE = "channel_service_monitoring_v2"

    private const val NOTIFICATION_ID_BASE = 2000

    /**
     * Initializes Android Notification Channels with high importance, custom vibration, and sound.
     */
    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val defaultSoundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .build()

            // High priority channel for payer ringing alerts
            val alertsChannel = NotificationChannel(
                CHANNEL_PAYMENT_ALERTS,
                context.getString(R.string.channel_payment_alerts_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_payment_alerts_desc)
                enableLights(true)
                lightColor = android.graphics.Color.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 800)
                setSound(defaultSoundUri, audioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }

            // Normal channel for general payment updates (proof submitted, verified)
            val updatesChannel = NotificationChannel(
                CHANNEL_UPDATES,
                context.getString(R.string.channel_updates_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_updates_desc)
                enableVibration(true)
            }

            // Silent channel for background service monitoring
            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE,
                "Payment Alert Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors incoming payment requests from group members"
                setShowBadge(false)
            }

            notificationManager.createNotificationChannel(alertsChannel)
            notificationManager.createNotificationChannel(updatesChannel)
            notificationManager.createNotificationChannel(serviceChannel)
        }
    }

    /**
     * Builds a low-importance persistent notification for the background monitoring service.
     */
    fun buildServiceNotification(context: Context): Notification {
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setContentTitle("PayAlert Active")
            .setContentText("Listening for payment requests from your group")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * Shows the prominent incoming payment alert notification targeted to the selected payer.
     */
    fun showIncomingPaymentAlert(
        context: Context,
        requestId: String,
        requesterName: String,
        merchantName: String,
        amount: Double,
        purpose: String
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = (requestId.hashCode() and 0x7FFFFFFF) % 1000 + NOTIFICATION_ID_BASE

        // Full Screen Intent to wake up and display IncomingAlertActivity
        val fullScreenIntent = Intent(context, IncomingAlertActivity::class.java).apply {
            putExtra(IncomingAlertActivity.EXTRA_REQUEST_ID, requestId)
            putExtra(IncomingAlertActivity.EXTRA_REQUESTER_NAME, requesterName)
            putExtra(IncomingAlertActivity.EXTRA_MERCHANT_NAME, merchantName)
            putExtra(IncomingAlertActivity.EXTRA_AMOUNT, amount)
            putExtra(IncomingAlertActivity.EXTRA_PURPOSE, purpose)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // "VIEW REQUEST" Action
        val viewIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("route", "request_detail/$requestId")
            putExtra("requestId", requestId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val viewPendingIntent = PendingIntent.getActivity(
            context,
            notifId + 1,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // "REJECT" Action
        val rejectIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("action", "reject")
            putExtra("requestId", requestId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val rejectPendingIntent = PendingIntent.getActivity(
            context,
            notifId + 2,
            rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        val formattedAmount = String.format("₹%.2f", amount)
        val title = "PAYMENT REQUEST RECEIVED"
        val body = "Requester: $requesterName\nMerchant: $merchantName\nAmount: $formattedAmount\nPurpose: $purpose"

        val builder = NotificationCompat.Builder(context, CHANNEL_PAYMENT_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText("Requester: $requesterName • $formattedAmount for $merchantName")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setOngoing(false)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 800))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(viewPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(
                android.R.drawable.ic_menu_view,
                context.getString(R.string.notification_view_request),
                viewPendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(R.string.notification_reject_payment),
                rejectPendingIntent
            )

        notificationManager.notify(notifId, builder.build())
    }

    /**
     * Shows a standard notification for payment status updates (Proof submitted, verified, etc.)
     */
    fun showUpdateNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        requestId: String? = null
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java).apply {
            if (requestId != null) {
                putExtra("route", "request_detail/$requestId")
                putExtra("requestId", requestId)
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        notificationManager.notify(notificationId, builder.build())
    }
}
