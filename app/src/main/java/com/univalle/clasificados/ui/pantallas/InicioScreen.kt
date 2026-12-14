package com.univalle.clasificados.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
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
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.ui.componentes.Buscador
import com.univalle.clasificados.ui.componentes.EstadoCargando
import com.univalle.clasificados.ui.componentes.EstadoSinResultados
import com.univalle.clasificados.ui.componentes.IconosClarosEnBarraDeEstado
import com.univalle.clasificados.ui.componentes.TarjetaAnuncio
import com.univalle.clasificados.ui.componentes.TarjetaMosaico
import com.univalle.clasificados.ui.componentes.TarjetaMosaicoMasCategorias
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.ui.theme.EncabezadoInicioClaroDesde
import com.univalle.clasificados.ui.theme.EncabezadoInicioClaroHasta
import com.univalle.clasificados.ui.theme.EncabezadoInicioOscuroDesde
import com.univalle.clasificados.ui.theme.EncabezadoInicioOscuroHasta
import com.univalle.clasificados.ui.theme.MarcaEncabezadoClaro
import com.univalle.clasificados.ui.theme.MarcaEncabezadoOscuro
import com.univalle.clasificados.viewmodel.EstadoRecientes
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

/** Etiqueta de pruebas de la franja que tapa la barra de estado cuando el encabezado subió (HU-25). */
const val FRANJA_BARRA_ESTADO_INICIO = "franja_barra_estado_inicio"

/** Esquinas inferiores de 24 dp del encabezado de Inicio (HU-24). */
private val FormaEncabezado = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

/**
 * Columnas lógicas de la cuadrícula de Inicio (HU-25): las categorías ocupan 2 (tres por renglón),
 * los anuncios 3 (dos por renglón) y el encabezado y los títulos las 6.
 */
private const val COLUMNAS = 6

/**
 * La cuadrícula no tiene separación propia: cada elemento lleva su mitad de la separación alrededor.
 * Las tarjetas de categoría quedan a 10 dp entre sí (HU-24) y las de anuncio a 12 dp, como en la
 * imagen de referencia. El margen de la cuadrícula (11 dp) más esa mitad deja ~16 dp a los lados.
 */
private val MitadSeparacionCategorias = 5.dp
private val MitadSeparacionAnuncios = 6.dp
private val MargenCuadricula = 11.dp

/** Clave del encabezado dentro de la cuadrícula, para saber si sigue detrás de la barra de estado. */
private const val CLAVE_ENCABEZADO = "encabezado"

/**
 * Pantalla 03 · Inicio, versión 5.0. Diseño según las imágenes de `DOCUMENTACION/Diseno Inicio v5`
 * (decisión de Oscar del 12/12/2026: para el Inicio v5 mandan esas imágenes y no Figma).
 *
 * - HU-24 · Nuevo encabezado y mosaico de categorías en Inicio (RF-10, RF-11, RF-33, RNF-11):
 *   encabezado azul con «Clasificados», «Hola, <primer nombre>» y el buscador de HU-15; «Categorías»
 *   con «Ver todas» y un mosaico de tres por renglón.
 * - HU-25 · Ver anuncios recientes en Inicio (RF-35, RF-13, RF-14, RF-15, RF-34): «Anuncios
 *   recientes» con los 10 más recientes de todas las categorías en tarjetas de dos por renglón;
 *   tocar una abre su detalle. Se piden otra vez cada vez que se abre Inicio.
 * - Todo va en una sola cuadrícula y se desplaza junto, encabezado incluido (elegido por Oscar el
 *   13/12/2026). Cuando el encabezado sube y deja de estar detrás de la barra de estado, una franja
 *   del color de fondo la tapa y sus íconos vuelven al color del tema, así ninguna foto queda
 *   debajo de la hora ni de la batería (RNF-10).
 * - HU-23: la capa desvanecida sobre la barra inferior y el espacio final de 130 dp.
 *
 * @param alAbrirCategoria abre el listado de la categoría tocada.
 * @param alVerTodas «Más categorías» y «Ver todas»: abren la pantalla 04 (RF-11).
 * @param alBuscar se llama con lo escrito al tocar la lupa del teclado, para abrir la 03b (HU-15).
 * Si el buscador está vacío o solo tiene espacios no pasa nada (aprobado por Oscar).
 * @param alAbrirAnuncio abre el detalle del anuncio tocado en «Anuncios recientes» (HU-25 · RF-14).
 */
@Composable
fun InicioScreen(
    alAbrirCategoria: (Categoria) -> Unit,
    alVerTodas: () -> Unit,
    alBuscar: (String) -> Unit = {},
    alAbrirAnuncio: (Anuncio) -> Unit = {},
    viewModel: InicioViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.reintentarSiFallo()
        viewModel.cargarRecientes()
    }
    InicioContenido(
        estado = estado,
        alCambiarBusqueda = viewModel::alCambiarBusqueda,
        alAbrirCategoria = alAbrirCategoria,
        alVerTodas = alVerTodas,
        alBuscar = alBuscar,
        alAbrirAnuncio = alAbrirAnuncio
    )
}

/**
 * Lo que se ve en Inicio a partir de un [InicioUiState], sin ViewModel ni Firebase, para poder
 * probarlo con cualquier nombre y cualquier lista de anuncios (HU-24, HU-25). Ver [InicioScreen].
 *
 * @param estado texto del buscador, categorías, primer nombre y sección de anuncios recientes.
 * @param alCambiarBusqueda se llama con cada cambio del buscador.
 */
@Composable
fun InicioContenido(
    estado: InicioUiState,
    alCambiarBusqueda: (String) -> Unit,
    alAbrirCategoria: (Categoria) -> Unit,
    alVerTodas: () -> Unit,
    alBuscar: (String) -> Unit = {},
    alAbrirAnuncio: (Anuncio) -> Unit = {}
) {
    val cuadricula = rememberLazyGridState()
    val altoBarra = WindowInsets.statusBars.getTop(LocalDensity.current)
    // Posición del encabezado en pantalla: (arriba, alto) en píxeles, o null si ya salió de la vista.
    val encabezado by remember(cuadricula) {
        derivedStateOf {
            cuadricula.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == CLAVE_ENCABEZADO }
                ?.let { it.offset.y to it.size.height }
        }
    }
    val posicion = encabezado
    // El encabezado azul todavía cubre toda la barra de estado.
    val encabezadoDetrasDeLaBarra = posicion != null && posicion.first + posicion.second >= altoBarra
    IconosClarosEnBarraDeEstado(activo = encabezadoDetrasDeLaBarra)
    val degradado = degradadoEncabezado()
    val fondo = MaterialTheme.colorScheme.background
    Box(modifier = Modifier.fillMaxSize()) {
        CuadriculaInicio(
            estado = estado,
            cuadricula = cuadricula,
            alCambiarBusqueda = alCambiarBusqueda,
            alAbrirCategoria = alAbrirCategoria,
            alVerTodas = alVerTodas,
            alBuscar = alBuscar,
            alAbrirAnuncio = alAbrirAnuncio
        )
        if (posicion == null || posicion.first < 0) {
            // Franja detrás de la barra de estado en cuanto Inicio se desplaza (HU-25 · RNF-10), para que
            // el saludo, el buscador o las fotos no queden debajo de la hora. Mientras el encabezado sigue
            // detrás de la barra, la franja repite su degradado en la misma posición y no se nota;
            // cuando ya salió, es del color de fondo.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .drawBehind {
                        if (encabezadoDetrasDeLaBarra && posicion != null) {
                            val (arriba, alto) = posicion
                            drawRect(
                                Brush.linearGradient(
                                    degradado,
                                    start = Offset(0f, arriba.toFloat()),
                                    end = Offset(size.width, (arriba + alto).toFloat())
                                )
                            )
                        } else {
                            drawRect(fondo)
                        }
                    }
                    .testTag(FRANJA_BARRA_ESTADO_INICIO)
            )
        }
        CapaDesvanecida()
    }
}

/** Colores del degradado del encabezado de Inicio (HU-24): #2563EB → #1D4ED8 en claro y #1E3A5F → #172A45 en oscuro. */
@Composable
private fun degradadoEncabezado(): List<Color> =
    if (ClasificadosTheme.colores.oscuro) {
        listOf(EncabezadoInicioOscuroDesde, EncabezadoInicioOscuroHasta)
    } else {
        listOf(EncabezadoInicioClaroDesde, EncabezadoInicioClaroHasta)
    }

/**
 * La cuadrícula de Inicio (HU-25): 6 columnas lógicas con el encabezado, «Categorías», el mosaico,
 * «Anuncios recientes» y sus tarjetas. Al final deja [AltoDesvanecidoInicio] libre (HU-23).
 */
@Composable
private fun CuadriculaInicio(
    estado: InicioUiState,
    cuadricula: LazyGridState,
    alCambiarBusqueda: (String) -> Unit,
    alAbrirCategoria: (Categoria) -> Unit,
    alVerTodas: () -> Unit,
    alBuscar: (String) -> Unit,
    alAbrirAnuncio: (Anuncio) -> Unit
) {
    val anchoCompleto: LazyGridItemSpanScope.() -> GridItemSpan =
        { GridItemSpan(maxLineSpan) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNAS),
        state = cuadricula,
        modifier = Modifier.fillMaxSize().testTag(CUADRICULA_INICIO),
        contentPadding = PaddingValues(start = MargenCuadricula, end = MargenCuadricula, bottom = AltoDesvanecidoInicio)
    ) {
        item(key = CLAVE_ENCABEZADO, span = anchoCompleto) {
            EncabezadoInicio(
                primerNombre = estado.primerNombre,
                textoBusqueda = estado.textoBusqueda,
                alCambiarBusqueda = alCambiarBusqueda,
                alBuscar = { estado.textoBusqueda.trim().takeIf { it.isNotEmpty() }?.let(alBuscar) },
                // El encabezado va de borde a borde: se estira el margen de la cuadrícula a cada lado.
                modifier = Modifier.layout { medible, restricciones ->
                    val extra = (MargenCuadricula * 2).roundToPx()
                    val ancho = restricciones.maxWidth + extra
                    val encabezado = medible.measure(restricciones.copy(minWidth = ancho, maxWidth = ancho))
                    layout(restricciones.maxWidth, encabezado.height) { encabezado.place(-extra / 2, 0) }
                }
            )
        }
        item(key = "titulo_categorias", span = anchoCompleto) {
            TituloCategorias(alVerTodas = alVerTodas)
        }
        items(estado.categorias, key = { it.id }, span = { GridItemSpan(2) }) { categoria ->
            TarjetaMosaico(
                categoria = categoria,
                alTocar = { alAbrirCategoria(categoria) },
                modifier = Modifier.padding(MitadSeparacionCategorias)
            )
        }
        item(key = "mas_categorias", span = { GridItemSpan(2) }) {
            TarjetaMosaicoMasCategorias(
                nombre = stringResource(R.string.categorias_mas),
                alTocar = alVerTodas,
                modifier = Modifier.padding(MitadSeparacionCategorias)
            )
        }
        item(key = "titulo_recientes", span = anchoCompleto) {
            // 20 dp desde el mosaico y 12 dp hasta las tarjetas, contando la mitad de separación de cada lado.
            Text(
                text = stringResource(R.string.inicio_recientes),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(
                    start = MitadSeparacionCategorias,
                    top = 20.dp - MitadSeparacionCategorias,
                    bottom = 12.dp - MitadSeparacionAnuncios
                )
            )
        }
        when (val recientes = estado.recientes) {
            EstadoRecientes.Cargando -> item(key = "recientes_cargando", span = anchoCompleto) {
                EstadoCargando(
                    descripcion = stringResource(R.string.listado_cargando),
                    modifier = Modifier.height(120.dp)
                )
            }
            EstadoRecientes.Vacio -> item(key = "recientes_vacio", span = anchoCompleto) {
                EstadoSinResultados(modifier = Modifier.padding(vertical = 24.dp))
            }
            // Sin internet la sección queda vacía; el aviso sale abajo (HU-21).
            EstadoRecientes.SinConexion -> Unit
            is EstadoRecientes.ConAnuncios -> items(
                recientes.anuncios,
                key = { "anuncio_${it.id}" },
                span = { GridItemSpan(3) }
            ) { anuncio ->
                TarjetaAnuncio(
                    anuncio = anuncio,
                    alTocar = { alAbrirAnuncio(anuncio) },
                    modifier = Modifier.padding(MitadSeparacionAnuncios)
                )
            }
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
    alBuscar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val oscuro = ClasificadosTheme.colores.oscuro
    val degradado = degradadoEncabezado()
    Column(
        modifier = modifier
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
 * «Categorías» con «Ver todas» (HU-24): 17 sp seminegrita y 13 sp del color principal.
 * La fila mide 48 dp por la zona táctil de «Ver todas» (RNF-12), con 12 dp sobre y bajo el texto:
 * 8 dp arriba dejan el título a 20 dp del encabezado, y se le quita abajo la mitad de separación
 * de las tarjetas para que quede a 12 dp de ellas.
 */
@Composable
private fun TituloCategorias(alVerTodas: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = MitadSeparacionCategorias, end = MitadSeparacionCategorias, top = 8.dp)
            .layout { medible, restricciones ->
                val fila = medible.measure(restricciones)
                val recorte = MitadSeparacionCategorias.roundToPx()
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
