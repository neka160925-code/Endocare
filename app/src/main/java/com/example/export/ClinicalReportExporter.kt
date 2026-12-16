package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.ClinicalReportData
import com.example.domain.CycleInsights
import com.example.model.DailyLog
import com.example.model.EndoBellyLevel
import com.example.model.EndoDate
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object ClinicalReportExporter {

    fun formatAsPlainText(report: ClinicalReportData): String {
        val sb = StringBuilder()
        sb.appendLine("════════════════════════════════════════")
        sb.appendLine("ENDOCARE · REPORTE CLÍNICO DE SEGUIMIENTO")
        sb.appendLine("════════════════════════════════════════")
        if (report.patientAlias.isNotBlank()) {
            sb.appendLine("Paciente: ${report.patientAlias}")
        }
        sb.appendLine(
            "Período analizado: ${report.periodStartDate.formattedShortSpanish()} ${report.periodStartDate.year} – " +
                "${report.periodEndDate.formattedShortSpanish()} ${report.periodEndDate.year} (últimos 90 días)"
        )
        sb.appendLine("Generado el: ${report.generatedDate.formattedSpanish()}")
        sb.appendLine()

        sb.appendLine("1. RESUMEN DEL CICLO MENSTRUAL")
        sb.appendLine("• Días con registro en el período: ${report.totalDaysLogged}")
        sb.appendLine("• Días con sangrado / manchado: ${report.bleedingDays}")
        val cycle = report.cycleInsights
        if (cycle.averageCycleLengthDays != null) {
            sb.appendLine(
                "• Duración observada del ciclo: ${cycle.minCycleLengthDays}–${cycle.maxCycleLengthDays} días " +
                    "(promedio ${cycle.averageCycleLengthDays} días)"
            )
        } else {
            sb.appendLine("• Ritmo del ciclo: ${cycle.rhythmSummaryText}")
        }
        cycle.averagePeriodDays?.let {
            sb.appendLine("• Duración promedio de menstruación: $it días")
        }
        cycle.lastPeriodStart?.let {
            sb.appendLine("• Último inicio menstrual registrado: ${it.formattedSpanish()}")
        }
        sb.appendLine()

        sb.appendLine("2. DOLOR Y SÍNTOMAS DE ENDOMETRIOSIS")
        sb.appendLine("• Días con dolor registrado (≥1/10): ${report.painDays}")
        sb.appendLine("• Días con dolor intenso (≥6/10): ${report.intensePainDays}")
        if (report.painDays > 0) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "• Intensidad media en días de dolor: %.1f / 10 (máximo %d / 10)",
                    report.averagePainOnPainDays,
                    report.maxPainRecorded
                )
            )
        }
        sb.appendLine("• Días con inflamación abdominal ('endo belly'): ${report.endoBellyDays} (${report.severeEndoBellyDays} intensa/severa)")
        sb.appendLine("• Días con fatiga elevada (≥4/5): ${report.highFatigueDays}")
        if (report.sleepDaysLogged > 0) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "• Calidad promedio de sueño: %.1f / 5 (%d días registrados)",
                    report.averageSleepQuality,
                    report.sleepDaysLogged
                )
            )
        }
        if (report.energyDaysLogged > 0) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "• Nivel promedio de energía: %.1f / 5 (%d días registrados)",
                    report.averageEnergyLevel,
                    report.energyDaysLogged
                )
            )
        }
        if (report.hydrationDaysLogged > 0) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "• Hidratación diaria promedio: %.1f vasos de agua · %.1f infusiones calmantes",
                    report.averageWaterGlasses,
                    report.averageInfusions
                )
            )
        }

        if (report.topPainLocations.isNotEmpty()) {
            sb.appendLine("• Zonas de dolor más frecuentes:")
            report.topPainLocations.forEach { (loc, count) ->
                sb.appendLine("   - ${loc.label}: $count días")
            }
        }
        if (report.topMoods.isNotEmpty()) {
            val moodsText = report.topMoods.take(3).joinToString { "${it.first.label} (${it.second}d)" }
            sb.appendLine("• Estado de ánimo frecuente: $moodsText")
        }
        sb.appendLine()

        sb.appendLine("3. MEDICACIÓN Y MEDIDAS DE ALIVIO")
        if (report.medicationStats.isEmpty()) {
            sb.appendLine("• No se registraron medicamentos o medidas en este período.")
        } else {
            report.medicationStats.forEach { med ->
                val kind = if (med.isNonPharmacological) "Medida física/alivio" else "Medicación"
                sb.appendLine(
                    String.format(
                        Locale.US,
                        "• %s (%s): %d usos · Eficacia: %s · Promedio %.1f / 5",
                        med.name,
                        kind,
                        med.timesUsed,
                        med.efficacySummary(),
                        med.averageRelief
                    )
                )
            }
        }
        sb.appendLine()

        if (report.recentNotes.isNotEmpty()) {
            sb.appendLine("4. NOTAS RECIENTES DE LA PACIENTE")
            report.recentNotes.forEach { (date, note) ->
                sb.appendLine("• ${date.formattedShortSpanish()}: $note")
            }
            sb.appendLine()
        }

        sb.appendLine("Generado localmente desde EndoCare (100% privado y sin nube).")
        return sb.toString()
    }

    fun generatePdfAndGetUri(context: Context, report: ClinicalReportData): Uri {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "EndoCare_Reporte_Clinico_90d.pdf")

        val pdf = PdfDocument()
        try {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val contentWidth = pageWidth - margin * 2

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 48f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                drawFooter(canvas, pageWidth, pageHeight, pageNumber)
                pdf.finishPage(page)
                pageNumber += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#1E182A")
            style = Paint.Style.FILL
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#7C4DFF")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#D8C9FF")
            textSize = 10.5f
            isAntiAlias = true
        }
        val sectionTitlePaint = Paint().apply {
            color = Color.parseColor("#4A2B8C")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#241E2E")
            textSize = 10.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#5C536B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val cardPaint = Paint().apply {
            color = Color.parseColor("#F6F2FA")
            style = Paint.Style.FILL
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#DDD2EC")
            strokeWidth = 1f
        }

        // Top clinical banner
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 76f, 12f, 12f, headerBgPaint)
        canvas.drawRoundRect(margin, y, margin + 6f, y + 76f, 4f, 4f, accentPaint)
        canvas.drawText("EndoCare · Reporte Clínico (Últimos 3 Meses)", margin + 20f, y + 30f, titlePaint)
        val patientInfo = if (report.patientAlias.isNotBlank()) "Paciente: ${report.patientAlias}  ·  " else ""
        canvas.drawText(
            "${patientInfo}Período: ${report.periodStartDate.formattedShortSpanish()} ${report.periodStartDate.year} – " +
                "${report.periodEndDate.formattedShortSpanish()} ${report.periodEndDate.year}",
            margin + 20f,
            y + 50f,
            subHeaderPaint
        )
        canvas.drawText(
            "Emitido el ${report.generatedDate.formattedSpanish()} · Documento privado local",
            margin + 20f,
            y + 64f,
            subHeaderPaint
        )
        y += 96f

        // KPI Row (4 metric boxes)
        val boxGap = 10f
        val boxWidth = (contentWidth - boxGap * 3) / 4f
        val kpis = listOf(
            "Días con dolor" to "${report.painDays}",
            "Dolor ≥ 6/10" to "${report.intensePainDays}",
            "Endo Belly" to "${report.endoBellyDays} d",
            "Sangrado" to "${report.bleedingDays} d"
        )
        kpis.forEachIndexed { idx, (label, value) ->
            val left = margin + idx * (boxWidth + boxGap)
            canvas.drawRoundRect(left, y, left + boxWidth, y + 54f, 10f, 10f, cardPaint)
            val valPaint = Paint(sectionTitlePaint).apply {
                textSize = 16f
                color = Color.parseColor("#1E182A")
            }
            canvas.drawText(value, left + 12f, y + 25f, valPaint)
            canvas.drawText(label, left + 12f, y + 43f, mutedPaint)
        }
        y += 74f

        fun drawSectionHeader(title: String) {
            ensureSpace(36f)
            canvas.drawText(title, margin, y, sectionTitlePaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 16f
        }

        fun drawWrappedLine(text: String, paint: Paint = bodyPaint, indent: Float = 0f) {
            val maxW = contentWidth - indent
            val words = text.split(" ")
            var line = ""
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > maxW && line.isNotEmpty()) {
                    ensureSpace(16f)
                    canvas.drawText(line, margin + indent, y, paint)
                    y += 15f
                    line = word
                } else {
                    line = candidate
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(16f)
                canvas.drawText(line, margin + indent, y, paint)
                y += 16f
            }
        }

        // 1. Ciclo Menstrual
        drawSectionHeader("1. Patrón del Ciclo Menstrual (Cálculo Flexible)")
        val cycle = report.cycleInsights
        drawWrappedLine("• Días totales registrados en los últimos 90 días: ${report.totalDaysLogged}")
        drawWrappedLine("• Días con flujo menstrual o manchado: ${report.bleedingDays}")
        if (cycle.averageCycleLengthDays != null) {
            drawWrappedLine(
                "• Duración observada del ciclo: ${cycle.minCycleLengthDays} a ${cycle.maxCycleLengthDays} días " +
                    "(promedio personal: ${cycle.averageCycleLengthDays} días)"
            )
        } else {
            drawWrappedLine("• ${cycle.rhythmSummaryText}")
        }
        cycle.averagePeriodDays?.let {
            drawWrappedLine("• Duración promedio del sangrado: $it días")
        }
        cycle.lastPeriodStart?.let {
            drawWrappedLine("• Último inicio menstrual: ${it.formattedSpanish()}")
        }
        y += 10f

        // 2. Dolor y síntomas
        drawSectionHeader("2. Dolor Pélvico y Síntomas de Endometriosis")
        if (report.painDays > 0) {
            drawWrappedLine(
                String.format(
                    Locale.US,
                    "• Dolor promedio en días sintomáticos: %.1f / 10 (pico máximo: %d / 10)",
                    report.averagePainOnPainDays,
                    report.maxPainRecorded
                )
            )
        } else {
            drawWrappedLine("• Sin episodios de dolor registrados en el período.")
        }
        drawWrappedLine(
            "• Inflamación abdominal ('endo belly'): ${report.endoBellyDays} días " +
                "(${report.severeEndoBellyDays} de intensidad alta/severa)"
        )
        drawWrappedLine("• Fatiga significativa (nivel ≥ 4/5): ${report.highFatigueDays} días")
        if (report.sleepDaysLogged > 0 || report.energyDaysLogged > 0) {
            drawWrappedLine(
                String.format(
                    Locale.US,
                    "• Sueño medio: %.1f / 5 (%d d) · Energía media: %.1f / 5 (%d d)",
                    report.averageSleepQuality,
                    report.sleepDaysLogged,
                    report.averageEnergyLevel,
                    report.energyDaysLogged
                )
            )
        }
        if (report.hydrationDaysLogged > 0) {
            drawWrappedLine(
                String.format(
                    Locale.US,
                    "• Hidratación diaria media: %.1f vasos de agua · %.1f infusiones calmantes",
                    report.averageWaterGlasses,
                    report.averageInfusions
                )
            )
        }

        if (report.topPainLocations.isNotEmpty()) {
            drawWrappedLine("• Localizaciones de dolor registradas:")
            report.topPainLocations.forEach { (loc, count) ->
                drawWrappedLine("– ${loc.label}: $count días", indent = 16f)
            }
        }
        if (report.topMoods.isNotEmpty()) {
            val moodSummary = report.topMoods.take(3).joinToString(" · ") { "${it.first.label} (${it.second}d)" }
            drawWrappedLine("• Estados de ánimo predominantes: $moodSummary")
        }
        y += 10f

        // 3. Medicación y alivio
        drawSectionHeader("3. Medicación y Medidas de Alivio")
        if (report.medicationStats.isEmpty()) {
            drawWrappedLine("• No se registraron fármacos ni medidas físicas en los últimos 90 días.")
        } else {
            report.medicationStats.forEach { med ->
                val tag = if (med.isNonPharmacological) "Medida de alivio" else "Medicación"
                drawWrappedLine(
                    String.format(
                        Locale.US,
                        "• %s (%s): %d registros · Eficacia: %s (promedio %.1f / 5)",
                        med.name,
                        tag,
                        med.timesUsed,
                        med.efficacySummary(),
                        med.averageRelief
                    )
                )
            }
        }
        y += 10f

        // 4. Notas recientes
        if (report.recentNotes.isNotEmpty()) {
            drawSectionHeader("4. Notas Diarias Relevantes")
            report.recentNotes.forEach { (date, note) ->
                drawWrappedLine("• ${date.formattedShortSpanish()} ${date.year}: $note")
            }
        }

        drawFooter(canvas, pageWidth, pageHeight, pageNumber)
        pdf.finishPage(page)

        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        } finally {
            pdf.close()
        }

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    data class MonthlyCalendarDayCell(
        val dayOfMonth: Int,
        val log: DailyLog?
    )

    data class MonthlyPdfSummary(
        val monthFirstDay: EndoDate,
        val monthKey: String,
        val patientAlias: String,
        val calendarCells: List<MonthlyCalendarDayCell>,
        val recordedDays: List<Pair<EndoDate, DailyLog>>,
        val bleedingDays: Int,
        val painDaysCount: Int,
        val averagePain: Float,
        val endoBellyDays: Int,
        val cycleInsights: CycleInsights,
        val informativeNote: String
    )

    fun buildMonthlyPdfSummary(
        monthDate: EndoDate,
        logs: Map<String, DailyLog>,
        patientAlias: String,
        cycleInsights: CycleInsights
    ): MonthlyPdfSummary {
        val firstDay = monthDate.firstDayOfMonth()
        val monthKey = firstDay.yearMonthKey()
        val calendarCells = (1..firstDay.daysInMonth()).map { day ->
            val date = EndoDate(firstDay.year, firstDay.month, day)
            MonthlyCalendarDayCell(dayOfMonth = day, log = logs[date.isoString])
        }
        val recordedDays = calendarCells.mapNotNull { cell ->
            val log = cell.log
            if (log != null && log.hasAnyData) {
                EndoDate(firstDay.year, firstDay.month, cell.dayOfMonth) to log
            } else null
        }
        val bleedingDays = recordedDays.count { it.second.hasBleeding }
        val painEntries = recordedDays.filter { it.second.painLevel > 0 }
        val avgPain = if (painEntries.isNotEmpty()) painEntries.map { it.second.painLevel }.average().toFloat() else 0f
        val bellyDays = recordedDays.count { it.second.endoBelly != EndoBellyLevel.NONE }
        val cleanAlias = patientAlias.trim().ifBlank { com.example.model.DEFAULT_PATIENT_NAME }

        return MonthlyPdfSummary(
            monthFirstDay = firstDay,
            monthKey = monthKey,
            patientAlias = cleanAlias,
            calendarCells = calendarCells,
            recordedDays = recordedDays,
            bleedingDays = bleedingDays,
            painDaysCount = painEntries.size,
            averagePain = avgPain,
            endoBellyDays = bellyDays,
            cycleInsights = cycleInsights,
            informativeNote = "Registro personal informativo: este resumen refleja anotaciones personales de bienestar y seguimiento diario; no constituye diagnóstico médico."
        )
    }

    fun generateMonthlySummaryPdfAndGetUri(
        context: Context,
        monthDate: EndoDate,
        logs: Map<String, DailyLog>,
        patientAlias: String,
        cycleInsights: CycleInsights
    ): Uri {
        val summary = buildMonthlyPdfSummary(monthDate, logs, patientAlias, cycleInsights)
        val firstDay = summary.monthFirstDay
        val monthKey = summary.monthKey
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "EndoCare_Resumen_Mensual_$monthKey.pdf")

        val monthLogsByDay = summary.calendarCells.associate { it.dayOfMonth to it.log }
        val recordedDays = summary.recordedDays
        val bleedingDays = summary.bleedingDays
        val painEntries = recordedDays.filter { it.second.painLevel > 0 }
        val avgPain = summary.averagePain
        val bellyDays = summary.endoBellyDays
        val cleanAlias = summary.patientAlias

        val pdf = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f
            val contentWidth = pageWidth - margin * 2

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = 42f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 48f) {
                    drawFooter(canvas, pageWidth, pageHeight, pageNumber)
                    pdf.finishPage(page)
                    pageNumber += 1
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 42f
                }
            }

            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#1E182A")
                style = Paint.Style.FILL
            }
            val accentPaint = Paint().apply {
                color = Color.parseColor("#00B0FF")
                style = Paint.Style.FILL
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subHeaderPaint = Paint().apply {
                color = Color.parseColor("#D8C9FF")
                textSize = 10.5f
                isAntiAlias = true
            }
            val sectionTitlePaint = Paint().apply {
                color = Color.parseColor("#3B256B")
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#241E2E")
                textSize = 10f
                isAntiAlias = true
            }
            val boldBodyPaint = Paint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#5C536B")
                textSize = 9f
                isAntiAlias = true
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#DDD2EC")
                strokeWidth = 1f
            }

            // Header banner
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 72f, 12f, 12f, headerBgPaint)
            canvas.drawRoundRect(margin, y, margin + 6f, y + 72f, 4f, 4f, accentPaint)
            canvas.drawText(
                "EndoCare · Resumen Mensual (${firstDay.spanishMonthName()} ${firstDay.year})",
                margin + 18f,
                y + 28f,
                titlePaint
            )
            canvas.drawText(
                "Acompañamiento de: $cleanAlias  ·  Emitido: ${EndoDate.today().formattedShortSpanish()} ${EndoDate.today().year}",
                margin + 18f,
                y + 47f,
                subHeaderPaint
            )
            canvas.drawText(
                "Calendario del ciclo y registro mensual de síntomas",
                margin + 18f,
                y + 61f,
                subHeaderPaint
            )
            y += 90f

            // Monthly KPI strip
            val cardPaint = Paint().apply {
                color = Color.parseColor("#F5F1FA")
                style = Paint.Style.FILL
            }
            val boxGap = 8f
            val boxW = (contentWidth - boxGap * 3) / 4f
            val avgPainLabel = if (painEntries.isNotEmpty()) String.format(Locale.US, "%.1f/10", avgPain) else "—"
            val kpis = listOf(
                "Días registrados" to "${recordedDays.size}",
                "Sangrado" to "$bleedingDays d",
                "Días con dolor" to "${painEntries.size} ($avgPainLabel)",
                "Inflamación" to "$bellyDays d"
            )
            kpis.forEachIndexed { idx, (label, value) ->
                val left = margin + idx * (boxW + boxGap)
                canvas.drawRoundRect(left, y, left + boxW, y + 48f, 9f, 9f, cardPaint)
                canvas.drawText(value, left + 10f, y + 22f, boldBodyPaint.apply { textSize = 12f })
                canvas.drawText(label, left + 10f, y + 39f, mutedPaint)
            }
            boldBodyPaint.textSize = 10f
            y += 64f

            // 1. Calendario Mensual del Ciclo
            canvas.drawText("1. Calendario del Ciclo (${firstDay.spanishMonthName()} ${firstDay.year})", margin, y, sectionTitlePaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 14f

            val weekHeaders = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
            val cellGap = 4f
            val cellW = (contentWidth - cellGap * 6) / 7f
            weekHeaders.forEachIndexed { idx, dayName ->
                val cx = margin + idx * (cellW + cellGap) + 6f
                canvas.drawText(dayName, cx, y, boldBodyPaint)
            }
            y += 8f

            val leadingBlanks = firstDay.dayOfWeekMondayFirst() - 1
            val totalCells = leadingBlanks + firstDay.daysInMonth()
            val rowCount = (totalCells + 6) / 7
            val cellH = 38f

            val bleedCellPaint = Paint().apply { color = Color.parseColor("#FCE4EC"); style = Paint.Style.FILL }
            val painCellPaint = Paint().apply { color = Color.parseColor("#FFF3E0"); style = Paint.Style.FILL }
            val emptyCellPaint = Paint().apply { color = Color.parseColor("#F7F5FA"); style = Paint.Style.FILL }
            val cellBorderPaint = Paint().apply {
                color = Color.parseColor("#E0D7EC")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val bleedDotPaint = Paint().apply { color = Color.parseColor("#D81B60"); style = Paint.Style.FILL }
            val dayNumPaint = Paint().apply {
                color = Color.parseColor("#241E2E")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val tagPaint = Paint().apply {
                color = Color.parseColor("#4A3F5C")
                textSize = 7.6f
                isAntiAlias = true
            }

            for (row in 0 until rowCount) {
                ensureSpace(cellH + 6f)
                for (col in 0 until 7) {
                    val index = row * 7 + col
                    val dayNum = index - leadingBlanks + 1
                    if (dayNum in 1..firstDay.daysInMonth()) {
                        val log = monthLogsByDay[dayNum]
                        val left = margin + col * (cellW + cellGap)
                        val bgPaint = when {
                            log?.hasBleeding == true -> bleedCellPaint
                            log != null && log.painLevel >= 4 -> painCellPaint
                            else -> emptyCellPaint
                        }
                        canvas.drawRoundRect(left, y, left + cellW, y + cellH, 6f, 6f, bgPaint)
                        canvas.drawRoundRect(left, y, left + cellW, y + cellH, 6f, 6f, cellBorderPaint)
                        canvas.drawText(dayNum.toString(), left + 5f, y + 12f, dayNumPaint)

                        if (log?.hasBleeding == true) {
                            canvas.drawCircle(left + cellW - 9f, y + 9f, 3.2f, bleedDotPaint)
                        }

                        val line1 = when {
                            log == null -> ""
                            log.isPeriodStart -> "Inicio"
                            log.hasBleeding -> "Sang."
                            log.painLevel > 0 -> "Dolor ${log.painLevel}"
                            else -> ""
                        }
                        val line2 = when {
                            log == null -> ""
                            log.hasBleeding && log.painLevel > 0 -> "D:${log.painLevel}/10"
                            log.endoBelly != EndoBellyLevel.NONE -> "Inflam."
                            log.fatigueLevel >= 4 -> "Fat.${log.fatigueLevel}/5"
                            else -> ""
                        }
                        if (line1.isNotEmpty()) {
                            canvas.drawText(line1, left + 5f, y + 23f, tagPaint)
                        }
                        if (line2.isNotEmpty()) {
                            canvas.drawText(line2, left + 5f, y + 33f, tagPaint)
                        }
                    }
                }
                y += cellH + cellGap
            }

            y += 6f
            canvas.drawText(
                "Leyenda: punto rosa = sangrado/flujo · D = dolor (1-10) · Inflam. = Endo Belly · ${cycleInsights.rhythmSummaryText}",
                margin,
                y,
                mutedPaint
            )
            y += 20f

            // 2. Registro de Síntomas del Mes
            ensureSpace(44f)
            canvas.drawText("2. Registro de Síntomas del Mes", margin, y, sectionTitlePaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 14f

            fun drawWrappedLine(text: String, paint: Paint = bodyPaint, indent: Float = 0f) {
                val maxW = contentWidth - indent
                val words = text.split(" ")
                var line = ""
                for (word in words) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) > maxW && line.isNotEmpty()) {
                        ensureSpace(15f)
                        canvas.drawText(line, margin + indent, y, paint)
                        y += 14f
                        line = word
                    } else {
                        line = candidate
                    }
                }
                if (line.isNotEmpty()) {
                    ensureSpace(15f)
                    canvas.drawText(line, margin + indent, y, paint)
                    y += 15f
                }
            }

            if (recordedDays.isEmpty()) {
                drawWrappedLine("No hay síntomas ni días de ciclo registrados durante ${firstDay.spanishMonthName()} ${firstDay.year}.")
            } else {
                recordedDays.forEach { (date, log) ->
                    val parts = buildList {
                        if (log.isPeriodStart) add("Inicio periodo (${log.flowIntensity.label})")
                        else if (log.isPeriodEnd) add("Fin periodo (${log.flowIntensity.label})")
                        else if (log.hasBleeding) add("Flujo: ${log.flowIntensity.label}")

                        if (log.painLevel > 0) {
                            val zones = if (log.painLocations.isNotEmpty()) {
                                " (${log.painLocations.joinToString(", ") { it.label }})"
                            } else ""
                            add("Dolor: ${log.painLevel}/10$zones")
                        }
                        if (log.endoBelly != EndoBellyLevel.NONE) add("Inflamación: ${log.endoBelly.label}")
                        if (log.fatigueLevel > 0) add("Fatiga: ${log.fatigueLevel}/5")
                        log.mood?.let { add("Ánimo: ${it.label}") }
                        if (log.medications.isNotEmpty()) {
                            add("Alivio: ${log.medications.joinToString(", ") { it.name }}")
                        }
                        if (log.notes.isNotBlank()) add("Nota: ${log.notes.trim()}")
                    }
                    drawWrappedLine("• ${date.formattedShortSpanish()}: ${parts.joinToString(" · ")}")
                }
            }

            // Discrete personal informative record note
            y += 10f
            ensureSpace(58f)
            val noteBgPaint = Paint().apply {
                color = Color.parseColor("#F3EFF9")
                style = Paint.Style.FILL
            }
            val noteBorderPaint = Paint().apply {
                color = Color.parseColor("#D5C8EA")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, noteBgPaint)
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, noteBorderPaint)
            canvas.drawText(
                "Registro personal informativo: este resumen refleja anotaciones personales de bienestar y seguimiento diario.",
                margin + 12f,
                y + 19f,
                mutedPaint
            )
            canvas.drawText(
                "Su propósito es exclusivamente informativo y de apoyo personal; no constituye diagnóstico ni indicación médica.",
                margin + 12f,
                y + 34f,
                mutedPaint
            )

            drawFooter(canvas, pageWidth, pageHeight, pageNumber)
            pdf.finishPage(page)

            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun drawFooter(canvas: Canvas, pageWidth: Int, pageHeight: Int, pageNumber: Int) {
        val footerPaint = Paint().apply {
            color = Color.parseColor("#756B85")
            textSize = 8.5f
            isAntiAlias = true
        }
        canvas.drawText(
            "EndoCare · Datos almacenados exclusivamente en el dispositivo · Pág. $pageNumber",
            42f,
            pageHeight - 24f,
            footerPaint
        )
        val rightText = "Registro personal informativo"
        val w = footerPaint.measureText(rightText)
        canvas.drawText(rightText, pageWidth - 42f - w, pageHeight - 24f, footerPaint)
    }
}
