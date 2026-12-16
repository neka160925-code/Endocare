package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.EndoDate
import com.example.model.MedicationEfficacy
import com.example.model.MedicationEntry
import com.example.model.MedicationReminder
import com.example.model.ReliefLevel
import com.example.model.ReminderCategory
import com.example.ui.EndoCareUiState
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReliefScreen(
    uiState: EndoCareUiState,
    onSelectDate: (EndoDate) -> Unit,
    onAddMedication: (String, String, String, ReliefLevel, Boolean) -> Unit,
    onRemoveMedication: (String) -> Unit,
    onAddReminder: (String, Int, Int, Int, ReminderCategory) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenHardDayMode: () -> Unit
) {
    val context = LocalContext.current
    val log = uiState.selectedLog

    var showAddMedDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var presetNonPharm by remember { mutableStateOf(false) }

    var showAddReminderDialog by remember { mutableStateOf(false) }
    var reminderPresetCategory by remember { mutableStateOf(ReminderCategory.CUSTOM_DOSE) }
    var reminderPresetInterval by remember { mutableStateOf(0) }
    var notificationDeniedHint by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationDeniedHint = false
            showAddReminderDialog = true
        } else {
            notificationDeniedHint = true
        }
    }

    fun requestNotificationAndOpenReminderDialog(
        category: ReminderCategory = ReminderCategory.CUSTOM_DOSE,
        defaultIntervalHours: Int = 0
    ) {
        reminderPresetCategory = category
        reminderPresetInterval = defaultIntervalHours
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                showAddReminderDialog = true
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            showAddReminderDialog = true
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("relief_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DateStepperHeader(
                selectedDate = uiState.selectedDate,
                today = uiState.today,
                onPreviousDay = { onSelectDate(uiState.selectedDate.minusDays(1)) },
                onNextDay = { onSelectDate(uiState.selectedDate.plusDays(1)) }
            )
        }

        // Acceso rápido a Modo Día Difícil
        item {
            Button(
                onClick = onOpenHardDayMode,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = com.example.ui.theme.CoralSecondary,
                    contentColor = androidx.compose.ui.graphics.Color(0xFF2B0B0B)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("relief_hard_day_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SelfImprovement,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Modo Día Difícil · Calor, Respiración y Apoyo")
            }
        }

        // Quick Add Section
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Medicación y Medidas de Alivio",
                    subtitle = "Registra qué tomaste o hiciste y cuánto alivió el dolor",
                    icon = Icons.Outlined.MedicalServices,
                    iconTint = SageTertiary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        presetName = ""
                        presetNonPharm = false
                        showAddMedDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_medication_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar medicación o alivio")
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Acceso rápido",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                val quickOptions = listOf(
                    "Ibuprofeno" to false,
                    "Naproxeno" to false,
                    "Paracetamol" to false,
                    "Buscapina" to false,
                    "Bolsa térmica" to true,
                    "TENS" to true,
                    "Infusión caliente" to true,
                    "Descanso / Yoga suave" to true
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickOptions.forEach { (label, isPhysical) ->
                        AssistChip(
                            onClick = {
                                presetName = label
                                presetNonPharm = isPhysical
                                showAddMedDialog = true
                            },
                            label = { Text(label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isPhysical) {
                                        Icons.Outlined.SelfImprovement
                                    } else {
                                        Icons.Outlined.MedicalServices
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Today's medication entries
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Registros del día (${log.medications.size})",
                    subtitle = "Historial de tomas y respuesta al alivio",
                    icon = Icons.Outlined.SelfImprovement,
                    iconTint = LavenderPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (log.medications.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MedicalServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aún no hay medicación ni medidas registradas para este día.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        log.medications.forEach { med ->
                            MedicationEntryRow(
                                entry = med,
                                onDelete = { onRemoveMedication(med.id) }
                            )
                        }
                    }
                }
            }
        }

        // Configurable Gentle Local Reminders Section (WorkManager / AlarmManager)
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Recordatorios Amables Configurables",
                    subtitle = "Hidratación, descanso/calor local o tus tomas programadas localmente",
                    icon = Icons.Outlined.NotificationsActive,
                    iconTint = LavenderPrimary,
                    trailing = {
                        OutlinedButton(
                            onClick = {
                                requestNotificationAndOpenReminderDialog(
                                    category = ReminderCategory.CUSTOM_DOSE,
                                    defaultIntervalHours = 0
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_reminder_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nuevo")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            requestNotificationAndOpenReminderDialog(
                                category = ReminderCategory.HYDRATION,
                                defaultIntervalHours = 3
                            )
                        },
                        label = { Text("💧 Hidratación") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gentle_preset_hydration")
                    )
                    AssistChip(
                        onClick = {
                            requestNotificationAndOpenReminderDialog(
                                category = ReminderCategory.REST_HEAT,
                                defaultIntervalHours = 4
                            )
                        },
                        label = { Text("🌿 Descanso / calor local") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gentle_preset_rest")
                    )
                    AssistChip(
                        onClick = {
                            requestNotificationAndOpenReminderDialog(
                                category = ReminderCategory.CUSTOM_DOSE,
                                defaultIntervalHours = 0
                            )
                        },
                        label = { Text("💊 Toma configurada") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gentle_preset_dose")
                    )
                }

                if (notificationDeniedHint) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = "Para mostrarte recordatorios amables, activa el permiso de notificaciones en los ajustes de la app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.reminders.isEmpty()) {
                    Text(
                        text = "Configura avisos suaves locales (sin nube) para hidratarte, aplicar calor local o recordar tu medicación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.reminders.forEach { reminder ->
                            ReminderRow(
                                reminder = reminder,
                                onToggle = { onToggleReminder(reminder.id) },
                                onDelete = { onDeleteReminder(reminder.id) }
                            )
                        }
                    }
                }
            }
        }

        // Movimiento Suave: 6 posturas de relajación lumbar y pélvica con temporizador de 45s
        item {
            GentleMovementSection()
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddMedDialog) {
        AddMedicationDialog(
            initialName = presetName,
            initialNonPharm = presetNonPharm,
            onDismiss = { showAddMedDialog = false },
            onSave = { name, dose, timeText, relief, isNonPharm ->
                onAddMedication(name, dose, timeText, relief, isNonPharm)
                showAddMedDialog = false
            }
        )
    }

    if (showAddReminderDialog) {
        AddReminderDialog(
            initialCategory = reminderPresetCategory,
            initialIntervalHours = reminderPresetInterval,
            onDismiss = { showAddReminderDialog = false },
            onSave = { title, hour, minute, intervalHours, category ->
                onAddReminder(title, hour, minute, intervalHours, category)
                showAddReminderDialog = false
            }
        )
    }
}

@Composable
private fun MedicationEntryRow(
    entry: MedicationEntry,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (entry.timeText.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.timeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (entry.doseOrNote.isNotBlank()) {
                    Text(
                        text = entry.doseOrNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val efficacy = entry.relief.efficacy
                val efficacyTint = when (efficacy) {
                    MedicationEfficacy.MUCHO_ALIVIO -> SageTertiary
                    MedicationEfficacy.ALIVIO_PARCIAL -> LavenderPrimary
                    MedicationEfficacy.SIN_CAMBIO -> CoralSecondary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = efficacyTint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, efficacyTint.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = efficacy.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = efficacyTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { idx ->
                            Icon(
                                imageVector = if (idx < entry.relief.score) {
                                    Icons.Rounded.Star
                                } else {
                                    Icons.Rounded.StarBorder
                                },
                                contentDescription = null,
                                tint = if (idx < entry.relief.score) {
                                    efficacyTint
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Eliminar registro",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: MedicationReminder,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = null,
                    tint = if (reminder.enabled) LavenderPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (reminder.intervalHours > 0) {
                            "Cada ${reminder.intervalHours}h"
                        } else {
                            String.format(Locale.US, "%02d:%02d", reminder.hour, reminder.minute)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${reminder.category.label} · ${reminder.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = reminder.enabled,
                    onCheckedChange = { onToggle() }
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar recordatorio",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMedicationDialog(
    initialName: String,
    initialNonPharm: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, ReliefLevel, Boolean) -> Unit
) {
    val nowCal = remember { Calendar.getInstance() }
    val defaultTime = remember {
        String.format(
            Locale.US,
            "%02d:%02d",
            nowCal.get(Calendar.HOUR_OF_DAY),
            nowCal.get(Calendar.MINUTE)
        )
    }

    var name by remember { mutableStateOf(initialName) }
    var doseOrNote by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf(defaultTime) }
    var relief by remember { mutableStateOf(ReliefLevel.GREAT) }
    var isNonPharm by remember { mutableStateOf(initialNonPharm) }

    val efficacyChoices = remember {
        listOf(
            MedicationEfficacy.MUCHO_ALIVIO to ReliefLevel.GREAT,
            MedicationEfficacy.ALIVIO_PARCIAL to ReliefLevel.MODERATE,
            MedicationEfficacy.SIN_CAMBIO to ReliefLevel.NONE
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar alivio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isNonPharm,
                        onClick = { isNonPharm = false },
                        label = { Text("Medicación") }
                    )
                    FilterChip(
                        selected = isNonPharm,
                        onClick = { isNonPharm = true },
                        label = { Text("Medida física") }
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Ibuprofeno, Bolsa térmica)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("med_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = doseOrNote,
                        onValueChange = { doseOrNote = it },
                        label = { Text("Dosis / duración") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Hora") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Text(
                    text = "¿Qué tanto alivió el dolor?",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    efficacyChoices.forEach { (efficacy, mappedLevel) ->
                        FilterChip(
                            selected = relief.efficacy == efficacy,
                            onClick = { relief = mappedLevel },
                            label = { Text(efficacy.label) },
                            modifier = Modifier.testTag("med_efficacy_${efficacy.name.lowercase()}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, doseOrNote, timeText, relief, isNonPharm) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_med")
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddReminderDialog(
    initialCategory: ReminderCategory,
    initialIntervalHours: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, ReminderCategory) -> Unit
) {
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var title by remember(initialCategory) { mutableStateOf(initialCategory.defaultTitle) }
    var intervalHours by remember(initialIntervalHours) { mutableStateOf(initialIntervalHours) }
    val timeState = rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = true)

    val intervalOptions = listOf(
        0 to "Hora fija diaria",
        2 to "Cada 2h",
        3 to "Cada 3h",
        4 to "Cada 4h",
        6 to "Cada 6h"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recordatorio amable") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                title = cat.defaultTitle
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Mensaje amable del aviso") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Frecuencia local",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    intervalOptions.forEach { (hours, label) ->
                        FilterChip(
                            selected = intervalHours == hours,
                            onClick = { intervalHours = hours },
                            label = { Text(label) }
                        )
                    }
                }

                if (intervalHours == 0) {
                    TimeInput(state = timeState)
                } else {
                    Text(
                        text = "Se repetirá suavemente cada $intervalHours horas mediante WorkManager.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SageTertiary
                    )
                }

                Text(
                    text = "En pantalla bloqueada el aviso se mostrará de forma privada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, timeState.hour, timeState.minute, intervalHours, category)
                },
                modifier = Modifier.testTag("confirm_save_reminder")
            ) {
                Text("Programar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
