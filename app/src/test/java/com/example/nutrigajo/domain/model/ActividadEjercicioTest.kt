package com.example.nutrigajo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActividadEjercicioTest {
    private val nada = ActividadEjercicio()

    @Test
    fun `la clave distingue el banco del catalogo aunque la id se parezca`() {
        assertEquals("c_1234", Ejercicio(id = "1234", fuente = FuenteEjercicio.CATALOGO).claveActividad())
        assertEquals("b_1234", Ejercicio(id = "1234", fuente = FuenteEjercicio.BANCO).claveActividad())
        assertEquals("1234", idDeCatalogo("c_1234"))
        assertNull(idDeCatalogo("b_1234"))
        assertNull(idDeCatalogo("c_"))
    }

    @Test
    fun `la primera vista suma una y una segunda no suma`() {
        assertEquals(EstadisticasEjercicio(vistas = 1), cambioEstadisticas(nada, nada.copy(vista = true)))
        assertEquals(EstadisticasEjercicio(), cambioEstadisticas(nada.copy(vista = true), nada.copy(vista = true)))
    }

    @Test
    fun `guardar suma un corazon y quitarlo lo resta`() {
        val guardado = nada.copy(vista = true, guardado = true)
        assertEquals(EstadisticasEjercicio(guardados = 1), cambioEstadisticas(nada.copy(vista = true), guardado))
        assertEquals(EstadisticasEjercicio(guardados = -1), cambioEstadisticas(guardado, nada.copy(vista = true)))
    }

    @Test
    fun `calificar por primera vez suma la nota y una calificacion`() {
        assertEquals(EstadisticasEjercicio(calificacionSuma = 4, calificaciones = 1), cambioEstadisticas(nada, nada.copy(calificacion = 4)))
    }

    @Test
    fun `cambiar la calificacion solo mueve la suma`() {
        assertEquals(EstadisticasEjercicio(calificacionSuma = 1), cambioEstadisticas(nada.copy(calificacion = 4), nada.copy(calificacion = 5)))
        assertEquals(EstadisticasEjercicio(calificacionSuma = -3), cambioEstadisticas(nada.copy(calificacion = 4), nada.copy(calificacion = 1)))
    }

    @Test
    fun `aplicar el cambio a los contadores da lo mismo que contar de cero`() {
        val antes = ActividadEjercicio(vista = true, guardado = true, calificacion = 2)
        val despues = ActividadEjercicio(vista = true, guardado = false, calificacion = 5)
        val contadores = EstadisticasEjercicio(vistas = 10, guardados = 4, calificacionSuma = 17, calificaciones = 5)
        assertEquals(EstadisticasEjercicio(vistas = 10, guardados = 3, calificacionSuma = 20, calificaciones = 5), contadores + cambioEstadisticas(antes, despues))
    }

    @Test
    fun `el promedio sale de la suma y se muestra con un decimal`() {
        assertNull(EstadisticasEjercicio().promedio)
        assertEquals("–", EstadisticasEjercicio().promedioTexto())
        assertEquals("4.1", EstadisticasEjercicio(calificacionSuma = 41, calificaciones = 10).promedioTexto())
        assertEquals("5.0", EstadisticasEjercicio(calificacionSuma = 10, calificaciones = 2).promedioTexto())
    }

    @Test
    fun `los numeros se acortan como en el diseno`() {
        assertEquals("0", 0.compacto())
        assertEquals("999", 999.compacto())
        assertEquals("1K", 1_000.compacto())
        assertEquals("1.2K", 1_234.compacto())
        assertEquals("9.9K", 9_999.compacto())
        assertEquals("10K", 10_000.compacto())
        assertEquals("12K", 12_345.compacto())
        assertEquals("121K", 121_000.compacto())
        assertEquals("999K", 999_999.compacto())
        assertEquals("1M", 1_000_000.compacto())
        assertEquals("1.5M", 1_500_000.compacto())
    }

    private fun entrada(id: String) = EntradaCatalogo(id, "Ejercicio $id", ZonaCuerpo.PECHO, TipoEjercicio.FUERZA, EquipoEjercicio.SIN_EQUIPO)

    @Test
    fun `el inicio pone primero a los entrenadores y completa con los mas guardados y luego con los primeros`() {
        val indice = listOf("1001", "1002", "1003", "1004", "1005").map(::entrada)
        val entrenador = Ejercicio(id = "abc", titulo = "De un entrenador")
        // sin entrenadores: los más guardados primero (1004, 1002) y el resto con los primeros del catálogo sin repetir
        assertEquals(listOf("1004", "1002", "1001"), filasDeInicio(emptyList(), indice, listOf("1004", "1002"), 3).map { it.id })
        // con uno de entrenador, ese va antes y quedan dos del catálogo
        assertEquals(listOf("abc", "1004", "1002"), filasDeInicio(listOf(entrenador), indice, listOf("1004", "1002"), 3).map { it.id })
        // sin datos de guardados: los primeros del catálogo
        assertEquals(listOf("1001", "1002", "1003"), filasDeInicio(emptyList(), indice, emptyList(), 3).map { it.id })
        // una id guardada que ya no está en el índice se salta
        assertEquals(listOf("1002", "1001", "1003"), filasDeInicio(emptyList(), indice, listOf("9999", "1002"), 3).map { it.id })
        // con tres entrenadores ya no cabe nada del catálogo
        val tres = listOf("a", "b", "c").map { Ejercicio(id = it) }
        assertEquals(listOf("a", "b", "c"), filasDeInicio(tres, indice, listOf("1004"), 3).map { it.id })
    }

    @Test
    fun `las filas del catalogo del inicio son del catalogo`() {
        val filas = filasDeInicio(emptyList(), listOf(entrada("1001")), emptyList(), 3)
        assertEquals(FuenteEjercicio.CATALOGO, filas.single().fuente)
    }
}
