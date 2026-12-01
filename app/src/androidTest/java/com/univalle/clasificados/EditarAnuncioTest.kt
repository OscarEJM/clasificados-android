package com.univalle.clasificados

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.univalle.clasificados.data.SesionEnFotos
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.data.repository.FotoParaSubir
import com.univalle.clasificados.data.repository.FotosRepository
import com.univalle.clasificados.data.repository.GaleriaRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.util.Validador
import com.univalle.clasificados.viewmodel.PublicarViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * Pruebas de HU-19 · Editar un anuncio (RF-29, RF-22 a RF-25) con la app completa, Firestore y
 * Supabase reales. Antes de cada prueba se publica con prueba2@ un anuncio propio con 2 fotos, y
 * al terminar se borra con todas sus fotos (autorizado por Oscar). Se inicia sesión una sola vez.
 */
@RunWith(AndroidJUnit4::class)
class EditarAnuncioTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val aplicacion: Application = ApplicationProvider.getApplicationContext()
    private var escenario: ActivityScenario<MainActivity>? = null
    private lateinit var original: Anuncio

    @Before
    fun publicarAnuncioDePrueba() = runBlocking {
        val repositorio = AnunciosRepository()
        val id = repositorio.nuevoId()
        val fotos = FotosRepository().subirFotosAnuncio(uid, id, listOf(foto(Color.BLUE), foto(Color.RED)))
        repositorio.crear(
            id,
            Anuncio(
                autorId = uid,
                categoria = Categoria.ELECTRONICA.id,
                titulo = TITULO,
                tituloMinusculas = TITULO.lowercase(),
                descripcion = "Anuncio creado por la prueba automática de HU-19; se borra al terminar.",
                precio = 450_000,
                fotos = fotos,
                ciudad = "Tuluá",
                correo = correo,
                telefono = "(+57) 300 123 4567"
            )
        )
        creados += id
        original = repositorio.anuncio(id)!!
    }

    @After
    fun cerrarApp() {
        escenario?.close()
    }

    /** Criterio 1: «Editar» abre los 4 pasos con todos los datos del anuncio cargados. */
    @Test
    fun editar_abreConLosDatosCargados() {
        abrirEditar()
        esperarTexto("Editar anuncio")
        // Paso 1: la categoría del anuncio está elegida; se puede continuar sin tocar nada.
        tocar("Continuar")
        esperarTexto("Modifica los datos que necesites")
        esperarTexto(TITULO)
        esperarTexto(original.descripcion)
        esperarTexto("450000")
        tocar("Continuar")
        esperarTexto("2 / 5")
        tocar("Continuar")
        esperarTexto("Tuluá")
        esperarTexto(correo)
        esperarTexto("(+57) 300 123 4567")
    }

    /** Criterio 2: un dato inválido muestra el mismo mensaje que al publicar y no avanza. */
    @Test
    fun datoInvalido_mismoMensajeQuePublicar() {
        abrirEditar()
        tocar("Continuar")
        esperarTexto(TITULO)
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Corto")
        tocar("Continuar")
        esperarTexto(Validador.TITULO_CORTO)
        esperarTexto("Modifica los datos que necesites")
    }

    /**
     * Criterios 3 y 4: el último paso dice «Guardar cambios»; al cambiar el título y guardar se
     * vuelve a Mis anuncios con el título nuevo, y en Firestore cambió el título pero no el autor
     * ni la fecha. Las reglas dejan leerlo a cualquier usuario con sesión (RF-13), así que otro
     * usuario ve el título nuevo en la categoría.
     */
    @Test
    fun guardarCambios_actualizaElTitulo() {
        val nuevo = "Prueba HU-19 título editado correctamente"
        abrirEditar()
        tocar("Continuar")
        esperarTexto(TITULO)
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement(nuevo)
        tocar("Continuar")
        tocar("Continuar")
        esperarTexto("Guardar cambios")
        assertTrue(compose.onAllNodesWithText("Publicar anuncio").fetchSemanticsNodes().isEmpty())
        tocar("Guardar cambios")

        esperarTexto("Tienes", substring = true, espera = 60_000)
        esperarTexto(nuevo)
        val guardado = runBlocking { AnunciosRepository().anuncio(original.id)!! }
        assertEquals(nuevo, guardado.titulo)
        assertEquals(nuevo.lowercase(), guardado.tituloMinusculas)
        assertEquals(original.autorId, guardado.autorId)
        assertEquals(original.fechaPublicacion, guardado.fechaPublicacion)
        val enLaCategoria = runBlocking { AnunciosRepository().anunciosDeCategoria(Categoria.ELECTRONICA.id) }
        assertTrue(enLaCategoria.any { it.id == original.id && it.titulo == nuevo })
    }

    /**
     * Criterio 5: al quitar una foto y agregar otra, el anuncio queda con las fotos nuevas, la
     * quitada se borra de Supabase y la nueva se ve con sesión. Se hace directo sobre el
     * ViewModel del formulario, porque una prueba no puede usar la galería real del sistema.
     */
    @Test
    fun quitarYAgregarFoto_actualizaLasFotos() {
        val viewModel = PublicarViewModel(aplicacion)
        viewModel.cargarParaEditar(original.id)
        esperar { viewModel.estado.value.borrador.fotos.size == 2 }
        val quitada = original.fotos[0]
        viewModel.quitarFoto(Uri.parse(quitada))
        val nuevaEnGaleria = fotoEnGaleria()
        viewModel.agregarFotos(listOf(nuevaEnGaleria))
        // La primera vez, revisar una foto recién creada en la galería puede tardar (visto en HU-14).
        esperar(30_000, { "fotos: ${viewModel.estado.value.borrador.fotos}, error: ${viewModel.estado.value.errorFotos}" }) {
            viewModel.estado.value.borrador.fotos.size == 2
        }
        repeat(3) { viewModel.continuar() }
        assertEquals(4, viewModel.estado.value.paso)
        viewModel.publicar()
        esperar(60_000) { viewModel.estado.value.guardado || viewModel.estado.value.errorPublicar != null }
        assertEquals(null, viewModel.estado.value.errorPublicar)

        val guardado = runBlocking { AnunciosRepository().anuncio(original.id)!! }
        assertEquals(2, guardado.fotos.size)
        assertEquals(original.fotos[1], guardado.fotos[0]) // La que se conservó.
        assertTrue("La nueva va con el número 3", guardado.fotos[1].endsWith("/${original.id}/3.jpg"))
        // La quitada ya no existe en Supabase (se pide sin la caché de 1 hora); la nueva sí se ve.
        assertNotEquals(200, codigo("$quitada?sin-cache=${System.nanoTime()}"))
        assertEquals(200, codigo(guardado.fotos[1]))
        aplicacion.contentResolver.delete(nuevaEnGaleria, null, null)
    }

    // --- Ayudas ---

    /** Abre la app, va a «Mis anuncios» y toca «Editar» en el anuncio de prueba (el más reciente). */
    private fun abrirEditar() {
        escenario = ActivityScenario.launch(MainActivity::class.java)
        esperarTexto("Ver todas")
        tocar("Mis anuncios")
        esperarTexto(TITULO)
        compose.onAllNodes(hasText("Editar") and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
        esperarTexto("Editar anuncio")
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

    private fun esperar(tiempo: Long = 15_000, detalle: () -> String = { "" }, condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + tiempo
        while (!condicion()) {
            check(System.currentTimeMillis() < limite) { "Se acabó el tiempo de espera. ${detalle()}" }
            Thread.sleep(100)
        }
    }

    /** Código HTTP al pedir la foto con la sesión del usuario (bucket privado, HU-16). */
    private fun codigo(enlace: String): Int = runBlocking {
        withContext(Dispatchers.IO) {
            OkHttpClient.Builder().addInterceptor(SesionEnFotos()).build()
                .newCall(Request.Builder().url(enlace).build()).execute().use { it.code }
        }
    }

    /** Foto JPG de un color para subirla como foto del anuncio de prueba. */
    private fun foto(color: Int): FotoParaSubir {
        val mapa = Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        val bytes = ByteArrayOutputStream().also { mapa.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        return FotoParaSubir(bytes, "image/jpeg")
    }

    /** Foto verde en la galería del emulador, como si el usuario la eligiera (se borra al final). */
    private fun fotoEnGaleria(): Uri {
        val valores = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "prueba_hu19_${System.nanoTime()}")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PruebasClasificados")
        }
        val resolver = aplicacion.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores)!!
        resolver.openOutputStream(uri)!!.use { it.write(foto(Color.GREEN).bytes) }
        // Android tarda un momento en registrar el tamaño de una foto recién creada: se espera a que
        // la galería ya la reporte como JPG válida, como pasaría con una foto real del teléfono.
        val galeria = GaleriaRepository(resolver)
        esperar(10_000, { "info: ${galeria.info(uri)}" }) { galeria.info(uri).let { Validador.esFotoValida(it.tipo, it.tamanoBytes) } }
        return uri
    }

    companion object {
        private const val TITULO = "Prueba HU-19 escritorio de madera"
        private lateinit var uid: String
        private lateinit var correo: String

        /** Anuncios publicados por las pruebas, para borrarlos al final con sus fotos. */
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

        /** Borra los anuncios de prueba y todas sus fotos en Supabase (autorizado por Oscar). */
        @AfterClass
        @JvmStatic
        fun limpiar() = runBlocking {
            creados.forEach { id ->
                runCatching { FotosRepository().borrarFotosAnuncio(uid, id, 10) }
                runCatching { FirebaseFirestore.getInstance().collection(AnunciosRepository.COLECCION_ANUNCIOS).document(id).delete().await() }
            }
            FirebaseAuth.getInstance().signOut()
        }
    }
}
