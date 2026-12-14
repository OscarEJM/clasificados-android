package com.univalle.clasificados

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.univalle.clasificados.ui.componentes.BotonPublicar
import com.univalle.clasificados.ui.pantallas.AltoDesvanecidoInicio
import com.univalle.clasificados.ui.pantallas.CAPA_DESVANECIDA_INICIO
import com.univalle.clasificados.ui.pantallas.CUADRICULA_INICIO
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.ui.pantallas.InicioContenido
import com.univalle.clasificados.viewmodel.EstadoRecientes
import com.univalle.clasificados.viewmodel.InicioUiState
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.ui.theme.FondoClaro
import com.univalle.clasificados.ui.theme.FondoOscuro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Pruebas de HU-23 · Separar el contenido del botón Publicar en Inicio (RF-10, RNF-10, RNF-14),
 * sin Firebase ni datos en la nube. Se arma Inicio como en la app: el botón «Publicar» flota
 * centrado abajo, encima del contenido, a 7 dp del borde (como el botón flotante del Scaffold).
 * El alto se limita a 480 dp para que la cuadrícula tenga contenido que pasa por la zona desvanecida.
 */
@RunWith(AndroidJUnit4::class)
class SepararBotonPublicarTest {

    @get:Rule
    val compose = createComposeRule()

    /** Anuncios de ejemplo de «Anuncios recientes» (HU-25), para que haya contenido bajo la capa. */
    private val anunciosDeEjemplo = (1..4).map { Anuncio(id = "e$it", titulo = "Anuncio de ejemplo $it", precio = 1000L * it, ciudad = "Tuluá") }

    /**
     * Índice del último elemento de la cuadrícula: encabezado (0), «Categorías» (1), 5 categorías
     * (2 a 6), «Más categorías» (7), «Anuncios recientes» (8) y los 4 anuncios (9 a 12).
     */
    private val ultimoIndice = 12

    /** Arma Inicio con el botón «Publicar» flotando encima, en tema claro u oscuro. */
    private fun mostrarInicio(oscuro: Boolean = false, alPublicar: () -> Unit = {}) {
        compose.setContent {
            ClasificadosTheme(darkTheme = oscuro) {
                Box(Modifier.fillMaxWidth().height(480.dp)) {
                    // Desde HU-25 Inicio tiene «Anuncios recientes»: se usan 4 anuncios de ejemplo, sin la nube.
                    InicioContenido(
                        estado = InicioUiState(recientes = EstadoRecientes.ConAnuncios(anunciosDeEjemplo)),
                        alCambiarBusqueda = {}, alAbrirCategoria = {}, alVerTodas = {}
                    )
                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)) {
                        BotonPublicar(alTocar = alPublicar)
                    }
                }
            }
        }
    }

    /**
     * Criterio 1: la capa desvanecida va pegada abajo, mide 130 dp y cubre toda la altura del
     * botón «Publicar», así ninguna tarjeta queda a su lado.
     */
    @Test
    fun capaDesvanecida_cubreLaAlturaDelBotonPublicar() {
        mostrarInicio()

        val capa = compose.onNodeWithTag(CAPA_DESVANECIDA_INICIO).getBoundsInRoot()
        val cuadricula = compose.onNodeWithTag(CUADRICULA_INICIO).getBoundsInRoot()
        val publicar = compose.onNodeWithText("Publicar").getBoundsInRoot()

        assertEquals(cuadricula.bottom.value, capa.bottom.value, 0.5f)
        assertEquals(AltoDesvanecidoInicio.value, (capa.bottom - capa.top).value, 0.5f)
        assertTrue("La capa no cubre el botón Publicar", capa.top <= publicar.top)
    }

    /** Criterio 2: al desplazarse hasta el final, el último elemento queda completo encima de la capa. */
    @Test
    fun alFinal_elUltimoElementoQuedaCompletoEncimaDeLaCapa() {
        mostrarInicio()

        compose.onNodeWithTag(CUADRICULA_INICIO).performScrollToIndex(ultimoIndice) // último anuncio: se desplaza hasta el final
        compose.waitForIdle()
        val ultimo = compose.onNodeWithText("Anuncio de ejemplo 4").getBoundsInRoot()
        val capa = compose.onNodeWithTag(CAPA_DESVANECIDA_INICIO).getBoundsInRoot()
        val publicar = compose.onNodeWithText("Publicar").getBoundsInRoot()

        assertTrue("El último elemento queda dentro de la zona desvanecida", ultimo.bottom <= capa.top + 0.5f.dp)
        assertTrue(ultimo.bottom < publicar.top)
    }

    /** Criterio 3: con contenido pasando por la zona desvanecida, tocar «Publicar» sigue funcionando. */
    @Test
    fun conContenidoDebajo_tocarPublicarFunciona() {
        var veces = 0
        mostrarInicio(alPublicar = { veces++ })

        compose.onNodeWithText("Publicar").performClick()
        assertEquals(1, veces)
    }

    /** Criterio 4: en modo oscuro el degradado termina en el color de fondo oscuro. */
    @Test
    fun modoOscuro_elDesvanecidoUsaElFondoOscuro() {
        mostrarInicio(oscuro = true)
        revisarColores(FondoOscuro)
    }

    /** Complemento del criterio 4: en modo claro el degradado termina en el fondo claro. */
    @Test
    fun modoClaro_elDesvanecidoUsaElFondoClaro() {
        mostrarInicio(oscuro = false)
        revisarColores(FondoClaro)
    }

    /** Revisa en la imagen de la capa que, desde la mitad hasta abajo, tenga el color [fondo]. */
    private fun revisarColores(fondo: Color) {
        val pixeles = compose.onNodeWithTag(CAPA_DESVANECIDA_INICIO).captureToImage().toPixelMap()
        val x = 2 // borde izquierdo, lejos del botón «Publicar»
        val abajo = pixeles[x, pixeles.height - 2]
        val mitad = pixeles[x, pixeles.height / 2] // pasado el 40 %: ya opaco
        listOf(abajo, mitad).forEach { color ->
            assertTrue("Color $color distinto del fondo $fondo", parecido(color, fondo))
        }
    }

    private fun parecido(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 0.02f && abs(a.green - b.green) < 0.02f && abs(a.blue - b.blue) < 0.02f
}
