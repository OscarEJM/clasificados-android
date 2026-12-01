package com.univalle.clasificados.util

/**
 * Lectura de los enlaces de las fotos guardados en los anuncios (HU-19 · Editar un anuncio).
 * Funciones puras, sin Android, para probarlas con JUnit.
 *
 * Un enlace se ve así: `https://…/storage/v1/object/public/anuncios-fotos/{uid}/{id}/3.jpg`.
 */
object EnlacesFotos {

    /** Nombre del bucket de Supabase donde están las fotos (sección 1.8). */
    const val BUCKET = "anuncios-fotos"

    /**
     * Ruta dentro del bucket («{uid}/{id}/3.jpg»), o `null` si el enlace no es de este bucket.
     * Se usa para borrar las fotos que el usuario quitó al editar.
     */
    fun ruta(enlace: String): String? =
        enlace.substringAfter("/$BUCKET/", missingDelimiterValue = "").substringBefore("?").ifEmpty { null }

    /**
     * Número de la foto («…/3.jpg» da 3), o 0 si no tiene número. Al editar, las fotos nuevas
     * siguen después del número más alto, para no pisar ninguna.
     */
    fun numero(enlace: String): Int =
        enlace.substringBefore("?").substringAfterLast("/").substringBefore(".").toIntOrNull() ?: 0
}
