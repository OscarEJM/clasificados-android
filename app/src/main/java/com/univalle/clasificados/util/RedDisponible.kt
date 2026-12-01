package com.univalle.clasificados.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.IOException

/**
 * Error que lanzan los repositorios cuando no hay internet, antes de intentar la operación en la
 * nube (HU-21 · Avisar cuando no hay conexión; RF-34, RN-18). Los ViewModels lo traducen al
 * mensaje «Sin conexión a internet. Verifica tu conexión e intenta de nuevo.».
 */
class SinConexion : IOException("Sin conexión a internet")

/**
 * Pregunta a Android si el teléfono tiene internet (HU-21; RF-34). Usa ConnectivityManager y
 * revisa que la red activa tenga la capacidad «internet» (`NET_CAPABILITY_INTERNET`). Necesita el
 * permiso normal ACCESS_NETWORK_STATE, que no muestra ninguna ventana al usuario.
 *
 * Se prepara una sola vez al abrir la app ([iniciar], en `ClasificadosApp`). Si no se preparó
 * (por ejemplo en una prueba sin Android), supone que sí hay internet y deja que la operación
 * decida.
 */
object RedDisponible {

    private var conectividad: ConnectivityManager? = null

    /** Guarda el servicio de conectividad de Android. Se llama al abrir la app. */
    fun iniciar(contexto: Context) {
        conectividad = contexto.applicationContext.getSystemService(ConnectivityManager::class.java)
    }

    /** `true` si la red activa tiene internet. */
    fun hayInternet(): Boolean {
        val gestor = conectividad ?: return true
        val red = gestor.activeNetwork ?: return false
        return gestor.getNetworkCapabilities(red)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    /** Lanza [SinConexion] si no hay internet; los repositorios lo llaman antes de cada operación en la nube. */
    fun exigir() {
        if (!hayInternet()) throw SinConexion()
    }
}
