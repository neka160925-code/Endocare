package com.example.domain

data class GentleStretchPosture(
    val id: String,
    val title: String,
    val subtitle: String,
    val pelvicBenefit: String,
    val durationSeconds: Int = 45,
    val steps: List<String>
)

object GentleStretchesCatalog {

    const val DEFAULT_DURATION_SECONDS = 45

    val postures: List<GentleStretchPosture> = listOf(
        GentleStretchPosture(
            id = "balasana_abierta",
            title = "Postura del Niño con Rodillas Abiertas",
            subtitle = "Balasana suave",
            pelvicBenefit = "Libera tensión lumbar profunda y suaviza la presión en el suelo pélvico.",
            steps = listOf(
                "Colócate de rodillas sobre una esterilla o cama firme y junta los dedos gordos de los pies.",
                "Separa suavemente las rodillas al ancho de tus caderas o un poco más para dejar espacio al abdomen.",
                "Lleva los glúteos hacia los talones y desliza las manos hacia adelante apoyando la frente en un cojín.",
                "Respira hacia la espalda baja durante 45 segundos dejando caer los hombros."
            )
        ),
        GentleStretchPosture(
            id = "rodillas_pecho",
            title = "Rodillas al Pecho con Balanceo Suave",
            subtitle = "Apanasana",
            pelvicBenefit = "Masajea la zona lumbar y alivia cólicos e inflamación abdominal ('endo belly').",
            steps = listOf(
                "Recuéstate boca arriba con la cabeza apoyada cómodamente y los hombros relajados.",
                "Lleva una rodilla y luego la otra hacia tu abdomen sin forzar ni comprimir en exceso.",
                "Abraza tus espinillas o la parte posterior de los muslos con las manos.",
                "Balancéate muy despacio de lado a lado sintiendo el masaje suave en el sacro."
            )
        ),
        GentleStretchPosture(
            id = "mariposa_reclinada",
            title = "Mariposa Reclinada con Apoyo",
            subtitle = "Supta Baddha Konasana",
            pelvicBenefit = "Abre suavemente las caderas y relaja la musculatura pélvica contraída por el dolor.",
            steps = listOf(
                "Acuéstate boca arriba con las rodillas flexionadas y los pies apoyados en el suelo o colchón.",
                "Junta las plantas de los pies y deja que las rodillas caigan suavemente hacia los lados.",
                "Coloca un cojín o manta doblada debajo de cada muslo para sostener sin tirantez.",
                "Coloca tus manos tibias sobre el bajo vientre y respira lento y profundo."
            )
        ),
        GentleStretchPosture(
            id = "gato_vaca_lento",
            title = "Gato - Vaca Lento y Consciente",
            subtitle = "Marjaryasana - Bitilasana",
            pelvicBenefit = "Descomprime vértebras lumbares y moviliza el flujo pélvico sin impacto.",
            steps = listOf(
                "Apoya manos y rodillas en cuatro puntos (coloca una manta bajo las rodillas si lo prefieres).",
                "Al inhalar, suaviza el abdomen hacia abajo mirando ligeramente al frente sin arquear en exceso.",
                "Al exhalar, redondea despacio la espalda hacia el techo llevando el ombligo hacia la columna.",
                "Alterna ambos movimientos al ritmo tranquilo de tu respiración."
            )
        ),
        GentleStretchPosture(
            id = "torsion_supina",
            title = "Torsión Supina Suave",
            subtitle = "Supta Matsyendrasana",
            pelvicBenefit = "Alivia la congestión intestinal, gases y tensión lateral en zona lumbar.",
            steps = listOf(
                "Boca arriba, flexiona ambas rodillas y apóyalas juntas con los pies en el suelo.",
                "Abre tus brazos en cruz a la altura de los hombros con las palmas hacia arriba.",
                "Deja caer lentamente ambas rodillas hacia el lado derecho (coloca un cojín debajo si no llegan al suelo).",
                "Sostén respirando suave; en la siguiente ronda repite hacia el lado izquierdo."
            )
        ),
        GentleStretchPosture(
            id = "piernas_pared",
            title = "Piernas Elevadas en la Pared",
            subtitle = "Viparita Karani",
            pelvicBenefit = "Favorece el retorno venoso pélvico, descansa piernas pesadas y calma el sistema nervioso.",
            steps = listOf(
                "Siéntate de lado pegada a una pared libre y gira suavemente para recostar la espalda.",
                "Estira o semi-flexiona las piernas apoyando los talones cómodamente sobre la pared.",
                "Coloca una almohada delgada bajo el sacro o la cabeza si sientes mayor confort.",
                "Cierra los ojos, suelta la mandíbula y permanece quieta durante los 45 segundos."
            )
        )
    )
}
