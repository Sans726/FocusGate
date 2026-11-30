package com.cherry.focusgate.presentation.status

import com.cherry.focusgate.narrative.NarrativeEvidence
import com.cherry.focusgate.narrative.NarrativeStage

internal data class StatusLanguage(
    val system: String,
    val condition: String,
    val examination: String,
    val section: String,
    val sectionDetail: String,
    val appsSection: String,
    val appsDetail: String
)

internal fun statusLanguage(stage: NarrativeStage): StatusLanguage = when (stage) {
    NarrativeStage.INTACT -> StatusLanguage(
        "STATUS", "Señal nominal", "La estructura interna conserva una respuesta limpia.",
        "LECTURA DE SEÑALES", "Cada variación conserva una causa observable",
        "APPS OBSERVADAS", "Actividad registrada dentro del perímetro"
    )
    NarrativeStage.FATIGUE -> StatusLanguage(
        "RHYTHM CHECK", "Variación leve", "La estructura compensa pequeñas discontinuidades.",
        "LECTURA DE SEÑALES", "Algunas variaciones comienzan a repetirse",
        "APPS OBSERVADAS", "Actividad asociada al cambio de ritmo"
    )
    NarrativeStage.INOCULATION -> StatusLanguage(
        "SIGNAL CHECK", "Desfase intermitente", "La lectura interna detecta filamentos sin clasificar.",
        "LECTURA DE VARIACIONES", "El origen del desfase todavía no está clasificado",
        "PRESENCIAS OBSERVADAS", "Aplicaciones relacionadas con el desfase"
    )
    NarrativeStage.COLONIZATION -> StatusLanguage(
        "FIGURE CONDITION", "Desfase recurrente", "Algunas respuestas internas ya no siguen el pulso principal.",
        "LECTURA DE PATRONES", "Las variaciones comienzan a responder entre sí",
        "PRESENCIAS RECURRENTES", "Aplicaciones que reaparecen dentro del patrón"
    )
    NarrativeStage.NECROSIS -> StatusLanguage(
        "MOTOR RESPONSE", "Respuesta involuntaria", "La lectura detecta impulsos que la Figura no inició.",
        "LECTURA PROFUNDA", "La señal propia y la actividad interna se superponen",
        "PRESENCIAS INTERNAS", "Aplicaciones enlazadas a las rutas persistentes"
    )
    NarrativeStage.ASSIMILATION -> StatusLanguage(
        "PARASITE STATUS", "Asimilación", "Los parásitos ya se reconocen como parte del recipiente.",
        "AUTOPSIA DE ATENCIÓN", "Cada colonia conserva la ruta con la que se alimentó",
        "PARÁSITOS IDENTIFICADOS", "No eran aplicaciones felices. Aprendieron a alimentarse"
    )
}

internal fun statusEvidenceTitle(evidence: NarrativeEvidence, stage: NarrativeStage): String {
    if (stage == NarrativeStage.ASSIMILATION) return evidence.title
    return when (evidence.kind) {
        "attention" -> "Interrupciones observadas"
        "presence" -> "Tiempo en el perímetro"
        "rhythm" -> "Actividad fuera de ritmo"
        "will" -> "Respuesta ante la compuerta"
        "recovery" -> "Memoria de recuperación"
        else -> evidence.title
    }
}

internal fun statusCondition(integrity: Int, truthRevealed: Boolean): String {
    val value = integrity.coerceIn(0, 100)
    if (truthRevealed) return when (value) {
        in 86..100 -> "intacto"
        in 71..85 -> "observado"
        in 54..70 -> "adherido"
        in 36..53 -> "colonizado"
        in 18..35 -> "intervenido"
        else -> "ocupado"
    }
    return when (value) {
        in 86..100 -> "nominal"
        in 71..85 -> "compensado"
        in 54..70 -> "variable"
        in 36..53 -> "intermitente"
        in 18..35 -> "sincronía baja"
        else -> "respuesta mínima"
    }
}

internal fun statusInterpretation(kind: String, totalMinutes: Int, truthRevealed: Boolean): String {
    if (truthRevealed) return when (kind) {
        "attention" -> "La repetición alimentó organismos pequeños y numerosos. Cada apertura innecesaria les enseñó una ruta nueva."
        "will" -> "La compuerta conservó cada presión. Los parásitos aprendieron qué cerraduras terminabas retirando."
        "rhythm" -> "La actividad nocturna les entregó periodos largos sin resistencia. El horario es una convención narrativa, no un diagnóstico del sueño."
        "recovery" -> "Las colonias contenidas dejaron cicatrices. Recuperarse no borra el tejido: lo obliga a recordar cómo cerró la herida."
        else -> "Estos $totalMinutes minutos fueron alimento observado dentro del perímetro. No describen lo que debiste hacer; muestran qué aprendió a consumirlos."
    }
    return when (kind) {
        "attention" -> "Las aperturas frecuentes fragmentan la continuidad. Reducir cambios innecesarios permite que la señal vuelva a sostenerse."
        "will" -> "La compuerta registra presión, passes y defensas retiradas sin juzgarte. Respetar un límite fortalece la respuesta futura."
        "rhythm" -> "FocusGate considera nocturno el uso entre las 22:00 y las 06:00. Es una convención narrativa configurable, no una evaluación médica."
        "recovery" -> "Una etapa intensa contenida deja memoria visual. La recuperación es gradual y también forma parte del estado."
        else -> "Estos $totalMinutes minutos fueron observados dentro del perímetro. La lectura representa continuidad de intención, no una valoración moral."
    }
}
