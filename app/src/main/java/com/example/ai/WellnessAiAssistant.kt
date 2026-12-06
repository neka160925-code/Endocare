package com.example.ai

import android.util.Log
import com.example.model.DailyLog
import com.example.model.EndoBellyLevel
import com.example.model.FlowIntensity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "WellnessAiAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

sealed interface WellnessAiUiState {
    data object Idle : WellnessAiUiState
    data object Loading : WellnessAiUiState
    data class Streaming(val text: String) : WellnessAiUiState
    data class Success(val text: String) : WellnessAiUiState
    data class Error(val message: String) : WellnessAiUiState
}

class WellnessAiAssistant {

    private val systemPrompt = content {
        text(
            """
            Eres el Acompañante de Bienestar personal de Karen dentro de EndoCare, una guía cálida, serena, cercana y empática diseñada para cuidarla en su día a día con endometriosis.
            Reglas estrictas:
            1. Dirígete siempre a Karen por su nombre ("Karen") con un tono cálido, afectuoso, respetuoso, claro y cercano, sin tecnicismos fríos.
            2. Usa ÚNICAMENTE los síntomas registrados hoy que se te entregan en el mensaje; no asumas ni inventes datos ni pidas información personal adicional.
            3. Brinda consejos prácticos y reconfortantes de autocuidado para hoy organizados brevemente en:
               - Alimentación suave e infusiones calmantes
               - Calor local y alivio físico suave
               - Respiración y descanso compasivo
            4. No diagnostiques enfermedades ni prescribas dosis de medicamentos.
            5. Termina siempre con un recordatorio claro y amable de que esta es orientación de bienestar y no sustituye la consulta con su ginecólogo.
            6. Sé conciso (máximo ~180 palabras) y fácil de leer en móvil.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun buildTodaySymptomsPrompt(
        todayLog: DailyLog,
        patientName: String = com.example.model.DEFAULT_PATIENT_NAME
    ): String {
        val cleanName = patientName.trim().ifBlank { com.example.model.DEFAULT_PATIENT_NAME }
        val parts = mutableListOf<String>()
        parts.add("Hola, soy $cleanName. Estos son mis síntomas registrados hoy:")
        parts.add("- Nivel de dolor: ${todayLog.painLevel}/10")
        if (todayLog.painLocations.isNotEmpty()) {
            parts.add("- Zonas de dolor: ${todayLog.painLocations.joinToString { it.label }}")
        }
        if (todayLog.endoBelly != EndoBellyLevel.NONE) {
            parts.add("- Inflamación abdominal ('endo belly'): ${todayLog.endoBelly.label}")
        } else {
            parts.add("- Inflamación abdominal: sin inflamación")
        }
        if (todayLog.fatigueLevel > 0) {
            parts.add("- Fatiga: ${todayLog.fatigueLevel}/5")
        }
        todayLog.mood?.let {
            parts.add("- Estado de ánimo: ${it.label}")
        }
        if (todayLog.hasBleeding) {
            val flowText = if (todayLog.flowIntensity != FlowIntensity.NONE) {
                todayLog.flowIntensity.label
            } else {
                "sangrado activo"
            }
            parts.add("- Menstruación hoy: sí ($flowText)")
        } else {
            parts.add("- Menstruación hoy: no")
        }
        parts.add("Por favor dirígete a mí como $cleanName con calidez y dame consejos prácticos y reconfortantes de autocuidado para hoy.")
        return parts.joinToString("\n")
    }

    suspend fun streamTodayGuidance(
        todayLog: DailyLog,
        patientName: String = com.example.model.DEFAULT_PATIENT_NAME,
        onState: (WellnessAiUiState) -> Unit
    ) {
        onState(WellnessAiUiState.Loading)
        val prompt = buildTodaySymptomsPrompt(todayLog, patientName)
        try {
            val fullText = runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onState(WellnessAiUiState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                onState(WellnessAiUiState.Success(fullText.trim()))
            } else {
                onState(WellnessAiUiState.Error("El asistente no devolvió sugerencias. Intenta de nuevo."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI guidance timed out after fallback", e)
            onState(WellnessAiUiState.Error("La respuesta tardó demasiado. Verifica tu conexión e inténtalo de nuevo."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI guidance failed", e)
            onState(
                WellnessAiUiState.Error(
                    e.localizedMessage ?: "No se pudo conectar con el acompañante de bienestar."
                )
            )
        }
    }
}
