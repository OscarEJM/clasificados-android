package com.univalle.clasificados

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.ui.pantallas.ENCABEZADO_INICIO
import com.univalle.clasificados.ui.pantallas.InicioContenido
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.ui.theme.EncabezadoInicioClaroDesde
import com.univalle.clasificados.ui.theme.EncabezadoInicioOscuroDesde
import com.univalle.clasificados.ui.theme.FondoOscuro
import com.univalle.clasificados.ui.theme.SuperficieVarianteClaro
import com.univalle.clasificados.ui.theme.SuperficieVarianteOscuro
import com.univalle.clasificados.viewmodel.InicioUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Pruebas de HU-24 · Nuevo encabezado y mosaico de categorías en Inicio (RF-10, RF-11, RF-33,
 * RNF-11, RNF-14) sobre [InicioContenido], sin Firebase ni datos de la nube: el nombre del saludo
 * se pasa directamente en el estado. Los colores se revisan en la imagen de la pantalla, con el
 * fondo del tema detrás como en la app.
 */
@RunWith(AndroidJUnit4::class)
class EncabezadoMosaicoInicioTest {

    @get:Rule
    val compose = createComposeRule()

    /** Categoría tocada, veces que se pidió ver todas y último texto buscado. */
    private var tocada: Categoria? = null
    private var vecesTodas = 0
    private var buscado: String? = null

    /** Muestra Inicio con [primerNombre] en el saludo, en tema claro u oscuro. El buscador funciona. */
    private fun mostrarInicio(primerNombre: String = "Laura", oscuro: Boolean = false) {
        compose.setContent {
            var estado by remember { mutableStateOf(InicioUiState(primerNombre = primerNombre)) }
            ClasificadosTheme(darkTheme = oscuro) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    InicioContenido(
                        estado = estado,
                        alCambiarBusqueda = { estado = estado.copy(textoBusqueda = it) },
                        alAbrirCategoria = { tocada = it },
                        alVerTodas = { vecesTodas++ },
                        alBuscar = { buscado = it }
                    )
                }
            }
        }
    }

    /** Criterio 1: encabezado azul con «Clasificados», «Hola, <primer nombre>» y el buscador. */
    @Test
    fun conNombre_encabezadoAzulConSaludoYBuscador() {
        mostrarInicio("Laura")

        compose.onNodeWithText("Clasificados").assertExists()
        compose.onNodeWithText("Hola, Laura").assertExists()
        compose.onNode(hasSetTextAction()).assertExists()
        compose.onNodeWithText("¿Qué estás buscando hoy?").assertExists()
        // El buscador va dentro del encabezado.
        val encabezado = compose.onNodeWithTag(ENCABEZADO_INICIO).getBoundsInRoot()
        val buscador = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue(buscador.top >= encabezado.top && buscador.bottom <= encabezado.bottom)
        // Arriba a la izquierda el degradado empieza en el azul principal.
        assertTrue(parecido(pixelArribaIzquierda(), EncabezadoInicioClaroDesde))
    }

    /** Criterio 2: si la cuenta no tiene nombre guardado, el saludo dice solo «Hola». */
    @Test
    fun sinNombre_elSaludoDiceSoloHola() {
        mostrarInicio("")

        compose.onNodeWithText("Hola").assertExists()
        compose.onNode(hasText("Hola,", substring = true)).assertDoesNotExist()
    }

    /**
     * Criterio 3: seis tarjetas de tres por renglón, cada una con el fondo del color de su
     * categoría (en claro, el fondo suave de la sección 1.4) y «Más categorías» en superficie-variante.
     */
    @Test
    fun seisTarjetasTresPorRenglon_conElColorDeSuCategoria() {
        mostrarInicio()

        val nombres = listOf("Empleos", "Vivienda", "Servicios", "Comunidad", "Vehículos", "Más categorías")
        nombres.chunked(3).forEach { renglon ->
            val cajas = renglon.map { tarjeta(it).getBoundsInRoot() }
            assertTrue(cajas.all { it.top == cajas[0].top })
            assertTrue(cajas[0].left < cajas[1].left && cajas[1].left < cajas[2].left)
        }
        assertTrue(tarjeta("Empleos").getBoundsInRoot().top < tarjeta("Comunidad").getBoundsInRoot().top)

        Categoria.PRINCIPALES.forEach {
            assertTrue("Color de ${it.nombre}", parecido(colorDeTarjeta(it.nombre), Color(it.fondoClaro)))
        }
        assertTrue(parecido(colorDeTarjeta("Más categorías"), SuperficieVarianteClaro))
    }

    /** Criterio 4: «Más categorías» y «Ver todas» abren la pantalla de todas las categorías. */
    @Test
    fun masCategoriasYVerTodas_abrenTodas() {
        mostrarInicio()

        tarjeta("Más categorías").performSemanticsAction(SemanticsActions.OnClick)
        tarjeta("Ver todas").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(2, vecesTodas)
    }

    /** Criterio 5: tocar una tarjeta abre el listado de esa categoría. */
    @Test
    fun tocarCategoria_abreSuListado() {
        mostrarInicio()

        tarjeta("Vehículos").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(Categoria.VEHICULOS, tocada)
    }

    /** Criterio 6: el buscador del encabezado busca como antes (HU-15): con la lupa del teclado. */
    @Test
    fun buscador_buscaConLaLupaDelTeclado() {
        mostrarInicio()

        compose.onNode(hasSetTextAction()).performTextInput("  bicicleta ")
        compose.onNode(hasSetTextAction()).performImeAction()
        assertEquals("bicicleta", buscado)
    }

    /**
     * Criterio 7: en modo oscuro el encabezado es azul oscuro y cada tarjeta tiene de fondo el color
     * claro de su ícono al 18 % sobre el fondo oscuro, como en la imagen de referencia.
     */
    @Test
    fun modoOscuro_encabezadoAzulOscuroYTarjetasConPocaOpacidad() {
        mostrarInicio(oscuro = true)

        assertTrue(parecido(pixelArribaIzquierda(), EncabezadoInicioOscuroDesde))
        Categoria.PRINCIPALES.forEach {
            val esperado = mezclar(Color(it.iconoOscuro), FondoOscuro, 0.18f)
            assertTrue("Color de ${it.nombre}", parecido(colorDeTarjeta(it.nombre), esperado))
        }
        // Vivienda da el mismo color que la imagen de referencia (#19352D).
        assertTrue(parecido(colorDeTarjeta("Vivienda"), Color(0xFF19352D)))
        assertTrue(parecido(colorDeTarjeta("Más categorías"), SuperficieVarianteOscuro))
    }

    /** Elemento que se puede tocar con ese texto (la tarjeta entera, o «Ver todas»). */
    private fun tarjeta(texto: String): SemanticsNodeInteraction =
        compose.onNode(hasText(texto) and hasClickAction())

    /** Color del fondo de una tarjeta, en el borde de arriba al centro (lejos del ícono y del texto). */
    private fun colorDeTarjeta(nombre: String): Color {
        val pixeles = tarjeta(nombre).captureToImage().toPixelMap()
        return pixeles[pixeles.width / 2, 3]
    }

    /** Color del encabezado cerca de la esquina de arriba a la izquierda. */
    private fun pixelArribaIzquierda(): Color =
        compose.onNodeWithTag(ENCABEZADO_INICIO).captureToImage().toPixelMap()[2, 2]

    /** Mezcla [color] con opacidad [alfa] sobre [fondo], como se ve en la pantalla. */
    private fun mezclar(color: Color, fondo: Color, alfa: Float) = Color(
        red = color.red * alfa + fondo.red * (1 - alfa),
        green = color.green * alfa + fondo.green * (1 - alfa),
        blue = color.blue * alfa + fondo.blue * (1 - alfa)
    )

    private fun parecido(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 0.025f && abs(a.green - b.green) < 0.025f && abs(a.blue - b.blue) < 0.025f
}
