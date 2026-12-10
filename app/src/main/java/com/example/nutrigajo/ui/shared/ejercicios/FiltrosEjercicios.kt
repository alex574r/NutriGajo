package com.example.nutrigajo.ui.shared.ejercicios

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nutrigajo.R
import com.example.nutrigajo.domain.model.Ejercicio
import com.example.nutrigajo.domain.model.EquipoEjercicio
import com.example.nutrigajo.domain.model.FiltrosEjercicio
import com.example.nutrigajo.domain.model.NivelEjercicio
import com.example.nutrigajo.domain.model.OrdenEjercicio
import com.example.nutrigajo.domain.model.TipoEjercicio
import com.example.nutrigajo.domain.model.ZonaCuerpo
import com.example.nutrigajo.domain.model.conteos
import com.example.nutrigajo.ui.components.BotonPrimario
import com.example.nutrigajo.ui.nutriologo.plan.OpcionChip

// La clasificación de ejercicios de Explorar: un botón «Filtros» junto al buscador (con el número de filtros activos) que abre una hoja con
// cada categoría titulada y cuántos ejercicios deja cada opción; los filtros activos quedan a la vista como chips que se quitan con su ✕.

// Para que los filtros sobrevivan a girar la pantalla (rememberSaveable).
val FiltrosEjercicioSaver = listSaver<FiltrosEjercicio, String>(
    save = { listOf(it.zona?.name.orEmpty(), it.tipo?.name.orEmpty(), it.equipo?.name.orEmpty(), it.nivel?.name.orEmpty()) },
    restore = { v ->
        FiltrosEjercicio(
            zona = ZonaCuerpo.entries.firstOrNull { it.name == v[0] },
            tipo = TipoEjercicio.entries.firstOrNull { it.name == v[1] },
            equipo = EquipoEjercicio.entries.firstOrNull { it.name == v[2] },
            nivel = NivelEjercicio.entries.firstOrNull { it.name == v[3] },
        )
    },
)

@StringRes
fun OrdenEjercicio.titulo(): Int = when (this) {
    OrdenEjercicio.RECIENTES -> R.string.explorar_orden
    OrdenEjercicio.NOMBRE -> R.string.explorar_orden_nombre
}

// Del alto del campo de búsqueda (56 dp) para ir a su lado. Con filtros activos se pinta de naranja suave y lleva el número.
@Composable
fun BotonFiltros(activos: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    val descripcion = if (activos > 0) pluralStringResource(R.plurals.filtros_boton_activos, activos, activos) else stringResource(R.string.filtros_boton)
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (activos > 0) colores.primaryContainer else colores.surfaceVariant)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_ajustes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = if (activos > 0) colores.primary else colores.onBackground,
        )
        if (activos > 0) {
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp).background(colores.primary, CircleShape), contentAlignment = Alignment.Center) {
                Text(activos.toString(), style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = colores.onPrimary)
            }
        }
    }
}

// El corazón junto al botón de filtros: deja solo lo que la persona guardó. Del mismo tamaño y con el mismo naranja suave cuando está puesto.
@Composable
fun BotonGuardados(activo: Boolean, onCambio: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    val descripcion = stringResource(R.string.explorar_boton_guardados)
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (activo) colores.primaryContainer else colores.surfaceVariant)
            .toggleable(value = activo, role = Role.Switch, onValueChange = onCambio)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (activo) R.drawable.ic_corazon_solido else R.drawable.ic_corazon),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (activo) colores.primary else colores.onBackground,
        )
    }
}

// Los filtros puestos, uno por chip con su ✕, y «Limpiar todo» cuando son varios. Sin filtros no ocupa lugar (ni el espacio de arriba).
@Composable
fun FiltrosActivos(filtros: FiltrosEjercicio, onCambio: (FiltrosEjercicio) -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = filtros.activos > 0, modifier = modifier) {
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            filtros.zona?.let { ChipActivo(stringResource(it.titulo())) { onCambio(filtros.copy(zona = null)) } }
            filtros.equipo?.let { ChipActivo(stringResource(it.titulo())) { onCambio(filtros.copy(equipo = null)) } }
            filtros.tipo?.let { ChipActivo(stringResource(it.titulo())) { onCambio(filtros.copy(tipo = null)) } }
            filtros.nivel?.let { ChipActivo(stringResource(it.titulo())) { onCambio(filtros.copy(nivel = null)) } }
            if (filtros.activos > 1) {
                Text(
                    text = stringResource(R.string.filtros_limpiar_todo),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { onCambio(FiltrosEjercicio()) }.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChipActivo(texto: String, onQuitar: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colores.primaryContainer)
            .clickable(onClickLabel = stringResource(R.string.filtros_quitar, texto), role = Role.Button, onClick = onQuitar)
            .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texto, style = MaterialTheme.typography.labelLarge, color = colores.primary)
        Icon(painterResource(R.drawable.ic_cerrar), contentDescription = null, modifier = Modifier.size(14.dp), tint = colores.primary)
    }
}

// El orden de la lista como menú: «Más recientes» (lo último de los entrenadores, luego el catálogo) o de la A a la Z.
@Composable
fun MenuOrden(orden: OrdenEjercicio, onElegir: (OrdenEjercicio) -> Unit, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClickLabel = stringResource(R.string.explorar_orden_cambiar), role = Role.Button) { abierto = true }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(orden.titulo()), style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
            Icon(painterResource(R.drawable.ic_arrow_forward), contentDescription = null, modifier = Modifier.size(14.dp).rotate(90f), tint = colores.onSurfaceVariant)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            OrdenEjercicio.entries.forEach { opcion ->
                DropdownMenuItem(text = { Text(stringResource(opcion.titulo())) }, onClick = { abierto = false; onElegir(opcion) })
            }
        }
    }
}

// La hoja de filtros: zona, equipo y tipo (y nivel solo si hay ejercicios de varios) con título, y en cada opción cuántos ejercicios deja con
// lo demás ya elegido; la que dejaría cero se ve apagada. Los cambios se aplican al tocar; el botón de abajo solo la cierra y dice cuántos quedan.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HojaFiltros(
    todos: List<Ejercicio>,
    busqueda: String,
    filtros: FiltrosEjercicio,
    mostrarNivel: Boolean,
    resultados: Int,
    onCambio: (FiltrosEjercicio) -> Unit,
    onCerrar: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    val conteos = remember(todos, busqueda, filtros) { todos.conteos(busqueda, filtros) }
    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colores.background) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.filtros_boton), style = MaterialTheme.typography.titleLarge, color = colores.onBackground)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { onCambio(FiltrosEjercicio()) }, enabled = filtros.activos > 0) { Text(stringResource(R.string.filtros_limpiar)) }
            }
            SeccionFiltro(R.string.filtros_zona, ZonaCuerpo.entries, filtros.zona, conteos.zona, ZonaCuerpo::titulo) { onCambio(filtros.copy(zona = it)) }
            SeccionFiltro(R.string.filtros_equipo, EquipoEjercicio.entries, filtros.equipo, conteos.equipo, EquipoEjercicio::titulo) { onCambio(filtros.copy(equipo = it)) }
            SeccionFiltro(R.string.filtros_tipo, TipoEjercicio.entries, filtros.tipo, conteos.tipo, TipoEjercicio::titulo) { onCambio(filtros.copy(tipo = it)) }
            if (mostrarNivel) {
                SeccionFiltro(R.string.filtros_nivel, NivelEjercicio.entries, filtros.nivel, conteos.nivel, NivelEjercicio::titulo) { onCambio(filtros.copy(nivel = it)) }
            }
            BotonPrimario(
                texto = if (resultados > 0) pluralStringResource(R.plurals.filtros_ver, resultados, resultados) else stringResource(R.string.filtros_ver_ninguno),
                onClick = onCerrar,
                modifier = Modifier.fillMaxWidth(),
                enabled = resultados > 0,
            )
        }
    }
}

// Una categoría con su título y sus opciones en varias líneas; tocar la elegida la quita.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <E : Enum<E>> SeccionFiltro(
    @StringRes titulo: Int,
    opciones: List<E>,
    elegida: E?,
    conteos: Map<E, Int>,
    nombre: (E) -> Int,
    onElegir: (E?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(titulo), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { opcion ->
                val n = conteos[opcion] ?: 0
                OpcionChip(
                    texto = stringResource(nombre(opcion)),
                    elegida = elegida == opcion,
                    onClick = { onElegir(if (elegida == opcion) null else opcion) },
                    conteo = n,
                    // la elegida siempre se puede quitar, aunque su conteo sea cero
                    habilitada = n > 0 || elegida == opcion,
                )
            }
        }
    }
}
