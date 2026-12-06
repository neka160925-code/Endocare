package com.example.export

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.example.data.BackupPayload
import com.example.data.LocalJsonSerializer
import com.example.model.EndoDate

sealed interface BackupSaveResult {
    data class SavedToDownloads(val fileName: String, val folderLabel: String) : BackupSaveResult
    data class RequiresSafPicker(val suggestedFileName: String) : BackupSaveResult
    data class Failed(val message: String) : BackupSaveResult
}

object BackupExporter {

    fun suggestedBackupFileName(date: EndoDate = EndoDate.today()): String =
        "EndoCare_Respaldo_${date.isoString}.json"

    fun saveBackupJsonToDownloads(
        context: Context,
        backupJson: String,
        date: EndoDate = EndoDate.today()
    ): BackupSaveResult {
        val fileName = suggestedBackupFileName(date)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return BackupSaveResult.RequiresSafPicker(fileName)
        }
        return saveViaMediaStoreDownloads(context, backupJson, fileName)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveViaMediaStoreDownloads(
        context: Context,
        backupJson: String,
        fileName: String
    ): BackupSaveResult {
        val resolver = context.contentResolver
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/EndoCare"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return BackupSaveResult.Failed("No se pudo crear el respaldo en Descargas.")

        return try {
            val stream = resolver.openOutputStream(itemUri)
                ?: throw IllegalStateException("No se pudo abrir el flujo de escritura.")
            stream.use { out ->
                out.write(backupJson.toByteArray(Charsets.UTF_8))
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, doneValues, null, null)
            BackupSaveResult.SavedToDownloads(
                fileName = fileName,
                folderLabel = "Descargas/EndoCare"
            )
        } catch (e: Exception) {
            runCatching { resolver.delete(itemUri, null, null) }
            BackupSaveResult.Failed(e.localizedMessage ?: "No se pudo guardar la copia de seguridad.")
        }
    }

    fun writeBackupJsonToUri(
        context: Context,
        uri: Uri,
        backupJson: String
    ): BackupSaveResult {
        return try {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: return BackupSaveResult.Failed("No se pudo abrir el archivo seleccionado.")
            stream.use { out ->
                out.write(backupJson.toByteArray(Charsets.UTF_8))
            }
            BackupSaveResult.SavedToDownloads(
                fileName = suggestedBackupFileName(),
                folderLabel = "Descargas"
            )
        } catch (e: Exception) {
            BackupSaveResult.Failed(e.localizedMessage ?: "Error al escribir la copia de seguridad.")
        }
    }

    fun readBackupFromUri(context: Context, uri: Uri): Result<BackupPayload> {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return Result.failure(IllegalStateException("No se pudo leer el archivo seleccionado."))

            val payload = LocalJsonSerializer.decodeFullBackup(raw)
                ?: return Result.failure(
                    IllegalArgumentException("El archivo no corresponde a una copia de seguridad válida de EndoCare.")
                )
            Result.success(payload)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Error al leer la copia de seguridad.")
            )
        }
    }
}
