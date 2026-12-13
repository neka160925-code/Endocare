package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.LruCache
import com.example.model.CanvasBackgroundTheme
import com.example.model.LoveCard
import com.example.model.NormalizedStroke
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CompressedPhotoResult(
    val base64: String,
    val byteCount: Int,
    val previewBitmap: Bitmap
)

object LoveCornerImageUtils {

    const val MAX_UPLOAD_EDGE_PX = 500
    const val MAX_UPLOAD_WIDTH_PX = MAX_UPLOAD_EDGE_PX
    const val JPEG_UPLOAD_QUALITY = 75
    const val MAX_SINGLE_MEDIA_BYTES = 148 * 1024 // < 150 KB binario
    const val MAX_SINGLE_MEDIA_BASE64_CHARS = 249_999 // < 250,000 caracteres
    const val MAX_PHOTO_UPLOAD_BASE64_CHARS = 198_000 // <= ~148 KB JPEG en Base64
    const val MAX_TOTAL_DOCUMENT_BYTES = 249_999 // < 250,000 caracteres combinados
    const val MAX_PHOTO_BYTES = MAX_SINGLE_MEDIA_BYTES
    const val MAX_DRAWING_BASE64_CHARS = MAX_PHOTO_UPLOAD_BASE64_CHARS

    private val cacheSizeKb: Int =
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(4096, 20480)

    private val bitmapLruCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    private fun cacheKey(base64: String): String {
        return "${base64.length}_${base64.hashCode()}_${base64.take(24)}_${base64.takeLast(24)}"
    }

    suspend fun renderStrokesToBase64Async(
        strokes: List<NormalizedStroke>,
        theme: CanvasBackgroundTheme
    ): String? = withContext(Dispatchers.IO) {
        renderStrokesToBase64(strokes = strokes, theme = theme)
    }

    fun renderStrokesToBase64(
        strokes: List<NormalizedStroke>,
        theme: CanvasBackgroundTheme,
        width: Int = MAX_UPLOAD_EDGE_PX,
        height: Int = 357
    ): String? {
        if (strokes.isEmpty()) return null
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val maxEdge = maxOf(safeW, safeH)
        val scale = if (maxEdge > MAX_UPLOAD_EDGE_PX) {
            MAX_UPLOAD_EDGE_PX.toFloat() / maxEdge.toFloat()
        } else {
            1f
        }
        val clampedW = (safeW * scale).toInt().coerceIn(1, MAX_UPLOAD_EDGE_PX)
        val clampedH = (safeH * scale).toInt().coerceIn(1, MAX_UPLOAD_EDGE_PX)

        val bitmap = Bitmap.createBitmap(clampedW, clampedH, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(theme.androidArgb)

            val paint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }

            strokes.forEach { stroke ->
                if (stroke.points.isEmpty()) return@forEach
                paint.color = if (stroke.isEraser) theme.androidArgb else stroke.colorArgb
                paint.strokeWidth = (stroke.widthRatio * clampedW).coerceAtLeast(3f)

                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    val fillPaint = Paint(paint).apply { style = Paint.Style.FILL }
                    canvas.drawCircle(p.x * clampedW, p.y * clampedH, paint.strokeWidth / 2f, fillPaint)
                } else {
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(first.x * clampedW, first.y * clampedH)
                    for (i in 1 until stroke.points.size) {
                        val prev = stroke.points[i - 1]
                        val curr = stroke.points[i]
                        val midX = ((prev.x + curr.x) / 2f) * clampedW
                        val midY = ((prev.y + curr.y) / 2f) * clampedH
                        path.quadTo(prev.x * clampedW, prev.y * clampedH, midX, midY)
                    }
                    val last = stroke.points.last()
                    path.lineTo(last.x * clampedW, last.y * clampedH)
                    canvas.drawPath(path, paint)
                }
            }

            compressBitmapToJpegBase64(
                source = bitmap,
                maxEdgePx = MAX_UPLOAD_EDGE_PX,
                initialQuality = JPEG_UPLOAD_QUALITY,
                maxBase64Chars = MAX_DRAWING_BASE64_CHARS
            ).first
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    suspend fun compressGalleryPhotoForUpload(
        context: Context,
        uri: Uri
    ): Result<CompressedPhotoResult> = withContext(Dispatchers.IO) {
        val rawBitmap = decodeScaledBitmapFromUri(context, uri, maxEdgePx = MAX_UPLOAD_EDGE_PX)
            ?: return@withContext Result.failure(IllegalStateException("No se pudo leer la foto seleccionada."))
        compressBitmapToPhotoResult(rawBitmap)
    }

    fun compressGalleryPhotoUnder350Kb(
        context: Context,
        uri: Uri
    ): Result<CompressedPhotoResult> = runCatching {
        val rawBitmap = decodeScaledBitmapFromUri(context, uri, maxEdgePx = MAX_UPLOAD_EDGE_PX)
            ?: error("No se pudo leer la foto seleccionada.")
        compressBitmapToPhotoResult(rawBitmap).getOrThrow()
    }

    private fun compressBitmapToPhotoResult(rawBitmap: Bitmap): Result<CompressedPhotoResult> = runCatching {
        var preview: Bitmap? = null
        try {
            val (base64, bytes) = compressBitmapToJpegBytesAndBase64(
                source = rawBitmap,
                maxEdgePx = MAX_UPLOAD_EDGE_PX,
                initialQuality = JPEG_UPLOAD_QUALITY,
                maxBase64Chars = MAX_PHOTO_UPLOAD_BASE64_CHARS
            )
            if (bytes.isEmpty() || base64.isBlank()) {
                error("No se pudo comprimir la imagen.")
            }
            if (bytes.size >= 150 * 1024 || base64.length >= 250_000) {
                error("La foto comprimida supera el límite permitido (< 150 KB / 250,000 caracteres).")
            }
            preview = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: rawBitmap
            CompressedPhotoResult(
                base64 = base64,
                byteCount = bytes.size,
                previewBitmap = preview
            )
        } finally {
            if (preview !== rawBitmap && !rawBitmap.isRecycled) {
                rawBitmap.recycle()
            }
        }
    }

    suspend fun ensureCombinedPayloadUnder300Kb(
        drawingBase64: String?,
        photoBase64: String?,
        noteText: String?
    ): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val noteBytes = noteText?.toByteArray(Charsets.UTF_8)?.size ?: 0
        val overheadBytes = 1024 + noteBytes
        val allowedMediaChars = (MAX_TOTAL_DOCUMENT_BYTES - overheadBytes).coerceAtLeast(80 * 1024)
        val currentTotal = (drawingBase64?.length ?: 0) + (photoBase64?.length ?: 0)
        if (currentTotal <= allowedMediaChars &&
            (drawingBase64?.length ?: 0) < 250_000 &&
            (photoBase64?.length ?: 0) < 250_000
        ) {
            return@withContext drawingBase64 to photoBase64
        }

        val hasBoth = !drawingBase64.isNullOrBlank() && !photoBase64.isNullOrBlank()
        val eachBudget = if (hasBoth) (allowedMediaChars / 2) else allowedMediaChars

        val shrunkDrawing = drawingBase64?.takeIf { it.isNotBlank() }?.let { b64 ->
            if (b64.length <= eachBudget && b64.length < 250_000) b64
            else recompressBase64Jpeg(b64, maxEdgePx = 420, maxBase64Chars = eachBudget)
        }
        val shrunkPhoto = photoBase64?.takeIf { it.isNotBlank() }?.let { b64 ->
            if (b64.length <= eachBudget && b64.length < 250_000) b64
            else recompressBase64Jpeg(b64, maxEdgePx = 420, maxBase64Chars = eachBudget)
        }
        shrunkDrawing to shrunkPhoto
    }

    private fun recompressBase64Jpeg(
        base64: String,
        maxEdgePx: Int,
        maxBase64Chars: Int
    ): String {
        val decoded = decodeBase64ToBitmap(base64) ?: return base64
        return try {
            compressBitmapToJpegBase64(
                source = decoded,
                maxEdgePx = maxEdgePx,
                initialQuality = 60,
                maxBase64Chars = maxBase64Chars
            ).first.ifBlank { base64 }
        } finally {
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

    private fun compressBitmapToJpegBase64(
        source: Bitmap,
        maxEdgePx: Int,
        initialQuality: Int,
        maxBase64Chars: Int
    ): Pair<String, Int> {
        val (base64, bytes) = compressBitmapToJpegBytesAndBase64(
            source = source,
            maxEdgePx = maxEdgePx,
            initialQuality = initialQuality,
            maxBase64Chars = maxBase64Chars
        )
        return base64 to bytes.size
    }

    private fun compressBitmapToJpegBytesAndBase64(
        source: Bitmap,
        maxEdgePx: Int,
        initialQuality: Int,
        maxBase64Chars: Int
    ): Pair<String, ByteArray> {
        var workingBitmap = resizeToMaxEdge(source, maxEdgePx)
        var finalBytes = ByteArray(0)
        var finalBase64 = ""

        val qualitySteps = listOf(initialQuality.coerceIn(25, JPEG_UPLOAD_QUALITY), 60, 48, 36, 28)
        for (scaleAttempt in 0 until 4) {
            for (q in qualitySteps) {
                val candidate = ByteArrayOutputStream().use { out ->
                    workingBitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
                    out.toByteArray()
                }
                val candidateBase64 = Base64.encodeToString(candidate, Base64.NO_WRAP)
                finalBytes = candidate
                finalBase64 = candidateBase64
                if (candidate.size <= MAX_SINGLE_MEDIA_BYTES &&
                    candidateBase64.length <= maxBase64Chars &&
                    candidateBase64.length < 250_000
                ) {
                    break
                }
            }
            if (finalBytes.size <= MAX_SINGLE_MEDIA_BYTES &&
                finalBase64.length <= maxBase64Chars &&
                finalBase64.length < 250_000
            ) {
                break
            }

            val nextW = (workingBitmap.width * 0.78f).toInt().coerceAtLeast(180)
            val nextH = (workingBitmap.height * 0.78f).toInt().coerceAtLeast(180)
            val scaled = Bitmap.createScaledBitmap(workingBitmap, nextW, nextH, true)
            if (workingBitmap !== source && !workingBitmap.isRecycled) {
                workingBitmap.recycle()
            }
            workingBitmap = scaled
        }

        if (workingBitmap !== source && !workingBitmap.isRecycled) {
            workingBitmap.recycle()
        }
        return finalBase64 to finalBytes
    }

    private fun resizeToMaxEdge(source: Bitmap, maxEdgePx: Int): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= maxEdgePx || source.width <= 0 || source.height <= 0) return source
        val ratio = maxEdgePx.toFloat() / longest.toFloat()
        val targetW = (source.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun decodeScaledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxEdgePx: Int
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > maxEdgePx) {
                        val ratio = maxEdgePx.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > maxEdgePx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }

    fun stripMimeHeader(rawBase64: String): String {
        return rawBase64.substringAfter("base64,", missingDelimiterValue = rawBase64).trim()
    }

    fun getCachedBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = cacheKey(base64)
        return bitmapLruCache.get(key)?.takeUnless { it.isRecycled }
    }

    fun cacheDecodedBitmap(base64: String, bitmap: Bitmap) {
        if (base64.isBlank() || bitmap.isRecycled) return
        bitmapLruCache.put(cacheKey(base64), bitmap)
    }

    suspend fun decodeBase64ToBitmapAsync(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val key = cacheKey(base64)
        bitmapLruCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }
        return withContext(Dispatchers.Default) {
            bitmapLruCache.get(key)?.takeUnless { it.isRecycled }?.let { return@withContext it }
            decodeBase64ToBitmap(base64)?.also { decoded ->
                bitmapLruCache.put(key, decoded)
            }
        }
    }

    fun clearBitmapCache() {
        bitmapLruCache.evictAll()
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val cleanBase64 = stripMimeHeader(base64)
            if (cleanBase64.isBlank()) return null
            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun formatCardTimestamp(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        return SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.forLanguageTag("es-MX")).format(date)
    }

    fun saveLoveCardAsImage(context: Context, card: LoveCard): Result<String> = runCatching {
        val bitmap = renderFullLoveCardBitmap(card)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Rincon_NK_$stamp.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/EndoCare"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("No se pudo crear el archivo en la galería.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("No se pudo escribir la imagen.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Tarjeta guardada en Imágenes/EndoCare ($fileName)"
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
                    "EndoCare"
                ).apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                "Tarjeta guardada en ${file.name}"
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderFullLoveCardBitmap(card: LoveCard): Bitmap {
        val width = 1080
        val sidePad = 64f
        val innerWidth = width - sidePad * 2

        val drawingBmp = decodeBase64ToBitmap(card.drawingBase64)
        val photoBmp = decodeBase64ToBitmap(card.photoBase64)
        val note = card.noteText?.trim().orEmpty()

        val notePaint = Paint().apply {
            color = Color.parseColor("#2B2233")
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            isAntiAlias = true
        }

        val noteLines = if (note.isNotEmpty()) wrapText(note, notePaint, innerWidth - 48f) else emptyList()

        val drawingH = drawingBmp?.let { (innerWidth * (it.height.toFloat() / it.width.coerceAtLeast(1))).coerceIn(220f, 760f) } ?: 0f
        val photoH = photoBmp?.let { (innerWidth * (it.height.toFloat() / it.width.coerceAtLeast(1))).coerceIn(220f, 820f) } ?: 0f
        val noteBlockH = if (noteLines.isNotEmpty()) 56f + noteLines.size * 50f else 0f

        val totalHeight = (220f +
            (if (drawingH > 0f) drawingH + 36f else 0f) +
            (if (photoH > 0f) photoH + 36f else 0f) +
            (if (noteBlockH > 0f) noteBlockH + 36f else 0f) +
            120f).toInt().coerceAtLeast(640)

        val outBitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)

        // Warm romantic paper background
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                totalHeight.toFloat(),
                intArrayOf(
                    Color.parseColor("#FAF3F8"),
                    Color.parseColor("#F5EEFC"),
                    Color.parseColor("#FDF2F0")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), totalHeight.toFloat(), bgPaint)

        // Outer soft frame
        val borderPaint = Paint().apply {
            color = Color.parseColor("#C7A4FF")
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(28f, 28f, width - 28f, totalHeight - 28f),
            36f,
            36f,
            borderPaint
        )

        var y = 104f
        val titlePaint = Paint().apply {
            color = Color.parseColor("#4B2D7F")
            textSize = 46f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val metaPaint = Paint().apply {
            color = Color.parseColor("#7E6B8F")
            textSize = 26f
            isAntiAlias = true
        }

        canvas.drawText("Rincón N & K · ${card.senderLabel}", sidePad, y, titlePaint)
        y += 42f
        canvas.drawText(formatCardTimestamp(card.createdAt), sidePad, y, metaPaint)
        y += 46f

        if (drawingBmp != null) {
            val dest = RectF(sidePad, y, sidePad + innerWidth, y + drawingH)
            canvas.drawBitmap(drawingBmp, null, dest, null)
            canvas.drawRoundRect(dest, 24f, 24f, borderPaint)
            drawingBmp.recycle()
            y += drawingH + 36f
        }

        if (photoBmp != null) {
            val dest = RectF(sidePad, y, sidePad + innerWidth, y + photoH)
            canvas.drawBitmap(photoBmp, null, dest, null)
            canvas.drawRoundRect(dest, 24f, 24f, borderPaint)
            photoBmp.recycle()
            y += photoH + 36f
        }

        if (noteLines.isNotEmpty()) {
            val noteBgPaint = Paint().apply {
                color = Color.parseColor("#FFFFFF")
                alpha = 215
            }
            val noteBox = RectF(sidePad, y, sidePad + innerWidth, y + noteBlockH)
            canvas.drawRoundRect(noteBox, 24f, 24f, noteBgPaint)
            var ny = y + 54f
            noteLines.forEach { line ->
                canvas.drawText(line, sidePad + 28f, ny, notePaint)
                ny += 50f
            }
            y += noteBlockH + 36f
        }

        val footerPaint = Paint().apply {
            color = Color.parseColor("#9B6B9E")
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            isAntiAlias = true
        }
        canvas.drawText("05 · 07 · 25 · Guardado desde EndoCare 💜", sidePad, totalHeight - 64f, footerPaint)

        return outBitmap
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split("\n").forEach { paragraph ->
            val words = paragraph.split(" ")
            var line = ""
            words.forEach { word ->
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                    result.add(line)
                    line = word
                } else {
                    line = candidate
                }
            }
            if (line.isNotEmpty() || paragraph.isEmpty()) {
                result.add(line)
            }
        }
        return result
    }
}
