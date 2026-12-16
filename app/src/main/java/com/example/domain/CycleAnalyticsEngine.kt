package com.example.domain

import com.example.model.DailyLog
import com.example.model.EndoBellyLevel
import com.example.model.EndoDate
import com.example.model.MedicationEfficacy
import com.example.model.MoodState
import com.example.model.PainLocation
import com.example.model.ReliefLevel
import kotlin.math.roundToInt

data class PeriodEpisode(
    val startDate: EndoDate,
    val endDate: EndoDate,
    val durationDays: Int
)

data class CycleInsights(
    val episodes: List<PeriodEpisode>,
    val currentCycleDay: Int?,
    val lastPeriodStart: EndoDate?,
    val isCurrentlyBleeding: Boolean,
    val averageCycleLengthDays: Int?,
    val minCycleLengthDays: Int?,
    val maxCycleLengthDays: Int?,
    val averagePeriodDays: Int?,
    val estimatedWindowStart: EndoDate?,
    val estimatedWindowEnd: EndoDate?
) {
    val rhythmSummaryText: String
        get() = when {
            averageCycleLengthDays != null && minCycleLengthDays != null && maxCycleLengthDays != null -> {
                if (minCycleLengthDays == maxCycleLengthDays) {
                    "Tu ritmo observado es de ~$averageCycleLengthDays días (promedio flexible)."
                } else {
                    "Tu ciclo varía entre $minCycleLengthDays y $maxCycleLengthDays días (promedio $averageCycleLengthDays d)."
                }
            }
            episodes.size == 1 -> {
                "1 ciclo registrado. Registra tu próximo inicio para calcular tu ritmo real sin reglas rígidas."
            }
            else -> {
                "Aún no hay inicios de menstruación registrados. Cada cuerpo tiene su propio ritmo."
            }
        }
}

data class MonthlyPainStat(
    val monthKey: String,
    val shortLabel: String, // e.g. "Oct"
    val fullLabel: String,  // e.g. "Octubre 2026"
    val totalPainDays: Int,
    val intensePainDays: Int, // >= 6/10
    val endoBellyDays: Int,   // >= MODERATE
    val bleedingDays: Int,
    val averagePain: Float,
    val averageSleepQuality: Float = 0f,
    val averageEnergyLevel: Float = 0f
)

data class MedicationEffectivenessStat(
    val name: String,
    val timesUsed: Int,
    val averageRelief: Float, // 1..5
    val isNonPharmacological: Boolean,
    val muchReliefCount: Int = 0,
    val partialReliefCount: Int = 0,
    val noChangeCount: Int = 0
) {
    fun efficacySummary(): String {
        val parts = buildList {
            if (muchReliefCount > 0) add("Mucho alivio: $muchReliefCount")
            if (partialReliefCount > 0) add("Alivio parcial: $partialReliefCount")
            if (noChangeCount > 0) add("Sin cambio: $noChangeCount")
        }
        return if (parts.isEmpty()) "Sin datos de eficacia" else parts.joinToString(" · ")
    }
}

data class WeeklySymptomDayStat(
    val date: EndoDate,
    val dayShortLabel: String,
    val painLevel: Int,
    val fatigueLevel: Int,
    val endoBellyLevel: Int,
    val mood: MoodState?,
    val hasAnySymptom: Boolean
)

data class WeeklySymptomTrend(
    val startDate: EndoDate,
    val endDate: EndoDate,
    val days: List<WeeklySymptomDayStat>,
    val averagePain: Float,
    val averageFatigue: Float,
    val inflammationDays: Int,
    val moodRecordedDays: Int,
    val previousWeekAveragePain: Float,
    val painDeltaVsPreviousWeek: Float,
    val activeSymptomDays: Int
)

data class ClinicalReportData(
    val generatedDate: EndoDate,
    val periodStartDate: EndoDate,
    val periodEndDate: EndoDate,
    val patientAlias: String,
    val totalDaysLogged: Int,
    val bleedingDays: Int,
    val painDays: Int,
    val intensePainDays: Int,
    val averagePainOnPainDays: Float,
    val maxPainRecorded: Int,
    val topPainLocations: List<Pair<PainLocation, Int>>,
    val endoBellyDays: Int,
    val severeEndoBellyDays: Int,
    val highFatigueDays: Int,
    val averageWaterGlasses: Float,
    val averageInfusions: Float,
    val averageSleepQuality: Float,
    val averageEnergyLevel: Float,
    val hydrationDaysLogged: Int,
    val sleepDaysLogged: Int,
    val energyDaysLogged: Int,
    val topMoods: List<Pair<MoodState, Int>>,
    val medicationStats: List<MedicationEffectivenessStat>,
    val cycleInsights: CycleInsights,
    val recentNotes: List<Pair<EndoDate, String>>
)

object CycleAnalyticsEngine {

    fun extractPeriodEpisodes(logs: Map<String, DailyLog>): List<PeriodEpisode> {
        val sortedLogs = logs.entries
            .mapNotNull { (iso, log) -> EndoDate.parse(iso)?.let { it to log } }
            .sortedBy { it.first }

        if (sortedLogs.isEmpty()) return emptyList()

        val episodes = mutableListOf<PeriodEpisode>()
        var currentStart: EndoDate? = null
        var lastBleedDate: EndoDate? = null

        for ((date, log) in sortedLogs) {
            if (!log.hasBleeding) {
                continue
            }

            if (currentStart == null) {
                currentStart = date
                lastBleedDate = date
                if (log.isPeriodEnd) {
                    episodes.add(PeriodEpisode(currentStart, date, 1))
                    currentStart = null
                    lastBleedDate = null
                }
            } else {
                val gap = lastBleedDate!!.daysUntil(date)
                if (log.isPeriodStart && gap >= 2) {
                    val duration = currentStart.daysUntil(lastBleedDate) + 1
                    episodes.add(PeriodEpisode(currentStart, lastBleedDate, duration.coerceAtLeast(1)))
                    currentStart = date
                    lastBleedDate = date
                } else if (gap <= 4) {
                    lastBleedDate = date
                    if (log.isPeriodEnd) {
                        val duration = currentStart.daysUntil(date) + 1
                        episodes.add(PeriodEpisode(currentStart, date, duration.coerceAtLeast(1)))
                        currentStart = null
                        lastBleedDate = null
                    }
                } else {
                    val duration = currentStart.daysUntil(lastBleedDate) + 1
                    episodes.add(PeriodEpisode(currentStart, lastBleedDate, duration.coerceAtLeast(1)))
                    currentStart = date
                    lastBleedDate = date
                    if (log.isPeriodEnd) {
                        episodes.add(PeriodEpisode(currentStart, date, 1))
                        currentStart = null
                        lastBleedDate = null
                    }
                }
            }
        }

        if (currentStart != null && lastBleedDate != null) {
            val duration = currentStart.daysUntil(lastBleedDate) + 1
            episodes.add(PeriodEpisode(currentStart, lastBleedDate, duration.coerceAtLeast(1)))
        }

        return episodes
    }

    fun computeCycleInsights(
        logs: Map<String, DailyLog>,
        today: EndoDate = EndoDate.today()
    ): CycleInsights {
        val episodes = extractPeriodEpisodes(logs)
        if (episodes.isEmpty()) {
            return CycleInsights(
                episodes = emptyList(),
                currentCycleDay = null,
                lastPeriodStart = null,
                isCurrentlyBleeding = false,
                averageCycleLengthDays = null,
                minCycleLengthDays = null,
                maxCycleLengthDays = null,
                averagePeriodDays = null,
                estimatedWindowStart = null,
                estimatedWindowEnd = null
            )
        }

        val cycleLengths = mutableListOf<Int>()
        for (i in 1 until episodes.size) {
            val len = episodes[i - 1].startDate.daysUntil(episodes[i].startDate)
            if (len in 14..90) {
                cycleLengths.add(len)
            }
        }

        val avgCycle = if (cycleLengths.isNotEmpty()) {
            cycleLengths.average().roundToInt()
        } else null
        val minCycle = cycleLengths.minOrNull()
        val maxCycle = cycleLengths.maxOrNull()

        val avgPeriod = episodes.map { it.durationDays }.average().roundToInt().coerceAtLeast(1)

        val lastEpisode = episodes.lastOrNull { it.startDate <= today } ?: episodes.last()
        val daysSinceStart = lastEpisode.startDate.daysUntil(today)
        val currentCycleDay = if (daysSinceStart >= 0) daysSinceStart + 1 else null

        val todayLog = logs[today.isoString]
        val isCurrentlyBleeding = todayLog?.hasBleeding == true ||
            (lastEpisode.endDate >= today.minusDays(1) && todayLog?.isPeriodEnd != true &&
                logs[lastEpisode.endDate.isoString]?.isPeriodEnd != true &&
                lastEpisode.endDate == today)

        val windowStart = if (minCycle != null) lastEpisode.startDate.plusDays(minCycle) else null
        val windowEnd = if (maxCycle != null) lastEpisode.startDate.plusDays(maxCycle) else null

        return CycleInsights(
            episodes = episodes,
            currentCycleDay = currentCycleDay,
            lastPeriodStart = lastEpisode.startDate,
            isCurrentlyBleeding = isCurrentlyBleeding,
            averageCycleLengthDays = avgCycle,
            minCycleLengthDays = minCycle,
            maxCycleLengthDays = maxCycle,
            averagePeriodDays = avgPeriod,
            estimatedWindowStart = windowStart,
            estimatedWindowEnd = windowEnd
        )
    }

    fun computeMonthlyPainStats(
        logs: Map<String, DailyLog>,
        anchorMonth: EndoDate = EndoDate.today(),
        monthsCount: Int = 6
    ): List<MonthlyPainStat> {
        val result = mutableListOf<MonthlyPainStat>()
        for (offset in (monthsCount - 1) downTo 0) {
            val monthDate = anchorMonth.firstDayOfMonth().plusMonths(-offset)
            val key = monthDate.yearMonthKey()
            val monthLogs = logs.entries.mapNotNull { (iso, log) ->
                val date = EndoDate.parse(iso) ?: return@mapNotNull null
                if (date.yearMonthKey() == key) log else null
            }

            val painDays = monthLogs.filter { it.painLevel >= 1 }
            val intenseDays = monthLogs.count { it.painLevel >= 6 }
            val bellyDays = monthLogs.count { it.endoBelly.level >= EndoBellyLevel.MODERATE.level }
            val bleedDays = monthLogs.count { it.hasBleeding }
            val avgPain = if (painDays.isNotEmpty()) {
                painDays.map { it.painLevel }.average().toFloat()
            } else 0f
            val sleepEntries = monthLogs.filter { it.sleepQuality > 0 }
            val energyEntries = monthLogs.filter { it.energyLevel > 0 }

            result.add(
                MonthlyPainStat(
                    monthKey = key,
                    shortLabel = monthDate.spanishShortMonthName(),
                    fullLabel = "${monthDate.spanishMonthName()} ${monthDate.year}",
                    totalPainDays = painDays.size,
                    intensePainDays = intenseDays,
                    endoBellyDays = bellyDays,
                    bleedingDays = bleedDays,
                    averagePain = avgPain,
                    averageSleepQuality = if (sleepEntries.isNotEmpty()) {
                        sleepEntries.map { it.sleepQuality }.average().toFloat()
                    } else 0f,
                    averageEnergyLevel = if (energyEntries.isNotEmpty()) {
                        energyEntries.map { it.energyLevel }.average().toFloat()
                    } else 0f
                )
            )
        }
        return result
    }

    fun buildThreeMonthClinicalReport(
        logs: Map<String, DailyLog>,
        patientAlias: String,
        today: EndoDate = EndoDate.today()
    ): ClinicalReportData {
        val periodStart = today.minusDays(89)
        val filtered = logs.entries.mapNotNull { (iso, log) ->
            val date = EndoDate.parse(iso) ?: return@mapNotNull null
            if (date >= periodStart && date <= today && log.hasAnyData) date to log else null
        }.sortedBy { it.first }

        val onlyLogs = filtered.map { it.second }
        val painEntries = onlyLogs.filter { it.painLevel >= 1 }
        val avgPain = if (painEntries.isNotEmpty()) {
            painEntries.map { it.painLevel }.average().toFloat()
        } else 0f

        val locationCounts = mutableMapOf<PainLocation, Int>()
        onlyLogs.forEach { log ->
            log.painLocations.forEach { loc ->
                locationCounts[loc] = (locationCounts[loc] ?: 0) + 1
            }
        }
        val topLocations = locationCounts.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val moodCounts = mutableMapOf<MoodState, Int>()
        onlyLogs.forEach { log ->
            log.mood?.let { m ->
                moodCounts[m] = (moodCounts[m] ?: 0) + 1
            }
        }

        val medGrouped = mutableMapOf<String, MutableList<Pair<ReliefLevel, Boolean>>>()
        onlyLogs.forEach { log ->
            log.medications.forEach { med ->
                val normalized = med.name.trim()
                if (normalized.isNotEmpty()) {
                    medGrouped.getOrPut(normalized) { mutableListOf() }
                        .add(med.relief to med.isNonPharmacological)
                }
            }
        }
        val medStats = medGrouped.entries.map { (name, list) ->
            MedicationEffectivenessStat(
                name = name,
                timesUsed = list.size,
                averageRelief = list.map { it.first.score }.average().toFloat(),
                isNonPharmacological = list.any { it.second },
                muchReliefCount = list.count { it.first.efficacy == MedicationEfficacy.MUCHO_ALIVIO },
                partialReliefCount = list.count { it.first.efficacy == MedicationEfficacy.ALIVIO_PARCIAL },
                noChangeCount = list.count { it.first.efficacy == MedicationEfficacy.SIN_CAMBIO }
            )
        }.sortedByDescending { it.timesUsed }

        val notes = filtered
            .filter { it.second.notes.isNotBlank() }
            .sortedByDescending { it.first }
            .take(8)
            .map { it.first to it.second.notes.trim() }

        val hydrationEntries = onlyLogs.filter { it.waterGlasses > 0 || it.calmingInfusions > 0 }
        val sleepEntries = onlyLogs.filter { it.sleepQuality > 0 }
        val energyEntries = onlyLogs.filter { it.energyLevel > 0 }

        return ClinicalReportData(
            generatedDate = today,
            periodStartDate = periodStart,
            periodEndDate = today,
            patientAlias = patientAlias.trim().ifBlank { com.example.model.DEFAULT_PATIENT_NAME },
            totalDaysLogged = filtered.size,
            bleedingDays = onlyLogs.count { it.hasBleeding },
            painDays = painEntries.size,
            intensePainDays = onlyLogs.count { it.painLevel >= 6 },
            averagePainOnPainDays = avgPain,
            maxPainRecorded = painEntries.maxOfOrNull { it.painLevel } ?: 0,
            topPainLocations = topLocations,
            endoBellyDays = onlyLogs.count { it.endoBelly != EndoBellyLevel.NONE },
            severeEndoBellyDays = onlyLogs.count { it.endoBelly.level >= EndoBellyLevel.INTENSE.level },
            highFatigueDays = onlyLogs.count { it.fatigueLevel >= 4 },
            averageWaterGlasses = if (hydrationEntries.isNotEmpty()) {
                hydrationEntries.map { it.waterGlasses }.average().toFloat()
            } else 0f,
            averageInfusions = if (hydrationEntries.isNotEmpty()) {
                hydrationEntries.map { it.calmingInfusions }.average().toFloat()
            } else 0f,
            averageSleepQuality = if (sleepEntries.isNotEmpty()) {
                sleepEntries.map { it.sleepQuality }.average().toFloat()
            } else 0f,
            averageEnergyLevel = if (energyEntries.isNotEmpty()) {
                energyEntries.map { it.energyLevel }.average().toFloat()
            } else 0f,
            hydrationDaysLogged = hydrationEntries.size,
            sleepDaysLogged = sleepEntries.size,
            energyDaysLogged = energyEntries.size,
            topMoods = moodCounts.entries.sortedByDescending { it.value }.map { it.key to it.value },
            medicationStats = medStats,
            cycleInsights = computeCycleInsights(logs, today),
            recentNotes = notes
        )
    }

    fun computeWeeklySymptomTrend(
        logs: Map<String, DailyLog>,
        anchorDate: EndoDate = EndoDate.today()
    ): WeeklySymptomTrend {
        val days = (6 downTo 0).map { offset ->
            val date = anchorDate.minusDays(offset)
            val log = logs[date.isoString]
            val pain = log?.painLevel ?: 0
            val fatigue = log?.fatigueLevel ?: 0
            val belly = log?.endoBelly?.level ?: 0
            val mood = log?.mood
            val dayLabel = when (date.dayOfWeekMondayFirst()) {
                1 -> "L"
                2 -> "M"
                3 -> "X"
                4 -> "J"
                5 -> "V"
                6 -> "S"
                else -> "D"
            }
            WeeklySymptomDayStat(
                date = date,
                dayShortLabel = dayLabel,
                painLevel = pain,
                fatigueLevel = fatigue,
                endoBellyLevel = belly,
                mood = mood,
                hasAnySymptom = pain > 0 || fatigue > 0 || belly > 0 || mood != null
            )
        }

        val painEntries = days.filter { it.painLevel > 0 }
        val avgPain = if (painEntries.isNotEmpty()) {
            painEntries.map { it.painLevel }.average().toFloat()
        } else 0f

        val fatigueEntries = days.filter { it.fatigueLevel > 0 }
        val avgFatigue = if (fatigueEntries.isNotEmpty()) {
            fatigueEntries.map { it.fatigueLevel }.average().toFloat()
        } else 0f

        val previousPainValues = (13 downTo 7).mapNotNull { offset ->
            logs[anchorDate.minusDays(offset).isoString]?.painLevel?.takeIf { it > 0 }
        }
        val prevAvgPain = if (previousPainValues.isNotEmpty()) {
            previousPainValues.average().toFloat()
        } else 0f

        val delta = if (painEntries.isNotEmpty() && previousPainValues.isNotEmpty()) {
            avgPain - prevAvgPain
        } else 0f

        return WeeklySymptomTrend(
            startDate = anchorDate.minusDays(6),
            endDate = anchorDate,
            days = days,
            averagePain = avgPain,
            averageFatigue = avgFatigue,
            inflammationDays = days.count { it.endoBellyLevel > 0 },
            moodRecordedDays = days.count { it.mood != null },
            previousWeekAveragePain = prevAvgPain,
            painDeltaVsPreviousWeek = delta,
            activeSymptomDays = days.count { it.hasAnySymptom }
        )
    }
}
