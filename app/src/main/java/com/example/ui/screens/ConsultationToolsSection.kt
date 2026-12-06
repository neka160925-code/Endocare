package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.model.MedicalAppointment
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun ConsultationAppointmentsCard(
    appointments: List<MedicalAppointment>,
    today: EndoDate,
    onAddAppointment: (String, String, Int, Int, Int, String) -> Unit,
    onToggleAppointmentReminder: (String) -> Unit,
    onDeleteAppointment: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var notificationDeniedHint by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationDeniedHint = false
            showAddDialog = true
        } else {
            notificationDeniedHint = true
            showAddDialog = true
        }
    }

    fun openAddAppointmentDialog() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                showAddDialog = true
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            showAddDialog = true
        }
    }

    EndoCard {
        SectionTitleRow(
            title = "Citas Médicas (Ginecología)",
            subtitle = "Agenda tus próximas consultas con aviso local anticipado",
            icon = Icons.Outlined.EventAvailable,
            iconTint = SageTertiary,
            trailing = {
                OutlinedButton(
                    onClick = { openAddAppointmentDialog() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_appointment_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Agendar")
                }
            }
        )

        if (notificationDeniedHint) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = "Tu cita se guardará localmente, pero activa el permiso de notificaciones si deseas recibir el aviso anticipado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (appointments.isEmpty()) {
            Text(
                text = "No tienes citas agendadas todavía. Agrega tu próxima revisión para recibir un recordatorio privado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                appointments.forEach { appt ->
                    AppointmentRow(
                        appointment = appt,
                        onToggle = { onToggleAppointmentReminder(appt.id) },
                        onDelete = { onDeleteAppointment(appt.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAppointmentDialog(
            defaultDate = today.plusDays(7),
            onDismiss = { showAddDialog = false },
            onSave = { title, dateIso, hour, minute, leadMinutes, notes ->
                onAddAppointment(title, dateIso, hour, minute, leadMinutes, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AppointmentRow(
    appointment: MedicalAppointment,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val parsed = EndoDate.parse(appointment.dateIso)
    val dateLabel = parsed?.formattedSpanish() ?: appointment.dateIso
    val timeLabel = String.format(Locale.US, "%02d:%02d", appointment.hour, appointment.minute)
    val leadLabel = when (appointment.leadMinutes) {
        1440 -> "Aviso 24h antes"
        120 -> "Aviso 2h antes"
        30 -> "Aviso 30 min antes"
        else -> "Aviso anticipado"
    }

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
                Text(
                    text = appointment.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$dateLabel · $timeLabel",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = leadLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (appointment.notes.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = appointment.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = appointment.reminderEnabled,
                    onCheckedChange = { onToggle() }
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar cita",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ConsultationQuestionsCard(
    questions: List<String>
) {
    val context = LocalContext.current
    val checkedMap = remember(questions) {
        mutableStateMapOf<Int, Boolean>().apply {
            questions.indices.forEach { put(it, true) }
        }
    }

    EndoCard {
        SectionTitleRow(
            title = "Preguntas Clave para tu Consulta",
            subtitle = "Sugeridas automáticamente según tus síntomas recientes",
            icon = Icons.Outlined.HelpOutline,
            iconTint = LavenderPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            questions.forEachIndexed { index, question ->
                val isChecked = checkedMap[index] ?: true
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checkedMap[index] = it }
                        )
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 10.dp, end = 8.dp, bottom = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                val selectedQuestions = questions.filterIndexed { index, _ -> checkedMap[index] ?: true }
                    .ifEmpty { questions }
                val text = buildString {
                    appendLine("Preguntas para mi consulta ginecológica (EndoCare):")
                    appendLine()
                    selectedQuestions.forEachIndexed { idx, q ->
                        appendLine("${idx + 1}. $q")
                    }
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Preguntas para consulta ginecológica")
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Compartir o copiar preguntas")
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("share_questions_button")
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Compartir preguntas para consulta")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddAppointmentDialog(
    defaultDate: EndoDate,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("Control ginecológico") }
    var selectedDate by remember { mutableStateOf(defaultDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    val timeState = rememberTimePickerState(initialHour = 10, initialMinute = 0, is24Hour = true)
    var leadMinutes by remember { mutableIntStateOf(1440) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agendar cita médica") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Especialista o motivo") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appt_title_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Fecha: ${selectedDate.formattedSpanish()}")
                }

                TimeInput(state = timeState)

                Text("Recordatorio anticipado", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        1440 to "1 día antes",
                        120 to "2 horas antes",
                        30 to "30 min antes"
                    ).forEach { (mins, label) ->
                        FilterChip(
                            selected = leadMinutes == mins,
                            onClick = { leadMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas o estudios a llevar (opcional)") },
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
                        selectedDate.isoString,
                        timeState.hour,
                        timeState.minute,
                        leadMinutes,
                        notes
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_appt")
            ) {
                Text("Guardar cita")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )

    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDate) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(selectedDate.year, selectedDate.month - 1, selectedDate.day, 12, 0, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            selectedDate = EndoDate(
                                year = utcCal.get(Calendar.YEAR),
                                month = utcCal.get(Calendar.MONTH) + 1,
                                day = utcCal.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
