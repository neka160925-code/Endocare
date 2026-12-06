package com.example.ai

import android.util.Log
import com.example.domain.NutritionSymptomFilter
import com.example.domain.RecipeCategory
import com.example.domain.SoothingRecipeIdea
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val RECIPE_AI_TAG = "AiRecipeGenerator"
private const val RECIPE_PRIMARY_TIMEOUT_MS = 25_000L
private const val RECIPE_FALLBACK_TIMEOUT_MS = 35_000L

private val RECIPE_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val RECIPE_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val RECIPE_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiRecipeUiState {
    data object Idle : AiRecipeUiState
    data object Loading : AiRecipeUiState
    data class Success(val recipe: SoothingRecipeIdea) : AiRecipeUiState
    data class Error(val message: String) : AiRecipeUiState
}

class AiRecipeGenerator {

    private val recipeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Nombre atractivo y cálido del plato antiinflamatorio en español"),
            "mealType" to Schema.enumeration(
                values = listOf("Desayuno", "Comida", "Cena Ligera", "Infusión Calmante"),
                description = "Categoría del plato"
            ),
            "prepMinutes" to Schema.integer(description = "Minutos aproximados de preparación"),
            "keyBenefits" to Schema.array(
                items = Schema.string(),
                description = "2 a 3 etiquetas cortas de beneficio (ej. Rico en Omega-3, Digestión suave)"
            ),
            "benefit" to Schema.string(description = "Explicación breve en español de por qué ayuda con endometriosis"),
            "ingredients" to Schema.array(
                items = Schema.string(),
                description = "Lista de ingredientes con cantidades aproximadas"
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "3 a 5 pasos claros de preparación"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            Eres especialista en cocina antiinflamatoria suave y acompañante culinaria personal de Karen dentro de EndoCare.
            Reglas estrictas:
            1. Responde siempre en español cálido, cercano y alentador; menciona a Karen por su nombre ("Karen") con cariño en el campo 'benefit' para motivarla y cuidarla.
            2. Usa los 2 o 3 ingredientes disponibles que indique Karen como base principal y complementa únicamente con básicos suaves y fáciles (ej. aceite de oliva, jengibre, cúrcuma, sal marina, limón o agua/caldo suave).
            3. Evita detonantes inflamatorios comunes (frituras pesadas, azúcar refinada, exceso de picante, alcohol o ultraprocesados).
            4. Prioriza preparaciones tibias o de fácil digestión ideales para días de cólicos, fatiga o 'endo belly'.
            5. Genera recetas realistas, rápidas (10 a 25 minutos) y con instrucciones claras paso a paso.
            """.trimIndent()
        )
    }

    private fun recipeGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recipeSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = recipeGenerationConfig(level),
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || RECIPE_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return RECIPE_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                RECIPE_TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(RECIPE_PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(RECIPE_AI_TAG, "Primary recipe model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(RECIPE_AI_TAG, "Primary recipe model hit transient error; falling back", e)
        }
        return withTimeout(RECIPE_FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun buildRecipePrompt(
        ingredientsInput: String,
        symptomHint: String? = null,
        patientName: String = com.example.model.DEFAULT_PATIENT_NAME
    ): String {
        val cleanName = patientName.trim().ifBlank { com.example.model.DEFAULT_PATIENT_NAME }
        val cleaned = ingredientsInput.trim()
        val hintLine = if (!symptomHint.isNullOrBlank()) {
            "Síntoma principal de hoy a cuidar para $cleanName: $symptomHint.\n"
        } else {
            ""
        }
        return """
            Hola, soy $cleanName. Tengo disponibles estos ingredientes hoy: $cleaned.
            $hintLine
            Sugiere una receta antiinflamatoria suave, reconfortante y fácil de digerir pensada especialmente para $cleanName, hablándole con cercanía y cariño.
        """.trimIndent()
    }

    fun parseRecipeJson(jsonString: String): SoothingRecipeIdea {
        val json = JSONObject(jsonString)
        val title = json.getString("title").trim()
        val mealType = json.optString("mealType", "Comida").trim()
        val prepMinutes = json.optInt("prepMinutes", 15).coerceIn(3, 90)
        val keyBenefitsArray = json.optJSONArray("keyBenefits")
        val keyBenefits = buildList {
            if (keyBenefitsArray != null) {
                for (i in 0 until keyBenefitsArray.length()) {
                    val item = keyBenefitsArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.ifEmpty { listOf("Antiinflamatorio", "Digestión suave") }

        val benefit = json.optString("benefit", "Preparación tibia y amable para días sensibles.").trim()
        val ingredientsArray = json.getJSONArray("ingredients")
        val ingredients = (0 until ingredientsArray.length())
            .map { ingredientsArray.getString(it).trim() }
            .filter { it.isNotEmpty() }

        val stepsArray = json.getJSONArray("steps")
        val steps = (0 until stepsArray.length())
            .map { stepsArray.getString(it).trim() }
            .filter { it.isNotEmpty() }

        val category = when (mealType.lowercase()) {
            "desayuno" -> RecipeCategory.BREAKFAST
            "cena ligera" -> RecipeCategory.LIGHT_DINNER
            "infusión calmante", "infusion calmante" -> RecipeCategory.INFUSIONS
            else -> RecipeCategory.LUNCH
        }

        return SoothingRecipeIdea(
            id = "ia_${System.currentTimeMillis()}",
            title = title,
            category = category,
            typeLabel = "Receta IA · $mealType",
            prepMinutes = prepMinutes,
            keyBenefits = keyBenefits,
            benefit = benefit,
            ingredients = ingredients,
            steps = steps,
            tags = setOf(NutritionSymptomFilter.ENDO_BELLY, NutritionSymptomFilter.INTENSE_CRAMPS)
        )
    }

    suspend fun generateAntiInflammatoryRecipe(
        ingredientsInput: String,
        symptomHint: String? = null,
        patientName: String = com.example.model.DEFAULT_PATIENT_NAME
    ): Result<SoothingRecipeIdea> {
        val prompt = buildRecipePrompt(ingredientsInput, symptomHint, patientName)
        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                Result.failure(IllegalStateException("Gemini no devolvió ninguna receta. Intenta de nuevo."))
            } else {
                Result.success(parseRecipeJson(jsonString))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(RECIPE_AI_TAG, "Recipe generation timed out after fallback", e)
            Result.failure(
                IllegalStateException("La sugerencia tardó demasiado. Verifica tu conexión e inténtalo de nuevo.")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(RECIPE_AI_TAG, "Failed to generate AI recipe", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "No se pudo generar la receta con IA en este momento."
                )
            )
        }
    }
}
