package com.univalle.clasificados.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias de la lectura de los enlaces de las fotos (HU-19 · Editar un anuncio).
 * Se ejecutan sin emulador: ./gradlew testDebugUnitTest
 */
class EnlacesFotosTest {

    private val enlace = "https://proyecto.supabase.co/storage/v1/object/public/anuncios-fotos/uid123/anuncio9/3.jpg"

    /** La ruta dentro del bucket sirve para borrar la foto; un enlace ajeno al bucket no tiene ruta. */
    @Test
    fun rutaDentroDelBucket() {
        assertEquals("uid123/anuncio9/3.jpg", EnlacesFotos.ruta(enlace))
        assertEquals("uid123/anuncio9/3.jpg", EnlacesFotos.ruta("$enlace?t=1"))
        assertNull(EnlacesFotos.ruta("https://otro.sitio/imagen.jpg"))
    }

    /** El número de la foto; las fotos nuevas siguen después del más alto. */
    @Test
    fun numeroDeLaFoto() {
        assertEquals(3, EnlacesFotos.numero(enlace))
        assertEquals(12, EnlacesFotos.numero(enlace.replace("3.jpg", "12.jpg")))
        assertEquals(0, EnlacesFotos.numero("https://proyecto.supabase.co/storage/v1/object/public/anuncios-fotos/pruebas/foto.jpg"))
    }
}
