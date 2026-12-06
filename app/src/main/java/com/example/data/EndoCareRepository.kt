package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.DailyLog
import com.example.model.FoodLogEntry
import com.example.model.MedicalAppointment
import com.example.model.MedicalDocumentEntry
import com.example.model.MedicationEntry
import com.example.model.MedicationReminder
import com.example.model.ThemePreference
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

    suspend fun clearAllLocalData() {
        context.endoCareDataStore.edit { prefs ->
            prefs.clear()
        }
        MedicalVaultStorage.clearAllVaultFiles(context)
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
