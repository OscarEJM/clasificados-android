package com.univalle.clasificados.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.univalle.clasificados.R
import com.univalle.clasificados.ui.theme.ClasificadosTheme

/** Forma de la caja: esquinas de 12 dp, igual que el componente «Campo de texto» de Figma. */
private val FormaCaja = RoundedCornerShape(12.dp)

/**
 * Lista desplegable con el estilo de «Campo de texto» de Figma: etiqueta (13 sp), caja de 48 dp
 * con borde, esquinas de 12 dp, el texto elegido (o el ejemplo en gris) y la flecha hacia abajo
 * `ic_chevron_abajo`. Al tocarla se abre la lista de [opciones]; la elegida se ve en azul.
 *
 * Se usa para la ciudad del paso 4 de Publicar (HU-14) y para las cuatro listas de la hoja de
 * filtros (HU-17 · Filtrar y ordenar el listado).
 *
 * @param texto lo que se ve en la caja: la opción elegida, o el ejemplo si [esEjemplo].
 * @param seleccionada posición de la opción elegida en [opciones], o -1 si no hay ninguna.
 * @param error mensaje en color *error* debajo de la caja, con el borde también en *error*.
 */
@Composable
fun Selector(
    etiqueta: String,
    texto: String,
    opciones: List<String>,
    seleccionada: Int,
    alElegir: (Int) -> Unit,
    modifier: Modifier = Modifier,
    esEjemplo: Boolean = false,
    error: String? = null,
    habilitado: Boolean = true
) {
    val colores = MaterialTheme.colorScheme
    val extra = ClasificadosTheme.colores
    var abierta by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(etiqueta, color = colores.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(FormaCaja)
                    .background(colores.surface)
                    .border(1.dp, if (error != null) colores.error else extra.borde, FormaCaja)
                    .clickable(enabled = habilitado, role = Role.DropdownList) { abierta = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = texto,
                    color = if (esEjemplo) extra.textoSecundario else colores.onSurface,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_abajo),
                    contentDescription = null,
                    tint = colores.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = abierta,
                onDismissRequest = { abierta = false },
                containerColor = colores.surface
            ) {
                opciones.forEachIndexed { indice, opcion ->
                    val elegida = indice == seleccionada
                    DropdownMenuItem(
                        text = {
                            Text(
                                opcion,
                                fontSize = 15.sp,
                                color = if (elegida) colores.primary else colores.onSurface,
                                fontWeight = if (elegida) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            alElegir(indice)
                            abierta = false
                        }
                    )
                }
            }
        }
        if (error != null) Text(error, color = colores.error, fontSize = 12.sp)
    }
}
