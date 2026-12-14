package com.univalle.clasificados.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.univalle.clasificados.R
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.ui.theme.ClasificadosTheme

/** Esquinas de 14 dp de las tarjetas del mosaico (HU-24). */
private val FormaMosaico = RoundedCornerShape(14.dp)

/** Opacidad del color del ícono que forma el fondo de la tarjeta en modo oscuro (sección 1.4). */
private const val OPACIDAD_FONDO_OSCURO = 0.18f

/**
 * Tarjeta del mosaico de categorías de Inicio v5 (HU-24 · Nuevo encabezado y mosaico de categorías
 * en Inicio, RF-10 y RNF-11): 80 dp de alto, esquinas de 14 dp, toda la tarjeta del color de la
 * categoría, ícono de 28 dp y el nombre en 12 sp seminegrita centrado, sin descripción.
 * Ocupa todo el ancho de su columna; la cuadrícula de Inicio es de tres por renglón.
 *
 * @param nombre texto bajo el ícono.
 * @param icono ícono de Figma.
 * @param fondo color de toda la tarjeta.
 * @param colorIcono color del ícono.
 * @param alTocar se llama al tocar la tarjeta.
 */
@Composable
fun TarjetaMosaico(
    nombre: String,
    @DrawableRes icono: Int,
    fondo: Color,
    colorIcono: Color,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(FormaMosaico)
            .background(fondo)
            .clickable(role = Role.Button, onClick = alTocar)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(icono),
            contentDescription = null,
            tint = colorIcono,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = nombre,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tarjeta del mosaico para una [Categoria] (HU-24), con los colores de la imagen de referencia:
 * en claro, el fondo suave y el ícono de color de la sección 1.4; en oscuro, el color aclarado del
 * ícono al 18 % de fondo y el ícono de ese mismo color (Oscar pidió usar el color de la imagen, y
 * coincide con este: Vivienda da #19352D sobre el fondo oscuro en los dos casos).
 */
@Composable
fun TarjetaMosaico(
    categoria: Categoria,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val oscuro = ClasificadosTheme.colores.oscuro
    TarjetaMosaico(
        nombre = categoria.nombre,
        icono = categoria.icono,
        fondo = if (oscuro) Color(categoria.iconoOscuro).copy(alpha = OPACIDAD_FONDO_OSCURO) else Color(categoria.fondoClaro),
        colorIcono = Color(if (oscuro) categoria.iconoOscuro else categoria.iconoClaro),
        alTocar = alTocar,
        modifier = modifier
    )
}

/**
 * Tarjeta «Más categorías» del mosaico (HU-24): fondo superficie-variante e ícono neutro.
 * Abre la pantalla 04 · Todas las categorías (RF-11).
 */
@Composable
fun TarjetaMosaicoMasCategorias(
    nombre: String,
    alTocar: () -> Unit,
    modifier: Modifier = Modifier
) {
    TarjetaMosaico(
        nombre = nombre,
        icono = R.drawable.ic_categorias_tarjeta,
        fondo = MaterialTheme.colorScheme.surfaceVariant,
        colorIcono = ClasificadosTheme.colores.iconoNeutro,
        alTocar = alTocar,
        modifier = modifier
    )
}
