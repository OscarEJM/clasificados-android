package com.univalle.clasificados.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas unitarias de [primerNombre], que da el nombre del saludo de Inicio
 * (HU-24 · Nuevo encabezado y mosaico de categorías en Inicio, criterio 8 · RNF-18).
 */
class PrimerNombreTest {

    /** Con nombre y apellido se toma solo la primera palabra. */
    @Test
    fun nombreCompleto_daLaPrimeraPalabra() = assertEquals("Laura", primerNombre("Laura Gómez"))

    /** Se quitan los espacios de los lados. */
    @Test
    fun nombreConEspacios_daElNombreSinEspacios() = assertEquals("Ana", primerNombre(" Ana "))

    /** Sin nombre guardado el resultado es vacío y el saludo dice solo «Hola» (criterio 2). */
    @Test
    fun sinNombre_daVacio() {
        assertEquals("", primerNombre(""))
        assertEquals("", primerNombre("   "))
        assertEquals("", primerNombre(null))
    }
}
