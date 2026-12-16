package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ReceiptImageUtils {
    private const val MAX_DIMENSION_PX = 800
    private const val JPEG_QUALITY = 70
    const val SUPPORT_TELEGRAM_URL = "https://t.me/GOATSupportOfficial"

    /**
     * Reads a picked image Uri via ContentResolver, safely subsamples to avoid OOM,
     * scales down to at most 800x800 preserving aspect ratio, compresses as JPEG @ 70% quality,
     * and returns a Base64-encoded string suitable for offline local database storage.
     */
    suspend fun compressUriToBase64Jpeg(
        context: Context,
        uri: Uri,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scale = min(
                1.0f,
                min(
                    MAX_DIMENSION_PX.toFloat() / decoded.width.toFloat(),
                    MAX_DIMENSION_PX.toFloat() / decoded.height.toFloat(),
                ),
            )

            val finalBitmap = if (scale < 0.999f) {
                val targetW = max(1, (decoded.width * scale).roundToInt())
                val targetH = max(1, (decoded.height * scale).roundToInt())
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            finalBitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun openSupportTelegram(context: Context, url: String = SUPPORT_TELEGRAM_URL) {
        val parsed = Uri.parse(url)
        if (parsed.scheme != "https") return
        val host = parsed.host.orEmpty().lowercase()
        val username = parsed.pathSegments.firstOrNull()?.takeIf {
            (host == "t.me" || host == "telegram.me") &&
                it.matches(Regex("^[A-Za-z0-9_]{3,64}$"))
        }

        if (username != null) {
            val tgIntent = Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$username")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedApp = runCatching {
                context.startActivity(tgIntent)
                true
            }.getOrDefault(false)
            if (openedApp) return
        }

        val webIntent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}
