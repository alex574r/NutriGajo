package com.example.nutrigajo.data.repository

import com.example.nutrigajo.domain.model.ActividadEjercicio
import com.example.nutrigajo.domain.model.EstadisticasEjercicio
import org.junit.Assert.assertEquals
import org.junit.Test

class ActividadEjerciciosMapaTest {
    @Test
    fun `un documento completo se lee tal cual`() {
        assertEquals(
            ActividadEjercicio(vista = true, guardado = true, calificacion = 4),
            actividadDeMapa(mapOf("vista" to true, "guardado" to true, "calificacion" to 4L)),
        )
        assertEquals(
            EstadisticasEjercicio(vistas = 121, guardados = 7, calificacionSuma = 30, calificaciones = 8),
            estadisticasDeMapa(mapOf("vistas" to 121L, "guardados" to 7L, "calificacionSuma" to 30L, "calificaciones" to 8L)),
        )
    }

    @Test
    fun `lo que falta o viene raro vale sin actividad`() {
        assertEquals(ActividadEjercicio(), actividadDeMapa(null))
        assertEquals(ActividadEjercicio(), actividadDeMapa(mapOf("vista" to "si", "calificacion" to "5")))
        assertEquals(EstadisticasEjercicio(), estadisticasDeMapa(null))
        assertEquals(EstadisticasEjercicio(vistas = 3), estadisticasDeMapa(mapOf("vistas" to 3, "guardados" to "x")))
    }

    @Test
    fun `la calificacion y los contadores se quedan en su rango`() {
        assertEquals(5, actividadDeMapa(mapOf("calificacion" to 9L)).calificacion)
        assertEquals(0, actividadDeMapa(mapOf("calificacion" to -2L)).calificacion)
        assertEquals(EstadisticasEjercicio(), estadisticasDeMapa(mapOf("vistas" to -5L, "guardados" to -1L)))
    }
}
