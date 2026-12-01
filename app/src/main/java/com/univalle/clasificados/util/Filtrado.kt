package com.univalle.clasificados.util

import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.model.Ciudad

/**
 * Opciones de «Fecha de publicación» de la hoja de filtros (RN-15, RF-18 d).
 * @property texto lo que se ve en la lista, igual que en la pantalla 06 de Figma.
 * @property horas antigüedad máxima del anuncio; `null` para «Cualquier fecha».
 */
enum class FechaFiltro(val texto: String, val horas: Long?) {
    CUALQUIERA("Cualquier fecha", null),
    ULTIMAS_24_HORAS("Últimas 24 horas", 24),
    ULTIMA_SEMANA("Última semana", 24 * 7),
    ULTIMO_MES("Último mes", 24 * 30)
}

/** Opciones de «Ordenar por» (RN-15, RF-18); la primera es el orden por defecto (RN-13). */
enum class OrdenFiltro(val texto: String) {
    RECIENTES("Más recientes primero"),
    ANTIGUOS("Más antiguos primero"),
    PRECIO_MENOR("Precio: menor a mayor"),
    PRECIO_MAYOR("Precio: mayor a menor")
}

/**
 * Filtros de un listado (HU-17 · Filtrar y ordenar el listado; RF-18). Viven solo en memoria, en
 * el ViewModel del listado: en el teléfono no se guarda nada más que el tema (RN-17).
 *
 * @property categoria categoría elegida; `null` significa «Todas las categorías» (solo en la 03b).
 * @property ciudad ciudad elegida; `null` significa «Todas las ciudades».
 * @property precioMinimo y [precioMaximo] lo escrito en los campos, solo dígitos; vacío = sin límite.
 */
data class FiltrosAnuncios(
    val categoria: Categoria? = null,
    val ciudad: Ciudad? = null,
    val precioMinimo: String = "",
    val precioMaximo: String = "",
    val fecha: FechaFiltro = FechaFiltro.CUALQUIERA,
    val orden: OrdenFiltro = OrdenFiltro.RECIENTES
)

/**
 * Aplica los filtros sobre la lista que llegó de Firestore (HU-17; RF-18, RF-19, RN-15). Funciones
 * puras, sin Android, para probarlas con JUnit. La categoría ya viene filtrada desde Firestore en
 * la 05; ciudad, precio, fecha y orden se aplican aquí para no necesitar índices nuevos.
 */
object Filtrado {

    private const val MILIS_POR_HORA = 60L * 60 * 1000

    /**
     * RF-19: el precio mínimo no puede ser mayor que el máximo. Si alguno está vacío no hay error.
     * @return el mensaje de la sección 1.5, o `null` si el rango es válido.
     */
    fun validarRangoPrecio(minimo: String, maximo: String): String? {
        val min = minimo.toLongOrNull() ?: return null
        val max = maximo.toLongOrNull() ?: return null
        return if (min > max) Validador.PRECIO_RANGO_INVALIDO else null
    }

    /**
     * Los anuncios que cumplen los filtros, en el orden elegido.
     * @param ahoraMillis la hora actual, para calcular «Últimas 24 horas», «Última semana» (7 días)
     * y «Último mes» (30 días). Un anuncio sin fecha todavía (recién publicado) cuenta como de ahora.
     */
    fun aplicar(anuncios: List<Anuncio>, filtros: FiltrosAnuncios, ahoraMillis: Long): List<Anuncio> {
        val minimo = filtros.precioMinimo.toLongOrNull()
        val maximo = filtros.precioMaximo.toLongOrNull()
        val desde = filtros.fecha.horas?.let { ahoraMillis - it * MILIS_POR_HORA }
        val filtrados = anuncios.filter { anuncio ->
            (filtros.categoria == null || anuncio.categoria == filtros.categoria.id) &&
                (filtros.ciudad == null || anuncio.ciudad == filtros.ciudad.nombre) &&
                (minimo == null || anuncio.precio >= minimo) &&
                (maximo == null || anuncio.precio <= maximo) &&
                (desde == null || fecha(anuncio, ahoraMillis) >= desde)
        }
        return when (filtros.orden) {
            OrdenFiltro.RECIENTES -> filtrados.sortedByDescending { fecha(it, ahoraMillis) }
            OrdenFiltro.ANTIGUOS -> filtrados.sortedBy { fecha(it, ahoraMillis) }
            // Con el mismo precio, primero el más reciente (RN-13).
            OrdenFiltro.PRECIO_MENOR -> filtrados.sortedWith(
                compareBy<Anuncio> { it.precio }.thenByDescending { fecha(it, ahoraMillis) }
            )
            OrdenFiltro.PRECIO_MAYOR -> filtrados.sortedWith(
                compareByDescending<Anuncio> { it.precio }.thenByDescending { fecha(it, ahoraMillis) }
            )
        }
    }

    /** Fecha de publicación en milisegundos; sin fecha (aún no la puso el servidor), la hora actual. */
    private fun fecha(anuncio: Anuncio, ahoraMillis: Long): Long =
        anuncio.fechaPublicacion?.toDate()?.time ?: ahoraMillis
}
