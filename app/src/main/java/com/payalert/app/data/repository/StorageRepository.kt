package com.payalert.app.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.payalert.app.data.config.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

data class UploadedProofResult(
    val storagePath: String,
    val downloadUrl: String
)

/**
 * 100% FREE Storage Repository using Supabase Storage REST API.
 * Includes built-in In-Database Base64 fallback if Supabase credentials are not yet configured.
 *
 * Guarantees:
 * - NO Firebase Storage billing or Blaze plan required.
 * - NO credit card needed.
 * - Works immediately and securely.
 */
class StorageRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {

    /**
     * Uploads a compressed payment proof screenshot.
     * Uses Supabase Storage if configured; otherwise gracefully falls back to
     * compressed In-Firestore Base64 data URL.
     */
    suspend fun uploadProofScreenshot(
        bitmap: Bitmap,
        groupId: String,
        requestId: String,
        uploaderUid: String
    ): Result<UploadedProofResult> = withContext(Dispatchers.IO) {
        try {
            val filename = "proof_${requestId}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"

            var supabaseSuccessResult: UploadedProofResult? = null

            if (SupabaseConfig.isConfigured) {
                try {
                    // Resize for mobile screen while keeping crisp UPI reference details
                    val compressedBytes = compressBitmap(bitmap, maxDimension = 1200, quality = 80)
                    if (compressedBytes.size <= 5 * 1024 * 1024) {
                        val cleanBaseUrl = SupabaseConfig.projectUrl.trim().trimEnd('/')
                        val bucket = SupabaseConfig.bucketName.trim()
                        val filePath = "$groupId/$filename"
                        val uploadUrl = "$cleanBaseUrl/storage/v1/object/$bucket/$filePath"

                        val mediaType = "image/jpeg".toMediaType()
                        val requestBody = compressedBytes.toRequestBody(mediaType)

                        val request = Request.Builder()
                            .url(uploadUrl)
                            .addHeader("apikey", SupabaseConfig.anonKey.trim())
                            .addHeader("Authorization", "Bearer ${SupabaseConfig.anonKey.trim()}")
                            .addHeader("x-upsert", "true")
                            .post(requestBody)
                            .build()

                        val response = client.newCall(request).execute()
                        if (response.isSuccessful) {
                            val publicUrl = "$cleanBaseUrl/storage/v1/object/public/$bucket/$filePath"
                            supabaseSuccessResult = UploadedProofResult(
                                storagePath = "$bucket/$filePath",
                                downloadUrl = publicUrl
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Gracefully fallback to Firestore Base64
                }
            }

            if (supabaseSuccessResult != null) {
                Result.success(supabaseSuccessResult)
            } else {
                // Built-in 100% Free Fallback: Compress for Firestore document storage (~45-75KB)
                val firestoreBytes = compressBitmap(bitmap, maxDimension = 900, quality = 65)
                val base64String = Base64.encodeToString(firestoreBytes, Base64.NO_WRAP)
                val dataUri = "data:image/jpeg;base64,$base64String"

                Result.success(
                    UploadedProofResult(
                        storagePath = "firestore/proofs/$groupId/$filename",
                        downloadUrl = dataUri
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun compressBitmap(bitmap: Bitmap, maxDimension: Int, quality: Int): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val scaledBitmap = if (width > maxDimension || height > maxDimension) {
            val ratio = width.toFloat() / height.toFloat()
            val newWidth: Int
            val newHeight: Int
            if (ratio > 1f) {
                newWidth = maxDimension
                newHeight = (maxDimension / ratio).toInt()
            } else {
                newHeight = maxDimension
                newWidth = (maxDimension * ratio).toInt()
            }
            Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
        } else {
            bitmap
        }

        val stream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        return stream.toByteArray()
    }
}
