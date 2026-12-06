package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.WellnessAiAssistant
import com.example.data.EndoCareRepository
import com.example.data.LocalJsonSerializer
import com.example.domain.ConsultationQuestionsEngine
import com.example.domain.CycleAnalyticsEngine
import com.example.domain.NutritionCatalog
import com.example.export.ClinicalReportExporter
import com.example.model.DailyLog
import com.example.model.DigestiveReaction
import com.example.model.EndoBellyLevel
import com.example.model.EndoDate
import com.example.model.FlowIntensity
import com.example.model.FoodLogEntry
import com.example.model.MealTime
import com.example.model.MedicalAppointment
import com.example.model.MedicationEntry
import com.example.model.MoodState
import com.example.model.PainLocation
import com.example.model.ReliefLevel
import com.example.ui.screens.findFragmentActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches EndoCare`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("EndoCare", appName)
    }

    @Test
    fun `flexible cycle analytics handles irregular endometriosis cycles`() {
        val today = EndoDate(2026, 12, 6)
        val logs = mapOf(
            "2026-09-20" to DailyLog("2026-09-20", isPeriodStart = true, flowIntensity = FlowIntensity.MODERATE, painLevel = 7),
            "2026-09-21" to DailyLog("2026-09-21", flowIntensity = FlowIntensity.HEAVY, painLevel = 8, endoBelly = EndoBellyLevel.INTENSE),
            "2026-09-23" to DailyLog("2026-09-23", isPeriodEnd = true, flowIntensity = FlowIntensity.LIGHT),
            // 25-day cycle
            "2026-10-15" to DailyLog("2026-10-15", isPeriodStart = true, flowIntensity = FlowIntensity.MODERATE, painLevel = 6),
            "2026-10-18" to DailyLog("2026-10-18", isPeriodEnd = true, flowIntensity = FlowIntensity.SPOTTING),
            // 35-day cycle
            "2026-11-19" to DailyLog(
                dateIso = "2026-11-19",
                isPeriodStart = true,
                flowIntensity = FlowIntensity.HEAVY,
                painLevel = 9,
                painLocations = listOf(PainLocation.PELVIC, PainLocation.LUMBAR),
                endoBelly = EndoBellyLevel.SEVERE,
                fatigueLevel = 5,
                mood = MoodState.LOW,
                medications = listOf(
                    MedicationEntry("m1", "Ibuprofeno", "400mg", "09:00", ReliefLevel.GOOD, false)
                )
            ),
            "2026-11-23" to DailyLog("2026-11-23", isPeriodEnd = true, flowIntensity = FlowIntensity.LIGHT)
        )

        val insights = CycleAnalyticsEngine.computeCycleInsights(logs, today)
        assertEquals(3, insights.episodes.size)
        assertEquals(25, insights.minCycleLengthDays)
        assertEquals(35, insights.maxCycleLengthDays)
        assertEquals(30, insights.averageCycleLengthDays)

        val report = CycleAnalyticsEngine.buildThreeMonthClinicalReport(logs, "Ana", today)
        assertEquals(4, report.painDays)
        assertEquals(4, report.intensePainDays)
        assertEquals(9, report.maxPainRecorded)
        assertEquals(1, report.medicationStats.size)

        val plainText = ClinicalReportExporter.formatAsPlainText(report)
        assertTrue(plainText.contains("Ana"))
        assertTrue(plainText.contains("25–35 días"))
    }

    @Test
    fun `datastore repository persists logs food and appointments locally`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        val log = DailyLog(
            dateIso = "2026-12-06",
            painLevel = 6,
            painLocations = listOf(PainLocation.PELVIC, PainLocation.INTESTINAL),
            endoBelly = EndoBellyLevel.MODERATE,
            notes = "Calor local ayudó"
        )
        repo.saveDailyLog(log)
        repo.addFoodLogToDate(
            "2026-12-06",
            FoodLogEntry("f1", "Lácteos", MealTime.BREAKFAST, DigestiveReaction.BLOATED)
        )
        repo.saveAppointments(
            listOf(
                MedicalAppointment("a1", "Dra. López", "2026-12-20", 10, 30, 1440, "Llevar ecografía")
            )
        )
        repo.setPinCode("2580")

        val storedLogs = repo.dailyLogsFlow.first()
        assertEquals(6, storedLogs["2026-12-06"]?.painLevel)
        assertEquals(1, storedLogs["2026-12-06"]?.foodLogs?.size)

        val storedAppointments = repo.appointmentsFlow.first()
        assertEquals(1, storedAppointments.size)
        assertEquals("Dra. López", storedAppointments.first().title)

        val settings = repo.settingsFlow.first()
        assertTrue(settings.hasPinLock)
        assertTrue(EndoCareRepository.verifyPin("2580", settings.pinHash))
        assertFalse(EndoCareRepository.verifyPin("0000", settings.pinHash))

        val encoded = LocalJsonSerializer.encodeLogs(storedLogs)
        val decoded = LocalJsonSerializer.decodeLogs(encoded)
        assertEquals(storedLogs["2026-12-06"]?.foodLogs?.first()?.name, decoded["2026-12-06"]?.foodLogs?.first()?.name)
    }

    @Test
    fun `nutrition trigger insights and consultation questions adapt to symptoms`() {
        val today = EndoDate(2026, 12, 6)
        val logs = mapOf(
            "2026-12-01" to DailyLog(
                dateIso = "2026-12-01",
                painLevel = 8,
                painLocations = listOf(PainLocation.PELVIC, PainLocation.INTESTINAL),
                endoBelly = EndoBellyLevel.INTENSE,
                fatigueLevel = 4,
                foodLogs = listOf(FoodLogEntry("f1", "Café", MealTime.BREAKFAST, DigestiveReaction.BLOATED))
            ),
            "2026-12-03" to DailyLog(
                dateIso = "2026-12-03",
                painLevel = 7,
                painLocations = listOf(PainLocation.INTESTINAL),
                endoBelly = EndoBellyLevel.SEVERE,
                fatigueLevel = 5,
                foodLogs = listOf(FoodLogEntry("f2", "Café", MealTime.BREAKFAST, DigestiveReaction.BLOATED))
            ),
            "2026-12-05" to DailyLog(
                dateIso = "2026-12-05",
                painLevel = 6,
                fatigueLevel = 4
            )
        )

        val triggers = NutritionCatalog.extractTriggerInsights(logs)
        assertEquals(1, triggers.size)
        assertEquals("Café", triggers.first().foodName)
        assertEquals(2, triggers.first().bloatedCount)

        val questions = ConsultationQuestionsEngine.generateQuestions(logs, today)
        assertTrue(questions.size in 3..5)
        assertTrue(questions.any { it.contains("intestinal", ignoreCase = true) })
        assertTrue(questions.any { it.contains("endo belly", ignoreCase = true) })
    }

    @Test
    fun `wellness ai prompt includes only today symptoms`() {
        val assistant = WellnessAiAssistant()
        val todayLog = DailyLog(
            dateIso = "2026-12-06",
            painLevel = 7,
            painLocations = listOf(PainLocation.PELVIC),
            endoBelly = EndoBellyLevel.INTENSE,
            fatigueLevel = 4,
            mood = MoodState.SENSITIVE,
            notes = "Dato personal privado que no debe enviarse"
        )
        val prompt = assistant.buildTodaySymptomsPrompt(todayLog)
        assertTrue(prompt.contains("7/10"))
        assertTrue(prompt.contains("Intensa"))
        assertFalse(prompt.contains("Dato personal privado"))
    }

    @Test
    fun `file provider resolves clinical report path`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val reportsDir = java.io.File(context.cacheDir, "reports").apply { mkdirs() }
        val dummyPdf = java.io.File(reportsDir, "EndoCare_Reporte_Clinico_90d.pdf").apply {
            writeText("%PDF-1.4")
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            dummyPdf
        )
        assertNotNull(uri)
        assertTrue(uri.toString().contains("EndoCare_Reporte_Clinico_90d.pdf"))
    }

    @Test
    fun `romantic secret code accepts 050725 and 05 slash 07 slash 25`() {
        assertTrue(com.example.ui.screens.isRomanticSecretCode("050725"))
        assertTrue(com.example.ui.screens.isRomanticSecretCode("05/07/25"))
        assertFalse(com.example.ui.screens.isRomanticSecretCode("123456"))
    }

    @Test
    fun `anti inflammatory recipe catalog has at least 12 categorized recipes with steps`() {
        val recipes = NutritionCatalog.recipeIdeas
        assertTrue(recipes.size >= 12)
        val categories = com.example.domain.RecipeCategory.entries
            .filter { it != com.example.domain.RecipeCategory.ALL }
        categories.forEach { category ->
            val matching = NutritionCatalog.filterRecipes(
                category = category,
                symptomFilter = com.example.domain.NutritionSymptomFilter.ALL
            )
            assertTrue("Category ${category.label} should have recipes", matching.isNotEmpty())
        }
        assertTrue(recipes.all { it.ingredients.isNotEmpty() && it.steps.isNotEmpty() && it.keyBenefits.isNotEmpty() })

        val sample = recipes.first()
        val whatsappText = com.example.export.RecipeExporter.formatForWhatsAppShare(sample)
        assertTrue(whatsappText.contains(sample.title))
        assertTrue(whatsappText.contains(sample.ingredients.first()))
        assertTrue(com.example.export.RecipeExporter.suggestedPdfFileName(sample).endsWith(".pdf"))
    }

    @Test
    fun `gentle stretches catalog has 6 pelvic postures of 45 seconds`() {
        val postures = com.example.domain.GentleStretchesCatalog.postures
        assertEquals(6, postures.size)
        assertTrue(postures.all { it.durationSeconds == 45 && it.steps.size >= 3 && it.pelvicBenefit.isNotBlank() })
    }

    @Test
    fun `ai recipe generator builds prompt and parses structured json`() {
        val generator = com.example.ai.AiRecipeGenerator()
        val prompt = generator.buildRecipePrompt("salmón, calabacín, jengibre", "inflamación abdominal")
        assertTrue(prompt.contains("salmón, calabacín, jengibre"))
        assertTrue(prompt.contains("inflamación abdominal"))

        val json = """
            {
              "title": "Salmón tibio al jengibre con calabacín",
              "mealType": "Cena Ligera",
              "prepMinutes": 18,
              "keyBenefits": ["Rico en Omega-3", "Digestión suave"],
              "benefit": "Ayuda a desinflamar y aportar proteínas fáciles de digerir.",
              "ingredients": ["1 lomo de salmón", "1 calabacín", "1 cdta. jengibre"],
              "steps": ["Cocina el calabacín al vapor.", "Dora suavemente el salmón con jengibre.", "Sirve tibio."]
            }
        """.trimIndent()
        val parsed = generator.parseRecipeJson(json)
        assertEquals("Salmón tibio al jengibre con calabacín", parsed.title)
        assertEquals(com.example.domain.RecipeCategory.LIGHT_DINNER, parsed.category)
        assertEquals(18, parsed.prepMinutes)
        assertEquals(3, parsed.ingredients.size)
        assertEquals(3, parsed.steps.size)
    }

    @Test
    fun `hydration sleep and energy indicators appear in clinical report`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        val today = EndoDate(2026, 12, 6)
        val log1 = DailyLog(
            dateIso = "2026-12-05",
            painLevel = 4,
            waterGlasses = 6,
            calmingInfusions = 2,
            sleepQuality = 4,
            energyLevel = 3
        )
        val log2 = DailyLog(
            dateIso = "2026-12-06",
            painLevel = 5,
            waterGlasses = 8,
            calmingInfusions = 4,
            sleepQuality = 2,
            energyLevel = 5
        )
        repo.saveDailyLog(log1)
        repo.saveDailyLog(log2)

        val storedLogs = repo.dailyLogsFlow.first()
        assertEquals(8, storedLogs["2026-12-06"]?.waterGlasses)
        assertEquals(4, storedLogs["2026-12-06"]?.calmingInfusions)
        assertEquals(2, storedLogs["2026-12-06"]?.sleepQuality)
        assertEquals(5, storedLogs["2026-12-06"]?.energyLevel)

        val report = CycleAnalyticsEngine.buildThreeMonthClinicalReport(storedLogs, "Sofía", today)
        assertEquals(2, report.hydrationDaysLogged)
        assertEquals(2, report.sleepDaysLogged)
        assertEquals(2, report.energyDaysLogged)
        assertEquals(7.0f, report.averageWaterGlasses, 0.01f)
        assertEquals(3.0f, report.averageInfusions, 0.01f)
        assertEquals(3.0f, report.averageSleepQuality, 0.01f)
        assertEquals(4.0f, report.averageEnergyLevel, 0.01f)

        val plainText = ClinicalReportExporter.formatAsPlainText(report)
        assertTrue(plainText.contains("Hidratación"))
        assertTrue(plainText.contains("Calidad promedio de sueño"))
        assertTrue(plainText.contains("Nivel promedio de energía"))
    }

    @Test
    fun `medical vault documents persist and resolve via fileprovider`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        // Robolectric assigns a fresh temp dataDir per test, while FileProvider caches roots statically.
        runCatching {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            @Suppress("UNCHECKED_CAST")
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }

        val vaultFile = com.example.data.MedicalVaultStorage.getLocalFile(context, "doc_test_ultra.pdf")
        vaultFile.writeText("%PDF-1.4\n%EndoCare test ultrasound")

        val doc = com.example.model.MedicalDocumentEntry(
            id = "doc_1",
            title = "Ultrasonido pélvico control",
            category = com.example.model.MedicalDocumentCategory.ULTRASOUND,
            dateIso = "2026-12-01",
            localFileName = "doc_test_ultra.pdf",
            mimeType = "application/pdf",
            notes = "Sin hallazgos agudos"
        )
        repo.saveMedicalDocuments(listOf(doc))

        val stored = repo.medicalDocumentsFlow.first()
        assertEquals(1, stored.size)
        assertEquals("Ultrasonido pélvico control", stored.first().title)
        assertEquals(com.example.model.MedicalDocumentCategory.ULTRASOUND, stored.first().category)

        val uri = com.example.data.MedicalVaultStorage.getShareableUri(context, "doc_test_ultra.pdf")
        assertNotNull(uri)
        assertTrue(uri.toString().contains("doc_test_ultra.pdf"))

        val encoded = LocalJsonSerializer.encodeMedicalDocuments(stored)
        val decoded = LocalJsonSerializer.decodeMedicalDocuments(encoded)
        assertEquals(stored, decoded)
    }

    @Test
    fun `full json backup export and restore preserves logs reminders appointments and documents`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        repo.updateSettings {
            it.copy(
                patientAlias = "Valeria",
                themePreference = com.example.model.ThemePreference.LIGHT
            )
        }
        repo.saveDailyLog(
            DailyLog(
                dateIso = "2026-12-04",
                painLevel = 6,
                waterGlasses = 7,
                calmingInfusions = 2,
                sleepQuality = 4,
                energyLevel = 3,
                notes = "Día estable"
            )
        )
        repo.saveReminders(
            listOf(
                com.example.model.MedicationReminder("rem_1", "Magnesio bisglicinato", 21, 30, true)
            )
        )
        repo.saveAppointments(
            listOf(
                MedicalAppointment("apt_1", "Control Ginecológico", "2026-12-18", 9, 15, 1440, "Llevar estudios")
            )
        )
        repo.saveMedicalDocuments(
            listOf(
                com.example.model.MedicalDocumentEntry(
                    id = "m_1",
                    title = "Laboratorio CA-125",
                    category = com.example.model.MedicalDocumentCategory.LAB,
                    dateIso = "2026-12-02",
                    localFileName = "doc_lab.pdf",
                    mimeType = "application/pdf"
                )
            )
        )

        val backupJson = repo.exportFullBackupJson("2026-12-06")
        val decodedPayload = LocalJsonSerializer.decodeFullBackup(backupJson)
        assertNotNull(decodedPayload)
        assertEquals("Valeria", decodedPayload?.patientAlias)
        assertEquals(1, decodedPayload?.dailyLogs?.size)
        assertEquals(1, decodedPayload?.reminders?.size)
        assertEquals(1, decodedPayload?.appointments?.size)
        assertEquals(1, decodedPayload?.medicalDocuments?.size)

        // Wipe and restore
        repo.clearAllLocalData()
        assertTrue(repo.dailyLogsFlow.first().isEmpty())

        repo.restoreFullBackup(decodedPayload!!)
        val restoredLogs = repo.dailyLogsFlow.first()
        val restoredSettings = repo.settingsFlow.first()
        assertEquals(7, restoredLogs["2026-12-04"]?.waterGlasses)
        assertEquals(4, restoredLogs["2026-12-04"]?.sleepQuality)
        assertEquals("Valeria", restoredSettings.patientAlias)
        assertEquals(com.example.model.ThemePreference.LIGHT, restoredSettings.themePreference)
        assertEquals(1, repo.remindersFlow.first().size)
        assertEquals(1, repo.appointmentsFlow.first().size)
        assertEquals(1, repo.medicalDocumentsFlow.first().size)
    }

    @Test
    fun `github updater compares tags against versionName and datastore lastInstalledVersion`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        assertTrue(com.example.update.GitHubUpdateManager.compareVersions("v1.0.2", "1.0") > 0)
        assertTrue(com.example.update.GitHubUpdateManager.compareVersions("v1.0.10", "v1.0.2") > 0)
        assertEquals(0, com.example.update.GitHubUpdateManager.compareVersions("v1.0.0", "1.0"))

        // If DataStore has no newer installed tag yet, v1.0.2 is newer than 1.0
        assertTrue(
            com.example.update.GitHubUpdateManager.isNewerThanInstalled(
                remoteTag = "v1.0.2",
                currentVersionName = "1.0",
                savedInstalledVersion = ""
            )
        )

        // Persist v1.0.2 in DataStore -> avoids duplicate prompts even if BuildConfig.VERSION_NAME is 1.0
        repo.updateSettings {
            it.copy(
                lastInstalledVersion = "v1.0.2",
                githubUpdateRepo = com.example.model.DEFAULT_GITHUB_REPO
            )
        }
        val storedSettings = repo.settingsFlow.first()
        assertEquals("v1.0.2", storedSettings.lastInstalledVersion)
        assertEquals("neka160925-code/Endocare", storedSettings.githubUpdateRepo)

        assertFalse(
            com.example.update.GitHubUpdateManager.isNewerThanInstalled(
                remoteTag = "v1.0.2",
                currentVersionName = "1.0",
                savedInstalledVersion = storedSettings.lastInstalledVersion
            )
        )
        assertTrue(
            com.example.update.GitHubUpdateManager.isNewerThanInstalled(
                remoteTag = "v1.0.3",
                currentVersionName = "1.0",
                savedInstalledVersion = storedSettings.lastInstalledVersion
            )
        )
    }

    @Test
    fun `github release json parser extracts app debug apk asset and fileprovider resolves it`() {
        val sampleJson = """
            {
              "tag_name": "v1.0.4",
              "name": "EndoCare v1.0.4",
              "body": "- Bóveda médica privada\n- Control de hidratación y sueño",
              "published_at": "2026-12-06T20:00:00Z",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 18450000,
                  "browser_download_url": "https://github.com/neka160925-code/endocare/releases/download/v1.0.4/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val release = com.example.update.GitHubUpdateManager.parseLatestReleaseJson(sampleJson)
        assertNotNull(release)
        assertEquals("v1.0.4", release?.tagName)
        assertEquals("app-debug.apk", release?.apkFileName)
        assertTrue(release?.notes?.contains("Bóveda médica") == true)

        val context = ApplicationProvider.getApplicationContext<Context>()
        runCatching {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            @Suppress("UNCHECKED_CAST")
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }

        val apkFile = com.example.update.GitHubUpdateManager.targetApkFile(context, release!!)
        apkFile.writeText("PK-dummy-apk")
        val uri = com.example.update.GitHubUpdateManager.getFileProviderUri(context, apkFile)
        assertNotNull(uri)
        assertTrue(uri.toString().contains("EndoCare-v1.0.4.apk"))

        val installIntent = com.example.update.GitHubUpdateManager.buildInstallApkIntent(uri)
        assertEquals("application/vnd.android.package-archive", installIntent.type)
    }

    @Test
    fun `karen personalization applies to greetings ai prompts settings and clinical report`() {
        val defaults = com.example.model.AppSettings()
        assertEquals("Karen", defaults.patientAlias)

        val morning = com.example.ui.screens.buildPersonalizedGreeting(8)
        val afternoon = com.example.ui.screens.buildPersonalizedGreeting(15)
        val night = com.example.ui.screens.buildPersonalizedGreeting(22)
        assertEquals("Buenos días, Karen 🌸", morning.title)
        assertEquals("Buenas tardes, Karen 💜", afternoon.title)
        assertEquals("Buenas noches, Karen ✨", night.title)
        assertTrue(morning.motivation.isNotBlank())
        assertTrue(afternoon.motivation.isNotBlank())
        assertTrue(night.motivation.isNotBlank())

        val wellnessPrompt = WellnessAiAssistant().buildTodaySymptomsPrompt(
            DailyLog(dateIso = "2026-12-06", painLevel = 5)
        )
        assertTrue(wellnessPrompt.contains("Karen"))

        val recipePrompt = com.example.ai.AiRecipeGenerator().buildRecipePrompt("calabacín, jengibre")
        assertTrue(recipePrompt.contains("Karen"))

        val report = CycleAnalyticsEngine.buildThreeMonthClinicalReport(
            logs = emptyMap(),
            patientAlias = "",
            today = EndoDate(2026, 12, 6)
        )
        assertEquals("Karen", report.patientAlias)
        assertTrue(ClinicalReportExporter.formatAsPlainText(report).contains("Paciente: Karen"))
    }

    @Test
    fun `findFragmentActivity unwraps nested ContextWrapper safely`() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val wrappedApp = android.content.ContextWrapper(android.content.ContextWrapper(appContext))
        assertEquals(null, wrappedApp.findFragmentActivity())

        val activity = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).get()
        val wrappedActivity = android.content.ContextWrapper(android.content.ContextWrapper(activity))
        assertEquals(activity, wrappedActivity.findFragmentActivity())
    }
}
