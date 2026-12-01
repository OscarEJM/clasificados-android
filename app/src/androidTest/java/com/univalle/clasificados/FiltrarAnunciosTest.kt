package com.univalle.clasificados

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.auth.FirebaseAuth
import com.univalle.clasificados.data.repository.AnunciosRepository
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.model.Ciudad
import com.univalle.clasificados.ui.componentes.HOJA_FILTROS
import com.univalle.clasificados.ui.pantallas.CUADRICULA_ANUNCIOS
import com.univalle.clasificados.ui.pantallas.TARJETA_ANUNCIO
import com.univalle.clasificados.util.Busqueda
import com.univalle.clasificados.util.FechaFiltro
import com.univalle.clasificados.util.Filtrado
import com.univalle.clasificados.util.FiltrosAnuncios
import com.univalle.clasificados.util.OrdenFiltro
import com.univalle.clasificados.util.Validador
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de HU-17 · Filtrar y ordenar el listado (RF-18, RF-19, RF-20, RF-15) con la app completa
 * y Firestore real. Se inicia sesión una sola vez con prueba@ para toda la clase, porque Firebase
 * bloquea por un rato la cuenta si se inicia sesión muchas veces seguidas (visto en HU-16).
 *
 * Lo que se espera se calcula con los anuncios reales de Firestore y las mismas funciones de la
 * app, así las pruebas siguen sirviendo cuando haya más anuncios.
 */
@RunWith(AndroidJUnit4::class)
class FiltrarAnunciosTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var escenario: ActivityScenario<MainActivity>

    @Before
    fun abrirApp() {
        escenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun cerrarApp() = escenario.close()

    /** Criterio 1: el ícono de filtros abre la hoja con categoría, ubicación, precio, fecha y orden. */
    @Test
    fun iconoFiltros_abreLaHoja() {
        abrirCategoria(Categoria.EMPLEOS)
        abrirFiltros()
        listOf(
            "Filtros", "Limpiar", "Categoría", "Ubicación", "Precio (COP)",
            "Fecha de publicación", "Ordenar por", "Aplicar filtros"
        ).forEach { esperarTexto(it) }
        esperarTexto("Todas las ciudades")
        esperarTexto("Cualquier fecha")
        esperarTexto("Más recientes primero")
    }

    /** Criterio 2: con «Tuluá» solo quedan anuncios de Tuluá y el contador lo refleja. */
    @Test
    fun ciudadTulua_soloAnunciosDeTulua() {
        val esperados = esperado(Categoria.EMPLEOS, FiltrosAnuncios(categoria = Categoria.EMPLEOS, ciudad = Ciudad.TULUA))
        abrirCategoria(Categoria.EMPLEOS)
        abrirFiltros()
        elegir("Todas las ciudades", "Tuluá")
        aplicar()
        esperarTexto("${esperados.size} anuncios encontrados")
        ciudadesDeLasTarjetas().forEach { assertEquals("Tuluá", it) }
    }

    /** Criterio 3: mínimo 500.000 y máximo 100.000 muestran el mensaje y el listado no cambia. */
    @Test
    fun precioMinimoMayor_muestraMensajeYNoCambia() {
        val todos = esperado(Categoria.EMPLEOS, FiltrosAnuncios(categoria = Categoria.EMPLEOS))
        abrirCategoria(Categoria.EMPLEOS)
        esperarTexto("${todos.size} anuncios encontrados")
        abrirFiltros()
        escribirPrecio("Mín", "500000")
        escribirPrecio("Máx", "100000")
        esperarTexto("500.000") // Se ve con punto de miles.
        aplicar()
        esperarTexto(Validador.PRECIO_RANGO_INVALIDO)
        // La hoja sigue abierta y, al cerrarla, el listado no cambió.
        assertTrue(compose.onAllNodesWithTag(HOJA_FILTROS).fetchSemanticsNodes().isNotEmpty())
        androidx.test.espresso.Espresso.pressBack()
        esperarTexto("${todos.size} anuncios encontrados")
    }

    /** Criterio 4: «Últimas 24 horas» deja el anuncio de hace 2 horas y quita el de hace 3 días. */
    @Test
    fun ultimas24Horas_soloRecientes() {
        val filtros = FiltrosAnuncios(categoria = Categoria.SERVICIOS, fecha = FechaFiltro.ULTIMAS_24_HORAS)
        val esperados = esperado(Categoria.SERVICIOS, filtros)
        abrirCategoria(Categoria.SERVICIOS)
        esperarTexto(AnunciosDePrueba.TITULO_HACE_TRES_DIAS)
        abrirFiltros()
        elegir("Cualquier fecha", "Últimas 24 horas")
        aplicar()
        esperarTexto("${esperados.size} anuncios encontrados")
        esperarTexto(AnunciosDePrueba.TITULO_HACE_DOS_HORAS)
        assertTrue(compose.onAllNodesWithText(AnunciosDePrueba.TITULO_HACE_TRES_DIAS).fetchSemanticsNodes().isEmpty())
    }

    /** Criterio 5: «Precio: menor a mayor» ordena las tarjetas de menor a mayor precio. */
    @Test
    fun precioMenorAMayor_ordenaLasTarjetas() {
        val esperados = esperado(Categoria.EMPLEOS, FiltrosAnuncios(categoria = Categoria.EMPLEOS, orden = OrdenFiltro.PRECIO_MENOR))
        abrirCategoria(Categoria.EMPLEOS)
        abrirFiltros()
        elegir("Más recientes primero", "Precio: menor a mayor")
        aplicar()
        // La primera tarjeta es la más barata y los títulos siguen el orden esperado.
        esperarTexto(esperados.first().titulo)
        val titulos = titulosDeLasTarjetas()
        assertEquals(esperados.map { it.titulo }.take(titulos.size), titulos)
    }

    /** Criterio 6: «Limpiar» devuelve todo a los valores por defecto. */
    @Test
    fun limpiar_vuelveAlosValoresPorDefecto() {
        abrirCategoria(Categoria.EMPLEOS)
        abrirFiltros()
        elegir("Empleos", "Vivienda")
        elegir("Todas las ciudades", "Cali")
        escribirPrecio("Mín", "1000")
        escribirPrecio("Máx", "2000")
        elegir("Cualquier fecha", "Última semana")
        elegir("Más recientes primero", "Precio: mayor a menor")

        tocar("Limpiar")
        esperarTexto("Empleos")
        esperarTexto("Todas las ciudades")
        esperarTexto("Cualquier fecha")
        esperarTexto("Más recientes primero")
        // Precios vacíos: se ven los ejemplos «Mín» y «Máx».
        esperarTexto("Mín")
        esperarTexto("Máx")
        assertTrue(compose.onAllNodesWithText("Vivienda").fetchSemanticsNodes().isEmpty())
    }

    /** En la 03b los filtros se suman a la búsqueda: «bici» + Deportes deja solo la de Deportes. */
    @Test
    fun resultadosDeBusqueda_conCategoria() {
        esperarTexto("Ver todas")
        compose.onNode(hasSetTextAction()).performTextReplacement("bici")
        compose.onNode(hasSetTextAction()).performImeAction()
        esperarTexto(AnunciosDePrueba.TITULO_BICI_VEHICULOS)
        abrirFiltros()
        elegir("Todas las categorías", "Deportes")
        aplicar()
        esperarTexto(AnunciosDePrueba.TITULO_BICI_DEPORTES)
        assertTrue(compose.onAllNodesWithText(AnunciosDePrueba.TITULO_BICI_VEHICULOS).fetchSemanticsNodes().isEmpty())
    }

    // --- Ayudas ---

    /** Lo que la app debería mostrar: anuncios reales de Firestore pasados por los mismos filtros. */
    private fun esperado(categoria: Categoria, filtros: FiltrosAnuncios): List<Anuncio> = runBlocking {
        Filtrado.aplicar(AnunciosRepository().anunciosDeCategoria(categoria.id), filtros, System.currentTimeMillis())
    }

    private fun abrirCategoria(categoria: Categoria) {
        esperarTexto("Ver todas")
        if (categoria in Categoria.PRINCIPALES) {
            tocar(categoria.nombre)
        } else {
            tocar("Ver todas")
            tocar(categoria.nombre)
        }
        esperarTexto("anuncios encontrados", substring = true)
    }

    private fun abrirFiltros() {
        compose.onNode(hasContentDescription("Filtros") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) { compose.onAllNodesWithTag(HOJA_FILTROS).fetchSemanticsNodes().isNotEmpty() }
        esperarTexto("Aplicar filtros")
    }

    /** Abre la lista que hoy muestra [actual] y elige [nueva]. */
    private fun elegir(actual: String, nueva: String) {
        tocar(actual)
        esperarTexto(nueva)
        tocarUltimo(nueva)
        esperarTexto(nueva)
    }

    private fun escribirPrecio(campo: String, valor: String) {
        compose.onNode(hasContentDescription(campo) and hasSetTextAction()).performTextReplacement(valor)
    }

    private fun aplicar() = tocar("Aplicar filtros")

    /** Toca el primer elemento que se puede tocar con ese texto. */
    private fun tocar(texto: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText(texto) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(hasText(texto) and hasClickAction())[0].performSemanticsAction(SemanticsActions.OnClick)
    }

    /** Toca la opción de una lista desplegable (la última en pantalla con ese texto). */
    private fun tocarUltimo(texto: String) {
        val nodos = compose.onAllNodes(hasText(texto) and hasClickAction())
        val cantidad = nodos.fetchSemanticsNodes().size
        nodos[cantidad - 1].performSemanticsAction(SemanticsActions.OnClick)
    }

    /** Textos de cada tarjeta visible: título, precio y ciudad. */
    private fun textosDeLasTarjetas(): List<List<String>> {
        compose.onNodeWithTag(CUADRICULA_ANUNCIOS).performScrollToIndex(0)
        compose.waitForIdle()
        return compose.onAllNodesWithTag(TARJETA_ANUNCIO).fetchSemanticsNodes().map { nodo ->
            nodo.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        }
    }

    private fun titulosDeLasTarjetas() = textosDeLasTarjetas().map { it.first() }

    private fun ciudadesDeLasTarjetas() = textosDeLasTarjetas().map { it.last() }

    private fun esperarTexto(texto: String, substring: Boolean = false) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodesWithText(texto, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    companion object {
        /** Inicia sesión una vez con prueba@ y crea los anuncios de prueba (HU-07, HU-08, HU-15 y HU-17). */
        @BeforeClass
        @JvmStatic
        fun iniciarSesion() = runBlocking {
            val argumentos = InstrumentationRegistry.getArguments()
            val correo = argumentos.getString("correoPrueba").orEmpty()
            val contrasena = argumentos.getString("contrasenaPrueba").orEmpty()
            assumeTrue("Falta PRUEBA_CORREO o PRUEBA_CONTRASENA en local.properties", correo.isNotBlank() && contrasena.isNotBlank())
            val uid = FirebaseAuth.getInstance().signInWithEmailAndPassword(correo, contrasena).await().user!!.uid
            AnunciosDePrueba.crear(autorId = uid, correo = correo)
            AnunciosDePrueba.crearHu15(autorId = uid, correo = correo)
            AnunciosDePrueba.crearHu17(autorId = uid, correo = correo)
        }

        @AfterClass
        @JvmStatic
        fun cerrarSesion() = FirebaseAuth.getInstance().signOut()
    }
}
