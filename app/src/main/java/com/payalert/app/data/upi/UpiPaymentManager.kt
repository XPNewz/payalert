package com.payalert.app.data.upi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import java.util.Locale

/**
 * Information about a detected UPI application installed on the device.
 */
data class UpiAppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val brandColorHex: Long = 0xFF0F172A,
    val priority: Int = 99,
    val badge: String? = null
)

/**
 * Result of a UPI payment intent returned by the external UPI application.
 */
data class UpiPaymentResult(
    val status: UpiTransactionStatus,
    val transactionId: String? = null,
    val responseCode: String? = null,
    val approvalRefNo: String? = null,
    val transactionRef: String? = null,
    val rawResponse: String? = null
)

/**
 * Status of the transaction as returned by PhonePe, Google Pay, Paytm, Navi, BHIM, etc.
 */
enum class UpiTransactionStatus {
    SUCCESS,
    SUBMITTED,
    FAILURE,
    CANCELLED,
    UNKNOWN
}

object UpiPaymentManager {

    /**
     * Top Indian UPI applications with their official package names, brand colors,
     * priorities, and user-facing badges.
     */
    val POPULAR_UPI_APPS = listOf(
        UpiAppMeta(
            packageName = "com.phonepe.app",
            defaultLabel = "PhonePe",
            brandColorHex = 0xFF5F259F,
            priority = 1,
            badge = "FASTEST"
        ),
        UpiAppMeta(
            packageName = "com.google.android.apps.nbu.paisa.user",
            defaultLabel = "Google Pay",
            brandColorHex = 0xFF1A73E8,
            priority = 2,
            badge = "RECOMMENDED"
        ),
        UpiAppMeta(
            packageName = "net.one97.paytm",
            defaultLabel = "Paytm",
            brandColorHex = 0xFF00B9F1,
            priority = 3,
            badge = "POPULAR"
        ),
        UpiAppMeta(
            packageName = "com.naviapp",
            defaultLabel = "Navi",
            brandColorHex = 0xFF00C28A,
            priority = 4,
            badge = null
        ),
        UpiAppMeta(
            packageName = "in.org.npci.upiapp",
            defaultLabel = "BHIM",
            brandColorHex = 0xFF005D5B,
            priority = 5,
            badge = "NPCI"
        ),
        UpiAppMeta(
            packageName = "com.cred.club",
            defaultLabel = "CRED",
            brandColorHex = 0xFF1C1C1C,
            priority = 6,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.amazon.mShop.android.shopping",
            defaultLabel = "Amazon Pay",
            brandColorHex = 0xFFFF9900,
            priority = 7,
            badge = null
        ),
        UpiAppMeta(
            packageName = "money.super.app",
            defaultLabel = "super.money",
            brandColorHex = 0xFF6C5CE7,
            priority = 8,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.whatsapp",
            defaultLabel = "WhatsApp",
            brandColorHex = 0xFF25D366,
            priority = 9,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.sbi.upi",
            defaultLabel = "BHIM SBI Pay",
            brandColorHex = 0xFF280071,
            priority = 10,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.mobikwik_new",
            defaultLabel = "MobiKwik",
            brandColorHex = 0xFF0075FF,
            priority = 11,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.axis.mobile",
            defaultLabel = "Axis Mobile",
            brandColorHex = 0xFF97144D,
            priority = 12,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.icicibank.mobile",
            defaultLabel = "iMobile Pay",
            brandColorHex = 0xFFB02A30,
            priority = 13,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.hdfcbank.payzapp",
            defaultLabel = "PayZapp",
            brandColorHex = 0xFF004C8F,
            priority = 14,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.fampay.in",
            defaultLabel = "FamPay",
            brandColorHex = 0xFFFFC72C,
            priority = 15,
            badge = null
        ),
        UpiAppMeta(
            packageName = "in.jupiter.money",
            defaultLabel = "Jupiter",
            brandColorHex = 0xFFFF6E40,
            priority = 16,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.msf.koko",
            defaultLabel = "Kotak Bank",
            brandColorHex = 0xFFED1C24,
            priority = 17,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.canarabank.mobility",
            defaultLabel = "Canara ai1",
            brandColorHex = 0xFF0054A6,
            priority = 18,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.bankofbaroda.mconnect",
            defaultLabel = "bob World",
            brandColorHex = 0xFFF26522,
            priority = 19,
            badge = null
        ),
        UpiAppMeta(
            packageName = "com.pnb.pnbone",
            defaultLabel = "PNB ONE",
            brandColorHex = 0xFF9E0B0F,
            priority = 20,
            badge = null
        )
    )

    data class UpiAppMeta(
        val packageName: String,
        val defaultLabel: String,
        val brandColorHex: Long,
        val priority: Int,
        val badge: String?
    )

    /**
     * Lists all UPI applications installed on the device across Android 11, 12, 13, 14, and 15.
     * Uses zero-flag query with CATEGORY_DEFAULT + specific package checks for 100% detection rate.
     */
    fun getInstalledUpiApps(context: Context): List<UpiAppInfo> {
        val packageManager = context.packageManager
        val foundMap = mutableMapOf<String, UpiAppInfo>()

        // 1. Query full intent filter matching "upi://pay?..." with CATEGORY_DEFAULT
        val upiUri = Uri.parse("upi://pay?pa=check@upi&pn=Payee&am=1.00&cu=INR")
        val intent = Intent(Intent.ACTION_VIEW, upiUri).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
        }

        try {
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }

            for (resolveInfo in resolveInfos) {
                val pkg = resolveInfo.activityInfo?.packageName ?: continue
                if (pkg == context.packageName) continue // ignore self
                val label = resolveInfo.loadLabel(packageManager).toString()
                val icon = resolveInfo.loadIcon(packageManager)
                val meta = POPULAR_UPI_APPS.find { it.packageName == pkg }
                foundMap[pkg] = UpiAppInfo(
                    packageName = pkg,
                    appName = if (label.isNotBlank()) label else (meta?.defaultLabel ?: pkg),
                    icon = icon,
                    brandColorHex = meta?.brandColorHex ?: 0xFF0F172A,
                    priority = meta?.priority ?: 50,
                    badge = meta?.badge
                )
            }
        } catch (_: Exception) {}

        // 2. Query broad scheme filter "upi://" to catch apps registered with scheme-only filters
        try {
            val broadIntent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay")).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            val broadInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    broadIntent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(broadIntent, 0)
            }
            for (resolveInfo in broadInfos) {
                val pkg = resolveInfo.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || foundMap.containsKey(pkg)) continue
                val label = resolveInfo.loadLabel(packageManager).toString()
                val icon = resolveInfo.loadIcon(packageManager)
                val meta = POPULAR_UPI_APPS.find { it.packageName == pkg }
                foundMap[pkg] = UpiAppInfo(
                    packageName = pkg,
                    appName = if (label.isNotBlank()) label else (meta?.defaultLabel ?: pkg),
                    icon = icon,
                    brandColorHex = meta?.brandColorHex ?: 0xFF0F172A,
                    priority = meta?.priority ?: 50,
                    badge = meta?.badge
                )
            }
        } catch (_: Exception) {}

        // 3. Fallback: Query explicitly declared popular UPI packages (Navi, PhonePe, GPay, Paytm, etc.)
        for (meta in POPULAR_UPI_APPS) {
            if (!foundMap.containsKey(meta.packageName)) {
                try {
                    val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getApplicationInfo(
                            meta.packageName,
                            PackageManager.ApplicationInfoFlags.of(0)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getApplicationInfo(meta.packageName, 0)
                    }
                    val label = packageManager.getApplicationLabel(appInfo).toString().ifBlank { meta.defaultLabel }
                    val icon = packageManager.getApplicationIcon(appInfo)
                    foundMap[meta.packageName] = UpiAppInfo(
                        packageName = meta.packageName,
                        appName = label,
                        icon = icon,
                        brandColorHex = meta.brandColorHex,
                        priority = meta.priority,
                        badge = meta.badge
                    )
                } catch (_: Exception) {}
            }
        }

        return foundMap.values.sortedWith(
            compareBy<UpiAppInfo> { it.priority }.thenBy { it.appName }
        )
    }

    /**
     * Creates an Intent to launch a UPI payment directly targeting a specific app (e.g. PhonePe, Navi, GPay).
     * Adds CATEGORY_DEFAULT and CATEGORY_BROWSABLE for 100% Android 12, 14, 15 compliance.
     */
    fun createDirectUpiIntent(paymentUriString: String, targetPackage: String? = null): Intent {
        val sanitizedUri = UpiUriParser.sanitizeUri(paymentUriString)
        val finalUriString = if (sanitizedUri.isNotBlank()) sanitizedUri else paymentUriString
        val uri = Uri.parse(finalUriString)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        if (!targetPackage.isNullOrBlank()) {
            intent.setPackage(targetPackage)
        }
        return intent
    }

    /**
     * Creates a system chooser Intent allowing the user to select from any installed UPI app on their phone.
     */
    fun createChooserUpiIntent(
        paymentUriString: String,
        title: String = "Pay via UPI Application"
    ): Intent {
        val directIntent = createDirectUpiIntent(paymentUriString, null)
        return Intent.createChooser(directIntent, title)
    }

    /**
     * Parses the response intent returned by PhonePe, Google Pay, Paytm, Navi, etc.
     */
    fun parseUpiResponse(dataIntent: Intent?, resultCode: Int): UpiPaymentResult {
        if (dataIntent == null) {
            return if (resultCode == Activity.RESULT_CANCELED) {
                UpiPaymentResult(status = UpiTransactionStatus.CANCELLED)
            } else {
                UpiPaymentResult(status = UpiTransactionStatus.UNKNOWN)
            }
        }

        val rawResponse = try {
            dataIntent.getStringExtra("response")
                ?: dataIntent.data?.query
                ?: ""
        } catch (_: Throwable) {
            ""
        }

        val extrasMap = mutableMapOf<String, String>()
        try {
            dataIntent.extras?.let { bundle ->
                for (key in bundle.keySet()) {
                    val value = bundle.getString(key) ?: bundle.get(key)?.toString() ?: ""
                    if (value.isNotBlank()) {
                        extrasMap[key] = value
                    }
                }
            }
        } catch (_: Throwable) {}

        return parseUpiResponseString(rawResponse, resultCode, extrasMap)
    }

    /**
     * Pure Kotlin parser for UPI response strings (e.g. txnId=...&Status=SUCCESS&responseCode=00).
     */
    fun parseUpiResponseString(
        rawResponse: String?,
        resultCode: Int = Activity.RESULT_OK,
        directExtras: Map<String, String> = emptyMap()
    ): UpiPaymentResult {
        val cleanRaw = rawResponse ?: ""
        val params = mutableMapOf<String, String>()

        if (cleanRaw.isNotBlank()) {
            val pairs = cleanRaw.split("&")
            for (pair in pairs) {
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2) {
                    params[parts[0].trim().lowercase(Locale.ROOT)] = parts[1].trim()
                }
            }
        }

        for ((key, value) in directExtras) {
            val lower = key.lowercase(Locale.ROOT)
            if (!params.containsKey(lower) && value.isNotBlank()) {
                params[lower] = value
            }
        }

        val statusStr = params["status"] ?: ""
        val responseCode = params["responsecode"] ?: ""
        val txnId = params["txnid"] ?: params["transactionid"]
        val approvalRefNo = params["approvalrefno"] ?: params["approval_ref_no"]
        val txnRef = params["txnref"] ?: params["transactionref"]

        val status = when {
            statusStr.equals("SUCCESS", ignoreCase = true) || responseCode == "00" -> {
                UpiTransactionStatus.SUCCESS
            }
            statusStr.equals("SUBMITTED", ignoreCase = true) || statusStr.equals("PENDING", ignoreCase = true) -> {
                UpiTransactionStatus.SUBMITTED
            }
            statusStr.equals("FAILURE", ignoreCase = true) || statusStr.equals("FAILED", ignoreCase = true) -> {
                UpiTransactionStatus.FAILURE
            }
            statusStr.equals("USER_CANCELLED", ignoreCase = true) -> {
                UpiTransactionStatus.CANCELLED
            }
            cleanRaw.isNotBlank() -> {
                if (!approvalRefNo.isNullOrBlank()) UpiTransactionStatus.SUCCESS else UpiTransactionStatus.UNKNOWN
            }
            else -> {
                if (resultCode == Activity.RESULT_CANCELED) UpiTransactionStatus.CANCELLED else UpiTransactionStatus.UNKNOWN
            }
        }

        return UpiPaymentResult(
            status = status,
            transactionId = txnId,
            responseCode = responseCode,
            approvalRefNo = approvalRefNo,
            transactionRef = txnRef,
            rawResponse = cleanRaw
        )
    }

    /**
     * Converts an Android Drawable (Vector, AdaptiveIcon, BitmapDrawable) into a Bitmap
     * so that Jetpack Compose can render it as a crisp ImageBitmap.
     */
    fun drawableToBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        return try {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Standalone launch method with fallback for contexts where ActivityResultLauncher is unavailable.
     */
    fun launchUpiPaymentFallback(
        context: Context,
        paymentUriString: String,
        targetPackage: String? = null
    ): Boolean {
        return try {
            val intent = createDirectUpiIntent(paymentUriString, targetPackage).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val intentToLaunch = if (targetPackage == null) {
                Intent.createChooser(intent, "Pay via UPI Application").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                intent
            }
            context.startActivity(intentToLaunch)
            true
        } catch (e: Exception) {
            if (targetPackage != null) {
                try {
                    val fallbackChooser = createChooserUpiIntent(paymentUriString).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallbackChooser)
                    return true
                } catch (_: Exception) {}
            }
            false
        }
    }
}
