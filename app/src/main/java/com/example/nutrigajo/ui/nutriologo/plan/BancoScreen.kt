package com.example.nutrigajo.ui.nutriologo.plan

import com.example.nutrigajo.ui.shared.platillos.PlatillosViewModel
import com.example.nutrigajo.ui.shared.platillos.PlatillosEstado
import com.example.nutrigajo.ui.shared.platillos.FilaPlatillo
import com.example.nutrigajo.domain.model.comoItemDelBanco
import com.example.nutrigajo.domain.model.Platillo
import com.example.nutrigajo.domain.model.Ejercicio
import com.example.nutrigajo.domain.model.FiltrosEjercicio
import com.example.nutrigajo.domain.model.OrdenEjercicio
import com.example.nutrigajo.domain.model.aEjercicio
import com.example.nutrigajo.domain.model.filtrar
import com.example.nutrigajo.domain.model.hayVariedadDeNivel
import com.example.nutrigajo.domain.model.ordenar
import com.example.nutrigajo.ui.shared.ejercicios.BotonFiltros
import com.example.nutrigajo.ui.shared.ejercicios.CatalogoEstado
import com.example.nutrigajo.ui.shared.ejercicios.CatalogoViewModel
import com.example.nutrigajo.ui.shared.ejercicios.EjerciciosEstado
import com.example.nutrigajo.ui.shared.ejercicios.EjerciciosViewModel
import com.example.nutrigajo.ui.shared.ejercicios.FilaEjercicio
import com.example.nutrigajo.ui.shared.ejercicios.FiltrosActivos
import com.example.nutrigajo.ui.shared.ejercicios.HojaFiltros
import com.example.nutrigajo.ui.shared.ejercicios.MenuOrden
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nutrigajo.R
import com.example.nutrigajo.domain.model.ItemBanco
import com.example.nutrigajo.domain.model.MomentoComida
import com.example.nutrigajo.domain.model.PlanContenido
import com.example.nutrigajo.domain.model.TipoBanco
import com.example.nutrigajo.ui.components.ANILLO_FOCO
import com.example.nutrigajo.ui.components.AlertaError
import com.example.nutrigajo.ui.components.BotonPrimario
import com.example.nutrigajo.ui.components.CampoTexto
import com.example.nutrigajo.ui.components.Esqueleto
import com.example.nutrigajo.ui.components.SelectorPestanas
import com.example.nutrigajo.ui.components.hundible

private val MARGEN = 16.dp

// Qué se le pide al banco: de qué tipo y, para una comida, de qué tiempo. Con `onElegir` es un selector (tocar un elemento lo
// pone en el plan); sin él, el banco se administra: tocar un elemento lo edita.
// Con `onElegirEjercicio` (solo ejercicios) se está asignando: el banco muestra solo los «Globales» y tocar uno entrega el ejercicio entero,
// no un texto para la sesión.
internal class DestinoBanco(
    val tipo: TipoBanco,
    val momento: MomentoComida? = null,
    val onElegirEjercicio: ((Ejercicio) -> Unit)? = null,
    // al final para que quien lo pasa como lambda final (`DestinoBanco(tipo, momento) { item -> … }`) siga eligiendo un elemento del banco
    val onElegir: ((ItemBanco) -> Unit)? = null,
)

@StringRes
internal fun MomentoComida.titulo(): Int = when (this) {
    MomentoComida.DESAYUNO -> R.string.pdf_col_desayuno
    MomentoComida.COMIDA -> R.string.pdf_col_comida
    MomentoComida.CENA -> R.string.pdf_col_cena
}

// El banco de comidas y ejercicios del nutriólogo: lista de lo guardado (las comidas se filtran por tiempo de comida) y el
// formulario para crear o editar uno. Cubre toda la pantalla; regresar desde el formulario vuelve a la lista. Al elegir una comida para
// un plan hay además una pestaña «Globales» con los platillos publicados del banco de todos (`globales`).
@Composable
internal fun BancoScreen(
    destino: DestinoBanco,
    vm: BancoViewModel,
    onSalir: () -> Unit,
    globales: PlatillosViewModel = viewModel(key = "banco-globales"),
    globalesEjercicios: EjerciciosViewModel = viewModel(key = "banco-globales-ejercicios"),
    catalogo: CatalogoViewModel = viewModel(key = "banco-catalogo"),
) {
    val colores = MaterialTheme.colorScheme
    val estado by vm.estado.collectAsState()
    LaunchedEffect(Unit) { vm.cargar() }
    val elegir = destino.onElegir
    val platillos by globales.estado.collectAsState()
    val ejerciciosGlobales by globalesEjercicios.estado.collectAsState()
    val catalogoEstado by catalogo.estado.collectAsState()
    var verGlobales by remember { mutableStateOf(false) }
    // asignando: se abrió para elegir un ejercicio concreto (el banco propio es de textos y no se puede asignar)
    val asignando = destino.onElegirEjercicio != null
    val seleccionando = elegir != null || asignando
    // la pestaña «Globales» solo existe al elegir (una comida o un ejercicio); administrando el banco propio no hay
    val enGlobales = seleccionando && (asignando || verGlobales)
    val enGlobalesComida = enGlobales && destino.tipo == TipoBanco.COMIDA
    val enGlobalesEjercicio = enGlobales && destino.tipo == TipoBanco.EJERCICIO
    LaunchedEffect(enGlobalesComida) { if (enGlobalesComida) globales.cargarPublicados() }
    LaunchedEffect(enGlobalesEjercicio) {
        if (enGlobalesEjercicio) {
            globalesEjercicios.cargarPublicados()
            catalogo.cargarIndice()
        }
    }
    var tipo by remember { mutableStateOf(destino.tipo) }
    var filtro by remember { mutableStateOf(destino.momento) }
    var formulario by remember { mutableStateOf<ItemBanco?>(null) }
    BackHandler { if (formulario != null) formulario = null else onSalir() }

    val abierto = formulario
    if (abierto != null) {
        FormularioBanco(
            inicial = abierto,
            guardando = estado.guardando,
            error = estado.error,
            onGuardar = { item -> vm.guardar(item) { bien -> if (bien) formulario = null } },
            onEliminar = { vm.eliminar(abierto.id) { bien -> if (bien) formulario = null } },
            onVolver = { formulario = null },
        )
        return
    }

    val visibles = estado.items.filter { it.tipo == tipo && (filtro == null || it.momento == filtro) }
    Column(Modifier.fillMaxSize().background(colores.background).statusBarsPadding()) {
        BarraSuperior(
            titulo = stringResource(
                when {
                    asignando -> R.string.banco_titulo_asignar
                    elegir == null -> R.string.banco_titulo
                    tipo == TipoBanco.COMIDA -> R.string.banco_titulo_comidas
                    else -> R.string.banco_titulo_ejercicios
                },
            ),
            onVolver = onSalir,
        )
        // administrando se pasa de comidas a ejercicios; eligiendo, el tipo ya lo decidió el campo desde el que se abrió
        if (!seleccionando) {
            SelectorPestanas(
                titulos = listOf(R.string.banco_comidas, R.string.banco_ejercicios),
                seleccionada = tipo.ordinal,
                onSeleccionar = {
                    tipo = TipoBanco.entries[it]
                    filtro = null
                },
                modifier = Modifier.padding(horizontal = MARGEN, vertical = 4.dp),
            )
        }
        if (elegir != null && !asignando) {
            SelectorPestanas(
                titulos = listOf(if (tipo == TipoBanco.COMIDA) R.string.banco_mis_comidas else R.string.banco_mis_ejercicios, R.string.banco_globales),
                seleccionada = if (verGlobales) 1 else 0,
                onSeleccionar = { verGlobales = it == 1 },
                modifier = Modifier.padding(horizontal = MARGEN, vertical = 4.dp),
            )
        }
        if (tipo == TipoBanco.COMIDA) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = MARGEN, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OpcionChip(stringResource(R.string.banco_todas), filtro == null) { filtro = null }
                MomentoComida.entries.forEach { OpcionChip(stringResource(it.titulo()), filtro == it) { filtro = it } }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                enGlobalesComida -> ListaGlobales(platillos, filtro) { elegir?.invoke(it.comoItemDelBanco()) }
                // asignando entrega el ejercicio; en la sesión de texto libre, su texto para el plan
                enGlobalesEjercicio -> ListaGlobalesEjercicios(ejerciciosGlobales, catalogoEstado) { ejercicio ->
                    destino.onElegirEjercicio?.invoke(ejercicio) ?: elegir?.invoke(ejercicio.comoItemDelBanco())
                }
                estado.cargando -> Column(Modifier.padding(horizontal = MARGEN, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val descripcion = stringResource(R.string.cargando)
                    repeat(3) {
                        Esqueleto(Modifier.fillMaxWidth().height(96.dp).semantics { contentDescription = descripcion }, RoundedCornerShape(22.dp))
                    }
                }
                visibles.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = MARGEN * 2),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    estado.error?.let { AlertaError(stringResource(it), Modifier.padding(bottom = 16.dp)) }
                    Text(
                        text = stringResource(if (tipo == TipoBanco.COMIDA) R.string.banco_vacio_comidas else R.string.banco_vacio_ejercicios),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = MARGEN, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // los elementos se acomodan con resorte cuando se guarda, se quita o se filtra uno
                    items(visibles, key = { it.id }) { item ->
                        TarjetaItem(item, Modifier.animateItem()) { if (elegir != null) elegir(item) else formulario = item }
                    }
                }
            }
        }
        if (!enGlobales) Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(MARGEN)) {
            BotonPrimario(
                texto = stringResource(if (tipo == TipoBanco.COMIDA) R.string.banco_nueva_comida else R.string.banco_nuevo_ejercicio),
                onClick = {
                    formulario = ItemBanco(
                        tipo = tipo,
                        nombre = "",
                        texto = "",
                        momento = if (tipo == TipoBanco.COMIDA) filtro ?: MomentoComida.DESAYUNO else null,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// Los ejercicios publicados del banco global, con búsqueda y los mismos filtros que Explorar del paciente (botón «Filtros» con zona, equipo y
// tipo; el nivel solo si hay ejercicios de varios): tocar uno lo elige. Los de entrenadores y los del catálogo en la nube van en una sola lista
// (perezosa: son miles y solo se dibujan las filas a la vista).
@Composable
private fun ListaGlobalesEjercicios(estado: EjerciciosEstado, catalogo: CatalogoEstado, onElegir: (Ejercicio) -> Unit) {
    val colores = MaterialTheme.colorScheme
    var busqueda by remember { mutableStateOf("") }
    var filtros by remember { mutableStateOf(FiltrosEjercicio()) }
    var orden by remember { mutableStateOf(OrdenEjercicio.RECIENTES) }
    var hojaAbierta by remember { mutableStateOf(false) }
    val todos = remember(estado.items, catalogo.indice) { estado.items + catalogo.indice.map { it.aEjercicio() } }
    val resultados = remember(todos, busqueda, filtros, orden) { todos.filtrar(busqueda, filtros).ordenar(orden) }
    val hayNiveles = remember(todos) { todos.hayVariedadDeNivel() }
    val cargando = resultados.isEmpty() && (estado.cargando || catalogo.cargando)
    Column(Modifier.fillMaxSize()) {
        // el campo deja ANILLO_FOCO de aire por su anillo de foco: el botón se alinea con su borde visible
        Row(Modifier.fillMaxWidth().padding(horizontal = MARGEN - ANILLO_FOCO, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            CampoTexto(
                etiqueta = stringResource(R.string.explorar_buscar),
                valor = busqueda,
                onValorChange = { busqueda = it.take(60) },
                modifier = Modifier.weight(1f),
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
            BotonFiltros(filtros.activos, { hojaAbierta = true }, Modifier.padding(bottom = ANILLO_FOCO, end = ANILLO_FOCO))
        }
        FiltrosActivos(filtros, { filtros = it }, Modifier.padding(horizontal = MARGEN))
        Row(Modifier.fillMaxWidth().padding(horizontal = MARGEN, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            // mientras carga no hay cuenta que dar: «0 ejercicios» junto al esqueleto confunde
            if (!cargando) Text(
                text = pluralStringResource(R.plurals.explorar_n_ejercicios, resultados.size, resultados.size),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            // con ejercicios de entrenadores el orden importa; solo con el catálogo ya viene por nombre
            if (estado.items.isNotEmpty()) MenuOrden(orden, { orden = it })
        }
        when {
            cargando -> Column(Modifier.padding(horizontal = MARGEN, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { Esqueleto(Modifier.fillMaxWidth().height(107.dp), RoundedCornerShape(34.dp)) }
            }
            resultados.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = MARGEN * 2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                estado.error?.let { AlertaError(stringResource(it), Modifier.padding(bottom = 16.dp)) }
                Text(
                    text = stringResource(
                        when {
                            todos.isEmpty() -> R.string.banco_vacio_globales_ejercicios
                            filtros.activos > 0 -> R.string.explorar_vacio_filtros
                            else -> R.string.explorar_vacio
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                // sin nada que limpiar (o sin ejercicios en absoluto) no hay a dónde volver
                if (todos.isNotEmpty()) {
                    BotonPrimario(
                        texto = stringResource(R.string.explorar_ver_todos),
                        onClick = {
                            busqueda = ""
                            filtros = FiltrosEjercicio()
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    )
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = MARGEN, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // las ids de los entrenadores (Firestore) y las del catálogo (cuatro o cinco dígitos) no se mezclan: la fuente va en la llave
                items(resultados, key = { "${it.fuente}-${it.id}" }) { ejercicio -> FilaEjercicio(ejercicio, onClick = { onElegir(ejercicio) }) }
            }
        }
    }
    if (hojaAbierta) {
        HojaFiltros(
            todos = todos,
            busqueda = busqueda,
            filtros = filtros,
            mostrarNivel = hayNiveles,
            resultados = resultados.size,
            onCambio = { filtros = it },
            onCerrar = { hojaAbierta = false },
        )
    }
}

// Los platillos publicados del banco global, del momento que se filtra (todos si es null): tocar uno lo pone en el plan.
@Composable
private fun ListaGlobales(estado: PlatillosEstado, momento: MomentoComida?, onElegir: (Platillo) -> Unit) {
    val colores = MaterialTheme.colorScheme
    val visibles = estado.items.filter { momento == null || it.momento == momento }
    when {
        estado.cargando && estado.items.isEmpty() -> Column(Modifier.padding(horizontal = MARGEN, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) { Esqueleto(Modifier.fillMaxWidth().height(107.dp), RoundedCornerShape(34.dp)) }
        }
        visibles.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = MARGEN * 2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            estado.error?.let { AlertaError(stringResource(it), Modifier.padding(bottom = 16.dp)) }
            Text(
                text = stringResource(R.string.banco_vacio_globales),
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = MARGEN, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visibles, key = { it.id }) { platillo -> FilaPlatillo(platillo, onClick = { onElegir(platillo) }) }
        }
    }
}

@Composable
internal fun BarraSuperior(titulo: String, onVolver: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = MARGEN, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colores.surfaceVariant)
                .clickable(role = Role.Button, onClick = onVolver),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.expediente_regresar), tint = colores.onBackground)
        }
        Text(
            text = titulo,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = colores.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Un elemento del banco: su nombre (y el tiempo de comida) y las primeras líneas de su texto. Se hunde bajo el dedo.
@Composable
private fun TarjetaItem(item: ItemBanco, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .hundible(forma)
            .clip(forma)
            .background(colores.surfaceVariant)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = item.nombre,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = colores.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.momento?.let {
                Text(
                    text = stringResource(it.titulo()),
                    modifier = Modifier.background(colores.primaryContainer, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = colores.onPrimaryContainer,
                )
            }
        }
        Text(item.texto, style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

// Opción de un grupo (filtro o tiempo de comida): la elegida va en naranja. `conteo` (los filtros de ejercicios) dice cuántos resultados
// deja y, sin habilitar, la opción se ve apagada y no se toca (deja cero).
@Composable
internal fun OpcionChip(texto: String, elegida: Boolean, conteo: Int? = null, habilitada: Boolean = true, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    // el color pasa de una opción a otra con resorte, y la elegida se asienta con un pequeño rebote de tamaño
    val fondo by animateColorAsState(if (elegida) colores.primary else colores.surfaceVariant, spring(stiffness = 400f), label = "fondo")
    val letra by animateColorAsState(if (elegida) colores.onPrimary else colores.onBackground, spring(stiffness = 400f), label = "letra")
    val escala by animateFloatAsState(if (elegida) 1f else 0.97f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "escala")
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                alpha = if (habilitada) 1f else 0.4f
            }
            .clip(RoundedCornerShape(12.dp))
            .background(fondo)
            .selectable(selected = elegida, enabled = habilitada, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = texto, style = MaterialTheme.typography.labelLarge, color = letra)
        if (conteo != null) Text(text = conteo.toString(), style = MaterialTheme.typography.labelLarge, color = letra.copy(alpha = 0.6f))
    }
}

// Crear (id vacío) o editar un elemento. Nombre y texto son obligatorios; las comidas llevan su tiempo de comida.
@Composable
private fun FormularioBanco(
    inicial: ItemBanco,
    guardando: Boolean,
    @StringRes error: Int?,
    onGuardar: (ItemBanco) -> Unit,
    onEliminar: () -> Unit,
    onVolver: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    var nombre by remember { mutableStateOf(inicial.nombre) }
    var texto by remember { mutableStateOf(inicial.texto) }
    var momento by remember { mutableStateOf(inicial.momento ?: MomentoComida.DESAYUNO) }
    var confirmando by remember { mutableStateOf(false) }
    val comida = inicial.tipo == TipoBanco.COMIDA
    val nuevo = inicial.id.isEmpty()

    Column(Modifier.fillMaxSize().background(colores.background).statusBarsPadding().imePadding()) {
        BarraSuperior(
            titulo = stringResource(
                when {
                    comida && nuevo -> R.string.banco_form_nueva_comida
                    comida -> R.string.banco_form_editar_comida
                    nuevo -> R.string.banco_form_nuevo_ejercicio
                    else -> R.string.banco_form_editar_ejercicio
                },
            ),
            onVolver = onVolver,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MARGEN - ANILLO_FOCO),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CampoTexto(
                etiqueta = stringResource(if (comida) R.string.banco_nombre_comida else R.string.banco_nombre_ejercicio),
                valor = nombre,
                onValorChange = { nombre = it.take(ItemBanco.MAX_NOMBRE) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (comida) {
                Column(Modifier.padding(horizontal = ANILLO_FOCO), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.banco_momento), style = MaterialTheme.typography.titleSmall, color = colores.onBackground)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MomentoComida.entries.forEach { OpcionChip(stringResource(it.titulo()), momento == it) { momento = it } }
                    }
                }
            }
            CampoTexto(
                etiqueta = stringResource(if (comida) R.string.banco_texto_comida else R.string.banco_texto_ejercicio),
                valor = texto,
                onValorChange = { texto = it.take(PlanContenido.MAX_MENU) },
                modifier = Modifier.fillMaxWidth(),
                lineas = 8,
            )
            error?.let { AlertaError(stringResource(it), Modifier.padding(horizontal = ANILLO_FOCO)) }
            if (!nuevo) {
                TextButton(onClick = { confirmando = true }, Modifier.padding(horizontal = ANILLO_FOCO)) {
                    Text(stringResource(R.string.banco_eliminar), color = colores.error)
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(MARGEN)) {
            BotonPrimario(
                texto = stringResource(R.string.banco_guardar),
                onClick = {
                    onGuardar(inicial.copy(nombre = nombre.trim(), texto = texto.trim(), momento = if (comida) momento else null))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = nombre.isNotBlank() && texto.isNotBlank(),
                cargando = guardando,
            )
        }
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            containerColor = colores.background,
            title = { Text(stringResource(R.string.banco_eliminar_titulo)) },
            text = { Text(stringResource(R.string.banco_eliminar_texto, inicial.nombre)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmando = false
                    onEliminar()
                }) { Text(stringResource(R.string.banco_eliminar), color = colores.error) }
            },
            dismissButton = { TextButton(onClick = { confirmando = false }) { Text(stringResource(R.string.cita_dialogo_volver)) } },
        )
    }
}
