package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/**
 * Android-specific raster image optimizer used during bundling when "Optimize images" is enabled.
 * Keeps images crisp while capping oversized dimensions and re-encoding large JPEGs/WEBPs.
 */
object AndroidImageOptimizer {
    private const val MAX_DIMENSION = 1600
    private const val MIN_OPTIMIZE_BYTES = 45 * 1024 // Skip tiny icons/badges

    fun optimize(bytes: ByteArray, mimeType: String): ByteArray {
        if (bytes.size < MIN_OPTIMIZE_BYTES) return bytes
        if (mimeType != "image/jpeg" && mimeType != "image/png" && mimeType != "image/webp") {
            return bytes
        }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return bytes

            val sampleSize = calculateInSampleSize(width, height, MAX_DIMENSION, MAX_DIMENSION)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return bytes

            val scaled = if (decoded.width > MAX_DIMENSION || decoded.height > MAX_DIMENSION) {
                val ratio = minOf(
                    MAX_DIMENSION.toFloat() / decoded.width,
                    MAX_DIMENSION.toFloat() / decoded.height
                )
                val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            when (mimeType) {
                "image/png" -> scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
                "image/webp" -> {
                    @Suppress("DEPRECATION")
                    scaled.compress(Bitmap.CompressFormat.WEBP, 82, out)
                }
                else -> scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            scaled.recycle()
            val candidate = out.toByteArray()
            if (candidate.isNotEmpty() && candidate.size < bytes.size) candidate else bytes
        } catch (_: Exception) {
            bytes
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
