package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val LOVE_CORNER_COLLECTION = "buzon_nk_050725"
const val LOVE_CORNER_ROOM_CODE = "nk_050725"

enum class CanvasBackgroundTheme(
    val wireValue: String,
    val label: String,
    val color: Color,
    val androidArgb: Int
) {
    CREAM(
        wireValue = "cream",
        label = "Blanco crema",
        color = Color(0xFFFFF8F0),
        androidArgb = android.graphics.Color.rgb(255, 248, 240)
    ),
    NIGHT(
        wireValue = "night",
        label = "Oscuro noche",
        color = Color(0xFF15121D),
        androidArgb = android.graphics.Color.rgb(21, 18, 29)
    );

    companion object {
        fun fromWire(value: String?): CanvasBackgroundTheme =
            entries.firstOrNull { it.wireValue == value } ?: CREAM
    }
}

enum class BrushThickness(
    val label: String,
    val widthDp: Float,
    val relativeRatio: Float
) {
    FINE("Fino", 3.5f, 0.008f),
    MEDIUM("Medio", 8.5f, 0.018f),
    THICK("Grueso", 17f, 0.036f)
}

data class DrawingColorOption(
    val name: String,
    val color: Color,
    val argb: Int
)

object LoveCornerPalette {
    // 14 colores variados: 6 pastel/románticos + 5 vivos + 3 básicos
    val colors: List<DrawingColorOption> = listOf(
        // Pastel y románticos (6)
        DrawingColorOption("Lavanda", Color(0xFFB388FF), android.graphics.Color.rgb(179, 136, 255)),
        DrawingColorOption("Rosa pastel", Color(0xFFF8BBD0), android.graphics.Color.rgb(248, 187, 208)),
        DrawingColorOption("Coral", Color(0xFFFF8A80), android.graphics.Color.rgb(255, 138, 128)),
        DrawingColorOption("Durazno", Color(0xFFFFCCBC), android.graphics.Color.rgb(255, 204, 188)),
        DrawingColorOption("Verde menta", Color(0xFF80CBC4), android.graphics.Color.rgb(128, 203, 196)),
        DrawingColorOption("Azul cielo", Color(0xFF81D4FA), android.graphics.Color.rgb(129, 212, 250)),
        // Vivos (5)
        DrawingColorOption("Rojo pasión", Color(0xFFE53935), android.graphics.Color.rgb(229, 57, 53)),
        DrawingColorOption("Amarillo sol", Color(0xFFFDD835), android.graphics.Color.rgb(253, 216, 53)),
        DrawingColorOption("Morado", Color(0xFF8E24AA), android.graphics.Color.rgb(142, 36, 170)),
        DrawingColorOption("Turquesa", Color(0xFF00ACC1), android.graphics.Color.rgb(0, 172, 193)),
        DrawingColorOption("Naranja", Color(0xFFFB8C00), android.graphics.Color.rgb(251, 140, 0)),
        // Básicos (3)
        DrawingColorOption("Blanco", Color(0xFFFFFFFF), android.graphics.Color.rgb(255, 255, 255)),
        DrawingColorOption("Negro", Color(0xFF1E1B24), android.graphics.Color.rgb(30, 27, 36)),
        DrawingColorOption("Café", Color(0xFF6D4C41), android.graphics.Color.rgb(109, 76, 65))
    )
}

data class NormalizedStroke(
    val points: List<Offset>,
    val colorArgb: Int,
    val widthRatio: Float,
    val isEraser: Boolean = false
)

const val LOVE_CARD_TYPE_MOOD_ALERT = "mood_alert"

enum class QuickMoodAlert(
    val id: String,
    val emoji: String,
    val chipLabel: String,
    val cardNote: String,
    val confirmationMessage: String
) {
    CALM_DAY(
        id = "calm_day",
        emoji = "🌿",
        chipLabel = "🌿 Día calmado",
        cardNote = "🌿 Día calmado · Hoy me siento tranquila y en paz 💜",
        confirmationMessage = "Aviso enviado: 🌿 Día calmado"
    ),
    IRRITABLE_SENSITIVE(
        id = "irritable_sensitive",
        emoji = "😤",
        chipLabel = "😤 Estoy irritable / sensible",
        cardNote = "😤 Estoy irritable / sensible · Hoy necesito un poquito extra de paciencia y suavidad 💜",
        confirmationMessage = "Aviso enviado: 😤 Estoy irritable / sensible"
    ),
    NEED_CUDDLES(
        id = "need_cuddles",
        emoji = "🫂",
        chipLabel = "🫂 Necesito apapacho",
        cardNote = "🫂 Necesito apapacho · Un abrazo, cariño y descanso me vendrían súper bien hoy 💜",
        confirmationMessage = "Aviso enviado: 🫂 Necesito apapacho"
    ),
    CRAVING_WARM_TEA(
        id = "craving_warm_tea",
        emoji = "🍵",
        chipLabel = "🍵 Antojo / Té calentito",
        cardNote = "🍵 Antojo / Té calentito · Se me antoja algo rico o un tecito tibio hoy ✨",
        confirmationMessage = "Aviso enviado: 🍵 Antojo / Té calentito"
    )
}

@Keep
@IgnoreExtraProperties
data class LoveCard(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val roomCode: String = LOVE_CORNER_ROOM_CODE,
    val senderLabel: String = "N ❤️",
    val canvasTheme: String = CanvasBackgroundTheme.CREAM.wireValue,
    val type: String? = null,
    val noteText: String? = null,
    val drawingBase64: String? = null,
    val photoBase64: String? = null,
    @ServerTimestamp val timestamp: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveTimestamp: Timestamp?
        get() = createdAt ?: timestamp

    val isMoodAlert: Boolean
        get() = type == LOVE_CARD_TYPE_MOOD_ALERT

    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "roomCode" to roomCode,
            "senderLabel" to senderLabel,
            "canvasTheme" to canvasTheme,
            "type" to type?.takeIf { it.isNotBlank() },
            "noteText" to noteText?.takeIf { it.isNotBlank() },
            "drawingBase64" to drawingBase64?.takeIf { it.isNotBlank() },
            "photoBase64" to photoBase64?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}
