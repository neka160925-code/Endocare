package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiRecipeUiState
import com.example.domain.SoothingRecipeIdea
import com.example.export.RecipeExporter
import com.example.export.RecipeSaveResult
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiRecipeGeneratorSection(
    aiRecipeState: AiRecipeUiState,
    onGenerateRecipe: (String) -> Unit,
    onReset: () -> Unit
) {
    var ingredientsInput by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }

    val quickIngredients = listOf(
        "Salmón",
        "Calabacín",
        "Jengibre",
        "Espinaca",
        "Avena",
        "Huevo",
        "Aguacate",
        "Cúrcuma"
    )

    EndoCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
        borderColor = LavenderPrimary.copy(alpha = 0.40f)
    ) {
        SectionTitleRow(
            title = "Recetas con IA para Karen",
            subtitle = "Escribe 2 o 3 ingredientes que tengas hoy y crea una comida suave en PDF",
            icon = Icons.Rounded.AutoAwesome,
            iconTint = LavenderPrimary
        )

        Spacer(Modifier.height(12.dp))

        if (!showForm && aiRecipeState is AiRecipeUiState.Idle) {
            Button(
                onClick = { showForm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_ai_recipe_generator_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Crear receta con lo que tengo hoy")
            }
        } else {
            OutlinedTextField(
                value = ingredientsInput,
                onValueChange = { ingredientsInput = it },
                label = { Text("2 o 3 ingredientes disponibles (ej. calabacín, huevo, jengibre)") },
                singleLine = false,
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_recipe_ingredients_input")
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Agregar rápido:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickIngredients.forEach { ing ->
                    AssistChip(
                        onClick = {
                            val current = ingredientsInput.trim()
                            ingredientsInput = when {
                                current.isEmpty() -> ing
                                current.contains(ing, ignoreCase = true) -> current
                                else -> "$current, $ing"
                            }
                        },
                        label = { Text(ing) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { onGenerateRecipe(ingredientsInput) },
                enabled = ingredientsInput.isNotBlank() && aiRecipeState !is AiRecipeUiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("generate_ai_recipe_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sugerir comida antiinflamatoria")
            }

            when (aiRecipeState) {
                is AiRecipeUiState.Idle -> Unit
                is AiRecipeUiState.Loading -> {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Gemini está preparando una receta suave con tus ingredientes...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                is AiRecipeUiState.Error -> {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_recipe_error"),
                        shape = MaterialTheme.shapes.medium,
                        color = CoralSecondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = aiRecipeState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is AiRecipeUiState.Success -> {
                    Spacer(Modifier.height(14.dp))
                    GeneratedAiRecipeResultCard(
                        recipe = aiRecipeState.recipe,
                        onClear = {
                            onReset()
                            showForm = false
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Aviso: Las funciones de IA requieren Firebase habilitado; actualmente se muestran recetas de ejemplo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeneratedAiRecipeResultCard(
    recipe: SoothingRecipeIdea,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var savedMessage by remember(recipe.id) { mutableStateOf<String?>(null) }
    var saveError by remember(recipe.id) { mutableStateOf<String?>(null) }
    var isSaving by remember(recipe.id) { mutableStateOf(false) }

    val safCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isSaving = true
                val result = withContext(Dispatchers.IO) {
                    RecipeExporter.writeRecipePdfToUri(context, uri, recipe)
                }
                isSaving = false
                when (result) {
                    is RecipeSaveResult.SavedToDownloads -> {
                        saveError = null
                        savedMessage = "Receta IA guardada en Descargas (${result.fileName})."
                    }
                    is RecipeSaveResult.Failed -> {
                        savedMessage = null
                        saveError = result.message
                    }
                    is RecipeSaveResult.RequiresSafPicker -> Unit
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_recipe_result_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LavenderPrimary.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = recipe.typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = LavenderPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${recipe.prepMinutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                recipe.keyBenefits.forEach { badge ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SageTertiary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SageTertiary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = recipe.benefit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Ingredientes",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            recipe.ingredients.forEach { ing ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Spa,
                        contentDescription = null,
                        tint = LavenderPrimary,
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = ing,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Preparación",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            recipe.steps.forEachIndexed { idx, step ->
                Text(
                    text = "${idx + 1}. $step",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            savedMessage?.let { msg ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_recipe_download_confirmation"),
                    shape = RoundedCornerShape(10.dp),
                    color = SageTertiary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = SageTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            saveError?.let { err ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralSecondary
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            val result = withContext(Dispatchers.IO) {
                                RecipeExporter.saveRecipePdfToDownloads(context, recipe)
                            }
                            isSaving = false
                            when (result) {
                                is RecipeSaveResult.SavedToDownloads -> {
                                    saveError = null
                                    savedMessage = "Guardado en Descargas (${result.folderLabel}/${result.fileName})."
                                }
                                is RecipeSaveResult.RequiresSafPicker -> {
                                    safCreateLauncher.launch(result.suggestedFileName)
                                }
                                is RecipeSaveResult.Failed -> {
                                    savedMessage = null
                                    saveError = result.message
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("download_ai_recipe_pdf_button")
                ) {
                    Text(
                        text = if (isSaving) "Guardando..." else "📥 Descargar PDF",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = { RecipeExporter.shareRecipeViaWhatsApp(context, recipe) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SageTertiary),
                    border = BorderStroke(1.dp, SageTertiary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "WhatsApp",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onClear,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Limpiar sugerencia", fontWeight = FontWeight.Medium)
            }
        }
    }
}
