package com.univalle.clasificados

import androidx.test.platform.app.InstrumentationRegistry
import com.univalle.clasificados.util.RedDisponible

/**
 * Corta y devuelve el internet **solo del emulador** con el modo avión, para las pruebas de HU-21 ·
 * Avisar cuando no hay conexión (autorizado por Oscar). El computador no se ve afectado.
 */
object ModoAvion {

    /** Activa el modo avión y espera a que la app vea que no hay internet. */
    fun activar() {
        comando("cmd connectivity airplane-mode enable")
        esperar(20_000) { !RedDisponible.hayInternet() }
    }

    /** Quita el modo avión y espera a que vuelva el internet. Las pruebas lo llaman siempre al final. */
    fun desactivar() {
        comando("cmd connectivity airplane-mode disable")
        esperar(30_000) { RedDisponible.hayInternet() }
    }

    private fun comando(texto: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(texto).close()
    }

    private fun esperar(tiempo: Long, condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + tiempo
        while (!condicion() && System.currentTimeMillis() < limite) Thread.sleep(200)
    }
}
