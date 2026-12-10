package com.example.nutrigajo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltrosEjercicioTest {
    private fun cat(id: String, titulo: String, zona: ZonaCuerpo, tipo: TipoEjercicio, equipo: EquipoEjercicio) =
        EntradaCatalogo(id, titulo, zona, tipo, equipo).aEjercicio()

    private val press = cat("0025", "Press de banca con barra", ZonaCuerpo.PECHO, TipoEjercicio.FUERZA, EquipoEjercicio.BARRA)
    private val bulgara = cat("0100", "Sentadilla búlgara", ZonaCuerpo.PIERNAS, TipoEjercicio.FUERZA, EquipoEjercicio.MANCUERNAS)
    private val estira = cat("0200", "Estiramiento de cuádriceps", ZonaCuerpo.PIERNAS, TipoEjercicio.FLEXIBILIDAD, EquipoEjercicio.SIN_EQUIPO)
    private val trote = cat("0300", "Trote suave", ZonaCuerpo.CUERPO_COMPLETO, TipoEjercicio.CARDIO, EquipoEjercicio.SIN_EQUIPO)
    private val catalogo = listOf(press, bulgara, estira, trote)

    // un ejercicio de entrenador: va por id de Firestore, con nivel y descripción propios
    private fun banco(id: String, titulo: String, publicadoEn: Long, nivel: NivelEjercicio = NivelEjercicio.PRINCIPIANTE) = Ejercicio(
        id = id,
        autorId = "t1",
        titulo = titulo,
        descripcion = "Trabaja glúteos y piernas.",
        zona = ZonaCuerpo.PIERNAS,
        tipo = TipoEjercicio.FUERZA,
        nivel = nivel,
        equipo = EquipoEjercicio.SIN_EQUIPO,
        estado = EstadoEjercicio.PUBLICADO,
        publicadoEn = publicadoEn,
    )

    @Test
    fun sin_busqueda_ni_filtros_salen_todos() {
        assertEquals(catalogo, catalogo.filtrar("", FiltrosEjercicio()))
    }

    @Test
    fun la_busqueda_ignora_acentos_mayusculas_y_orden_de_las_palabras() {
        assertEquals(listOf(bulgara), catalogo.filtrar("BULGARA", FiltrosEjercicio()))
        assertEquals(listOf(press), catalogo.filtrar("banca press", FiltrosEjercicio()))
        assertEquals(listOf(estira), catalogo.filtrar("cuadriceps", FiltrosEjercicio()))
        assertEquals(emptyList<Ejercicio>(), catalogo.filtrar("remo", FiltrosEjercicio()))
    }

    @Test
    fun la_busqueda_tambien_mira_la_descripcion_de_los_ejercicios_que_la_tienen() {
        val sentadilla = banco("b1", "Sentadilla libre", 10)
        assertEquals(listOf(sentadilla), (catalogo + sentadilla).filtrar("gluteos", FiltrosEjercicio()))
    }

    @Test
    fun los_filtros_se_suman_y_la_busqueda_va_junto_con_ellos() {
        assertEquals(listOf(bulgara, estira), catalogo.filtrar("", FiltrosEjercicio(zona = ZonaCuerpo.PIERNAS)))
        assertEquals(listOf(estira), catalogo.filtrar("", FiltrosEjercicio(zona = ZonaCuerpo.PIERNAS, equipo = EquipoEjercicio.SIN_EQUIPO)))
        assertEquals(listOf(trote, estira), listOf(trote, estira).filtrar("", FiltrosEjercicio(equipo = EquipoEjercicio.SIN_EQUIPO)))
        assertEquals(listOf(bulgara), catalogo.filtrar("sentadilla", FiltrosEjercicio(tipo = TipoEjercicio.FUERZA)))
        assertEquals(emptyList<Ejercicio>(), catalogo.filtrar("sentadilla", FiltrosEjercicio(tipo = TipoEjercicio.CARDIO)))
    }

    @Test
    fun el_nivel_filtra_y_el_catalogo_no_pasa_de_principiante() {
        val duro = banco("b2", "Sentadilla con salto", 20, NivelEjercicio.AVANZADO)
        val todos = catalogo + duro
        assertEquals(listOf(duro), todos.filtrar("", FiltrosEjercicio(nivel = NivelEjercicio.AVANZADO)))
        assertEquals(catalogo, todos.filtrar("", FiltrosEjercicio(nivel = NivelEjercicio.PRINCIPIANTE)))
    }

    @Test
    fun los_filtros_activos_se_cuentan() {
        assertEquals(0, FiltrosEjercicio().activos)
        assertEquals(2, FiltrosEjercicio(zona = ZonaCuerpo.PECHO, equipo = EquipoEjercicio.BARRA).activos)
        assertEquals(4, FiltrosEjercicio(ZonaCuerpo.PECHO, TipoEjercicio.FUERZA, EquipoEjercicio.BARRA, NivelEjercicio.AVANZADO).activos)
    }

    @Test
    fun el_nivel_solo_se_ofrece_cuando_hay_mas_de_uno() {
        assertFalse(catalogo.hayVariedadDeNivel())
        assertFalse(emptyList<Ejercicio>().hayVariedadDeNivel())
        assertTrue((catalogo + banco("b2", "Sentadilla con salto", 20, NivelEjercicio.AVANZADO)).hayVariedadDeNivel())
    }

    @Test
    fun cada_opcion_cuenta_lo_que_dejaria_con_la_busqueda_y_los_demas_filtros_pero_sin_el_suyo() {
        // con «piernas» elegido, la zona sigue contando todas las zonas (para poder cambiar de una a otra)...
        val c = catalogo.conteos("", FiltrosEjercicio(zona = ZonaCuerpo.PIERNAS))
        assertEquals(1, c.zona[ZonaCuerpo.PECHO])
        assertEquals(2, c.zona[ZonaCuerpo.PIERNAS])
        // ...y el equipo y el tipo cuentan solo dentro de las piernas
        assertEquals(1, c.equipo[EquipoEjercicio.MANCUERNAS])
        assertEquals(1, c.equipo[EquipoEjercicio.SIN_EQUIPO])
        assertEquals(null, c.equipo[EquipoEjercicio.BARRA])
        assertEquals(1, c.tipo[TipoEjercicio.FUERZA])
        assertEquals(1, c.tipo[TipoEjercicio.FLEXIBILIDAD])
        assertEquals(null, c.tipo[TipoEjercicio.CARDIO])
    }

    @Test
    fun los_conteos_respetan_la_busqueda() {
        val c = catalogo.conteos("sentadilla", FiltrosEjercicio())
        assertEquals(1, c.zona[ZonaCuerpo.PIERNAS])
        assertEquals(null, c.zona[ZonaCuerpo.PECHO])
        assertEquals(1, c.equipo[EquipoEjercicio.MANCUERNAS])
    }

    @Test
    fun la_suma_de_las_opciones_de_una_categoria_es_lo_que_deja_sin_su_filtro() {
        val f = FiltrosEjercicio(equipo = EquipoEjercicio.SIN_EQUIPO)
        val c = catalogo.conteos("", f)
        assertEquals(catalogo.size, c.equipo.values.sum())
        assertEquals(catalogo.filtrar("", f).size, c.zona.values.sum())
    }

    @Test
    fun recientes_pone_primero_lo_ultimo_que_publico_un_entrenador_y_deja_el_catalogo_como_viene() {
        val viejo = banco("b1", "Zancada lateral", 100)
        val nuevo = banco("b2", "Abductores en banda", 300)
        val ordenados = (catalogo + viejo + nuevo).ordenar(OrdenEjercicio.RECIENTES)
        assertEquals(listOf(nuevo, viejo) + catalogo, ordenados)
    }

    @Test
    fun por_nombre_mezcla_todo_sin_tener_en_cuenta_acentos_ni_mayusculas() {
        val a = banco("b1", "álamo", 1)
        val z = banco("b2", "Zancada lateral", 2)
        val ordenados = (catalogo + z + a).ordenar(OrdenEjercicio.NOMBRE)
        assertEquals(
            listOf("álamo", "Estiramiento de cuádriceps", "Press de banca con barra", "Sentadilla búlgara", "Trote suave", "Zancada lateral"),
            ordenados.map { it.titulo },
        )
    }
}
