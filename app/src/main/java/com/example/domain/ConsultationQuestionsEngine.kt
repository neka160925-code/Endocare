package com.example.domain

import com.example.model.DailyLog
import com.example.model.DigestiveReaction
import com.example.model.EndoBellyLevel
import com.example.model.EndoDate
import com.example.model.PainLocation

object ConsultationQuestionsEngine {

    /**
     * Genera de 3 a 5 preguntas clave personalizadas basadas en los síntomas recientes
     * registrados localmente (últimos 45–90 días) para llevar anotadas a consulta ginecológica.
     */
    fun generateQuestions(
        logs: Map<String, DailyLog>,
        today: EndoDate = EndoDate.today()
    ): List<String> {
        val cutoff = today.minusDays(89)
        val recentLogs = logs.entries.mapNotNull { (iso, log) ->
            val date = EndoDate.parse(iso) ?: return@mapNotNull null
            if (date >= cutoff && date <= today && log.hasAnyData) log else null
        }

        val questions = mutableListOf<String>()

        val intensePainDays = recentLogs.count { it.painLevel >= 6 }
        val nonMenstrualPainDays = recentLogs.count { it.painLevel >= 4 && !it.hasBleeding }
        val locationCounts = mutableMapOf<PainLocation, Int>()
        recentLogs.forEach { log ->
            log.painLocations.forEach { loc ->
                locationCounts[loc] = (locationCounts[loc] ?: 0) + 1
            }
        }

        val intestinalOrUrinary = (locationCounts[PainLocation.INTESTINAL] ?: 0) +
            (locationCounts[PainLocation.URINARY] ?: 0)
        val lumbarOrLegs = (locationCounts[PainLocation.LUMBAR] ?: 0) +
            (locationCounts[PainLocation.LEGS] ?: 0)

        val endoBellyDays = recentLogs.count { it.endoBelly.level >= EndoBellyLevel.MODERATE.level }
        val highFatigueDays = recentLogs.count { it.fatigueLevel >= 4 }

        val lowReliefMeds = recentLogs.flatMap { it.medications }
            .filter { it.relief.score <= 2 }
        val triggerFoods = NutritionCatalog.extractTriggerInsights(logs)
        val cycleInsights = CycleAnalyticsEngine.computeCycleInsights(logs, today)

        if (intensePainDays >= 2) {
            questions.add(
                "He registrado $intensePainDays días con dolor intenso (≥6/10) recientemente; ¿qué ajustes en mi plan analgésico o tratamiento de base me recomienda?"
            )
        }

        if (nonMenstrualPainDays >= 2) {
            questions.add(
                "Noto dolor pélvico moderado/fuerte también fuera de los días de menstruación ($nonMenstrualPainDays días); ¿podría evaluarse dolor crónico o actividad fuera del sangrado?"
            )
        }

        if (intestinalOrUrinary >= 2) {
            questions.add(
                "He presentado molestias en zona intestinal o urinaria ($intestinalOrUrinary registros); ¿conviene realizar estudios dirigidos para descartar compromiso profundo?"
            )
        }

        if (lumbarOrLegs >= 2) {
            questions.add(
                "El dolor se irradia hacia la zona lumbar o piernas; ¿sería recomendable complementar con fisioterapia de suelo pélvico?"
            )
        }

        if (endoBellyDays >= 2 || triggerFoods.isNotEmpty()) {
            val triggerSuffix = if (triggerFoods.isNotEmpty()) {
                " (especialmente tras ${triggerFoods.first().foodName})"
            } else ""
            questions.add(
                "Presento inflamación abdominal ('endo belly') frecuente$triggerSuffix; ¿recomienda valoración nutricional o descartar SIBO/intolerancias?"
            )
        }

        if (lowReliefMeds.isNotEmpty()) {
            val medName = lowReliefMeds.first().name
            questions.add(
                "Con $medName el alivio fue limitado en varios episodios; ¿existe una alternativa o combinación más efectiva para mis brotes?"
            )
        }

        if (highFatigueDays >= 3) {
            questions.add(
                "La fatiga elevada ha sido constante ($highFatigueDays días); ¿conviene revisar ferritina, hierro, vitamina D o función tiroidea en mi próxima analítica?"
            )
        }

        val minCycle = cycleInsights.minCycleLengthDays
        val maxCycle = cycleInsights.maxCycleLengthDays
        if (minCycle != null && maxCycle != null && (maxCycle - minCycle) >= 6) {
            questions.add(
                "Mis ciclos han variado entre $minCycle y $maxCycle días; ¿esta variabilidad requiere ajustar mi seguimiento hormonal?"
            )
        }

        val fallbackPool = listOf(
            "Con base en la evolución de mis últimos 3 meses, ¿cada cuánto recomienda controles ecográficos de seguimiento?",
            "¿Qué señales de alarma específicas deberían motivar que adelante mi próxima cita médica?",
            "¿Qué medidas no farmacológicas (fisioterapia pélvica, calor o nutrición antiinflamatoria) sugiere integrar en mi rutina?",
            "¿Necesito repetir análisis de laboratorio (como hierro o marcadores inflamatorios) antes de la siguiente revisión?"
        )

        for (fallback in fallbackPool) {
            if (questions.size >= 4) break
            if (fallback !in questions) {
                questions.add(fallback)
            }
        }

        return questions.take(5)
    }
}
