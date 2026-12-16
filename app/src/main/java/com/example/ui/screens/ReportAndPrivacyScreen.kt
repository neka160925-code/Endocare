package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.BackupPayload
import com.example.domain.MonthlyPainStat
import com.example.export.ClinicalReportExporter
import com.example.model.MedicalDocumentCategory
import com.example.model.MedicalDocumentEntry
import com.example.model.ThemePreference
import com.example.ui.EndoCareUiState
import com.example.ui.components.EndoCard
import com.example.ui.components.OfflinePrivacyPill
import com.example.ui.components.PersonalPatternsCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportAndPrivacyScreen(
    uiState: EndoCareUiState,
    onAddAppointment: (String, String, Int, Int, Int, String) -> Unit,
    onToggleAppointmentReminder: (String) -> Unit,
    onDeleteAppointment: (String) -> Unit,
    onVerifyVaultPin: (String) -> Boolean,
    onAddMedicalDocument: (String, MedicalDocumentCategory, String, Uri, String) -> Unit,
    onDeleteMedicalDocument: (MedicalDocumentEntry) -> Unit,
    onExportBackupJson: suspend () -> String,
    onRestoreBackup: (BackupPayload) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onUpdatePatientAlias: (String) -> Unit,
    onSavePin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onEraseAllData: () -> Unit
) {
    val context = LocalContext.current
    val report = uiState.threeMonthReport
    val monthlyStats = uiState.monthlyPainStats

    var selectedMonthIndex by remember(monthlyStats) {
        mutableIntStateOf((monthlyStats.size - 1).coerceAtLeast(0))
    }
    var pdfMonth by remember { mutableStateOf(uiState.visibleMonth.firstDayOfMonth()) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showEraseDialog by remember { mutableStateOf(false) }

    val biometricStatus = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
    }
    val biometricHardwareReady = biometricStatus == BiometricManager.BIOMETRIC_SUCCESS

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("report_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Card
        item {
            EndoCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estadísticas y Reporte Médico",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    OfflinePrivacyPill()
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Resumen ordenado de tus últimos 3 meses listo para compartir en consulta ginecológica.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Monthly Pain Chart
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Días de Dolor por Mes",
                    subtitle = "Últimos 6 meses · Toca un mes para ver el detalle",
                    icon = Icons.Outlined.Assessment,
                    iconTint = LavenderPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                MonthlyPainBarChart(
                    stats = monthlyStats,
                    selectedIndex = selectedMonthIndex,
                    onSelectMonth = { selectedMonthIndex = it }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ChartLegendItem(color = LavenderPrimary, label = "Días con dolor (≥1/10)")
                    ChartLegendItem(color = CoralSecondary, label = "Dolor intenso (≥6/10)")
                }

                monthlyStats.getOrNull(selectedMonthIndex)?.let { selected ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = selected.fullLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val avgStr = if (selected.totalPainDays > 0) {
                                String.format(Locale.US, "%.1f/10", selected.averagePain)
                            } else "—"
                            Text(
                                text = "${selected.totalPainDays} días con dolor · ${selected.intensePainDays} intensos · " +
                                    "Endo belly: ${selected.endoBellyDays} d · Promedio: $avgStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Patrones Personales (Nutrición + Hidratación + Descanso + Síntomas + Ánimo)
        item {
            PersonalPatternsCard(report = uiState.personalPatterns)
        }

        // Exportar Resumen Mensual en PDF (Calendario del ciclo y síntomas del mes)
        item {
            val monthKey = pdfMonth.yearMonthKey()
            val monthLogs = uiState.dailyLogs.entries
                .filter { (iso, log) -> iso.startsWith(monthKey) && log.hasAnyData }
                .map { it.value }
            val monthPainCount = monthLogs.count { it.painLevel > 0 }
            val monthBleedCount = monthLogs.count { it.hasBleeding }

            EndoCard {
                SectionTitleRow(
                    title = "Resumen Mensual en PDF",
                    subtitle = "Calendario de ciclo y síntomas del mes para guardar o compartir",
                    icon = Icons.Outlined.CalendarMonth,
                    iconTint = LavenderPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { pdfMonth = pdfMonth.plusMonths(-1).firstDayOfMonth() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("monthly_pdf_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Mes anterior"
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${pdfMonth.spanishMonthName()} ${pdfMonth.year}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${monthLogs.size} días con registro · $monthBleedCount sangrado · $monthPainCount con dolor",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { pdfMonth = pdfMonth.plusMonths(1).firstDayOfMonth() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("monthly_pdf_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Mes siguiente"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val pdfUri = ClinicalReportExporter.generateMonthlySummaryPdfAndGetUri(
                            context = context,
                            monthDate = pdfMonth,
                            logs = uiState.dailyLogs,
                            patientAlias = uiState.settings.patientAlias,
                            cycleInsights = uiState.cycleInsights
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, pdfUri)
                            putExtra(
                                Intent.EXTRA_SUBJECT,
                                "EndoCare · Resumen ${pdfMonth.spanishMonthName()} ${pdfMonth.year}"
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Compartir resumen mensual PDF")
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_monthly_pdf_button")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar calendario y síntomas (PDF)")
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Incluye calendario del ciclo, registro mensual y una nota de registro personal informativo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3-Month Clinical Summary & Export
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Resumen Clínico (Últimos 90 Días)",
                    subtitle = "${report.periodStartDate.formattedShortSpanish()} – ${report.periodEndDate.formattedShortSpanish()}",
                    icon = Icons.Outlined.PictureAsPdf,
                    iconTint = CoralSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClinicalMetricTile(
                        modifier = Modifier.weight(1f),
                        value = "${report.painDays}",
                        label = "Días con dolor",
                        accent = LavenderPrimary
                    )
                    ClinicalMetricTile(
                        modifier = Modifier.weight(1f),
                        value = "${report.intensePainDays}",
                        label = "Dolor ≥ 6/10",
                        accent = CoralSecondary
                    )
                    ClinicalMetricTile(
                        modifier = Modifier.weight(1f),
                        value = "${report.endoBellyDays}",
                        label = "Endo belly",
                        accent = SageTertiary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Ciclo flexible: ${report.cycleInsights.rhythmSummaryText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (report.painDays > 0) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Intensidad media en días con dolor: %.1f / 10 (máximo %d / 10)",
                                    report.averagePainOnPainDays,
                                    report.maxPainRecorded
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (report.sleepDaysLogged > 0 || report.energyDaysLogged > 0) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Sueño promedio: %.1f / 5 · Energía promedio: %.1f / 5",
                                    report.averageSleepQuality,
                                    report.averageEnergyLevel
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (report.hydrationDaysLogged > 0) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Hidratación media: %.1f vasos de agua · %.1f infusiones/día",
                                    report.averageWaterGlasses,
                                    report.averageInfusions
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = SageTertiary
                            )
                        }
                        if (report.topPainLocations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Zonas más afectadas",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val maxCount = report.topPainLocations.maxOf { it.second }.coerceAtLeast(1)
                            report.topPainLocations.take(4).forEach { (loc, count) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(loc.label, style = MaterialTheme.typography.bodySmall)
                                        Text("$count días", style = MaterialTheme.typography.labelSmall)
                                    }
                                    LinearProgressIndicator(
                                        progress = { count.toFloat() / maxCount.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = LavenderPrimary,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }

                        if (report.medicationStats.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Respuesta a medicación y alivio",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            report.medicationStats.take(4).forEach { med ->
                                Text(
                                    text = "• ${med.name} (${med.timesUsed} usos): ${med.efficacySummary()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = uiState.settings.patientAlias,
                    onValueChange = onUpdatePatientAlias,
                    label = { Text("Nombre o iniciales en el reporte (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val pdfUri = ClinicalReportExporter.generatePdfAndGetUri(context, report)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, pdfUri)
                                putExtra(Intent.EXTRA_SUBJECT, "Reporte Clínico EndoCare (3 meses)")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Compartir reporte médico PDF")
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir PDF")
                    }

                    OutlinedButton(
                        onClick = {
                            val textReport = ClinicalReportExporter.formatAsPlainText(report)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Resumen Médico EndoCare (3 meses)")
                                putExtra(Intent.EXTRA_TEXT, textReport)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Compartir resumen de texto")
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_text_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Texto")
                    }
                }
            }
        }

        // Próximas Citas Médicas y Preguntas Clave para Consulta
        item {
            ConsultationAppointmentsCard(
                appointments = uiState.appointments,
                today = uiState.today,
                onAddAppointment = onAddAppointment,
                onToggleAppointmentReminder = onToggleAppointmentReminder,
                onDeleteAppointment = onDeleteAppointment
            )
        }

        item {
            ConsultationQuestionsCard(
                questions = uiState.consultationQuestions
            )
        }

        // Glosario Médico Sencillo para entender estudios y síntomas
        item {
            MedicalGlossarySection()
        }

        // Bóveda de Estudios y Recetas Médicas (protegida por PIN / biometría)
        item {
            MedicalVaultSection(
                documents = uiState.medicalDocuments,
                hasPinLock = uiState.settings.hasPinLock,
                biometricEnabled = uiState.settings.biometricEnabled,
                today = uiState.today,
                onVerifyPin = onVerifyVaultPin,
                onAddDocument = onAddMedicalDocument,
                onDeleteDocument = onDeleteMedicalDocument
            )
        }

        // Copia de Seguridad y Restauración JSON
        item {
            BackupRestoreSection(
                onExportBackupJson = onExportBackupJson,
                onRestoreBackup = onRestoreBackup
            )
        }

        // Actualizaciones desde GitHub Releases
        item {
            AppUpdateSettingsCard(
                effectiveVersion = uiState.effectiveAppVersion,
                isCheckingUpdates = uiState.isCheckingUpdates,
                updateFeedback = uiState.updateFeedback,
                availableUpdate = uiState.availableUpdate,
                onCheckForUpdates = onCheckForUpdates,
                onOpenUpdateDialog = onOpenUpdateDialog
            )
        }

        // Theme & Privacy Security Settings
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Apariencia",
                    subtitle = "Elige entre oscuro suave, crema claro o sistema",
                    icon = Icons.Outlined.Palette,
                    iconTint = LavenderPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePreference.entries.forEach { pref ->
                        FilterChip(
                            selected = uiState.settings.themePreference == pref,
                            onClick = { onSetTheme(pref) },
                            label = { Text(pref.label) },
                            modifier = Modifier.testTag("theme_${pref.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            EndoCard {
                SectionTitleRow(
                    title = "Privacidad y Bloqueo Local",
                    subtitle = "Todos tus datos permanecen únicamente en DataStore de este teléfono",
                    icon = Icons.Outlined.Shield,
                    iconTint = SageTertiary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = LavenderPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (uiState.settings.hasPinLock) "PIN de acceso activo" else "Bloqueo con PIN",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (uiState.settings.hasPinLock) {
                                    "Protegido con código local"
                                } else {
                                    "Crea un PIN de 4 a 6 dígitos"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("configure_pin_button")
                        ) {
                            Text(if (uiState.settings.hasPinLock) "Cambiar" else "Activar")
                        }
                        if (uiState.settings.hasPinLock) {
                            TextButton(onClick = onRemovePin) {
                                Text("Quitar")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = null,
                            tint = SageTertiary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Desbloqueo biométrico",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (biometricHardwareReady) {
                                    "Huella dactilar o reconocimiento facial"
                                } else {
                                    "Configura biometría en tu teléfono para habilitarlo"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.settings.biometricEnabled,
                        enabled = biometricHardwareReady || uiState.settings.biometricEnabled,
                        onCheckedChange = onSetBiometricEnabled,
                        modifier = Modifier.testTag("biometric_switch")
                    )
                }

                if (uiState.settings.isSecurityConfigured) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onLockNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lock_now_button")
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bloquear EndoCare ahora")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = { showEraseDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = CoralSecondary),
                    modifier = Modifier.testTag("erase_all_data_button")
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar todos los datos locales")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showPinDialog) {
        ConfigurePinDialog(
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                onSavePin(pin)
                showPinDialog = false
            }
        )
    }

    if (showEraseDialog) {
        AlertDialog(
            onDismissRequest = { showEraseDialog = false },
            title = { Text("¿Eliminar todos los datos?") },
            text = {
                Text(
                    "Esta acción borrará de forma permanente tus registros de ciclo, síntomas, medicación, recordatorios y ajustes guardados localmente en este dispositivo."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEraseAllData()
                        showEraseDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary)
                ) {
                    Text("Sí, borrar todo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MonthlyPainBarChart(
    stats: List<MonthlyPainStat>,
    selectedIndex: Int,
    onSelectMonth: (Int) -> Unit
) {
    if (stats.isEmpty()) return
    val maxDays = stats.maxOf { it.totalPainDays }.coerceAtLeast(5)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryBarColor = LavenderPrimary
    val intenseBarColor = CoralSecondary
    val selectedBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val count = stats.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.42f).coerceAtMost(36.dp.toPx())
            val chartBottom = size.height - 6.dp.toPx()
            val maxBarHeight = chartBottom - 16.dp.toPx()

            // Horizontal guide lines
            for (step in 1..3) {
                val y = chartBottom - (maxBarHeight * step / 3f)
                drawLine(
                    color = trackColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            stats.forEachIndexed { idx, stat ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val left = centerX - barWidth / 2f

                // Track background
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.65f),
                    topLeft = Offset(left, chartBottom - maxBarHeight),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )

                if (stat.totalPainDays > 0) {
                    val totalH = (stat.totalPainDays.toFloat() / maxDays) * maxBarHeight
                    drawRoundRect(
                        color = primaryBarColor.copy(alpha = if (idx == selectedIndex) 1f else 0.72f),
                        topLeft = Offset(left, chartBottom - totalH),
                        size = Size(barWidth, totalH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }

                if (stat.intensePainDays > 0) {
                    val intenseH = (stat.intensePainDays.toFloat() / maxDays) * maxBarHeight
                    drawRoundRect(
                        color = intenseBarColor,
                        topLeft = Offset(left, chartBottom - intenseH),
                        size = Size(barWidth, intenseH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            stats.forEachIndexed { idx, stat ->
                val isSelected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) selectedBg else Color.Transparent)
                        .clickable { onSelectMonth(idx) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stat.totalPainDays}d",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stat.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ClinicalMetricTile(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConfigurePinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    val isValid = pin.length in 4..6 && pin.all { it.isDigit() } && pin == confirmPin

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar PIN privado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ingresa un código numérico de 4 a 6 dígitos. Se guarda cifrado localmente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("Nuevo PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_setup_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Confirmar PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_confirm_input")
                )
                if (confirmPin.isNotEmpty() && pin != confirmPin) {
                    Text(
                        text = "Los códigos no coinciden",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSavePin(pin) },
                enabled = isValid,
                modifier = Modifier.testTag("save_pin_button")
            ) {
                Text("Guardar PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
