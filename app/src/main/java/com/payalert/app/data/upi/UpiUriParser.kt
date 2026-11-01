package com.payalert.app.data.upi

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

data class ParsedUpiData(
    val payeeVpa: String,
    val payeeName: String = "",
    val amount: Double? = null,
    val currency: String = "INR",
    val transactionNote: String = "",
    val transactionRef: String = "",
    val merchantCode: String = "",
    val mode: String = "",
    val orgId: String = "",
    val rawUri: String = ""
)

object UpiUriParser {

    private val UPI_VPA_REGEX = Regex("^[a-zA-Z0-9.\\-_]{2,256}@[a-zA-Z0-9.\\-_]{2,64}$")

    /**
     * Sanitizes a UPI ID string: trims, removes spaces/newlines, and replaces %40 with @.
     */
    fun sanitizeUpiId(upiId: String?): String {
        if (upiId.isNullOrBlank()) return ""
        return upiId.trim()
            .replace(" ", "")
            .replace("\n", "")
            .replace("\r", "")
            .replace("\t", "")
            .replace("%40", "@")
    }

    /**
     * Validates whether a given string is a valid UPI VPA (e.g. user@okhdfcbank or merchant@upi).
     */
    fun isValidUpiId(upiId: String?): Boolean {
        val clean = sanitizeUpiId(upiId)
        if (clean.isBlank()) return false
        return UPI_VPA_REGEX.matches(clean)
    }

    /**
     * Parses a scanned QR code text into ParsedUpiData.
     * Supports `upi://pay?...` URIs as well as bare UPI IDs or query strings.
     */
    fun parse(rawQr: String?): Result<ParsedUpiData> {
        if (rawQr.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Scanned QR code content is empty"))
        }

        val trimmed = rawQr.trim()
        val cleanVpaCandidate = sanitizeUpiId(trimmed)

        // Case 1: Plain UPI ID was scanned directly
        if (isValidUpiId(cleanVpaCandidate)) {
            val generatedUri = buildUpiUri(payeeVpa = cleanVpaCandidate)
            return Result.success(
                ParsedUpiData(
                    payeeVpa = cleanVpaCandidate,
                    payeeName = cleanVpaCandidate.substringBefore("@").replace(".", " ").trim().ifBlank { "Merchant" },
                    currency = "INR",
                    rawUri = generatedUri
                )
            )
        }

        // Case 2: UPI scheme URI (upi://pay?...)
        if (trimmed.startsWith("upi://pay", ignoreCase = true) || trimmed.contains("pa=")) {
            return try {
                val uriString = if (!trimmed.startsWith("upi://", ignoreCase = true)) {
                    "upi://pay?$trimmed"
                } else {
                    trimmed
                }

                val params = parseQueryParams(uriString)

                val rawPa = params["pa"]
                val cleanPa = sanitizeUpiId(rawPa)
                if (cleanPa.isBlank() || !isValidUpiId(cleanPa)) {
                    return Result.failure(IllegalArgumentException("QR code missing or invalid merchant UPI ID (pa)"))
                }

                val pn = params["pn"] ?: ""
                val amStr = params["am"]
                val am = amStr?.toDoubleOrNull()?.takeIf { it > 0 }
                val cu = params["cu"]?.uppercase(Locale.ROOT) ?: "INR"
                val tn = params["tn"] ?: ""
                val tr = params["tr"] ?: ""
                val mc = params["mc"] ?: ""
                val mode = params["mode"] ?: ""
                val orgId = params["orgid"] ?: ""

                Result.success(
                    ParsedUpiData(
                        payeeVpa = cleanPa,
                        payeeName = pn,
                        amount = am,
                        currency = cu,
                        transactionNote = tn,
                        transactionRef = tr,
                        merchantCode = mc,
                        mode = mode,
                        orgId = orgId,
                        rawUri = trimmed
                    )
                )
            } catch (e: Exception) {
                Result.failure(IllegalArgumentException("Failed to parse UPI QR code: ${e.message}", e))
            }
        }

        return Result.failure(
            IllegalArgumentException("Unsupported QR format. Please scan a valid merchant UPI QR code.")
        )
    }

    /**
     * Builds a clean, universal NPCI-compliant UPI payment URI for peer-to-peer requests:
     * upi://pay?pa=...&pn=...&am=...&cu=INR
     *
     * NPCI COMPLIANCE & CROSS-APP COMPATIBILITY RULES:
     * 1. 'pa' MUST NOT encode '@' as '%40' (e.g. user@oksbi, NOT user%40oksbi).
     * 2. 'pn' (Payee Name) is MANDATORY. Google Pay, PhonePe, Paytm, and BHIM reject URIs
     *    if 'pn' is absent or blank. If no custom name is available, a clean non-empty name
     *    is always populated.
     * 3. 'am' is formatted with 2 decimal places using Locale.US (e.g. 10.00).
     * 4. 'cu' is always 'INR'.
     * 5. 'mc', 'tr', 'mode', 'orgid', 'tn' are intentionally STRIPPED for peer-to-peer
     *    payment requests. These merchant-only parameters cause PhonePe, Google Pay, and
     *    Paytm to apply merchant-level restrictions (payment method limits, bank security
     *    blocks). Only Navi and FamPay are lenient enough to ignore them — hence the
     *    selective failures on the major apps.
     *
     *    Background: 'mc' (Merchant Category Code) signals a merchant transaction, which
     *    triggers RBI/NPCI rules that block credit cards and prepaid instruments.
     *    'mode' indicates the initiation channel (e.g. QR). 'tr' is a merchant transaction
     *    ref that can cause deduplication rejections on re-use. 'tn' is stripped for
     *    consistency and privacy.
     */
    fun buildUpiUri(
        payeeVpa: String,
        payeeName: String = "",
        amount: Double? = null,
        currency: String = "INR",
        // The following parameters are accepted for API compatibility but intentionally
        // ignored to ensure cross-app payment success on PhonePe, GPay, and Paytm.
        @Suppress("UNUSED_PARAMETER") transactionNote: String = "",
        @Suppress("UNUSED_PARAMETER") transactionRef: String = "",
        @Suppress("UNUSED_PARAMETER") merchantCode: String = "",
        @Suppress("UNUSED_PARAMETER") mode: String = "",
        @Suppress("UNUSED_PARAMETER") orgId: String = ""
    ): String {
        val cleanVpa = sanitizeUpiId(payeeVpa)
        require(isValidUpiId(cleanVpa)) { "Invalid merchant UPI ID: $payeeVpa" }

        val builder = StringBuilder("upi://pay?")
        // Raw '@' for pa is mandatory per NPCI spec
        builder.append("pa=").append(cleanVpa)

        // Payee Name (pn) is mandatory for GPay, PhonePe, and Paytm
        val cleanName = payeeName.trim()
            .replace(Regex("[^a-zA-Z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .take(50)
            .trim()

        val validName = when {
            cleanName.isNotBlank() && !cleanName.contains("@") -> cleanName
            cleanVpa.substringBefore("@").isNotBlank() -> {
                cleanVpa.substringBefore("@").replace(Regex("[^a-zA-Z0-9 ]"), " ").trim().ifBlank { "Merchant" }
            }
            else -> "Merchant"
        }
        builder.append("&pn=").append(urlEncode(validName))

        // mc, tr, mode, orgid, tn are intentionally omitted — see KDoc above.

        if (amount != null && amount > 0) {
            val formattedAmount = String.format(Locale.US, "%.2f", amount)
            builder.append("&am=").append(formattedAmount)
        }

        builder.append("&cu=").append(currency.ifBlank { "INR" })

        return builder.toString()
    }

    /**
     * Builds a clean payment URI from a base URI or fallback VPA and amount.
     * Merchant tags (mc, mode, orgid, tr, tn) are intentionally stripped to ensure
     * cross-app compatibility with PhonePe, Google Pay, and Paytm. See [buildUpiUri].
     */
    fun buildOrUpdateUri(
        baseUri: String?,
        payeeVpa: String,
        payeeName: String = "",
        amount: Double? = null,
        currency: String = "INR",
        transactionNote: String = "",
        transactionRef: String = "",
        merchantCode: String = "",
        mode: String = "",
        orgId: String = ""
    ): String {
        val cleanVpa = sanitizeUpiId(payeeVpa)
        val parsedBase = if (!baseUri.isNullOrBlank()) parse(baseUri).getOrNull() else null

        val finalVpa = if (isValidUpiId(cleanVpa)) cleanVpa else (parsedBase?.payeeVpa ?: "")
        if (!isValidUpiId(finalVpa)) return ""

        val finalName = when {
            payeeName.isNotBlank() && !payeeName.equals("Merchant", ignoreCase = true) -> payeeName
            parsedBase != null && parsedBase.payeeName.isNotBlank() -> parsedBase.payeeName
            else -> payeeName.ifBlank { "Merchant" }
        }
        val finalAmount = amount ?: parsedBase?.amount

        // Merchant-specific parameters are passed through to buildUpiUri but will be stripped there.
        return buildUpiUri(
            payeeVpa = finalVpa,
            payeeName = finalName,
            amount = finalAmount,
            currency = currency,
            transactionNote = transactionNote,
            transactionRef = transactionRef,
            merchantCode = merchantCode,
            mode = mode,
            orgId = orgId
        )
    }

    /**
     * Sanitizes any existing or stored UPI payment URI:
     * - Fixes pa=%40 to pa=@
     * - Guarantees 'pn' (Payee Name) is always included
     * - Strips merchant-only parameters (mc, tr, mode, orgid, tn) to ensure payments
     *   proceed on PhonePe, Google Pay, and Paytm (see buildUpiUri for full explanation)
     * - Formats amount to 2 decimal places with Locale.US
     */
    fun sanitizeUri(
        uriString: String?,
        fallbackVpa: String = "",
        fallbackAmount: Double? = null
    ): String {
        val cleanFallbackVpa = sanitizeUpiId(fallbackVpa)
        if (uriString.isNullOrBlank()) {
            return if (isValidUpiId(cleanFallbackVpa)) {
                buildUpiUri(payeeVpa = cleanFallbackVpa, amount = fallbackAmount)
            } else ""
        }
        val trimmed = uriString.trim()
        val parsed = parse(trimmed).getOrNull()
        return if (parsed != null && isValidUpiId(parsed.payeeVpa)) {
            buildUpiUri(
                payeeVpa = parsed.payeeVpa,
                payeeName = parsed.payeeName,
                amount = fallbackAmount ?: parsed.amount,
                currency = parsed.currency.ifBlank { "INR" }
                // mc, tr, mode, orgid, tn intentionally not forwarded — stripped for cross-app compat
            )
        } else if (isValidUpiId(cleanFallbackVpa)) {
            buildUpiUri(payeeVpa = cleanFallbackVpa, amount = fallbackAmount)
        } else {
            if (trimmed.startsWith("upi://pay", ignoreCase = true)) {
                val params = parseQueryParams(trimmed)
                val pa = sanitizeUpiId(params["pa"])
                if (isValidUpiId(pa)) {
                    val am = params["am"]?.toDoubleOrNull() ?: fallbackAmount
                    val pn = params["pn"] ?: ""
                    buildUpiUri(
                        payeeVpa = pa,
                        payeeName = pn,
                        amount = am
                        // mc, tr, mode, orgid, tn intentionally stripped
                    )
                } else {
                    trimmed.replace("%40", "@")
                }
            } else {
                trimmed.replace("%40", "@")
            }
        }
    }

    private fun parseQueryParams(uriString: String): Map<String, String> {
        val queryStartIndex = uriString.indexOf('?')
        if (queryStartIndex == -1 || queryStartIndex >= uriString.length - 1) {
            return emptyMap()
        }
        val queryString = uriString.substring(queryStartIndex + 1)
        val params = mutableMapOf<String, String>()
        val pairs = queryString.split("&")
        for (pair in pairs) {
            val parts = pair.split("=", limit = 2)
            if (parts.isNotEmpty()) {
                val key = parts[0].lowercase(Locale.ROOT).trim()
                val value = if (parts.size > 1) urlDecode(parts[1]) else ""
                if (key.isNotEmpty()) {
                    params[key] = value
                }
            }
        }
        return params
    }

    private fun urlEncode(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")
    }

    private fun urlDecode(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.toString())
        } catch (_: Exception) {
            value
        }
    }
}
