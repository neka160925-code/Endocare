package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reminders.triggerGentleCompletionVibration
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import kotlinx.coroutines.delay
import java.util.Locale

private const val HARD_DAY_SUPPORT_WHATSAPP_MESSAGE =
    "💜 Aviso desde EndoCare: Hoy estoy pasando un día difícil con síntomas de endometriosis. " +
        "Agradecería mucho un poco de compañía, calma, un té tibio o descanso extra."

private data class BreathingState(
    val phaseLabel: String,
    val instruction: String,
    val phaseSecondsLeft: Int,
    val orbScale: Float,
    val accentColor: Color
)

@Composable
fun HardDayModeScreen(
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current

    // (a) Estado del temporizador de compresa caliente (15 o 20 min)
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var remainingSeconds by remember { mutableIntStateOf(15 * 60) }
    var isHeatRunning by remember { mutableStateOf(false) }
    var heatCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isHeatRunning) {
        while (isHeatRunning && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1
            if (remainingSeconds <= 0) {
                isHeatRunning = false
                heatCompleted = true
                triggerGentleCompletionVibration(context)
            }
        }
    }

    // (b) Estado de respiración guiada 4-4-6 (14.000 ms por ciclo)
    var isBreathingRunning by remember { mutableStateOf(true) }
    var breathingElapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isBreathingRunning) {
        while (isBreathingRunning) {
            delay(50L)
            breathingElapsedMs = (breathingElapsedMs + 50L) % 14_000L
        }
    }

    val breathingState = remember(breathingElapsedMs) {
        computeBreathingState(breathingElapsedMs)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hard_day_mode_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            LavenderPrimary.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.background,
                            CoralSecondary.copy(alpha = 0.10f)
                        )
                    )
                )
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CoralSecondary.copy(alpha = 0.18f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = CoralSecondary,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Modo Día Difícil",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Respira despacio. No tienes que hacer todo hoy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_hard_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Salir de Modo Día Difícil"
                            )
                        }
                    }
                }

                // (a) Temporizador de Compresa Caliente (15 o 20 minutos)
                item {
                    EndoCard {
                        SectionTitleRow(
                            title = "Compresa Caliente",
                            subtitle = "Elige 15 o 20 minutos; vibrará suavemente al terminar",
                            icon = Icons.Outlined.LocalFireDepartment,
                            iconTint = CoralSecondary
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(15, 20).forEach { mins ->
                                FilterChip(
                                    selected = selectedMinutes == mins,
                                    onClick = {
                                        selectedMinutes = mins
                                        isHeatRunning = false
                                        heatCompleted = false
                                        remainingSeconds = mins * 60
                                    },
                                    label = { Text("$mins minutos") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CoralSecondary.copy(alpha = 0.22f),
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("heat_duration_$mins")
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
                        val progress = remainingSeconds.toFloat() / totalSeconds.toFloat()
                        val minsLeft = remainingSeconds / 60
                        val secsLeft = remainingSeconds % 60
                        val formattedTime = String.format(Locale.US, "%02d:%02d", minsLeft, secsLeft)

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier.size(172.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 10.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = if (heatCompleted) SageTertiary else CoralSecondary,
                                        startAngle = -90f,
                                        sweepAngle = 360f * progress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("heat_timer_display")
                                    )
                                    Text(
                                        text = when {
                                            heatCompleted -> "Completado"
                                            isHeatRunning -> "Calor activo"
                                            else -> "Listo para iniciar"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (heatCompleted) SageTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (heatCompleted) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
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
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Sesión de calor finalizada. Descansa la piel unos minutos antes de repetir.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (remainingSeconds <= 0) {
                                        remainingSeconds = selectedMinutes * 60
                                        heatCompleted = false
                                    }
                                    isHeatRunning = !isHeatRunning
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralSecondary,
                                    contentColor = Color(0xFF2B0B0B)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("heat_timer_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isHeatRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isHeatRunning) "Pausar" else "Iniciar calor")
                            }

                            OutlinedButton(
                                onClick = {
                                    isHeatRunning = false
                                    heatCompleted = false
                                    remainingSeconds = selectedMinutes * 60
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("heat_timer_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Reiniciar")
                            }
                        }
                    }
                }

                // (b) Respiración Guiada 4-4-6 segundos
                item {
                    EndoCard {
                        SectionTitleRow(
                            title = "Respiración Guiada 4 · 4 · 6",
                            subtitle = "Inhala 4s · Sostén 4s · Exhala 6s para relajar el suelo pélvico",
                            icon = Icons.Outlined.Air,
                            iconTint = LavenderPrimary
                        )

                        Spacer(Modifier.height(16.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(190.dp)) {
                                val maxRadius = size.minDimension / 2f
                                val activeRadius = maxRadius * breathingState.orbScale
                                drawCircle(
                                    color = breathingState.accentColor.copy(alpha = 0.14f),
                                    radius = maxRadius
                                )
                                drawCircle(
                                    color = breathingState.accentColor.copy(alpha = 0.24f),
                                    radius = activeRadius * 1.08f
                                )
                                drawCircle(
                                    color = breathingState.accentColor.copy(alpha = 0.42f),
                                    radius = activeRadius
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            ) {
                                Text(
                                    text = "${breathingState.phaseSecondsLeft}s",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("breathing_seconds_text")
                                )
                                Text(
                                    text = breathingState.phaseLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = breathingState.instruction,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { isBreathingRunning = !isBreathingRunning },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("breathing_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isBreathingRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBreathingRunning) "Pausar respiración" else "Reanudar respiración 4-4-6")
                        }
                    }
                }

                // (c) Botón 1 toque para pedir apoyo por WhatsApp
                item {
                    EndoCard(
                        containerColor = CoralSecondary.copy(alpha = 0.12f),
                        borderColor = CoralSecondary.copy(alpha = 0.40f)
                    ) {
                        SectionTitleRow(
                            title = "Pedir Apoyo en 1 Toque",
                            subtitle = "Envía un mensaje cálido ya escrito sin tener que redactar nada",
                            icon = Icons.Outlined.FavoriteBorder,
                            iconTint = CoralSecondary
                        )

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "“$HARD_DAY_SUPPORT_WHATSAPP_MESSAGE”",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = { sendSupportWhatsAppMessage(context, HARD_DAY_SUPPORT_WHATSAPP_MESSAGE) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralSecondary,
                                contentColor = Color(0xFF2B0B0B)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("hard_day_whatsapp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Enviar mensaje de apoyo por WhatsApp")
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

private fun computeBreathingState(elapsedMs: Long): BreathingState {
    val cycleMs = elapsedMs % 14_000L
    return when {
        cycleMs < 4_000L -> {
            val fraction = cycleMs / 4_000f
            val secsLeft = ((4_000L - cycleMs + 999L) / 1_000L).toInt().coerceIn(1, 4)
            BreathingState(
                phaseLabel = "Inhala suave",
                instruction = "Llena el abdomen de aire tranquilo por la nariz (4 segundos).",
                phaseSecondsLeft = secsLeft,
                orbScale = 0.54f + 0.42f * fraction,
                accentColor = LavenderPrimary
            )
        }
        cycleMs < 8_000L -> {
            val secsLeft = ((8_000L - cycleMs + 999L) / 1_000L).toInt().coerceIn(1, 4)
            BreathingState(
                phaseLabel = "Sostén la calma",
                instruction = "Mantén los hombros sueltos y la mandíbula relajada (4 segundos).",
                phaseSecondsLeft = secsLeft,
                orbScale = 0.96f,
                accentColor = SageTertiary
            )
        }
        else -> {
            val exhaleElapsed = cycleMs - 8_000L
            val fraction = exhaleElapsed / 6_000f
            val secsLeft = ((14_000L - cycleMs + 999L) / 1_000L).toInt().coerceIn(1, 6)
            BreathingState(
                phaseLabel = "Exhala lento",
                instruction = "Suelta el aire despacio dejando ir la tensión pélvica (6 segundos).",
                phaseSecondsLeft = secsLeft,
                orbScale = 0.96f - 0.42f * fraction,
                accentColor = CoralSecondary
            )
        }
    }
}

private fun sendSupportWhatsAppMessage(context: Context, message: String) {
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    try {
        context.startActivity(whatsappIntent)
    } catch (_: ActivityNotFoundException) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(
            Intent.createChooser(fallback, "Pedir apoyo")
        )
    }
}
