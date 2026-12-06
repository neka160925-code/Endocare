package com.example.export

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.example.domain.SoothingRecipeIdea
import java.io.OutputStream
import java.text.Normalizer

sealed interface RecipeSaveResult {
    data class SavedToDownloads(val fileName: String, val folderLabel: String) : RecipeSaveResult
    data class RequiresSafPicker(val suggestedFileName: String) : RecipeSaveResult
    data class Failed(val message: String) : RecipeSaveResult
}

object RecipeExporter {

    fun suggestedPdfFileName(recipe: SoothingRecipeIdea): String {
        val normalized = Normalizer.normalize(recipe.id.ifBlank { recipe.title }, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "receta" }
        return "EndoCare_${normalized}.pdf"
    }

    fun formatForWhatsAppShare(recipe: SoothingRecipeIdea): String {
        val sb = StringBuilder()
        sb.appendLine("🌿 *${recipe.title}*")
        sb.appendLine("${recipe.category.label} · ⏱️ ${recipe.prepMinutes} min")
        if (recipe.keyBenefits.isNotEmpty()) {
            sb.appendLine("✨ Beneficios: ${recipe.keyBenefits.joinToString(" · ")}")
        }
        sb.appendLine()
        sb.appendLine("*Lista de ingredientes:*")
        recipe.ingredients.forEach { ingredient ->
            sb.appendLine("• $ingredient")
        }
        sb.appendLine()
        sb.appendLine("*Preparación paso a paso:*")
        recipe.steps.forEachIndexed { index, step ->
            sb.appendLine("${index + 1}. $step")
        }
        sb.appendLine()
        sb.appendLine("Compartido desde EndoCare 💜")
        return sb.toString().trim()
    }

    fun shareRecipeViaWhatsApp(context: Context, recipe: SoothingRecipeIdea) {
        val text = formatForWhatsAppShare(recipe)
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_SUBJECT, recipe.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, recipe.title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(
                Intent.createChooser(fallback, "Compartir lista de ingredientes")
            )
        }
    }

    fun saveRecipePdfToDownloads(context: Context, recipe: SoothingRecipeIdea): RecipeSaveResult {
        val fileName = suggestedPdfFileName(recipe)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return RecipeSaveResult.RequiresSafPicker(fileName)
        }
        return saveViaMediaStoreDownloads(context, recipe, fileName)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveViaMediaStoreDownloads(
        context: Context,
        recipe: SoothingRecipeIdea,
        fileName: String
    ): RecipeSaveResult {
        val resolver = context.contentResolver
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/EndoCare"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return RecipeSaveResult.Failed("No se pudo crear el archivo en Descargas.")

        return try {
            val stream = resolver.openOutputStream(itemUri)
                ?: throw IllegalStateException("No se pudo abrir el flujo de escritura.")
            stream.use { out ->
                writeRecipePdfToStream(recipe, out)
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, doneValues, null, null)
            RecipeSaveResult.SavedToDownloads(
                fileName = fileName,
                folderLabel = "Descargas/EndoCare"
            )
        } catch (e: Exception) {
            runCatching { resolver.delete(itemUri, null, null) }
            RecipeSaveResult.Failed(e.localizedMessage ?: "No se pudo guardar el PDF de la receta.")
        }
    }

    fun writeRecipePdfToUri(
        context: Context,
        uri: Uri,
        recipe: SoothingRecipeIdea
    ): RecipeSaveResult {
        return try {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: return RecipeSaveResult.Failed("No se pudo abrir la ubicación seleccionada.")
            stream.use { out ->
                writeRecipePdfToStream(recipe, out)
            }
            RecipeSaveResult.SavedToDownloads(
                fileName = suggestedPdfFileName(recipe),
                folderLabel = "Descargas"
            )
        } catch (e: Exception) {
            RecipeSaveResult.Failed(e.localizedMessage ?: "Error al guardar la receta en PDF.")
        }
    }

    fun writeRecipePdfToStream(recipe: SoothingRecipeIdea, outputStream: OutputStream) {
        val pdf = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 42f
            val contentWidth = pageWidth - margin * 2

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = 48f

            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#1E182A")
                style = Paint.Style.FILL
            }
            val accentPaint = Paint().apply {
                color = Color.parseColor("#80CBC4")
                style = Paint.Style.FILL
            }
            val brandPaint = Paint().apply {
                color = Color.parseColor("#D8C9FF")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 17.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.parseColor("#B2DFDB")
                textSize = 10.5f
                isAntiAlias = true
            }
            val sectionTitlePaint = Paint().apply {
                color = Color.parseColor("#4A2B8C")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#241E2E")
                textSize = 11f
                isAntiAlias = true
            }
            val benefitPaint = Paint().apply {
                color = Color.parseColor("#00695C")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val cardPaint = Paint().apply {
                color = Color.parseColor("#F4EFFA")
                style = Paint.Style.FILL
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#DDD2EC")
                strokeWidth = 1f
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 48f) {
                    drawRecipeFooter(canvas, pageWidth, pageHeight, pageNumber)
                    pdf.finishPage(page)
                    pageNumber += 1
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            fun wrapTextLines(text: String, paint: Paint, maxW: Float): List<String> {
                val words = text.split(" ")
                val lines = mutableListOf<String>()
                var current = ""
                for (word in words) {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) > maxW && current.isNotEmpty()) {
                        lines.add(current)
                        current = word
                    } else {
                        current = candidate
                    }
                }
                if (current.isNotEmpty()) lines.add(current)
                return lines
            }

            fun drawWrapped(text: String, paint: Paint = bodyPaint, indent: Float = 0f, extraBottom: Float = 4f) {
                val lines = wrapTextLines(text, paint, contentWidth - indent)
                lines.forEach { line ->
                    ensureSpace(18f)
                    canvas.drawText(line, margin + indent, y, paint)
                    y += 16f
                }
                y += extraBottom
            }

            fun drawSectionHeader(title: String) {
                ensureSpace(34f)
                canvas.drawText(title, margin, y, sectionTitlePaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 16f
            }

            // Encabezado con soporte para títulos largos
            val titleLines = wrapTextLines(recipe.title, titlePaint, contentWidth - 36f)
            val bannerHeight = 64f + titleLines.size * 22f
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + bannerHeight, 12f, 12f, headerBgPaint)
            canvas.drawRoundRect(margin, y, margin + 6f, y + bannerHeight, 4f, 4f, accentPaint)

            canvas.drawText("EndoCare · Recetario Antiinflamatorio", margin + 20f, y + 24f, brandPaint)
            var titleY = y + 48f
            titleLines.forEach { line ->
                canvas.drawText(line, margin + 20f, titleY, titlePaint)
                titleY += 22f
            }
            canvas.drawText(
                "${recipe.category.label}  ·  Tiempo de preparación: ${recipe.prepMinutes} min",
                margin + 20f,
                titleY + 4f,
                subHeaderPaint
            )
            y += bannerHeight + 20f

            // Tarjeta de beneficios clave
            val benefitsLine = recipe.keyBenefits.joinToString("  •  ")
            val benefitNoteLines = wrapTextLines(recipe.benefit, bodyPaint, contentWidth - 24f)
            val benefitBoxHeight = 36f + benefitNoteLines.size * 16f
            ensureSpace(benefitBoxHeight + 14f)
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + benefitBoxHeight, 10f, 10f, cardPaint)
            canvas.drawText(benefitsLine, margin + 12f, y + 20f, benefitPaint)
            var noteY = y + 38f
            benefitNoteLines.forEach { line ->
                canvas.drawText(line, margin + 12f, noteY, bodyPaint)
                noteY += 16f
            }
            y += benefitBoxHeight + 20f

            // Ingredientes
            drawSectionHeader("Ingredientes")
            recipe.ingredients.forEach { ingredient ->
                drawWrapped("• $ingredient", bodyPaint, indent = 6f, extraBottom = 3f)
            }
            y += 12f

            // Preparación paso a paso
            drawSectionHeader("Preparación Paso a Paso")
            recipe.steps.forEachIndexed { idx, step ->
                drawWrapped("${idx + 1}. $step", bodyPaint, indent = 4f, extraBottom = 6f)
            }

            drawRecipeFooter(canvas, pageWidth, pageHeight, pageNumber)
            pdf.finishPage(page)
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    private fun drawRecipeFooter(canvas: Canvas, pageWidth: Int, pageHeight: Int, pageNumber: Int) {
        val footerPaint = Paint().apply {
            color = Color.parseColor("#756B85")
            textSize = 8.5f
            isAntiAlias = true
        }
        canvas.drawText(
            "EndoCare · Guía nutricional antiinflamatoria · Pág. $pageNumber",
            42f,
            pageHeight - 24f,
            footerPaint
        )
        val rightText = "Bienestar femenino y endometriosis"
        val w = footerPaint.measureText(rightText)
        canvas.drawText(rightText, pageWidth - 42f - w, pageHeight - 24f, footerPaint)
    }
}
