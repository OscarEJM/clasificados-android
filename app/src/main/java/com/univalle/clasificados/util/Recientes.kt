package com.univalle.clasificados.util

import com.univalle.clasificados.model.Anuncio

/** Cuántos anuncios muestra la sección «Anuncios recientes» de Inicio (HU-25 · RF-35, criterio 3). */
const val LIMITE_RECIENTES = 10

/**
 * Anuncios de la sección «Anuncios recientes» de Inicio (HU-25 · Ver anuncios recientes en Inicio,
 * RF-35, RN-13): los ordena del más reciente al más antiguo por fecha de publicación y deja solo
 * los primeros [limite]. Función pura, sin Android, para probarla con JUnit.
 *
 * Un anuncio sin fecha (recién creado, antes de que el servidor la ponga) va primero, porque es
 * el que se acaba de publicar.
 *
 * @param anuncios anuncios de todas las categorías, en cualquier orden.
 * @param limite máximo de anuncios; por defecto [LIMITE_RECIENTES].
 * @return a lo sumo [limite] anuncios, del más reciente al más antiguo; vacía si no hay anuncios.
 */
fun recientes(anuncios: List<Anuncio>, limite: Int = LIMITE_RECIENTES): List<Anuncio> =
    anuncios
        .sortedByDescending { it.fechaPublicacion?.toDate()?.time ?: Long.MAX_VALUE }
        .take(limite.coerceAtLeast(0))
