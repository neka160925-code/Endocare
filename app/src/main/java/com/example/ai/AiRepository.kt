package com.example.ai

import com.example.domain.NutritionSymptomFilter
import com.example.domain.RecipeCategory
import com.example.domain.SoothingRecipeIdea
import com.example.model.DailyLog
import com.example.model.DEFAULT_PATIENT_NAME
import com.example.model.EndoBellyLevel

interface AiRepository {
    val isPlaceholderMode: Boolean

    suspend fun streamTodayGuidance(
        todayLog: DailyLog,
        patientName: String = DEFAULT_PATIENT_NAME,
        onState: (WellnessAiUiState) -> Unit
    )

    suspend fun generateAntiInflammatoryRecipe(
        ingredientsInput: String,
        symptomHint: String? = null,
        patientName: String = DEFAULT_PATIENT_NAME
    ): Result<SoothingRecipeIdea>
}

class PlaceholderAiRepository : AiRepository {
    override val isPlaceholderMode: Boolean = true

    override suspend fun streamTodayGuidance(
        todayLog: DailyLog,
        patientName: String,
        onState: (WellnessAiUiState) -> Unit
    ) {
        onState(WellnessAiUiState.Loading)
        val cleanName = patientName.trim().ifBlank { DEFAULT_PATIENT_NAME }
        val painNote = when {
            todayLog.painLevel >= 7 -> "con un nivel de dolor alto (${todayLog.painLevel}/10), prioriza el descanso sin culpa"
            todayLog.painLevel >= 4 -> "con molestia moderada (${todayLog.painLevel}/10), date pausas suaves"
            else -> "con dolor leve (${todayLog.painLevel}/10), mantén un ritmo amable"
        }
        val bellyNote = if (todayLog.endoBelly != EndoBellyLevel.NONE) {
            "Para la inflamación (${todayLog.endoBelly.label}), prefiere platos tibios y porciones pequeñas."
        } else {
            "Mantén hidratación tibia a sorbos pequeños durante el día."
        }
        val sampleText = buildString {
            appendLine("[Respuesta de ejemplo · Requiere Firebase]")
            appendLine()
            appendLine("Hola, $cleanName 💜 Hoy ($painNote):")
            appendLine("• Alimentación suave: Infusión tibia de manzanilla o jengibre y caldos fáciles de digerir. $bellyNote")
            appendLine("• Calor local: Aplica una compresa tibia 15–20 minutos en el abdomen bajo o zona lumbar.")
            appendLine("• Respiración y descanso: 4 segundos inhalando, 6 segundos exhalando, sin exigirte de más.")
            appendLine()
            append("Nota: Esta es una orientación de bienestar de muestra y no sustituye la consulta con tu ginecólogo.")
        }
        onState(WellnessAiUiState.Success(sampleText))
    }

    override suspend fun generateAntiInflammatoryRecipe(
        ingredientsInput: String,
        symptomHint: String?,
        patientName: String
    ): Result<SoothingRecipeIdea> {
        val cleanName = patientName.trim().ifBlank { DEFAULT_PATIENT_NAME }
        val items = ingredientsInput
            .split(",", "\n", " y ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("calabacín", "jengibre") }

        val mainText = items.joinToString(", ")
        val hintSuffix = if (!symptomHint.isNullOrBlank()) " Pensada especialmente para $symptomHint." else ""

        return Result.success(
            SoothingRecipeIdea(
                id = "sample_${System.currentTimeMillis()}",
                title = "Bowl tibio suave con ${items.first()}",
                category = RecipeCategory.LIGHT_DINNER,
                typeLabel = "Muestra · Requiere Firebase",
                prepMinutes = 15,
                keyBenefits = listOf("Muestra sin Firebase", "Digestión suave", "Tibio y reconfortante"),
                benefit = "[Respuesta de ejemplo] Hola $cleanName, esta receta de muestra combina $mainText en una preparación tibia y amable con el abdomen.$hintSuffix",
                ingredients = items.map { "1 porción de $it" } + listOf(
                    "1 cdta. de aceite de oliva suave",
                    "1 taza de caldo vegetal tibio o agua",
                    "Una pizca de sal marina"
                ),
                steps = listOf(
                    "Lava y corta en trozos pequeños: $mainText.",
                    "Cocina al vapor o a fuego bajo con el aceite de oliva y un poco de caldo durante 10 minutos.",
                    "Sirve tibio y disfruta despacio en un lugar cómodo."
                ),
                tags = setOf(NutritionSymptomFilter.ENDO_BELLY, NutritionSymptomFilter.INTENSE_CRAMPS)
            )
        )
    }
}
