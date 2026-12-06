package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BackupPayload
import com.example.export.BackupExporter
import com.example.export.BackupSaveResult
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupRestoreSection(
    onExportBackupJson: suspend () -> String,
    onRestoreBackup: (BackupPayload) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingRestorePayload by remember { mutableStateOf<BackupPayload?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    val safCreateBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        pendingBackupJson = null
        if (uri != null && json != null) {
            scope.launch {
                isWorking = true
                val result = withContext(Dispatchers.IO) {
                    BackupExporter.writeBackupJsonToUri(context, uri, json)
                }
                isWorking = false
                when (result) {
                    is BackupSaveResult.SavedToDownloads -> {
                        errorMessage = null
                        feedbackMessage = "Copia de seguridad guardada en Descargas (${result.fileName})."
                    }
                    is BackupSaveResult.Failed -> {
                        feedbackMessage = null
                        errorMessage = result.message
                    }
                    is BackupSaveResult.RequiresSafPicker -> Unit
                }
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorking = true
                val result = withContext(Dispatchers.IO) {
                    BackupExporter.readBackupFromUri(context, uri)
                }
                isWorking = false
                result.onSuccess { payload ->
                    errorMessage = null
                    pendingRestorePayload = payload
                }.onFailure { err ->
                    feedbackMessage = null
                    errorMessage = err.message ?: "No se pudo leer el archivo JSON."
                }
            }
        }
    }

    EndoCard {
        SectionTitleRow(
            title = "Copia de Seguridad y Restauración",
            subtitle = "Exporta tu historial en JSON a Descargas o restáuralo al cambiar de teléfono",
            icon = Icons.Outlined.Backup,
            iconTint = SageTertiary
        )

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = {
                scope.launch {
                    isWorking = true
                    val json = onExportBackupJson()
                    val result = withContext(Dispatchers.IO) {
                        BackupExporter.saveBackupJsonToDownloads(context, json)
                    }
                    isWorking = false
                    when (result) {
                        is BackupSaveResult.SavedToDownloads -> {
                            errorMessage = null
                            feedbackMessage =
                                "Copia de seguridad guardada en Descargas (${result.folderLabel}/${result.fileName})."
                        }
                        is BackupSaveResult.RequiresSafPicker -> {
                            pendingBackupJson = json
                            safCreateBackupLauncher.launch(result.suggestedFileName)
                        }
                        is BackupSaveResult.Failed -> {
                            feedbackMessage = null
                            errorMessage = result.message
                        }
                    }
                }
            },
            enabled = !isWorking,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("export_backup_button")
        ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Exportar Copia de Seguridad")
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            enabled = !isWorking,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("restore_backup_button")
        ) {
            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Restaurar Copia de Seguridad")
        }

        feedbackMessage?.let { msg ->
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_confirmation_banner"),
                shape = MaterialTheme.shapes.medium,
                color = SageTertiary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = SageTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        errorMessage?.let { err ->
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = CoralSecondary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.4f))
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = { pendingRestorePayload = null },
            title = { Text("¿Restaurar copia de seguridad?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Se encontraron en este archivo:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• ${payload.dailyLogs.size} días de historial clínico y síntomas",
                        style = MaterialTheme.typography.bodySmall,
                        color = LavenderPrimary
                    )
                    Text(
                        text = "• ${payload.reminders.size} recordatorios · ${payload.appointments.size} citas médicas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (payload.exportedAt.isNotBlank()) {
                        Text(
                            text = "• Exportado el: ${payload.exportedAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Al confirmar, se restaurará este historial en tu dispositivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackup(payload)
                        feedbackMessage = "Copia de seguridad restaurada correctamente."
                        errorMessage = null
                        pendingRestorePayload = null
                    },
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("Restaurar ahora")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestorePayload = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
