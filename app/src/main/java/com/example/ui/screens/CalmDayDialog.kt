package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CanvasBackgroundTheme
import com.example.model.DEFAULT_PATIENT_NAME
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import kotlinx.coroutines.delay

const val DEFAULT_CALM_DAY_MESSAGE =
    "🌿 Hoy activé mi Día de Calma. Necesito un poquito de descanso, calorcito y mucho apapacho 💜"

data class CalmDayLoveCardSpec(
    val senderLabel: String,
    val canvasTheme: CanvasBackgroundTheme,
    val noteText: String
)

fun buildCalmDayCardSpec(
    patientAlias: String,
    customNote: String? = null
): CalmDayLoveCardSpec {
    val cleanAlias = patientAlias.trim().ifBlank { DEFAULT_PATIENT_NAME }
    val sender = "$cleanAlias 🌿".take(40)
    val note = customNote?.trim()?.takeIf { it.isNotBlank() }?.take(1500) ?: DEFAULT_CALM_DAY_MESSAGE
    return CalmDayLoveCardSpec(
        senderLabel = sender,
        canvasTheme = CanvasBackgroundTheme.NIGHT,
        noteText = note
    )
}

private enum class CalmBreathStep(val title: String, val seconds: Int, val targetScale: Float) {
    INHALE("Inhala suave", 4, 1.18f),
    HOLD("Sostén en calma", 4, 1.18f),
    EXHALE("Exhala despacio", 6, 0.86f)
}

@Composable
fun CalmDayDialog(
    patientAlias: String,
    isSendingNotice: Boolean,
    onDismiss: () -> Unit,
    onConfirmSendNotice: (customNote: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    var isBreathingActive by remember { mutableStateOf(true) }
    var breathStepIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(CalmBreathStep.INHALE.seconds) }
    var showNoticeComposer by remember { mutableStateOf(false) }
    var noticeText by remember { mutableStateOf(DEFAULT_CALM_DAY_MESSAGE) }
    var sentSuccess by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val currentStep = CalmBreathStep.entries[breathStepIndex]
    val animatedScale by animateFloatAsState(
        targetValue = if (isBreathingActive) currentStep.targetScale else 1f,
        animationSpec = tween(durationMillis = 900),
        label = "calm_day_breath_scale"
    )

    LaunchedEffect(isBreathingActive, breathStepIndex) {
        if (!isBreathingActive) return@LaunchedEffect
        val step = CalmBreathStep.entries[breathStepIndex]
        secondsLeft = step.seconds
        for (sec in step.seconds downTo 1) {
            secondsLeft = sec
            delay(1000L)
        }
        breathStepIndex = (breathStepIndex + 1) % CalmBreathStep.entries.size
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .testTag("calm_day_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SageTertiary.copy(alpha = 0.2f)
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
                        Column {
                            Text(
                                text = "🌿 Día de Calma",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pausa suave de respiración y descanso",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_calm_day_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar Día de Calma"
                        )
                    }
                }

                // Gentle 4-4-6 Breathing Orb
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SageTertiary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.30f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(animatedScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            SageTertiary.copy(alpha = 0.50f),
                                            LavenderPrimary.copy(alpha = 0.26f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$secondsLeft s",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentStep.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Text(
                            text = "Ritmo 4-4-6: suelta hombros, mandíbula y abdomen poco a poco.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        FilledTonalButton(
                            onClick = { isBreathingActive = !isBreathingActive },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("calm_day_toggle_breath")
                        ) {
                            Icon(
                                imageVector = if (isBreathingActive) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBreathingActive) "Pausar guía" else "Reanudar respiración")
                        }
                    }
                }

                // Soft care checklist
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pequeños mimos para hoy",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Calor tibio en el abdomen o espalda baja durante 15–20 min.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Agua tibia o infusión suave de manzanilla o jengibre.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Baja el ritmo sin culpa: descansar también es avanzar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Optional gentle notice to Rincón N & K
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = CoralSecondary.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (sentSuccess) Icons.Rounded.CheckCircle else Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = if (sentSuccess) SageTertiary else CoralSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (sentSuccess) {
                                    "Aviso cariñoso enviado a Rincón N & K 💌"
                                } else {
                                    "¿Quieres avisar en Rincón N & K?"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (sentSuccess) {
                            Text(
                                text = "Tu nota ya apareció en el buzón compartido para que sepa que hoy necesitas descanso y apapacho.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (!showNoticeComposer) {
                            Text(
                                text = "Si lo confirmas, publicaremos una tarjeta suave en Rincón N & K avisando que hoy necesitas calma y apapacho.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    errorText = null
                                    showNoticeComposer = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_calm_day_notice_confirm")
                            ) {
                                Text("Sí, quiero avisar en Rincón N & K 💌")
                            }
                        } else {
                            val previewSpec = buildCalmDayCardSpec(patientAlias, noticeText)
                            Text(
                                text = "Se publicará como \"${previewSpec.senderLabel}\":",
                                style = MaterialTheme.typography.labelMedium,
                                color = LavenderPrimary
                            )
                            OutlinedTextField(
                                value = noticeText,
                                onValueChange = {
                                    noticeText = it.take(400)
                                    errorText = null
                                },
                                label = { Text("Mensaje para Rincón N & K") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calm_day_notice_input")
                            )
                            if (!errorText.isNullOrBlank()) {
                                Text(
                                    text = errorText.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralSecondary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showNoticeComposer = false },
                                    enabled = !isSendingNotice,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Ahora no")
                                }
                                Button(
                                    onClick = {
                                        errorText = null
                                        onConfirmSendNotice(
                                            noticeText,
                                            {
                                                sentSuccess = true
                                                showNoticeComposer = false
                                            },
                                            { err -> errorText = err }
                                        )
                                    },
                                    enabled = !isSendingNotice && noticeText.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoralSecondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 48.dp)
                                        .testTag("confirm_send_calm_day_card")
                                ) {
                                    if (isSendingNotice) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onSecondary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Confirmar envío")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
