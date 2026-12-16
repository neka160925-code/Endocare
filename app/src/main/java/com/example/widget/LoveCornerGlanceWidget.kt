package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LoveCornerGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            LoveCornerWidgetStorage.readLatestCardSnapshot(context)
        }.getOrDefault(LoveCornerWidgetSnapshot())

        val previewBitmap = if (snapshot.hasVisualMedia) {
            withContext(Dispatchers.IO) {
                LoveCornerWidgetStorage.loadPreviewBitmap(context)
            }
        } else {
            null
        }

        val openLoveCornerIntent = buildOpenLoveCornerIntent(context)

        provideContent {
            LoveCornerWidgetContent(
                snapshot = snapshot,
                previewBitmap = previewBitmap,
                openIntent = openLoveCornerIntent
            )
        }
    }

    companion object {
        private const val TAG = "LoveCornerWidget"

        fun buildOpenLoveCornerIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_LOVE_CORNER
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }

        suspend fun refreshAll(context: Context) {
            runCatching {
                LoveCornerGlanceWidget().updateAll(context.applicationContext)
            }.onFailure { err ->
                Log.w(TAG, "Actualización de widget omitida: ${err.message}")
            }
        }
    }
}

class LoveCornerGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoveCornerGlanceWidget()
}

@Composable
private fun LoveCornerWidgetContent(
    snapshot: LoveCornerWidgetSnapshot,
    previewBitmap: Bitmap?,
    openIntent: Intent
) {
    val bgColor = ColorProvider(Color(0xFF171323))
    val cardColor = ColorProvider(Color(0xFF231C34))
    val titleColor = ColorProvider(Color(0xFFF6F1FC))
    val subtitleColor = ColorProvider(Color(0xFFCBBEE0))
    val accentLavender = ColorProvider(Color(0xFFB794F4))
    val accentCoral = ColorProvider(Color(0xFFF48FB1))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(12.dp)
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Top
        ) {
            // Header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rincón N & K 💌",
                    style = TextStyle(
                        color = accentCoral,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                if (snapshot.dateLabel.isNotBlank()) {
                    Text(
                        text = snapshot.dateLabel,
                        style = TextStyle(
                            color = subtitleColor,
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (!snapshot.hasCard) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(cardColor)
                        .cornerRadius(16.dp)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tu buzón de cariño ✨",
                            style = TextStyle(
                                color = titleColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = "Toca para ver tus notas y dibujos",
                            style = TextStyle(
                                color = subtitleColor,
                                fontSize = 11.sp
                            ),
                            maxLines = 2
                        )
                    }
                }
            } else {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(cardColor)
                        .cornerRadius(16.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (previewBitmap != null) {
                        Image(
                            provider = ImageProvider(previewBitmap),
                            contentDescription = "Último dibujo recibido en Rincón N & K",
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier
                                .size(68.dp)
                                .cornerRadius(12.dp)
                        )
                        Spacer(modifier = GlanceModifier.width(10.dp))
                    }

                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snapshot.senderLabel.ifBlank { "N ❤️" },
                            style = TextStyle(
                                color = accentLavender,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        val displayBody = when {
                            snapshot.noteText.isNotBlank() -> snapshot.noteText
                            previewBitmap != null -> "🎨 Nuevo dibujo guardado para ti"
                            else -> "💌 Nueva tarjeta en Rincón N & K"
                        }
                        Text(
                            text = displayBody,
                            style = TextStyle(
                                color = titleColor,
                                fontSize = 12.sp
                            ),
                            maxLines = 3
                        )
                    }
                }
            }
        }
    }
}
