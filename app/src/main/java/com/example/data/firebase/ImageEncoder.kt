package com.example.data.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageEncoder {
    private const val MAX_DIMENSION = 640
    private const val MAX_ENCODED_CHARS = 220_000

    suspend fun encodeUriToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                } ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image"))

                val rawWidth = boundsOptions.outWidth
                val rawHeight = boundsOptions.outHeight
                if (rawWidth <= 0 || rawHeight <= 0) {
                    return@withContext Result.failure(IllegalArgumentException("Unsupported image format"))
                }

                var sampleSize = 1
                while (rawWidth / sampleSize > MAX_DIMENSION * 2 || rawHeight / sampleSize > MAX_DIMENSION * 2) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode image"))

                val largest = max(decoded.width, decoded.height)
                val scaled = if (largest > MAX_DIMENSION) {
                    val scale = MAX_DIMENSION.toFloat() / largest.toFloat()
                    val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                var quality = 78
                var encodedDataUri = ""
                while (quality >= 38) {
                    val baos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:image/jpeg;base64,$b64"
                    encodedDataUri = candidate
                    if (candidate.length <= MAX_ENCODED_CHARS) break
                    quality -= 12
                }
                scaled.recycle()

                if (encodedDataUri.length > MAX_ENCODED_CHARS) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Image is too large even after compression")
                    )
                }
                Result.success(encodedDataUri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
