package com.example.nutrigajo.data.repository

import com.example.nutrigajo.data.remote.firebase.firestore.FirestorePaths
import com.example.nutrigajo.domain.model.ActividadEjercicio
import com.example.nutrigajo.domain.model.EstadisticasEjercicio
import com.example.nutrigajo.domain.model.MAX_ESTRELLAS
import com.example.nutrigajo.domain.model.cambioEstadisticas
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

// La actividad de la persona con los ejercicios (el corazón, si ya los vio y su calificación) y los contadores públicos de cada uno. Lo de la
// persona está en usuarios/{uid}/ejercicioActividad/{clave} y los contadores en ejercicioStats/{clave}; las reglas de Firestore piden que cada
// cambio de actividad se escriba junto con lo que mueve en los contadores (un lote), y rechazan cualquier otra cifra.
class ActividadEjerciciosRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val uid: String get() = auth.currentUser?.uid ?: error("Sin sesión")

    private fun actividades() = db.collection(FirestorePaths.USUARIOS).document(uid).collection(FirestorePaths.EJERCICIO_ACTIVIDAD)

    private fun contadores() = db.collection(FirestorePaths.EJERCICIO_STATS)

    // Todo lo que esta persona ha hecho, por clave. Son pocos documentos: uno por ejercicio que tocó.
    suspend fun actividad(): Map<String, ActividadEjercicio> =
        actividades().get().await().documents.associate { it.id to actividadDeMapa(it.data) }

    // Los contadores de esas claves; el que nadie ha tocado no existe y no aparece. Firestore acepta hasta 30 ids por consulta.
    suspend fun estadisticas(claves: Collection<String>): Map<String, EstadisticasEjercicio> =
        claves.distinct().chunked(30).flatMap { grupo ->
            contadores().whereIn(FieldPath.documentId(), grupo).get().await().documents.map { it.id to estadisticasDeMapa(it.data) }
        }.toMap()

    // Los más guardados, de más a menos, con sus contadores; los que nadie guardó no cuentan.
    suspend fun masGuardados(limite: Int): List<Pair<String, EstadisticasEjercicio>> =
        contadores().orderBy("guardados", Query.Direction.DESCENDING).limit(limite.toLong()).get().await().documents
            .map { it.id to estadisticasDeMapa(it.data) }
            .filter { it.second.guardados > 0 }

    // Guarda la actividad nueva y mueve los contadores justo lo que cambió respecto a `antes`, todo en un lote.
    suspend fun guardar(clave: String, antes: ActividadEjercicio, despues: ActividadEjercicio) {
        val cambio = cambioEstadisticas(antes, despues)
        val lote = db.batch()
        lote.set(
            actividades().document(clave),
            mapOf("vista" to despues.vista, "guardado" to despues.guardado, "calificacion" to despues.calificacion),
        )
        lote.set(
            contadores().document(clave),
            mapOf(
                "vistas" to FieldValue.increment(cambio.vistas.toLong()),
                "guardados" to FieldValue.increment(cambio.guardados.toLong()),
                "calificacionSuma" to FieldValue.increment(cambio.calificacionSuma.toLong()),
                "calificaciones" to FieldValue.increment(cambio.calificaciones.toLong()),
            ),
            SetOptions.merge(),
        )
        lote.commit().await()
    }
}

// Un documento sin los campos (o con algo raro) vale «sin actividad»; la calificación se queda entre 0 y 5.
internal fun actividadDeMapa(d: Map<String, Any?>?) = ActividadEjercicio(
    vista = d?.get("vista") as? Boolean ?: false,
    guardado = d?.get("guardado") as? Boolean ?: false,
    calificacion = ((d?.get("calificacion") as? Number)?.toInt() ?: 0).coerceIn(0, MAX_ESTRELLAS),
)

internal fun estadisticasDeMapa(d: Map<String, Any?>?) = EstadisticasEjercicio(
    vistas = ((d?.get("vistas") as? Number)?.toInt() ?: 0).coerceAtLeast(0),
    guardados = ((d?.get("guardados") as? Number)?.toInt() ?: 0).coerceAtLeast(0),
    calificacionSuma = ((d?.get("calificacionSuma") as? Number)?.toInt() ?: 0).coerceAtLeast(0),
    calificaciones = ((d?.get("calificaciones") as? Number)?.toInt() ?: 0).coerceAtLeast(0),
)
