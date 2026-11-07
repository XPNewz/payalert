package com.payalert.app.data.supabase

import com.payalert.app.data.config.SupabaseConfig
import com.payalert.app.data.model.Group
import com.payalert.app.data.model.GroupInvitation
import com.payalert.app.data.model.GroupMemberInfo
import com.payalert.app.data.model.InvitationStatus
import com.payalert.app.data.model.PaymentRequest
import com.payalert.app.data.model.User
import com.payalert.app.data.upi.UpiUriParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class SupabaseDatabaseClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    companion object {
        // Cached set of columns that do not exist in the remote Supabase schema cache (PGRST204)
        private val missingColumns = ConcurrentHashMap.newKeySet<String>()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun parseIsoDate(str: String?): Date? {
        if (str.isNullOrBlank()) return null
        return try {
            // Support both ISO with Z and with milliseconds
            val clean = str.replace("+00:00", "Z")
            if (clean.contains(".")) {
                val withMillis = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                withMillis.parse(clean.take(24) + "Z")
            } else {
                isoDateFormat.parse(clean)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatIsoDate(date: Date?): String {
        return if (date != null) isoDateFormat.format(date) else isoDateFormat.format(Date())
    }

    private fun getBaseUrl(): String {
        return SupabaseConfig.projectUrl.trim().trimEnd('/')
    }

    private fun newRequestBuilder(path: String): Request.Builder {
        val apiKey = SupabaseConfig.anonKey.trim()
        val url = "${getBaseUrl()}/rest/v1/$path"
        return Request.Builder()
            .url(url)
            .addHeader("apikey", apiKey)
            .addHeader("Authorization", "Bearer $apiKey")
    }

    // ==========================================
    // GROUPS
    // ==========================================

    suspend fun createGroup(group: Group): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("group_id", group.groupId)
                put("group_name", group.groupName)
                put("created_by", group.createdBy)
                put("member_uids", JSONArray(group.memberUids))
                put("created_at", formatIsoDate(group.createdAt ?: Date()))
            }

            val request = newRequestBuilder("groups")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errBody = response.body?.string() ?: ""
                Result.failure(IllegalStateException("Failed to create group in Supabase (${response.code}): $errBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getGroupById(groupId: String): Result<Group?> = withContext(Dispatchers.IO) {
        try {
            val request = newRequestBuilder("groups?group_id=eq.$groupId&select=*")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            if (array.length() == 0) {
                return@withContext Result.success(null)
            }

            val obj = array.getJSONObject(0)
            val memberArray = obj.optJSONArray("member_uids") ?: JSONArray()
            val memberUids = mutableListOf<String>()
            for (i in 0 until memberArray.length()) {
                memberUids.add(memberArray.getString(i))
            }

            val group = Group(
                groupId = obj.getString("group_id"),
                groupName = obj.optString("group_name", "Group"),
                createdBy = obj.optString("created_by", ""),
                memberUids = memberUids,
                createdAt = parseIsoDate(obj.optString("created_at"))
            )
            Result.success(group)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserGroups(userUid: String): Result<List<Group>> = withContext(Dispatchers.IO) {
        if (userUid.isBlank()) return@withContext Result.success(emptyList())
        try {
            // Query all groups and filter in client or query with cs (contains)
            val request = newRequestBuilder("groups?select=*&order=created_at.desc")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            val groups = mutableListOf<Group>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val memberArray = obj.optJSONArray("member_uids") ?: JSONArray()
                val memberUids = mutableListOf<String>()
                for (j in 0 until memberArray.length()) {
                    memberUids.add(memberArray.getString(j))
                }

                if (memberUids.contains(userUid)) {
                    groups.add(
                        Group(
                            groupId = obj.getString("group_id"),
                            groupName = obj.optString("group_name", "Group"),
                            createdBy = obj.optString("created_by", ""),
                            memberUids = memberUids,
                            createdAt = parseIsoDate(obj.optString("created_at"))
                        )
                    )
                }
            }

            Result.success(groups)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addMemberToGroup(groupId: String, newMemberUid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existingGroup = getGroupById(groupId).getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Group not found"))

            val currentMembers = existingGroup.memberUids.toMutableSet()
            currentMembers.add(newMemberUid)

            val json = JSONObject().apply {
                put("member_uids", JSONArray(currentMembers.toList()))
            }

            val request = newRequestBuilder("groups?group_id=eq.$groupId")
                .patch(json.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Failed to add member (${response.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // GROUP INVITATIONS
    // ==========================================

    suspend fun createInvitation(invitation: GroupInvitation): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("invitation_id", invitation.invitationId)
                put("group_id", invitation.groupId)
                put("group_name", invitation.groupName)
                put("code", invitation.code.trim().uppercase(Locale.ROOT))
                put("created_by", invitation.createdBy)
                put("status", invitation.status)
                put("expires_at", formatIsoDate(invitation.expiresAt))
                put("used_by", JSONArray(invitation.usedBy))
                put("created_at", formatIsoDate(invitation.createdAt ?: Date()))
            }

            val request = newRequestBuilder("group_invitations")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errBody = response.body?.string() ?: ""
                Result.failure(IllegalStateException("Failed to create invitation in Supabase (${response.code}): $errBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getInvitationByCode(code: String): Result<GroupInvitation?> = withContext(Dispatchers.IO) {
        try {
            val clean = code.trim().replace(" ", "").replace("-", "")
            val upper = clean.uppercase(Locale.ROOT)

            val request = newRequestBuilder("group_invitations?code=eq.$upper&status=eq.ACTIVE&limit=1")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            if (array.length() == 0) {
                return@withContext Result.success(null)
            }

            val obj = array.getJSONObject(0)
            val usedArray = obj.optJSONArray("used_by") ?: JSONArray()
            val usedBy = mutableListOf<String>()
            for (i in 0 until usedArray.length()) {
                usedBy.add(usedArray.getString(i))
            }

            val invite = GroupInvitation(
                invitationId = obj.getString("invitation_id"),
                groupId = obj.getString("group_id"),
                groupName = obj.optString("group_name", "Group"),
                code = obj.getString("code"),
                createdBy = obj.optString("created_by", ""),
                status = obj.optString("status", InvitationStatus.ACTIVE.name),
                expiresAt = parseIsoDate(obj.optString("expires_at")),
                usedBy = usedBy,
                createdAt = parseIsoDate(obj.optString("created_at"))
            )
            Result.success(invite)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getActiveInvitationForGroup(groupId: String): Result<GroupInvitation?> = withContext(Dispatchers.IO) {
        try {
            val request = newRequestBuilder("group_invitations?group_id=eq.$groupId&status=eq.ACTIVE&order=created_at.desc&limit=1")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            if (array.length() == 0) {
                return@withContext Result.success(null)
            }

            val obj = array.getJSONObject(0)
            val usedArray = obj.optJSONArray("used_by") ?: JSONArray()
            val usedBy = mutableListOf<String>()
            for (i in 0 until usedArray.length()) {
                usedBy.add(usedArray.getString(i))
            }

            val invite = GroupInvitation(
                invitationId = obj.getString("invitation_id"),
                groupId = obj.getString("group_id"),
                groupName = obj.optString("group_name", "Group"),
                code = obj.getString("code"),
                createdBy = obj.optString("created_by", ""),
                status = obj.optString("status", InvitationStatus.ACTIVE.name),
                expiresAt = parseIsoDate(obj.optString("expires_at")),
                usedBy = usedBy,
                createdAt = parseIsoDate(obj.optString("created_at"))
            )
            Result.success(invite)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordInvitationUsed(invitationId: String, userUid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val request = newRequestBuilder("group_invitations?invitation_id=eq.$invitationId&select=used_by")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            if (array.length() == 0) return@withContext Result.success(Unit)

            val usedArray = array.getJSONObject(0).optJSONArray("used_by") ?: JSONArray()
            val usedSet = mutableSetOf<String>()
            for (i in 0 until usedArray.length()) {
                usedSet.add(usedArray.getString(i))
            }
            usedSet.add(userUid)

            val patchJson = JSONObject().apply {
                put("used_by", JSONArray(usedSet.toList()))
            }

            val updateReq = newRequestBuilder("group_invitations?invitation_id=eq.$invitationId")
                .patch(patchJson.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(updateReq).execute()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // USERS
    // ==========================================

    suspend fun upsertUser(user: User): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("uid", user.uid)
                put("display_name", user.displayName)
                put("email", user.email)
                if (!user.fcmToken.isNullOrBlank()) {
                    put("fcm_token", user.fcmToken)
                }
                put("created_at", formatIsoDate(user.createdAt ?: Date()))
            }

            val request = newRequestBuilder("users")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Failed to upsert user (${response.code})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserFcmToken(uid: String, token: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank() || token.isBlank()) return@withContext Result.success(Unit)
        try {
            val json = JSONObject().apply {
                put("fcm_token", token)
            }
            val request = newRequestBuilder("users?uid=eq.$uid")
                .patch(json.toString().toRequestBody(jsonMediaType))
                .build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Failed to update fcm token: ${response.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUsersByIds(uids: List<String>): Result<List<User>> = withContext(Dispatchers.IO) {
        if (uids.isEmpty()) return@withContext Result.success(emptyList())
        try {
            // PostgREST in filter: uid=in.(uid1,uid2)
            val joined = uids.joinToString(",")
            val request = newRequestBuilder("users?uid=in.($joined)")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            val users = mutableListOf<User>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                users.add(
                    User(
                        uid = obj.getString("uid"),
                        displayName = obj.optString("display_name", "User"),
                        email = obj.optString("email", ""),
                        fcmToken = optNullableString(obj, "fcm_token"),
                        createdAt = parseIsoDate(obj.optString("created_at"))
                    )
                )
            }
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // PAYMENT REQUESTS
    // ==========================================

    suspend fun createPaymentRequest(req: PaymentRequest): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("request_id", req.requestId)
                put("group_id", req.groupId)
                put("group_name", req.groupName)
                put("requester_uid", req.requesterUid)
                put("requester_name", req.requesterName)
                put("selected_payer_uid", req.selectedPayerUid)
                put("selected_payer_name", req.selectedPayerName)
                put("merchant_name", req.merchantName)
                put("merchant_upi_id", req.merchantUpiId)
                put("amount", req.amount)
                put("status", req.status)
                if (req.currency.isNotBlank()) put("currency", req.currency)
                if (req.description.isNotBlank()) put("description", req.description)
                if (req.transactionRef.isNotBlank()) put("transaction_ref", req.transactionRef)
                if (req.paymentUri.isNotBlank()) put("payment_uri", req.paymentUri)
                if (!req.proofId.isNullOrBlank()) put("proof_id", req.proofId)
                if (!req.proofImageUrl.isNullOrBlank()) put("proof_image_url", req.proofImageUrl)
                if (!req.verifiedByUid.isNullOrBlank()) put("verified_by_uid", req.verifiedByUid)
                if (!req.verifiedByName.isNullOrBlank()) put("verified_by_name", req.verifiedByName)
                put("created_at", formatIsoDate(req.createdAt ?: Date()))
                if (req.expiresAt != null) put("expires_at", formatIsoDate(req.expiresAt))
                if (req.approvedAt != null) put("approved_at", formatIsoDate(req.approvedAt))
                if (req.rejectedAt != null) put("rejected_at", formatIsoDate(req.rejectedAt))
                if (req.proofSubmittedAt != null) put("proof_submitted_at", formatIsoDate(req.proofSubmittedAt))
                if (req.verifiedAt != null) put("verified_at", formatIsoDate(req.verifiedAt))
            }

            // Strip any columns previously discovered to be missing from the remote Supabase schema
            for (col in missingColumns) {
                json.remove(col)
            }

            var lastError = ""
            for (attempt in 0 until 15) {
                val request = newRequestBuilder("payment_requests")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(json.toString().toRequestBody(jsonMediaType))
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    enforceGroupCapacity(req.groupId, 5)
                    return@withContext Result.success(Unit)
                }

                val errBody = response.body?.string() ?: ""
                lastError = errBody

                // PGRST204: Could not find the 'column_name' column of 'payment_requests' in the schema cache
                if (response.code == 400 && errBody.contains("PGRST204")) {
                    val match = Regex("Could not find the '([^']+)' column").find(errBody)
                    if (match != null) {
                        val missingCol = match.groupValues[1]
                        missingColumns.add(missingCol)
                        json.remove(missingCol)
                        continue
                    }
                }

                return@withContext Result.failure(
                    IllegalStateException("Failed to create payment request in Supabase (${response.code}): $errBody")
                )
            }

            Result.failure(IllegalStateException("Failed to create payment request after schema retries: $lastError"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getGroupPaymentRequests(groupId: String): Result<List<PaymentRequest>> = withContext(Dispatchers.IO) {
        try {
            val request = newRequestBuilder("payment_requests?group_id=eq.$groupId&order=created_at.desc")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            val list = mutableListOf<PaymentRequest>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(parsePaymentRequestJson(obj))
            }

            // Enforce max capacity of 5: automatically delete older requests if count exceeds 5
            if (list.size > 5) {
                val excess = list.drop(5)
                for (oldReq in excess) {
                    deletePaymentRequest(oldReq.requestId)
                }
                Result.success(list.take(5))
            } else {
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePaymentRequest(requestId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (requestId.isBlank()) return@withContext Result.success(Unit)
        try {
            val request = newRequestBuilder("payment_requests?request_id=eq.$requestId")
                .delete()
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful || response.code == 404) {
                Result.success(Unit)
            } else {
                val err = response.body?.string() ?: ""
                Result.failure(IllegalStateException("Failed to delete payment request (${response.code}): $err"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun enforceGroupCapacity(groupId: String, maxCapacity: Int = 5): Result<Unit> = withContext(Dispatchers.IO) {
        if (groupId.isBlank()) return@withContext Result.success(Unit)
        try {
            val request = newRequestBuilder("payment_requests?group_id=eq.$groupId&order=created_at.desc&select=request_id")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)

            if (array.length() > maxCapacity) {
                for (i in maxCapacity until array.length()) {
                    val excessId = array.getJSONObject(i).getString("request_id")
                    deletePaymentRequest(excessId)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPaymentRequestById(requestId: String): Result<PaymentRequest?> = withContext(Dispatchers.IO) {
        try {
            val request = newRequestBuilder("payment_requests?request_id=eq.$requestId&limit=1")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            if (array.length() == 0) return@withContext Result.success(null)

            val pr = parsePaymentRequestJson(array.getJSONObject(0))
            Result.success(pr)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPendingRequestsForPayer(payerUid: String): Result<List<PaymentRequest>> = withContext(Dispatchers.IO) {
        if (payerUid.isBlank()) return@withContext Result.success(emptyList())
        try {
            val request = newRequestBuilder("payment_requests?selected_payer_uid=eq.$payerUid&status=eq.PENDING&order=created_at.desc&limit=5")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            val list = mutableListOf<PaymentRequest>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(parsePaymentRequestJson(obj))
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserRecentRequests(uid: String): Result<List<PaymentRequest>> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext Result.success(emptyList())
        try {
            val request = newRequestBuilder("payment_requests?or=(selected_payer_uid.eq.$uid,requester_uid.eq.$uid)&order=created_at.desc&limit=10")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            val list = mutableListOf<PaymentRequest>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(parsePaymentRequestJson(obj))
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserAllRequests(uid: String): Result<List<PaymentRequest>> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext Result.success(emptyList())
        try {
            val request = newRequestBuilder("payment_requests?or=(selected_payer_uid.eq.$uid,requester_uid.eq.$uid)&order=created_at.desc&limit=100")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            val array = JSONArray(body)
            val list = mutableListOf<PaymentRequest>()

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(parsePaymentRequestJson(obj))
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePaymentRequestStatus(
        requestId: String,
        status: String,
        approvedAt: Date? = null,
        rejectedAt: Date? = null,
        proofId: String? = null,
        proofImageUrl: String? = null,
        proofSubmittedAt: Date? = null,
        verifiedByUid: String? = null,
        verifiedByName: String? = null,
        verifiedAt: Date? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject().apply {
                put("status", status)
                if (approvedAt != null) put("approved_at", formatIsoDate(approvedAt))
                if (rejectedAt != null) put("rejected_at", formatIsoDate(rejectedAt))
                if (!proofId.isNullOrBlank()) put("proof_id", proofId)
                if (!proofImageUrl.isNullOrBlank()) put("proof_image_url", proofImageUrl)
                if (proofSubmittedAt != null) put("proof_submitted_at", formatIsoDate(proofSubmittedAt))
                if (!verifiedByUid.isNullOrBlank()) put("verified_by_uid", verifiedByUid)
                if (!verifiedByName.isNullOrBlank()) put("verified_by_name", verifiedByName)
                if (verifiedAt != null) put("verified_at", formatIsoDate(verifiedAt))
            }

            for (col in missingColumns) {
                json.remove(col)
            }

            var lastError = ""
            for (attempt in 0 until 10) {
                val request = newRequestBuilder("payment_requests?request_id=eq.$requestId")
                    .patch(json.toString().toRequestBody(jsonMediaType))
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    return@withContext Result.success(Unit)
                }

                val errBody = response.body?.string() ?: ""
                lastError = errBody

                if (response.code == 400 && errBody.contains("PGRST204")) {
                    val match = Regex("Could not find the '([^']+)' column").find(errBody)
                    if (match != null) {
                        val missingCol = match.groupValues[1]
                        missingColumns.add(missingCol)
                        json.remove(missingCol)
                        continue
                    }
                }

                return@withContext Result.failure(
                    IllegalStateException("Failed to update status in Supabase (${response.code}): $errBody")
                )
            }

            Result.failure(IllegalStateException("Failed to update status after schema retries: $lastError"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parsePaymentRequestJson(obj: JSONObject): PaymentRequest {
        val upiId = obj.optString("merchant_upi_id", "")
        val merchantName = obj.optString("merchant_name", "")
        val amount = obj.optDouble("amount", 0.0)
        val description = obj.optString("description", "")
        val txnRef = obj.optString("transaction_ref", "")
        val rawUri = obj.optString("payment_uri", "")

        val paymentUri = if (rawUri.isNotBlank()) {
            UpiUriParser.sanitizeUri(rawUri, fallbackVpa = upiId, fallbackAmount = amount)
        } else if (upiId.isNotBlank()) {
            UpiUriParser.buildUpiUri(
                payeeVpa = upiId,
                payeeName = merchantName,
                amount = amount
            )
        } else {
            ""
        }

        return PaymentRequest(
            requestId = obj.getString("request_id"),
            groupId = obj.getString("group_id"),
            groupName = obj.optString("group_name", ""),
            requesterUid = obj.optString("requester_uid", ""),
            requesterName = obj.optString("requester_name", ""),
            selectedPayerUid = obj.optString("selected_payer_uid", ""),
            selectedPayerName = obj.optString("selected_payer_name", ""),
            merchantName = merchantName,
            merchantUpiId = upiId,
            amount = amount,
            currency = obj.optString("currency", "INR"),
            description = description,
            transactionRef = txnRef,
            paymentUri = paymentUri,
            status = obj.optString("status", "PENDING"),
            proofId = optNullableString(obj, "proof_id"),
            proofImageUrl = optNullableString(obj, "proof_image_url"),
            verifiedByUid = optNullableString(obj, "verified_by_uid"),
            verifiedByName = optNullableString(obj, "verified_by_name"),
            createdAt = parseIsoDate(obj.optString("created_at")),
            expiresAt = parseIsoDate(obj.optString("expires_at")),
            approvedAt = parseIsoDate(obj.optString("approved_at")),
            rejectedAt = parseIsoDate(obj.optString("rejected_at")),
            proofSubmittedAt = parseIsoDate(obj.optString("proof_submitted_at")),
            verifiedAt = parseIsoDate(obj.optString("verified_at"))
        )
    }

    private fun optNullableString(obj: JSONObject, key: String): String? {
        return if (obj.has(key) && !obj.isNull(key)) obj.getString(key) else null
    }
}
