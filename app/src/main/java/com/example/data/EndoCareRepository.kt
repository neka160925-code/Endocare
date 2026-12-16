package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.DailyLog
import com.example.model.FoodLogEntry
import com.example.model.LoveCard
import com.example.model.MedicalAppointment
import com.example.model.MedicalDocumentEntry
import com.example.model.MedicationEntry
import com.example.model.MedicationReminder
import com.example.model.ThemePreference
import com.example.widget.LoveCornerWidgetSnapshot
import com.example.widget.LoveCornerWidgetStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.endoCareDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "endocare_private_store"
)

class EndoCareRepository(private val context: Context) {

    private object Keys {
        val DAILY_LOGS = stringPreferencesKey("daily_logs_json")
        val REMINDERS = stringPreferencesKey("reminders_json")
        val APPOINTMENTS = stringPreferencesKey("appointments_json")
        val MEDICAL_DOCUMENTS = stringPreferencesKey("medical_documents_json")
        val SETTINGS = stringPreferencesKey("app_settings_json")
        val LAST_SEEN_LOVE_CARD_MILLIS = longPreferencesKey("last_seen_love_card_millis")
        val LAST_SEEN_BUZON_TIMESTAMP = longPreferencesKey("lastSeenBuzonTimestamp")
        val LAST_SEEN_MESSAGE_ID = stringPreferencesKey("lastSeenMessageId")
        val LAST_NOTIFIED_LOVE_CARD_ID = stringPreferencesKey("last_notified_love_card_id")
        val NOTIFIED_LOVE_CARD_IDS = stringSetPreferencesKey("notified_love_card_ids")
        val LOCAL_SENT_LOVE_CARD_IDS = stringSetPreferencesKey("local_sent_love_card_ids")
        val FAVORITE_LOVE_CARD_IDS = stringSetPreferencesKey("favorite_love_card_ids")
        val WIDGET_CARD_ID = stringPreferencesKey("widget_card_id")
        val WIDGET_CARD_SENDER = stringPreferencesKey("widget_card_sender")
        val WIDGET_CARD_NOTE = stringPreferencesKey("widget_card_note")
        val WIDGET_CARD_DATE = stringPreferencesKey("widget_card_date")
        val WIDGET_CARD_HAS_MEDIA = booleanPreferencesKey("widget_card_has_media")
        val BATTERY_OPT_PROMPT_SHOWN = booleanPreferencesKey("battery_opt_prompt_shown")
    }

    val dailyLogsFlow: Flow<Map<String, DailyLog>> = context.endoCareDataStore.data.map { prefs ->
        LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS])
    }

    val remindersFlow: Flow<List<MedicationReminder>> = context.endoCareDataStore.data.map { prefs ->
        LocalJsonSerializer.decodeReminders(prefs[Keys.REMINDERS])
    }

    val appointmentsFlow: Flow<List<MedicalAppointment>> = context.endoCareDataStore.data.map { prefs ->
        LocalJsonSerializer.decodeAppointments(prefs[Keys.APPOINTMENTS])
    }

    val medicalDocumentsFlow: Flow<List<MedicalDocumentEntry>> = context.endoCareDataStore.data.map { prefs ->
        LocalJsonSerializer.decodeMedicalDocuments(prefs[Keys.MEDICAL_DOCUMENTS])
    }

    val settingsFlow: Flow<AppSettings> = context.endoCareDataStore.data.map { prefs ->
        LocalJsonSerializer.decodeSettings(prefs[Keys.SETTINGS])
    }

    val lastSeenLoveCardMillisFlow: Flow<Long> = context.endoCareDataStore.data.map { prefs ->
        maxOf(
            prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] ?: 0L,
            prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] ?: 0L
        )
    }

    val lastSeenBuzonTimestampFlow: Flow<Long> = lastSeenLoveCardMillisFlow

    val lastSeenMessageIdFlow: Flow<String?> = context.endoCareDataStore.data.map { prefs ->
        prefs[Keys.LAST_SEEN_MESSAGE_ID]
    }

    val lastNotifiedLoveCardIdFlow: Flow<String?> = context.endoCareDataStore.data.map { prefs ->
        prefs[Keys.LAST_NOTIFIED_LOVE_CARD_ID]
    }

    val favoriteLoveCardIdsFlow: Flow<Set<String>> = context.endoCareDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_LOVE_CARD_IDS].orEmpty()
    }

    val batteryOptPromptShownFlow: Flow<Boolean> = context.endoCareDataStore.data.map { prefs ->
        prefs[Keys.BATTERY_OPT_PROMPT_SHOWN] ?: false
    }

    suspend fun saveDailyLog(log: DailyLog) {
        context.endoCareDataStore.edit { prefs ->
            val current = LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS]).toMutableMap()
            if (log.hasAnyData) {
                current[log.dateIso] = log
            } else {
                current.remove(log.dateIso)
            }
            prefs[Keys.DAILY_LOGS] = LocalJsonSerializer.encodeLogs(current)
        }
    }

    suspend fun addMedicationToDate(dateIso: String, entry: MedicationEntry) {
        context.endoCareDataStore.edit { prefs ->
            val current = LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS]).toMutableMap()
            val existing = current[dateIso] ?: DailyLog(dateIso = dateIso)
            val updated = existing.copy(medications = existing.medications + entry)
            current[dateIso] = updated
            prefs[Keys.DAILY_LOGS] = LocalJsonSerializer.encodeLogs(current)
        }
    }

    suspend fun removeMedicationFromDate(dateIso: String, medicationId: String) {
        context.endoCareDataStore.edit { prefs ->
            val current = LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS]).toMutableMap()
            val existing = current[dateIso] ?: return@edit
            val updated = existing.copy(
                medications = existing.medications.filterNot { it.id == medicationId }
            )
            if (updated.hasAnyData) {
                current[dateIso] = updated
            } else {
                current.remove(dateIso)
            }
            prefs[Keys.DAILY_LOGS] = LocalJsonSerializer.encodeLogs(current)
        }
    }

    suspend fun addFoodLogToDate(dateIso: String, entry: FoodLogEntry) {
        context.endoCareDataStore.edit { prefs ->
            val current = LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS]).toMutableMap()
            val existing = current[dateIso] ?: DailyLog(dateIso = dateIso)
            val updated = existing.copy(foodLogs = existing.foodLogs + entry)
            current[dateIso] = updated
            prefs[Keys.DAILY_LOGS] = LocalJsonSerializer.encodeLogs(current)
        }
    }

    suspend fun removeFoodLogFromDate(dateIso: String, foodId: String) {
        context.endoCareDataStore.edit { prefs ->
            val current = LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS]).toMutableMap()
            val existing = current[dateIso] ?: return@edit
            val updated = existing.copy(
                foodLogs = existing.foodLogs.filterNot { it.id == foodId }
            )
            if (updated.hasAnyData) {
                current[dateIso] = updated
            } else {
                current.remove(dateIso)
            }
            prefs[Keys.DAILY_LOGS] = LocalJsonSerializer.encodeLogs(current)
        }
    }

    suspend fun saveReminders(reminders: List<MedicationReminder>) {
        context.endoCareDataStore.edit { prefs ->
            prefs[Keys.REMINDERS] = LocalJsonSerializer.encodeReminders(reminders)
        }
    }

    suspend fun saveAppointments(appointments: List<MedicalAppointment>) {
        context.endoCareDataStore.edit { prefs ->
            prefs[Keys.APPOINTMENTS] = LocalJsonSerializer.encodeAppointments(appointments)
        }
    }

    suspend fun saveMedicalDocuments(docs: List<MedicalDocumentEntry>) {
        context.endoCareDataStore.edit { prefs ->
            prefs[Keys.MEDICAL_DOCUMENTS] = LocalJsonSerializer.encodeMedicalDocuments(docs)
        }
    }

    suspend fun exportFullBackupJson(exportedAtIso: String): String {
        val prefs = context.endoCareDataStore.data.first()
        val logs = LocalJsonSerializer.decodeLogs(prefs[Keys.DAILY_LOGS])
        val reminders = LocalJsonSerializer.decodeReminders(prefs[Keys.REMINDERS])
        val appointments = LocalJsonSerializer.decodeAppointments(prefs[Keys.APPOINTMENTS])
        val docs = LocalJsonSerializer.decodeMedicalDocuments(prefs[Keys.MEDICAL_DOCUMENTS])
        val settings = LocalJsonSerializer.decodeSettings(prefs[Keys.SETTINGS])
        return LocalJsonSerializer.encodeFullBackup(
            exportedAtIso = exportedAtIso,
            logs = logs,
            reminders = reminders,
            appointments = appointments,
            medicalDocuments = docs,
            settings = settings
        )
    }

    suspend fun restoreFullBackup(payload: BackupPayload) {
        context.endoCareDataStore.edit { prefs ->
            prefs[Keys.DAILY_LOGS] = LocalJsonSerializer.encodeLogs(payload.dailyLogs)
            prefs[Keys.REMINDERS] = LocalJsonSerializer.encodeReminders(payload.reminders)
            prefs[Keys.APPOINTMENTS] = LocalJsonSerializer.encodeAppointments(payload.appointments)
            if (payload.medicalDocuments.isNotEmpty()) {
                prefs[Keys.MEDICAL_DOCUMENTS] = LocalJsonSerializer.encodeMedicalDocuments(payload.medicalDocuments)
            }
            val currentSettings = LocalJsonSerializer.decodeSettings(prefs[Keys.SETTINGS])
            val mergedSettings = currentSettings.copy(
                patientAlias = payload.patientAlias.ifBlank { currentSettings.patientAlias },
                themePreference = payload.themePreference
            )
            prefs[Keys.SETTINGS] = LocalJsonSerializer.encodeSettings(mergedSettings)
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.endoCareDataStore.edit { prefs ->
            val current = LocalJsonSerializer.decodeSettings(prefs[Keys.SETTINGS])
            val updated = transform(current)
            prefs[Keys.SETTINGS] = LocalJsonSerializer.encodeSettings(updated)
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        updateSettings { it.copy(themePreference = theme) }
    }

    suspend fun setPinCode(pin: String) {
        val hashed = hashPin(pin)
        updateSettings { it.copy(pinHash = hashed, lockOnLaunch = true) }
    }

    suspend fun clearPinCode() {
        updateSettings {
            it.copy(
                pinHash = null,
                lockOnLaunch = it.biometricEnabled
            )
        }
    }

    suspend fun findLatestUnseenCardByMessageId(latestCard: LoveCard?): LoveCard? {
        if (latestCard == null || latestCard.id.isBlank()) return null
        val prefs = context.endoCareDataStore.data.first()
        val lastSeenMessageId = prefs[Keys.LAST_SEEN_MESSAGE_ID]
        val sentBySelf = prefs[Keys.LOCAL_SENT_LOVE_CARD_IDS].orEmpty()
        if (latestCard.id in sentBySelf) return null
        if (!lastSeenMessageId.isNullOrBlank() && latestCard.id == lastSeenMessageId) return null
        return latestCard
    }

    suspend fun findNewestUnseenLoveCard(cards: List<LoveCard>): LoveCard? {
        if (cards.isEmpty()) return null
        val prefs = context.endoCareDataStore.data.first()
        val lastSeen = maxOf(
            prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] ?: 0L,
            prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] ?: 0L
        )
        val lastSeenMessageId = prefs[Keys.LAST_SEEN_MESSAGE_ID]
        val sentBySelf = prefs[Keys.LOCAL_SENT_LOVE_CARD_IDS].orEmpty()
        return cards
            .filter { card ->
                val ts = card.effectiveTimestamp?.toDate()?.time ?: 0L
                card.id.isNotBlank() &&
                    card.id !in sentBySelf &&
                    card.id != lastSeenMessageId &&
                    ts > lastSeen
            }
            .maxByOrNull { it.effectiveTimestamp?.toDate()?.time ?: 0L }
    }

    suspend fun markLoveCardMessageSeen(cardId: String, timestampMillis: Long = 0L) {
        context.endoCareDataStore.edit { prefs ->
            if (cardId.isNotBlank()) {
                prefs[Keys.LAST_SEEN_MESSAGE_ID] = cardId
            }
            if (timestampMillis > 0L) {
                val current = maxOf(
                    prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] ?: 0L,
                    prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] ?: 0L
                )
                if (timestampMillis > current) {
                    prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] = timestampMillis
                    prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] = timestampMillis
                }
            }
        }
    }

    suspend fun markLoveCardsSeen(latestCardMillis: Long, latestCardId: String? = null) {
        if (latestCardMillis <= 0L && latestCardId.isNullOrBlank()) return
        context.endoCareDataStore.edit { prefs ->
            if (!latestCardId.isNullOrBlank()) {
                prefs[Keys.LAST_SEEN_MESSAGE_ID] = latestCardId
            }
            if (latestCardMillis > 0L) {
                val current = maxOf(
                    prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] ?: 0L,
                    prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] ?: 0L
                )
                if (latestCardMillis > current) {
                    prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] = latestCardMillis
                    prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] = latestCardMillis
                }
            }
        }
    }

    suspend fun recordSentLoveCardId(cardId: String, timestampMillis: Long = System.currentTimeMillis()) {
        context.endoCareDataStore.edit { prefs ->
            val existing = prefs[Keys.LOCAL_SENT_LOVE_CARD_IDS]?.toMutableList() ?: mutableListOf()
            if (cardId.isNotBlank() && cardId !in existing) {
                existing.add(cardId)
                while (existing.size > 60) {
                    existing.removeAt(0)
                }
                prefs[Keys.LOCAL_SENT_LOVE_CARD_IDS] = existing.toSet()
            }
            if (cardId.isNotBlank()) {
                prefs[Keys.LAST_SEEN_MESSAGE_ID] = cardId
            }
            val currentSeen = maxOf(
                prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] ?: 0L,
                prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] ?: 0L
            )
            if (timestampMillis > currentSeen) {
                prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] = timestampMillis
                prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] = timestampMillis
            }
        }
    }

    suspend fun shouldNotifyForLoveCard(cardId: String, createdAtMillis: Long): Boolean {
        if (cardId.isBlank() || createdAtMillis <= 0L) return false
        var shouldNotify = false
        context.endoCareDataStore.edit { prefs ->
            val sentBySelf = prefs[Keys.LOCAL_SENT_LOVE_CARD_IDS].orEmpty()
            val lastSeenMessageId = prefs[Keys.LAST_SEEN_MESSAGE_ID]
            val lastSeen = maxOf(
                prefs[Keys.LAST_SEEN_BUZON_TIMESTAMP] ?: 0L,
                prefs[Keys.LAST_SEEN_LOVE_CARD_MILLIS] ?: 0L
            )
            val lastNotifiedId = prefs[Keys.LAST_NOTIFIED_LOVE_CARD_ID]
            val notifiedIds = prefs[Keys.NOTIFIED_LOVE_CARD_IDS]?.toMutableList() ?: mutableListOf()
            if (cardId !in sentBySelf &&
                cardId != lastSeenMessageId &&
                cardId != lastNotifiedId &&
                cardId !in notifiedIds &&
                createdAtMillis > lastSeen
            ) {
                prefs[Keys.LAST_NOTIFIED_LOVE_CARD_ID] = cardId
                notifiedIds.add(cardId)
                while (notifiedIds.size > 60) {
                    notifiedIds.removeAt(0)
                }
                prefs[Keys.NOTIFIED_LOVE_CARD_IDS] = notifiedIds.toSet()
                shouldNotify = true
            }
        }
        return shouldNotify
    }

    suspend fun toggleFavoriteLoveCard(cardId: String): Boolean {
        if (cardId.isBlank()) return false
        var isNowFavorite = false
        context.endoCareDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_LOVE_CARD_IDS]?.toMutableSet() ?: mutableSetOf()
            if (cardId in current) {
                current.remove(cardId)
                isNowFavorite = false
            } else {
                current.add(cardId)
                isNowFavorite = true
            }
            prefs[Keys.FAVORITE_LOVE_CARD_IDS] = current
        }
        return isNowFavorite
    }

    suspend fun saveLatestWidgetCardSnapshot(snapshot: LoveCornerWidgetSnapshot) {
        context.endoCareDataStore.edit { prefs ->
            prefs[Keys.WIDGET_CARD_ID] = snapshot.cardId
            prefs[Keys.WIDGET_CARD_SENDER] = snapshot.senderLabel
            prefs[Keys.WIDGET_CARD_NOTE] = snapshot.noteText
            prefs[Keys.WIDGET_CARD_DATE] = snapshot.dateLabel
            prefs[Keys.WIDGET_CARD_HAS_MEDIA] = snapshot.hasVisualMedia
        }
    }

    suspend fun getLatestWidgetCardSnapshot(): LoveCornerWidgetSnapshot {
        val prefs = context.endoCareDataStore.data.first()
        return LoveCornerWidgetSnapshot(
            cardId = prefs[Keys.WIDGET_CARD_ID].orEmpty(),
            senderLabel = prefs[Keys.WIDGET_CARD_SENDER].orEmpty(),
            noteText = prefs[Keys.WIDGET_CARD_NOTE].orEmpty(),
            dateLabel = prefs[Keys.WIDGET_CARD_DATE].orEmpty(),
            hasVisualMedia = prefs[Keys.WIDGET_CARD_HAS_MEDIA] ?: false
        )
    }

    suspend fun markBatteryOptPromptShown() {
        context.endoCareDataStore.edit { prefs ->
            prefs[Keys.BATTERY_OPT_PROMPT_SHOWN] = true
        }
    }

    suspend fun getNotifiedLoveCardIds(): Set<String> {
        val prefs = context.endoCareDataStore.data.first()
        return prefs[Keys.NOTIFIED_LOVE_CARD_IDS].orEmpty()
    }

    suspend fun seedInitialNotifiedCardIds(cardIds: Collection<String>) {
        if (cardIds.isEmpty()) return
        context.endoCareDataStore.edit { prefs ->
            val existing = prefs[Keys.NOTIFIED_LOVE_CARD_IDS]?.toMutableSet() ?: mutableSetOf()
            if (existing.isEmpty()) {
                existing.addAll(cardIds.filter { it.isNotBlank() }.take(80))
                prefs[Keys.NOTIFIED_LOVE_CARD_IDS] = existing
            }
        }
    }

    suspend fun clearAllLocalData() {
        context.endoCareDataStore.edit { prefs ->
            prefs.clear()
        }
        MedicalVaultStorage.clearAllVaultFiles(context)
        LoveCornerWidgetStorage.clearPreview(context)
    }

    companion object {
        private const val LOCAL_SALT = "endocare_local_device_salt_v1"

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$LOCAL_SALT:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(inputPin: String, storedHash: String?): Boolean {
            if (storedHash.isNullOrBlank()) return false
            return hashPin(inputPin) == storedHash
        }
    }
}
