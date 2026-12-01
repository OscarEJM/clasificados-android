package com.univalle.clasificados.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Aviso de abajo de toda la app (pantalla 05c de Figma; HU-21 · Avisar cuando no hay conexión;
 * RF-34, RN-18). Cualquier ViewModel pide mostrarlo con [sinConexion] y la carcasa de la app
 * (`NavegacionApp`) lo muestra encima del botón Publicar, o abajo en las pantallas sin barra.
 */
object Avisos {

    /** Mensaje exacto de RN-18 (sección 1.5). */
    const val SIN_CONEXION = "Sin conexión a internet. Verifica tu conexión e intenta de nuevo."

    private val _avisos = MutableSharedFlow<String>(extraBufferCapacity = 1)

    /** Avisos por mostrar; la carcasa de la app los escucha. */
    val avisos: SharedFlow<String> = _avisos.asSharedFlow()

    /** Pide mostrar «Sin conexión a internet. Verifica tu conexión e intenta de nuevo.». */
    fun sinConexion() {
        _avisos.tryEmit(SIN_CONEXION)
    }

    /**
     * `true` si el error fue por falta de internet: la revisión previa de HU-21, o que la conexión
     * se cayó durante la operación (Firebase, Firestore sin servidor o Supabase sin respuesta).
     */
    fun esSinConexion(e: Throwable): Boolean =
        e is HttpRequestException ||
            e is FirebaseNetworkException ||
            (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE) ||
            (e is IOException && e !is FileNotFoundException)
}
