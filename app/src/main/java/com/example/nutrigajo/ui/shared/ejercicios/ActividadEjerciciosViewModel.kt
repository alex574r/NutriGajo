package com.example.nutrigajo.ui.shared.ejercicios

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutrigajo.data.repository.ActividadEjerciciosRepository
import com.example.nutrigajo.domain.model.ActividadEjercicio
import com.example.nutrigajo.domain.model.Ejercicio
import com.example.nutrigajo.domain.model.EstadisticasEjercicio
import com.example.nutrigajo.domain.model.MAX_ESTRELLAS
import com.example.nutrigajo.domain.model.cambioEstadisticas
import com.example.nutrigajo.domain.model.claveActividad
import com.example.nutrigajo.domain.model.idDeCatalogo
import com.example.nutrigajo.ui.shared.mensajeDeFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// `actividad` y `estadisticas` van por clave (`Ejercicio.claveActividad()`); un ejercicio sin contadores (nadie lo ha tocado) no aparece en
// `estadisticas` y se muestra en ceros. `masGuardados` son las ids del catálogo con más corazones, de más a menos.
data class ActividadEstado(
    // ya se leyó lo que la persona hizo; antes no se escribe nada (se calcularía mal lo que cambia en los contadores)
    val cargada: Boolean = false,
    val actividad: Map<String, ActividadEjercicio> = emptyMap(),
    val estadisticas: Map<String, EstadisticasEjercicio> = emptyMap(),
    val masGuardados: List<String> = emptyList(),
    @param:StringRes val error: Int? = null,
) {
    fun de(ejercicio: Ejercicio) = actividad[ejercicio.claveActividad()] ?: ActividadEjercicio()

    fun contadoresDe(ejercicio: Ejercicio) = estadisticas[ejercicio.claveActividad()] ?: EstadisticasEjercicio()

    // las claves de lo que se guardó con el corazón
    val guardados: Set<String> get() = actividad.filterValues { it.guardado }.keys
}

// El corazón, las vistas y las calificaciones de los ejercicios para las pantallas del paciente (el inicio y Explorar comparten una instancia).
// Lo que la persona hace se ve al instante y se escribe después; si Firestore lo rechaza se deshace. Tras cada escritura se lee el contador de
// ese ejercicio otra vez, que es el que manda.
// ponytail: un solo cambio por ejercicio a la vez (un segundo toque mientras se escribe se ignora); una cola si hiciera falta.
class ActividadEjerciciosViewModel(
    private val repo: ActividadEjerciciosRepository = ActividadEjerciciosRepository(),
) : ViewModel() {
    private val _estado = MutableStateFlow(ActividadEstado())
    val estado: StateFlow<ActividadEstado> = _estado.asStateFlow()

    private var actividadPedida = false
    private var destacadosPedidos = false

    // las claves cuyos contadores ya se pidieron, las que esperan en el siguiente grupo y las que se están escribiendo
    private val pedidas = mutableSetOf<String>()
    private val pendientes = mutableSetOf<String>()
    private val escribiendo = mutableSetOf<String>()
    private var grupo: Job? = null

    // Lo que la persona ya hizo (para pintar los corazones y las estrellas). Una sola vez por instancia.
    fun cargarActividad() {
        if (actividadPedida) return
        actividadPedida = true
        viewModelScope.launch {
            try {
                val leida = repo.actividad()
                _estado.update { it.copy(cargada = true, actividad = leida + it.actividad) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actividadPedida = false
            }
        }
    }

    // Los más guardados del catálogo, para el inicio; sus contadores llegan con ellos.
    fun cargarDestacados() {
        if (destacadosPedidos) return
        destacadosPedidos = true
        viewModelScope.launch {
            try {
                val top = repo.masGuardados(DESTACADOS)
                _estado.update { estado ->
                    estado.copy(
                        masGuardados = top.mapNotNull { idDeCatalogo(it.first) },
                        estadisticas = estado.estadisticas + top.toMap().filterKeys { it !in escribiendo },
                    )
                }
                pedidas += top.map { it.first }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                destacadosPedidos = false
            }
        }
    }

    // Pide los contadores de las filas que se ven. Las peticiones de un instante se juntan en una (por el desplazamiento de la lista) y una
    // clave ya pedida no se vuelve a pedir.
    fun pedirContadores(claves: Collection<String>) {
        val nuevas = claves.filter { it !in pedidas }
        if (nuevas.isEmpty()) return
        pedidas += nuevas
        pendientes += nuevas
        if (grupo?.isActive == true) return
        grupo = viewModelScope.launch {
            delay(JUNTAR_MS)
            val ahora = pendientes.toList()
            pendientes.clear()
            try {
                val leidos = repo.estadisticas(ahora)
                // lo que no existe son contadores en cero; lo que se está escribiendo se lee de nuevo al terminar
                _estado.update { estado ->
                    estado.copy(estadisticas = estado.estadisticas + ahora.filter { it !in escribiendo }.associateWith { leidos[it] ?: EstadisticasEjercicio() })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // las filas se quedan en ceros; no se insiste en cada desplazamiento
            }
        }
    }

    // El corazón: lo pone o lo quita.
    fun alternarGuardado(ejercicio: Ejercicio) {
        val antes = _estado.value.de(ejercicio)
        aplicar(ejercicio, antes.copy(guardado = !antes.guardado))
    }

    // Su calificación de 1 a 5 estrellas (se puede cambiar, no quitar).
    fun calificar(ejercicio: Ejercicio, estrellas: Int) {
        aplicar(ejercicio, _estado.value.de(ejercicio).copy(calificacion = estrellas.coerceIn(1, MAX_ESTRELLAS)))
    }

    // La primera vez que abre un ejercicio cuenta como una vista; las demás no.
    fun marcarVista(ejercicio: Ejercicio) {
        val antes = _estado.value.de(ejercicio)
        if (!antes.vista) aplicar(ejercicio, antes.copy(vista = true))
    }

    fun limpiarError() = _estado.update { if (it.error == null) it else it.copy(error = null) }

    private fun aplicar(ejercicio: Ejercicio, despues: ActividadEjercicio) {
        if (!_estado.value.cargada) {
            // lo leído aún no llegó (o falló): se vuelve a pedir y este toque no hace nada
            cargarActividad()
            return
        }
        val clave = ejercicio.claveActividad()
        val antes = _estado.value.de(ejercicio)
        if (antes == despues || clave in escribiendo) return
        escribiendo += clave
        val cambio = cambioEstadisticas(antes, despues)
        _estado.update {
            it.copy(
                actividad = it.actividad + (clave to despues),
                estadisticas = it.estadisticas + (clave to ((it.estadisticas[clave] ?: EstadisticasEjercicio()) + cambio)),
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                repo.guardar(clave, antes, despues)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // se deshace lo que se había mostrado
                _estado.update {
                    it.copy(
                        actividad = it.actividad + (clave to antes),
                        estadisticas = it.estadisticas + (clave to ((it.estadisticas[clave] ?: EstadisticasEjercicio()) + cambioEstadisticas(despues, antes))),
                        error = mensajeDeFirestore(e),
                    )
                }
            }
            // el contador de verdad (suma lo de otras personas y deshace lo que no se escribió)
            try {
                val leidos = repo.estadisticas(listOf(clave))
                _estado.update { it.copy(estadisticas = it.estadisticas + (clave to (leidos[clave] ?: EstadisticasEjercicio()))) }
                pedidas += clave
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // sin red se queda la cuenta de este teléfono hasta la próxima lectura
            }
            escribiendo -= clave
        }
    }

    private companion object {
        const val JUNTAR_MS = 150L
        const val DESTACADOS = 12
    }
}
