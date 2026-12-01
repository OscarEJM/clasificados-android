package com.univalle.clasificados.ui.pantallas

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.univalle.clasificados.R
import com.univalle.clasificados.model.Anuncio
import com.univalle.clasificados.ui.componentes.DialogoEliminar
import com.univalle.clasificados.ui.componentes.EspacioBotonPublicar
import com.univalle.clasificados.ui.componentes.EstadoCargando
import com.univalle.clasificados.ui.componentes.EstadoSinConexion
import com.univalle.clasificados.ui.componentes.EstadoSinResultados
import com.univalle.clasificados.ui.componentes.TarjetaAnuncio
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.viewmodel.CargaAnuncios
import com.univalle.clasificados.viewmodel.MisAnunciosViewModel

/** Etiqueta de la cuadrícula de Mis anuncios, para las pruebas automáticas (HU-18). */
const val CUADRICULA_MIS_ANUNCIOS = "cuadricula_mis_anuncios"

/**
 * Pantalla 13 · Mis anuncios y estado 13b · Mis anuncios vacío (HU-18 · Ver mis anuncios; RF-28),
 * según Figma.
 *
 * Arriba «Mis anuncios» (18 sp, sin flecha atrás: es una pestaña). Debajo «Tienes N anuncios
 * publicados» y los anuncios del usuario con sesión en dos por renglón, cada uno con la tarjeta
 * de siempre y, debajo, los botones «Editar» (azul) y «Eliminar» (rojo). Tocar la tarjeta abre
 * su detalle. «Editar» abre el formulario de Editar (HU-19) y «Eliminar» el diálogo de la pantalla 15
 * (HU-20 · Eliminar un anuncio), que borra el anuncio con sus fotos y lo quita de la lista.
 *
 * Otros estados: circulito azul mientras carga, la 13b «Aún no has publicado anuncios» y el
 * mensaje de RN-18 sin internet. La lista se vuelve a pedir cada vez que se abre la pestaña.
 *
 * @param alAbrirAnuncio abre la pantalla 07 · Detalle del anuncio tocado.
 * @param alEditar «Editar»: abre el formulario de Editar con ese anuncio (HU-19).
 */
@Composable
fun MisAnunciosScreen(
    alAbrirAnuncio: (Anuncio) -> Unit,
    alEditar: (Anuncio) -> Unit = {},
    viewModel: MisAnunciosViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.cargar() }

    // Pantalla 15 · Diálogo eliminar anuncio (HU-20).
    estado.porEliminar?.let { anuncio ->
        DialogoEliminar(
            titulo = anuncio.titulo,
            eliminando = estado.eliminando,
            error = estado.errorEliminar,
            alCancelar = viewModel::cancelarEliminar,
            alEliminar = viewModel::confirmarEliminar
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra superior de Figma: solo el título, 16 dp a la izquierda y 56 dp de alto.
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.pestana_mis_anuncios),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        when (val carga = estado.carga) {
            CargaAnuncios.Cargando ->
                EstadoCargando(stringResource(R.string.mis_anuncios_cargando), Modifier.weight(1f))
            CargaAnuncios.Error -> EstadoSinConexion(Modifier.weight(1f))
            // HU-21: sin internet el espacio queda vacío y el mensaje sale en el aviso de abajo (05c).
            CargaAnuncios.SinConexion -> Spacer(Modifier.weight(1f))
            CargaAnuncios.Vacio -> EstadoSinResultados(
                modifier = Modifier.weight(1f),
                icono = R.drawable.ic_mis_anuncios,
                texto = stringResource(R.string.mis_anuncios_vacio)
            )
            is CargaAnuncios.ConResultados -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = EspacioBotonPublicar),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).testTag(CUADRICULA_MIS_ANUNCIOS)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.mis_anuncios_contador, carga.anuncios.size),
                            color = ClasificadosTheme.colores.textoSecundario,
                            fontSize = 13.sp,
                            // Con el espacio de 12 de la cuadrícula suma los 16 dp de Figma.
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(carga.anuncios, key = { it.id }) { anuncio ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TarjetaAnuncio(
                                anuncio = anuncio,
                                alTocar = { alAbrirAnuncio(anuncio) },
                                modifier = Modifier.testTag(TARJETA_ANUNCIO)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BotonAccion(
                                    texto = stringResource(R.string.mis_anuncios_editar),
                                    icono = R.drawable.ic_editar,
                                    color = MaterialTheme.colorScheme.primary,
                                    alTocar = { alEditar(anuncio) },
                                    modifier = Modifier.weight(1f)
                                )
                                BotonAccion(
                                    texto = stringResource(R.string.mis_anuncios_eliminar),
                                    icono = R.drawable.ic_eliminar,
                                    color = MaterialTheme.colorScheme.error,
                                    alTocar = { viewModel.pedirEliminar(anuncio) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Botón «Editar» o «Eliminar» de la pantalla 13: 36 dp de alto, esquinas de 18 dp, fondo
 * superficie con borde, ícono de 16 dp y texto de 12 sp del mismo color. Material 3 le da
 * además la zona táctil de 48 dp (RNF-12).
 */
@Composable
private fun BotonAccion(
    texto: String,
    @DrawableRes icono: Int,
    color: Color,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = alTocar,
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ClasificadosTheme.colores.borde),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = color
        ),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        Icon(painter = painterResource(icono), contentDescription = null, modifier = Modifier.size(16.dp))
        Text(
            texto,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}
