package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import kotlinx.coroutines.launch

const val SPLASH_DISPLAY_DURATION_MS = 1500L

@Composable
fun EndoSplashScreen(
    modifier: Modifier = Modifier
) {
    val entranceScale = remember { Animatable(0.60f) }
    val entranceAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }

    LaunchedEffect(Unit) {
        launch {
            entranceScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            entranceAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
        launch {
            textAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 620, delayMillis = 180, easing = FastOutSlowInEasing)
            )
        }
        launch {
            textOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 620, delayMillis = 180, easing = FastOutSlowInEasing)
            )
        }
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

    // Latido suave y brillo respiratorio continuo únicamente mientras la pantalla está visible
    val heartbeatScale: Float
    val glowAlpha: Float
    if (isLifecycleStarted) {
        val pulseTransition = rememberInfiniteTransition(label = "splash_heartbeat")
        val animScale by pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 900
                    1.0f at 0
                    1.08f at 210
                    0.99f at 420
                    1.05f at 580
                    1.0f at 900
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "heartbeat_scale"
        )
        val animGlow by pulseTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.58f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        heartbeatScale = animScale
        glowAlpha = animGlow
    } else {
        heartbeatScale = 1.0f
        glowAlpha = 0.35f
    }

    val splashBackdrop = Color(0xFF16121E)
    val staticGlowBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                LavenderPrimary,
                CoralSecondary.copy(alpha = 0.65f),
                Color.Transparent
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("endo_splash_screen"),
        color = splashBackdrop
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF261C38),
                            splashBackdrop,
                            Color(0xFF110D18)
                        )
                    )
                )
                .safeDrawingPadding()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Emblema con halo luminoso lavanda/coral + escala + latido en graphicsLayer
                Box(
                    modifier = Modifier
                        .size(192.dp)
                        .graphicsLayer {
                            val combinedScale = entranceScale.value * heartbeatScale
                            scaleX = combinedScale
                            scaleY = combinedScale
                            alpha = entranceAlpha.value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(184.dp)
                            .graphicsLayer { alpha = glowAlpha }
                            .background(
                                brush = staticGlowBrush,
                                shape = CircleShape
                            )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Emblema de EndoCare",
                        modifier = Modifier.size(146.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "EndoCare",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = Color(0xFFF7F0FB),
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = textAlpha.value
                            translationY = textOffsetY.value.dp.toPx()
                        }
                        .testTag("splash_title")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Pensada para cuidar de ti, Karen 🌸",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp,
                        lineHeight = 24.sp
                    ),
                    color = Color(0xFFE3D5FA),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = textAlpha.value
                            translationY = textOffsetY.value.dp.toPx()
                        }
                        .testTag("splash_subtitle")
                )
            }
        }
    }
}
