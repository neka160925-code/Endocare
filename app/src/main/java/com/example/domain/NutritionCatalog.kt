package com.example.domain

import com.example.model.DailyLog
import com.example.model.DigestiveReaction

enum class TrafficLightCategory(val label: String, val subtitle: String) {
    ALLY("Aliados antiinflamatorios", "Ayudan a modular prostaglandinas e inflamación"),
    MODERATE("Observar tolerancia", "Evalúa cómo responde tu digestión o 'endo belly'"),
    TRIGGER("Posibles detonantes", "Suelen favorecer inflamación pélvica o distensión")
}

data class FoodGuideItem(
    val name: String,
    val category: TrafficLightCategory,
    val reason: String
)

enum class RecipeCategory(val label: String) {
    ALL("Todas"),
    BREAKFAST("Desayunos"),
    LUNCH("Comidas"),
    LIGHT_DINNER("Cenas Ligeras"),
    INFUSIONS("Infusiones Calmantes")
}

enum class NutritionSymptomFilter(val label: String) {
    ALL("Todos los síntomas"),
    INTENSE_CRAMPS("Cólicos intensos"),
    ENDO_BELLY("Inflamación / Endo Belly"),
    FATIGUE("Fatiga")
}

data class SoothingRecipeIdea(
    val id: String,
    val title: String,
    val category: RecipeCategory,
    val typeLabel: String,
    val prepMinutes: Int,
    val keyBenefits: List<String>,
    val benefit: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val tags: Set<NutritionSymptomFilter>
)

data class FoodTriggerInsight(
    val foodName: String,
    val bloatedCount: Int,
    val totalCount: Int
)

object NutritionCatalog {

    val foodGuideItems: List<FoodGuideItem> = listOf(
        // Aliados antiinflamatorios (Verde salvia)
        FoodGuideItem(
            name = "Salmón, sardina o caballa",
            category = TrafficLightCategory.ALLY,
            reason = "Ricos en omega-3 (EPA/DHA), asociados con menor producción de prostaglandinas dolorosas."
        ),
        FoodGuideItem(
            name = "Cúrcuma con pimienta negra",
            category = TrafficLightCategory.ALLY,
            reason = "La curcumina aporta acción antiinflamatoria natural en platos tibios o leche dorada."
        ),
        FoodGuideItem(
            name = "Jengibre fresco",
            category = TrafficLightCategory.ALLY,
            reason = "Ayuda a relajar espasmos uterinos, náuseas y pesadez digestiva."
        ),
        FoodGuideItem(
            name = "Frutos rojos (arándanos, frambuesas)",
            category = TrafficLightCategory.ALLY,
            reason = "Antioxidantes suaves bajos en carga glucémica y amables con la microbiota."
        ),
        FoodGuideItem(
            name = "Verduras cocidas (calabaza, calabacín, espinaca)",
            category = TrafficLightCategory.ALLY,
            reason = "Fáciles de digerir durante brotes de endo belly y ricas en magnesio y hierro vegetal."
        ),
        FoodGuideItem(
            name = "Aceite de oliva virgen extra y aguacate",
            category = TrafficLightCategory.ALLY,
            reason = "Grasas monoinsaturadas protectoras con efecto antioxidante."
        ),
        FoodGuideItem(
            name = "Semillas de lino molidas y chía",
            category = TrafficLightCategory.ALLY,
            reason = "Aportan fibra suave, lignanos y omega-3 vegetal."
        ),

        // Observar tolerancia (Ámbar)
        FoodGuideItem(
            name = "Lácteos de vaca",
            category = TrafficLightCategory.MODERATE,
            reason = "Algunas personas toleran mejor yogur fermentado, kéfir o bebidas vegetales sin azúcar."
        ),
        FoodGuideItem(
            name = "Trigo y gluten",
            category = TrafficLightCategory.MODERATE,
            reason = "Puede acentuar la distensión abdominal en días sensibles; observa si notas diferencia."
        ),
        FoodGuideItem(
            name = "Legumbres enteras (lentejas, garbanzos)",
            category = TrafficLightCategory.MODERATE,
            reason = "Muy nutritivas, pero mejor en puré o bien remojadas si hoy tienes endo belly."
        ),
        FoodGuideItem(
            name = "Café o té negro concentrado",
            category = TrafficLightCategory.MODERATE,
            reason = "La cafeína en exceso puede sensibilizar el sistema nervioso o la vejiga."
        ),

        // Posibles detonantes (Coral)
        FoodGuideItem(
            name = "Azúcares refinados y bollería",
            category = TrafficLightCategory.TRIGGER,
            reason = "Pueden elevar picos de insulina y mediadores proinflamatorios."
        ),
        FoodGuideItem(
            name = "Carnes rojas procesadas y embutidos",
            category = TrafficLightCategory.TRIGGER,
            reason = "Asociadas con mayor carga inflamatoria si se consumen con frecuencia."
        ),
        FoodGuideItem(
            name = "Ultraprocesados y frituras",
            category = TrafficLightCategory.TRIGGER,
            reason = "Grasas refinadas y aditivos que suelen empeorar el dolor y la pesadez."
        ),
        FoodGuideItem(
            name = "Bebidas con gas y alcohol",
            category = TrafficLightCategory.TRIGGER,
            reason = "Aumentan rápidamente la distensión abdominal e irritan la mucosa digestiva."
        )
    )

    val recipeIdeas: List<SoothingRecipeIdea> = listOf(
        // ==================== DESAYUNOS (3) ====================
        SoothingRecipeIdea(
            id = "porridge_avena_chia",
            title = "Porridge tibio de avena sin gluten, chía y arándanos",
            category = RecipeCategory.BREAKFAST,
            typeLabel = "Desayuno",
            prepMinutes = 10,
            keyBenefits = listOf("Energía sostenida", "Rico en Omega-3 vegetal", "Suave con el estómago"),
            benefit = "Evita picos de glucosa en días de fatiga y aporta fibra soluble amable con el intestino.",
            ingredients = listOf(
                "1/2 taza de avena certificada sin gluten",
                "1 taza de bebida vegetal de almendra o coco sin azúcar",
                "1 cucharada de semillas de chía o lino molido",
                "1/3 taza de arándanos frescos o congelados",
                "1/2 cucharadita de canela de Ceilán"
            ),
            steps = listOf(
                "Coloca la avena, la bebida vegetal y la canela en una olla pequeña a fuego medio-bajo.",
                "Remueve suavemente durante 5 a 7 minutos hasta que espese y quede cremosa.",
                "Retira del fuego, mezcla las semillas de chía y deja reposar 2 minutos.",
                "Sirve tibia coronando con los arándanos para conservar sus antioxidantes."
            ),
            tags = setOf(NutritionSymptomFilter.FATIGUE, NutritionSymptomFilter.ENDO_BELLY)
        ),
        SoothingRecipeIdea(
            id = "tostada_trigo_sarraceno_aguacate",
            title = "Tostada de trigo sarraceno con aguacate, huevo y cúrcuma",
            category = RecipeCategory.BREAKFAST,
            typeLabel = "Desayuno",
            prepMinutes = 12,
            keyBenefits = listOf("Reduce inflamación", "Sin gluten", "Rico en grasas saludables"),
            benefit = "Combina grasas monoinsaturadas y proteína ligera para empezar la mañana sin pesadez.",
            ingredients = listOf(
                "2 rebanadas de pan 100% trigo sarraceno o sin gluten",
                "1/2 aguacate maduro",
                "1 o 2 huevos camperos",
                "1 pizca de cúrcuma y pimienta negra recién molida",
                "1 cucharadita de aceite de oliva virgen extra y unas gotas de limón"
            ),
            steps = listOf(
                "Tuesta ligeramente las rebanadas de pan hasta que queden tibias y crujientes.",
                "Machaca el aguacate con unas gotas de limón, una pizca de sal marina y aceite de oliva.",
                "Prepara el huevo pasado por agua o a la plancha con fuego suave (4 a 5 minutos).",
                "Unta el aguacate sobre el pan, coloca el huevo encima y espolvorea cúrcuma con pimienta."
            ),
            tags = setOf(NutritionSymptomFilter.FATIGUE, NutritionSymptomFilter.INTENSE_CRAMPS)
        ),
        SoothingRecipeIdea(
            id = "pudding_lino_frambuesas",
            title = "Pudding cremoso de coco, lino molido y frambuesas",
            category = RecipeCategory.BREAKFAST,
            typeLabel = "Desayuno",
            prepMinutes = 8,
            keyBenefits = listOf("Equilibrio hormonal", "Sin lácteos", "Alto en antioxidantes"),
            benefit = "Las semillas de lino aportan lignanos y omega-3 vegetal sin provocar distensión.",
            ingredients = listOf(
                "1 yogur natural de coco sin azúcar añadida",
                "1 cucharada de semillas de lino doradas molidas",
                "1/2 taza de frambuesas frescas",
                "1 cucharada de nueces troceadas",
                "1 pizca de jengibre en polvo o rallado"
            ),
            steps = listOf(
                "En un bol, mezcla el yogur de coco a temperatura ambiente con el lino molido y el jengibre.",
                "Deja reposar 3 minutos para que el lino espese suavemente la textura.",
                "Añade las frambuesas y las nueces troceadas justo antes de servir.",
                "Acompaña con un vaso de agua tibia o infusión suave."
            ),
            tags = setOf(NutritionSymptomFilter.ENDO_BELLY, NutritionSymptomFilter.FATIGUE)
        ),

        // ==================== COMIDAS (4) ====================
        SoothingRecipeIdea(
            id = "salmon_brocoli_aguacate",
            title = "Salmón al horno con brócoli tierno y aguacate",
            category = RecipeCategory.LUNCH,
            typeLabel = "Comida",
            prepMinutes = 22,
            keyBenefits = listOf("Rico en Omega-3", "Reduce inflamación", "Aporta magnesio"),
            benefit = "Alta densidad de EPA y DHA para modular prostaglandinas en días de cólicos intensos.",
            ingredients = listOf(
                "1 lomo de salmón salvaje o de calidad (150 g)",
                "1 taza de ramilletes de brócoli",
                "1/2 aguacate en láminas",
                "1 cucharada de aceite de oliva virgen extra",
                "1/2 cucharadita de cúrcuma y jugo de medio limón"
            ),
            steps = listOf(
                "Precalienta el horno o freidora de aire a 180 °C.",
                "Unta el salmón con aceite de oliva, cúrcuma, limón y una pizca de sal.",
                "Hornea el salmón durante 14 a 16 minutos hasta que esté jugoso por dentro.",
                "Cocina el brócoli al vapor 5 minutos para que quede tierno y fácil de digerir, y sirve con el aguacate."
            ),
            tags = setOf(NutritionSymptomFilter.INTENSE_CRAMPS, NutritionSymptomFilter.FATIGUE)
        ),
        SoothingRecipeIdea(
            id = "bowl_quinoa_espinaca",
            title = "Bowl tibio de quinoa, espinaca salteada y semillas de calabaza",
            category = RecipeCategory.LUNCH,
            typeLabel = "Comida",
            prepMinutes = 18,
            keyBenefits = listOf("Rico en hierro y magnesio", "Sin gluten", "Recupera energía"),
            benefit = "Repone hierro y magnesio de fácil absorción para combatir el agotamiento menstrual.",
            ingredients = listOf(
                "1 taza de quinoa cocida y bien lavada",
                "2 puñados de espinaca fresca",
                "1 huevo poché o 100 g de tofu firme salteado",
                "1 cucharada de semillas de calabaza tostadas",
                "1 cucharada de aceite de oliva virgen extra y orégano"
            ),
            steps = listOf(
                "Saltea la espinaca en una sartén con aceite de oliva durante 2 minutos hasta que pierda volumen.",
                "Añade la quinoa cocida y mezcla a fuego bajo para entibiar todo el plato.",
                "Cocina el huevo poché o dora el tofu en cubitos con orégano.",
                "Sirve en un bol amplio y termina con las semillas de calabaza por encima."
            ),
            tags = setOf(NutritionSymptomFilter.FATIGUE, NutritionSymptomFilter.INTENSE_CRAMPS)
        ),
        SoothingRecipeIdea(
            id = "sardinas_boniato_calabacin",
            title = "Boniato asado con sardinas al limón y calabacín",
            category = RecipeCategory.LUNCH,
            typeLabel = "Comida",
            prepMinutes = 25,
            keyBenefits = listOf("Ultra rico en Omega-3", "Calma prostaglandinas", "Bajo en FODMAP irritantes"),
            benefit = "Las sardinas aportan omega-3 y vitamina D mientras el boniato brinda energía amable.",
            ingredients = listOf(
                "1 boniato mediano pelado y en cubos pequeños",
                "1 lata de sardinas en aceite de oliva virgen extra",
                "1 calabacín pequeño en rodajas finas",
                "1 cucharadita de romero o tomillo seco",
                "Jugo de limón fresco"
            ),
            steps = listOf(
                "Cuece al vapor o asa los cubos de boniato y el calabacín con romero durante 15–18 minutos.",
                "Escurre ligeramente las sardinas conservando un poco de su aceite de oliva.",
                "Coloca las verduras tibias en el plato y acomoda las sardinas encima.",
                "Rocía con jugo de limón fresco justo antes de comer."
            ),
            tags = setOf(NutritionSymptomFilter.INTENSE_CRAMPS, NutritionSymptomFilter.ENDO_BELLY)
        ),
        SoothingRecipeIdea(
            id = "pollo_arroz_jazmin_jengibre",
            title = "Pechuga al jengibre con arroz jazmín y zanahoria al vapor",
            category = RecipeCategory.LUNCH,
            typeLabel = "Comida",
            prepMinutes = 20,
            keyBenefits = listOf("Antiespasmódico", "Antiinflamación digestiva", "Proteína magra"),
            benefit = "Plato limpio, cálido y bajo en fibra fermentable ideal cuando el abdomen está muy sensible.",
            ingredients = listOf(
                "140 g de pechuga de pollo o pavo en tiras",
                "3/4 taza de arroz jazmín o basmati bien lavado y cocido",
                "1 zanahoria grande en rodajas finas",
                "1 cucharadita de jengibre fresco rallado",
                "1 cucharada de aceite de oliva virgen extra"
            ),
            steps = listOf(
                "Cocina la zanahoria al vapor durante 8 minutos hasta que quede bien blanda.",
                "En una sartén, entibia el aceite de oliva con el jengibre rallado durante 30 segundos.",
                "Dora suavemente las tiras de pollo a fuego medio 5–6 minutos sin tostar demasiado.",
                "Sirve junto con el arroz jazmín tibio y las zanahorias al vapor."
            ),
            tags = setOf(NutritionSymptomFilter.ENDO_BELLY)
        ),

        // ==================== CENAS LIGERAS (3) ====================
        SoothingRecipeIdea(
            id = "crema_calabaza_zanahoria",
            title = "Crema tibia de calabaza, zanahoria y aceite de oliva",
            category = RecipeCategory.LIGHT_DINNER,
            typeLabel = "Cena Ligera",
            prepMinutes = 20,
            keyBenefits = listOf("Alivia Endo Belly", "Digestión mínima", "Efecto reconfortante"),
            benefit = "Textura suave y tibia que reduce el esfuerzo digestivo nocturno y desinflama el abdomen.",
            ingredients = listOf(
                "300 g de calabaza pelada en cubos",
                "2 zanahorias medianas en rodajas",
                "1 trocito de jengibre fresco (1 cm)",
                "2 tazas de caldo suave de verduras o agua",
                "1 cucharada de aceite de oliva virgen extra"
            ),
            steps = listOf(
                "Cuece la calabaza, la zanahoria y el jengibre en el caldo suave durante 15 minutos hasta que estén tiernos.",
                "Retira del fuego y tritura hasta obtener una crema sedosa.",
                "Añade el aceite de oliva en crudo al final para preservar sus polifenoles.",
                "Tómala tibia, sin prisa, evitando beber líquidos fríos acompañándola."
            ),
            tags = setOf(NutritionSymptomFilter.ENDO_BELLY, NutritionSymptomFilter.INTENSE_CRAMPS)
        ),
        SoothingRecipeIdea(
            id = "caldo_miso_calabacin_tofu",
            title = "Sopa ligera de miso suave, calabacín y tofu sedoso",
            category = RecipeCategory.LIGHT_DINNER,
            typeLabel = "Cena Ligera",
            prepMinutes = 12,
            keyBenefits = listOf("Cuida la microbiota", "Muy baja en grasa", "Hidratación nocturna"),
            benefit = "Aporta probióticos suaves y calor interno sin generar pesadez antes de dormir.",
            ingredients = listOf(
                "2 tazas de agua o caldo vegetal claro",
                "1 cucharada rasa de pasta de miso blanco (sin hervir)",
                "1/2 calabacín en medias lunas muy finas",
                "100 g de tofu sedoso en cubos",
                "1 pizca de jengibre rallado"
            ),
            steps = listOf(
                "Lleva el agua o caldo con el calabacín y el jengibre a hervor suave durante 5 minutos.",
                "Añade los cubos de tofu sedoso y apaga el fuego para que solo se entibien.",
                "Disuelve el miso en un cucharón del caldo tibio (nunca hirviendo) e incorpóralo al final.",
                "Sirve enseguida en un tazón hondo."
            ),
            tags = setOf(NutritionSymptomFilter.ENDO_BELLY, NutritionSymptomFilter.FATIGUE)
        ),
        SoothingRecipeIdea(
            id = "tortilla_espinacas_calabacin",
            title = "Tortilla francesa tierna de calabacín y hojas de espinaca",
            category = RecipeCategory.LIGHT_DINNER,
            typeLabel = "Cena Ligera",
            prepMinutes = 10,
            keyBenefits = listOf("Rica en magnesio", "Cena en 10 minutos", "Descanso reparador"),
            benefit = "Proteína ligera de rápida digestión combinada con verduras cocidas ricas en magnesio.",
            ingredients = listOf(
                "2 huevos camperos",
                "1/2 calabacín rallado o en daditos muy pequeños",
                "1 puñado pequeño de espinacas picadas",
                "1 cucharadita de aceite de oliva virgen extra",
                "1 pizca de cúrcuma y perejil fresco"
            ),
            steps = listOf(
                "Saltea el calabacín y la espinaca en aceite de oliva durante 4 minutos hasta que ablanden.",
                "Bate ligeramente los huevos con la cúrcuma y una pizca de sal.",
                "Vierte los huevos sobre las verduras a fuego bajo y cuaja 2–3 minutos sin resecar.",
                "Dobla suavemente y sirve tibia."
            ),
            tags = setOf(NutritionSymptomFilter.FATIGUE, NutritionSymptomFilter.INTENSE_CRAMPS)
        ),

        // ==================== INFUSIONES CALMANTES (4) ====================
        SoothingRecipeIdea(
            id = "infusion_jengibre_curcuma_manzanilla",
            title = "Infusión tibia de jengibre, cúrcuma y manzanilla",
            category = RecipeCategory.INFUSIONS,
            typeLabel = "Infusión Calmante",
            prepMinutes = 7,
            keyBenefits = listOf("Calma cólicos", "Antiinflamatoria", "Sin cafeína"),
            benefit = "Ayuda a relajar la musculatura lisa uterina y suaviza la tensión pélvica.",
            ingredients = listOf(
                "3 rodajas finas de jengibre fresco",
                "1 pizca de cúrcuma en polvo (o 2 rodajas frescas)",
                "1 cucharada de flores de manzanilla",
                "1 taza grande de agua caliente (250 ml)"
            ),
            steps = listOf(
                "Hierve el agua con las rodajas de jengibre y la cúrcuma a fuego lento durante 3 minutos.",
                "Retira del fuego y añade las flores de manzanilla.",
                "Tapa la taza o tetera y deja reposar 5 minutos.",
                "Cuela y bebe a sorbos tibios mientras aplicas calor suave en el vientre."
            ),
            tags = setOf(NutritionSymptomFilter.INTENSE_CRAMPS, NutritionSymptomFilter.ENDO_BELLY)
        ),
        SoothingRecipeIdea(
            id = "te_menta_hinojo",
            title = "Té digestivo de menta piperita y semillas de hinojo",
            category = RecipeCategory.INFUSIONS,
            typeLabel = "Infusión Calmante",
            prepMinutes = 6,
            keyBenefits = listOf("Desinflama abdomen", "Alivia gases", "Efecto antiespasmódico"),
            benefit = "Combinación clásica para disminuir presión intestinal y episodios agudos de endo belly.",
            ingredients = listOf(
                "6 a 8 hojas de menta piperita fresca (o 1 cdta. seca)",
                "1/2 cucharadita de semillas de hinojo machacadas",
                "1 taza de agua recién hervida (250 ml)"
            ),
            steps = listOf(
                "Machaca ligeramente las semillas de hinojo para liberar sus aceites esenciales.",
                "Coloca la menta y el hinojo en una taza y vierte el agua caliente.",
                "Tapa y deja infusionar durante 5 a 6 minutos.",
                "Cuela y toma lentamente después de comer o cuando sientas distensión."
            ),
            tags = setOf(NutritionSymptomFilter.ENDO_BELLY)
        ),
        SoothingRecipeIdea(
            id = "leche_dorada_suave",
            title = "Leche dorada cremosa de almendra, cúrcuma y canela",
            category = RecipeCategory.INFUSIONS,
            typeLabel = "Infusión Calmante",
            prepMinutes = 8,
            keyBenefits = listOf("Reduce inflamación", "Induce relajación", "Sin lácteos ni cafeína"),
            benefit = "Bebida reconfortante de noche que potencia la absorción de curcumina sin irritar el estómago.",
            ingredients = listOf(
                "1 taza de bebida de almendra o avena sin azúcar",
                "1/2 cucharadita de cúrcuma en polvo",
                "1 pizca pequeña de pimienta negra",
                "1/4 cucharadita de canela y 1 pizca de jengibre",
                "1/2 cucharadita de aceite de coco (opcional)"
            ),
            steps = listOf(
                "Calienta la bebida vegetal en un cazo pequeño a fuego bajo sin que llegue a hervir fuerte.",
                "Bate con varillas la cúrcuma, la canela, el jengibre y la pimienta negra durante 3 minutos.",
                "Añade el aceite de coco si deseas una textura más sedosa.",
                "Sirve en tu taza favorita antes de descansar."
            ),
            tags = setOf(NutritionSymptomFilter.INTENSE_CRAMPS, NutritionSymptomFilter.FATIGUE)
        ),
        SoothingRecipeIdea(
            id = "infusion_frambuesa_melisa",
            title = "Infusión relajante de hoja de frambuesa y melisa",
            category = RecipeCategory.INFUSIONS,
            typeLabel = "Infusión Calmante",
            prepMinutes = 7,
            keyBenefits = listOf("Tónico pélvico", "Calma ansiedad y estrés", "Sin teína"),
            benefit = "La melisa ayuda a relajar el sistema nervioso mientras la hoja de frambuesa acompaña el ciclo.",
            ingredients = listOf(
                "1 cucharadita de hojas secas de frambuesa roja",
                "1 cucharadita de hojas de melisa (toronjil)",
                "1 rodaja fina de limón (opcional)",
                "1 taza de agua caliente (250 ml)"
            ),
            steps = listOf(
                "Coloca las hierbas en un infusor o tetera.",
                "Vierte el agua caliente justo antes del punto de ebullición.",
                "Tapa y deja reposar durante 6 minutos para aprovechar sus compuestos calmantes.",
                "Cuela, agrega la rodaja de limón si te apetece y disfruta con respiraciones profundas."
            ),
            tags = setOf(NutritionSymptomFilter.INTENSE_CRAMPS, NutritionSymptomFilter.FATIGUE)
        )
    )

    fun filterRecipes(
        category: RecipeCategory,
        symptomFilter: NutritionSymptomFilter
    ): List<SoothingRecipeIdea> {
        return recipeIdeas.filter { recipe ->
            val matchesCategory = category == RecipeCategory.ALL || recipe.category == category
            val matchesSymptom = symptomFilter == NutritionSymptomFilter.ALL || symptomFilter in recipe.tags
            matchesCategory && matchesSymptom
        }
    }

    fun extractTriggerInsights(logs: Map<String, DailyLog>): List<FoodTriggerInsight> {
        val grouped = mutableMapOf<String, MutableList<DigestiveReaction>>()
        logs.values.forEach { day ->
            day.foodLogs.forEach { food ->
                val clean = food.name.trim()
                if (clean.isNotEmpty()) {
                    grouped.getOrPut(clean) { mutableListOf() }.add(food.reaction)
                }
            }
        }
        return grouped.entries.mapNotNull { (name, reactions) ->
            val bloated = reactions.count { it == DigestiveReaction.BLOATED }
            if (bloated > 0) {
                FoodTriggerInsight(
                    foodName = name,
                    bloatedCount = bloated,
                    totalCount = reactions.size
                )
            } else null
        }.sortedByDescending { it.bloatedCount }
    }
}
