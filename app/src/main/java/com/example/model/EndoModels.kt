package com.example.model

enum class ThemePreference(val label: String) {
    DARK("Oscuro suave"),
    LIGHT("Crema claro"),
    SYSTEM("Según sistema")
}

enum class FlowIntensity(val label: String, val level: Int) {
    NONE("Sin flujo", 0),
    SPOTTING("Manchado", 1),
    LIGHT("Ligero", 2),
    MODERATE("Moderado", 3),
    HEAVY("Abundante", 4)
}

enum class PainLocation(val label: String) {
    PELVIC("Pélvico"),
    LUMBAR("Lumbar"),
    INTESTINAL("Intestinal"),
    URINARY("Urinario"),
    LEGS("Piernas")
}

enum class EndoBellyLevel(val label: String, val level: Int) {
    NONE("Sin inflamación", 0),
    MILD("Leve", 1),
    MODERATE("Moderada", 2),
    INTENSE("Intensa", 3),
    SEVERE("Muy severa", 4)
}

enum class MoodState(val label: String) {
    CALM("En calma"),
    ENERGETIC("Con energía"),
    SENSITIVE("Sensible"),
    ANXIOUS("Ansiosa"),
    LOW("Ánimo bajo"),
    IRRITABLE("Irritable")
}

enum class MedicationEfficacy(val label: String) {
    MUCHO_ALIVIO("Mucho alivio"),
    ALIVIO_PARCIAL("Alivio parcial"),
    SIN_CAMBIO("Sin cambio")
}

enum class ReliefLevel(val score: Int, val label: String) {
    NONE(1, "Sin cambio"),
    SLIGHT(2, "Alivio parcial"),
    MODERATE(3, "Alivio parcial"),
    GOOD(4, "Mucho alivio"),
    GREAT(5, "Mucho alivio");

    val efficacy: MedicationEfficacy
        get() = when (this) {
            GOOD, GREAT -> MedicationEfficacy.MUCHO_ALIVIO
            SLIGHT, MODERATE -> MedicationEfficacy.ALIVIO_PARCIAL
            NONE -> MedicationEfficacy.SIN_CAMBIO
        }
}

enum class MealTime(val label: String) {
    BREAKFAST("Desayuno"),
    LUNCH("Comida"),
    SNACK("Merienda / Infusión"),
    DINNER("Cena")
}

enum class DigestiveReaction(val label: String) {
    WELL("Me sentó bien"),
    MILD("Leve pesadez"),
    BLOATED("Me inflamó / Endo belly")
}

data class FoodLogEntry(
    val id: String,
    val name: String,
    val mealTime: MealTime = MealTime.LUNCH,
    val reaction: DigestiveReaction = DigestiveReaction.WELL,
    val note: String = ""
)

data class MedicationEntry(
    val id: String,
    val name: String,
    val doseOrNote: String = "",
    val timeText: String = "",
    val relief: ReliefLevel = ReliefLevel.MODERATE,
    val isNonPharmacological: Boolean = false
)

data class DailyLog(
    val dateIso: String,
    val isPeriodStart: Boolean = false,
    val isPeriodEnd: Boolean = false,
    val flowIntensity: FlowIntensity = FlowIntensity.NONE,
    val painLevel: Int = 0, // 0 = no registrado, 1..10 escala de dolor
    val painLocations: List<PainLocation> = emptyList(),
    val endoBelly: EndoBellyLevel = EndoBellyLevel.NONE,
    val fatigueLevel: Int = 0, // 0 = no registrado, 1..5
    val mood: MoodState? = null,
    val waterGlasses: Int = 0, // vasos de agua tomados hoy
    val calmingInfusions: Int = 0, // infusiones calmantes tomadas hoy
    val sleepQuality: Int = 0, // 0 = no registrado, 1..5
    val energyLevel: Int = 0, // 0 = no registrado, 1..5
    val medications: List<MedicationEntry> = emptyList(),
    val foodLogs: List<FoodLogEntry> = emptyList(),
    val notes: String = ""
) {
    val hasBleeding: Boolean
        get() = isPeriodStart || isPeriodEnd || flowIntensity != FlowIntensity.NONE

    val hasAnyData: Boolean
        get() = hasBleeding ||
            painLevel > 0 ||
            painLocations.isNotEmpty() ||
            endoBelly != EndoBellyLevel.NONE ||
            fatigueLevel > 0 ||
            mood != null ||
            waterGlasses > 0 ||
            calmingInfusions > 0 ||
            sleepQuality > 0 ||
            energyLevel > 0 ||
            medications.isNotEmpty() ||
            foodLogs.isNotEmpty() ||
            notes.isNotBlank()
}

enum class MedicalDocumentCategory(val label: String) {
    ULTRASOUND("Ultrasonido"),
    LAB("Análisis de laboratorio"),
    PRESCRIPTION("Receta médica"),
    OTHER("Otro estudio")
}

data class MedicalDocumentEntry(
    val id: String,
    val title: String,
    val category: MedicalDocumentCategory = MedicalDocumentCategory.ULTRASOUND,
    val dateIso: String,
    val localFileName: String,
    val mimeType: String = "application/pdf",
    val notes: String = ""
)

enum class ReminderCategory(val label: String, val defaultTitle: String) {
    HYDRATION("Hidratación", "Hidratación suave: toma agua o una infusión tibia"),
    REST_HEAT("Descanso / calor local", "Descanso y calor local: pausa de cuidado suave"),
    CUSTOM_DOSE("Toma configurada", "Medicación / Cuidado diario")
}

data class MedicationReminder(
    val id: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val intervalHours: Int = 0, // 0 = diario a hora fija (AlarmManager); >0 = cada N horas (WorkManager)
    val category: ReminderCategory = ReminderCategory.CUSTOM_DOSE
)

data class MedicalAppointment(
    val id: String,
    val title: String,
    val dateIso: String,
    val hour: Int,
    val minute: Int,
    val leadMinutes: Int = 1440, // 24h antes por defecto
    val notes: String = "",
    val reminderEnabled: Boolean = true
)

const val DEFAULT_GITHUB_REPO = "neka160925-code/Endocare"
const val DEFAULT_PATIENT_NAME = "Karen"

data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val pinHash: String? = null,
    val biometricEnabled: Boolean = false,
    val lockOnLaunch: Boolean = false,
    val patientAlias: String = DEFAULT_PATIENT_NAME,
    val onboardingSeen: Boolean = false,
    val lastInstalledVersion: String = "",
    val githubUpdateRepo: String = DEFAULT_GITHUB_REPO
) {
    val hasPinLock: Boolean get() = !pinHash.isNullOrBlank()
    val isSecurityConfigured: Boolean get() = lockOnLaunch && (hasPinLock || biometricEnabled)
}
