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

    @Test
    fun `medical glossary includes all six required endometriosis terms in plain spanish`() {
        val entries = com.example.ui.screens.MedicalGlossaryCatalog.entries
        val terms = entries.map { it.term.lowercase() }
        val expectedTerms = listOf(
            "endometrioma",
            "adenomiosis",
            "adherencias",
            "suelo pélvico",
            "ca-125",
            "ultrasonido endovaginal"
        )
        expectedTerms.forEach { expected ->
            assertTrue("Missing glossary term: $expected", terms.any { it.contains(expected) })
        }
        assertTrue(entries.all { it.plainExplanation.isNotBlank() && it.studyContext.isNotBlank() })
    }

    @Test
    fun `medication efficacy breakdown summarizes mucho alivio parcial and sin cambio in clinical report`() {
        val today = EndoDate(2026, 12, 6)
        val logs = mapOf(
            "2026-12-01" to DailyLog(
                dateIso = "2026-12-01",
                painLevel = 7,
                medications = listOf(
                    MedicationEntry("m1", "Naproxeno", "500mg", "08:00", ReliefLevel.GREAT, false),
                    MedicationEntry("m2", "Paracetamol", "500mg", "14:00", ReliefLevel.NONE, false)
                )
            ),
            "2026-12-03" to DailyLog(
                dateIso = "2026-12-03",
                painLevel = 6,
                medications = listOf(
                    MedicationEntry("m3", "Naproxeno", "500mg", "09:00", ReliefLevel.MODERATE, false),
                    MedicationEntry("m4", "Naproxeno", "500mg", "20:00", ReliefLevel.GOOD, false)
                )
            )
        )

        val report = CycleAnalyticsEngine.buildThreeMonthClinicalReport(logs, "Karen", today)
        val naproxeno = report.medicationStats.first { it.name == "Naproxeno" }
        assertEquals(3, naproxeno.timesUsed)
        assertEquals(2, naproxeno.muchReliefCount)
        assertEquals(1, naproxeno.partialReliefCount)
        assertEquals(0, naproxeno.noChangeCount)
        assertTrue(naproxeno.efficacySummary().contains("Mucho alivio: 2"))
        assertTrue(naproxeno.efficacySummary().contains("Alivio parcial: 1"))

        val paracetamol = report.medicationStats.first { it.name == "Paracetamol" }
        assertEquals(1, paracetamol.noChangeCount)
        assertTrue(paracetamol.efficacySummary().contains("Sin cambio: 1"))

        val plainText = ClinicalReportExporter.formatAsPlainText(report)
        assertTrue(plainText.contains("Mucho alivio: 2"))
        assertTrue(plainText.contains("Alivio parcial: 1"))
        assertTrue(plainText.contains("Sin cambio: 1"))
    }

    @Test
    fun `app shortcuts resources and intent actions resolve properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Registrar dolor hoy", context.getString(R.string.shortcut_log_pain_long))
        assertEquals("Modo Día Difícil 💜", context.getString(R.string.shortcut_hard_day_long))

        val parser = context.resources.getXml(R.xml.shortcuts)
        val actionsFound = mutableListOf<String>()
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "intent") {
                val action = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "action")
                if (!action.isNullOrBlank()) actionsFound.add(action)
            }
            event = parser.next()
        }
        assertTrue(actionsFound.contains(MainActivity.ACTION_LOG_PAIN_TODAY))
        assertTrue(actionsFound.contains(MainActivity.ACTION_HARD_DAY_MODE))

        assertEquals(
            MainActivity.ACTION_LOG_PAIN_TODAY,
            MainActivity.extractShortcutAction(android.content.Intent(MainActivity.ACTION_LOG_PAIN_TODAY))
        )
        assertEquals(
            MainActivity.ACTION_HARD_DAY_MODE,
            MainActivity.extractShortcutAction(android.content.Intent(MainActivity.ACTION_HARD_DAY_MODE))
        )
        assertEquals(
            null,
            MainActivity.extractShortcutAction(android.content.Intent(android.content.Intent.ACTION_MAIN))
        )
        assertEquals(
            MainActivity.ACTION_OPEN_LOVE_CORNER,
            MainActivity.extractShortcutAction(android.content.Intent(MainActivity.ACTION_OPEN_LOVE_CORNER))
        )
    }

    @Test
    fun `love corner palette has 14 colors and role codes are distinct`() {
        val colors = com.example.model.LoveCornerPalette.colors
        assertEquals(14, colors.size)
        assertEquals(14, colors.map { it.name }.distinct().size)

        assertTrue(com.example.ui.screens.isRomanticSecretCode("05/07/25"))
        assertFalse(com.example.ui.screens.isRomanticSecretCode("092505"))
        assertTrue(com.example.ui.screens.isSenderMasterCode("092505"))
        assertFalse(com.example.ui.screens.isSenderMasterCode("050725"))
    }

    @Test
    fun `love card toCreateMap aligns with firestore rules and renders strokes`() {
        val card = com.example.model.LoveCard(
            id = "should_not_appear_in_create_map",
            authorUid = "uid_123",
            roomCode = com.example.model.LOVE_CORNER_ROOM_CODE,
            senderLabel = "N ❤️",
            canvasTheme = com.example.model.CanvasBackgroundTheme.NIGHT.wireValue,
            noteText = "Te amo mucho, Karen",
            drawingBase64 = "ZmFrZQ==",
            photoBase64 = ""
        )
        val map = card.toCreateMap()
        assertFalse(map.containsKey("id"))
        assertFalse(map.containsKey("photoBase64"))
        assertEquals("uid_123", map["authorUid"])
        assertEquals(com.example.model.LOVE_CORNER_ROOM_CODE, map["roomCode"])
        assertEquals("N ❤️", map["senderLabel"])
        assertEquals("night", map["canvasTheme"])
        assertEquals("Te amo mucho, Karen", map["noteText"])
        assertTrue(map.containsKey("createdAt"))
        assertTrue(map.containsKey("updatedAt"))

        val strokes = listOf(
            com.example.model.NormalizedStroke(
                points = listOf(
                    androidx.compose.ui.geometry.Offset(0.2f, 0.2f),
                    androidx.compose.ui.geometry.Offset(0.8f, 0.8f)
                ),
                colorArgb = com.example.model.LoveCornerPalette.colors.first().argb,
                widthRatio = com.example.model.BrushThickness.MEDIUM.relativeRatio,
                isEraser = false
            )
        )
        val renderedBase64 = com.example.export.LoveCornerImageUtils.renderStrokesToBase64(
            strokes = strokes,
            theme = com.example.model.CanvasBackgroundTheme.CREAM
        )
        assertNotNull(renderedBase64)
        val decoded = com.example.export.LoveCornerImageUtils.decodeBase64ToBitmap(renderedBase64)
        assertNotNull(decoded)
    }

    @Test
    fun `love corner notification deduplication ignores self sent and already seen cards`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        repo.markLoveCardsSeen(1_000L)
        assertEquals(1_000L, repo.lastSeenLoveCardMillisFlow.first())

        // Older or equal timestamp -> should NOT notify
        assertFalse(repo.shouldNotifyForLoveCard("card_old", 900L))
        assertFalse(repo.shouldNotifyForLoveCard("card_equal", 1_000L))

        // Card sent by self -> should NOT notify
        repo.recordSentLoveCardId("card_self", 2_000L)
        assertFalse(repo.shouldNotifyForLoveCard("card_self", 2_100L))

        // New incoming card -> notifies once, then deduplicates
        assertTrue(repo.shouldNotifyForLoveCard("card_incoming", 3_000L))
        assertFalse(repo.shouldNotifyForLoveCard("card_incoming", 3_000L))
    }

    @Test
    fun `findNewestUnseenLoveCard detects unseen incoming message for home surprise popup`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EndoCareRepository(context)
        repo.clearAllLocalData()

        repo.markLoveCardsSeen(1_000L)
        assertEquals(1_000L, repo.lastSeenBuzonTimestampFlow.first())

        repo.recordSentLoveCardId("card_self", 2_500L)
        val cards = listOf(
            com.example.model.LoveCard(
                id = "card_old",
                createdAt = com.google.firebase.Timestamp(0, 500_000_000)
            ),
            com.example.model.LoveCard(
                id = "card_self",
                createdAt = com.google.firebase.Timestamp(2, 500_000_000)
            ),
            com.example.model.LoveCard(
                id = "card_from_n",
                senderLabel = "N ❤️",
                noteText = "Sorpresa de hoy",
                createdAt = com.google.firebase.Timestamp(4, 0)
            )
        )

        val unseen = repo.findNewestUnseenLoveCard(cards)
        assertNotNull(unseen)
        assertEquals("card_from_n", unseen?.id)

        repo.markLoveCardsSeen(4_000L)
        assertEquals(null, repo.findNewestUnseenLoveCard(cards))

        assertEquals(
            "Para ti, con todo mi amor",
            com.example.ui.screens.RomanticDedicationConfig.DEDICATION_TITLE
        )
        assertEquals(
            "Esta app la hice pensando en cómo ayudarte y llevar un mejor control de tu ciclo; espero que cada vez que veas la app y las recomendaciones que te da, recuerdes lo mucho que te amo.",
            com.example.ui.screens.RomanticDedicationConfig.DEDICATION_BODY
        )
        assertEquals(
            "— N & K ❤️",
            com.example.ui.screens.RomanticDedicationConfig.DEDICATION_SIGNATURE
        )
        assertEquals(
            "Siempre que entres aquí quiero que veas algo bonito para alegrarte el día. Te amo ❤️",
            com.example.ui.screens.RomanticDedicationConfig.LOVE_CORNER_WELCOME_BODY
        )
    }

    @Test
    fun `splash screen duration is 1500ms and direct apk downloader reuses intact cached apk`() {
        assertEquals(1500L, com.example.ui.screens.SPLASH_DISPLAY_DURATION_MS)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val dummySize = 120_000L
        val release = com.example.update.GitHubReleaseInfo(
            tagName = "v1.0.9",
            title = "EndoCare v1.0.9",
            notes = "Mejora de velocidad",
            apkDownloadUrl = "https://example.invalid/app-debug.apk",
            apkFileName = "app-debug.apk",
            apkSizeBytes = dummySize,
            publishedAt = "2026-12-06"
        )
        val cachedFile = com.example.update.GitHubUpdateManager.targetApkFile(context, release)
        cachedFile.writeBytes(ByteArray(dummySize.toInt()) { 1 })

        var reportedPercent = -1
        val result = com.example.update.GitHubUpdateManager.downloadApkDirectFast(context, release) { pct, _ ->
            reportedPercent = pct
        }
        assertTrue(result.isSuccess)
        assertEquals(100, reportedPercent)
        assertEquals(cachedFile.absolutePath, result.getOrNull()?.absolutePath)
        cachedFile.delete()
    }

    @Test
    fun `love corner async bitmap decoder caches bitmaps in LruCache off main thread`() = runTest {
        com.example.export.LoveCornerImageUtils.clearBitmapCache()
        val strokes = listOf(
            com.example.model.NormalizedStroke(
                points = listOf(
                    androidx.compose.ui.geometry.Offset(0.15f, 0.25f),
                    androidx.compose.ui.geometry.Offset(0.85f, 0.75f)
                ),
                colorArgb = com.example.model.LoveCornerPalette.colors.first().argb,
                widthRatio = com.example.model.BrushThickness.FINE.relativeRatio,
                isEraser = false
            )
        )
        val base64 = com.example.export.LoveCornerImageUtils.renderStrokesToBase64(
            strokes = strokes,
            theme = com.example.model.CanvasBackgroundTheme.NIGHT
        )
        assertNotNull(base64)
        assertEquals(null, com.example.export.LoveCornerImageUtils.getCachedBitmap(base64))

        val firstDecode = com.example.export.LoveCornerImageUtils.decodeBase64ToBitmapAsync(base64)
        assertNotNull(firstDecode)

        val cached = com.example.export.LoveCornerImageUtils.getCachedBitmap(base64)
        assertNotNull(cached)
        assertTrue(firstDecode === cached)

        val secondDecode = com.example.export.LoveCornerImageUtils.decodeBase64ToBitmapAsync(base64)
        assertTrue(firstDecode === secondDecode)
    }

    @Test
    fun `love corner repository limits query to 25 and generates valid descending doc ids`() {
        assertEquals(25L, com.example.data.LoveCornerRepository.LOVE_CORNER_QUERY_LIMIT)
        val olderId = com.example.data.LoveCornerRepository.generateChronologicalDescDocId(1_700_000_000_000L)
        val newerId = com.example.data.LoveCornerRepository.generateChronologicalDescDocId(1_700_000_005_000L)
        val regex = Regex("^[a-zA-Z0-9_\\-]+$")
        assertTrue(regex.matches(olderId))
        assertTrue(regex.matches(newerId))
        assertTrue("Newer document ID must sort before older ID for limit(25)", newerId < olderId)
    }

    @Test
    fun `love corner drawing compresses strictly as JPEG under 150KB and 500px max edge with 25s upload timeout`() = runTest {
        assertEquals(25_000L, com.example.data.LoveCornerRepository.UPLOAD_TIMEOUT_MS)
        assertEquals(500, com.example.export.LoveCornerImageUtils.MAX_UPLOAD_EDGE_PX)
        assertEquals(75, com.example.export.LoveCornerImageUtils.JPEG_UPLOAD_QUALITY)
        assertTrue(com.example.export.LoveCornerImageUtils.MAX_PHOTO_UPLOAD_BASE64_CHARS < 250_000)

        val strokes = listOf(
            com.example.model.NormalizedStroke(
                points = listOf(
                    androidx.compose.ui.geometry.Offset(0.1f, 0.1f),
                    androidx.compose.ui.geometry.Offset(0.5f, 0.8f),
                    androidx.compose.ui.geometry.Offset(0.9f, 0.2f)
                ),
                colorArgb = com.example.model.LoveCornerPalette.colors[2].argb,
                widthRatio = com.example.model.BrushThickness.THICK.relativeRatio,
                isEraser = false
            )
        )
        val base64 = com.example.export.LoveCornerImageUtils.renderStrokesToBase64Async(
            strokes = strokes,
            theme = com.example.model.CanvasBackgroundTheme.CREAM
        )
        assertNotNull(base64)
        val rawBytes = android.util.Base64.decode(base64!!, android.util.Base64.NO_WRAP)
        // Verify JPEG magic header 0xFF 0xD8 (never PNG)
        assertEquals(0xFF.toByte(), rawBytes[0])
        assertEquals(0xD8.toByte(), rawBytes[1])
        assertTrue(rawBytes.size < 150 * 1024)
        assertTrue(base64.length < 250_000)

        val decoded = com.example.export.LoveCornerImageUtils.decodeBase64ToBitmap(base64)
        assertNotNull(decoded)
        assertTrue(maxOf(decoded!!.width, decoded.height) <= 500)

        // Verify MIME data-URI header is stripped before decoding
        val withMimePrefix = "data:image/jpeg;base64,$base64"
        assertEquals(base64, com.example.export.LoveCornerImageUtils.stripMimeHeader(withMimePrefix))
        val decodedFromMime = com.example.export.LoveCornerImageUtils.decodeBase64ToBitmap(withMimePrefix)
        assertNotNull(decodedFromMime)
        assertEquals(decoded.width, decodedFromMime!!.width)
        assertEquals(decoded.height, decodedFromMime.height)

        val (finalDrawing, finalPhoto) = com.example.export.LoveCornerImageUtils.ensureCombinedPayloadUnder300Kb(
            drawingBase64 = base64,
            photoBase64 = base64,
            noteText = "Nota de cariño para Karen"
        )
        val totalLen = (finalDrawing?.length ?: 0) + (finalPhoto?.length ?: 0)
        assertTrue(totalLen <= com.example.export.LoveCornerImageUtils.MAX_TOTAL_DOCUMENT_BYTES)
    }

    @Test
    fun `love corner notification channel uses IMPORTANCE_HIGH with sound vibration and 1 minute worker interval`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.reminders.LoveCornerNotificationHelper.ensureNotificationChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channel = manager.getNotificationChannel(com.example.reminders.LoveCornerNotificationHelper.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertTrue(channel.shouldVibrate())
        assertNotNull(channel.sound)
        assertEquals(1L, com.example.reminders.LoveCornerNotificationHelper.ONE_MINUTE_INTERVAL_MINUTES)
    }

    @Test
    fun `anonymous auth helper runs signInAnonymously automatically caches failure backoff and builds direct base64 firestore payload`() = runTest {
        com.example.auth.GoogleAuthHelper.resetAuthBackoff()
        assertEquals(8_000L, com.example.auth.GoogleAuthHelper.ANON_AUTH_TIMEOUT_MS)
        assertEquals(25_000L, com.example.data.LoveCornerRepository.UPLOAD_TIMEOUT_MS)

        // 1) Reuses an active UID without invoking signInAnonymously again
        var signInCalls = 0
        val existingResult = com.example.auth.GoogleAuthHelper.resolveAnonymousUid(
            currentUidProvider = { "anon_existing_01" },
            signInAnonymouslyAction = {
                signInCalls++
                "anon_unused"
            }
        )
        assertTrue(existingResult.isSuccess)
        assertEquals("anon_existing_01", existingResult.getOrNull())
        assertEquals(0, signInCalls)

        // 2) Automatically signs in anonymously when currentUser is null
        var currentUid: String? = null
        val autoSignInResult = com.example.auth.GoogleAuthHelper.resolveAnonymousUid(
            currentUidProvider = { currentUid },
            signInAnonymouslyAction = {
                signInCalls++
                currentUid = "anon_karen_n_050725"
                currentUid
            }
        )
        assertTrue(autoSignInResult.isSuccess)
        assertEquals("anon_karen_n_050725", autoSignInResult.getOrNull())
        assertEquals(1, signInCalls)

        // 3) Deduplicates rapid retries during cooldown and retries immediately when forceRetry = true
        var failCalls = 0
        var clockMs = 10_000L
        val firstFail = com.example.auth.GoogleAuthHelper.resolveAnonymousUid(
            currentUidProvider = { null },
            signInAnonymouslyAction = {
                failCalls++
                throw IllegalStateException("Red no disponible")
            },
            nowMsProvider = { clockMs }
        )
        assertTrue(firstFail.isFailure)
        assertEquals(1, failCalls)

        clockMs += 1_000L
        val throttledFail = com.example.auth.GoogleAuthHelper.resolveAnonymousUid(
            currentUidProvider = { null },
            signInAnonymouslyAction = {
                failCalls++
                "should_not_run_during_cooldown"
            },
            nowMsProvider = { clockMs }
        )
        assertTrue(throttledFail.isFailure)
        assertEquals(1, failCalls)

        val forcedRecovery = com.example.auth.GoogleAuthHelper.resolveAnonymousUid(
            currentUidProvider = { null },
            signInAnonymouslyAction = {
                failCalls++
                "anon_recovered_uid"
            },
            nowMsProvider = { clockMs },
            forceRetry = true
        )
        assertTrue(forcedRecovery.isSuccess)
        assertEquals("anon_recovered_uid", forcedRecovery.getOrNull())
        assertEquals(2, failCalls)

        // 4) Direct Base64 JPEG payload ready for Cloud Firestore with anonymous authorUid
        val anonUid = forcedRecovery.getOrThrow()
        val strokes = listOf(
            com.example.model.NormalizedStroke(
                points = listOf(
                    androidx.compose.ui.geometry.Offset(0.2f, 0.3f),
                    androidx.compose.ui.geometry.Offset(0.8f, 0.7f)
                ),
                colorArgb = com.example.model.LoveCornerPalette.colors.first().argb,
                widthRatio = com.example.model.BrushThickness.MEDIUM.relativeRatio,
                isEraser = false
            )
        )
        val drawingBase64 = com.example.export.LoveCornerImageUtils.renderStrokesToBase64Async(
            strokes = strokes,
            theme = com.example.model.CanvasBackgroundTheme.CREAM
        )
        assertNotNull(drawingBase64)
        val jpegBytes = android.util.Base64.decode(drawingBase64!!, android.util.Base64.NO_WRAP)
        assertTrue(jpegBytes.size < 150 * 1024)
        assertTrue(drawingBase64.length < 250_000)

        val payload = com.example.model.LoveCard(
            authorUid = anonUid,
            roomCode = com.example.model.LOVE_CORNER_ROOM_CODE,
            senderLabel = "N ❤️",
            canvasTheme = com.example.model.CanvasBackgroundTheme.CREAM.wireValue,
            noteText = "Dibujo directo a Firestore",
            drawingBase64 = drawingBase64
        ).toCreateMap()

        assertEquals(anonUid, payload["authorUid"])
        assertEquals(com.example.model.LOVE_CORNER_ROOM_CODE, payload["roomCode"])
        assertEquals(drawingBase64, payload["drawingBase64"])
        assertTrue(payload.containsKey("createdAt"))
        assertTrue(payload.containsKey("updatedAt"))
        com.example.auth.GoogleAuthHelper.resetAuthBackoff()
    }
}
