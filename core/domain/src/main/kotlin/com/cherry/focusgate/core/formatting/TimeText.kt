package com.cherry.focusgate.core.formatting

fun humanRemaining(seconds: Int): String {
    return when {
        seconds <= 0 -> "Cerrando compuerta… recuperando el candado."
        seconds < 60 -> "Queda menos de un minuto."
        else -> {
            val minutes = seconds / 60
            if (minutes == 1) "Queda 1 minuto." else "Quedan $minutes minutos."
        }
    }
}

fun humanOpening(seconds: Int): String {
    return when {
        seconds <= 0 -> "Abriendo compuerta… ajustando las cerraduras."
        seconds < 60 -> "Se abrirá en menos de un minuto."
        else -> {
            val minutes = seconds / 60
            if (minutes == 1) "Se abrirá en 1 minuto." else "Se abrirá en $minutes minutos."
        }
    }
}
