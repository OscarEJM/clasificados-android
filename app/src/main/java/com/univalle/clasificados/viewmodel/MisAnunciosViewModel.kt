package com.univalle.clasificados.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.AuthRepository
import com.univalle.clasificados.data.repository.FotosRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.util.EnlacesFotos
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Estado de la pantalla 13 · Mis anuncios.
 * @property carga circulito, los anuncios del usuario («Tienes N anuncios publicados»), la 13b
 * «Aún no has publicado anuncios» o el mensaje de RN-18.
 * @property porEliminar el anuncio del diálogo «¿Eliminar anuncio?» (pantalla 15, HU-20), o
 * `null` si el diálogo está cerrado.
 * @property eliminando `true` mientras se borra: el botón «Eliminar» muestra el circulito.
 * @property errorEliminar mensaje dentro del diálogo si el borrado falló, o `null`.
 */
data class MisAnunciosUiState(
    val carga: CargaAnuncios = CargaAnuncios.Cargando,
    val porEliminar: Anuncio? = null,
    val eliminando: Boolean = false,
    val errorEliminar: String? = null
)

/**
 * ViewModel de la pestaña Mis anuncios (HU-18 · Ver mis anuncios; RF-28). Pide a
 * [AnunciosRepository] solo los anuncios cuyo autor es el usuario con sesión (RN-05, RN-06),
 * del más reciente al más antiguo (RN-13).
 *
 * La pantalla llama a [cargar] cada vez que se abre la pestaña, así se ve de una vez el anuncio
 * recién publicado (aprobado por Oscar).
 *
 * Desde HU-20 · Eliminar un anuncio (RF-30, RN-16) también maneja el diálogo de confirmación y
 * el borrado del anuncio con sus fotos.
 */
class MisAnunciosViewModel(
    private val autenticacion: AuthRepository = AuthRepository(),
    private val repositorio: AnunciosRepository = AnunciosRepository(),
    private val fotos: FotosRepository = FotosRepository()
) : ViewModel() {

    /** Estado interno que solo este ViewModel puede cambiar. */
    private val _estado = MutableStateFlow(MisAnunciosUiState())

    /** Estado de solo lectura que la pantalla observa con collectAsStateWithLifecycle(). */
    val estado: StateFlow<MisAnunciosUiState> = _estado.asStateFlow()

    /**
     * Pide los anuncios del usuario con sesión. Sin sesión no hay nada que mostrar (la navegación
     * lleva a Inicio de sesión, RF-09). Cualquier fallo se muestra como falta de conexión (RN-18).
     */
    fun cargar() {
        val uid = autenticacion.uid() ?: return
        _estado.update { it.copy(carga = CargaAnuncios.Cargando) }
        viewModelScope.launch {
            val carga = try {
                cargaDe(repositorio.anunciosDeAutor(uid))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(ETIQUETA, "No se pudieron cargar mis anuncios", e)
                CargaAnuncios.Error
            }
            _estado.update { it.copy(carga = carga) }
        }
    }

    // --- Eliminar (HU-20 · Eliminar un anuncio) ---

    /** «Eliminar» en una tarjeta: abre el diálogo «¿Eliminar anuncio?» con ese anuncio. */
    fun pedirEliminar(anuncio: Anuncio) =
        _estado.update { it.copy(porEliminar = anuncio, errorEliminar = null) }

    /** «Cancelar» (o tocar fuera del diálogo): se cierra sin cambios. Mientras borra no se puede. */
    fun cancelarEliminar() = _estado.update {
        if (it.eliminando) it else it.copy(porEliminar = null, errorEliminar = null)
    }

    /**
     * «Eliminar» en el diálogo (RF-30, RN-16), en este orden para que las fotos también se borren
     * (aprobado por Oscar):
     * 1. busca las fotos en la carpeta del anuncio en Supabase; si no hay conexión, no se borra nada;
     * 2. borra el anuncio de Firestore, así deja de verse para todos de una vez;
     * 3. borra toda la carpeta de fotos, con hasta 3 intentos.
     *
     * Si el paso 1 o el 2 fallan, el diálogo sigue abierto con el mensaje de RN-18 sin internet o
     * [ERROR_ELIMINAR] en otro caso. Al terminar, el anuncio sale de la lista y el contador baja.
     */
    fun confirmarEliminar() {
        val anuncio = _estado.value.porEliminar ?: return
        if (_estado.value.eliminando) return
        _estado.update { it.copy(eliminando = true, errorEliminar = null) }
        viewModelScope.launch {
            val rutas = try {
                val enCarpeta = fotos.rutasDeCarpeta(anuncio.autorId, anuncio.id)
                repositorio.borrar(anuncio.id)
                (enCarpeta + anuncio.fotos.mapNotNull(EnlacesFotos::ruta)).distinct()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(ETIQUETA, "No se pudo eliminar el anuncio ${anuncio.id}", e)
                _estado.update { it.copy(eliminando = false, errorEliminar = mensajeDeError(e)) }
                return@launch
            }
            if (!fotos.borrarConReintentos(rutas)) {
                Log.e(ETIQUETA, "El anuncio ${anuncio.id} se borró pero sus fotos no: $rutas")
            }
            _estado.update { actual ->
                val restantes = (actual.carga as? CargaAnuncios.ConResultados)?.anuncios.orEmpty()
                    .filter { it.id != anuncio.id }
                actual.copy(carga = cargaDe(restantes), porEliminar = null, eliminando = false)
            }
        }
    }

    /** Mensaje de RN-18 si el fallo fue por falta de internet; si no, [ERROR_ELIMINAR]. */
    private fun mensajeDeError(e: Exception): String {
        val sinInternet = e is HttpRequestException ||
            e is FirebaseNetworkException ||
            (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE) ||
            e is IOException
        return if (sinInternet) PublicarViewModel.SIN_CONEXION else ERROR_ELIMINAR
    }

    companion object {
        /** Mensaje cuando eliminar falla por otra razón (aprobado por Oscar el 30/11/2026). */
        const val ERROR_ELIMINAR = "No se pudo eliminar el anuncio. Intenta de nuevo."

        private const val ETIQUETA = "MisAnuncios"
    }
}
