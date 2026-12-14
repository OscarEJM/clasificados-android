package com.univalle.clasificados.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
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
import com.univalle.clasificados.ui.componentes.IconosClarosEnBarraDeEstado
import com.univalle.clasificados.ui.componentes.TarjetaMosaico
import com.univalle.clasificados.ui.componentes.TarjetaMosaicoMasCategorias
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.ui.theme.EncabezadoInicioClaroDesde
import com.univalle.clasificados.ui.theme.EncabezadoInicioClaroHasta
import com.univalle.clasificados.ui.theme.EncabezadoInicioOscuroDesde
import com.univalle.clasificados.ui.theme.EncabezadoInicioOscuroHasta
import com.univalle.clasificados.ui.theme.MarcaEncabezadoClaro
import com.univalle.clasificados.ui.theme.MarcaEncabezadoOscuro
import com.univalle.clasificados.viewmodel.InicioUiState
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

/** Etiqueta de pruebas del encabezado azul de Inicio (HU-24). */
const val ENCABEZADO_INICIO = "encabezado_inicio"

/** Esquinas inferiores de 24 dp del encabezado de Inicio (HU-24). */
private val FormaEncabezado = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

/** Separación entre las tarjetas del mosaico, a lo ancho y a lo alto (HU-24). */
private val SeparacionMosaico = 10.dp

/**
 * Pantalla 03 · Inicio, versión 5.0 (HU-24 · Nuevo encabezado y mosaico de categorías en Inicio:
 * RF-10, RF-11, RF-33, RNF-11 y RNF-14). Diseño según las imágenes de `DOCUMENTACION/Diseno Inicio v5`
 * (decisión de Oscar del 12/12/2026: para el Inicio v5 mandan esas imágenes y no Figma).
 *
 * Arriba, un encabezado azul fijo (no se desplaza, así ninguna tarjeta pasa por debajo de la barra
 * de estado, RNF-10) con «Clasificados», el saludo «Hola, <primer nombre>» (o «Hola» sin nombre) y el
 * buscador de HU-15. Debajo, «Categorías» con «Ver todas» y un mosaico de tres por renglón con las
 * 5 categorías principales y «Más categorías», cada tarjeta del color de su categoría.
 * Sobre la barra inferior sigue la capa desvanecida de HU-23.
 *
 * Al entrar a la pantalla, si el nombre no se pudo traer antes, se pide otra vez.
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
    LaunchedEffect(Unit) { viewModel.reintentarSiFallo() }
    IconosClarosEnBarraDeEstado()
    InicioContenido(
        estado = estado,
        alCambiarBusqueda = viewModel::alCambiarBusqueda,
        alAbrirCategoria = alAbrirCategoria,
        alVerTodas = alVerTodas,
        alBuscar = alBuscar
    )
}

/**
 * Lo que se ve en Inicio a partir de un [InicioUiState], sin ViewModel ni Firebase, para poder
 * probarlo con cualquier nombre (HU-24). Ver [InicioScreen].
 *
 * @param estado texto del buscador, categorías principales y primer nombre del saludo.
 * @param alCambiarBusqueda se llama con cada cambio del buscador.
 */
@Composable
fun InicioContenido(
    estado: InicioUiState,
    alCambiarBusqueda: (String) -> Unit,
    alAbrirCategoria: (Categoria) -> Unit,
    alVerTodas: () -> Unit,
    alBuscar: (String) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        EncabezadoInicio(
            primerNombre = estado.primerNombre,
            textoBusqueda = estado.textoBusqueda,
            alCambiarBusqueda = alCambiarBusqueda,
            alBuscar = { estado.textoBusqueda.trim().takeIf { it.isNotEmpty() }?.let(alBuscar) }
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            MosaicoCategorias(
                categorias = estado.categorias,
                alAbrirCategoria = alAbrirCategoria,
                alVerTodas = alVerTodas
            )
            CapaDesvanecida()
        }
    }
}

/**
 * Encabezado azul de Inicio v5 (HU-24): degradado diagonal (#2563EB → #1D4ED8 en claro y
 * #1E3A5F → #172A45 en oscuro) con esquinas inferiores de 24 dp, que se extiende detrás de la
 * barra de estado pero deja su contenido debajo de ella (RNF-10). Dentro, con 16 dp a los lados:
 * «Clasificados» en 13 sp negrita, el saludo en 22 sp negrita y el buscador de 48 dp (blanco con
 * sombra suave en claro; superficie-variante sin sombra en oscuro), con 16 dp abajo.
 *
 * @param primerNombre primer nombre para el saludo; vacío → «Hola».
 */
@Composable
private fun EncabezadoInicio(
    primerNombre: String,
    textoBusqueda: String,
    alCambiarBusqueda: (String) -> Unit,
    alBuscar: () -> Unit
) {
    val oscuro = ClasificadosTheme.colores.oscuro
    val degradado = if (oscuro) {
        listOf(EncabezadoInicioOscuroDesde, EncabezadoInicioOscuroHasta)
    } else {
        listOf(EncabezadoInicioClaroDesde, EncabezadoInicioClaroHasta)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(ENCABEZADO_INICIO)
            .clip(FormaEncabezado)
            // linearGradient sin puntos va de la esquina superior izquierda a la inferior derecha.
            .background(Brush.linearGradient(degradado))
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = if (oscuro) MarcaEncabezadoOscuro else MarcaEncabezadoClaro,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (primerNombre.isEmpty()) {
                stringResource(R.string.inicio_saludo)
            } else {
                stringResource(R.string.inicio_saludo_nombre, primerNombre)
            },
            color = if (oscuro) MaterialTheme.colorScheme.onBackground else Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Buscador(
            valor = textoBusqueda,
            alCambiar = alCambiarBusqueda,
            ejemplo = stringResource(R.string.inicio_buscador),
            alBuscar = alBuscar,
            fondo = if (oscuro) MaterialTheme.colorScheme.surfaceVariant else Color.White,
            modifier = if (oscuro) Modifier else Modifier.shadow(6.dp, RoundedCornerShape(24.dp))
        )
    }
}

/**
 * Título «Categorías» con «Ver todas» y el mosaico de tres por renglón (HU-24): las 5 categorías
 * principales y «Más categorías», separadas 10 dp. Al final deja [AltoDesvanecidoInicio] libre (HU-23).
 */
@Composable
private fun MosaicoCategorias(
    categorias: List<Categoria>,
    alAbrirCategoria: (Categoria) -> Unit,
    alVerTodas: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().testTag(CUADRICULA_INICIO),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = AltoDesvanecidoInicio),
        horizontalArrangement = Arrangement.spacedBy(SeparacionMosaico),
        verticalArrangement = Arrangement.spacedBy(SeparacionMosaico)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            // La fila mide 48 dp por la zona táctil de «Ver todas» (RNF-12), con 12 dp sobre y bajo
            // el texto: 8 dp arriba dejan el título a 20 dp del encabezado, y se le quitan 10 dp
            // abajo (la separación del mosaico) para que quede a 12 dp de las tarjetas.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .layout { medible, restricciones ->
                        val fila = medible.measure(restricciones)
                        val recorte = SeparacionMosaico.roundToPx()
                        layout(fila.width, (fila.height - recorte).coerceAtLeast(0)) { fila.place(0, 0) }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.inicio_categorias),
                    color = colores.onBackground,
                    fontSize = 17.sp,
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        items(categorias, key = { it.id }) { categoria ->
            TarjetaMosaico(categoria = categoria, alTocar = { alAbrirCategoria(categoria) })
        }
        item(key = "mas_categorias") {
            TarjetaMosaicoMasCategorias(
                nombre = stringResource(R.string.categorias_mas),
                alTocar = alVerTodas
            )
        }
    }
}

/**
 * Capa desvanecida sobre la barra inferior (HU-23 · Separar el contenido del botón Publicar en Inicio,
 * RF-10, RNF-10, RNF-14): [AltoDesvanecidoInicio] de alto, degradado vertical de transparente al color
 * de fondo del tema, opaco desde el 40 %. Solo dibuja: no tiene clickable ni pointerInput, así los
 * toques y el desplazamiento pasan a la cuadrícula y al botón «Publicar».
 */
@Composable
private fun BoxScope.CapaDesvanecida() {
    val fondo = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(AltoDesvanecidoInicio)
            .testTag(CAPA_DESVANECIDA_INICIO)
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    INICIO_OPACO_DESDE to fondo,
                    1f to fondo
                )
            )
    )
}
