package com.univalle.clasificados.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.univalle.clasificados.R
import com.univalle.clasificados.ui.theme.ClasificadosTheme

/** Etiqueta del diálogo, para las pruebas automáticas (HU-20). */
const val DIALOGO_ELIMINAR = "dialogo_eliminar"

/**
 * Pantalla 15 · Diálogo eliminar anuncio (HU-20 · Eliminar un anuncio; RF-30, RN-16), según Figma:
 * tarjeta de 312 dp con esquinas de 28 dp sobre el fondo oscurecido; círculo gris de 56 dp con la
 * papelera roja de 28 dp; «¿Eliminar anuncio?» (20 sp); el texto con el nombre del anuncio
 * (14 sp, centrado) y los botones «Cancelar» y «Eliminar» (rojo).
 *
 * Mientras se borra, «Eliminar» muestra el circulito, «Cancelar» se apaga y el diálogo no se
 * cierra al tocar fuera. Si el borrado falla, el mensaje aparece en rojo dentro del diálogo.
 *
 * @param titulo título del anuncio, que va entre comillas en el texto.
 * @param error mensaje si el borrado falló, o `null`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoEliminar(
    titulo: String,
    eliminando: Boolean,
    error: String?,
    alCancelar: () -> Unit,
    alEliminar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    BasicAlertDialog(
        onDismissRequest = alCancelar,
        properties = DialogProperties(dismissOnBackPress = !eliminando, dismissOnClickOutside = !eliminando)
    ) {
        Column(
            modifier = Modifier
                .width(312.dp)
                .background(colores.surface, RoundedCornerShape(28.dp))
                .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 20.dp)
                .testTag(DIALOGO_ELIMINAR),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp).background(colores.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_eliminar),
                    contentDescription = null,
                    tint = colores.error,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                stringResource(R.string.eliminar_titulo),
                color = colores.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.eliminar_texto, titulo),
                color = ClasificadosTheme.colores.textoSecundario,
                fontSize = 14.sp,
                lineHeight = 19.6.sp,
                textAlign = TextAlign.Center
            )
            error?.let { Text(it, color = colores.error, fontSize = 13.sp, textAlign = TextAlign.Center) }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BotonSecundario(
                    texto = stringResource(R.string.eliminar_cancelar),
                    alTocar = alCancelar,
                    modifier = Modifier.weight(1f),
                    habilitado = !eliminando
                )
                BotonPrincipal(
                    texto = stringResource(R.string.eliminar_confirmar),
                    cargando = eliminando,
                    alTocar = alEliminar,
                    modifier = Modifier.weight(1f),
                    color = colores.error,
                    descripcionCargando = stringResource(R.string.eliminar_eliminando)
                )
            }
        }
    }
}
