package com.example.domain

import com.example.model.DailyLog
import com.example.model.DigestiveReaction
import com.example.model.EndoBellyLevel
import com.example.model.MoodState
import java.util.Locale

enum class PatternCategory {
    HYDRATION,
    REST,
    NUTRITION,
    MOOD
}

data class PersonalPatternInsight(
    val category: PatternCategory,
    val title: String,
    val detail: String,
    val highlightBadge: String
)

data class PersonalPatternsReport(
    val analyzedDaysCount: Int,
    val insights: List<PersonalPatternInsight>,
    val disclaimer: String = PERSONAL_PATTERNS_DISCLAIMER
) {
    val hasEnoughData: Boolean get() = insights.isNotEmpty()
}

const val PERSONAL_PATTERNS_DISCLAIMER =
    "Seguimiento personal informativo: observaciones calculadas localmente con tus registros; no sustituyen orientación médica."

object PersonalPatternsEngine {

    fun analyze(logs: Map<String, DailyLog>): PersonalPatternsReport {
        val validLogs = logs.values.filter { it.hasAnyData }
        if (validLogs.size < 2) {
            return PersonalPatternsReport(
                analyzedDaysCount = validLogs.size,
                insights = emptyList()
            )
        }

        val insights = mutableListOf<PersonalPatternInsight>()

        analyzeHydration(validLogs)?.let { insights.add(it) }
        analyzeRest(validLogs)?.let { insights.add(it) }
        analyzeNutrition(validLogs)?.let { insights.add(it) }
        analyzeMood(validLogs)?.let { insights.add(it) }

        return PersonalPatternsReport(
            analyzedDaysCount = validLogs.size,
            insights = insights
        )
    }

    private fun analyzeHydration(logs: List<DailyLog>): PersonalPatternInsight? {
        val withHydration = logs.filter { it.waterGlasses > 0 || it.calmingInfusions > 0 }
        if (withHydration.size < 2) return null

        val highHydration = withHydration.filter { (it.waterGlasses + it.calmingInfusions) >= 5 }
        val lowHydration = withHydration.filter { (it.waterGlasses + it.calmingInfusions) in 1..4 }

        if (highHydration.isNotEmpty() && lowHydration.isNotEmpty()) {
            val highAvgPain = highHydration.map { it.painLevel }.average()
            val lowAvgPain = lowHydration.map { it.painLevel }.average()
            val highBellyRate = highHydration.count { it.endoBelly.level >= 2 } * 100 / highHydration.size
            val lowBellyRate = lowHydration.count { it.endoBelly.level >= 2 } * 100 / lowHydration.size

            val observation = when {
                lowAvgPain - highAvgPain >= 0.8 -> String.format(
                    Locale.US,
                    "En días con 5+ vasos o infusiones tu dolor promedio fue %.1f/10 frente a %.1f/10 en días con menor hidratación.",
                    highAvgPain,
                    lowAvgPain
                )
                lowBellyRate - highBellyRate >= 15 ->
                    "En tus días más hidratados (5+ bebidas suaves) registraste menos episodios de inflamación moderada o intensa ($highBellyRate% vs $lowBellyRate%)."
                else -> String.format(
                    Locale.US,
                    "Llevas %d días registrando hidratación (promedio %.1f vasos/infusiones) con dolor medio de %.1f/10 en días de buena hidratación.",
                    withHydration.size,
                    withHydration.map { it.waterGlasses + it.calmingInfusions }.average(),
                    highAvgPain
                )
            }

            return PersonalPatternInsight(
                category = PatternCategory.HYDRATION,
                title = "Hidratación y molestias",
                detail = observation,
                highlightBadge = "${withHydration.size} días"
            )
        }

        val avgDrinks = withHydration.map { it.waterGlasses + it.calmingInfusions }.average()
        val avgPain = withHydration.map { it.painLevel }.average()
        return PersonalPatternInsight(
            category = PatternCategory.HYDRATION,
            title = "Ritmo de hidratación",
            detail = String.format(
                Locale.US,
                "En %d días registrados promedias %.1f vasos/infusiones al día, con un dolor promedio de %.1f/10.",
                withHydration.size,
                avgDrinks,
                avgPain
            ),
            highlightBadge = String.format(Locale.US, "%.1f/día", avgDrinks)
        )
    }

    private fun analyzeRest(logs: List<DailyLog>): PersonalPatternInsight? {
        val withSleep = logs.filter { it.sleepQuality > 0 }
        if (withSleep.size < 2) return null

        val restfulDays = withSleep.filter { it.sleepQuality >= 4 }
        val tiredDays = withSleep.filter { it.sleepQuality <= 2 }

        if (restfulDays.isNotEmpty() && tiredDays.isNotEmpty()) {
            val restfulFatigue = restfulDays.map { it.fatigueLevel }.average()
            val tiredFatigue = tiredDays.map { it.fatigueLevel }.average()
            val restfulPain = restfulDays.map { it.painLevel }.average()
            val tiredPain = tiredDays.map { it.painLevel }.average()

            val detail = when {
                tiredPain - restfulPain >= 0.8 || tiredFatigue - restfulFatigue >= 0.6 -> String.format(
                    Locale.US,
                    "Tras noches de mejor descanso (4–5/5), tu dolor medio bajó a %.1f/10 y fatiga a %.1f/5 (vs %.1f/10 y %.1f/5 cuando dormiste poco).",
                    restfulPain,
                    restfulFatigue,
                    tiredPain,
                    tiredFatigue
                )
                else -> String.format(
                    Locale.US,
                    "En %d días con registro de sueño, tu descanso promedio es %.1f/5 con fatiga media de %.1f/5.",
                    withSleep.size,
                    withSleep.map { it.sleepQuality }.average(),
                    withSleep.map { it.fatigueLevel }.average()
                )
            }

            return PersonalPatternInsight(
                category = PatternCategory.REST,
                title = "Descanso, dolor y fatiga",
                detail = detail,
                highlightBadge = "Sueño ${String.format(Locale.US, "%.1f", withSleep.map { it.sleepQuality }.average())}/5"
            )
        }

        val avgSleep = withSleep.map { it.sleepQuality }.average()
        val avgEnergy = withSleep.filter { it.energyLevel > 0 }
            .takeIf { it.isNotEmpty() }
            ?.map { it.energyLevel }
            ?.average()
        val detail = if (avgEnergy != null) {
            String.format(
                Locale.US,
                "Promedias %.1f/5 en descanso y %.1f/5 en energía a lo largo de %d días registrados.",
                avgSleep,
                avgEnergy,
                withSleep.size
            )
        } else {
            String.format(
                Locale.US,
                "Promedias %.1f/5 en calidad de descanso durante los últimos %d días anotados.",
                avgSleep,
                withSleep.size
            )
        }
        return PersonalPatternInsight(
            category = PatternCategory.REST,
            title = "Calidad de descanso",
            detail = detail,
            highlightBadge = "${withSleep.size} días"
        )
    }

    private fun analyzeNutrition(logs: List<DailyLog>): PersonalPatternInsight? {
        val withFood = logs.filter { it.foodLogs.isNotEmpty() }
        if (withFood.isEmpty()) return null

        val bloatedDays = withFood.filter { day ->
            day.foodLogs.any { it.reaction == DigestiveReaction.BLOATED }
        }
        val calmFoodDays = withFood.filter { day ->
            day.foodLogs.all { it.reaction == DigestiveReaction.WELL }
        }

        val topTrigger = withFood
            .flatMap { it.foodLogs }
            .filter { it.reaction == DigestiveReaction.BLOATED }
            .groupingBy { it.name.trim().lowercase(Locale.ROOT) }
            .eachCount()
            .maxByOrNull { it.value }

        val topFriendly = withFood
            .flatMap { it.foodLogs }
            .filter { it.reaction == DigestiveReaction.WELL }
            .groupingBy { it.name.trim().lowercase(Locale.ROOT) }
            .eachCount()
            .maxByOrNull { it.value }

        val detail = when {
            bloatedDays.isNotEmpty() && calmFoodDays.isNotEmpty() -> {
                val bloatPain = bloatedDays.map { it.painLevel }.average()
                val calmPain = calmFoodDays.map { it.painLevel }.average()
                val triggerPart = topTrigger?.let { (name, count) ->
                    " '${name.replaceFirstChar { c -> c.titlecase(Locale.getDefault()) }}' coincidió con inflamación $count ${if (count == 1) "vez" else "veces"}."
                }.orEmpty()
                String.format(
                    Locale.US,
                    "En días con comidas que sentaron bien tu dolor medio fue %.1f/10 frente a %.1f/10 en días con pesadez o inflamación.%s",
                    calmPain,
                    bloatPain,
                    triggerPart
                )
            }
            topTrigger != null -> {
                val label = topTrigger.key.replaceFirstChar { it.titlecase(Locale.getDefault()) }
                val endoBellyOverlap = bloatedDays.count { it.endoBelly != EndoBellyLevel.NONE }
                "Has notado inflamación al registrar '$label' (${topTrigger.value} ${if (topTrigger.value == 1) "vez" else "veces"}), coincidiendo con endo belly en $endoBellyOverlap ${if (endoBellyOverlap == 1) "día" else "días"}."
            }
            topFriendly != null -> {
                val label = topFriendly.key.replaceFirstChar { it.titlecase(Locale.getDefault()) }
                "Tus comidas anotadas te han sentado bien (${calmFoodDays.size} ${if (calmFoodDays.size == 1) "día" else "días"} sin inflamación); destaca '$label'."
            }
            else -> return null
        }

        return PersonalPatternInsight(
            category = PatternCategory.NUTRITION,
            title = "Alimentación e inflamación",
            detail = detail,
            highlightBadge = "${withFood.size} ${if (withFood.size == 1) "día" else "días"}"
        )
    }

    private fun analyzeMood(logs: List<DailyLog>): PersonalPatternInsight? {
        val withMood = logs.filter { it.mood != null }
        if (withMood.size < 2) return null

        val calmMoods = setOf(MoodState.CALM, MoodState.ENERGETIC)
        val tenderMoods = setOf(MoodState.SENSITIVE, MoodState.ANXIOUS, MoodState.LOW, MoodState.IRRITABLE)

        val calmDays = withMood.filter { it.mood in calmMoods }
        val tenderDays = withMood.filter { it.mood in tenderMoods }
        val mostCommon = withMood.groupingBy { it.mood!! }.eachCount().maxByOrNull { it.value } ?: return null

        val detail = if (calmDays.isNotEmpty() && tenderDays.isNotEmpty()) {
            val calmPain = calmDays.map { it.painLevel }.average()
            val tenderPain = tenderDays.map { it.painLevel }.average()
            val calmSleep = calmDays.filter { it.sleepQuality > 0 }
                .takeIf { it.isNotEmpty() }
                ?.map { it.sleepQuality }
                ?.average()
            val sleepNote = if (calmSleep != null) {
                String.format(Locale.US, " y descanso medio de %.1f/5", calmSleep)
            } else ""
            String.format(
                Locale.US,
                "En días de ánimo tranquilo/con energía tu dolor promedio fue %.1f/10%s; en días más sensibles o bajos fue %.1f/10.",
                calmPain,
                sleepNote,
                tenderPain
            )
        } else {
            val avgPain = withMood.map { it.painLevel }.average()
            String.format(
                Locale.US,
                "Tu estado de ánimo más frecuente ha sido '%s' (%d de %d días), con dolor medio de %.1f/10.",
                mostCommon.key.label,
                mostCommon.value,
                withMood.size,
                avgPain
            )
        }

        return PersonalPatternInsight(
            category = PatternCategory.MOOD,
            title = "Estado de ánimo y bienestar",
            detail = detail,
            highlightBadge = mostCommon.key.label
        )
    }
}
