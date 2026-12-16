package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.reminders.LoveCornerSyncService
import com.example.ui.EndoCareUiState
import com.example.ui.EndoCareViewModel
import com.example.ui.screens.AppUpdateDialog
import com.example.ui.screens.CycleScreen
import com.example.ui.screens.EndoSplashScreen
import com.example.ui.screens.HardDayModeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.LoveCornerScreen
import com.example.ui.screens.NewLoveCardSurpriseDialog
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.ReliefScreen
import com.example.ui.screens.ReportAndPrivacyScreen
import com.example.ui.screens.RomanticSurpriseScreen
import com.example.ui.screens.SPLASH_DISPLAY_DURATION_MS
import com.example.ui.screens.SymptomsScreen
import com.example.ui.theme.EndoCareTheme
import kotlinx.coroutines.delay

private enum class EndoRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CYCLE("cycle", "Ciclo", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    SYMPTOMS("symptoms", "Síntomas", Icons.Rounded.Healing, Icons.Outlined.Healing),
    NUTRITION("nutrition", "Nutrición", Icons.Rounded.Spa, Icons.Outlined.Spa),
    RELIEF("relief", "Alivio", Icons.Rounded.MedicalServices, Icons.Outlined.MedicalServices),
    REPORT("report", "Reporte", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
}

class MainActivity : FragmentActivity() {

    private var pendingShortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Required before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)
        pendingShortcutAction = extractShortcutAction(intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: EndoCareViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(SPLASH_DISPLAY_DURATION_MS)
                showSplash = false
            }

            EndoCareTheme(themePreference = uiState.settings.themePreference) {
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 420),
                    label = "splash_to_main_transition"
                ) { isSplashVisible ->
                    if (isSplashVisible) {
                        EndoSplashScreen()
                    } else {
                        EndoCareAppRoot(
                            uiState = uiState,
                            viewModel = viewModel,
                            pendingShortcutAction = pendingShortcutAction,
                            onConsumeShortcut = { pendingShortcutAction = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractShortcutAction(intent)?.let { action ->
            pendingShortcutAction = action
        }
    }

    companion object {
        const val ACTION_LOG_PAIN_TODAY = "com.example.action.LOG_PAIN_TODAY"
        const val ACTION_HARD_DAY_MODE = "com.example.action.HARD_DAY_MODE"
        const val ACTION_OPEN_LOVE_CORNER = "com.example.action.OPEN_LOVE_CORNER"

        fun extractShortcutAction(intent: Intent?): String? {
            return when (intent?.action) {
                ACTION_LOG_PAIN_TODAY, ACTION_HARD_DAY_MODE, ACTION_OPEN_LOVE_CORNER -> intent.action
                else -> null
            }
        }
    }
}

@Composable
private fun EndoCareAppRoot(
    uiState: EndoCareUiState,
    viewModel: EndoCareViewModel,
    pendingShortcutAction: String? = null,
    onConsumeShortcut: () -> Unit = {}
) {
    val canHandleShortcut = !uiState.isLoading &&
        (!uiState.settings.isSecurityConfigured || uiState.isUnlocked)
    val rootContext = LocalContext.current
    var hasPromptedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(canHandleShortcut) {
        if (canHandleShortcut &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPromptedNotificationPermission
        ) {
            val granted = ContextCompat.checkSelfPermission(
                rootContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                hasPromptedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.ensureRootSurpriseObserverStarted()
    }

    LaunchedEffect(pendingShortcutAction, canHandleShortcut) {
        if (!canHandleShortcut) return@LaunchedEffect
        when (pendingShortcutAction) {
            MainActivity.ACTION_HARD_DAY_MODE -> {
                viewModel.openHardDayMode()
                onConsumeShortcut()
            }
            MainActivity.ACTION_OPEN_LOVE_CORNER -> {
                viewModel.openLoveCorner(senderMode = false)
                onConsumeShortcut()
            }
        }
    }

    if (uiState.showLoveCorner) {
        LoveCornerScreen(
            wallState = uiState.loveCornerWallState,
            isSenderMode = uiState.isLoveCornerSenderMode,
            firebaseUserUid = uiState.firebaseUserUid,
            isSending = uiState.isSendingLoveCard,
            favoriteCardIds = uiState.favoriteLoveCardIds,
            sendingQuickMoodId = uiState.sendingQuickMoodId,
            lastQuickMoodConfirmation = uiState.lastQuickMoodConfirmation,
            onClose = viewModel::closeLoveCorner,
            onUnlockSenderMode = viewModel::unlockLoveCornerSenderMode,
            onExitSenderMode = viewModel::exitLoveCornerSenderMode,
            onSendLoveCard = { sender, theme, note, drawing, photo, onSuccess, onError ->
                viewModel.sendLoveCard(
                    senderLabel = sender,
                    canvasTheme = theme,
                    noteText = note,
                    drawingBase64 = drawing,
                    photoBase64 = photo,
                    onSuccess = onSuccess,
                    onError = onError
                )
            },
            onDeleteLoveCard = viewModel::deleteLoveCard,
            onRetrySync = viewModel::retryLoveCornerSync,
            onToggleFavoriteCard = viewModel::toggleFavoriteLoveCard,
            onSelectQuickMood = viewModel::sendQuickMoodAlert
        )
        return
    }

    if (uiState.showRomanticSurprise) {
        RomanticSurpriseScreen(
            onClose = viewModel::closeRomanticSurprise,
            onOpenLoveCorner = { viewModel.openLoveCorner(senderMode = false) }
        )
        return
    }

    if (uiState.showHardDayMode) {
        HardDayModeScreen(
            onClose = viewModel::closeHardDayMode
        )
        return
    }

    if (!uiState.isLoading && uiState.settings.isSecurityConfigured && !uiState.isUnlocked) {
        LockScreen(
            settings = uiState.settings,
            pinError = uiState.pinError,
            onVerifyPin = viewModel::verifyPinAndUnlock,
            onBiometricSuccess = viewModel::unlockWithBiometrics,
            onClearError = viewModel::clearPinError
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: EndoRoute.CYCLE.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingShortcutAction, canHandleShortcut) {
        if (canHandleShortcut && pendingShortcutAction == MainActivity.ACTION_LOG_PAIN_TODAY) {
            viewModel.jumpToToday()
            navigateTo(EndoRoute.SYMPTOMS.route)
            onConsumeShortcut()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        EndoRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        EndoRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = EndoRoute.CYCLE.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(EndoRoute.CYCLE.route) {
                            CycleScreen(
                                uiState = uiState,
                                onSelectDate = viewModel::selectDate,
                                onChangeMonth = viewModel::changeVisibleMonth,
                                onJumpToToday = viewModel::jumpToToday,
                                onTogglePeriodStart = viewModel::togglePeriodStart,
                                onTogglePeriodEnd = viewModel::togglePeriodEnd,
                                onSetFlowIntensity = viewModel::setFlowIntensity,
                                onNotesChange = viewModel::setNotes,
                                onOpenSymptomsTab = { navigateTo(EndoRoute.SYMPTOMS.route) },
                                onOpenHardDayMode = viewModel::openHardDayMode,
                                onSubmitSpecialCode = viewModel::submitSpecialCode,
                                onOpenLoveCorner = { viewModel.openLoveCorner(senderMode = false) },
                                onSelectQuickMood = viewModel::sendQuickMoodAlert,
                                onConfirmSendCalmDayNotice = viewModel::sendCalmDayNotice
                            )
                        }
                        composable(EndoRoute.SYMPTOMS.route) {
                            SymptomsScreen(
                                uiState = uiState,
                                onSelectDate = viewModel::selectDate,
                                onSetPainLevel = viewModel::setPainLevel,
                                onTogglePainLocation = viewModel::togglePainLocation,
                                onSetEndoBelly = viewModel::setEndoBelly,
                                onSetFatigueLevel = viewModel::setFatigueLevel,
                                onToggleMood = viewModel::toggleMood,
                                onAdjustWater = viewModel::adjustWaterGlasses,
                                onAdjustInfusions = viewModel::adjustCalmingInfusions,
                                onSetSleepQuality = viewModel::setSleepQuality,
                                onSetEnergyLevel = viewModel::setEnergyLevel,
                                onRequestWellnessGuidance = viewModel::requestTodayWellnessGuidance,
                                onResetWellnessGuidance = viewModel::resetWellnessGuidance
                            )
                        }
                        composable(EndoRoute.NUTRITION.route) {
                            NutritionScreen(
                                uiState = uiState,
                                onSelectDate = viewModel::selectDate,
                                onAddFoodLog = viewModel::addFoodLog,
                                onRemoveFoodLog = viewModel::removeFoodLog,
                                onGenerateAiRecipe = viewModel::generateAntiInflammatoryRecipe,
                                onResetAiRecipe = viewModel::resetAiRecipe
                            )
                        }
                        composable(EndoRoute.RELIEF.route) {
                            ReliefScreen(
                                uiState = uiState,
                                onSelectDate = viewModel::selectDate,
                                onAddMedication = viewModel::addMedication,
                                onRemoveMedication = viewModel::removeMedication,
                                onAddReminder = viewModel::addGentleReminder,
                                onToggleReminder = viewModel::toggleReminder,
                                onDeleteReminder = viewModel::deleteReminder,
                                onOpenHardDayMode = viewModel::openHardDayMode
                            )
                        }
                        composable(EndoRoute.REPORT.route) {
                            ReportAndPrivacyScreen(
                                uiState = uiState,
                                onAddAppointment = viewModel::addAppointment,
                                onToggleAppointmentReminder = viewModel::toggleAppointmentReminder,
                                onDeleteAppointment = viewModel::deleteAppointment,
                                onVerifyVaultPin = viewModel::verifyVaultPin,
                                onAddMedicalDocument = viewModel::addMedicalDocument,
                                onDeleteMedicalDocument = viewModel::deleteMedicalDocument,
                                onExportBackupJson = viewModel::exportFullBackupJson,
                                onRestoreBackup = viewModel::restoreFullBackup,
                                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                onOpenUpdateDialog = viewModel::openUpdateDialog,
                                onSetTheme = viewModel::setThemePreference,
                                onUpdatePatientAlias = viewModel::updatePatientAlias,
                                onSavePin = viewModel::savePin,
                                onRemovePin = viewModel::removePin,
                                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                onLockNow = viewModel::lockNow,
                                onEraseAllData = viewModel::eraseAllLocalData
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingUpdate = uiState.availableUpdate
    if (uiState.showUpdateDialog && pendingUpdate != null) {
        AppUpdateDialog(
            release = pendingUpdate,
            currentVersion = uiState.effectiveAppVersion,
            downloadState = uiState.apkDownloadState,
            onDismiss = viewModel::dismissUpdateDialog,
            onStartDownload = viewModel::startApkUpdateDownload,
            onRecheckPermissionAndInstall = viewModel::recheckInstallPermissionAndInstall,
            onResetError = viewModel::resetApkDownloadState
        )
    }

    val surpriseCard = uiState.unseenSurpriseCard
    if (surpriseCard != null && !uiState.showUpdateDialog) {
        NewLoveCardSurpriseDialog(
            card = surpriseCard,
            onSaveToMemories = { feedback ->
                viewModel.saveSurpriseCardToMemories(surpriseCard, feedback)
            },
            onDismiss = { viewModel.dismissSurpriseCard(surpriseCard) },
            onOpenFullWall = { viewModel.openLoveCornerFromSurprise(surpriseCard) }
        )
    }

    var showBatteryOptDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(canHandleShortcut, uiState.batteryOptPromptShown) {
        if (canHandleShortcut &&
            !uiState.batteryOptPromptShown &&
            !LoveCornerSyncService.isIgnoringBatteryOptimizations(rootContext)
        ) {
            showBatteryOptDialog = true
        }
    }

    if (showBatteryOptDialog && !uiState.showUpdateDialog && surpriseCard == null) {
        AlertDialog(
            onDismissRequest = {
                showBatteryOptDialog = false
                viewModel.markBatteryOptPromptShown()
            },
            title = { Text("Alertas instantáneas de Rincón N & K 💌") },
            text = {
                Text(
                    "Para que los avisos de estado y notas nuevas lleguen al instante incluso con EndoCare cerrada, permite que funcione sin optimización de batería."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBatteryOptDialog = false
                        viewModel.markBatteryOptPromptShown()
                        runCatching {
                            rootContext.startActivity(
                                LoveCornerSyncService.createRequestIgnoreBatteryOptimizationsIntent(rootContext)
                            )
                        }
                    },
                    modifier = Modifier.testTag("confirm_ignore_battery_opt_button")
                ) {
                    Text("Permitir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBatteryOptDialog = false
                        viewModel.markBatteryOptPromptShown()
                    }
                ) {
                    Text("Más tarde")
                }
            }
        )
    }
}
