package com.example.data

import com.example.model.AppSettings
import com.example.model.DailyLog
import com.example.model.DigestiveReaction
import com.example.model.EndoBellyLevel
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
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val exportedAt: String,
    val dailyLogs: Map<String, DailyLog>,
    val reminders: List<MedicationReminder>,
    val appointments: List<MedicalAppointment>,
    val medicalDocuments: List<MedicalDocumentEntry>,
    val patientAlias: String,
    val themePreference: ThemePreference
)

object LocalJsonSerializer {

    fun encodeLogs(logs: Map<String, DailyLog>): String {
        val root = JSONObject()
        logs.forEach { (dateIso, log) ->
            if (log.hasAnyData) {
                root.put(dateIso, encodeDailyLog(log))
            }
        }
        return root.toString()
    }

    fun decodeLogs(json: String?): Map<String, DailyLog> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, DailyLog>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                result[key] = decodeDailyLog(key, obj)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeDailyLog(log: DailyLog): JSONObject {
        val obj = JSONObject()
        obj.put("dateIso", log.dateIso)
        obj.put("isPeriodStart", log.isPeriodStart)
        obj.put("isPeriodEnd", log.isPeriodEnd)
        obj.put("flowIntensity", log.flowIntensity.name)
        obj.put("painLevel", log.painLevel)

        val locArr = JSONArray()
        log.painLocations.forEach { locArr.put(it.name) }
        obj.put("painLocations", locArr)

        obj.put("endoBelly", log.endoBelly.name)
        obj.put("fatigueLevel", log.fatigueLevel)
        if (log.mood != null) {
            obj.put("mood", log.mood.name)
        }
        obj.put("waterGlasses", log.waterGlasses)
        obj.put("calmingInfusions", log.calmingInfusions)
        obj.put("sleepQuality", log.sleepQuality)
        obj.put("energyLevel", log.energyLevel)

        val medsArr = JSONArray()
        log.medications.forEach { med ->
            val medObj = JSONObject()
            medObj.put("id", med.id)
            medObj.put("name", med.name)
            medObj.put("doseOrNote", med.doseOrNote)
            medObj.put("timeText", med.timeText)
            medObj.put("relief", med.relief.name)
            medObj.put("isNonPharmacological", med.isNonPharmacological)
            medsArr.put(medObj)
        }
        obj.put("medications", medsArr)

        val foodArr = JSONArray()
        log.foodLogs.forEach { food ->
            val foodObj = JSONObject()
            foodObj.put("id", food.id)
            foodObj.put("name", food.name)
            foodObj.put("mealTime", food.mealTime.name)
            foodObj.put("reaction", food.reaction.name)
            foodObj.put("note", food.note)
            foodArr.put(foodObj)
        }
        obj.put("foodLogs", foodArr)

        obj.put("notes", log.notes)
        return obj
    }

    private fun decodeDailyLog(key: String, obj: JSONObject): DailyLog {
        val flow = enumValueOrDefault(obj.optString("flowIntensity"), FlowIntensity.NONE)
        val belly = enumValueOrDefault(obj.optString("endoBelly"), EndoBellyLevel.NONE)
        val moodStr = obj.optString("mood", "")
        val mood = if (moodStr.isNotEmpty()) {
            MoodState.entries.firstOrNull { it.name == moodStr }
        } else null

        val locArr = obj.optJSONArray("painLocations")
        val locations = mutableListOf<PainLocation>()
        if (locArr != null) {
            for (i in 0 until locArr.length()) {
                val name = locArr.optString(i)
                PainLocation.entries.firstOrNull { it.name == name }?.let { locations.add(it) }
            }
        }

        val medsArr = obj.optJSONArray("medications")
        val meds = mutableListOf<MedicationEntry>()
        if (medsArr != null) {
            for (i in 0 until medsArr.length()) {
                val medObj = medsArr.optJSONObject(i) ?: continue
                meds.add(
                    MedicationEntry(
                        id = medObj.optString("id"),
                        name = medObj.optString("name"),
                        doseOrNote = medObj.optString("doseOrNote"),
                        timeText = medObj.optString("timeText"),
                        relief = enumValueOrDefault(medObj.optString("relief"), ReliefLevel.MODERATE),
                        isNonPharmacological = medObj.optBoolean("isNonPharmacological", false)
                    )
                )
            }
        }

        val foodArr = obj.optJSONArray("foodLogs")
        val foods = mutableListOf<FoodLogEntry>()
        if (foodArr != null) {
            for (i in 0 until foodArr.length()) {
                val foodObj = foodArr.optJSONObject(i) ?: continue
                foods.add(
                    FoodLogEntry(
                        id = foodObj.optString("id"),
                        name = foodObj.optString("name"),
                        mealTime = enumValueOrDefault(foodObj.optString("mealTime"), MealTime.LUNCH),
                        reaction = enumValueOrDefault(foodObj.optString("reaction"), DigestiveReaction.WELL),
                        note = foodObj.optString("note", "")
                    )
                )
            }
        }

        return DailyLog(
            dateIso = obj.optString("dateIso", key).ifBlank { key },
            isPeriodStart = obj.optBoolean("isPeriodStart", false),
            isPeriodEnd = obj.optBoolean("isPeriodEnd", false),
            flowIntensity = flow,
            painLevel = obj.optInt("painLevel", 0).coerceIn(0, 10),
            painLocations = locations,
            endoBelly = belly,
            fatigueLevel = obj.optInt("fatigueLevel", 0).coerceIn(0, 5),
            mood = mood,
            waterGlasses = obj.optInt("waterGlasses", 0).coerceIn(0, 30),
            calmingInfusions = obj.optInt("calmingInfusions", 0).coerceIn(0, 20),
            sleepQuality = obj.optInt("sleepQuality", 0).coerceIn(0, 5),
            energyLevel = obj.optInt("energyLevel", 0).coerceIn(0, 5),
            medications = meds,
            foodLogs = foods,
            notes = obj.optString("notes", "")
        )
    }

    fun encodeReminders(reminders: List<MedicationReminder>): String {
        val arr = JSONArray()
        reminders.forEach { rem ->
            val obj = JSONObject()
            obj.put("id", rem.id)
            obj.put("title", rem.title)
            obj.put("hour", rem.hour)
            obj.put("minute", rem.minute)
            obj.put("enabled", rem.enabled)
            obj.put("intervalHours", rem.intervalHours)
            obj.put("category", rem.category.name)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeReminders(json: String?): List<MedicationReminder> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<MedicationReminder>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    MedicationReminder(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        hour = obj.optInt("hour", 9).coerceIn(0, 23),
                        minute = obj.optInt("minute", 0).coerceIn(0, 59),
                        enabled = obj.optBoolean("enabled", true),
                        intervalHours = obj.optInt("intervalHours", 0).coerceIn(0, 24),
                        category = enumValueOrDefault(
                            obj.optString("category"),
                            ReminderCategory.CUSTOM_DOSE
                        )
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeAppointments(appointments: List<MedicalAppointment>): String {
        val arr = JSONArray()
        appointments.forEach { appt ->
            val obj = JSONObject()
            obj.put("id", appt.id)
            obj.put("title", appt.title)
            obj.put("dateIso", appt.dateIso)
            obj.put("hour", appt.hour)
            obj.put("minute", appt.minute)
            obj.put("leadMinutes", appt.leadMinutes)
            obj.put("notes", appt.notes)
            obj.put("reminderEnabled", appt.reminderEnabled)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeAppointments(json: String?): List<MedicalAppointment> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<MedicalAppointment>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    MedicalAppointment(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        dateIso = obj.optString("dateIso"),
                        hour = obj.optInt("hour", 10).coerceIn(0, 23),
                        minute = obj.optInt("minute", 0).coerceIn(0, 59),
                        leadMinutes = obj.optInt("leadMinutes", 1440),
                        notes = obj.optString("notes", ""),
                        reminderEnabled = obj.optBoolean("reminderEnabled", true)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeSettings(settings: AppSettings): String {
        val obj = JSONObject()
        obj.put("themePreference", settings.themePreference.name)
        obj.put("pinHash", settings.pinHash ?: "")
        obj.put("biometricEnabled", settings.biometricEnabled)
        obj.put("lockOnLaunch", settings.lockOnLaunch)
        obj.put("patientAlias", settings.patientAlias)
        obj.put("onboardingSeen", settings.onboardingSeen)
        obj.put("lastInstalledVersion", settings.lastInstalledVersion)
        obj.put("githubUpdateRepo", settings.githubUpdateRepo)
        return obj.toString()
    }

    fun decodeSettings(json: String?): AppSettings {
        if (json.isNullOrBlank()) return AppSettings()
        return try {
            val obj = JSONObject(json)
            val pinHashRaw = obj.optString("pinHash", "")
            val repoRaw = obj.optString("githubUpdateRepo", "").trim()
            val resolvedRepo = if (repoRaw.isBlank() || repoRaw.contains("NOMBRE_DE_TU_REPO", ignoreCase = true)) {
                com.example.model.DEFAULT_GITHUB_REPO
            } else {
                com.example.model.DEFAULT_GITHUB_REPO
            }
            val aliasRaw = obj.optString("patientAlias", "").trim()
            AppSettings(
                themePreference = enumValueOrDefault(
                    obj.optString("themePreference"),
                    ThemePreference.DARK
                ),
                pinHash = pinHashRaw.ifBlank { null },
                biometricEnabled = obj.optBoolean("biometricEnabled", false),
                lockOnLaunch = obj.optBoolean("lockOnLaunch", false),
                patientAlias = aliasRaw.ifBlank { com.example.model.DEFAULT_PATIENT_NAME },
                onboardingSeen = obj.optBoolean("onboardingSeen", false),
                lastInstalledVersion = obj.optString("lastInstalledVersion", ""),
                githubUpdateRepo = resolvedRepo
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun encodeMedicalDocuments(docs: List<MedicalDocumentEntry>): String {
        val arr = JSONArray()
        docs.forEach { doc ->
            val obj = JSONObject()
            obj.put("id", doc.id)
            obj.put("title", doc.title)
            obj.put("category", doc.category.name)
            obj.put("dateIso", doc.dateIso)
            obj.put("localFileName", doc.localFileName)
            obj.put("mimeType", doc.mimeType)
            obj.put("notes", doc.notes)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeMedicalDocuments(json: String?): List<MedicalDocumentEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<MedicalDocumentEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    MedicalDocumentEntry(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        category = enumValueOrDefault(
                            obj.optString("category"),
                            MedicalDocumentCategory.ULTRASOUND
                        ),
                        dateIso = obj.optString("dateIso"),
                        localFileName = obj.optString("localFileName"),
                        mimeType = obj.optString("mimeType", "application/pdf"),
                        notes = obj.optString("notes", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFullBackup(
        exportedAtIso: String,
        logs: Map<String, DailyLog>,
        reminders: List<MedicationReminder>,
        appointments: List<MedicalAppointment>,
        medicalDocuments: List<MedicalDocumentEntry>,
        settings: AppSettings
    ): String {
        val root = JSONObject()
        root.put("app", "EndoCare")
        root.put("version", 1)
        root.put("exportedAt", exportedAtIso)
        root.put("dailyLogs", JSONObject(encodeLogs(logs)))
        root.put("reminders", JSONArray(encodeReminders(reminders)))
        root.put("appointments", JSONArray(encodeAppointments(appointments)))
        root.put("medicalDocuments", JSONArray(encodeMedicalDocuments(medicalDocuments)))
        val settingsObj = JSONObject()
        settingsObj.put("patientAlias", settings.patientAlias)
        settingsObj.put("themePreference", settings.themePreference.name)
        root.put("settings", settingsObj)
        return root.toString(2)
    }

    fun decodeFullBackup(json: String?): BackupPayload? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            if (root.optString("app") != "EndoCare") {
                return null
            }
            val logsJson = root.optJSONObject("dailyLogs")?.toString()
            val remindersJson = root.optJSONArray("reminders")?.toString()
            val appointmentsJson = root.optJSONArray("appointments")?.toString()
            val docsJson = root.optJSONArray("medicalDocuments")?.toString()
            val settingsObj = root.optJSONObject("settings")

            BackupPayload(
                exportedAt = root.optString("exportedAt", ""),
                dailyLogs = decodeLogs(logsJson),
                reminders = decodeReminders(remindersJson),
                appointments = decodeAppointments(appointmentsJson),
                medicalDocuments = decodeMedicalDocuments(docsJson),
                patientAlias = settingsObj?.optString("patientAlias", "") ?: "",
                themePreference = enumValueOrDefault(
                    settingsObj?.optString("themePreference").orEmpty(),
                    ThemePreference.DARK
                )
            )
        } catch (_: Exception) {
            null
        }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
