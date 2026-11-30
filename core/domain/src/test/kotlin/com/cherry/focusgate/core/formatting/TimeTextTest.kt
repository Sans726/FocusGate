package com.cherry.focusgate.core.formatting

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeTextTest {
    @Test
    fun `humanRemaining preserves legacy boundary messages`() {
        assertEquals(
            "Cerrando compuerta… recuperando el candado.",
            humanRemaining(0)
        )
        assertEquals("Queda menos de un minuto.", humanRemaining(59))
        assertEquals("Queda 1 minuto.", humanRemaining(60))
        assertEquals("Quedan 2 minutos.", humanRemaining(120))
    }

    @Test
    fun `humanOpening preserves legacy boundary messages`() {
        assertEquals(
            "Abriendo compuerta… ajustando las cerraduras.",
            humanOpening(0)
        )
        assertEquals("Se abrirá en menos de un minuto.", humanOpening(59))
        assertEquals("Se abrirá en 1 minuto.", humanOpening(60))
        assertEquals("Se abrirá en 2 minutos.", humanOpening(120))
    }

    @Test
    fun `negative values preserve the closed transition messages`() {
        assertEquals(
            "Cerrando compuerta… recuperando el candado.",
            humanRemaining(-1)
        )
        assertEquals(
            "Abriendo compuerta… ajustando las cerraduras.",
            humanOpening(-1)
        )
    }
}
