package com.example.nutrigajo.ui.shared.ejercicios

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nutrigajo.R
import com.example.nutrigajo.domain.model.ActividadEjercicio
import com.example.nutrigajo.domain.model.EstadisticasEjercicio
import com.example.nutrigajo.domain.model.MAX_ESTRELLAS
import com.example.nutrigajo.domain.model.compacto
import com.example.nutrigajo.domain.model.promedioTexto
import com.example.nutrigajo.ui.components.cristal

// Lo que el detalle de un ejercicio muestra y deja hacer al paciente: los contadores públicos, lo que ya hizo él (corazón y calificación) y
// qué pasa al tocar el corazón o una estrella. `error` es lo que salió mal en el último cambio, si algo.
class SocialEjercicio(
    val estadisticas: EstadisticasEjercicio,
    val actividad: ActividadEjercicio,
    val onGuardar: () -> Unit,
    val onCalificar: (Int) -> Unit,
    @param:StringRes val error: Int? = null,
)

// Rebota un poco al activarse (un corazón al guardar, una estrella al elegirla), no al aparecer ya activo en una fila que entra a la vista.
@Composable
private fun reboteAlActivar(activo: Boolean, pico: Float = 1.4f): Animatable<Float, *> {
    val escala = remember { Animatable(1f) }
    var previo by remember { mutableStateOf(activo) }
    LaunchedEffect(activo) {
        if (activo && !previo) {
            escala.snapTo(pico)
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        previo = activo
    }
    return escala
}

// La última línea de una fila, como en el diseño: ⭐ calificación, ♥ guardados y 👁 vistas. Con `onGuardar` el corazón es un botón.
@Composable
internal fun EstadisticasFila(estadisticas: EstadisticasEjercicio, guardado: Boolean, onGuardar: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    val escala = reboteAlActivar(guardado)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DatoFila(R.drawable.ic_valoracion, estadisticas.promedioTexto())
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .then(
                    if (onGuardar != null) {
                        Modifier.clickable(
                            onClickLabel = stringResource(if (guardado) R.string.ejercicio_quitar_guardado else R.string.ejercicio_guardar),
                            role = Role.Button,
                            onClick = onGuardar,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(if (guardado) R.drawable.ic_corazon_solido else R.drawable.ic_corazon),
                contentDescription = null,
                modifier = Modifier.size(14.dp).graphicsLayer {
                    scaleX = escala.value
                    scaleY = escala.value
                },
                tint = colores.primary,
            )
            Text(
                text = estadisticas.guardados.compacto(),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colores.onSurfaceVariant,
                maxLines = 1,
            )
        }
        DatoFila(R.drawable.ic_ojo, estadisticas.vistas.compacto())
    }
}

// El botón del corazón sobre la cabecera oscura del detalle: un cuadrado de cristal como el de volver.
@Composable
fun BotonCorazonCristal(guardado: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(14.dp)
    val escala = reboteAlActivar(guardado)
    Box(
        modifier = modifier
            .size(44.dp)
            .cristal(forma)
            .clip(forma)
            .clickable(
                onClickLabel = stringResource(if (guardado) R.string.ejercicio_quitar_guardado else R.string.ejercicio_guardar),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (guardado) R.drawable.ic_corazon_solido else R.drawable.ic_corazon),
            contentDescription = null,
            modifier = Modifier.size(20.dp).graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            },
            tint = if (guardado) MaterialTheme.colorScheme.primary else Color.White,
        )
    }
}

// El bloque del detalle: arriba tres datos con su icono (promedio de estrellas, guardados y vistas) y, bajo una línea, las cinco estrellas para
// calificar (tocar la que ya está puesta no hace nada; otra distinta cambia la calificación).
@Composable
internal fun SeccionSocial(social: SocialEjercicio, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    val e = social.estadisticas
    val propia = social.actividad.calificacion
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(colores.surfaceVariant).padding(horizontal = 12.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DatoSocial(
                icono = R.drawable.ic_estrella,
                valor = e.promedioTexto(),
                nombre = if (e.calificaciones == 0) {
                    stringResource(R.string.ejercicio_sin_calificar)
                } else {
                    pluralStringResource(R.plurals.ejercicio_n_calificaciones, e.calificaciones, e.calificaciones)
                },
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(40.dp).background(colores.outlineVariant))
            DatoSocial(R.drawable.ic_corazon_solido, e.guardados.compacto(), stringResource(R.string.ejercicio_stat_guardados), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(40.dp).background(colores.outlineVariant))
            DatoSocial(R.drawable.ic_ojo, e.vistas.compacto(), stringResource(R.string.ejercicio_stat_vistas), Modifier.weight(1f))
        }
        HorizontalDivider(color = colores.outlineVariant)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (propia > 0) stringResource(R.string.ejercicio_tu_calificacion, propia, MAX_ESTRELLAS) else stringResource(R.string.ejercicio_calificar),
                style = MaterialTheme.typography.titleSmall,
                color = colores.onBackground,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (n in 1..MAX_ESTRELLAS) EstrellaCalificar(n, elegida = n <= propia) { if (n != propia) social.onCalificar(n) }
            }
        }
        social.error?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = colores.error, modifier = Modifier.padding(horizontal = 4.dp)) }
    }
}

// Un dato del bloque: su icono naranja junto al valor en grande y el nombre debajo.
@Composable
private fun DatoSocial(@DrawableRes icono: Int, valor: String, nombre: String, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    Column(modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(painterResource(icono), contentDescription = null, modifier = Modifier.size(18.dp), tint = colores.primary)
            Text(valor, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = colores.onBackground, maxLines = 1)
        }
        Text(nombre, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant, maxLines = 1)
    }
}

// Una estrella para calificar: naranja si está dentro de la calificación puesta, gris si no, y rebota al elegirla.
@Composable
private fun EstrellaCalificar(n: Int, elegida: Boolean, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    val escala = reboteAlActivar(elegida, pico = 1.3f)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = pluralStringResource(R.plurals.ejercicio_calificar_con, n, n), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_estrella),
            contentDescription = null,
            modifier = Modifier.size(36.dp).graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            },
            tint = if (elegida) colores.primary else colores.onSurfaceVariant.copy(alpha = 0.3f),
        )
    }
}
