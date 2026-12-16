package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CycleInsights
import com.example.model.DEFAULT_PATIENT_NAME
import com.example.model.DailyLog
import java.util.Calendar
import com.example.model.EndoDate
import com.example.model.FlowIntensity
import com.example.model.QuickMoodAlert
import com.example.ui.EndoCareUiState
import com.example.ui.components.EndoCard
import com.example.ui.components.OfflinePrivacyPill
import com.example.ui.components.PersonalPatternsCard
import com.example.ui.components.QuickMoodAlertCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleScreen(
    uiState: EndoCareUiState,
    onSelectDate: (EndoDate) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onTogglePeriodStart: () -> Unit,
    onTogglePeriodEnd: () -> Unit,
    onSetFlowIntensity: (FlowIntensity) -> Unit,
    onNotesChange: (String) -> Unit,
    onOpenSymptomsTab: () -> Unit,
    onOpenHardDayMode: () -> Unit,
    onSubmitSpecialCode: (String) -> Boolean,
    onOpenLoveCorner: () -> Unit = {},
    onSelectQuickMood: (QuickMoodAlert) -> Unit = {},
    onConfirmSendCalmDayNotice: (String, () -> Unit, (String) -> Unit) -> Unit = { _, _, _ -> }
) {
    val insights = uiState.cycleInsights
    val selectedLog = uiState.selectedLog
    var showSpecialCodeDialog by remember { mutableStateOf(false) }
    var showCalmDayDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cycle_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CycleHeroHeader(
                today = uiState.today,
                insights = insights,
                patientAlias = uiState.settings.patientAlias,
                onSecretTripleTap = { showSpecialCodeDialog = true },
                onOpenLoveCorner = onOpenLoveCorner
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onOpenHardDayMode)
                    .testTag("cycle_hard_day_button"),
                shape = MaterialTheme.shapes.large,
                color = CoralSecondary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CoralSecondary.copy(alpha = 0.22f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = CoralSecondary,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Modo Día Difícil · Alivio Rápido",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Compresa caliente, respiración 4-4-6 y apoyo en 1 toque",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Abrir Modo Día Difícil",
                        tint = CoralSecondary
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = { showCalmDayDialog = true })
                    .testTag("cycle_calm_day_button"),
                shape = MaterialTheme.shapes.large,
                color = SageTertiary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SageTertiary.copy(alpha = 0.22f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Spa,
                                contentDescription = null,
                                tint = SageTertiary,
                                modifier = Modifier
                                    .padding(9.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "🌿 Día de Calma · Pausa y Apapacho",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Respiración guiada suave y aviso opcional en Rincón N & K",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Abrir Día de Calma",
                        tint = SageTertiary
                    )
                }
            }
        }

        item {
            QuickMoodAlertCard(
                sendingMoodId = uiState.sendingQuickMoodId,
                lastSentConfirmation = uiState.lastQuickMoodConfirmation,
                onSelectQuickMood = onSelectQuickMood
            )
        }

        item {
            MonthlyCalendarCard(
                visibleMonth = uiState.visibleMonth,
                selectedDate = uiState.selectedDate,
                today = uiState.today,
                dailyLogs = uiState.dailyLogs,
                insights = insights,
                onSelectDate = onSelectDate,
                onChangeMonth = onChangeMonth,
                onJumpToToday = onJumpToToday
            )
        }

        item {
            SelectedDayCycleCard(
                selectedDate = uiState.selectedDate,
                log = selectedLog,
                onTogglePeriodStart = onTogglePeriodStart,
                onTogglePeriodEnd = onTogglePeriodEnd,
                onSetFlowIntensity = onSetFlowIntensity,
                onNotesChange = onNotesChange,
                onOpenSymptomsTab = onOpenSymptomsTab
            )
        }

        item {
            PersonalPatternsCard(report = uiState.personalPatterns)
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showCalmDayDialog) {
        CalmDayDialog(
            patientAlias = uiState.settings.patientAlias,
            isSendingNotice = uiState.isSendingLoveCard,
            onDismiss = { showCalmDayDialog = false },
            onConfirmSendNotice = onConfirmSendCalmDayNotice
        )
    }

    if (showSpecialCodeDialog) {
        SpecialCodeDialog(
            onDismiss = { showSpecialCodeDialog = false },
            onSubmit = { code ->
                if (onSubmitSpecialCode(code)) {
                    showSpecialCodeDialog = false
                    true
                } else {
                    false
                }
            }
        )
    }
}

@Composable
private fun SpecialCodeDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Boolean
) {
    var code by remember { mutableStateOf("") }
    var invalidCode by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Código Especial") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ingresa la fecha secreta para abrir tu sorpresa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        invalidCode = false
                    },
                    label = { Text("Ingresa una fecha especial (DD/MM/AA)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("special_code_input")
                )
                if (invalidCode) {
                    Text(
                        text = "Código no reconocido. Intenta con DD/MM/AA.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!onSubmit(code)) {
                        invalidCode = true
                    }
                },
                enabled = code.isNotBlank(),
                modifier = Modifier.testTag("confirm_special_code_button")
            ) {
                Text("Desbloquear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

data class PersonalizedGreeting(
    val title: String,
    val motivation: String
)

fun buildPersonalizedGreeting(
    hourOfDay: Int,
    patientName: String = DEFAULT_PATIENT_NAME
): PersonalizedGreeting {
    val cleanName = patientName.trim().ifBlank { DEFAULT_PATIENT_NAME }
    return when (hourOfDay) {
        in 5..11 -> PersonalizedGreeting(
            title = "Buenos días, $cleanName 🌸",
            motivation = "Un día a la vez: mereces suavidad, calma y cuidado hoy."
        )
        in 12..18 -> PersonalizedGreeting(
            title = "Buenas tardes, $cleanName 💜",
            motivation = "Escucha tu ritmo hoy con paciencia, calor y mucho cariño."
        )
        else -> PersonalizedGreeting(
            title = "Buenas noches, $cleanName ✨",
            motivation = "Suelta las tensiones del día; descansar también es cuidarte."
        )
    }
}

@Composable
private fun CycleHeroHeader(
    today: EndoDate,
    insights: CycleInsights,
    patientAlias: String,
    onSecretTripleTap: () -> Unit,
    onOpenLoveCorner: () -> Unit
) {
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    val greeting = remember(today, patientAlias) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        buildPersonalizedGreeting(hour, patientAlias)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_endo_calm_banner_1796596529072),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.48f,
                modifier = Modifier
                    .matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.52f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = greeting.title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val now = System.currentTimeMillis()
                                tapCount = if (now - lastTapTime <= 2000L) tapCount + 1 else 1
                                lastTapTime = now
                                if (tapCount >= 3) {
                                    tapCount = 0
                                    onSecretTripleTap()
                                }
                            }
                            .testTag("cycle_hero_title")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenLoveCorner,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_love_corner_button")
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = Icons.Outlined.MailOutline,
                                    contentDescription = "Abrir Rincón N & K",
                                    tint = CoralSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(LavenderPrimary)
                                )
                            }
                        }
                        OfflinePrivacyPill()
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = greeting.motivation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LavenderPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "EndoCare · ${today.formattedSpanish()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (insights.currentCycleDay != null) {
                                    "Día ${insights.currentCycleDay}"
                                } else {
                                    "Inicio libre"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (insights.isCurrentlyBleeding) {
                                    "Menstruación activa"
                                } else if (insights.lastPeriodStart != null) {
                                    "Desde ${insights.lastPeriodStart.formattedShortSpanish()}"
                                } else {
                                    "Marca tu inicio abajo"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = insights.averageCycleLengthDays?.let { "~$it días" } ?: "Flexible",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = if (insights.minCycleLengthDays != null && insights.maxCycleLengthDays != null) {
                                    "Rango real ${insights.minCycleLengthDays}–${insights.maxCycleLengthDays} d"
                                } else {
                                    "Sin regla rígida de 28 d"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = insights.rhythmSummaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (insights.estimatedWindowStart != null && insights.estimatedWindowEnd != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ventana orientativa próximo ciclo: ${insights.estimatedWindowStart.formattedShortSpanish()} – ${insights.estimatedWindowEnd.formattedShortSpanish()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    visibleMonth: EndoDate,
    selectedDate: EndoDate,
    today: EndoDate,
    dailyLogs: Map<String, DailyLog>,
    insights: CycleInsights,
    onSelectDate: (EndoDate) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit
) {
    EndoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${visibleMonth.spanishMonthName()} ${visibleMonth.year}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (visibleMonth.yearMonthKey() != today.yearMonthKey() || selectedDate != today) {
                    TextButton(
                        onClick = onJumpToToday,
                        modifier = Modifier.testTag("jump_today_button")
                    ) {
                        Text("Hoy")
                    }
                }
                IconButton(
                    onClick = { onChangeMonth(-1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Mes anterior"
                    )
                }
                IconButton(
                    onClick = { onChangeMonth(1) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Mes siguiente"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val weekdays = listOf("L", "M", "X", "J", "V", "S", "D")
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { dayLabel ->
                Text(
                    text = dayLabel,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val firstDay = visibleMonth.firstDayOfMonth()
        val leadingEmpty = firstDay.dayOfWeekMondayFirst() - 1
        val daysInMonth = visibleMonth.daysInMonth()
        val totalCells = leadingEmpty + daysInMonth
        val rows = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (rowIndex in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = rowIndex * 7 + col
                        val dayNum = cellIndex - leadingEmpty + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellDate = EndoDate(visibleMonth.year, visibleMonth.month, dayNum)
                            val log = dailyLogs[cellDate.isoString]
                            val isEstimatedWindow = insights.estimatedWindowStart != null &&
                                insights.estimatedWindowEnd != null &&
                                cellDate >= insights.estimatedWindowStart &&
                                cellDate <= insights.estimatedWindowEnd

                            CalendarDayCell(
                                modifier = Modifier.weight(1f),
                                date = cellDate,
                                isSelected = cellDate == selectedDate,
                                isToday = cellDate == today,
                                log = log,
                                isEstimatedWindow = isEstimatedWindow,
                                onClick = { onSelectDate(cellDate) }
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LegendDot(color = CoralSecondary, label = "Flujo")
            LegendDot(color = LavenderPrimary, label = "Dolor")
            LegendDot(color = SageTertiary, label = "Alivio")
            LegendDot(color = AmberWarm, label = "Ventana est.")
        }
    }
}

@Composable
private fun CalendarDayCell(
    modifier: Modifier = Modifier,
    date: EndoDate,
    isSelected: Boolean,
    isToday: Boolean,
    log: DailyLog?,
    isEstimatedWindow: Boolean,
    onClick: () -> Unit
) {
    val hasBleeding = log?.hasBleeding == true
    val pain = log?.painLevel ?: 0
    val hasMeds = log?.medications?.isNotEmpty() == true

    val bgColor = when {
        hasBleeding -> CoralSecondary.copy(
            alpha = when (log?.flowIntensity) {
                FlowIntensity.HEAVY -> 0.42f
                FlowIntensity.MODERATE -> 0.30f
                FlowIntensity.LIGHT -> 0.20f
                else -> 0.14f
            }
        )
        isEstimatedWindow -> AmberWarm.copy(alpha = 0.12f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }

    val borderStroke = when {
        isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
        else -> null
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (borderStroke != null) {
                    Modifier.border(borderStroke, RoundedCornerShape(12.dp))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .testTag("calendar_day_${date.day}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected || isToday || hasBleeding) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    hasBleeding -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (hasBleeding) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(CoralSecondary)
                    )
                }
                if (pain > 0) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (pain >= 6) CoralSecondary else LavenderPrimary)
                    )
                }
                if (hasMeds) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(SageTertiary)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayCycleCard(
    selectedDate: EndoDate,
    log: DailyLog,
    onTogglePeriodStart: () -> Unit,
    onTogglePeriodEnd: () -> Unit,
    onSetFlowIntensity: (FlowIntensity) -> Unit,
    onNotesChange: (String) -> Unit,
    onOpenSymptomsTab: () -> Unit
) {
    EndoCard {
        SectionTitleRow(
            title = selectedDate.formattedSpanish(),
            subtitle = "Registro de ciclo menstrual y notas del día",
            icon = Icons.Outlined.WaterDrop,
            iconTint = CoralSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (log.isPeriodStart) {
                Button(
                    onClick = onTogglePeriodStart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("toggle_period_start"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Inicio marcado")
                }
            } else {
                OutlinedButton(
                    onClick = onTogglePeriodStart,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("toggle_period_start")
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Inicio regla")
                }
            }

            if (log.isPeriodEnd) {
                Button(
                    onClick = onTogglePeriodEnd,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("toggle_period_end"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fin marcado")
                }
            } else {
                OutlinedButton(
                    onClick = onTogglePeriodEnd,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("toggle_period_end")
                ) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fin regla")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Intensidad del flujo",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowIntensity.entries.forEach { flow ->
                val selected = log.flowIntensity == flow
                FilterChip(
                    selected = selected,
                    onClick = { onSetFlowIntensity(flow) },
                    label = { Text(flow.label) },
                    leadingIcon = if (flow != FlowIntensity.NONE) {
                        {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.WaterDrop else Icons.Outlined.WaterDrop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = CoralSecondary
                    ),
                    modifier = Modifier.testTag("flow_chip_${flow.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = log.notes,
            onValueChange = onNotesChange,
            label = { Text("Notas diarias (sueño, detonantes, observaciones)") },
            leadingIcon = {
                Icon(Icons.Outlined.EditNote, contentDescription = null)
            },
            minLines = 2,
            maxLines = 4,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_notes_input")
        )

        Spacer(modifier = Modifier.height(14.dp))
        FilledTonalButton(
            onClick = onOpenSymptomsTab,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("go_to_symptoms_button")
        ) {
            Icon(Icons.Rounded.Healing, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (log.painLevel > 0) {
                    "Editar dolor (${log.painLevel}/10) y síntomas del día"
                } else {
                    "Registrar dolor, endo belly y síntomas del día"
                }
            )
        }
    }
}
