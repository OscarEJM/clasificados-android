package com.univalle.clasificados.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.univalle.clasificados.data.Avisos
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.model.Anuncio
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
 * Estado de la pantalla 03b · Resultados de búsqueda.
 * @property texto lo escrito en el buscador de la 03b; empieza con lo buscado en Inicio.
 * @property carga circulito, resultados, «No se encontraron anuncios» (RF-15) o sin conexión.
 * @property filtros filtros aplicados (HU-17); la categoría empieza en «Todas las categorías».
 * @property hoja la hoja inferior «Filtros» abierta, o `null` si está cerrada.
 */
data class ResultadosBusquedaUiState(
    val texto: String = "",
    val carga: CargaAnuncios = CargaAnuncios.Cargando,
    val filtros: FiltrosAnuncios = FiltrosAnuncios(),
    val hoja: HojaFiltrosUiState? = null
)

/**
 * ViewModel de la pantalla 03b (HU-15 · Buscar anuncios por título; RF-16, RF-15, RN-14).
 * Lee lo buscado del argumento de la navegación, trae todos los anuncios (más recientes primero,
 * RN-13) y se queda solo con los que tienen el texto en el título, sin distinguir mayúsculas.
 *
 * Desde HU-17 · Filtrar y ordenar el listado (RF-18 a RF-20) también maneja la hoja «Filtros»:
 * aquí la categoría empieza en «Todas las categorías» y, si se elige una, quedan solo los
 * resultados de esa categoría (aprobado por Oscar). Todos los filtros se aplican en la app.
 *
 * `@JvmOverloads` crea también el constructor que solo recibe [SavedStateHandle], que es el que
 * usa Android para crear el ViewModel desde la navegación.
 *
 * @param reloj hora actual en milisegundos, para los filtros de fecha.
 */
class ResultadosBusquedaViewModel @JvmOverloads constructor(
    estadoGuardado: SavedStateHandle,
    private val repositorio: AnunciosRepository = AnunciosRepository(),
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {

    /** Estado interno que solo este ViewModel puede cambiar. */
    private val _estado = MutableStateFlow(
        ResultadosBusquedaUiState(texto = estadoGuardado.get<String>(Rutas.ARG_TEXTO).orEmpty())
    )

    /** Estado de solo lectura que la pantalla observa con collectAsStateWithLifecycle(). */
    val estado: StateFlow<ResultadosBusquedaUiState> = _estado.asStateFlow()

    /** Los anuncios que coinciden con lo buscado, antes de aplicar los filtros; `null` si aún no hay. */
    private var encontrados: List<Anuncio>? = null

    init {
        buscar()
    }

    /** El usuario cambió el texto del buscador de la 03b; se busca de nuevo al tocar la lupa. */
    fun alCambiarTexto(valor: String) = _estado.update { it.copy(texto = valor) }

    /**
     * Trae los anuncios y los filtra por título y por los filtros aplicados. Cualquier fallo se
     * muestra como falta de conexión (RN-18). Con el buscador vacío o solo espacios no hace nada
     * (aprobado por Oscar).
     */
    fun buscar() {
        val texto = _estado.value.texto
        if (Busqueda.normalizar(texto).isEmpty()) return
        _estado.update { it.copy(carga = CargaAnuncios.Cargando) }
        viewModelScope.launch {
            val carga = try {
                val coincidencias = Busqueda.filtrar(repositorio.todosLosAnuncios(), texto)
                encontrados = coincidencias
                cargaDe(Filtrado.aplicar(coincidencias, _estado.value.filtros, reloj()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(ETIQUETA, "No se pudo buscar", e)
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

    // --- Hoja «Filtros» (HU-17 · Filtrar y ordenar el listado) ---

    /** El ícono de filtros: abre la hoja con los filtros que están aplicados. */
    fun abrirFiltros() = _estado.update { it.copy(hoja = HojaFiltrosUiState(it.filtros)) }

    /** Se cerró la hoja sin aplicar: el listado no cambia. */
    fun cerrarFiltros() = _estado.update { it.copy(hoja = null) }

    /** El usuario cambió algo en la hoja; el error del precio se borra al cambiar el borrador. */
    fun cambiarBorrador(borrador: FiltrosAnuncios) =
        _estado.update { actual -> actual.copy(hoja = actual.hoja?.copy(borrador = borrador, errorPrecio = null)) }

    /** «Limpiar» (RF-20): aquí la categoría por defecto es «Todas las categorías». */
    fun limpiarFiltros() = cambiarBorrador(FiltrosAnuncios())

    /**
     * «Aplicar filtros» (RF-18): con el precio mínimo mayor que el máximo muestra el mensaje de
     * la 06b y no cambia nada (RF-19); si no, cierra la hoja y actualiza los resultados.
     */
    fun aplicarFiltros() {
        val hoja = _estado.value.hoja ?: return
        val borrador = hoja.borrador
        val error = Validador.validarRangoPrecio(borrador.precioMinimo, borrador.precioMaximo)
        if (error != null) {
            _estado.update { it.copy(hoja = hoja.copy(errorPrecio = error)) }
            return
        }
        _estado.update { actual ->
            val nuevo = actual.copy(filtros = borrador, hoja = null)
            val lista = encontrados ?: return@update nuevo
            nuevo.copy(carga = cargaDe(Filtrado.aplicar(lista, borrador, reloj())))
        }
    }

    private companion object {
        const val ETIQUETA = "ResultadosBusqueda"
    }
}
