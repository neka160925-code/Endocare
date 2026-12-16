package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.QuickMoodAlert
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickMoodAlertCard(
    sendingMoodId: String?,
    lastSentConfirmation: String?,
    onSelectQuickMood: (QuickMoodAlert) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Avisos Rápidos · ¿Cómo estás hoy?",
    subtitle: String = "Toca un estado para avisar al instante en Rincón N & K"
) {
    EndoCard(
        modifier = modifier.testTag("quick_mood_alert_card"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        SectionTitleRow(
            title = title,
            subtitle = subtitle,
            icon = Icons.Outlined.FavoriteBorder,
            iconTint = CoralSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickMoodAlert.entries.forEach { mood ->
                val isSendingThis = sendingMoodId == mood.id
                val accent = when (mood) {
                    QuickMoodAlert.CALM_DAY -> SageTertiary
                    QuickMoodAlert.IRRITABLE_SENSITIVE -> AmberWarm
                    QuickMoodAlert.NEED_CUDDLES -> CoralSecondary
                    QuickMoodAlert.CRAVING_WARM_TEA -> LavenderPrimary
                }

                AssistChip(
                    onClick = {
                        if (sendingMoodId == null) {
                            onSelectQuickMood(mood)
                        }
                    },
                    enabled = sendingMoodId == null || isSendingThis,
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSendingThis) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = accent
                                )
                            }
                            Text(
                                text = mood.chipLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = accent.copy(alpha = 0.14f),
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quick_mood_chip_${mood.id}")
                )
            }
        }

        if (!lastSentConfirmation.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_mood_sent_confirmation"),
                shape = RoundedCornerShape(12.dp),
                color = SageTertiary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SageTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = lastSentConfirmation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
