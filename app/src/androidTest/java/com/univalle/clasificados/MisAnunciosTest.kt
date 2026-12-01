package com.univalle.clasificados

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.ui.pantallas.TARJETA_ANUNCIO
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de HU-18 · Ver mis anuncios (RF-28) con la app completa y Firestore real, usando las
 * tres cuentas de prueba de local.properties:
 * - prueba@: autora de los anuncios de prueba de HU-07, HU-08, HU-15 y HU-17;
 * - prueba2@: otra cuenta, con sus propios anuncios o ninguno;
 * - prueba3@: una cuenta que nunca publica (autorizado por Oscar), para el estado vacío 13b.
 *
 * Solo se inicia sesión cuando cambia la cuenta, para no activar el bloqueo de Firebase por
 * demasiados inicios de sesión seguidos (visto en HU-16).
 */
@RunWith(AndroidJUnit4::class)
class MisAnunciosTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private var escenario: ActivityScenario<MainActivity>? = null

    @After
    fun cerrarApp() {
        escenario?.close()
    }

    /**
     * Criterios 1 y 2: prueba@ ve solo sus anuncios, dos por renglón, cada uno con «Editar» y
     * «Eliminar», y «Tienes N anuncios publicados» con N igual a sus anuncios en Firestore.
     */
    @Test
    fun misAnuncios_soloLosMios_conContadorYBotones() {
        val uid = entrar("correoPrueba", "contrasenaPrueba")
        runBlocking {
            AnunciosDePrueba.crear(autorId = uid, correo = correoDe("correoPrueba"))
            AnunciosDePrueba.crearHu15(autorId = uid, correo = correoDe("correoPrueba"))
        }
        val mios = anunciosDe(uid)
        abrirMisAnuncios()
        esperarTexto("Tienes ${mios.size} anuncios publicados")

        // Las tarjetas visibles son anuncios míos, en el orden esperado (más recientes primero).
        val titulos = titulosVisibles()
        assertEquals(mios.map { it.titulo }.take(titulos.size), titulos)

        // Dos por renglón y cada tarjeta con «Editar» y «Eliminar».
        val tarjetas = compose.onAllNodesWithTag(TARJETA_ANUNCIO).fetchSemanticsNodes()
        assertTrue(tarjetas.size >= 2)
        assertEquals(tarjetas[0].boundsInRoot.top, tarjetas[1].boundsInRoot.top, 1f)
        assertTrue(compose.onAllNodesWithText("Editar").fetchSemanticsNodes().size >= tarjetas.size)
        assertTrue(compose.onAllNodesWithText("Eliminar").fetchSemanticsNodes().size >= tarjetas.size)
    }

    /** Criterio 3: una cuenta sin anuncios ve «Aún no has publicado anuncios». */
    @Test
    fun sinAnuncios_muestraMensaje() {
        val uid = entrar("correoPrueba3", "contrasenaPrueba3")
        val suyos = anunciosDe(uid)
        assumeTrue("prueba3@ no debe tener anuncios; tiene: ${suyos.map { it.titulo + " (" + it.categoria + ")" }}", suyos.isEmpty())
        abrirMisAnuncios()
        esperarTexto("Aún no has publicado anuncios")
        assertTrue(compose.onAllNodesWithTag(TARJETA_ANUNCIO).fetchSemanticsNodes().isEmpty())
    }

    /** Criterio 4: prueba2@ ve solo los suyos; ningún anuncio de prueba@ aparece en su pestaña. */
    @Test
    fun otraCuenta_veSoloLosSuyos() {
        val uid = entrar("correoPrueba2", "contrasenaPrueba2")
        val suyos = anunciosDe(uid)
        abrirMisAnuncios()
        if (suyos.isEmpty()) {
            esperarTexto("Aún no has publicado anuncios")
        } else {
            esperarTexto("Tienes ${suyos.size} anuncios publicados")
        }
        // Ninguno de los anuncios de prueba de prueba@ se ve aquí.
        listOf(AnunciosDePrueba.TITULO_HACE_DOS_HORAS, AnunciosDePrueba.TITULO_BICI_DEPORTES, "Auxiliar contable medio tiempo")
            .forEach { assertTrue("$it no es de prueba2@", compose.onAllNodesWithText(it).fetchSemanticsNodes().isEmpty()) }
        titulosVisibles().forEach { titulo -> assertTrue(suyos.any { it.titulo == titulo }) }
    }

    // --- Ayudas ---

    /** Inicia sesión con esa cuenta solo si no es la que ya tiene la sesión; devuelve su uid. */
    private fun entrar(argCorreo: String, argContrasena: String): String = runBlocking {
        val correo = correoDe(argCorreo)
        val contrasena = InstrumentationRegistry.getArguments().getString(argContrasena).orEmpty()
        assumeTrue("Falta la cuenta $argCorreo en local.properties", correo.isNotBlank() && contrasena.isNotBlank())
        val auth = FirebaseAuth.getInstance()
        val actual = auth.currentUser
        if (actual != null && actual.email.equals(correo, ignoreCase = true)) return@runBlocking actual.uid
        auth.signOut()
        auth.signInWithEmailAndPassword(correo, contrasena).await().user!!.uid
    }

    private fun correoDe(arg: String) = InstrumentationRegistry.getArguments().getString(arg).orEmpty()

    /** Los anuncios de ese autor tal como los devuelve la app (más recientes primero). */
    private fun anunciosDe(uid: String): List<Anuncio> = runBlocking { AnunciosRepository().anunciosDeAutor(uid) }

    /** Abre la app y toca la pestaña «Mis anuncios». */
    private fun abrirMisAnuncios() {
        escenario = ActivityScenario.launch(MainActivity::class.java)
        esperarTexto("Ver todas")
        compose.onNode(hasText("Mis anuncios") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("anuncios publicados", substring = true).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Aún no has publicado anuncios").fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Títulos de las tarjetas visibles, en orden. */
    private fun titulosVisibles(): List<String> =
        compose.onAllNodesWithTag(TARJETA_ANUNCIO).fetchSemanticsNodes()
            .map { it.config.getOrNull(SemanticsProperties.Text).orEmpty().first().text }

    private fun esperarTexto(texto: String) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
        }
    }

    companion object {
        @AfterClass
        @JvmStatic
        fun cerrarSesion() = FirebaseAuth.getInstance().signOut()
    }
}
