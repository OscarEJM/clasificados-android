package com.univalle.clasificados

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.Timestamp
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.ui.pantallas.CUADRICULA_INICIO
import com.univalle.clasificados.ui.pantallas.FRANJA_BARRA_ESTADO_INICIO
import com.univalle.clasificados.ui.pantallas.InicioContenido
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.util.recientes
import com.univalle.clasificados.viewmodel.EstadoRecientes
import com.univalle.clasificados.viewmodel.InicioUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

/**
 * Pruebas de HU-25 · Ver anuncios recientes en Inicio (RF-35, RF-13, RF-14, RF-15, RF-34, RNF-13)
 * sobre [InicioContenido], con anuncios de ejemplo y sin Firebase: no se crea ni se borra nada en
 * la nube. La consulta real a Firestore se revisa a mano en la app.
 */
@RunWith(AndroidJUnit4::class)
class AnunciosRecientesInicioTest {

    @get:Rule
    val compose = createComposeRule()

    private val ahora = System.currentTimeMillis()
    private val hora = 60 * 60 * 1000L

    /** Anuncio tocado en la sección. */
    private var tocado: Anuncio? = null

    /** Anuncio de ejemplo publicado hace [horasAtras] horas. */
    private fun anuncio(n: Int, horasAtras: Long, categoria: String = "empleos", precio: Long = 1_200_000L) = Anuncio(
        id = "ejemplo-$n",
        categoria = categoria,
        titulo = "Anuncio reciente número $n con un título largo para ver dos líneas",
        precio = precio,
        ciudad = "Tuluá",
        fechaPublicacion = Timestamp(Date(ahora - horasAtras * hora))
    )

    /** Muestra Inicio con la sección en [recientes]. */
    private fun mostrarInicio(recientes: EstadoRecientes) {
        compose.setContent {
            ClasificadosTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    InicioContenido(
                        estado = InicioUiState(primerNombre = "Laura", recientes = recientes),
                        alCambiarBusqueda = {},
                        alAbrirCategoria = {},
                        alVerTodas = {},
                        alAbrirAnuncio = { tocado = it }
                    )
                }
            }
        }
    }

    /** Lleva la cuadrícula hasta el elemento con ese texto. */
    private fun irA(texto: String) {
        compose.onNodeWithTag(CUADRICULA_INICIO).performScrollToNode(hasText(texto, substring = true))
    }

    /** Tarjeta de anuncio (lo que se toca) con ese número. */
    private fun tarjeta(n: Int): SemanticsNodeInteraction =
        compose.onNode(hasText("Anuncio reciente número $n ", substring = true) and hasClickAction())

    /**
     * Criterio 1: debajo de las categorías está «Anuncios recientes» con tarjetas de dos por renglón,
     * del más reciente al más antiguo y de todas las categorías.
     */
    @Test
    fun seccion_debajoDeCategorias_dosPorRenglon_masRecientePrimero() {
        val lista = recientes(listOf(anuncio(3, 30, "vivienda"), anuncio(1, 1, "empleos"), anuncio(2, 5, "eventos")))
        mostrarInicio(EstadoRecientes.ConAnuncios(lista))

        // Se mide todo en la misma posición de la cuadrícula.
        irA("número 3 ")
        val categorias = compose.onNodeWithText("Más categorías").getBoundsInRoot()
        val titulo = compose.onNodeWithText("Anuncios recientes").getBoundsInRoot()
        assertTrue(titulo.top > categorias.bottom)
        val a = tarjeta(1).getBoundsInRoot()
        val b = tarjeta(2).getBoundsInRoot()
        val c = tarjeta(3).getBoundsInRoot()
        assertTrue(a.top > titulo.bottom)
        assertEquals(a.top, b.top) // el 1 y el 2 en el mismo renglón
        assertTrue(a.left < b.left)
        assertTrue(c.top > a.top) // el 3, más antiguo, en el renglón siguiente
        assertEquals(a.left, c.left)
    }

    /** Criterio 2: cada tarjeta muestra el título, el precio con formato colombiano y la ciudad. */
    @Test
    fun tarjeta_muestraTituloPrecioYCiudad() {
        mostrarInicio(EstadoRecientes.ConAnuncios(listOf(anuncio(1, 1), anuncio(2, 2, precio = 0))))

        irA("número 2 ")
        compose.onNodeWithText("Anuncio reciente número 1", substring = true).assertExists()
        compose.onNodeWithText("$1.200.000").assertExists()
        compose.onNodeWithText("$0").assertExists() // el precio 0 se ve como hoy
        assertTrue(compose.onAllNodesWithText("Tuluá").fetchSemanticsNodes().size >= 2)
    }

    /** Criterio 3: con más de 10 anuncios la sección muestra solo los 10 más recientes. */
    @Test
    fun masDeDiez_soloSeMuestranLosDiezMasRecientes() {
        val doce = (1..12).map { anuncio(it, it.toLong()) }.shuffled()
        mostrarInicio(EstadoRecientes.ConAnuncios(recientes(doce)))

        // Encabezado, «Categorías», 6 tarjetas y «Anuncios recientes» son 9 elementos (0 a 8).
        compose.onNodeWithTag(CUADRICULA_INICIO).performScrollToIndex(9 + 9)
        tarjeta(10).assertExists()
        irA("número 10 ")
        compose.onNode(hasText("Anuncio reciente número 11 ", substring = true)).assertDoesNotExist()
        compose.onNode(hasText("Anuncio reciente número 12 ", substring = true)).assertDoesNotExist()
    }

    /** Criterio 4: tocar una tarjeta abre el detalle de ese anuncio. */
    @Test
    fun tocarTarjeta_abreSuDetalle() {
        mostrarInicio(EstadoRecientes.ConAnuncios(listOf(anuncio(1, 1), anuncio(2, 2))))

        irA("número 2 ")
        tarjeta(2).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("ejemplo-2", tocado?.id)
    }

    /** Criterio 6: sin anuncios publicados la sección muestra «No se encontraron anuncios». */
    @Test
    fun sinAnuncios_muestraNoSeEncontraronAnuncios() {
        mostrarInicio(EstadoRecientes.Vacio)

        irA("No se encontraron anuncios")
        compose.onNodeWithText("No se encontraron anuncios").assertExists()
    }

    /** Criterio 7: sin conexión la sección queda vacía (el aviso de abajo lo pone el ViewModel, HU-21). */
    @Test
    fun sinConexion_laSeccionQuedaVacia() {
        mostrarInicio(EstadoRecientes.SinConexion)

        irA("Anuncios recientes")
        compose.onNodeWithText("Anuncios recientes").assertExists()
        compose.onNodeWithText("No se encontraron anuncios").assertDoesNotExist()
        compose.onNode(hasText("Anuncio reciente", substring = true)).assertDoesNotExist()
    }

    /**
     * Todo se desplaza junto (elegido por Oscar): al bajar, el encabezado sube y aparece la franja
     * que tapa la barra de estado; arriba del todo no hay franja (RNF-10).
     */
    @Test
    fun alDesplazar_elEncabezadoSubeYAparecelaFranja() {
        mostrarInicio(EstadoRecientes.ConAnuncios((1..10).map { anuncio(it, it.toLong()) }))

        compose.onNodeWithTag(FRANJA_BARRA_ESTADO_INICIO).assertDoesNotExist()
        compose.onNodeWithTag(CUADRICULA_INICIO).performScrollToIndex(9 + 9)
        compose.waitForIdle()
        compose.onNodeWithTag(FRANJA_BARRA_ESTADO_INICIO).assertExists()
        compose.onNodeWithText("Hola, Laura").assertDoesNotExist()
    }
}
