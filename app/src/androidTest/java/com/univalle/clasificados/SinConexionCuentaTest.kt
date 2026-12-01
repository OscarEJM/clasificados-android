package com.univalle.clasificados

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.auth.FirebaseAuth
import com.univalle.clasificados.data.Avisos
import com.univalle.clasificados.ui.componentes.AVISO_ABAJO
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de HU-21 · Avisar cuando no hay conexión (RF-34, RN-18) en Inicio de sesión y Registro:
 * sin sesión y con el emulador en modo avión (autorizado por Oscar), tocar «Iniciar sesión» o
 * «Crear cuenta» muestra el aviso de abajo y no se intenta nada. Con internet, la misma acción
 * vuelve a funcionar: Firebase responde «Correo o contraseña incorrectos» a una cuenta inventada.
 * No se usa ninguna cuenta real ni se crea ninguna.
 */
@RunWith(AndroidJUnit4::class)
class SinConexionCuentaTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private var escenario: ActivityScenario<MainActivity>? = null

    @Before
    fun sinSesion() {
        FirebaseAuth.getInstance().signOut()
        escenario = ActivityScenario.launch(MainActivity::class.java)
        esperarTexto("Iniciar sesión")
    }

    /** Siempre se devuelve el internet al emulador. */
    @After
    fun devolverInternet() {
        ModoAvion.desactivar()
        escenario?.close()
    }

    /** Criterios 2 y 3: iniciar sesión sin internet avisa; con internet, Firebase sí responde. */
    @Test
    fun iniciarSesion_sinInternet_avisa_yAlVolverResponde() {
        val campos = compose.onAllNodes(hasSetTextAction())
        campos[0].performTextReplacement("nadie.hu21@clasificados.com")
        campos[1].performTextReplacement("123456")
        ModoAvion.activar()
        tocar("Iniciar sesión")
        esperarAviso()
        esperarTexto("Iniciar sesión") // Sigue en la pantalla: no entró.

        ModoAvion.desactivar()
        tocar("Iniciar sesión")
        esperarTexto("Correo o contraseña incorrectos", espera = 30_000)
    }

    /** Criterio 2: registrarse sin internet avisa y no crea la cuenta. */
    @Test
    fun registro_sinInternet_avisa() {
        tocar("Regístrate")
        esperarTexto("Crear cuenta")
        val campos = compose.onAllNodes(hasSetTextAction())
        campos[0].performTextReplacement("Prueba Sin Conexión")
        campos[1].performTextReplacement("nadie.hu21@clasificados.com")
        campos[3].performTextReplacement("123456")
        campos[4].performTextReplacement("123456")
        ModoAvion.activar()
        tocar("Crear cuenta")
        esperarAviso()
        esperarTexto("Crear cuenta") // Sigue en Registro: no se creó la cuenta.
        assert(FirebaseAuth.getInstance().currentUser == null)
    }

    private fun esperarAviso() {
        compose.waitUntil(15_000) { compose.onAllNodesWithTag(AVISO_ABAJO).fetchSemanticsNodes().isNotEmpty() }
        esperarTexto(Avisos.SIN_CONEXION)
    }

    private fun tocar(texto: String) {
        compose.waitUntil(15_000) { compose.onAllNodes(hasText(texto) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(texto) and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun esperarTexto(texto: String, espera: Long = 15_000) {
        compose.waitUntil(timeoutMillis = espera) { compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
    }
}
