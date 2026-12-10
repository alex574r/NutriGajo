package com.example.nutrigajo.domain.model

import java.util.Locale

// Lo que una persona hace con un ejercicio del banco o del catálogo: si ya lo vio, si lo guardó (el corazón) y cuánto lo calificó. Vive en
// usuarios/{uid}/ejercicioActividad/{clave}; los contadores públicos de cada ejercicio, en ejercicioStats/{clave} (firebase/firestore.rules).
data class ActividadEjercicio(
    val vista: Boolean = false,
    val guardado: Boolean = false,
    // de 1 a 5 estrellas; 0 es sin calificar
    val calificacion: Int = 0,
)

// Los contadores públicos de un ejercicio: cuántas personas lo vieron y lo guardaron, y la suma y el número de calificaciones (el promedio sale
// de ahí). También sirve como «cuánto cambian» en `cambioEstadisticas`.
data class EstadisticasEjercicio(
    val vistas: Int = 0,
    val guardados: Int = 0,
    val calificacionSuma: Int = 0,
    val calificaciones: Int = 0,
) {
    // el promedio de estrellas; null mientras nadie lo califica
    val promedio: Double? get() = if (calificaciones > 0) calificacionSuma.toDouble() / calificaciones else null

    operator fun plus(otra: EstadisticasEjercicio) = EstadisticasEjercicio(
        vistas = vistas + otra.vistas,
        guardados = guardados + otra.guardados,
        calificacionSuma = calificacionSuma + otra.calificacionSuma,
        calificaciones = calificaciones + otra.calificaciones,
    )
}

const val MAX_ESTRELLAS = 5

// La clave de un ejercicio en las dos colecciones: «b_» para uno del banco de los entrenadores, «c_» para uno del catálogo (sus ids no se mezclan).
fun Ejercicio.claveActividad(): String = (if (fuente == FuenteEjercicio.CATALOGO) "c_" else "b_") + id

// La id de un ejercicio del catálogo según su clave; null si la clave es de otro origen.
fun idDeCatalogo(clave: String): String? = clave.removePrefix("c_").takeIf { clave.startsWith("c_") && it.isNotEmpty() }

// Cuánto cambian los contadores cuando la actividad pasa de `antes` a `despues`. Las reglas de Firestore piden exactamente estas cifras: una
// vista por persona, un corazón por persona y una calificación por persona (cambiarla solo mueve la suma).
fun cambioEstadisticas(antes: ActividadEjercicio, despues: ActividadEjercicio) = EstadisticasEjercicio(
    vistas = despues.vista.aEntero() - antes.vista.aEntero(),
    guardados = despues.guardado.aEntero() - antes.guardado.aEntero(),
    calificacionSuma = despues.calificacion - antes.calificacion,
    calificaciones = (despues.calificacion > 0).aEntero() - (antes.calificacion > 0).aEntero(),
)

private fun Boolean.aEntero() = if (this) 1 else 0

// El número como lo muestra el diseño: 999, 1.2K, 12K, 121K, 1.5M (se trunca, no se redondea, para no inflar la cifra).
fun Int.compacto(): String = when {
    this < 1_000 -> toString()
    this < 1_000_000 -> {
        val decimas = this / 100
        val miles = if (this < 10_000 && decimas % 10 != 0) "${decimas / 10}.${decimas % 10}" else "${this / 1_000}"
        miles + "K"
    }
    else -> {
        val decimas = this / 100_000
        (if (decimas % 10 != 0) "${decimas / 10}.${decimas % 10}" else "${this / 1_000_000}") + "M"
    }
}

// El promedio con un decimal («4.1»); «–» mientras no hay calificaciones.
fun EstadisticasEjercicio.promedioTexto(): String = promedio?.let { String.format(Locale.US, "%.1f", it) } ?: "–"

// Las filas de «Más ejercicios extra» del inicio: primero los de los entrenadores; después los más guardados del catálogo (`masGuardados`, sus
// ids de más a menos) y, para completar, los primeros del catálogo. Sin repetir y hasta `limite`.
fun filasDeInicio(entrenadores: List<Ejercicio>, indice: List<EntradaCatalogo>, masGuardados: List<String>, limite: Int): List<Ejercicio> {
    val faltan = limite - entrenadores.size.coerceAtMost(limite)
    if (faltan == 0) return entrenadores.take(limite)
    val porId = indice.associateBy { it.id }
    val destacados = masGuardados.asSequence().mapNotNull { porId[it] }
    val delCatalogo = (destacados + indice.asSequence()).distinctBy { it.id }.take(faltan).map { it.aEjercicio() }.toList()
    return entrenadores + delCatalogo
}
