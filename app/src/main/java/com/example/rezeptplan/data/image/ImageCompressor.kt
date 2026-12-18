package com.example.rezeptplan.data.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream

/**
 * Verkleinert ein generiertes Bild auf max. [maxWidth] px und speichert es als WebP.
 * Ein 1K-PNG (1–2 MB) wird so zu ca. 80–150 KB – schnelleres Laden auf Handy und Tablet.
 * `Bitmap.CompressFormat.WEBP` ist ab Android 4.0 verfügbar (ab API 30 als WEBP_LOSSY).
 */
object ImageCompressor {

    const val MAX_WIDTH = 1152
    const val WEBP_QUALITY = 80

    /** Liefert WebP-Bytes oder `null`, wenn das Bild nicht dekodiert werden kann. */
    fun toWebp(bytes: ByteArray, maxWidth: Int = MAX_WIDTH, quality: Int = WEBP_QUALITY): ByteArray? {
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val scaled = if (decoded.width > maxWidth) {
            val height = (decoded.height.toLong() * maxWidth / decoded.width).toInt().coerceAtLeast(1)
            decoded.scale(maxWidth, height)
        } else {
            decoded
        }
        return try {
            ByteArrayOutputStream(bytes.size / 8).use { out ->
                if (!scaled.compress(webpFormat(), quality, out)) return null
                out.toByteArray()
            }
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
    }

    @Suppress("DEPRECATION")
    private fun webpFormat(): Bitmap.CompressFormat =
        if (android.os.Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
}
