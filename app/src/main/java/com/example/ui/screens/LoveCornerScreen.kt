package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.auth.GoogleAuthHelper
import com.example.export.CompressedPhotoResult
import com.example.export.LoveCornerImageUtils
import com.example.model.BrushThickness
import com.example.model.CanvasBackgroundTheme
import com.example.model.LoveCard
import com.example.model.LoveCornerPalette
import com.example.model.NormalizedStroke
import com.example.reminders.LoveCornerNotificationHelper
import com.example.ui.LoveCornerWallUiState
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.LetterCardBase
import com.example.ui.theme.LetterLavenderGlow
import com.example.ui.theme.LetterRoseGlow
import com.example.ui.theme.LetterSignatureGoldCoral
import com.example.ui.theme.SageTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoveCornerScreen(
    wallState: LoveCornerWallUiState,
    isSenderMode: Boolean,
    firebaseUserUid: String?,
    isSending: Boolean,
    onClose: () -> Unit,
    onUnlockSenderMode: (String) -> Boolean,
    onExitSenderMode: () -> Unit,
    onSendLoveCard: (
        senderLabel: String,
        canvasTheme: CanvasBackgroundTheme,
        noteText: String,
        drawingBase64: String?,
        photoBase64: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onDeleteLoveCard: (String) -> Unit,
    onRetrySync: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabIndex by remember(isSenderMode) { mutableIntStateOf(0) }
    var showSenderKeyDialog by remember { mutableStateOf(false) }
    var authErrorText by remember { mutableStateOf<String?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var isPreparingUpload by remember { mutableStateOf(false) }
    var sendErrorText by remember { mutableStateOf<String?>(null) }

    // Notification permission state for Android 13+
    var hasNotifPermission by remember {
        mutableStateOf(LoveCornerNotificationHelper.hasNotificationPermission(context))
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || LoveCornerNotificationHelper.hasNotificationPermission(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (hasNotifPermission) {
                    "Avisos activados: recibirás una notificación cuando llegue una nueva nota 💌"
                } else {
                    "Puedes activar los avisos después desde Ajustes del sistema."
                }
            )
        }
    }

    // Attempt silent Credential Manager sign-in on open
    LaunchedEffect(Unit) {
        if (firebaseUserUid == null) {
            GoogleAuthHelper.attemptAutoSignIn(context, scope)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isPreparingUpload = false
        }
    }

    // Drawing studio states (only active in Sender Mode)
    var senderLabel by remember { mutableStateOf("N ❤️") }
    var noteText by remember { mutableStateOf("") }
    var canvasTheme by remember { mutableStateOf(CanvasBackgroundTheme.CREAM) }
    var selectedColor by remember { mutableStateOf(LoveCornerPalette.colors.first()) }
    var brushThickness by remember { mutableStateOf(BrushThickness.MEDIUM) }
    var isEraser by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<NormalizedStroke>() }
    var activeStroke by remember { mutableStateOf<NormalizedStroke?>(null) }
    var compressedPhoto by remember { mutableStateOf<CompressedPhotoResult?>(null) }
    var isCompressingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isCompressingPhoto = true
        sendErrorText = null
        scope.launch {
            try {
                val result = LoveCornerImageUtils.compressGalleryPhotoForUpload(context, uri)
                result.onSuccess { photo ->
                    compressedPhoto = photo
                    snackbarHostState.showSnackbar(
                        "Foto optimizada (${photo.byteCount / 1024} KB)"
                    )
                }.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "No se pudo preparar la foto."
                    sendErrorText = errMsg
                    snackbarHostState.showSnackbar(errMsg)
                }
            } finally {
                isCompressingPhoto = false
            }
        }
    }

    val cardCount = (wallState as? LoveCornerWallUiState.Success)?.cards?.size ?: 0

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("love_corner_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rincón N & K 💌",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isSenderMode) {
                                "Modo Remitente activo · Dibuja y envía tarjetas"
                            } else {
                                "Modo Lectura para Karen · Tu buzón de cariño"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSenderMode) CoralSecondary else LavenderPrimary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSenderMode) {
                            FilledTonalButton(
                                onClick = {
                                    onExitSenderMode()
                                    selectedTabIndex = 0
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("exit_sender_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Solo lectura")
                            }
                        } else {
                            IconButton(
                                onClick = { showSenderKeyDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("unlock_sender_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = "Acceso de remitente",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_love_corner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Cerrar Rincón N & K"
                            )
                        }
                    }
                }

                // Role-based navigation tabs: only Sender Mode sees the Studio tab
                if (isSenderMode) {
                    TabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = { Text("Muro Compartido ($cardCount)") },
                            modifier = Modifier.testTag("love_corner_wall_tab")
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = { Text("Estudio de Dibujo 🎨") },
                            modifier = Modifier.testTag("love_corner_studio_tab")
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (isSenderMode && selectedTabIndex == 1) {
                        DrawingStudioContent(
                            firebaseUserUid = firebaseUserUid,
                            isSigningIn = isSigningIn,
                            authErrorText = authErrorText,
                            onStartGoogleSignIn = {
                                isSigningIn = true
                                authErrorText = null
                                GoogleAuthHelper.signInWithGoogle(
                                    context = context,
                                    scope = scope,
                                    onAuthSuccess = { isSigningIn = false },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authErrorText = msg
                                    },
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            senderLabel = senderLabel,
                            onSenderLabelChange = { senderLabel = it.take(40) },
                            noteText = noteText,
                            onNoteTextChange = { noteText = it.take(1500) },
                            canvasTheme = canvasTheme,
                            onCanvasThemeChange = { canvasTheme = it },
                            selectedColor = selectedColor,
                            onSelectColor = {
                                selectedColor = it
                                isEraser = false
                            },
                            brushThickness = brushThickness,
                            onSelectThickness = { brushThickness = it },
                            isEraser = isEraser,
                            onToggleEraser = { isEraser = !isEraser },
                            strokes = strokes,
                            activeStroke = activeStroke,
                            onStrokeStart = { pt ->
                                activeStroke = NormalizedStroke(
                                    points = listOf(pt),
                                    colorArgb = selectedColor.argb,
                                    widthRatio = brushThickness.relativeRatio,
                                    isEraser = isEraser
                                )
                            },
                            onStrokeMove = { pt ->
                                activeStroke = activeStroke?.let { curr ->
                                    val last = curr.points.lastOrNull()
                                    if (last != null) {
                                        val dx = pt.x - last.x
                                        val dy = pt.y - last.y
                                        if (dx * dx + dy * dy < 0.000009f) {
                                            return@let curr
                                        }
                                    }
                                    curr.copy(points = curr.points + pt)
                                }
                            },
                            onStrokeEnd = {
                                activeStroke?.let { strokes.add(it) }
                                activeStroke = null
                            },
                            onUndoStroke = {
                                if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                            },
                            onClearCanvas = {
                                strokes.clear()
                                activeStroke = null
                            },
                            compressedPhoto = compressedPhoto,
                            isCompressingPhoto = isCompressingPhoto,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { compressedPhoto = null },
                            isSending = isSending || isPreparingUpload,
                            sendErrorText = sendErrorText,
                            onSend = {
                                if (isSending || isPreparingUpload) return@DrawingStudioContent
                                sendErrorText = null
                                scope.launch {
                                    isPreparingUpload = true
                                    try {
                                        val drawingBase64 = LoveCornerImageUtils.renderStrokesToBase64Async(
                                            strokes = strokes.toList(),
                                            theme = canvasTheme
                                        )
                                        val (finalDrawing, finalPhoto) =
                                            LoveCornerImageUtils.ensureCombinedPayloadUnder300Kb(
                                                drawingBase64 = drawingBase64,
                                                photoBase64 = compressedPhoto?.base64,
                                                noteText = noteText
                                            )
                                        if ((finalDrawing?.length ?: 0) >= 250_000 ||
                                            (finalPhoto?.length ?: 0) >= 250_000
                                        ) {
                                            error("La imagen comprimida supera los 250,000 caracteres permitidos.")
                                        }
                                        isPreparingUpload = false
                                        onSendLoveCard(
                                            senderLabel,
                                            canvasTheme,
                                            noteText,
                                            finalDrawing,
                                            finalPhoto,
                                            {
                                                isPreparingUpload = false
                                                strokes.clear()
                                                activeStroke = null
                                                noteText = ""
                                                compressedPhoto = null
                                                sendErrorText = null
                                                selectedTabIndex = 0
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("💌 ¡Enviado con éxito a Karen!")
                                                }
                                            },
                                            { errMsg ->
                                                isPreparingUpload = false
                                                sendErrorText = errMsg
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(errMsg)
                                                }
                                            }
                                        )
                                    } catch (e: kotlinx.coroutines.CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        val errMsg = "Error al enviar: ${e.message ?: "No se pudo preparar la tarjeta."}"
                                        sendErrorText = errMsg
                                        snackbarHostState.showSnackbar(errMsg)
                                    } finally {
                                        isPreparingUpload = false
                                    }
                                }
                            }
                        )
                    } else {
                        LoveWallContent(
                            wallState = wallState,
                            isSenderMode = isSenderMode,
                            firebaseUserUid = firebaseUserUid,
                            isSigningIn = isSigningIn,
                            authErrorText = authErrorText,
                            hasNotificationPermission = hasNotifPermission,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            },
                            onStartGoogleSignIn = {
                                isSigningIn = true
                                authErrorText = null
                                GoogleAuthHelper.signInWithGoogle(
                                    context = context,
                                    scope = scope,
                                    onAuthSuccess = { isSigningIn = false },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authErrorText = msg
                                    },
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            onSignOut = {
                                GoogleAuthHelper.signOut(context, scope)
                            },
                            onRetrySync = onRetrySync,
                            onDownloadCard = { card ->
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        LoveCornerImageUtils.saveLoveCardAsImage(context, card)
                                    }
                                    snackbarHostState.showSnackbar(
                                        res.getOrElse {
                                            it.localizedMessage ?: "No se pudo guardar la imagen."
                                        }
                                    )
                                }
                            },
                            onDeleteCard = onDeleteLoveCard
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showSenderKeyDialog) {
        SenderMasterKeyDialog(
            onDismiss = { showSenderKeyDialog = false },
            onUnlock = { code ->
                if (onUnlockSenderMode(code)) {
                    showSenderKeyDialog = false
                    selectedTabIndex = 1
                    true
                } else {
                    false
                }
            }
        )
    }
}

@Composable
private fun SenderMasterKeyDialog(
    onDismiss: () -> Unit,
    onUnlock: (String) -> Boolean
) {
    var code by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modo Remitente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ingresa la clave exclusiva de remitente para abrir el estudio de dibujo y envío.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        invalid = false
                    },
                    label = { Text("Ingresa la clave de remitente") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sender_master_code_input")
                )
                if (invalid) {
                    Text(
                        text = "Clave incorrecta.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!onUnlock(code)) {
                        invalid = true
                    }
                },
                enabled = code.isNotBlank(),
                modifier = Modifier.testTag("confirm_sender_code_button")
            ) {
                Text("Entrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun LoveWallContent(
    wallState: LoveCornerWallUiState,
    isSenderMode: Boolean,
    firebaseUserUid: String?,
    isSigningIn: Boolean,
    authErrorText: String?,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onStartGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
    onDownloadCard: (LoveCard) -> Unit,
    onDeleteCard: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("love_corner_wall_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isSenderMode) {
            item {
                KarenDedicationBanner()
            }
        }

        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LavenderPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LavenderPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = LavenderPrimary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avisos de cartas nuevas",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Activa las notificaciones para enterarte cuando llegue un dibujo o nota.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Activar")
                        }
                    }
                }
            }
        }

        if (firebaseUserUid == null) {
            item {
                GoogleSyncSignInCard(
                    isSigningIn = isSigningIn,
                    authErrorText = authErrorText,
                    onSignIn = onStartGoogleSignIn
                )
            }
        } else {
            item {
                val (statusLabel, statusColor) = when (wallState) {
                    is LoveCornerWallUiState.Loading -> "Cargando el buzón…" to LavenderPrimary
                    is LoveCornerWallUiState.Error -> "Reintentando conexión…" to LavenderPrimary
                    is LoveCornerWallUiState.Success -> when {
                        wallState.hasPendingWrites -> "Sincronizando envío en segundo plano…" to LavenderPrimary
                        wallState.isFromCache -> "Buzón disponible · Sincronizando al conectar" to SageTertiary
                        else -> "Buzón sincronizado · N & K" to SageTertiary
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRetrySync,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("love_corner_sync_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Sincronizar buzón ahora",
                                tint = LavenderPrimary
                            )
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cambiar cuenta")
                        }
                    }
                }
            }

            when (wallState) {
                is LoveCornerWallUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = LavenderPrimary)
                                Text(
                                    text = "Abriendo el buzón privado…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is LoveCornerWallUiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CoralSecondary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Sin conexión al buzón en este momento",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = wallState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onRetrySync,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Reintentar sincronización")
                                }
                            }
                        }
                    }
                }
                is LoveCornerWallUiState.Success -> {
                    if (wallState.cards.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = LavenderPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "Tu muro está listo para su primera tarjeta",
                                        style = MaterialTheme.typography.titleMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isSenderMode) {
                                            "Pasa a la pestaña Estudio de Dibujo para enviar la primera nota o ilustración."
                                        } else {
                                            "Cuando llegue un dibujo, foto o nota especial aparecerá aquí automáticamente."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(wallState.cards, key = { it.id }) { card ->
                            LoveCardWallItem(
                                card = card,
                                canDelete = isSenderMode && card.authorUid == firebaseUserUid,
                                onDownload = { onDownloadCard(card) },
                                onDelete = { onDeleteCard(card.id) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun KarenDedicationBanner() {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(LetterLavenderGlow, LetterCardBase, LetterRoseGlow)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(LavenderPrimary.copy(alpha = 0.65f), CoralSecondary.copy(alpha = 0.65f))
                ),
                shape = shape
            )
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = CoralSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Un espacio bonito solo para ti",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFF7F0FB)
                )
            }
            Text(
                text = RomanticDedicationConfig.LOVE_CORNER_WELCOME_BODY,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 22.sp
                ),
                color = Color(0xFFE5DCEE)
            )
            Text(
                text = RomanticDedicationConfig.DEDICATION_SIGNATURE,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                ),
                color = LetterSignatureGoldCoral,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun GoogleSyncSignInCard(
    isSigningIn: Boolean,
    authErrorText: String?,
    onSignIn: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LavenderPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Conecta tu buzón privado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Inicia sesión con Google para sincronizar de forma privada las notas, fotos y dibujos entre ambos dispositivos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!authErrorText.isNullOrBlank()) {
                Text(
                    text = authErrorText,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralSecondary
                )
            }
            Button(
                onClick = onSignIn,
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("love_corner_google_signin_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Conectando…")
                } else {
                    Text("Conectar con Google")
                }
            }
        }
    }
}

@Composable
private fun rememberDecodedBase64Image(base64: String?): ImageBitmap? {
    val cachedInitial = remember(base64) {
        LoveCornerImageUtils.getCachedBitmap(base64)?.asImageBitmap()
    }
    val decodedImage by produceState<ImageBitmap?>(
        initialValue = cachedInitial,
        key1 = base64
    ) {
        if (base64.isNullOrBlank()) {
            value = null
        } else if (value == null) {
            value = withContext(Dispatchers.Default) {
                LoveCornerImageUtils.decodeBase64ToBitmapAsync(base64)?.asImageBitmap()
            }
        }
    }
    return decodedImage
}

@Composable
private fun LoveCardWallItem(
    card: LoveCard,
    canDelete: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val drawingBitmap = rememberDecodedBase64Image(card.drawingBase64)
    val photoBitmap = rememberDecodedBase64Image(card.photoBase64)
    val dateLabel = remember(card.createdAt) {
        LoveCornerImageUtils.formatCardTimestamp(card.createdAt)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LavenderPrimary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("love_card_item_${card.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.senderLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = onDownload,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Descargar tarjeta como imagen",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar")
                    }

                    if (canDelete) {
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar tarjeta",
                                tint = CoralSecondary
                            )
                        }
                    }
                }
            }

            if (drawingBitmap != null) {
                Image(
                    bitmap = drawingBitmap,
                    contentDescription = "Dibujo de ${card.senderLabel}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(18.dp)
                        )
                )
            }

            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Foto compartida por ${card.senderLabel}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                )
            }

            val note = card.noteText?.trim().orEmpty()
            if (note.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LavenderPrimary.copy(alpha = 0.09f)
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 24.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrawingStudioContent(
    firebaseUserUid: String?,
    isSigningIn: Boolean,
    authErrorText: String?,
    onStartGoogleSignIn: () -> Unit,
    senderLabel: String,
    onSenderLabelChange: (String) -> Unit,
    noteText: String,
    onNoteTextChange: (String) -> Unit,
    canvasTheme: CanvasBackgroundTheme,
    onCanvasThemeChange: (CanvasBackgroundTheme) -> Unit,
    selectedColor: com.example.model.DrawingColorOption,
    onSelectColor: (com.example.model.DrawingColorOption) -> Unit,
    brushThickness: BrushThickness,
    onSelectThickness: (BrushThickness) -> Unit,
    isEraser: Boolean,
    onToggleEraser: () -> Unit,
    strokes: List<NormalizedStroke>,
    activeStroke: NormalizedStroke?,
    onStrokeStart: (Offset) -> Unit,
    onStrokeMove: (Offset) -> Unit,
    onStrokeEnd: () -> Unit,
    onUndoStroke: () -> Unit,
    onClearCanvas: () -> Unit,
    compressedPhoto: CompressedPhotoResult?,
    isCompressingPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    isSending: Boolean,
    sendErrorText: String?,
    onSend: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("love_corner_studio"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (firebaseUserUid == null) {
            item {
                GoogleSyncSignInCard(
                    isSigningIn = isSigningIn,
                    authErrorText = authErrorText,
                    onSignIn = onStartGoogleSignIn
                )
            }
        }

        // Sender identification
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Firma de la tarjeta",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("N ❤️", "Para Karen 🌸", "N & K 💌").forEach { preset ->
                        FilterChip(
                            selected = senderLabel == preset,
                            onClick = { onSenderLabelChange(preset) },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = senderLabel,
                    onValueChange = onSenderLabelChange,
                    label = { Text("Nombre en la firma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Canvas background selector + clear/undo actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Draw,
                            contentDescription = null,
                            tint = LavenderPrimary
                        )
                        Text(
                            text = "Lienzo táctil",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CanvasBackgroundTheme.entries.forEach { bgOption ->
                            FilterChip(
                                selected = canvasTheme == bgOption,
                                onClick = { onCanvasThemeChange(bgOption) },
                                label = { Text(bgOption.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LavenderPrimary.copy(alpha = 0.25f)
                                )
                            )
                        }
                    }
                }

                // Touch Drawing Canvas
                var canvasPixelSize by remember { mutableStateOf(IntSize.Zero) }
                val committedPaths = remember(strokes.toList(), canvasPixelSize) {
                    val w = canvasPixelSize.width.toFloat()
                    val h = canvasPixelSize.height.toFloat()
                    if (w <= 0f || h <= 0f) {
                        emptyList()
                    } else {
                        strokes.mapNotNull { stroke ->
                            if (stroke.points.isEmpty()) return@mapNotNull null
                            val path = if (stroke.points.size > 1) {
                                Path().apply {
                                    val first = stroke.points.first()
                                    moveTo(first.x * w, first.y * h)
                                    for (i in 1 until stroke.points.size) {
                                        val prev = stroke.points[i - 1]
                                        val curr = stroke.points[i]
                                        val midX = ((prev.x + curr.x) / 2f) * w
                                        val midY = ((prev.y + curr.y) / 2f) * h
                                        quadraticTo(prev.x * w, prev.y * h, midX, midY)
                                    }
                                    val last = stroke.points.last()
                                    lineTo(last.x * w, last.y * h)
                                }
                            } else {
                                null
                            }
                            Triple(stroke, path, (stroke.widthRatio * w).coerceAtLeast(3f))
                        }
                    }
                }
                val activePath = remember { Path() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(canvasTheme.color)
                        .border(
                            width = 1.5.dp,
                            color = LavenderPrimary.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .onSizeChanged { canvasPixelSize = it }
                        .testTag("love_drawing_canvas")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                val startNorm = Offset(
                                    (down.position.x / w).coerceIn(0f, 1f),
                                    (down.position.y / h).coerceIn(0f, 1f)
                                )
                                onStrokeStart(startNorm)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        onStrokeEnd()
                                        break
                                    }
                                    change.consume()
                                    val moveNorm = Offset(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                    onStrokeMove(moveNorm)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        committedPaths.forEach { (stroke, cachedPath, strokePx) ->
                            val strokeColor = if (stroke.isEraser) {
                                canvasTheme.color
                            } else {
                                Color(stroke.colorArgb)
                            }
                            if (cachedPath == null) {
                                val p = stroke.points.first()
                                drawCircle(
                                    color = strokeColor,
                                    radius = strokePx / 2f,
                                    center = Offset(p.x * size.width, p.y * size.height)
                                )
                            } else {
                                drawPath(
                                    path = cachedPath,
                                    color = strokeColor,
                                    style = Stroke(
                                        width = strokePx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        activeStroke?.takeIf { it.points.isNotEmpty() }?.let { stroke ->
                            val strokeColor = if (stroke.isEraser) {
                                canvasTheme.color
                            } else {
                                Color(stroke.colorArgb)
                            }
                            val strokePx = (stroke.widthRatio * size.width).coerceAtLeast(3f)
                            if (stroke.points.size == 1) {
                                val p = stroke.points.first()
                                drawCircle(
                                    color = strokeColor,
                                    radius = strokePx / 2f,
                                    center = Offset(p.x * size.width, p.y * size.height)
                                )
                            } else {
                                activePath.reset()
                                val first = stroke.points.first()
                                activePath.moveTo(first.x * size.width, first.y * size.height)
                                for (i in 1 until stroke.points.size) {
                                    val prev = stroke.points[i - 1]
                                    val curr = stroke.points[i]
                                    val midX = ((prev.x + curr.x) / 2f) * size.width
                                    val midY = ((prev.y + curr.y) / 2f) * size.height
                                    activePath.quadraticTo(
                                        prev.x * size.width,
                                        prev.y * size.height,
                                        midX,
                                        midY
                                    )
                                }
                                val last = stroke.points.last()
                                activePath.lineTo(last.x * size.width, last.y * size.height)
                                drawPath(
                                    path = activePath,
                                    color = strokeColor,
                                    style = Stroke(
                                        width = strokePx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }

                    if (strokes.isEmpty() && activeStroke == null) {
                        Text(
                            text = "Dibuja aquí con tu dedo 💜",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (canvasTheme == CanvasBackgroundTheme.CREAM) {
                                Color(0xFF7B6B82)
                            } else {
                                Color(0xFFA99DB5)
                            },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }

        // 14-color palette
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paleta de 14 colores (${selectedColor.name})",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LoveCornerPalette.colors.forEach { option ->
                        val isChosen = !isEraser && selectedColor == option
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSelectColor(option) }
                                .semantics { contentDescription = option.name }
                                .testTag("palette_color_${option.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isChosen) 38.dp else 32.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .border(
                                        width = if (isChosen) 3.dp else 1.dp,
                                        color = if (isChosen) {
                                            LavenderPrimary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    val checkTint = if (option.name == "Blanco" || option.name == "Amarillo sol" || option.name == "Durazno" || option.name == "Rosa pastel") {
                                        Color(0xFF1E1B24)
                                    } else {
                                        Color.White
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Brush thicknesses + Eraser + Undo + Clear all
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Herramientas del pincel",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrushThickness.entries.forEach { thickness ->
                        FilterChip(
                            selected = !isEraser && brushThickness == thickness,
                            onClick = { onSelectThickness(thickness) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Brush,
                                    contentDescription = null,
                                    modifier = Modifier.size(
                                        when (thickness) {
                                            BrushThickness.FINE -> 14.dp
                                            BrushThickness.MEDIUM -> 18.dp
                                            BrushThickness.THICK -> 22.dp
                                        }
                                    )
                                )
                            },
                            label = { Text(thickness.label) }
                        )
                    }

                    FilterChip(
                        selected = isEraser,
                        onClick = onToggleEraser,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text("Goma de borrar") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onUndoStroke,
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Deshacer último trazo")
                    }

                    OutlinedButton(
                        onClick = onClearCanvas,
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = CoralSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Limpiar todo")
                    }
                }
            }
        }

        // Written note & Photo Picker (<350 KB)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = onNoteTextChange,
                    label = { Text("Dedicatoria o nota escrita (opcional)") },
                    placeholder = { Text("Escribe algo lindo para acompañar tu dibujo…") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("love_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onPickPhoto,
                        enabled = !isCompressingPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isCompressingPhoto) "Comprimiendo foto…"
                            else if (compressedPhoto == null) "Adjuntar foto (<150 KB)"
                            else "Cambiar foto (${compressedPhoto.byteCount / 1024} KB)"
                        )
                    }

                    if (compressedPhoto != null) {
                        IconButton(
                            onClick = onRemovePhoto,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Quitar foto",
                                tint = CoralSecondary
                            )
                        }
                    }
                }

                if (compressedPhoto != null) {
                    Image(
                        bitmap = compressedPhoto.previewBitmap.asImageBitmap(),
                        contentDescription = "Vista previa de la foto seleccionada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
            }
        }

        // Send card button + inline error banner
        item {
            val hasContent = strokes.isNotEmpty() || noteText.isNotBlank() || compressedPhoto != null
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!sendErrorText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoralSecondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = sendErrorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
                if (firebaseUserUid == null) {
                    Text(
                        text = "Conecta tu cuenta de Google arriba para poder enviar tarjetas al buzón.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onSend,
                    enabled = firebaseUserUid != null && hasContent && !isSending && !isCompressingPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("send_love_card_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralSecondary,
                        contentColor = Color(0xFF2B0B0B)
                    )
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Enviando al buzón…")
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar al Rincón N & K 💌")
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun NewLoveCardSurpriseDialog(
    card: LoveCard,
    onSaveToMemories: (String?) -> Unit,
    onDismiss: () -> Unit,
    onOpenFullWall: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSavingToAlbum by remember { mutableStateOf(false) }

    val drawingBitmap = rememberDecodedBase64Image(card.drawingBase64)
    val photoBitmap = rememberDecodedBase64Image(card.photoBase64)
    val dateLabel = remember(card.createdAt) {
        LoveCornerImageUtils.formatCardTimestamp(card.createdAt)
    }

    val cardShape = RoundedCornerShape(28.dp)
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            LetterLavenderGlow,
            LetterCardBase,
            LetterRoseGlow
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            LavenderPrimary.copy(alpha = 0.85f),
            CoralSecondary.copy(alpha = 0.85f)
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB809060E))
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            SurpriseFloatingHeartsOverlay(modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 780.dp)
                    .clip(cardShape)
                    .background(brush = gradientBrush)
                    .border(width = 1.6.dp, brush = borderBrush, shape = cardShape)
                    .testTag("new_love_card_surprise_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CoralSecondary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = CoralSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Rincón N & K",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFF7F0FB)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_love_surprise_top_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Cerrar",
                                tint = Color(0xFFF7F0FB)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "💌 ¡Tienes una sorpresa nueva!",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFF7F0FB)
                        )
                        Text(
                            text = "${card.senderLabel} · $dateLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = LetterSignatureGoldCoral
                        )
                    }

                    if (drawingBitmap != null) {
                        Image(
                            bitmap = drawingBitmap,
                            contentDescription = "Dibujo hecho a mano de ${card.senderLabel}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 420.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = LavenderPrimary.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                        )
                    }

                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap,
                            contentDescription = "Foto especial de ${card.senderLabel}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 420.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    width = 1.2.dp,
                                    color = CoralSecondary.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                        )
                    }

                    val note = card.noteText?.trim().orEmpty()
                    if (note.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0x33FFFFFF),
                            border = BorderStroke(1.dp, LavenderPrimary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 17.sp,
                                    lineHeight = 25.sp
                                ),
                                color = Color(0xFFFDF8FF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSavingToAlbum) return@Button
                            isSavingToAlbum = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    LoveCornerImageUtils.saveLoveCardAsImage(context, card)
                                }
                                isSavingToAlbum = false
                                val feedback = res.getOrElse {
                                    "❤️ Guardado en mi Álbum 💜"
                                }
                                onSaveToMemories(feedback)
                            }
                        },
                        enabled = !isSavingToAlbum,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("save_love_surprise_to_memories_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralSecondary,
                            contentColor = Color(0xFF2B0B0B)
                        )
                    ) {
                        if (isSavingToAlbum) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF2B0B0B)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Guardando…")
                        } else {
                            Text(
                                text = "❤️ Guardar en mi Álbum",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("close_love_surprise_dialog_button"),
                            border = BorderStroke(1.dp, LavenderPrimary.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "Cerrar",
                                color = Color(0xFFF7F0FB)
                            )
                        }

                        TextButton(
                            onClick = onOpenFullWall,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Ver buzón completo",
                                color = LavenderPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurpriseFloatingHeartsOverlay(modifier: Modifier = Modifier) {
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

    val particles = remember {
        listOf(
            Triple(0.10f, 0.85f, true),
            Triple(0.24f, 0.45f, false),
            Triple(0.38f, 0.92f, true),
            Triple(0.58f, 0.25f, false),
            Triple(0.75f, 0.78f, true),
            Triple(0.90f, 0.55f, false)
        )
    }
    val progress = if (isLifecycleStarted) {
        val transition = rememberInfiniteTransition(label = "surprise_hearts")
        val animProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "surprise_hearts_progress"
        )
        animProgress
    } else {
        0f
    }

    val heartPath = remember { Path() }

    Canvas(modifier = modifier.graphicsLayer { }) {
        particles.forEachIndexed { idx, (xFrac, startY, isLav) ->
            val speed = 0.85f + idx * 0.1f
            val rawY = (startY - progress * speed) % 1f
            val wrappedY = if (rawY < 0f) rawY + 1f else rawY
            val sway = kotlin.math.sin((progress * 2f * Math.PI + idx).toDouble()).toFloat() * 14.dp.toPx()
            val cx = xFrac * size.width + sway
            val cy = wrappedY * size.height
            val heartSize = (16f + (idx % 3) * 4f).dp.toPx()
            val half = heartSize / 2f
            val color = (if (isLav) LavenderPrimary else CoralSecondary).copy(alpha = 0.42f)

            heartPath.reset()
            heartPath.moveTo(cx, cy + half * 0.75f)
            heartPath.cubicTo(
                cx - heartSize * 0.65f, cy + half * 0.15f,
                cx - heartSize * 0.55f, cy - half * 0.65f,
                cx, cy - half * 0.2f
            )
            heartPath.cubicTo(
                cx + heartSize * 0.55f, cy - half * 0.65f,
                cx + heartSize * 0.65f, cy + half * 0.15f,
                cx, cy + half * 0.75f
            )
            heartPath.close()
            drawPath(path = heartPath, color = color)
        }
    }
}
