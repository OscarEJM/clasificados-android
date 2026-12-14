package com.univalle.clasificados.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.univalle.clasificados.R
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.ui.componentes.Buscador
import com.univalle.clasificados.ui.componentes.TarjetaCategoria
import com.univalle.clasificados.ui.componentes.TarjetaMasCategorias
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.viewmodel.InicioViewModel

/**
 * Alto de la capa que desvanece el contenido de Inicio antes de llegar al botón «Publicar»
 * (HU-23 · Separar el contenido del botón Publicar en Inicio). Es también el espacio libre al
 * final de la cuadrícula, para que al desplazarse hasta el final el último elemento quede
 * completo y visible por encima de la capa y del botón.
 */
val AltoDesvanecidoInicio: Dp = 130.dp

/**
 * Parte de la capa donde el degradado ya es del color de fondo: de transparente arriba a
 * opaco en el 40 % de su alto, y opaco desde ahí hasta la barra inferior (diseño Inicio v5, HU-23).
 */
private const val INICIO_OPACO_DESDE = 0.4f

/** Etiqueta de pruebas de la capa desvanecida de Inicio (HU-23). */
const val CAPA_DESVANECIDA_INICIO = "capa_desvanecida_inicio"

/** Etiqueta de pruebas de la cuadrícula de Inicio (HU-23). */
const val CUADRICULA_INICIO = "cuadricula_inicio"

/**
 * Pantalla 03 · Inicio de Figma (HU-06 · Explorar categorías: RF-10 y RNF-11).
 * Muestra «Clasificados» con su lema, el buscador (busca por título desde HU-15), el título «Categorías» con «Ver todas» y una
 * cuadrícula de dos por renglón con las 5 categorías principales y «Más categorías».
 * Las tarjetas solo tienen ícono y nombre.
 *
 * Desde HU-23 · Separar el contenido del botón Publicar en Inicio (RF-10, RNF-10, RNF-14), sobre la
 * barra inferior hay una capa de [AltoDesvanecidoInicio] con un degradado vertical que va de
 * transparente al color de fondo del tema (claro u oscuro), así ninguna tarjeta queda a la altura
 * del botón «Publicar». La capa no recibe toques: la cuadrícula se sigue desplazando por debajo y el
 * botón «Publicar» se toca igual. Al final de la cuadrícula queda el mismo alto libre, para que el
 * último elemento termine por encima de la capa. Referencia: imágenes de `DOCUMENTACION/Diseno Inicio v5`
 * (decisión de Oscar del 12/12/2026: para el Inicio v5 mandan esas imágenes y no Figma).
 *
 * @param alAbrirCategoria abre el listado de la categoría tocada.
 * @param alVerTodas «Más categorías» y «Ver todas»: abren la pantalla 04 (RF-11).
 * @param alBuscar se llama con lo escrito al tocar la lupa del teclado, para abrir la 03b (HU-15).
 * Si el buscador está vacío o solo tiene espacios no pasa nada (aprobado por Oscar).
 */
@Composable
fun InicioScreen(
    alAbrirCategoria: (Categoria) -> Unit,
    alVerTodas: () -> Unit,
    alBuscar: (String) -> Unit = {},
    viewModel: InicioViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val colores = MaterialTheme.colorScheme

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().testTag(CUADRICULA_INICIO),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = AltoDesvanecidoInicio),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado, buscador y título de sección ocupan las dos columnas, separados 20 dp (Figma).
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Column(
                        modifier = Modifier.padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = colores.primary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.bienvenida_lema),
                            color = ClasificadosTheme.colores.textoSecundario,
                            fontSize = 14.sp
                        )
                    }
                    Buscador(
                        valor = estado.textoBusqueda,
                        alCambiar = viewModel::alCambiarBusqueda,
                        ejemplo = stringResource(R.string.inicio_buscador),
                        alBuscar = { estado.textoBusqueda.trim().takeIf { it.isNotEmpty() }?.let(alBuscar) }
                    )
                    // La fila mide 48 dp por la zona táctil de «Ver todas» (12 dp sobre y bajo el texto):
                    // con 8 dp arriba el texto queda a 20 dp del buscador, como en Figma.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.inicio_categorias),
                            color = colores.onBackground,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        // Zona táctil de 48 dp (RNF-12) alrededor del texto «Ver todas».
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button, onClick = alVerTodas),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = stringResource(R.string.inicio_ver_todas),
                                color = colores.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
            items(estado.categorias, key = { it.id }) { categoria ->
                TarjetaCategoria(categoria = categoria, alTocar = { alAbrirCategoria(categoria) })
            }
            item(key = "mas_categorias") {
                TarjetaMasCategorias(
                    nombre = stringResource(R.string.categorias_mas),
                    alTocar = alVerTodas
                )
            }
        }
        // Capa desvanecida sobre la barra inferior (HU-23). Solo dibuja: no tiene clickable ni
        // pointerInput, así los toques y el desplazamiento pasan a la cuadrícula y al botón «Publicar».
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(AltoDesvanecidoInicio)
                .testTag(CAPA_DESVANECIDA_INICIO)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        INICIO_OPACO_DESDE to colores.background,
                        1f to colores.background
                    )
                )
        )
    }
}
