package com.payalert.app.ui.util

import android.util.Base64

object ImageUtils {

    /**
     * Resolves an image reference into an object that Coil's AsyncImage can load.
     * Supports:
     * 1. Supabase Storage public HTTPS URLs
     * 2. Firebase Storage HTTPS URLs
     * 3. Base64 data URIs ("data:image/jpeg;base64,...") -> decoded to ByteArray for instant rendering
     */
    fun resolveImageModel(urlOrData: String?): Any? {
        if (urlOrData.isNullOrBlank()) return null

        if (urlOrData.startsWith("data:image", ignoreCase = true) && urlOrData.contains("base64,")) {
            val base64Data = urlOrData.substringAfter("base64,")
            return try {
                Base64.decode(base64Data, Base64.DEFAULT)
            } catch (e: Exception) {
                urlOrData
            }
        }

        return urlOrData
    }
}
