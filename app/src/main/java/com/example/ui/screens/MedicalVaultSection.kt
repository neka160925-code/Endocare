package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.MedicalVaultStorage
import com.example.model.EndoDate
import com.example.model.MedicalDocumentCategory
import com.example.model.MedicalDocumentEntry
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicalVaultSection(
    documents: List<MedicalDocumentEntry>,
    hasPinLock: Boolean,
    today: EndoDate,
    onVerifyPin: (String) -> Boolean,
    onAddDocument: (String, MedicalDocumentCategory, String, Uri, String) -> Unit,
    onDeleteDocument: (MedicalDocumentEntry) -> Unit
) {
    val context = LocalContext.current
    var isVaultUnlocked by remember(hasPinLock) { mutableStateOf(!hasPinLock) }
    var pinAttempt by remember { mutableStateOf("") }
    var pinMismatch by remember { mutableStateOf(false) }

    var selectedCategoryFilter by remember { mutableStateOf<MedicalDocumentCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingPickedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingSuggestedName by remember { mutableStateOf("") }
    var previewImageDoc by remember { mutableStateOf<MedicalDocumentEntry?>(null) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingPickedUri = uri
            pendingSuggestedName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { c ->
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
                    }
            }.getOrNull().orEmpty().substringBeforeLast('.')
            showAddDialog = true
        }
    }

    val filteredDocs = remember(documents, selectedCategoryFilter) {
        val sorted = documents.sortedByDescending { it.dateIso }
        if (selectedCategoryFilter == null) sorted
        else sorted.filter { it.category == selectedCategoryFilter }
    }

    EndoCard {
        SectionTitleRow(
            title = "Bóveda de Estudios y Recetas",
            subtitle = "Ultrasonidos, análisis de laboratorio y recetas organizadas por fecha",
            icon = Icons.Outlined.FolderShared,
            iconTint = LavenderPrimary,
            trailing = {
                if (hasPinLock && isVaultUnlocked) {
                    IconButton(
                        onClick = {
                            isVaultUnlocked = false
                            pinAttempt = ""
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Bloquear bóveda"
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        if (hasPinLock && !isVaultUnlocked) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("medical_vault_locked_card"),
                shape = MaterialTheme.shapes.medium,
                color = LavenderPrimary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, LavenderPrimary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = LavenderPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Bóveda protegida por el PIN de EndoCare",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Ingresa tu PIN para consultar, adjuntar o eliminar estudios médicos (${documents.size} guardados).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinAttempt,
                        onValueChange = {
                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                pinAttempt = it
                                pinMismatch = false
                            }
                        },
                        label = { Text("PIN de acceso") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_pin_input")
                    )
                    if (pinMismatch) {
                        Text(
                            text = "PIN incorrecto. Verifica tu código.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralSecondary
                        )
                    }
                    Button(
                        onClick = {
                            if (onVerifyPin(pinAttempt)) {
                                isVaultUnlocked = true
                                pinAttempt = ""
                                pinMismatch = false
                            } else {
                                pinMismatch = true
                            }
                        },
                        enabled = pinAttempt.length >= 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("unlock_vault_button")
                    ) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Desbloquear Bóveda")
                    }
                }
            }
        } else {
            if (!hasPinLock) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "Tip de privacidad: activa el PIN en Privacidad abajo para exigir código cada vez que abras tu bóveda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Button(
                onClick = {
                    openDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("attach_medical_document_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Adjuntar foto o PDF médico")
            }

            Spacer(Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryFilter == null,
                    onClick = { selectedCategoryFilter = null },
                    label = { Text("Todos (${documents.size})") }
                )
                MedicalDocumentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryFilter == cat,
                        onClick = {
                            selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                        },
                        label = { Text(cat.label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filteredDocs.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Aún no has adjuntado estudios en esta categoría. Todo se guarda localmente en tu dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredDocs.forEach { doc ->
                        MedicalDocumentRow(
                            doc = doc,
                            onOpen = {
                                if (doc.mimeType.startsWith("image/", ignoreCase = true)) {
                                    previewImageDoc = doc
                                } else {
                                    val shareUri = MedicalVaultStorage.getShareableUri(context, doc.localFileName)
                                    if (shareUri != null) {
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(shareUri, doc.mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(
                                                Intent.createChooser(viewIntent, "Abrir documento médico")
                                            )
                                        }
                                    }
                                }
                            },
                            onDelete = { onDeleteDocument(doc) }
                        )
                    }
                }
            }
        }
    }

    val uriToSave = pendingPickedUri
    if (showAddDialog && uriToSave != null) {
        AddMedicalDocumentDialog(
            initialTitle = pendingSuggestedName,
            defaultDate = today,
            onDismiss = {
                showAddDialog = false
                pendingPickedUri = null
            },
            onSave = { title, category, dateIso, notes ->
                onAddDocument(title, category, dateIso, uriToSave, notes)
                showAddDialog = false
                pendingPickedUri = null
            }
        )
    }

    previewImageDoc?.let { doc ->
        MedicalImagePreviewDialog(
            doc = doc,
            onOpenExternal = {
                val shareUri = MedicalVaultStorage.getShareableUri(context, doc.localFileName)
                if (shareUri != null) {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(shareUri, doc.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(viewIntent, "Abrir imagen"))
                    }
                }
            },
            onDismiss = { previewImageDoc = null }
        )
    }
}

@Composable
private fun MedicalDocumentRow(
    doc: MedicalDocumentEntry,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val isPdf = doc.mimeType.contains("pdf", ignoreCase = true)
    val parsedDate = remember(doc.dateIso) { EndoDate.parse(doc.dateIso) }
    val dateLabel = parsedDate?.formattedShortSpanish()?.let { "$it ${parsedDate.year}" } ?: doc.dateIso

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_doc_${doc.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    isPdf -> Icons.Outlined.PictureAsPdf
                    doc.mimeType.startsWith("image/", ignoreCase = true) -> Icons.Outlined.Image
                    else -> Icons.Outlined.Description
                },
                contentDescription = null,
                tint = if (isPdf) CoralSecondary else SageTertiary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${doc.category.label} · $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = LavenderPrimary
                )
                if (doc.notes.isNotBlank()) {
                    Text(
                        text = doc.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onOpen,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = "Ver documento",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Eliminar documento",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMedicalDocumentDialog(
    initialTitle: String,
    defaultDate: EndoDate,
    onDismiss: () -> Unit,
    onSave: (String, MedicalDocumentCategory, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var category by remember { mutableStateOf(MedicalDocumentCategory.ULTRASOUND) }
    var dateText by remember { mutableStateOf(defaultDate.isoString) }
    var notes by remember { mutableStateOf("") }

    val dateValid = EndoDate.parse(dateText.trim()) != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar en Bóveda Médica") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ej. Eco pélvica Dra. Ruiz)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoría", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MedicalDocumentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Fecha del estudio (AAAA-MM-DD)") },
                    singleLine = true,
                    isError = !dateValid,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas u observaciones (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        category,
                        dateText.trim(),
                        notes
                    )
                },
                enabled = dateValid
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun MedicalImagePreviewDialog(
    doc: MedicalDocumentEntry,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(doc.localFileName) {
        runCatching {
            val file = MedicalVaultStorage.getLocalFile(context, doc.localFileName)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
        }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(doc.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = doc.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text(
                        text = "No se pudo previsualizar la imagen dentro de la app. Puedes abrirla con tu visor del sistema.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (doc.notes.isNotBlank()) {
                    Text(
                        text = doc.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onOpenExternal) {
                Text("Abrir visor externo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
