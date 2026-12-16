package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRecipeGenerator
import com.example.ai.AiRecipeUiState
import com.example.ai.WellnessAiAssistant
import com.example.ai.WellnessAiUiState
import com.example.data.BackupPayload
import com.example.data.EndoCareRepository
import com.example.data.LoveCornerRepository
import com.example.data.MedicalVaultStorage
import com.example.domain.ClinicalReportData
import com.example.domain.ConsultationQuestionsEngine
import com.example.domain.CycleAnalyticsEngine
import com.example.domain.CycleInsights
import com.example.domain.FoodTriggerInsight
import com.example.domain.MonthlyPainStat
import com.example.domain.NutritionCatalog
import com.example.domain.PersonalPatternsEngine
import com.example.domain.PersonalPatternsReport
import com.example.domain.WeeklySymptomTrend
import com.example.model.AppSettings
import com.example.model.DailyLog
import com.example.model.DigestiveReaction
import com.example.model.EndoBellyLevel
import com.example.model.EndoDate
import com.example.model.FlowIntensity
import com.example.model.FoodLogEntry
import com.example.model.MealTime
import com.example.model.MedicalAppointment
import com.example.model.MedicalDocumentCategory
import com.example.model.MedicalDocumentEntry
import com.example.model.MedicationEntry
import com.example.model.MedicationReminder
import com.example.model.MoodState
import com.example.model.PainLocation
import com.example.model.ReliefLevel
import com.example.model.ReminderCategory
import com.example.model.ThemePreference
import com.example.BuildConfig
import com.example.model.CanvasBackgroundTheme
import com.example.model.DEFAULT_GITHUB_REPO
import com.example.model.LOVE_CARD_TYPE_MOOD_ALERT
import com.example.model.LoveCard
import com.example.model.QuickMoodAlert
import com.example.reminders.LoveCornerNotificationHelper
import com.example.reminders.LoveCornerSyncService
import com.example.reminders.ReminderScheduler
import com.example.ui.screens.buildCalmDayCardSpec
import com.example.ui.screens.isRomanticSecretCode
import com.example.ui.screens.isSenderMasterCode
import com.example.update.ApkDownloadState
import com.example.update.GitHubReleaseInfo
import com.example.update.GitHubUpdateManager
import com.example.widget.LoveCornerGlanceWidget
import com.example.widget.LoveCornerWidgetStorage
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface LoveCornerWallUiState {
    data object Loading : LoveCornerWallUiState
    data class Success(
        val cards: List<LoveCard>,
        val isFromCache: Boolean = false,
        val hasPendingWrites: Boolean = false
    ) : LoveCornerWallUiState
    data class Error(val message: String) : LoveCornerWallUiState
}

data class EndoCareUiState(
    val isLoading: Boolean = true,
    val today: EndoDate = EndoDate.today(),
    val selectedDate: EndoDate = EndoDate.today(),
    val visibleMonth: EndoDate = EndoDate.today().firstDayOfMonth(),
    val dailyLogs: Map<String, DailyLog> = emptyMap(),
    val reminders: List<MedicationReminder> = emptyList(),
    val appointments: List<MedicalAppointment> = emptyList(),
    val medicalDocuments: List<MedicalDocumentEntry> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val isUnlocked: Boolean = false,
    val lockInitialized: Boolean = false,
    val pinError: String? = null,
    val statusMessage: String? = null,
    val wellnessAiState: WellnessAiUiState = WellnessAiUiState.Idle,
    val aiRecipeState: AiRecipeUiState = AiRecipeUiState.Idle,
    val showRomanticSurprise: Boolean = false,
    val showHardDayMode: Boolean = false,
    val availableUpdate: GitHubReleaseInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val updateFeedback: String? = null,
    val apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    val showLoveCorner: Boolean = false,
    val isLoveCornerSenderMode: Boolean = false,
    val firebaseUserUid: String? = null,
    val isSendingLoveCard: Boolean = false,
    val loveCornerWallState: LoveCornerWallUiState = LoveCornerWallUiState.Loading,
    val unseenSurpriseCard: LoveCard? = null,
    val favoriteLoveCardIds: Set<String> = emptySet(),
    val sendingQuickMoodId: String? = null,
    val lastQuickMoodConfirmation: String? = null,
    val batteryOptPromptShown: Boolean = false
) {
    val effectiveAppVersion: String
        get() = GitHubUpdateManager.effectiveInstalledVersion(
            currentVersionName = BuildConfig.VERSION_NAME,
            savedInstalledVersion = settings.lastInstalledVersion
        )

    val selectedLog: DailyLog
        get() = dailyLogs[selectedDate.isoString] ?: DailyLog(dateIso = selectedDate.isoString)

    val todayLog: DailyLog
        get() = dailyLogs[today.isoString] ?: DailyLog(dateIso = today.isoString)

    val cycleInsights: CycleInsights
        get() = CycleAnalyticsEngine.computeCycleInsights(dailyLogs, today)

    val monthlyPainStats: List<MonthlyPainStat>
        get() = CycleAnalyticsEngine.computeMonthlyPainStats(dailyLogs, today, monthsCount = 6)

    val threeMonthReport: ClinicalReportData
        get() = CycleAnalyticsEngine.buildThreeMonthClinicalReport(
            logs = dailyLogs,
            patientAlias = settings.patientAlias,
            today = today
        )

    val foodTriggerInsights: List<FoodTriggerInsight>
        get() = NutritionCatalog.extractTriggerInsights(dailyLogs)

    val consultationQuestions: List<String>
        get() = ConsultationQuestionsEngine.generateQuestions(dailyLogs, today)

    val weeklySymptomTrend: WeeklySymptomTrend
        get() = CycleAnalyticsEngine.computeWeeklySymptomTrend(dailyLogs, selectedDate)

    val personalPatterns: PersonalPatternsReport
        get() = PersonalPatternsEngine.analyze(dailyLogs)
}

class EndoCareViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EndoCareRepository(application.applicationContext)
    private val loveCornerRepository by lazy { LoveCornerRepository(application.applicationContext) }
    private val wellnessAiAssistant by lazy { WellnessAiAssistant() }
    private val aiRecipeGenerator by lazy { AiRecipeGenerator() }

    private val selectedDateFlow = MutableStateFlow(EndoDate.today())
    private val visibleMonthFlow = MutableStateFlow(EndoDate.today().firstDayOfMonth())
    private val isUnlockedFlow = MutableStateFlow(false)
    private val lockInitializedFlow = MutableStateFlow(false)
    private val pinErrorFlow = MutableStateFlow<String?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val wellnessAiStateFlow = MutableStateFlow<WellnessAiUiState>(WellnessAiUiState.Idle)
    private val aiRecipeStateFlow = MutableStateFlow<AiRecipeUiState>(AiRecipeUiState.Idle)
    private val showRomanticSurpriseFlow = MutableStateFlow(false)
    private val showHardDayModeFlow = MutableStateFlow(false)
    private val showLoveCornerFlow = MutableStateFlow(false)
    private val isLoveCornerSenderModeFlow = MutableStateFlow(false)
    private val firebaseUserUidFlow = MutableStateFlow<String?>(null)
    private val isSendingLoveCardFlow = MutableStateFlow(false)
    private val loveCornerWallStateFlow = MutableStateFlow<LoveCornerWallUiState>(LoveCornerWallUiState.Loading)
    private val pendingSurpriseCardFlow = MutableStateFlow<LoveCard?>(null)
    private val loveCornerRetryTriggerFlow = MutableStateFlow(0)
    private val sendingQuickMoodIdFlow = MutableStateFlow<String?>(null)
    private val lastQuickMoodConfirmationFlow = MutableStateFlow<String?>(null)

    private var aiJob: Job? = null
    private var aiRecipeJob: Job? = null
    private var updateCheckJob: Job? = null
    private var apkDownloadJob: Job? = null
    private var checkedOnLaunch = false
    private var rootSurpriseObserverStarted = false

    private data class UpdateUiState(
        val availableUpdate: GitHubReleaseInfo? = null,
        val showUpdateDialog: Boolean = false,
        val isCheckingUpdates: Boolean = false,
        val updateFeedback: String? = null,
        val apkDownloadState: ApkDownloadState = ApkDownloadState.Idle
    )

    private val updateUiFlow = MutableStateFlow(UpdateUiState())

    private data class LoveCornerUiBundle(
        val showLoveCorner: Boolean,
        val isSenderMode: Boolean,
        val firebaseUserUid: String?,
        val isSending: Boolean,
        val wallState: LoveCornerWallUiState,
        val unseenSurpriseCard: LoveCard?,
        val favoriteCardIds: Set<String>,
        val sendingQuickMoodId: String?,
        val lastQuickMoodConfirmation: String?,
        val batteryOptPromptShown: Boolean
    )

    private val loveCornerUiFlow = combine(
        showLoveCornerFlow,
        isLoveCornerSenderModeFlow,
        firebaseUserUidFlow,
        isSendingLoveCardFlow,
        loveCornerWallStateFlow,
        pendingSurpriseCardFlow,
        repository.favoriteLoveCardIdsFlow,
        sendingQuickMoodIdFlow,
        lastQuickMoodConfirmationFlow,
        repository.batteryOptPromptShownFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        LoveCornerUiBundle(
            showLoveCorner = values[0] as Boolean,
            isSenderMode = values[1] as Boolean,
            firebaseUserUid = values[2] as String?,
            isSending = values[3] as Boolean,
            wallState = values[4] as LoveCornerWallUiState,
            unseenSurpriseCard = values[5] as LoveCard?,
            favoriteCardIds = values[6] as Set<String>,
            sendingQuickMoodId = values[7] as String?,
            lastQuickMoodConfirmation = values[8] as String?,
            batteryOptPromptShown = values[9] as Boolean
        )
    }

    private data class NavLockState(
        val selectedDate: EndoDate,
        val visibleMonth: EndoDate,
        val isUnlocked: Boolean,
        val lockInitialized: Boolean,
        val pinError: String?,
        val statusMessage: String?,
        val wellnessAiState: WellnessAiUiState,
        val aiRecipeState: AiRecipeUiState,
        val showRomanticSurprise: Boolean,
        val showHardDayMode: Boolean
    )

    private val localUiFlow = combine(
        selectedDateFlow,
        visibleMonthFlow,
        isUnlockedFlow,
        lockInitializedFlow,
        pinErrorFlow,
        statusMessageFlow,
        wellnessAiStateFlow,
        aiRecipeStateFlow,
        showRomanticSurpriseFlow,
        showHardDayModeFlow
    ) { values ->
        NavLockState(
            selectedDate = values[0] as EndoDate,
            visibleMonth = values[1] as EndoDate,
            isUnlocked = values[2] as Boolean,
            lockInitialized = values[3] as Boolean,
            pinError = values[4] as String?,
            statusMessage = values[5] as String?,
            wellnessAiState = values[6] as WellnessAiUiState,
            aiRecipeState = values[7] as AiRecipeUiState,
            showRomanticSurprise = values[8] as Boolean,
            showHardDayMode = values[9] as Boolean
        )
    }

    private val repoMedicalFlow = combine(
        repository.remindersFlow,
        repository.appointmentsFlow,
        repository.medicalDocumentsFlow
    ) { reminders, appointments, docs ->
        Triple(
            reminders,
            appointments.sortedWith(compareBy({ it.dateIso }, { it.hour }, { it.minute })),
            docs.sortedByDescending { it.dateIso }
        )
    }

    private val combinedStateSources = combine(
        repository.dailyLogsFlow,
        repoMedicalFlow,
        repository.settingsFlow,
        localUiFlow,
        updateUiFlow
    ) { logs, medicalData, settings, navLock, updateUi ->
        val unlocked = if (!navLock.lockInitialized) {
            !settings.isSecurityConfigured
        } else {
            navLock.isUnlocked
        }
        EndoCareUiState(
            isLoading = false,
            today = EndoDate.today(),
            selectedDate = navLock.selectedDate,
            visibleMonth = navLock.visibleMonth,
            dailyLogs = logs,
            reminders = medicalData.first,
            appointments = medicalData.second,
            medicalDocuments = medicalData.third,
            settings = settings,
            isUnlocked = unlocked,
            lockInitialized = true,
            pinError = navLock.pinError,
            statusMessage = navLock.statusMessage,
            wellnessAiState = navLock.wellnessAiState,
            aiRecipeState = navLock.aiRecipeState,
            showRomanticSurprise = navLock.showRomanticSurprise,
            showHardDayMode = navLock.showHardDayMode,
            availableUpdate = updateUi.availableUpdate,
            showUpdateDialog = updateUi.showUpdateDialog,
            isCheckingUpdates = updateUi.isCheckingUpdates,
            updateFeedback = updateUi.updateFeedback,
            apkDownloadState = updateUi.apkDownloadState
        )
    }

    val uiState: StateFlow<EndoCareUiState> = combine(
        combinedStateSources,
        loveCornerUiFlow
    ) { baseState, loveUi ->
        baseState.copy(
            showLoveCorner = loveUi.showLoveCorner,
            isLoveCornerSenderMode = loveUi.isSenderMode,
            firebaseUserUid = loveUi.firebaseUserUid,
            isSendingLoveCard = loveUi.isSending,
            loveCornerWallState = loveUi.wallState,
            unseenSurpriseCard = loveUi.unseenSurpriseCard,
            favoriteLoveCardIds = loveUi.favoriteCardIds,
            sendingQuickMoodId = loveUi.sendingQuickMoodId,
            lastQuickMoodConfirmation = loveUi.lastQuickMoodConfirmation,
            batteryOptPromptShown = loveUi.batteryOptPromptShown
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EndoCareUiState()
    )

    init {
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            isUnlockedFlow.value = !settings.isSecurityConfigured
            lockInitializedFlow.value = true

            if (settings.lastInstalledVersion.isBlank() ||
                GitHubUpdateManager.compareVersions(BuildConfig.VERSION_NAME, settings.lastInstalledVersion) > 0
            ) {
                repository.updateSettings {
                    it.copy(lastInstalledVersion = BuildConfig.VERSION_NAME)
                }
            }

            checkForUpdates(manual = false)
            LoveCornerNotificationHelper.ensureNotificationChannel(getApplication())
            LoveCornerNotificationHelper.schedulePeriodicCheck(getApplication())
            LoveCornerNotificationHelper.scheduleOneMinuteCheck(getApplication(), immediate = true)
            LoveCornerSyncService.startSafely(getApplication())
            startLoveCornerSyncObserver()
        }
    }

    fun ensureRootSurpriseObserverStarted() {
        if (rootSurpriseObserverStarted) return
        rootSurpriseObserverStarted = true
        viewModelScope.launch {
            val firebaseReady = runCatching {
                val appContext = getApplication<Application>().applicationContext
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    FirebaseApp.initializeApp(appContext)
                }
                true
            }.getOrDefault(false)

            if (!firebaseReady) return@launch

            runCatching {
                loveCornerRetryTriggerFlow.collectLatest {
                    try {
                        loveCornerRepository.observeLatestCard().collect { latestCard ->
                            if (latestCard == null || latestCard.id.isBlank()) {
                                pendingSurpriseCardFlow.value = null
                                return@collect
                            }
                            val cardMillis = latestCard.effectiveTimestamp?.toDate()?.time
                                ?: System.currentTimeMillis()
                            LoveCornerWidgetStorage.saveLatestCardSnapshot(getApplication(), latestCard)
                            LoveCornerGlanceWidget.refreshAll(getApplication())
                            if (showLoveCornerFlow.value) {
                                pendingSurpriseCardFlow.value = null
                                repository.markLoveCardMessageSeen(latestCard.id, cardMillis)
                            } else {
                                val unseen = repository.findLatestUnseenCardByMessageId(latestCard)
                                pendingSurpriseCardFlow.value = unseen
                                if (unseen != null &&
                                    repository.shouldNotifyForLoveCard(unseen.id, cardMillis)
                                ) {
                                    LoveCornerNotificationHelper.showIncomingLoveCardNotification(
                                        getApplication(),
                                        unseen
                                    )
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("EndoCareViewModel", "Aviso observando último mensaje: ${e.message}")
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startLoveCornerSyncObserver() {
        viewModelScope.launch {
            val firebaseReady = runCatching {
                val appContext = getApplication<Application>().applicationContext
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    FirebaseApp.initializeApp(appContext)
                }
                true
            }.getOrDefault(false)

            if (!firebaseReady) return@launch

            runCatching {
                loveCornerRetryTriggerFlow.collectLatest {
                    if (loveCornerWallStateFlow.value !is LoveCornerWallUiState.Success) {
                        loveCornerWallStateFlow.value = LoveCornerWallUiState.Loading
                    }
                    loveCornerRepository.ensureNetworkEnabled()
                    try {
                        loveCornerRepository.observeCards().collect { wallSnapshot ->
                            loveCornerWallStateFlow.value = LoveCornerWallUiState.Success(
                                cards = wallSnapshot.cards,
                                isFromCache = wallSnapshot.isFromCache,
                                hasPendingWrites = wallSnapshot.hasPendingWrites
                            )
                            val newestCard = wallSnapshot.cards.firstOrNull { it.id.isNotBlank() }
                            if (newestCard != null) {
                                LoveCornerWidgetStorage.saveLatestCardSnapshot(getApplication(), newestCard)
                                LoveCornerGlanceWidget.refreshAll(getApplication())
                            }
                            if (showLoveCornerFlow.value) {
                                markLoveCardsSeenIfOpen(wallSnapshot.cards)
                            } else if (newestCard != null) {
                                val cardMillis = newestCard.effectiveTimestamp?.toDate()?.time
                                    ?: System.currentTimeMillis()
                                if (repository.shouldNotifyForLoveCard(newestCard.id, cardMillis)) {
                                    LoveCornerNotificationHelper.showIncomingLoveCardNotification(
                                        getApplication(),
                                        newestCard
                                    )
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("EndoCareViewModel", "Aviso observando muro Rincón N & K: ${e.message}")
                    }
                }
            }
        }
    }

    private suspend fun markLoveCardsSeenIfOpen(cards: List<LoveCard>) {
        val latestCard = cards.firstOrNull()
        val latestMillis = cards.maxOfOrNull { it.effectiveTimestamp?.toDate()?.time ?: 0L } ?: 0L
        if (showLoveCornerFlow.value && (latestMillis > 0L || latestCard != null)) {
            pendingSurpriseCardFlow.value = null
            repository.markLoveCardsSeen(latestMillis, latestCard?.id)
        }
    }

    fun selectDate(date: EndoDate) {
        selectedDateFlow.value = date
        if (date.yearMonthKey() != visibleMonthFlow.value.yearMonthKey()) {
            visibleMonthFlow.value = date.firstDayOfMonth()
        }
    }

    fun changeVisibleMonth(deltaMonths: Int) {
        visibleMonthFlow.value = visibleMonthFlow.value.plusMonths(deltaMonths).firstDayOfMonth()
    }

    fun jumpToToday() {
        val today = EndoDate.today()
        selectedDateFlow.value = today
        visibleMonthFlow.value = today.firstDayOfMonth()
    }

    fun updateSelectedLog(transform: (DailyLog) -> DailyLog) {
        val current = uiState.value.selectedLog
        val updated = transform(current)
        viewModelScope.launch {
            repository.saveDailyLog(updated)
        }
    }

    fun togglePeriodStart() {
        updateSelectedLog { log ->
            val nextStart = !log.isPeriodStart
            val nextFlow = if (nextStart && log.flowIntensity == FlowIntensity.NONE) {
                FlowIntensity.MODERATE
            } else {
                log.flowIntensity
            }
            log.copy(
                isPeriodStart = nextStart,
                isPeriodEnd = if (nextStart) false else log.isPeriodEnd,
                flowIntensity = nextFlow
            )
        }
    }

    fun togglePeriodEnd() {
        updateSelectedLog { log ->
            val nextEnd = !log.isPeriodEnd
            val nextFlow = if (nextEnd && log.flowIntensity == FlowIntensity.NONE) {
                FlowIntensity.SPOTTING
            } else {
                log.flowIntensity
            }
            log.copy(
                isPeriodEnd = nextEnd,
                isPeriodStart = if (nextEnd) false else log.isPeriodStart,
                flowIntensity = nextFlow
            )
        }
    }

    fun setFlowIntensity(flow: FlowIntensity) {
        updateSelectedLog { log ->
            log.copy(
                flowIntensity = flow,
                isPeriodStart = if (flow == FlowIntensity.NONE) false else log.isPeriodStart,
                isPeriodEnd = if (flow == FlowIntensity.NONE) false else log.isPeriodEnd
            )
        }
    }

    fun setPainLevel(level: Int) {
        updateSelectedLog { it.copy(painLevel = level.coerceIn(0, 10)) }
    }

    fun togglePainLocation(location: PainLocation) {
        updateSelectedLog { log ->
            val next = if (location in log.painLocations) {
                log.painLocations - location
            } else {
                log.painLocations + location
            }
            log.copy(painLocations = next)
        }
    }

    fun setEndoBelly(level: EndoBellyLevel) {
        updateSelectedLog { it.copy(endoBelly = level) }
    }

    fun setFatigueLevel(level: Int) {
        updateSelectedLog { it.copy(fatigueLevel = level.coerceIn(0, 5)) }
    }

    fun toggleMood(mood: MoodState) {
        updateSelectedLog { log ->
            log.copy(mood = if (log.mood == mood) null else mood)
        }
    }

    fun adjustWaterGlasses(delta: Int) {
        updateSelectedLog { log ->
            log.copy(waterGlasses = (log.waterGlasses + delta).coerceIn(0, 30))
        }
    }

    fun adjustCalmingInfusions(delta: Int) {
        updateSelectedLog { log ->
            log.copy(calmingInfusions = (log.calmingInfusions + delta).coerceIn(0, 20))
        }
    }

    fun setSleepQuality(level: Int) {
        updateSelectedLog { log ->
            log.copy(sleepQuality = if (log.sleepQuality == level) 0 else level.coerceIn(1, 5))
        }
    }

    fun setEnergyLevel(level: Int) {
        updateSelectedLog { log ->
            log.copy(energyLevel = if (log.energyLevel == level) 0 else level.coerceIn(1, 5))
        }
    }

    fun setNotes(notes: String) {
        updateSelectedLog { it.copy(notes = notes) }
    }

    fun addMedication(
        name: String,
        doseOrNote: String,
        timeText: String,
        relief: ReliefLevel,
        isNonPharmacological: Boolean
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val dateIso = uiState.value.selectedDate.isoString
        val entry = MedicationEntry(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            doseOrNote = doseOrNote.trim(),
            timeText = timeText.trim(),
            relief = relief,
            isNonPharmacological = isNonPharmacological
        )
        viewModelScope.launch {
            repository.addMedicationToDate(dateIso, entry)
            statusMessageFlow.value = "Registro de alivio guardado"
        }
    }

    fun removeMedication(medicationId: String) {
        val dateIso = uiState.value.selectedDate.isoString
        viewModelScope.launch {
            repository.removeMedicationFromDate(dateIso, medicationId)
        }
    }

    fun addFoodLog(
        name: String,
        mealTime: MealTime,
        reaction: DigestiveReaction,
        note: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val dateIso = uiState.value.selectedDate.isoString
        val entry = FoodLogEntry(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            mealTime = mealTime,
            reaction = reaction,
            note = note.trim()
        )
        viewModelScope.launch {
            repository.addFoodLogToDate(dateIso, entry)
            statusMessageFlow.value = "Comida registrada localmente"
        }
    }

    fun removeFoodLog(foodId: String) {
        val dateIso = uiState.value.selectedDate.isoString
        viewModelScope.launch {
            repository.removeFoodLogFromDate(dateIso, foodId)
        }
    }

    fun addReminder(title: String, hour: Int, minute: Int) {
        addGentleReminder(
            title = title,
            hour = hour,
            minute = minute,
            intervalHours = 0,
            category = ReminderCategory.CUSTOM_DOSE
        )
    }

    fun addGentleReminder(
        title: String,
        hour: Int,
        minute: Int,
        intervalHours: Int,
        category: ReminderCategory
    ) {
        val cleanTitle = title.trim().ifEmpty { category.defaultTitle }
        val newReminder = MedicationReminder(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            enabled = true,
            intervalHours = intervalHours.coerceIn(0, 24),
            category = category
        )
        viewModelScope.launch {
            val nextList = uiState.value.reminders + newReminder
            repository.saveReminders(nextList)
            ReminderScheduler.syncAll(getApplication(), nextList)
            statusMessageFlow.value = if (newReminder.intervalHours > 0) {
                "Recordatorio amable cada ${newReminder.intervalHours}h activado"
            } else {
                "Recordatorio diario programado"
            }
        }
    }

    fun toggleReminder(reminderId: String) {
        viewModelScope.launch {
            val nextList = uiState.value.reminders.map {
                if (it.id == reminderId) it.copy(enabled = !it.enabled) else it
            }
            repository.saveReminders(nextList)
            ReminderScheduler.syncAll(getApplication(), nextList)
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            val nextList = uiState.value.reminders.filterNot { it.id == reminderId }
            repository.saveReminders(nextList)
            ReminderScheduler.cancelSingle(getApplication(), reminderId)
            ReminderScheduler.syncAll(getApplication(), nextList)
        }
    }

    fun addAppointment(
        title: String,
        dateIso: String,
        hour: Int,
        minute: Int,
        leadMinutes: Int,
        notes: String
    ) {
        val cleanTitle = title.trim().ifEmpty { "Consulta ginecológica" }
        val appt = MedicalAppointment(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            dateIso = dateIso,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            leadMinutes = leadMinutes,
            notes = notes.trim(),
            reminderEnabled = true
        )
        viewModelScope.launch {
            val nextList = uiState.value.appointments + appt
            repository.saveAppointments(nextList)
            ReminderScheduler.syncAllAppointments(getApplication(), nextList)
            statusMessageFlow.value = "Cita médica agendada con recordatorio"
        }
    }

    fun toggleAppointmentReminder(appointmentId: String) {
        viewModelScope.launch {
            val nextList = uiState.value.appointments.map {
                if (it.id == appointmentId) it.copy(reminderEnabled = !it.reminderEnabled) else it
            }
            repository.saveAppointments(nextList)
            ReminderScheduler.syncAllAppointments(getApplication(), nextList)
        }
    }

    fun deleteAppointment(appointmentId: String) {
        viewModelScope.launch {
            val nextList = uiState.value.appointments.filterNot { it.id == appointmentId }
            repository.saveAppointments(nextList)
            ReminderScheduler.cancelAppointment(getApplication(), appointmentId)
        }
    }

    fun addMedicalDocument(
        title: String,
        category: MedicalDocumentCategory,
        dateIso: String,
        sourceUri: Uri,
        notes: String
    ) {
        viewModelScope.launch {
            runCatching {
                val docId = UUID.randomUUID().toString()
                val (localFileName, mimeType) = withContext(Dispatchers.IO) {
                    MedicalVaultStorage.importDocumentFromUri(getApplication(), sourceUri, docId)
                }
                val entry = MedicalDocumentEntry(
                    id = docId,
                    title = title.trim().ifEmpty { category.label },
                    category = category,
                    dateIso = dateIso,
                    localFileName = localFileName,
                    mimeType = mimeType,
                    notes = notes.trim()
                )
                val nextList = (uiState.value.medicalDocuments + entry)
                    .sortedByDescending { it.dateIso }
                repository.saveMedicalDocuments(nextList)
            }.onSuccess {
                statusMessageFlow.value = "Estudio guardado en tu bóveda privada"
            }.onFailure { err ->
                statusMessageFlow.value = err.localizedMessage ?: "No se pudo adjuntar el documento"
            }
        }
    }

    fun deleteMedicalDocument(entry: MedicalDocumentEntry) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                MedicalVaultStorage.deleteLocalFile(getApplication(), entry.localFileName)
            }
            val nextList = uiState.value.medicalDocuments.filterNot { it.id == entry.id }
            repository.saveMedicalDocuments(nextList)
            statusMessageFlow.value = "Documento eliminado de la bóveda"
        }
    }

    fun verifyVaultPin(inputPin: String): Boolean {
        return EndoCareRepository.verifyPin(inputPin, uiState.value.settings.pinHash)
    }

    suspend fun exportFullBackupJson(): String =
        withContext(Dispatchers.IO) {
            repository.exportFullBackupJson(EndoDate.today().isoString)
        }

    fun restoreFullBackup(payload: BackupPayload) {
        viewModelScope.launch {
            repository.restoreFullBackup(payload)
            ReminderScheduler.syncAll(getApplication(), payload.reminders)
            ReminderScheduler.syncAllAppointments(getApplication(), payload.appointments)
            statusMessageFlow.value =
                "Historial restaurado (${payload.dailyLogs.size} días, ${payload.appointments.size} citas)"
        }
    }

    fun requestTodayWellnessGuidance() {
        aiJob?.cancel()
        val state = uiState.value
        val todaySnapshot = state.todayLog
        val patientName = state.settings.patientAlias.ifBlank { com.example.model.DEFAULT_PATIENT_NAME }
        aiJob = viewModelScope.launch {
            wellnessAiAssistant.streamTodayGuidance(todaySnapshot, patientName) { nextState ->
                wellnessAiStateFlow.value = nextState
            }
        }
    }

    fun resetWellnessGuidance() {
        aiJob?.cancel()
        wellnessAiStateFlow.value = WellnessAiUiState.Idle
    }

    fun generateAntiInflammatoryRecipe(ingredientsInput: String) {
        val clean = ingredientsInput.trim()
        if (clean.isEmpty()) return
        aiRecipeJob?.cancel()
        val state = uiState.value
        val today = state.todayLog
        val patientName = state.settings.patientAlias.ifBlank { com.example.model.DEFAULT_PATIENT_NAME }
        val symptomHint = buildList {
            if (today.painLevel >= 6) add("cólicos intensos")
            if (today.endoBelly != EndoBellyLevel.NONE) add("inflamación abdominal (${today.endoBelly.label})")
            if (today.fatigueLevel >= 4) add("fatiga alta")
        }.joinToString(", ").ifBlank { null }

        aiRecipeStateFlow.value = AiRecipeUiState.Loading
        aiRecipeJob = viewModelScope.launch {
            val result = aiRecipeGenerator.generateAntiInflammatoryRecipe(clean, symptomHint, patientName)
            aiRecipeStateFlow.value = result.fold(
                onSuccess = { AiRecipeUiState.Success(it) },
                onFailure = { AiRecipeUiState.Error(it.message ?: "No se pudo generar la receta.") }
            )
        }
    }

    fun resetAiRecipe() {
        aiRecipeJob?.cancel()
        aiRecipeStateFlow.value = AiRecipeUiState.Idle
    }

    fun openHardDayMode() {
        showHardDayModeFlow.value = true
    }

    fun closeHardDayMode() {
        showHardDayModeFlow.value = false
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(theme)
        }
    }

    fun updatePatientAlias(alias: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(patientAlias = alias) }
        }
    }

    fun savePin(pin: String) {
        viewModelScope.launch {
            repository.setPinCode(pin)
            isUnlockedFlow.value = true
            statusMessageFlow.value = "Bloqueo con PIN activado localmente"
        }
    }

    fun removePin() {
        viewModelScope.launch {
            repository.clearPinCode()
            statusMessageFlow.value = "PIN eliminado"
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { settings ->
                settings.copy(
                    biometricEnabled = enabled,
                    lockOnLaunch = enabled || settings.hasPinLock
                )
            }
            statusMessageFlow.value = if (enabled) {
                "Desbloqueo biométrico activado"
            } else {
                "Desbloqueo biométrico desactivado"
            }
        }
    }

    fun verifyPinAndUnlock(pin: String) {
        if (isRomanticSecretCode(pin)) {
            pinErrorFlow.value = null
            showRomanticSurpriseFlow.value = true
            return
        }
        if (isSenderMasterCode(pin)) {
            pinErrorFlow.value = null
            openLoveCorner(senderMode = true)
            return
        }
        val storedHash = uiState.value.settings.pinHash
        if (EndoCareRepository.verifyPin(pin, storedHash)) {
            pinErrorFlow.value = null
            isUnlockedFlow.value = true
        } else {
            pinErrorFlow.value = "PIN incorrecto. Intenta de nuevo."
        }
    }

    fun submitSpecialCode(code: String): Boolean {
        return when {
            isRomanticSecretCode(code) -> {
                showRomanticSurpriseFlow.value = true
                true
            }
            isSenderMasterCode(code) -> {
                openLoveCorner(senderMode = true)
                true
            }
            else -> false
        }
    }

    fun closeRomanticSurprise() {
        showRomanticSurpriseFlow.value = false
    }

    fun openLoveCorner(senderMode: Boolean = false) {
        isLoveCornerSenderModeFlow.value = senderMode
        showLoveCornerFlow.value = true
        pendingSurpriseCardFlow.value = null
        val currentCards = (loveCornerWallStateFlow.value as? LoveCornerWallUiState.Success)?.cards.orEmpty()
        val latestCard = currentCards.firstOrNull()
        val latestMillis = currentCards.maxOfOrNull { it.effectiveTimestamp?.toDate()?.time ?: 0L } ?: 0L
        if (latestMillis > 0L || latestCard != null) {
            viewModelScope.launch {
                repository.markLoveCardsSeen(latestMillis, latestCard?.id)
            }
        }
        loveCornerRepository.ensureNetworkEnabled()
    }

    fun saveSurpriseCardToMemories(card: LoveCard, albumFeedback: String? = null) {
        pendingSurpriseCardFlow.value = null
        val cardMillis = (card.effectiveTimestamp?.toDate()?.time ?: 0L).coerceAtLeast(System.currentTimeMillis())
        viewModelScope.launch {
            repository.markLoveCardMessageSeen(card.id, cardMillis)
            statusMessageFlow.value = albumFeedback ?: "❤️ Guardado en mi Álbum 💜"
        }
    }

    fun dismissSurpriseCard(card: LoveCard) {
        pendingSurpriseCardFlow.value = null
        val cardMillis = (card.effectiveTimestamp?.toDate()?.time ?: 0L).coerceAtLeast(System.currentTimeMillis())
        viewModelScope.launch {
            repository.markLoveCardMessageSeen(card.id, cardMillis)
        }
    }

    fun openLoveCornerFromSurprise(card: LoveCard) {
        val cardMillis = (card.effectiveTimestamp?.toDate()?.time ?: 0L).coerceAtLeast(System.currentTimeMillis())
        pendingSurpriseCardFlow.value = null
        viewModelScope.launch {
            repository.markLoveCardMessageSeen(card.id, cardMillis)
        }
        openLoveCorner(senderMode = false)
    }

    fun closeLoveCorner() {
        showLoveCornerFlow.value = false
        isLoveCornerSenderModeFlow.value = false
    }

    fun unlockLoveCornerSenderMode(code: String): Boolean {
        return if (isSenderMasterCode(code)) {
            isLoveCornerSenderModeFlow.value = true
            true
        } else {
            false
        }
    }

    fun exitLoveCornerSenderMode() {
        isLoveCornerSenderModeFlow.value = false
    }

    fun retryLoveCornerSync() {
        loveCornerRepository.ensureNetworkEnabled()
        loveCornerRetryTriggerFlow.value += 1
    }

    fun sendLoveCard(
        senderLabel: String,
        canvasTheme: CanvasBackgroundTheme,
        noteText: String,
        drawingBase64: String?,
        photoBase64: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        isSendingLoveCardFlow.value = true
        viewModelScope.launch {
            var completed = false
            val safetyReleaseJob = launch {
                delay(12_000L)
                if (!completed && isSendingLoveCardFlow.value) {
                    isSendingLoveCardFlow.value = false
                    onSuccess()
                }
            }
            try {
                loveCornerRepository.sendLoveCard(
                    senderLabel = senderLabel,
                    canvasTheme = canvasTheme,
                    noteText = noteText,
                    drawingBase64 = drawingBase64,
                    photoBase64 = photoBase64,
                    onSuccess = { cardId ->
                        completed = true
                        safetyReleaseJob.cancel()
                        isSendingLoveCardFlow.value = false
                        viewModelScope.launch {
                            repository.recordSentLoveCardId(cardId)
                        }
                        statusMessageFlow.value = "💌 ¡Enviado con éxito a Karen!"
                        onSuccess()
                    },
                    onFailure = { errorMsg ->
                        completed = true
                        safetyReleaseJob.cancel()
                        isSendingLoveCardFlow.value = false
                        val message = "Error al enviar: $errorMsg"
                        Log.e("EndoCareViewModel", message)
                        statusMessageFlow.value = message
                        onError(message)
                    }
                )
            } catch (e: CancellationException) {
                safetyReleaseJob.cancel()
                isSendingLoveCardFlow.value = false
                throw e
            } catch (e: Exception) {
                completed = true
                safetyReleaseJob.cancel()
                isSendingLoveCardFlow.value = false
                val message = "Error al enviar: ${e.localizedMessage ?: e.message ?: "Error inesperado"}"
                Log.e("EndoCareViewModel", message, e)
                statusMessageFlow.value = message
                onError(message)
            }
        }
    }

    fun sendQuickMoodAlert(mood: QuickMoodAlert) {
        if (sendingQuickMoodIdFlow.value != null) return
        sendingQuickMoodIdFlow.value = mood.id
        val alias = uiState.value.settings.patientAlias
            .trim()
            .ifBlank { com.example.model.DEFAULT_PATIENT_NAME }
        val senderLabel = "$alias 💜".take(40)
        viewModelScope.launch {
            try {
                loveCornerRepository.sendLoveCard(
                    senderLabel = senderLabel,
                    canvasTheme = CanvasBackgroundTheme.NIGHT,
                    noteText = mood.cardNote,
                    drawingBase64 = null,
                    photoBase64 = null,
                    cardType = LOVE_CARD_TYPE_MOOD_ALERT,
                    onSuccess = { cardId ->
                        sendingQuickMoodIdFlow.value = null
                        lastQuickMoodConfirmationFlow.value = "💌 ${mood.confirmationMessage}"
                        statusMessageFlow.value = "💌 ${mood.confirmationMessage}"
                        viewModelScope.launch {
                            repository.recordSentLoveCardId(cardId)
                            LoveCornerGlanceWidget.refreshAll(getApplication())
                        }
                    },
                    onFailure = { errMsg ->
                        sendingQuickMoodIdFlow.value = null
                        statusMessageFlow.value = "No se pudo enviar el aviso: $errMsg"
                    }
                )
            } catch (e: CancellationException) {
                sendingQuickMoodIdFlow.value = null
                throw e
            } catch (e: Exception) {
                sendingQuickMoodIdFlow.value = null
                statusMessageFlow.value = "No se pudo enviar el aviso: ${e.localizedMessage ?: "Error"}"
            }
        }
    }

    fun sendCalmDayNotice(
        customNote: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val spec = buildCalmDayCardSpec(
            patientAlias = uiState.value.settings.patientAlias,
            customNote = customNote
        )
        isSendingLoveCardFlow.value = true
        viewModelScope.launch {
            try {
                loveCornerRepository.sendLoveCard(
                    senderLabel = spec.senderLabel,
                    canvasTheme = spec.canvasTheme,
                    noteText = spec.noteText,
                    drawingBase64 = null,
                    photoBase64 = null,
                    cardType = LOVE_CARD_TYPE_MOOD_ALERT,
                    onSuccess = { cardId ->
                        isSendingLoveCardFlow.value = false
                        statusMessageFlow.value = "🌿 Aviso de Día de Calma enviado a Rincón N & K 💌"
                        viewModelScope.launch {
                            repository.recordSentLoveCardId(cardId)
                            LoveCornerGlanceWidget.refreshAll(getApplication())
                        }
                        onSuccess()
                    },
                    onFailure = { errorMsg ->
                        isSendingLoveCardFlow.value = false
                        statusMessageFlow.value = "Error al enviar aviso: $errorMsg"
                        onError(errorMsg)
                    }
                )
            } catch (e: CancellationException) {
                isSendingLoveCardFlow.value = false
                throw e
            } catch (e: Exception) {
                isSendingLoveCardFlow.value = false
                val msg = e.localizedMessage ?: "No se pudo enviar el aviso."
                statusMessageFlow.value = msg
                onError(msg)
            }
        }
    }

    fun toggleFavoriteLoveCard(cardId: String) {
        viewModelScope.launch {
            val isFav = repository.toggleFavoriteLoveCard(cardId)
            statusMessageFlow.value = if (isFav) {
                "❤️ Guardada en tus notas favoritas"
            } else {
                "Quitada de favoritos"
            }
        }
    }

    fun markBatteryOptPromptShown() {
        viewModelScope.launch {
            repository.markBatteryOptPromptShown()
        }
    }

    fun deleteLoveCard(cardId: String) {
        loveCornerRepository.deleteLoveCard(
            cardId = cardId,
            onSuccess = {
                statusMessageFlow.value = "Tarjeta eliminada del buzón"
            },
            onFailure = { errorMsg ->
                statusMessageFlow.value = errorMsg
            }
        )
    }

    fun unlockWithBiometrics() {
        pinErrorFlow.value = null
        isUnlockedFlow.value = true
    }

    fun lockNow() {
        if (uiState.value.settings.isSecurityConfigured) {
            isUnlockedFlow.value = false
        }
    }

    fun clearPinError() {
        pinErrorFlow.value = null
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun checkForUpdates(manual: Boolean) {
        if (!manual && checkedOnLaunch) return
        if (!manual) checkedOnLaunch = true

        updateCheckJob?.cancel()
        updateCheckJob = viewModelScope.launch {
            val settings = repository.settingsFlow.first()

            updateUiFlow.value = updateUiFlow.value.copy(
                isCheckingUpdates = true,
                updateFeedback = if (manual) null else updateUiFlow.value.updateFeedback
            )

            val result = withContext(Dispatchers.IO) {
                GitHubUpdateManager.fetchLatestRelease(DEFAULT_GITHUB_REPO)
            }

            result.onSuccess { release ->
                val isNewer = GitHubUpdateManager.isNewerThanInstalled(
                    remoteTag = release.tagName,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    savedInstalledVersion = settings.lastInstalledVersion
                )
                if (isNewer) {
                    updateUiFlow.value = UpdateUiState(
                        availableUpdate = release,
                        showUpdateDialog = true,
                        isCheckingUpdates = false,
                        updateFeedback = "Nueva versión disponible: ${release.tagName}",
                        apkDownloadState = ApkDownloadState.Idle
                    )
                } else {
                    val currentLabel = GitHubUpdateManager.effectiveInstalledVersion(
                        currentVersionName = BuildConfig.VERSION_NAME,
                        savedInstalledVersion = settings.lastInstalledVersion
                    )
                    updateUiFlow.value = updateUiFlow.value.copy(
                        availableUpdate = null,
                        showUpdateDialog = false,
                        isCheckingUpdates = false,
                        updateFeedback = if (manual) {
                            "Ya tienes la última versión disponible ($currentLabel)."
                        } else {
                            updateUiFlow.value.updateFeedback
                        }
                    )
                    if (manual) {
                        statusMessageFlow.value = "EndoCare está actualizado ($currentLabel)"
                    }
                }
            }.onFailure { err ->
                updateUiFlow.value = updateUiFlow.value.copy(
                    isCheckingUpdates = false,
                    updateFeedback = if (manual) {
                        err.localizedMessage ?: "No se pudo consultar GitHub Releases."
                    } else {
                        updateUiFlow.value.updateFeedback
                    }
                )
            }
        }
    }

    fun openUpdateDialog() {
        if (updateUiFlow.value.availableUpdate != null) {
            updateUiFlow.value = updateUiFlow.value.copy(showUpdateDialog = true)
        }
    }

    fun dismissUpdateDialog() {
        updateUiFlow.value = updateUiFlow.value.copy(showUpdateDialog = false)
    }

    fun startApkUpdateDownload() {
        val release = updateUiFlow.value.availableUpdate ?: return
        apkDownloadJob?.cancel()
        apkDownloadJob = viewModelScope.launch {
            val app = getApplication<Application>()
            updateUiFlow.value = updateUiFlow.value.copy(
                apkDownloadState = ApkDownloadState.Downloading(
                    progressPercent = 0,
                    indeterminate = release.apkSizeBytes <= 0L,
                    downloadId = 0L
                )
            )

            val result = withContext(Dispatchers.IO) {
                GitHubUpdateManager.downloadApkDirectFast(app, release) { percent, indeterminate ->
                    updateUiFlow.value = updateUiFlow.value.copy(
                        apkDownloadState = ApkDownloadState.Downloading(
                            progressPercent = percent,
                            indeterminate = indeterminate,
                            downloadId = 0L
                        )
                    )
                }
            }

            result.onSuccess { file ->
                if (!file.exists()) {
                    updateUiFlow.value = updateUiFlow.value.copy(
                        apkDownloadState = ApkDownloadState.Error(
                            "No se encontró el APK descargado en el dispositivo."
                        )
                    )
                    return@onSuccess
                }
                val uri = GitHubUpdateManager.getFileProviderUri(app, file)
                if (GitHubUpdateManager.canRequestPackageInstalls(app)) {
                    repository.updateSettings {
                        it.copy(lastInstalledVersion = release.tagName)
                    }
                    updateUiFlow.value = updateUiFlow.value.copy(
                        apkDownloadState = ApkDownloadState.ReadyToInstall(file.absolutePath, uri)
                    )
                } else {
                    updateUiFlow.value = updateUiFlow.value.copy(
                        apkDownloadState = ApkDownloadState.NeedsInstallPermission(file.absolutePath, uri)
                    )
                }
            }.onFailure { err ->
                updateUiFlow.value = updateUiFlow.value.copy(
                    apkDownloadState = ApkDownloadState.Error(
                        err.localizedMessage ?: "No se pudo descargar el APK. Intenta de nuevo."
                    )
                )
            }
        }
    }

    fun recheckInstallPermissionAndInstall() {
        val currentState = updateUiFlow.value.apkDownloadState
        val path = when (currentState) {
            is ApkDownloadState.NeedsInstallPermission -> currentState.filePath
            is ApkDownloadState.ReadyToInstall -> currentState.filePath
            else -> return
        }
        val app = getApplication<Application>()
        val file = File(path)
        if (!file.exists()) {
            updateUiFlow.value = updateUiFlow.value.copy(
                apkDownloadState = ApkDownloadState.Error("El archivo APK ya no está disponible; descárgalo de nuevo.")
            )
            return
        }
        val uri = GitHubUpdateManager.getFileProviderUri(app, file)
        if (GitHubUpdateManager.canRequestPackageInstalls(app)) {
            val releaseTag = updateUiFlow.value.availableUpdate?.tagName
            if (!releaseTag.isNullOrBlank()) {
                viewModelScope.launch {
                    repository.updateSettings { it.copy(lastInstalledVersion = releaseTag) }
                }
            }
            updateUiFlow.value = updateUiFlow.value.copy(
                apkDownloadState = ApkDownloadState.ReadyToInstall(path, uri)
            )
        } else {
            statusMessageFlow.value = "Activa 'Permitir desde esta fuente' para instalar el APK"
        }
    }

    fun resetApkDownloadState() {
        updateUiFlow.value = updateUiFlow.value.copy(apkDownloadState = ApkDownloadState.Idle)
    }

    fun eraseAllLocalData() {
        viewModelScope.launch {
            uiState.value.reminders.forEach {
                ReminderScheduler.cancelSingle(getApplication(), it.id)
            }
            uiState.value.appointments.forEach {
                ReminderScheduler.cancelAppointment(getApplication(), it.id)
            }
            repository.clearAllLocalData()
            wellnessAiStateFlow.value = WellnessAiUiState.Idle
            isUnlockedFlow.value = true
            statusMessageFlow.value = "Todos los datos locales fueron eliminados"
        }
    }
}
