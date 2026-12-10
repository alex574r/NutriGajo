package com.example.nutrigajo.domain.model

// La clasificación de la lista de ejercicios de Explorar: cada categoría es null (sin filtrar) o un solo valor.
data class FiltrosEjercicio(
    val zona: ZonaCuerpo? = null,
    val tipo: TipoEjercicio? = null,
    val equipo: EquipoEjercicio? = null,
    val nivel: NivelEjercicio? = null,
) {
    val activos: Int get() = listOfNotNull(zona, tipo, equipo, nivel).size
}

// RECIENTES: lo último que publicó un entrenador y debajo el catálogo como viene (por nombre); NOMBRE: todo mezclado de la A a la Z.
enum class OrdenEjercicio { RECIENTES, NOMBRE }

// Cuántos ejercicios dejaría cada opción de cada categoría; una opción que no aparece deja cero.
class ConteosFiltro(
    val zona: Map<ZonaCuerpo, Int>,
    val tipo: Map<TipoEjercicio, Int>,
    val equipo: Map<EquipoEjercicio, Int>,
    val nivel: Map<NivelEjercicio, Int>,
)

private fun Ejercicio.cumple(f: FiltrosEjercicio): Boolean =
    (f.zona == null || zona == f.zona) && (f.tipo == null || tipo == f.tipo) && (f.equipo == null || equipo == f.equipo) && (f.nivel == null || nivel == f.nivel)

// Los que contienen todas las palabras buscadas en el título o la descripción, sin acentos ni mayúsculas y en cualquier orden
// («banca press» encuentra «Press de banca con barra»). Sin texto salen todos.
private fun List<Ejercicio>.conBusqueda(busqueda: String): List<Ejercicio> {
    val palabras = busqueda.sinAcentos().split(' ').filter { it.isNotBlank() }
    if (palabras.isEmpty()) return this
    return filter { e -> "${e.titulo} ${e.descripcion}".sinAcentos().let { texto -> palabras.all { texto.contains(it) } } }
}

fun List<Ejercicio>.filtrar(busqueda: String, filtros: FiltrosEjercicio): List<Ejercicio> =
    conBusqueda(busqueda).filter { it.cumple(filtros) }

// Lo que dejaría cada opción con la búsqueda y los demás filtros; la categoría propia no cuenta, así se ve lo que habría al cambiar de
// opción. La búsqueda (lo caro) se hace una sola vez.
fun List<Ejercicio>.conteos(busqueda: String, filtros: FiltrosEjercicio): ConteosFiltro {
    val base = conBusqueda(busqueda)
    return ConteosFiltro(
        zona = base.filter { it.cumple(filtros.copy(zona = null)) }.groupingBy { it.zona }.eachCount(),
        tipo = base.filter { it.cumple(filtros.copy(tipo = null)) }.groupingBy { it.tipo }.eachCount(),
        equipo = base.filter { it.cumple(filtros.copy(equipo = null)) }.groupingBy { it.equipo }.eachCount(),
        nivel = base.filter { it.cumple(filtros.copy(nivel = null)) }.groupingBy { it.nivel }.eachCount(),
    )
}

// El catálogo no trae niveles (todo es de principiante): filtrar por nivel solo tiene sentido cuando hay ejercicios de más de uno.
fun List<Ejercicio>.hayVariedadDeNivel(): Boolean = map { it.nivel }.distinct().size > 1

fun List<Ejercicio>.ordenar(orden: OrdenEjercicio): List<Ejercicio> = when (orden) {
    // el catálogo ya viene por nombre del índice; sortedBy es estable y deja ahí a los que no tienen fecha
    OrdenEjercicio.RECIENTES -> sortedByDescending { it.publicadoEn ?: Long.MIN_VALUE }
    // la clave se calcula una vez por ejercicio, no en cada comparación
    OrdenEjercicio.NOMBRE -> map { it.titulo.sinAcentos() to it }.sortedBy { it.first }.map { it.second }
}
