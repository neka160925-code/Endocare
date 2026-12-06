package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object MedicalVaultStorage {

    private const val VAULT_DIR = "medical_vault"

    fun getVaultDir(context: Context): File =
        File(context.filesDir, VAULT_DIR).apply { mkdirs() }

    fun importDocumentFromUri(
        context: Context,
        sourceUri: Uri,
        documentId: String
    ): Pair<String, String> {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(sourceUri).orEmpty()
        val displayName = queryDisplayName(context, sourceUri)
        val ext = inferExtension(displayName, rawMime)
        val mimeType = when {
            rawMime.isNotBlank() -> rawMime
            ext == "pdf" -> "application/pdf"
            else -> "image/jpeg"
        }

        val targetFileName = "doc_${documentId}.${ext}"
        val targetFile = File(getVaultDir(context), targetFileName)

        val input = resolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
        input.use { inStream ->
            FileOutputStream(targetFile).use { outStream ->
                inStream.copyTo(outStream)
            }
        }
        return targetFileName to mimeType
    }

    fun getLocalFile(context: Context, localFileName: String): File =
        File(getVaultDir(context), localFileName)

    fun getShareableUri(context: Context, localFileName: String): Uri? {
        return runCatching {
            val file = getLocalFile(context, localFileName)
            if (!file.exists()) return null
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrNull()
    }

    fun deleteLocalFile(context: Context, localFileName: String) {
        if (localFileName.isBlank()) return
        runCatching {
            val file = getLocalFile(context, localFileName)
            if (file.exists()) file.delete()
        }
    }

    fun clearAllVaultFiles(context: Context) {
        runCatching {
            getVaultDir(context).listFiles()?.forEach { it.delete() }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
                }
        }.getOrNull().orEmpty()
    }

    private fun inferExtension(displayName: String, mimeType: String): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
        if (fromName in listOf("pdf", "jpg", "jpeg", "png", "webp", "heic")) {
            return fromName
        }
        return when {
            mimeType.contains("pdf", ignoreCase = true) -> "pdf"
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
    }
}
