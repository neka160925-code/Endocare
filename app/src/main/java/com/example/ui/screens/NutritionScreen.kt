package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Traffic
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.AiRecipeUiState
import com.example.domain.NutritionCatalog
import com.example.domain.TrafficLightCategory
import com.example.model.DigestiveReaction
import com.example.model.EndoDate
import com.example.model.FoodLogEntry
import com.example.model.MealTime
import com.example.ui.EndoCareUiState
import com.example.ui.components.EndoCard
import com.example.ui.components.OfflinePrivacyPill
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    uiState: EndoCareUiState,
    onSelectDate: (EndoDate) -> Unit,
    onAddFoodLog: (String, MealTime, DigestiveReaction, String) -> Unit,
    onRemoveFoodLog: (String) -> Unit,
    onGenerateAiRecipe: (String) -> Unit,
    onResetAiRecipe: () -> Unit
) {
    val log = uiState.selectedLog
    var selectedTrafficCategory by remember { mutableStateOf(TrafficLightCategory.ALLY) }
    var showAddFoodDialog by remember { mutableStateOf(false) }
    var presetFoodName by remember { mutableStateOf("") }

    val filteredTrafficItems = remember(selectedTrafficCategory) {
        NutritionCatalog.foodGuideItems.filter { it.category == selectedTrafficCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nutrition_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            EndoCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nutrición y Detonantes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    OfflinePrivacyPill()
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Guía antiinflamatoria amable y diario digestivo para descubrir qué alimentos cuidan tu abdomen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            DateStepperHeader(
                selectedDate = uiState.selectedDate,
                today = uiState.today,
                onPreviousDay = { onSelectDate(uiState.selectedDate.minusDays(1)) },
                onNextDay = { onSelectDate(uiState.selectedDate.plusDays(1)) }
            )
        }

        // (c) Registro rápido de comidas y detonantes
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Diario de Comidas y Tolerancia",
                    subtitle = "Anota lo que comiste y cómo reaccionó tu digestión",
                    icon = Icons.Outlined.Restaurant,
                    iconTint = SageTertiary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        presetFoodName = ""
                        showAddFoodDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_food_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar comida o infusión")
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Registro rápido",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                val quickFoods = listOf(
                    "Infusión de jengibre",
                    "Salmón y verduras",
                    "Crema de calabaza",
                    "Avena sin gluten",
                    "Lácteos",
                    "Café",
                    "Pan / gluten"
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickFoods.forEach { foodName ->
                        AssistChip(
                            onClick = {
                                presetFoodName = foodName
                                showAddFoodDialog = true
                            },
                            label = { Text(foodName) }
                        )
                    }
                }

                if (log.foodLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        log.foodLogs.forEach { food ->
                            FoodLogRow(
                                entry = food,
                                onDelete = { onRemoveFoodLog(food.id) }
                            )
                        }
                    }
                }

                val triggers = uiState.foodTriggerInsights
                if (triggers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = CoralSecondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = CoralSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Posibles detonantes detectados en tu historial",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = triggers.take(3).joinToString(" · ") {
                                        "${it.foodName} (${it.bloatedCount}x inflamación)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // (a) Semáforo de Alimentos para Endometriosis
        item {
            EndoCard {
                SectionTitleRow(
                    title = "Semáforo de Alimentos",
                    subtitle = "Orientación antiinflamatoria para endometriosis",
                    icon = Icons.Outlined.Traffic,
                    iconTint = LavenderPrimary
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrafficLightCategory.entries.forEach { cat ->
                        val selected = selectedTrafficCategory == cat
                        val dotColor = trafficLightColor(cat)
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTrafficCategory = cat },
                            label = { Text(cat.label) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            },
                            modifier = Modifier.testTag("traffic_${cat.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = selectedTrafficCategory.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val accent = trafficLightColor(selectedTrafficCategory)
                    filteredTrafficItems.forEach { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = accent.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Generador de Recetas Antiinflamatorias con IA (Gemini)
        item {
            AiRecipeGeneratorSection(
                aiRecipeState = uiState.aiRecipeState,
                onGenerateRecipe = onGenerateAiRecipe,
                onReset = onResetAiRecipe
            )
        }

        // Recetario Antiinflamatorio Categorizado (14 recetas + descarga PDF + WhatsApp)
        item {
            RecipeBookSection()
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddFoodDialog) {
        AddFoodLogDialog(
            initialName = presetFoodName,
            onDismiss = { showAddFoodDialog = false },
            onSave = { name, mealTime, reaction, note ->
                onAddFoodLog(name, mealTime, reaction, note)
                showAddFoodDialog = false
            }
        )
    }
}

@Composable
private fun FoodLogRow(
    entry: FoodLogEntry,
    onDelete: () -> Unit
) {
    val reactionColor = when (entry.reaction) {
        DigestiveReaction.WELL -> SageTertiary
        DigestiveReaction.MILD -> AmberWarm
        DigestiveReaction.BLOATED -> CoralSecondary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = entry.mealTime.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(reactionColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = entry.reaction.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = reactionColor
                    )
                }
                if (entry.note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Eliminar registro de comida",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFoodLogDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String, MealTime, DigestiveReaction, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var mealTime by remember { mutableStateOf(MealTime.LUNCH) }
    var reaction by remember { mutableStateOf(DigestiveReaction.WELL) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar comida o infusión") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Alimento o bebida") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("food_name_input")
                )

                Text("Momento del día", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealTime.entries.forEach { mt ->
                        FilterChip(
                            selected = mealTime == mt,
                            onClick = { mealTime = mt },
                            label = { Text(mt.label) }
                        )
                    }
                }

                Text("¿Cómo te sentó?", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DigestiveReaction.entries.forEach { react ->
                        FilterChip(
                            selected = reaction == react,
                            onClick = { reaction = react },
                            label = { Text(react.label) },
                            modifier = Modifier.testTag("food_reaction_${react.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota opcional (ej. a las 2 horas)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, mealTime, reaction, note) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_food")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun trafficLightColor(category: TrafficLightCategory): Color = when (category) {
    TrafficLightCategory.ALLY -> SageTertiary
    TrafficLightCategory.MODERATE -> AmberWarm
    TrafficLightCategory.TRIGGER -> CoralSecondary
}
