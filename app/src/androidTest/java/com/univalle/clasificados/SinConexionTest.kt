package com.univalle.clasificados

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.univalle.clasificados.data.Avisos
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.FotoParaSubir
import com.univalle.clasificados.data.repository.FotosRepository
import com.univalle.clasificados.data.repository.GaleriaRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.model.Ciudad
import com.univalle.clasificados.ui.componentes.AVISO_ABAJO
import com.univalle.clasificados.ui.componentes.DIALOGO_ELIMINAR
import com.univalle.clasificados.ui.pantallas.TARJETA_ANUNCIO
import com.univalle.clasificados.util.Validador
import com.univalle.clasificados.viewmodel.PublicarViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * Pruebas de HU-21 · Avisar cuando no hay conexión (RF-34, RN-18) con la app completa: se corta el
 * internet **solo del emulador** con el modo avión (autorizado por Oscar) y se revisa que salga el
 * aviso de abajo de la pantalla 05c y que la acción no se haga; al volver el internet, la misma
 * acción funciona. Se inicia sesión una sola vez con prueba2@ y se usa un anuncio de prueba suyo
 * que se borra al final con su foto. Iniciar sesión y registrarse están en [SinConexionCuentaTest].
 */
@RunWith(AndroidJUnit4::class)
class SinConexionTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val aplicacion: Application = ApplicationProvider.getApplicationContext()
    private var escenario: ActivityScenario<MainActivity>? = null

    /** Siempre se devuelve el internet al emulador, pase lo que pase en la prueba. */
    @After
    fun devolverInternet() {
        ModoAvion.desactivar()
        escenario?.close()
    }

    /** Criterios 1 y 3: sin internet, abrir una categoría muestra el aviso; con internet, carga. */
    @Test
    fun categoria_sinInternet_avisa_yAlVolverCarga() {
        abrirApp()
        ModoAvion.activar()
        tocar(Categoria.EMPLEOS.nombre)
        esperarAviso()
        assertTrue(compose.onAllNodesWithTag(TARJETA_ANUNCIO).fetchSemanticsNodes().isEmpty())

        ModoAvion.desactivar()
        androidx.test.espresso.Espresso.pressBack()
        tocar(Categoria.EMPLEOS.nombre)
        esperarTexto("anuncios encontrados", substring = true)
    }

    /** Criterios 2 y 3: publicar sin internet avisa y no crea nada; con internet sí publica. */
    @Test
    fun publicar_sinInternet_noPublica_yAlVolverPublica() {
        val titulo = "Prueba HU-21 publicada sin internet"
        abrirApp()
        lateinit var viewModel: PublicarViewModel
        escenario!!.onActivity { viewModel = ViewModelProvider(it)[PublicarViewModel::class.java] }
        viewModel.apply {
            elegirCategoria(Categoria.DEPORTES)
            alCambiarTitulo(titulo)
            alCambiarDescripcion("Anuncio de la prueba automática de HU-21; se borra al terminar.")
            alCambiarPrecio("10000")
            continuar()
            continuar()
            agregarFotos(listOf(fotoEnGaleria()))
        }
        esperar(30_000) { viewModel.estado.value.borrador.fotos.size == 1 }
        viewModel.continuar()
        viewModel.elegirCiudad(Ciudad.TULUA)
        tocar("Publicar")
        esperarTexto("Ubicación y contacto")

        ModoAvion.activar()
        tocar("Publicar anuncio")
        esperarAviso()
        esperarTexto("Ubicación y contacto") // Sigue en el paso 4 con los datos.

        ModoAvion.desactivar()
        assertTrue("Sin internet no se debió crear nada", anunciosConTitulo(titulo).isEmpty())
        tocar("Publicar anuncio")
        esperarTexto("¡Anuncio publicado correctamente!", espera = 60_000)
        val publicados = anunciosConTitulo(titulo)
        assertEquals(1, publicados.size)
        creados += publicados.single().id
    }

    /** Criterio 2: eliminar sin internet avisa, cierra el diálogo y el anuncio sigue. */
    @Test
    fun eliminar_sinInternet_noBorra() {
        abrirMisAnuncios()
        ModoAvion.activar()
        tocarEnMiAnuncio("Eliminar")
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(DIALOGO_ELIMINAR).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText("Eliminar") and hasClickAction() and hasAnyAncestor(hasTestTag(DIALOGO_ELIMINAR)))[0]
            .performSemanticsAction(SemanticsActions.OnClick)
        esperarAviso()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(DIALOGO_ELIMINAR).fetchSemanticsNodes().isEmpty() }
        ModoAvion.desactivar()
        assertNotNull("El anuncio debe seguir", runBlocking { AnunciosRepository().anuncio(idAnuncio) })
    }

    /** Criterio 2: guardar cambios sin internet avisa y se queda en el paso 4 sin cambiar el anuncio. */
    @Test
    fun editar_sinInternet_noGuarda() {
        abrirMisAnuncios()
        tocarEnMiAnuncio("Editar")
        esperarTexto("Editar anuncio")
        repeat(3) { tocar("Continuar") }
        esperarTexto("Guardar cambios")
        ModoAvion.activar()
        tocar("Guardar cambios")
        esperarAviso()
        esperarTexto("Ubicación y contacto")
        ModoAvion.desactivar()
        assertEquals(TITULO, runBlocking { AnunciosRepository().anuncio(idAnuncio)!!.titulo })
    }

    // --- Ayudas ---

    private fun abrirApp() {
        escenario = ActivityScenario.launch(MainActivity::class.java)
        esperarTexto("Ver todas")
    }

    private fun abrirMisAnuncios() {
        abrirApp()
        compose.onAllNodes(hasText("Mis anuncios") and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        esperarTexto(TITULO)
    }

    /** Toca «Editar» o «Eliminar» debajo de la tarjeta del anuncio de prueba. */
    private fun tocarEnMiAnuncio(boton: String) {
        val titulos = compose.onAllNodesWithTag(TARJETA_ANUNCIO).fetchSemanticsNodes()
            .map { it.config.getOrNull(SemanticsProperties.Text).orEmpty().first().text }
        val indice = titulos.indexOf(TITULO)
        assertTrue("El anuncio de prueba debe verse", indice >= 0)
        compose.onAllNodes(hasText(boton) and hasClickAction())[indice].performSemanticsAction(SemanticsActions.OnClick)
    }

    /** El aviso de abajo (05c) con el mensaje exacto de RN-18. */
    private fun esperarAviso() {
        compose.waitUntil(15_000) { compose.onAllNodesWithTag(AVISO_ABAJO).fetchSemanticsNodes().isNotEmpty() }
        esperarTexto(Avisos.SIN_CONEXION)
    }

    private fun tocar(texto: String) {
        compose.waitUntil(15_000) { compose.onAllNodes(hasText(texto) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(texto) and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun esperarTexto(texto: String, substring: Boolean = false, espera: Long = 15_000) {
        compose.waitUntil(timeoutMillis = espera) {
            compose.onAllNodesWithText(texto, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun esperar(tiempo: Long, condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + tiempo
        while (!condicion()) {
            check(System.currentTimeMillis() < limite) { "Se acabó el tiempo de espera" }
            Thread.sleep(100)
        }
    }

    private fun anunciosConTitulo(titulo: String): List<Anuncio> = runBlocking {
        AnunciosRepository().anunciosDeAutor(uid).filter { it.titulo == titulo }
    }

    /** Foto JPG en la galería del emulador, lista para elegirla (se borra al final de la prueba). */
    private fun fotoEnGaleria(): Uri {
        val valores = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "prueba_hu21_${System.nanoTime()}")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PruebasClasificados")
        }
        val resolver = aplicacion.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores)!!
        resolver.openOutputStream(uri)!!.use { it.write(jpg(Color.YELLOW)) }
        val galeria = GaleriaRepository(resolver)
        esperar(10_000) { galeria.info(uri).let { Validador.esFotoValida(it.tipo, it.tamanoBytes) } }
        fotosGaleria += uri
        return uri
    }

    companion object {
        private const val TITULO = "Prueba HU-21 silla de oficina"
        private lateinit var uid: String
        private lateinit var idAnuncio: String

        /** Anuncios de prueba para borrar al final con sus fotos. */
        private val creados = mutableListOf<String>()
        private val fotosGaleria = mutableListOf<Uri>()

        private fun jpg(color: Int): ByteArray {
            val mapa = Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
            return ByteArrayOutputStream().also { mapa.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        }

        /** Inicia sesión una vez con prueba2@ y publica el anuncio de prueba (con internet). */
        @BeforeClass
        @JvmStatic
        fun preparar() = runBlocking {
            ModoAvion.desactivar()
            val argumentos = InstrumentationRegistry.getArguments()
            val correo = argumentos.getString("correoPrueba2").orEmpty()
            val contrasena = argumentos.getString("contrasenaPrueba2").orEmpty()
            assumeTrue("Falta la cuenta prueba2 en local.properties", correo.isNotBlank() && contrasena.isNotBlank())
            uid = FirebaseAuth.getInstance().signInWithEmailAndPassword(correo, contrasena).await().user!!.uid
            val repositorio = AnunciosRepository()
            idAnuncio = repositorio.nuevoId()
            val fotos = FotosRepository().subirFotosAnuncio(uid, idAnuncio, listOf(FotoParaSubir(jpg(Color.GRAY), "image/jpeg")))
            repositorio.crear(
                idAnuncio,
                Anuncio(
                    autorId = uid,
                    categoria = Categoria.MODA.id,
                    titulo = TITULO,
                    tituloMinusculas = TITULO.lowercase(),
                    descripcion = "Anuncio de la prueba automática de HU-21; se borra al terminar.",
                    precio = 150_000,
                    fotos = fotos,
                    ciudad = "Pereira",
                    correo = correo
                )
            )
            creados += idAnuncio
        }

        /** Devuelve el internet, borra los anuncios de prueba con sus fotos y cierra la sesión. */
        @AfterClass
        @JvmStatic
        fun limpiar() = runBlocking {
            ModoAvion.desactivar()
            val documentos = FirebaseFirestore.getInstance().collection(AnunciosRepository.COLECCION_ANUNCIOS)
            creados.forEach { id ->
                runCatching { FotosRepository().borrarFotosAnuncio(uid, id, 10) }
                runCatching { if (documentos.document(id).get().await().exists()) documentos.document(id).delete().await() }
            }
            val resolver = ApplicationProvider.getApplicationContext<Application>().contentResolver
            fotosGaleria.forEach { runCatching { resolver.delete(it, null, null) } }
            FirebaseAuth.getInstance().signOut()
        }
    }
}
