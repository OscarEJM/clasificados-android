package com.univalle.clasificados.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.univalle.clasificados.data.Avisos
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.AuthRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.util.primerNombre
import com.univalle.clasificados.util.recientes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lo que muestra la sección «Anuncios recientes» de Inicio (HU-25 · Ver anuncios recientes en
 * Inicio, RF-35).
 */
sealed interface EstadoRecientes {
    /** Se están pidiendo los anuncios a Firestore: circulito azul en el lugar de la sección. */
    data object Cargando : EstadoRecientes

    /** Los anuncios más recientes, del más nuevo al más antiguo (como máximo 10). */
    data class ConAnuncios(val anuncios: List<Anuncio>) : EstadoRecientes

    /** No hay anuncios publicados: «No se encontraron anuncios» (RF-15). */
    data object Vacio : EstadoRecientes

    /**
     * Sin internet u otro fallo (HU-21 · RF-34): la sección queda vacía y, sin internet, sale el
     * aviso de abajo. Al volver a abrir Inicio se piden otra vez.
     */
    data object SinConexion : EstadoRecientes
}

/**
 * Estado de la pantalla 03 · Inicio.
 * @property textoBusqueda lo escrito en el buscador; al tocar la lupa del teclado se buscan los
 * anuncios por título en la pantalla 03b (HU-15).
 * @property categorias las 5 categorías principales que se muestran antes de «Más categorías».
 * @property primerNombre primer nombre de la cuenta para el saludo «Hola, <primer nombre>»; vacío
 * mientras carga, si la cuenta no tiene nombre o si no se pudo traer: el saludo dice «Hola» (HU-24).
 * @property recientes estado de la sección «Anuncios recientes» (HU-25).
 */
data class InicioUiState(
    val textoBusqueda: String = "",
    val categorias: List<Categoria> = Categoria.PRINCIPALES,
    val primerNombre: String = "",
    val recientes: EstadoRecientes = EstadoRecientes.Cargando
)

/**
 * ViewModel de la pantalla 03 · Inicio (HU-06 · Explorar categorías, RF-10).
 * Expone el estado en un [StateFlow] que la pantalla lee con collectAsStateWithLifecycle().
 *
 * Desde HU-24 · Nuevo encabezado y mosaico de categorías en Inicio (RF-10, RF-33) también lee el
 * nombre del perfil (`usuarios/{uid}`, el mismo de Ajustes) cada vez que cambia la cuenta. Si no hay
 * internet o falla, el saludo se queda en «Hola» sin aviso de «Sin conexión», porque en Inicio el
 * usuario no hizo ninguna acción; al volver a Inicio se intenta otra vez ([reintentarSiFallo]).
 * (Aprobado por Oscar el 13/12/2026.)
 *
 * Desde HU-25 · Ver anuncios recientes en Inicio (RF-35, RF-13, RF-34) carga los 10 anuncios más
 * recientes de todas las categorías cada vez que se abre Inicio ([cargarRecientes]), así un anuncio
 * recién publicado aparece primero al volver.
 *
 * @param repositorio cuenta y perfil del usuario; las pruebas pueden pasar otro.
 * @param anuncios anuncios en la nube; las pruebas pueden pasar otro.
 */
class InicioViewModel(
    private val repositorio: AuthRepository = AuthRepository(),
    private val anuncios: AnunciosRepository = AnunciosRepository()
) : ViewModel() {
    /** Estado interno que solo este ViewModel puede cambiar. */
    private val _estado = MutableStateFlow(InicioUiState())

    /** Estado de solo lectura que la pantalla observa con collectAsStateWithLifecycle(). */
    val estado: StateFlow<InicioUiState> = _estado.asStateFlow()

    /** `true` si el último intento de leer el nombre falló (sin internet u otro error). */
    private var fallo = false

    init {
        viewModelScope.launch {
            // collectLatest: si la cuenta cambia mientras se lee la anterior, esa lectura se descarta.
            repositorio.uidActual.distinctUntilChanged().collectLatest { uid ->
                _estado.update { it.copy(primerNombre = "") }
                if (uid != null) cargarNombre(uid)
            }
        }
    }

    /** El usuario escribió en el buscador: se guarda el texto; la búsqueda se abre con la lupa del teclado. */
    fun alCambiarBusqueda(valor: String) = _estado.update { it.copy(textoBusqueda = valor) }

    /** Al volver a Inicio: si el nombre no se pudo traer, se pide otra vez (HU-24). */
    fun reintentarSiFallo() {
        val uid = repositorio.uid() ?: return
        if (fallo) viewModelScope.launch { cargarNombre(uid) }
    }

    /**
     * Pide a la nube los anuncios más recientes (HU-25). Si ya había anuncios en pantalla se
     * quedan mientras llegan los nuevos, para que la sección no parpadee al volver a Inicio.
     */
    fun cargarRecientes() {
        if (_estado.value.recientes !is EstadoRecientes.ConAnuncios) {
            _estado.update { it.copy(recientes = EstadoRecientes.Cargando) }
        }
        viewModelScope.launch {
            val nuevo = try {
                val lista = recientes(anuncios.anunciosRecientes())
                if (lista.isEmpty()) EstadoRecientes.Vacio else EstadoRecientes.ConAnuncios(lista)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(ETIQUETA, "No se pudieron cargar los anuncios recientes", e)
                if (Avisos.esSinConexion(e)) Avisos.sinConexion() // HU-21: aviso de abajo (05c).
                EstadoRecientes.SinConexion
            }
            _estado.update { it.copy(recientes = nuevo) }
        }
    }

    /** Lee el nombre de la cuenta [uid] y guarda su primera palabra para el saludo. */
    private suspend fun cargarNombre(uid: String) {
        try {
            val nombre = repositorio.perfil(uid)?.nombre
            fallo = false
            _estado.update { it.copy(primerNombre = primerNombre(nombre)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(ETIQUETA, "No se pudo leer el nombre para el saludo", e)
            fallo = true
        }
    }

    private companion object {
        const val ETIQUETA = "Inicio"
    }
}
