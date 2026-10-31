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
     * Builds a clean, universal NPCI-compliant UPI payment URI:
     * upi://pay?pa=...&pn=...&am=...&cu=INR
     *
     * NPCI COMPLIANCE & CROSS-APP COMPATIBILITY RULES:
     * 1. 'pa' MUST NOT encode '@' as '%40' (e.g. user@oksbi, NOT user%40oksbi).
     * 2. 'pn' (Payee Name) is MANDATORY. Google Pay, PhonePe, Paytm, and BHIM reject URIs
     *    if 'pn' is absent or blank. If no custom name is available, a clean non-empty name
     *    is always populated.
     * 3. 'am' is formatted with 2 decimal places using Locale.US (e.g. 10.00).
     * 4. 'cu' is always 'INR'.
     * 5. 'mc', 'tr', 'mode', 'orgid' are preserved if originating from a verified merchant QR.
     * 6. 'tn' (Transaction Note) is clean and URL-encoded.
     */
    fun buildUpiUri(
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

        if (merchantCode.isNotBlank()) {
            val cleanMc = merchantCode.filter { it.isDigit() }.take(4)
            if (cleanMc.length == 4) {
                builder.append("&mc=").append(cleanMc)
            }
        }

        if (transactionRef.isNotBlank()) {
            val cleanTr = transactionRef.filter { it.isLetterOrDigit() }.take(35)
            if (cleanTr.isNotBlank()) {
                builder.append("&tr=").append(cleanTr)
            }
        }

        if (mode.isNotBlank()) {
            val cleanMode = mode.filter { it.isDigit() }.take(2)
            if (cleanMode.isNotBlank()) {
                builder.append("&mode=").append(cleanMode)
            }
        }

        if (orgId.isNotBlank()) {
            val cleanOrgId = orgId.filter { it.isLetterOrDigit() }.take(10)
            if (cleanOrgId.isNotBlank()) {
                builder.append("&orgid=").append(cleanOrgId)
            }
        }

        if (amount != null && amount > 0) {
            val formattedAmount = String.format(Locale.US, "%.2f", amount)
            builder.append("&am=").append(formattedAmount)
        }

        builder.append("&cu=").append(currency.ifBlank { "INR" })

        if (transactionNote.isNotBlank()) {
            val cleanNote = transactionNote.replace(Regex("[^a-zA-Z0-9 ]"), " ").trim().take(50)
            if (cleanNote.isNotBlank()) {
                builder.append("&tn=").append(urlEncode(cleanNote))
            }
        }

        return builder.toString()
    }

    /**
     * Builds a clean payment URI from a base URI or fallback VPA and amount.
     * Preserves legitimate merchant tags (mc, mode, orgid, tr) when scanning merchant QRs.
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
        val finalMc = if (merchantCode.isNotBlank()) merchantCode else (parsedBase?.merchantCode ?: "")
        val finalMode = if (mode.isNotBlank()) mode else (parsedBase?.mode ?: "")
        val finalOrgId = if (orgId.isNotBlank()) orgId else (parsedBase?.orgId ?: "")
        val finalTr = if (transactionRef.isNotBlank()) transactionRef else (parsedBase?.transactionRef ?: "")
        val finalTn = if (transactionNote.isNotBlank()) transactionNote else (parsedBase?.transactionNote ?: "")

        return buildUpiUri(
            payeeVpa = finalVpa,
            payeeName = finalName,
            amount = finalAmount,
            currency = currency,
            transactionNote = finalTn,
            transactionRef = finalTr,
            merchantCode = finalMc,
            mode = finalMode,
            orgId = finalOrgId
        )
    }

    /**
     * Sanitizes any existing or stored UPI payment URI:
     * - Fixes pa=%40 to pa=@
     * - Guarantees 'pn' (Payee Name) is always included
     * - Preserves valid merchant parameters (mc, tr, mode, orgid) from scanned QRs
     * - Formats amount to 2 decimal places with Locale.US
     * - Compliant across all UPI apps (Navi, PhonePe, GPay, Paytm, BHIM, CRED)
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
                currency = parsed.currency.ifBlank { "INR" },
                transactionNote = parsed.transactionNote,
                transactionRef = parsed.transactionRef,
                merchantCode = parsed.merchantCode,
                mode = parsed.mode,
                orgId = parsed.orgId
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
                    val tn = params["tn"] ?: ""
                    val tr = params["tr"] ?: ""
                    val mc = params["mc"] ?: ""
                    val mode = params["mode"] ?: ""
                    val orgId = params["orgid"] ?: ""
                    buildUpiUri(
                        payeeVpa = pa,
                        payeeName = pn,
                        amount = am,
                        transactionNote = tn,
                        transactionRef = tr,
                        merchantCode = mc,
                        mode = mode,
                        orgId = orgId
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
