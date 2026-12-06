package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.GentleStretchPosture
import com.example.domain.GentleStretchesCatalog
import com.example.reminders.triggerGentleCompletionVibration
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import kotlinx.coroutines.delay

@Composable
fun GentleMovementSection() {
    var expandedPostureId by remember {
        mutableStateOf<String?>(GentleStretchesCatalog.postures.firstOrNull()?.id)
    }

    EndoCard {
        SectionTitleRow(
            title = "Movimiento Suave · Alivio Pélvico",
            subtitle = "6 posturas de relajación lumbar y pélvica · Temporizador de 45 seg por postura",
            icon = Icons.Outlined.SelfImprovement,
            iconTint = SageTertiary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GentleStretchesCatalog.postures.forEachIndexed { index, posture ->
                StretchPostureCard(
                    index = index + 1,
                    posture = posture,
                    isExpanded = expandedPostureId == posture.id,
                    onToggleExpand = {
                        expandedPostureId = if (expandedPostureId == posture.id) null else posture.id
                    }
                )
            }
        }
    }
}

@Composable
private fun StretchPostureCard(
    index: Int,
    posture: GentleStretchPosture,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val context = LocalContext.current
    var secondsLeft by remember(posture.id) { mutableIntStateOf(posture.durationSeconds) }
    var isRunning by remember(posture.id) { mutableStateOf(false) }
    var completed by remember(posture.id) { mutableStateOf(false) }

    LaunchedEffect(isRunning, posture.id) {
        while (isRunning && secondsLeft > 0) {
            delay(1_000L)
            secondsLeft -= 1
            if (secondsLeft <= 0) {
                isRunning = false
                completed = true
                triggerGentleCompletionVibration(context)
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .testTag("stretch_card_${posture.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        border = BorderStroke(
            width = if (isExpanded) 1.4.dp else 1.dp,
            color = if (isExpanded) SageTertiary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (completed) SageTertiary.copy(alpha = 0.25f)
                                else LavenderPrimary.copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (completed) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Postura completada",
                                tint = SageTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = "$index",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = LavenderPrimary
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = posture.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${posture.subtitle} · ${posture.durationSeconds} seg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (isExpanded) "Ocultar pasos" else "Ver pasos",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = SageTertiary.copy(alpha = 0.13f)
                    ) {
                        Text(
                            text = posture.pelvicBenefit,
                            style = MaterialTheme.typography.bodySmall,
                            color = SageTertiary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        posture.steps.forEachIndexed { stepIdx, step ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = "${stepIdx + 1}.",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LavenderPrimary,
                                    modifier = Modifier.width(20.dp)
                                )
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Temporizador de 45 segundos por postura
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (completed) "¡Postura completada!" else "Temporizador suave",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (completed) SageTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${secondsLeft}s / ${posture.durationSeconds}s",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (completed) SageTertiary else LavenderPrimary,
                                    modifier = Modifier.testTag("stretch_timer_text_${posture.id}")
                                )
                            }

                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = {
                                    secondsLeft.toFloat() / posture.durationSeconds.coerceAtLeast(1).toFloat()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (completed) SageTertiary else LavenderPrimary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (secondsLeft <= 0) {
                                            secondsLeft = posture.durationSeconds
                                            completed = false
                                        }
                                        isRunning = !isRunning
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SageTertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("stretch_timer_button_${posture.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isRunning) "Pausar" else "Iniciar 45s")
                                }

                                OutlinedButton(
                                    onClick = {
                                        isRunning = false
                                        completed = false
                                        secondsLeft = posture.durationSeconds
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Reiniciar postura",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
