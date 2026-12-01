package com.univalle.clasificados.util

import com.google.firebase.Timestamp
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.model.Ciudad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

/**
 * Pruebas unitarias de los filtros del listado (HU-17 · Filtrar y ordenar el listado; RF-18,
 * RF-19, RF-20, RN-15). Se ejecutan sin emulador: ./gradlew testDebugUnitTest
 */
class FiltradoTest {

    private val ahora = 1_800_000_000_000L
    private val hora = 60L * 60 * 1000

    private fun anuncio(id: String, ciudad: String, precio: Long, horasAtras: Long, categoria: Categoria = Categoria.EMPLEOS) =
        Anuncio(
            id = id,
            categoria = categoria.id,
            ciudad = ciudad,
            precio = precio,
            fechaPublicacion = Timestamp(Date(ahora - horasAtras * hora))
        )

    private val tulua = anuncio("tulua", "Tuluá", 1_800_000, horasAtras = 2)
    private val cali = anuncio("cali", "Cali", 60_000, horasAtras = 30)
    private val bogota = anuncio("bogota", "Bogotá", 950_000, horasAtras = 24 * 10)
    private val medellin = anuncio("medellin", "Medellín", 0, horasAtras = 24 * 40, categoria = Categoria.VIVIENDA)
    private val todos = listOf(tulua, cali, bogota, medellin)

    /** Criterio 2: solo los anuncios de la ciudad elegida. */
    @Test
    fun filtraPorCiudad() {
        assertEquals(listOf(tulua), Filtrado.aplicar(todos, FiltrosAnuncios(ciudad = Ciudad.TULUA), ahora))
    }

    /** Criterio 3: mínimo mayor que máximo da el mensaje de la 1.5; los demás casos son válidos. */
    @Test
    fun validaRangoDePrecio() {
        assertEquals(Validador.PRECIO_RANGO_INVALIDO, Filtrado.validarRangoPrecio("500000", "100000"))
        assertNull(Filtrado.validarRangoPrecio("100000", "500000"))
        assertNull(Filtrado.validarRangoPrecio("100000", "100000"))
        assertNull(Filtrado.validarRangoPrecio("", "100000"))
        assertNull(Filtrado.validarRangoPrecio("500000", ""))
    }

    /** El rango de precio incluye los extremos; un campo vacío no pone límite. */
    @Test
    fun filtraPorPrecio() {
        val filtros = FiltrosAnuncios(precioMinimo = "60000", precioMaximo = "950000")
        assertEquals(listOf(cali, bogota), Filtrado.aplicar(todos, filtros, ahora))
        assertEquals(listOf(tulua, bogota), Filtrado.aplicar(todos, FiltrosAnuncios(precioMinimo = "100000"), ahora))
    }

    /** Criterio 4: 24 horas, 7 días y 30 días hacia atrás desde ahora. */
    @Test
    fun filtraPorFecha() {
        assertEquals(listOf(tulua), Filtrado.aplicar(todos, FiltrosAnuncios(fecha = FechaFiltro.ULTIMAS_24_HORAS), ahora))
        assertEquals(listOf(tulua, cali), Filtrado.aplicar(todos, FiltrosAnuncios(fecha = FechaFiltro.ULTIMA_SEMANA), ahora))
        assertEquals(listOf(tulua, cali, bogota), Filtrado.aplicar(todos, FiltrosAnuncios(fecha = FechaFiltro.ULTIMO_MES), ahora))
    }

    /** Criterio 5 y los otros órdenes de RN-15. */
    @Test
    fun ordena() {
        assertEquals(listOf(medellin, cali, bogota, tulua), Filtrado.aplicar(todos, FiltrosAnuncios(orden = OrdenFiltro.PRECIO_MENOR), ahora))
        assertEquals(listOf(tulua, bogota, cali, medellin), Filtrado.aplicar(todos, FiltrosAnuncios(orden = OrdenFiltro.PRECIO_MAYOR), ahora))
        assertEquals(listOf(medellin, bogota, cali, tulua), Filtrado.aplicar(todos, FiltrosAnuncios(orden = OrdenFiltro.ANTIGUOS), ahora))
        assertEquals(listOf(tulua, cali, bogota, medellin), Filtrado.aplicar(todos, FiltrosAnuncios(), ahora))
    }

    /** La categoría elegida en la hoja (en la 03b) deja solo esa categoría; los filtros se combinan. */
    @Test
    fun combinaCategoriaYOtrosFiltros() {
        assertEquals(listOf(medellin), Filtrado.aplicar(todos, FiltrosAnuncios(categoria = Categoria.VIVIENDA), ahora))
        val combinados = FiltrosAnuncios(categoria = Categoria.EMPLEOS, precioMaximo = "1000000", orden = OrdenFiltro.PRECIO_MENOR)
        assertEquals(listOf(cali, bogota), Filtrado.aplicar(todos, combinados, ahora))
    }
}
