package com.univalle.clasificados.viewmodel

import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.util.FiltrosAnuncios

/**
 * Estado de la hoja inferior «Filtros» mientras está abierta (pantallas 06 y 06b de Figma;
 * HU-17 · Filtrar y ordenar el listado). Lo usan la 05 · Anuncios de categoría y la 03b ·
 * Resultados de búsqueda.
 *
 * @property borrador lo que el usuario va eligiendo; se aplica al listado solo al tocar
 * «Aplicar filtros» (RF-18).
 * @property errorPrecio «El precio mínimo no puede ser mayor que el máximo» si el rango es
 * inválido (06b, RF-19), o `null`.
 */
data class HojaFiltrosUiState(
    val borrador: FiltrosAnuncios,
    val errorPrecio: String? = null
)

/** Lo que muestra un listado: la 05b «No se encontraron anuncios» si no queda ninguno (RF-15). */
internal fun cargaDe(anuncios: List<Anuncio>): CargaAnuncios =
    if (anuncios.isEmpty()) CargaAnuncios.Vacio else CargaAnuncios.ConResultados(anuncios)
