package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.data.EndoCareRepository
import com.example.export.LoveCornerImageUtils
import com.example.model.LoveCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class LoveCornerWidgetSnapshot(
    val cardId: String = "",
    val senderLabel: String = "",
    val noteText: String = "",
    val dateLabel: String = "",
    val hasVisualMedia: Boolean = false
) {
    val hasCard: Boolean get() = cardId.isNotBlank() || noteText.isNotBlank() || hasVisualMedia
}

object LoveCornerWidgetStorage {
    private const val TAG = "LoveCornerWidgetStore"
    private const val PREVIEW_FILE_NAME = "love_corner_widget_preview.jpg"
    private const val MAX_PREVIEW_PX = 320

    fun getPreviewFile(context: Context): File =
        File(context.applicationContext.filesDir, PREVIEW_FILE_NAME)

    suspend fun saveLatestCardSnapshot(context: Context, card: LoveCard?) {
        val appContext = context.applicationContext
        val repo = EndoCareRepository(appContext)
        if (card == null || card.id.isBlank()) {
            return
        }

        val mediaBase64 = card.drawingBase64?.takeIf { it.isNotBlank() }
            ?: card.photoBase64?.takeIf { it.isNotBlank() }

        val hasSavedPreview = withContext(Dispatchers.IO) {
            writeCompactPreviewBitmap(appContext, mediaBase64)
        }

        val dateLabel = LoveCornerImageUtils.formatCardTimestamp(card.effectiveTimestamp)
        repo.saveLatestWidgetCardSnapshot(
            LoveCornerWidgetSnapshot(
                cardId = card.id,
                senderLabel = card.senderLabel.ifBlank { "N ❤️" },
                noteText = card.noteText?.trim().orEmpty().take(220),
                dateLabel = dateLabel,
                hasVisualMedia = hasSavedPreview
            )
        )
    }

    suspend fun readLatestCardSnapshot(context: Context): LoveCornerWidgetSnapshot {
        val repo = EndoCareRepository(context.applicationContext)
        return repo.getLatestWidgetCardSnapshot()
    }

    fun loadPreviewBitmap(context: Context): Bitmap? {
        val file = getPreviewFile(context)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }

    fun clearPreview(context: Context) {
        runCatching {
            val file = getPreviewFile(context)
            if (file.exists()) file.delete()
        }
    }

    private fun writeCompactPreviewBitmap(context: Context, rawBase64: String?): Boolean {
        val previewFile = getPreviewFile(context)
        if (rawBase64.isNullOrBlank()) {
            if (previewFile.exists()) previewFile.delete()
            return false
        }
        return runCatching {
            val cleanBase64 = rawBase64
                .substringAfter("base64,", missingDelimiterValue = rawBase64)
                .trim()
            if (cleanBase64.isBlank()) {
                if (previewFile.exists()) previewFile.delete()
                return@runCatching false
            }
            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            if (bytes.isEmpty()) return@runCatching false
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching false
            val maxDim = maxOf(decoded.width, decoded.height).coerceAtLeast(1)
            val scaled = if (maxDim > MAX_PREVIEW_PX) {
                val scale = MAX_PREVIEW_PX.toFloat() / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it != decoded) decoded.recycle() }
            } else {
                decoded
            }
            FileOutputStream(previewFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
            }
            scaled.recycle()
            previewFile.exists() && previewFile.length() > 0L
        }.onFailure { err ->
            Log.w(TAG, "No se pudo guardar miniatura para widget: ${err.message}")
        }.getOrDefault(false)
    }
}
