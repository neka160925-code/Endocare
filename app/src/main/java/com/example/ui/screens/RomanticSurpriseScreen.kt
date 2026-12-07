package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.LetterCardBase
import com.example.ui.theme.LetterLavenderGlow
import com.example.ui.theme.LetterRoseGlow
import com.example.ui.theme.LetterSignatureGoldCoral
import com.example.ui.theme.SageTertiary
import kotlin.math.PI
import kotlin.math.sin

// ============================================================================
// PERSONALIZA AQUÍ TU DEDICATORIA Y MENSAJES SECRETOS (05/07/25)
// ============================================================================
object RomanticDedicationConfig {
    const val SECRET_CODE_RAW = "050725"
    const val SENDER_MASTER_CODE_RAW = "092505"
    const val DEDICATION_DATE_LABEL = "05 · 07 · 25"
    const val DEDICATION_TITLE = "Para ti, con todo mi amor"
    const val DEDICATION_BODY =
        "Esta app la hice pensando en cómo ayudarte y llevar un mejor control de tu ciclo; " +
            "espero que cada vez que veas la app y las recomendaciones que te da, " +
            "recuerdes lo mucho que te amo."
    const val DEDICATION_SIGNATURE = "— N & K ❤️"
    const val LOVE_CORNER_WELCOME_BODY =
        "Siempre que entres aquí quiero que veas algo bonito para alegrarte el día. Te amo ❤️"
    const val QUICK_ALERT_MESSAGE =
        "💜 Aviso desde EndoCare: Hoy necesito un poquito de amor, descanso y tu compañía."
}

private data class CareCoupon(
    val id: String,
    val title: String,
    val subtitle: String,
    val whatsappMessage: String,
    val icon: ImageVector,
    val accent: Color
)

private data class HeartParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val swayAmplitude: Float,
    val phaseOffset: Float,
    val isLavender: Boolean,
    val alpha: Float
)

@Composable
fun RomanticSurpriseScreen(
    onClose: () -> Unit,
    onOpenLoveCorner: () -> Unit = {}
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current

    val coupons = remember {
        listOf(
            CareCoupon(
                id = "tea_heat",
                title = "Vale por té calentito y compresa en cama",
                subtitle = "Toca para canjear y enviar aviso inmediato",
                whatsappMessage = "💜 Vale activado desde EndoCare: Hoy canjeo mi cupón por un té calentito y compresa en la cama, por favor ☕🔥",
                icon = Icons.Outlined.LocalCafe,
                accent = SageTertiary
            ),
            CareCoupon(
                id = "craving",
                title = "Vale por tu antojo favorito",
                subtitle = "Lo que te haga sonreír hoy sin pensarlo dos veces",
                whatsappMessage = "✨ Vale activado desde EndoCare: Hoy canjeo mi cupón por mi antojo favorito 💕",
                icon = Icons.Rounded.AutoAwesome,
                accent = LavenderPrimary
            ),
            CareCoupon(
                id = "massage",
                title = "Vale por masaje lumbar y descanso total",
                subtitle = "Cero pendientes hoy: solo calma, calor y mimo",
                whatsappMessage = "🌿 Vale activado desde EndoCare: Hoy necesito un masaje lumbar suave y descanso total 💆‍♀️💜",
                icon = Icons.Outlined.Spa,
                accent = LavenderPrimary
            ),
            CareCoupon(
                id = "cuddle",
                title = "Día difícil: necesito apapacho",
                subtitle = "Un toque para avisar que hoy necesitas un abrazo extra",
                whatsappMessage = "🫂 Aviso desde EndoCare: Hoy está siendo un día difícil y necesito mucho apapacho y compañía ❤️",
                icon = Icons.Outlined.FavoriteBorder,
                accent = CoralSecondary
            )
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isLifecycleStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val listState = rememberLazyListState()
    val isLetterCardVisible by remember(listState) {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == "dedication_letter" }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("romantic_surprise_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            FloatingHeartsBackground(
                isAnimating = isLifecycleStarted,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CoralSecondary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = CoralSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = RomanticDedicationConfig.DEDICATION_DATE_LABEL,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("close_surprise_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Cerrar sorpresa"
                                )
                            }
                        }
                    }

                    // Carta Dedicatoria Personalizada
                    item(key = "dedication_letter") {
                        DedicationLetterCard(
                            isAnimating = isLifecycleStarted && isLetterCardVisible
                        )
                    }

                    // Acceso al Rincón N & K (Modo Lectura)
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onOpenLoveCorner)
                                .testTag("surprise_open_love_corner_button"),
                            shape = RoundedCornerShape(22.dp),
                            color = LavenderPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(1.2.dp, LavenderPrimary.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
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
                                            imageVector = Icons.Outlined.MailOutline,
                                            contentDescription = null,
                                            tint = CoralSecondary,
                                            modifier = Modifier
                                                .padding(10.dp)
                                                .size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "Abrir Rincón N & K 💌",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Mira los dibujos, fotos y notas especiales guardadas para ti.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Cuponera de Cuidados
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Cuponera de Cuidados",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Toca cualquier vale para enviárselo directo por WhatsApp con un solo toque.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(coupons, key = { it.id }) { coupon ->
                        CareCouponCard(
                            coupon = coupon,
                            onRedeem = {
                                sendWhatsAppOrShare(context, coupon.whatsappMessage)
                            }
                        )
                    }

                    // Botón rápido para avisar a su pareja
                    item {
                        Button(
                            onClick = {
                                sendWhatsAppOrShare(
                                    context,
                                    RomanticDedicationConfig.QUICK_ALERT_MESSAGE
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("quick_partner_alert_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralSecondary,
                                contentColor = Color(0xFF2B0B0B)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Avisar rápido a mi pareja por WhatsApp",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DedicationLetterCard(
    isAnimating: Boolean
) {
    val cardShape = RoundedCornerShape(24.dp)
    val cardGradient = remember {
        Brush.linearGradient(
            colors = listOf(
                LetterLavenderGlow,
                LetterCardBase,
                LetterRoseGlow
            )
        )
    }
    val borderGradient = remember {
        Brush.linearGradient(
            colors = listOf(
                LavenderPrimary,
                CoralSecondary
            )
        )
    }
    val staticHeartGlowBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                CoralSecondary,
                LavenderPrimary.copy(alpha = 0.45f),
                Color.Transparent
            )
        )
    }

    val glowAlpha: Float
    val heartPulseScale: Float
    if (isAnimating) {
        val pulseTransition = rememberInfiniteTransition(label = "heart_glow")
        val animGlow by pulseTransition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.58f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heart_glow_alpha"
        )
        val animScale by pulseTransition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heart_pulse_scale"
        )
        glowAlpha = animGlow
        heartPulseScale = animScale
    } else {
        glowAlpha = 0.40f
        heartPulseScale = 1.0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(brush = cardGradient)
            .border(width = 1.6.dp, brush = borderGradient, shape = cardShape)
            .testTag("dedication_letter_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ícono de corazón brillante arriba (animación ligera en GPU vía graphicsLayer)
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = glowAlpha }
                        .background(
                            brush = staticHeartGlowBrush,
                            shape = CircleShape
                        )
                )
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Corazón brillante",
                    tint = CoralSecondary,
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = heartPulseScale
                            scaleY = heartPulseScale
                        }
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = RomanticDedicationConfig.DEDICATION_TITLE,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFFF7F0FB),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = RomanticDedicationConfig.DEDICATION_BODY,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 16.5.sp,
                    lineHeight = 28.sp,
                    letterSpacing = 0.25.sp
                ),
                color = Color(0xFFE5DCEE),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            // Firma destacada en la parte inferior derecha con línea decorativa encima
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(1.5.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    LavenderPrimary.copy(alpha = 0.65f),
                                    LetterSignatureGoldCoral
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = RomanticDedicationConfig.DEDICATION_SIGNATURE,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = LetterSignatureGoldCoral,
                    modifier = Modifier.testTag("dedication_signature")
                )
            }
        }
    }
}

@Composable
private fun CareCouponCard(
    coupon: CareCoupon,
    onRedeem: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRedeem)
            .testTag("care_coupon_${coupon.id}"),
        shape = RoundedCornerShape(20.dp),
        color = coupon.accent.copy(alpha = 0.13f),
        border = BorderStroke(1.2.dp, coupon.accent.copy(alpha = 0.50f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = coupon.accent.copy(alpha = 0.22f)
            ) {
                Icon(
                    imageVector = coupon.icon,
                    contentDescription = null,
                    tint = coupon.accent,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = coupon.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = coupon.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = "Canjear",
                    style = MaterialTheme.typography.labelSmall,
                    color = coupon.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingHeartsBackground(
    isAnimating: Boolean,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        listOf(
            HeartParticle(0.12f, 0.92f, 1.0f, 18f, 14f, 0.0f, true, 0.32f),
            HeartParticle(0.28f, 0.65f, 0.8f, 14f, 10f, 1.3f, false, 0.28f),
            HeartParticle(0.45f, 0.82f, 1.15f, 22f, 16f, 2.1f, true, 0.26f),
            HeartParticle(0.64f, 0.50f, 0.9f, 15f, 12f, 0.7f, false, 0.30f),
            HeartParticle(0.78f, 0.88f, 1.05f, 20f, 15f, 3.0f, false, 0.34f),
            HeartParticle(0.90f, 0.40f, 0.75f, 13f, 9f, 1.9f, true, 0.25f),
            HeartParticle(0.18f, 0.25f, 0.85f, 16f, 11f, 2.7f, false, 0.24f),
            HeartParticle(0.55f, 0.15f, 0.95f, 14f, 13f, 0.4f, true, 0.28f)
        )
    }

    val progress = if (isAnimating) {
        val infiniteTransition = rememberInfiniteTransition(label = "hearts_transition")
        val animProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hearts_progress"
        )
        animProgress
    } else {
        0f
    }

    val heartPath = remember { Path() }

    Canvas(modifier = modifier.graphicsLayer { }) {
        particles.forEach { p ->
            val rawY = (p.startYFraction - progress * p.speedFactor) % 1f
            val wrappedY = if (rawY < 0f) rawY + 1f else rawY
            val yPx = wrappedY * size.height
            val sway = sin((progress * 2f * PI + p.phaseOffset).toDouble()).toFloat() * p.swayAmplitude.dp.toPx()
            val xPx = p.xFraction * size.width + sway
            val heartSize = p.sizeDp.dp.toPx()

            val edgeFade = when {
                wrappedY < 0.12f -> wrappedY / 0.12f
                wrappedY > 0.88f -> (1f - wrappedY) / 0.12f
                else -> 1f
            }
            val color = (if (p.isLavender) LavenderPrimary else CoralSecondary)
                .copy(alpha = p.alpha * edgeFade)

            drawHeart(
                path = heartPath,
                center = Offset(xPx, yPx),
                size = heartSize,
                color = color
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeart(
    path: Path,
    center: Offset,
    size: Float,
    color: Color
) {
    val half = size / 2f
    path.reset()
    path.moveTo(center.x, center.y + half * 0.75f)
    path.cubicTo(
        center.x - size * 0.65f, center.y + half * 0.15f,
        center.x - size * 0.55f, center.y - half * 0.65f,
        center.x, center.y - half * 0.2f
    )
    path.cubicTo(
        center.x + size * 0.55f, center.y - half * 0.65f,
        center.x + size * 0.65f, center.y + half * 0.15f,
        center.x, center.y + half * 0.75f
    )
    path.close()
    drawPath(path = path, color = color)
}

fun isRomanticSecretCode(input: String): Boolean {
    val normalized = input.filter { it.isDigit() }
    return normalized == RomanticDedicationConfig.SECRET_CODE_RAW
}

fun isSenderMasterCode(input: String): Boolean {
    val normalized = input.filter { it.isDigit() }
    return normalized == RomanticDedicationConfig.SENDER_MASTER_CODE_RAW
}

private fun sendWhatsAppOrShare(context: Context, message: String) {
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    try {
        context.startActivity(whatsappIntent)
    } catch (_: ActivityNotFoundException) {
        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(
            Intent.createChooser(fallbackIntent, "Enviar mensaje a tu pareja")
        )
    }
}
