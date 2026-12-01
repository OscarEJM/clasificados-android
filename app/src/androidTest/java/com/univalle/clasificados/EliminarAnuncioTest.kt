package com.univalle.clasificados

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.univalle.clasificados.data.SesionEnFotos
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.FotoParaSubir
import com.univalle.clasificados.data.repository.FotosRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.ui.componentes.DIALOGO_ELIMINAR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * Pruebas de HU-20 · Eliminar un anuncio (RF-30, RN-16) con la app completa, Firestore y
 * Supabase reales. Antes de cada prueba se publica con prueba2@ un anuncio propio con 2 fotos;
 * los que queden se borran al final con sus fotos (autorizado por Oscar). Se inicia sesión una vez.
 */
@RunWith(AndroidJUnit4::class)
class EliminarAnuncioTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private var escenario: ActivityScenario<MainActivity>? = null
    private lateinit var anuncio: Anuncio

    /** Título propio de esta prueba, para no confundirlo con los anuncios de las otras pruebas. */
    private lateinit var titulo: String

    @Before
    fun publicarAnuncioDePrueba() = runBlocking {
        val repositorio = AnunciosRepository()
        val id = repositorio.nuevoId()
        titulo = "$TITULO ${creados.size + 1}"
        val fotos = FotosRepository().subirFotosAnuncio(uid, id, listOf(foto(Color.MAGENTA), foto(Color.CYAN)))
        repositorio.crear(
            id,
            Anuncio(
                autorId = uid,
                categoria = Categoria.ELECTRONICA.id,
                titulo = titulo,
                tituloMinusculas = titulo.lowercase(),
                descripcion = "Anuncio creado por la prueba automática de HU-20; se borra al terminar.",
                precio = 85_000,
                fotos = fotos,
                ciudad = "Cali",
                correo = correo
            )
        )
        creados += id
        anuncio = repositorio.anuncio(id)!!
    }

    @After
    fun cerrarApp() {
        escenario?.close()
    }

    /** Criterio 1: «Eliminar» abre «¿Eliminar anuncio?» con el nombre del anuncio, «Cancelar» y «Eliminar». */
    @Test
    fun eliminar_abreElDialogo() {
        abrirDialogo()
        esperarTexto("¿Eliminar anuncio?")
        esperarTexto("\"$titulo\"", substring = true)
        assertTrue(compose.onAllNodes(dentroDelDialogo("Cancelar")).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodes(dentroDelDialogo("Eliminar")).fetchSemanticsNodes().isNotEmpty())
    }

    /** Criterio 2: «Cancelar» cierra el diálogo y el anuncio sigue, en la lista y en Firestore. */
    @Test
    fun cancelar_elAnuncioSigue() {
        abrirDialogo()
        compose.onAllNodes(dentroDelDialogo("Cancelar"))[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(DIALOGO_ELIMINAR).fetchSemanticsNodes().isEmpty() }
        esperarTexto(titulo)
        assertNotNull(runBlocking { AnunciosRepository().anuncio(anuncio.id) })
    }

    /**
     * Criterios 3 y 4: «Eliminar» borra el anuncio: desaparece de Mis anuncios (y el contador baja),
     * de su categoría y de Firestore para todos, y sus fotos ya no existen en Supabase.
     */
    @Test
    fun eliminar_borraElAnuncioYSusFotos() {
        val antes = runBlocking { AnunciosRepository().anunciosDeAutor(uid).size }
        abrirDialogo()
        compose.onAllNodes(dentroDelDialogo("Eliminar"))[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(60_000) { compose.onAllNodesWithTag(DIALOGO_ELIMINAR).fetchSemanticsNodes().isEmpty() }

        // Mis anuncios: ya no está y el contador bajó (o se ve el estado vacío si era el único).
        compose.waitUntil(10_000) { compose.onAllNodesWithText(titulo).fetchSemanticsNodes().isEmpty() }
        if (antes > 1) {
            esperarTexto("Tienes ${antes - 1} anuncios publicados")
        } else {
            esperarTexto("Aún no has publicado anuncios")
        }

        // Firestore y su categoría: ya no existe para nadie.
        assertNull(runBlocking { AnunciosRepository().anuncio(anuncio.id) })
        val enCategoria = runBlocking { AnunciosRepository().anunciosDeCategoria(Categoria.ELECTRONICA.id) }
        assertTrue(enCategoria.none { it.id == anuncio.id })

        // Supabase: la carpeta quedó vacía y las fotos no se pueden pedir (sin la caché de 1 hora).
        assertEquals(emptyList<String>(), runBlocking { FotosRepository().rutasDeCarpeta(uid, anuncio.id) })
        anuncio.fotos.forEach { assertNotEquals(200, codigo("$it?sin-cache=${System.nanoTime()}")) }
    }

    // --- Ayudas ---

    /** Abre la app, va a «Mis anuncios» y toca «Eliminar» en el anuncio de prueba (el más reciente). */
    private fun abrirDialogo() {
        escenario = ActivityScenario.launch(MainActivity::class.java)
        esperarTexto("Ver todas")
        compose.onAllNodes(hasText("Mis anuncios") and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        esperarTexto(titulo)
        compose.onAllNodes(hasText("Eliminar") and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(DIALOGO_ELIMINAR).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Un botón con ese texto que está dentro del diálogo (no el de la tarjeta). */
    private fun dentroDelDialogo(texto: String) =
        hasText(texto) and hasClickAction() and hasAnyAncestor(hasTestTag(DIALOGO_ELIMINAR))

    private fun esperarTexto(texto: String, substring: Boolean = false) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(texto, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Código HTTP al pedir la foto con la sesión del usuario (bucket privado, HU-16). */
    private fun codigo(enlace: String): Int = runBlocking {
        withContext(Dispatchers.IO) {
            OkHttpClient.Builder().addInterceptor(SesionEnFotos()).build()
                .newCall(Request.Builder().url(enlace).build()).execute().use { it.code }
        }
    }

    /** Foto JPG de un color para el anuncio de prueba. */
    private fun foto(color: Int): FotoParaSubir {
        val mapa = Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        val bytes = ByteArrayOutputStream().also { mapa.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        return FotoParaSubir(bytes, "image/jpeg")
    }

    companion object {
        private const val TITULO = "Prueba HU-20 lámpara de escritorio"
        private lateinit var uid: String
        private lateinit var correo: String

        /** Anuncios publicados por las pruebas; los que sigan existiendo se borran al final. */
        private val creados = mutableListOf<String>()

        @BeforeClass
        @JvmStatic
        fun iniciarSesion() = runBlocking {
            val argumentos = InstrumentationRegistry.getArguments()
            correo = argumentos.getString("correoPrueba2").orEmpty()
            val contrasena = argumentos.getString("contrasenaPrueba2").orEmpty()
            assumeTrue("Falta la cuenta prueba2 en local.properties", correo.isNotBlank() && contrasena.isNotBlank())
            uid = FirebaseAuth.getInstance().signInWithEmailAndPassword(correo, contrasena).await().user!!.uid
        }

        /** Borra los anuncios de prueba que queden y todas sus fotos (autorizado por Oscar). */
        @AfterClass
        @JvmStatic
        fun limpiar() = runBlocking {
            val documentos = FirebaseFirestore.getInstance().collection(AnunciosRepository.COLECCION_ANUNCIOS)
            creados.forEach { id ->
                runCatching { FotosRepository().borrarFotosAnuncio(uid, id, 10) }
                runCatching {
                    if (documentos.document(id).get().await().exists()) documentos.document(id).delete().await()
                }
            }
            FirebaseAuth.getInstance().signOut()
        }
    }
}
