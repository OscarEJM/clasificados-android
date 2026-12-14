package com.univalle.clasificados.util

import com.google.firebase.Timestamp
import com.univalle.clasificados.model.Anuncio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/**
 * Pruebas unitarias de [recientes], que arma la sección «Anuncios recientes» de Inicio
 * (HU-25 · Ver anuncios recientes en Inicio, criterio 8 · RF-35, RNF-18).
 */
class RecientesTest {

    private val ahora = System.currentTimeMillis()
    private val hora = 60 * 60 * 1000L

    /** Anuncio de prueba publicado hace [horasAtras] horas. */
    private fun anuncio(id: String, horasAtras: Long) =
        Anuncio(id = id, titulo = "Anuncio $id", fechaPublicacion = Timestamp(Date(ahora - horasAtras * hora)))

    /** Una lista desordenada queda del más reciente al más antiguo. */
    @Test
    fun listaDesordenada_quedaDelMasRecienteAlMasAntiguo() {
        val lista = listOf(anuncio("b", 5), anuncio("a", 1), anuncio("d", 30), anuncio("c", 12))
        assertEquals(listOf("a", "b", "c", "d"), recientes(lista).map { it.id })
    }

    /** Con menos de 10 anuncios se muestran todos. */
    @Test
    fun menosDeDiez_seMuestranTodos() {
        val lista = (1..4L).map { anuncio("a$it", it) }
        assertEquals(4, recientes(lista).size)
    }

    /** Con más de 10 anuncios se muestran solo los 10 más recientes (criterio 3). */
    @Test
    fun masDeDiez_soloLosDiezMasRecientes() {
        val lista = (1..15L).shuffled().map { anuncio("a$it", it) }
        val resultado = recientes(lista)
        assertEquals(10, resultado.size)
        assertEquals((1..10L).map { "a$it" }, resultado.map { it.id })
    }

    /** Sin anuncios la sección queda vacía y muestra «No se encontraron anuncios» (criterio 6). */
    @Test
    fun listaVacia_daVacia() = assertTrue(recientes(emptyList()).isEmpty())

    /** El límite se puede cambiar. */
    @Test
    fun otroLimite_seRespeta() {
        val lista = (1..5L).map { anuncio("a$it", it) }
        assertEquals(listOf("a1", "a2"), recientes(lista, limite = 2).map { it.id })
    }
}
