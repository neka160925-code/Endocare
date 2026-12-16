package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ai.WellnessAiUiState
import com.example.domain.WeeklySymptomTrend
import com.example.model.DailyLog
import com.example.model.EndoBellyLevel
import com.example.model.EndoDate
import com.example.model.MoodState
import com.example.model.PainLocation
import com.example.ui.EndoCareUiState
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomsScreen(
    uiState: EndoCareUiState,
    onSelectDate: (EndoDate) -> Unit,
    onSetPainLevel: (Int) -> Unit,
    onTogglePainLocation: (PainLocation) -> Unit,
    onSetEndoBelly: (EndoBellyLevel) -> Unit,
    onSetFatigueLevel: (Int) -> Unit,
    onToggleMood: (MoodState) -> Unit,
    onAdjustWater: (Int) -> Unit,
    onAdjustInfusions: (Int) -> Unit,
    onSetSleepQuality: (Int) -> Unit,
    onSetEnergyLevel: (Int) -> Unit,
    onRequestWellnessGuidance: () -> Unit,
    onResetWellnessGuidance: () -> Unit
) {
    val log = uiState.selectedLog

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("symptoms_screen"),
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

        // Registro Rápido con 1 toque por intensidad (Leve, Moderado, Intenso)
        item {
            QuickSymptomIntensityCard(
                log = log,
                onSetPainLevel = onSetPainLevel,
                onSetFatigueLevel = onSetFatigueLevel,
                onSetEndoBelly = onSetEndoBelly,
                onToggleMood = onToggleMood
            )
        }

        // Resumen visual de tendencias por semana
        item {
            WeeklySymptomTrendCard(
                trend = uiState.weeklySymptomTrend,
                selectedDate = uiState.selectedDate,
                onSelectDate = onSelectDate
            )
        }

        // 1. Escala de dolor del 1 al 10
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Escala de Dolor",
                    subtitle = "Toca un nivel del 1 al 10 (o 0 si no hubo dolor)",
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = painAccentColor(log.painLevel)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (log.painLevel == 0) "0 / 10" else "${log.painLevel} / 10",
                            style = MaterialTheme.typography.displaySmall,
                            color = painAccentColor(log.painLevel)
                        )
                        Text(
                            text = painDescription(log.painLevel),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilterChip(
                        selected = log.painLevel == 0,
                        onClick = { onSetPainLevel(0) },
                        label = { Text("Sin dolor (0)") },
                        modifier = Modifier.testTag("pain_level_0")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (rowStart in listOf(1, 6)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (value in rowStart until (rowStart + 5)) {
                                val isSelected = log.painLevel == value
                                val chipColor by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        painAccentColor(value)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    label = "pain_chip_$value"
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSetPainLevel(value) }
                                        .testTag("pain_level_$value"),
                                    color = if (isSelected) chipColor.copy(alpha = 0.28f) else chipColor,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) chipColor else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = value.toString(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Ubicación del dolor
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Ubicación del Dolor",
                    subtitle = "Selecciona todas las zonas afectadas hoy",
                    icon = Icons.Outlined.MyLocation,
                    iconTint = LavenderPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PainLocation.entries.forEach { location ->
                        val selected = location in log.painLocations
                        FilterChip(
                            selected = selected,
                            onClick = { onTogglePainLocation(location) },
                            label = { Text(location.label) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("pain_loc_${location.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3. Inflamación abdominal ('Endo Belly')
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Inflamación Abdominal ('Endo Belly')",
                    subtitle = "Distensión o hinchazón pélvica/abdominal",
                    icon = Icons.Outlined.Circle,
                    iconTint = AmberWarm
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EndoBellyLevel.entries.forEach { level ->
                        val selected = log.endoBelly == level
                        FilterChip(
                            selected = selected,
                            onClick = { onSetEndoBelly(level) },
                            label = { Text(level.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("endo_belly_${level.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 4. Nivel de fatiga
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Nivel de Fatiga",
                    subtitle = "Cansancio físico o agotamiento asociado",
                    icon = Icons.Outlined.BatteryAlert,
                    iconTint = SageTertiary
                )
                Spacer(modifier = Modifier.height(12.dp))
                val fatigueLabels = listOf(
                    0 to "Sin fatiga",
                    1 to "Leve",
                    2 to "Moderada",
                    3 to "Notable",
                    4 to "Alta",
                    5 to "Agotadora"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    fatigueLabels.forEach { (level, label) ->
                        val selected = log.fatigueLevel == level
                        FilterChip(
                            selected = selected,
                            onClick = { onSetFatigueLevel(level) },
                            label = { Text(if (level == 0) label else "$level · $label") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            modifier = Modifier.testTag("fatigue_level_$level")
                        )
                    }
                }
            }
        }

        // 5. Estado de ánimo
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Estado de Ánimo",
                    subtitle = "Cómo te sientes emocionalmente hoy",
                    icon = Icons.Outlined.Mood,
                    iconTint = LavenderPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoodState.entries.forEach { mood ->
                        val selected = log.mood == mood
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleMood(mood) },
                            label = { Text(mood.label) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        Icons.Outlined.Spa,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("mood_${mood.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 6. Control Diario de Hidratación, Sueño y Energía (1 al 5)
        item {
            HydrationSleepEnergyCard(
                log = log,
                onAdjustWater = onAdjustWater,
                onAdjustInfusions = onAdjustInfusions,
                onSetSleepQuality = onSetSleepQuality,
                onSetEnergyLevel = onSetEnergyLevel
            )
        }

        // 7. Acompañante de Bienestar IA (lee únicamente los síntomas de hoy)
        item {
            WellnessAiCompanionCard(
                todayLog = uiState.todayLog,
                aiState = uiState.wellnessAiState,
                onRequestGuidance = onRequestWellnessGuidance,
                onReset = onResetWellnessGuidance
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HydrationSleepEnergyCard(
    log: DailyLog,
    onAdjustWater: (Int) -> Unit,
    onAdjustInfusions: (Int) -> Unit,
    onSetSleepQuality: (Int) -> Unit,
    onSetEnergyLevel: (Int) -> Unit
) {
    EndoCard {
        SectionTitleRow(
            title = "Hidratación, Sueño y Energía",
            subtitle = "Se incluye automáticamente en tus estadísticas médicas",
            icon = Icons.Outlined.WaterDrop,
            iconTint = SageTertiary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HydrationCounterTile(
                modifier = Modifier.weight(1f),
                title = "Vasos de agua",
                count = log.waterGlasses,
                icon = Icons.Outlined.WaterDrop,
                accent = LavenderPrimary,
                minusTag = "water_minus_button",
                plusTag = "water_plus_button",
                onMinus = { onAdjustWater(-1) },
                onPlus = { onAdjustWater(1) }
            )
            HydrationCounterTile(
                modifier = Modifier.weight(1f),
                title = "Infusiones calm.",
                count = log.calmingInfusions,
                icon = Icons.Outlined.LocalCafe,
                accent = SageTertiary,
                minusTag = "infusion_minus_button",
                plusTag = "infusion_plus_button",
                onMinus = { onAdjustInfusions(-1) },
                onPlus = { onAdjustInfusions(1) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Bedtime,
                contentDescription = null,
                tint = LavenderPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Calidad de sueño (1 al 5)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        val sleepLabels = listOf(
            1 to "1 · Muy mala",
            2 to "2 · Ligera",
            3 to "3 · Regular",
            4 to "4 · Buena",
            5 to "5 · Reparador"
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sleepLabels.forEach { (level, label) ->
                FilterChip(
                    selected = log.sleepQuality == level,
                    onClick = { onSetSleepQuality(level) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("sleep_quality_$level")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = SageTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Nivel de energía (1 al 5)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        val energyLabels = listOf(
            1 to "1 · Muy baja",
            2 to "2 · Baja",
            3 to "3 · Moderada",
            4 to "4 · Buena",
            5 to "5 · Alta"
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            energyLabels.forEach { (level, label) ->
                FilterChip(
                    selected = log.energyLevel == level,
                    onClick = { onSetEnergyLevel(level) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier.testTag("energy_level_$level")
                )
            }
        }
    }
}

@Composable
private fun HydrationCounterTile(
    modifier: Modifier = Modifier,
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    minusTag: String,
    plusTag: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onMinus,
                    enabled = count > 0,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(minusTag)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Restar $title"
                    )
                }

                Text(
                    text = "$count",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = onPlus,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(plusTag)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Sumar $title"
                    )
                }
            }
        }
    }
}

@Composable
private fun WellnessAiCompanionCard(
    todayLog: DailyLog,
    aiState: WellnessAiUiState,
    onRequestGuidance: () -> Unit,
    onReset: () -> Unit
) {
    EndoCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    ) {
        SectionTitleRow(
            title = "Acompañante de Bienestar para Karen",
            subtitle = "Consejos cálidos pensados para ti según tus síntomas de hoy",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = LavenderPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        val summaryChips = buildList {
            add("Dolor: ${todayLog.painLevel}/10")
            if (todayLog.endoBelly != EndoBellyLevel.NONE) {
                add("Endo belly: ${todayLog.endoBelly.label}")
            }
            if (todayLog.fatigueLevel > 0) {
                add("Fatiga: ${todayLog.fatigueLevel}/5")
            }
            todayLog.mood?.let { add(it.label) }
        }

        Text(
            text = "Lectura de hoy: ${summaryChips.joinToString(" · ")}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (aiState) {
            is WellnessAiUiState.Idle -> {
                Button(
                    onClick = onRequestGuidance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_wellness_ai_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Recibir orientación de autocuidado")
                }
            }
            is WellnessAiUiState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Preparando sugerencias suaves para ti, Karen...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            is WellnessAiUiState.Streaming -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is WellnessAiUiState.Success -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wellness_ai_response"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = aiState.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Aviso: Las funciones de IA requieren Firebase habilitado; actualmente se muestran respuestas de ejemplo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestGuidance,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Actualizar")
                    }
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cerrar")
                    }
                }
            }
            is WellnessAiUiState.Error -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wellness_ai_error"),
                    shape = MaterialTheme.shapes.medium,
                    color = CoralSecondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onRequestGuidance,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reintentar")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Nota: Esta orientación de bienestar es informativa para autocuidado diario y no sustituye la consulta ni las indicaciones de tu ginecólogo.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DateStepperHeader(
    selectedDate: EndoDate,
    today: EndoDate,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("prev_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Día anterior"
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (selectedDate == today) "Hoy · ${selectedDate.formattedShortSpanish()}" else selectedDate.formattedShortSpanish(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = selectedDate.formattedSpanish(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            IconButton(
                onClick = onNextDay,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("next_day_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Día siguiente"
                )
            }
        }
    }
}

private enum class QuickIntensity(val label: String, val accent: Color) {
    MILD("Leve", SageTertiary),
    MODERATE("Moderado", AmberWarm),
    INTENSE("Intenso", CoralSecondary)
}

@Composable
private fun QuickSymptomIntensityCard(
    log: DailyLog,
    onSetPainLevel: (Int) -> Unit,
    onSetFatigueLevel: (Int) -> Unit,
    onSetEndoBelly: (EndoBellyLevel) -> Unit,
    onToggleMood: (MoodState) -> Unit
) {
    val activePain: QuickIntensity? = when {
        log.painLevel in 1..3 -> QuickIntensity.MILD
        log.painLevel in 4..6 -> QuickIntensity.MODERATE
        log.painLevel >= 7 -> QuickIntensity.INTENSE
        else -> null
    }
    val activeFatigue: QuickIntensity? = when {
        log.fatigueLevel in 1..2 -> QuickIntensity.MILD
        log.fatigueLevel == 3 -> QuickIntensity.MODERATE
        log.fatigueLevel >= 4 -> QuickIntensity.INTENSE
        else -> null
    }
    val activeBelly: QuickIntensity? = when (log.endoBelly) {
        EndoBellyLevel.MILD -> QuickIntensity.MILD
        EndoBellyLevel.MODERATE -> QuickIntensity.MODERATE
        EndoBellyLevel.INTENSE, EndoBellyLevel.SEVERE -> QuickIntensity.INTENSE
        EndoBellyLevel.NONE -> null
    }
    val activeMood: QuickIntensity? = when (log.mood) {
        MoodState.SENSITIVE -> QuickIntensity.MILD
        MoodState.ANXIOUS -> QuickIntensity.MODERATE
        MoodState.LOW, MoodState.IRRITABLE -> QuickIntensity.INTENSE
        else -> null
    }

    EndoCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        borderColor = LavenderPrimary.copy(alpha = 0.28f)
    ) {
        SectionTitleRow(
            title = "Registro Rápido (1 toque)",
            subtitle = "Marca hoy en segundos eligiendo la intensidad de cada molestia",
            icon = Icons.Outlined.TouchApp,
            iconTint = LavenderPrimary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickIntensityRow(
                label = "Dolor",
                keyPrefix = "dolor",
                selected = activePain,
                onSelect = { chosen ->
                    val next = if (activePain == chosen) 0 else when (chosen) {
                        QuickIntensity.MILD -> 2
                        QuickIntensity.MODERATE -> 5
                        QuickIntensity.INTENSE -> 8
                    }
                    onSetPainLevel(next)
                }
            )
            QuickIntensityRow(
                label = "Fatiga",
                keyPrefix = "fatiga",
                selected = activeFatigue,
                onSelect = { chosen ->
                    val next = if (activeFatigue == chosen) 0 else when (chosen) {
                        QuickIntensity.MILD -> 1
                        QuickIntensity.MODERATE -> 3
                        QuickIntensity.INTENSE -> 5
                    }
                    onSetFatigueLevel(next)
                }
            )
            QuickIntensityRow(
                label = "Inflamación",
                keyPrefix = "inflamacion",
                selected = activeBelly,
                onSelect = { chosen ->
                    val next = if (activeBelly == chosen) EndoBellyLevel.NONE else when (chosen) {
                        QuickIntensity.MILD -> EndoBellyLevel.MILD
                        QuickIntensity.MODERATE -> EndoBellyLevel.MODERATE
                        QuickIntensity.INTENSE -> EndoBellyLevel.INTENSE
                    }
                    onSetEndoBelly(next)
                }
            )
            QuickIntensityRow(
                label = "Estado de ánimo",
                keyPrefix = "animo",
                selected = activeMood,
                onSelect = { chosen ->
                    val targetMood = when (chosen) {
                        QuickIntensity.MILD -> MoodState.SENSITIVE
                        QuickIntensity.MODERATE -> MoodState.ANXIOUS
                        QuickIntensity.INTENSE -> MoodState.LOW
                    }
                    onToggleMood(targetMood)
                }
            )
        }
    }
}

@Composable
private fun QuickIntensityRow(
    label: String,
    keyPrefix: String,
    selected: QuickIntensity?,
    onSelect: (QuickIntensity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickIntensity.entries.forEach { level ->
                val isSelected = selected == level
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) level.accent.copy(alpha = 0.24f)
                    else MaterialTheme.colorScheme.surface,
                    label = "quick_${keyPrefix}_${level.name}"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(level) }
                        .testTag("quick_symptom_${keyPrefix}_${level.label.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(
                        width = if (isSelected) 1.75.dp else 1.dp,
                        color = if (isSelected) level.accent else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = level.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) level.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklySymptomTrendCard(
    trend: WeeklySymptomTrend,
    selectedDate: EndoDate,
    onSelectDate: (EndoDate) -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val painColor = CoralSecondary
    val fatigueColor = SageTertiary
    val bellyColor = AmberWarm

    EndoCard(modifier = Modifier.testTag("weekly_symptom_trend_card")) {
        SectionTitleRow(
            title = "Tendencia Semanal de Síntomas",
            subtitle = "${trend.startDate.formattedShortSpanish()} – ${trend.endDate.formattedShortSpanish()} · Toca un día",
            icon = Icons.Outlined.BarChart,
            iconTint = SageTertiary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            val count = trend.days.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.2f).coerceIn(5.dp.toPx(), 12.dp.toPx())
            val barGap = 2.dp.toPx()
            val chartBottom = size.height - 4.dp.toPx()
            val maxH = chartBottom - 10.dp.toPx()

            for (step in 1..2) {
                val guideY = chartBottom - (maxH * step / 2f)
                drawLine(
                    color = trackColor,
                    start = Offset(0f, guideY),
                    end = Offset(size.width, guideY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            trend.days.forEachIndexed { idx, stat ->
                val groupWidth = barW * 3 + barGap * 2
                val groupLeft = slotW * idx + (slotW - groupWidth) / 2f

                val metrics = listOf(
                    (stat.painLevel / 10f).coerceIn(0f, 1f) to painColor,
                    (stat.fatigueLevel / 5f).coerceIn(0f, 1f) to fatigueColor,
                    (stat.endoBellyLevel / 4f).coerceIn(0f, 1f) to bellyColor
                )
                metrics.forEachIndexed { mIdx, (ratio, color) ->
                    val left = groupLeft + mIdx * (barW + barGap)
                    drawRoundRect(
                        color = trackColor.copy(alpha = 0.5f),
                        topLeft = Offset(left, chartBottom - maxH),
                        size = Size(barW, maxH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (ratio > 0f) {
                        val h = (ratio * maxH).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, chartBottom - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            trend.days.forEach { stat ->
                val isSelected = stat.date == selectedDate
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .clickable { onSelectDate(stat.date) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stat.dayShortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${stat.date.day}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrendLegendDot(color = painColor, label = "Dolor")
            TrendLegendDot(color = fatigueColor, label = "Fatiga")
            TrendLegendDot(color = bellyColor, label = "Inflamación")
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val avgPainStr = if (trend.averagePain > 0f) {
                    String.format(Locale.US, "%.1f/10", trend.averagePain)
                } else "Sin dolor"
                val avgFatigueStr = if (trend.averageFatigue > 0f) {
                    String.format(Locale.US, "%.1f/5", trend.averageFatigue)
                } else "Sin fatiga"
                Text(
                    text = "Promedio semanal · Dolor: $avgPainStr · Fatiga: $avgFatigueStr · Inflamación: ${trend.inflammationDays} d",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val comparisonText = when {
                    trend.activeSymptomDays == 0 -> "Todavía no hay registros en esta semana."
                    trend.previousWeekAveragePain <= 0f -> "Días con síntomas registrados esta semana: ${trend.activeSymptomDays}/7."
                    trend.painDeltaVsPreviousWeek <= -0.5f ->
                        String.format(Locale.US, "Tendencia positiva: dolor %.1f puntos menor que la semana anterior.", -trend.painDeltaVsPreviousWeek)
                    trend.painDeltaVsPreviousWeek >= 0.5f ->
                        String.format(Locale.US, "Semana más exigente: dolor +%.1f puntos respecto a la semana previa.", trend.painDeltaVsPreviousWeek)
                    else -> "Tendencia estable en intensidad de dolor frente a la semana pasada."
                }
                Text(
                    text = comparisonText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TrendLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun painAccentColor(painLevel: Int): Color = when {
    painLevel == 0 -> SageTertiary
    painLevel <= 3 -> SageTertiary
    painLevel <= 6 -> AmberWarm
    else -> CoralSecondary
}

fun painDescription(painLevel: Int): String = when (painLevel) {
    0 -> "Sin dolor registrado"
    1, 2 -> "Molestia leve y manejable"
    3, 4 -> "Dolor moderado"
    5, 6 -> "Dolor intenso que limita actividades"
    7, 8 -> "Dolor fuerte, requiere alivio prioritario"
    else -> "Dolor muy severo / crisis"
}
