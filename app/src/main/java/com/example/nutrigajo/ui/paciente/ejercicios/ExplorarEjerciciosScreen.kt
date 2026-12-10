package com.example.nutrigajo.ui.paciente.ejercicios

import androidx.compose.ui.unit.em
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nutrigajo.R
import com.example.nutrigajo.domain.model.EstadisticasEjercicio
import com.example.nutrigajo.domain.model.FiltrosEjercicio
import com.example.nutrigajo.domain.model.FuenteEjercicio
import com.example.nutrigajo.domain.model.OrdenEjercicio
import com.example.nutrigajo.domain.model.aEjercicio
import com.example.nutrigajo.domain.model.claveActividad
import com.example.nutrigajo.domain.model.ejercicioAbierto
import com.example.nutrigajo.domain.model.filtrar
import com.example.nutrigajo.domain.model.hayVariedadDeNivel
import com.example.nutrigajo.domain.model.ordenar
import com.example.nutrigajo.ui.components.ANILLO_FOCO
import com.example.nutrigajo.ui.components.ActualizarAlDeslizar
import com.example.nutrigajo.ui.components.AlertaError
import com.example.nutrigajo.ui.components.BarraEstadoClara
import com.example.nutrigajo.ui.components.BotonPrimario
import com.example.nutrigajo.ui.components.CampoTexto
import com.example.nutrigajo.ui.components.Esqueleto
import com.example.nutrigajo.ui.components.Etiqueta
import com.example.nutrigajo.ui.shared.ejercicios.ActividadEjerciciosViewModel
import com.example.nutrigajo.ui.shared.ejercicios.BotonFiltros
import com.example.nutrigajo.ui.shared.ejercicios.BotonGuardados
import com.example.nutrigajo.ui.shared.ejercicios.BotonVolverCristal
import com.example.nutrigajo.ui.shared.ejercicios.CatalogoViewModel
import com.example.nutrigajo.ui.shared.ejercicios.CabeceraOscura
import com.example.nutrigajo.ui.shared.ejercicios.DetalleEjercicio
import com.example.nutrigajo.ui.shared.ejercicios.EjerciciosViewModel
import com.example.nutrigajo.ui.shared.ejercicios.FilaEjercicio
import com.example.nutrigajo.ui.shared.ejercicios.FiltrosActivos
import com.example.nutrigajo.ui.shared.ejercicios.FiltrosEjercicioSaver
import com.example.nutrigajo.ui.shared.ejercicios.GuiaEjercicioScreen
import com.example.nutrigajo.ui.shared.ejercicios.HojaFiltros
import com.example.nutrigajo.ui.shared.ejercicios.MenuOrden
import com.example.nutrigajo.ui.shared.ejercicios.SocialEjercicio
import com.example.nutrigajo.ui.shared.ejercicios.montadaSobreLaCabecera

private val MARGEN = 16.dp
private const val SEMANA_MS = 7L * 24 * 60 * 60 * 1000

// El banco global de ejercicios con el aspecto «Workout»: la cabecera oscura con el total, y debajo la hoja blanca con la búsqueda, los
// filtros por zona, tipo y nivel y la lista. Tocar uno abre su detalle (con las instrucciones paso a paso y «empezar ejercicio»), con el
// aviso de que no sustituye las indicaciones de su nutriólogo.
// ponytail: el filtrado es local sobre la lista completa; filtrar en la consulta cuando el banco pase de unos cientos.
@Composable
fun ExplorarEjerciciosScreen(
    onVolver: () -> Unit,
    // el ejercicio que se tocó en el inicio: se abre directo y atrás vuelve al inicio
    abrirId: String? = null,
    // clave propia: la lista de publicados es de cualquiera, no del usuario
    vm: EjerciciosViewModel = viewModel(key = "explorar-ejercicios"),
    // el catálogo en la nube: los miles de ejercicios que el nutriólogo ve en «Globales» y que no son de ningún entrenador
    catalogoVm: CatalogoViewModel = viewModel(key = "explorar-catalogo"),
    // el corazón, las vistas y las calificaciones; el inicio comparte la instancia
    actividadVm: ActividadEjerciciosViewModel = viewModel(key = "actividad-ejercicios"),
) {
    val colores = MaterialTheme.colorScheme
    val estado by vm.estado.collectAsState()
    val catalogo by catalogoVm.estado.collectAsState()
    val actividad by actividadVm.estado.collectAsState()
    LaunchedEffect(Unit) {
        vm.cargarPublicados()
        catalogoVm.cargarIndice()
        actividadVm.cargarActividad()
    }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtros by rememberSaveable(stateSaver = FiltrosEjercicioSaver) { mutableStateOf(FiltrosEjercicio()) }
    var orden by rememberSaveable { mutableStateOf(OrdenEjercicio.RECIENTES) }
    var hojaAbierta by rememberSaveable { mutableStateOf(false) }
    // solo lo que se guardó con el corazón
    var soloGuardados by rememberSaveable { mutableStateOf(false) }
    var abiertoId by rememberSaveable { mutableStateOf(abrirId) }
    // el paso en que se abrió la guía del ejercicio abierto; null es el detalle
    var guiaPaso by rememberSaveable { mutableStateOf<Int?>(null) }
    // dónde quedó la lista: se declara antes del `return` del detalle (que la saca de la composición) para que al volver siga en el último ejercicio visto
    val lista = rememberLazyListState()
    // los pasos de un ejercicio del catálogo vienen en su ficha, que se baja al abrirlo (una id de entrenador no es del catálogo y no hace nada)
    LaunchedEffect(abiertoId) { abiertoId?.let { catalogoVm.cargarFichas(listOf(it)) } }

    val abierto = ejercicioAbierto(abiertoId, estado.items, catalogo.fichas, catalogo.indice)
    if (abierto != null) {
        // abrirlo cuenta una vista (la primera vez de esta persona) y trae sus contadores
        val claveAbierta = abierto.claveActividad()
        LaunchedEffect(claveAbierta, actividad.cargada) {
            actividadVm.pedirContadores(listOf(claveAbierta))
            if (actividad.cargada) actividadVm.marcarVista(abierto)
        }
        val paso = guiaPaso
        if (paso != null) {
            GuiaEjercicioScreen(ejercicio = abierto, inicio = paso, onSalir = { guiaPaso = null })
        } else {
            DetalleEjercicio(
                ejercicio = abierto,
                onVolver = { if (abrirId != null) onVolver() else abiertoId = null },
                aviso = stringResource(R.string.explorar_aviso),
                // sin pasos (la ficha del catálogo aún baja) no hay guía que empezar
                onEmpezar = if (abierto.pasos.isNotEmpty()) ({ guiaPaso = it }) else null,
                social = SocialEjercicio(
                    estadisticas = actividad.contadoresDe(abierto),
                    actividad = actividad.de(abierto),
                    onGuardar = { actividadVm.alternarGuardado(abierto) },
                    onCalificar = { actividadVm.calificar(abierto, it) },
                    error = actividad.error,
                ),
            )
        }
        return
    }
    BackHandler(onBack = onVolver)
    BarraEstadoClara()

    // los de entrenadores y el catálogo en una sola lista (la lista es perezosa y solo baja la foto de las filas que se ven)
    val todos = remember(estado.items, catalogo.indice) { estado.items + catalogo.indice.map { it.aEjercicio() } }
    // con el corazón puesto, solo lo guardado; la búsqueda y los filtros trabajan sobre eso
    val guardados = actividad.guardados
    val base = remember(todos, soloGuardados, guardados) { if (soloGuardados) todos.filter { it.claveActividad() in guardados } else todos }
    val resultados = remember(base, busqueda, filtros, orden) { base.filtrar(busqueda, filtros).ordenar(orden) }
    // el catálogo no trae niveles: «Nivel» solo se ofrece cuando hay ejercicios de más de uno
    val hayNiveles = remember(base) { base.hayVariedadDeNivel() }
    val total = todos.size
    val ahora = remember { System.currentTimeMillis() }
    Box(Modifier.fillMaxSize().background(colores.background)) {
        ActualizarAlDeslizar(
            refrescando = estado.cargando,
            onActualizar = {
                vm.cargarPublicados()
                // si el índice no pudo bajar, jalar vuelve a intentarlo (con uno ya cargado no hace nada)
                catalogoVm.cargarIndice()
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = lista,
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    CabeceraOscura(
                        alto = 300.dp,
                        foto = {
                            Image(
                                painter = painterResource(R.drawable.ej_pesas),
                                contentDescription = null,
                                modifier = Modifier.matchParentSize(),
                                contentScale = ContentScale.Crop,
                                alignment = BiasAlignment(0f, -0.2f),
                            )
                        },
                    ) {
                        Etiqueta(pluralStringResource(R.plurals.explorar_en_total, total, total).uppercase())
                        Text(stringResource(R.string.explorar_titulo), style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Text(
                            text = stringResource(R.string.explorar_descripcion),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 1.3.em),
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                // la hoja blanca: se monta sobre la cabecera y lleva el título con el conteo, la búsqueda con el botón de filtros y los filtros puestos
                item {
                    Column(
                        modifier = Modifier
                            .montadaSobreLaCabecera()
                            .fillMaxWidth()
                            .background(colores.background, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                            .padding(start = MARGEN - ANILLO_FOCO, end = MARGEN - ANILLO_FOCO, top = 22.dp),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = ANILLO_FOCO), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        when {
                                            soloGuardados -> R.string.explorar_guardados
                                            busqueda.isBlank() && filtros.activos == 0 -> R.string.explorar_todos_ejercicios
                                            else -> R.string.explorar_resultados
                                        },
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colores.onBackground,
                                )
                                Text(
                                    text = pluralStringResource(R.plurals.explorar_n_ejercicios, resultados.size, resultados.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colores.onSurfaceVariant,
                                )
                            }
                            // con ejercicios de entrenadores el orden importa (lo nuevo arriba o de la A a la Z); solo con el catálogo ya viene por nombre
                            if (estado.items.isNotEmpty()) MenuOrden(orden, { orden = it })
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                            CampoTexto(
                                etiqueta = stringResource(R.string.explorar_buscar),
                                valor = busqueda,
                                onValorChange = { busqueda = it.take(40) },
                                icono = R.drawable.ic_buscar,
                                modifier = Modifier.weight(1f),
                                teclado = KeyboardOptions(imeAction = ImeAction.Search),
                                extremo = if (busqueda.isNotEmpty()) {
                                    {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_cerrar),
                                            contentDescription = stringResource(R.string.explorar_borrar_busqueda),
                                            modifier = Modifier.clip(CircleShape).clickable { busqueda = "" }.padding(10.dp).size(20.dp),
                                            tint = colores.onSurfaceVariant,
                                        )
                                    }
                                } else null,
                            )
                            // el campo deja ANILLO_FOCO de aire por su anillo de foco: los botones se alinean con su borde visible
                            BotonGuardados(soloGuardados, { soloGuardados = it }, Modifier.padding(bottom = ANILLO_FOCO))
                            BotonFiltros(filtros.activos, { hojaAbierta = true }, Modifier.padding(bottom = ANILLO_FOCO, end = ANILLO_FOCO))
                        }
                        FiltrosActivos(filtros, { filtros = it }, Modifier.padding(horizontal = ANILLO_FOCO))
                    }
                }
                estado.error?.let { item { AlertaError(stringResource(it), Modifier.padding(horizontal = MARGEN)) } }
                actividad.error?.let { item { AlertaError(stringResource(it), Modifier.padding(horizontal = MARGEN)) } }
                when {
                    resultados.isEmpty() && (estado.cargando || catalogo.cargando) -> items(4) {
                        Esqueleto(Modifier.fillMaxWidth().padding(horizontal = MARGEN).height(107.dp), RoundedCornerShape(34.dp))
                    }
                    resultados.isEmpty() -> item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = MARGEN * 2, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    when {
                                        total == 0 -> R.string.explorar_sin_publicados
                                        soloGuardados && guardados.isEmpty() -> R.string.explorar_sin_guardados
                                        filtros.activos > 0 -> R.string.explorar_vacio_filtros
                                        else -> R.string.explorar_vacio
                                    },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colores.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            // sin nada que limpiar (o sin ejercicios en absoluto) no hay a dónde volver
                            if (total > 0) {
                                BotonPrimario(
                                    texto = stringResource(R.string.explorar_ver_todos),
                                    onClick = {
                                        busqueda = ""
                                        filtros = FiltrosEjercicio()
                                        soloGuardados = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    else -> {
                        // las ids de entrenadores (Firestore) y las del catálogo (cuatro o cinco dígitos) no se mezclan: la fuente va en la llave
                        items(resultados, key = { "${it.fuente}-${it.id}" }) { ejercicio ->
                            val clave = ejercicio.claveActividad()
                            // la fila que entra a la vista pide sus contadores (las peticiones de un instante se juntan en una)
                            LaunchedEffect(clave) { actividadVm.pedirContadores(listOf(clave)) }
                            FilaEjercicio(
                                ejercicio = ejercicio,
                                onClick = { abiertoId = ejercicio.id },
                                estadisticas = actividad.estadisticas[clave] ?: EstadisticasEjercicio(),
                                guardado = actividad.actividad[clave]?.guardado == true,
                                onGuardar = { actividadVm.alternarGuardado(ejercicio) },
                                // las filas del catálogo son miles: solo las de entrenadores se acomodan con resorte
                                modifier = Modifier.padding(horizontal = MARGEN).then(if (ejercicio.fuente == FuenteEjercicio.BANCO) Modifier.animateItem() else Modifier),
                                nuevo = ejercicio.publicadoEn?.let { ahora - it < SEMANA_MS } == true,
                            )
                        }
                    }
                }
                item {
                    Text(
                        text = stringResource(R.string.explorar_aviso),
                        modifier = Modifier.padding(horizontal = MARGEN).navigationBarsPadding(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant,
                    )
                }
            }
        }
        BotonVolverCristal(onVolver, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp))
    }
    if (hojaAbierta) {
        HojaFiltros(
            todos = base,
            busqueda = busqueda,
            filtros = filtros,
            mostrarNivel = hayNiveles,
            resultados = resultados.size,
            onCambio = { filtros = it },
            onCerrar = { hojaAbierta = false },
        )
    }
}
