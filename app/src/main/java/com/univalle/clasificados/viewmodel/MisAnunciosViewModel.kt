package com.univalle.clasificados.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla 13 · Mis anuncios.
 * @property carga circulito, los anuncios del usuario («Tienes N anuncios publicados»), la 13b
 * «Aún no has publicado anuncios» o el mensaje de RN-18.
 */
data class MisAnunciosUiState(
    val carga: CargaAnuncios = CargaAnuncios.Cargando
)

/**
 * ViewModel de la pestaña Mis anuncios (HU-18 · Ver mis anuncios; RF-28). Pide a
 * [AnunciosRepository] solo los anuncios cuyo autor es el usuario con sesión (RN-05, RN-06),
 * del más reciente al más antiguo (RN-13).
 *
 * La pantalla llama a [cargar] cada vez que se abre la pestaña, así se ve de una vez el anuncio
 * recién publicado (aprobado por Oscar).
 */
class MisAnunciosViewModel(
    private val autenticacion: AuthRepository = AuthRepository(),
    private val repositorio: AnunciosRepository = AnunciosRepository()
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

    private companion object {
        const val ETIQUETA = "MisAnuncios"
    }
}
