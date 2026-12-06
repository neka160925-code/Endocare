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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import com.example.update.ApkDownloadState
import com.example.update.GitHubReleaseInfo
import com.example.update.GitHubUpdateManager
import java.util.Locale

@Composable
fun AppUpdateSettingsCard(
    effectiveVersion: String,
    githubRepo: String,
    isCheckingUpdates: Boolean,
    updateFeedback: String?,
    availableUpdate: GitHubReleaseInfo?,
    onCheckForUpdates: () -> Unit,
    onUpdateGithubRepo: (String) -> Unit,
    onOpenUpdateDialog: () -> Unit
) {
    var editingRepo by remember { mutableStateOf(false) }
    var repoDraft by remember(githubRepo) { mutableStateOf(githubRepo) }

    EndoCard {
        SectionTitleRow(
            title = "Actualizaciones de EndoCare",
            subtitle = "Versión instalada: $effectiveVersion · GitHub Releases",
            icon = Icons.Outlined.SystemUpdate,
            iconTint = LavenderPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Repositorio de origen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = githubRepo,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = { editingRepo = !editingRepo },
                        modifier = Modifier.testTag("edit_github_repo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar repositorio",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (editingRepo) "Cerrar" else "Configurar")
                    }
                }

                if (editingRepo) {
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text("usuario/repositorio en GitHub") },
                        placeholder = { Text("neka160925-code/endocare") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                onUpdateGithubRepo(repoDraft)
                                editingRepo = false
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("save_github_repo_button")
                        ) {
                            Text("Guardar repositorio")
                        }
                    }
                }
            }
        }

        if (!updateFeedback.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            val isNew = availableUpdate != null
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (isNew) {
                    LavenderPrimary.copy(alpha = 0.14f)
                } else {
                    SageTertiary.copy(alpha = 0.12f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isNew) LavenderPrimary.copy(alpha = 0.45f) else SageTertiary.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isNew) Icons.Outlined.NewReleases else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (isNew) LavenderPrimary else SageTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = updateFeedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCheckForUpdates,
                enabled = !isCheckingUpdates,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("check_updates_button")
            ) {
                if (isCheckingUpdates) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Buscando...")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar actualizaciones")
                }
            }

            if (availableUpdate != null) {
                Button(
                    onClick = onOpenUpdateDialog,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_update_dialog_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Ver ${availableUpdate.tagName}")
                }
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    release: GitHubReleaseInfo,
    currentVersion: String,
    downloadState: ApkDownloadState,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit,
    onRecheckPermissionAndInstall: () -> Unit,
    onResetError: () -> Unit
) {
    val context = LocalContext.current

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRecheckPermissionAndInstall()
    }

    LaunchedEffect(downloadState) {
        if (downloadState is ApkDownloadState.ReadyToInstall) {
            runCatching {
                val intent = GitHubUpdateManager.buildInstallApkIntent(downloadState.contentUri)
                context.startActivity(intent)
            }
        }
    }

    val isDownloading = downloadState is ApkDownloadState.Downloading

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = LavenderPrimary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Nueva versión ${release.tagName}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tu versión actual: $currentVersion",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = LavenderPrimary
                        )
                        Text(
                            text = release.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (release.apkSizeBytes > 0L) {
                            val sizeMb = release.apkSizeBytes / (1024f * 1024f)
                            Text(
                                text = String.format(Locale.US, "Archivo: %s (%.1f MB)", release.apkFileName, sizeMb),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                when (downloadState) {
                    is ApkDownloadState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (downloadState.indeterminate) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = LavenderPrimary
                                )
                                Text(
                                    text = "Descargando actualización...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { downloadState.progressPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = LavenderPrimary
                                )
                                Text(
                                    text = "Descargando actualización: ${downloadState.progressPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LavenderPrimary
                                )
                            }
                        }
                    }

                    is ApkDownloadState.NeedsInstallPermission -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = CoralSecondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "APK descargado. Para continuar, habilita \"Permitir desde esta fuente\" para EndoCare y vuelve para instalar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is ApkDownloadState.ReadyToInstall -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SageTertiary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Descarga completa. Abriendo el instalador de Android...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is ApkDownloadState.Error -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralSecondary
                        )
                    }

                    ApkDownloadState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                ApkDownloadState.Idle -> {
                    Button(
                        onClick = onStartDownload,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("update_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Actualizar Ahora")
                    }
                }

                is ApkDownloadState.Downloading -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Descargando...")
                    }
                }

                is ApkDownloadState.NeedsInstallPermission -> {
                    Button(
                        onClick = {
                            unknownSourcesLauncher.launch(
                                GitHubUpdateManager.buildUnknownSourcesSettingsIntent(context)
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("grant_install_permission_button")
                    ) {
                        Text("Permitir e instalar")
                    }
                }

                is ApkDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    GitHubUpdateManager.buildInstallApkIntent(downloadState.contentUri)
                                )
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("install_downloaded_apk_button")
                    ) {
                        Text("Instalar APK")
                    }
                }

                is ApkDownloadState.Error -> {
                    Button(
                        onClick = {
                            onResetError()
                            onStartDownload()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Reintentar")
                    }
                }
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("update_later_button")
                ) {
                    Text("Más tarde")
                }
            }
        }
    )
}
