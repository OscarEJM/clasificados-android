package com.univalle.clasificados.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.univalle.clasificados.data.Avisos
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.ui.navegacion.Rutas
import com.univalle.clasificados.util.Busqueda
import com.univalle.clasificados.util.Filtrado
import com.univalle.clasificados.util.FiltrosAnuncios
import com.univalle.clasificados.util.Validador
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lo que muestra el listado de una categoría (pantalla 05, HU-07).
 */
sealed interface CargaAnuncios {
    /** Se están pidiendo los anuncios a Firestore: circulito azul en el centro. */
    data object Cargando : CargaAnuncios

    /** Llegaron anuncios: cuadrícula con «N anuncios encontrados» (RF-12). */
    data class ConResultados(val anuncios: List<Anuncio>) : CargaAnuncios

    /** La categoría no tiene anuncios: estado de la pantalla 05b (RF-15). */
    data object Vacio : CargaAnuncios

    /** No se pudieron traer por otra razón: mensaje de RN-18 centrado (HU-07). */
    data object Error : CargaAnuncios

    /**
     * Sin internet (HU-21 · RF-34): el espacio del listado queda vacío y el aviso de abajo de la
     * pantalla 05c muestra el mensaje de RN-18. Se reintenta al volver a abrir la pantalla.
     */
    data object SinConexion : CargaAnuncios
}

/**
 * Estado de la pantalla 05 · Anuncios de categoría.
 * @property categoria la categoría que se muestra; `null` si el id que llegó no existe. Cambia si
 * el usuario elige otra en la hoja de filtros (HU-17, aprobado por Oscar).
 * @property textoBusqueda lo escrito en el buscador; filtra la lista mientras se escribe (HU-15 · RF-17).
 * @property carga si se está cargando, si hay anuncios (ya filtrados por la búsqueda y los
 * filtros), si está vacía (o nada coincide) o si hubo error.
 * @property filtros filtros aplicados (HU-17); solo en memoria, se pierden al salir del listado.
 * @property hoja la hoja inferior «Filtros» abierta, o `null` si está cerrada.
 */
data class ListadoCategoriaUiState(
    val categoria: Categoria? = null,
    val textoBusqueda: String = "",
    val carga: CargaAnuncios = CargaAnuncios.Cargando,
    val filtros: FiltrosAnuncios = FiltrosAnuncios(categoria = categoria),
    val hoja: HojaFiltrosUiState? = null
)

/**
 * ViewModel del listado de una categoría (HU-07 · Ver los anuncios de una categoría, RF-12, RF-13,
 * RF-15, RNF-08). Lee la categoría tocada del argumento de la navegación y pide sus anuncios a
 * [AnunciosRepository], del más reciente al más antiguo.
 *
 * Desde HU-17 · Filtrar y ordenar el listado (RF-18, RF-19, RF-20) también maneja la hoja
 * «Filtros»: la categoría se pide a Firestore; ciudad, precio, fecha y orden se aplican aquí sobre
 * la lista obtenida ([Filtrado]), sumados a la búsqueda por título.
 *
 * `@JvmOverloads` crea también el constructor que solo recibe [SavedStateHandle], que es el que
 * usa Android para crear el ViewModel desde la navegación.
 *
 * @param reloj hora actual en milisegundos, para los filtros de fecha (se cambia en las pruebas).
 */
class ListadoCategoriaViewModel @JvmOverloads constructor(
    estadoGuardado: SavedStateHandle,
    private val repositorio: AnunciosRepository = AnunciosRepository(),
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {

    /** Estado interno que solo este ViewModel puede cambiar. */
    private val _estado = MutableStateFlow(
        ListadoCategoriaUiState(Categoria.desdeId(estadoGuardado.get<String>(Rutas.ARG_CATEGORIA)))
    )

    /** Estado de solo lectura que la pantalla observa con collectAsStateWithLifecycle(). */
    val estado: StateFlow<ListadoCategoriaUiState> = _estado.asStateFlow()

    /** Todos los anuncios de la categoría tal como llegaron de Firestore; `null` mientras carga o con error. */
    private var todos: List<Anuncio>? = null

    init {
        cargar()
    }

    /** Pide los anuncios de la categoría. Cualquier fallo se muestra como falta de conexión. */
    fun cargar() {
        val categoria = _estado.value.categoria ?: run {
            _estado.update { it.copy(carga = CargaAnuncios.Vacio) }
            return
        }
        todos = null
        _estado.update { it.copy(carga = CargaAnuncios.Cargando) }
        viewModelScope.launch {
            val carga = try {
                val anuncios = repositorio.anunciosDeCategoria(categoria.id)
                todos = anuncios
                filtrar(anuncios, _estado.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // En el registro queda la causa real (por ejemplo, el enlace para crear el índice).
                Log.e(ETIQUETA, "No se pudieron cargar los anuncios de ${categoria.id}", e)
                if (Avisos.esSinConexion(e)) {
                    Avisos.sinConexion() // HU-21: aviso de abajo (05c).
                    CargaAnuncios.SinConexion
                } else {
                    CargaAnuncios.Error
                }
            }
            _estado.update { it.copy(carga = carga) }
        }
    }

    /**
     * El usuario escribió en el buscador: la lista se filtra al instante por título, solo dentro de
     * esta categoría (HU-15 · RF-17, aprobado por Oscar). Los anuncios ya están cargados, así que no
     * se vuelve a consultar a Firestore. Al borrar el texto vuelve la lista completa.
     */
    fun alCambiarBusqueda(valor: String) = _estado.update { actual ->
        val conTexto = actual.copy(textoBusqueda = valor)
        val anuncios = todos ?: return@update conTexto
        conTexto.copy(carga = filtrar(anuncios, conTexto))
    }

    // --- Hoja «Filtros» (HU-17 · Filtrar y ordenar el listado) ---

    /** El ícono de filtros: abre la hoja con los filtros que están aplicados. */
    fun abrirFiltros() = _estado.update { it.copy(hoja = HojaFiltrosUiState(it.filtros)) }

    /** Se cerró la hoja sin aplicar: el listado no cambia. */
    fun cerrarFiltros() = _estado.update { it.copy(hoja = null) }

    /** El usuario cambió algo en la hoja; el error del precio se borra al cambiar el borrador. */
    fun cambiarBorrador(borrador: FiltrosAnuncios) =
        _estado.update { actual -> actual.copy(hoja = actual.hoja?.copy(borrador = borrador, errorPrecio = null)) }

    /**
     * «Limpiar» (RF-20): categoría actual, «Todas las ciudades», precios vacíos, «Cualquier fecha»
     * y «Más recientes primero». Solo cambia la hoja; el listado cambia al aplicar.
     */
    fun limpiarFiltros() = cambiarBorrador(FiltrosAnuncios(categoria = _estado.value.categoria))

    /**
     * «Aplicar filtros» (RF-18): si el precio mínimo es mayor que el máximo, muestra el mensaje
     * de la 06b y no cambia nada (RF-19). Si no, cierra la hoja y actualiza el listado y el
     * contador. Si se eligió otra categoría, el listado pasa a esa categoría y la pide a Firestore.
     */
    fun aplicarFiltros() {
        val hoja = _estado.value.hoja ?: return
        val borrador = hoja.borrador
        val error = Validador.validarRangoPrecio(borrador.precioMinimo, borrador.precioMaximo)
        if (error != null) {
            _estado.update { it.copy(hoja = hoja.copy(errorPrecio = error)) }
            return
        }
        val cambioCategoria = borrador.categoria != null && borrador.categoria != _estado.value.categoria
        _estado.update { actual ->
            val nuevo = actual.copy(
                filtros = borrador,
                hoja = null,
                categoria = borrador.categoria ?: actual.categoria
            )
            val anuncios = todos
            if (cambioCategoria || anuncios == null) nuevo else nuevo.copy(carga = filtrar(anuncios, nuevo))
        }
        if (cambioCategoria) cargar()
    }

    /** Búsqueda por título y filtros juntos (aprobado por Oscar); sin resultados, la 05b (RF-15). */
    private fun filtrar(anuncios: List<Anuncio>, estado: ListadoCategoriaUiState): CargaAnuncios =
        cargaDe(Filtrado.aplicar(Busqueda.filtrar(anuncios, estado.textoBusqueda), estado.filtros, reloj()))

    private companion object {
        const val ETIQUETA = "ListadoCategoria"
    }
}
