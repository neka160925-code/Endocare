package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EndoCard
import com.example.ui.components.SectionTitleRow
import com.example.ui.theme.LavenderPrimary
import com.example.ui.theme.SageTertiary

data class MedicalGlossaryEntry(
    val id: String,
    val term: String,
    val shortSubtitle: String,
    val category: String,
    val plainExplanation: String,
    val studyContext: String
)

object MedicalGlossaryCatalog {
    val entries: List<MedicalGlossaryEntry> = listOf(
        MedicalGlossaryEntry(
            id = "endometrioma",
            term = "Endometrioma",
            shortSubtitle = "Quiste ovárico asociado a endometriosis",
            category = "Estudios de imagen",
            plainExplanation = "Es un quiste benigno que se forma en el ovario cuando tejido similar al del útero crece allí y acumula sangre antigua en cada ciclo. Por su color oscuro en cirugía, a veces los médicos lo llaman 'quiste de chocolate'.",
            studyContext = "Suele aparecer descrito en reportes de ultrasonido o resonancia pélvica con sus medidas en milímetros o centímetros."
        ),
        MedicalGlossaryEntry(
            id = "adenomiosis",
            term = "Adenomiosis",
            shortSubtitle = "Tejido endometrial dentro de la pared muscular del útero",
            category = "Diagnóstico y síntomas",
            plainExplanation = "Ocurre cuando las células del revestimiento interno del útero (endometrio) se meten dentro del músculo uterino. Puede hacer que el útero se sienta más inflamado, pesado y cause cólicos o sangrados más intensos.",
            studyContext = "Puede coexistir con la endometriosis; se sospecha en ultrasonido endovaginal o resonancia cuando la pared del útero se ve engrosada."
        ),
        MedicalGlossaryEntry(
            id = "adherencias",
            term = "Adherencias",
            shortSubtitle = "Bandas de tejido cicatricial entre órganos",
            category = "Anatomía pélvica",
            plainExplanation = "Son pequeñas tiras o 'telarañas' de tejido fibroso que se forman cuando el cuerpo intenta reparar la inflamación crónica. Pueden hacer que órganos cercanos (como ovarios, trompas o intestino) se peguen un poco y duelan al moverse o estirarse.",
            studyContext = "En un ultrasonido avanzado se evalúan observando si los ovarios y el útero se deslizan con suavidad ('signo de deslizamiento')."
        ),
        MedicalGlossaryEntry(
            id = "suelo_pelvico",
            term = "Suelo pélvico",
            shortSubtitle = "Hamaca muscular que sostiene la pelvis",
            category = "Anatomía y alivio",
            plainExplanation = "Es el conjunto de músculos y ligamentos en la base de la pelvis que sostiene la vejiga, el útero y el intestino. Cuando hay dolor pélvico frecuente, estos músculos tienden a tensarse demasiado (hipertonía) como reflejo de defensa.",
            studyContext = "Si notas dolor al sentarte, al orinar o sensación de presión pélvica, la fisioterapia de suelo pélvico suele ayudar mucho a relajarlo."
        ),
        MedicalGlossaryEntry(
            id = "ca_125",
            term = "CA-125",
            shortSubtitle = "Marcador en sangre ligado a inflamación pélvica",
            category = "Laboratorio",
            plainExplanation = "Es una proteína que se mide en un análisis de sangre. Se eleva cuando hay inflamación en la pelvis o el peritoneo —por ejemplo durante la menstruación, con quistes o con endometriosis—, pero NO es una prueba definitiva por sí sola.",
            studyContext = "Un resultado normal no descarta endometriosis, y uno ligeramente alto suele reflejar inflamación benigna; siempre debe interpretarse junto a tus síntomas y ultrasonido."
        ),
        MedicalGlossaryEntry(
            id = "ultrasonido_endovaginal",
            term = "Ultrasonido endovaginal",
            shortSubtitle = "Ecografía pélvica de alta precisión",
            category = "Estudios de imagen",
            plainExplanation = "Es un estudio de imagen que usa una sonda delgada con gel para ver de cerca el útero, los ovarios y la zona detrás del útero con mucha mayor nitidez que el ultrasonido por el abdomen. No usa radiación.",
            studyContext = "Es el estudio inicial más común para buscar endometriomas, signos de adenomiosis o movilidad de los órganos pélvicos. Puedes pedir al especialista que avance despacio si sientes sensibilidad."
        )
    )

    val categories: List<String> = listOf("Todos") + entries.map { it.category }.distinct()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicalGlossarySection(
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var expandedId by remember { mutableStateOf<String?>("endometrioma") }

    val filteredEntries = remember(searchQuery, selectedCategory) {
        val query = searchQuery.trim().lowercase()
        MedicalGlossaryCatalog.entries.filter { entry ->
            val categoryMatch = selectedCategory == "Todos" || entry.category == selectedCategory
            val queryMatch = query.isEmpty() ||
                entry.term.lowercase().contains(query) ||
                entry.shortSubtitle.lowercase().contains(query) ||
                entry.plainExplanation.lowercase().contains(query)
            categoryMatch && queryMatch
        }
    }

    EndoCard(modifier = modifier.testTag("medical_glossary_section")) {
        SectionTitleRow(
            title = "Glosario Médico Sencillo",
            subtitle = "Términos comunes de tus estudios explicados en español cotidiano",
            icon = Icons.Outlined.AutoStories,
            iconTint = SageTertiary
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar término (ej. CA-125, adenomiosis)") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Limpiar búsqueda"
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("glossary_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MedicalGlossaryCatalog.categories.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredEntries.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    text = "No se encontraron términos con ese filtro. Prueba con otra palabra o selecciona 'Todos'.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredEntries.forEach { entry ->
                    val isExpanded = expandedId == entry.id
                    GlossaryTermCard(
                        entry = entry,
                        expanded = isExpanded,
                        onToggle = {
                            expandedId = if (isExpanded) null else entry.id
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlossaryTermCard(
    entry: MedicalGlossaryEntry,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable(onClick = onToggle)
            .minimumInteractiveComponentSize()
            .testTag("glossary_card_${entry.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (expanded) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) {
                LavenderPrimary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.term,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = SageTertiary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = entry.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = SageTertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = entry.shortSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer explicación" else "Ver explicación",
                    tint = LavenderPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.plainExplanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "¿Cómo suele aparecer en consulta o estudios?",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LavenderPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.studyContext,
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
