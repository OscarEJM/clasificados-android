package com.univalle.clasificados.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Etiqueta del aviso de abajo, para las pruebas automáticas (HU-21). */
const val AVISO_ABAJO = "aviso_abajo"

/**
 * «Aviso sin conexión» de la pantalla 05c de Figma (HU-21 · Avisar cuando no hay conexión;
 * RF-34, RN-18): caja de 328 dp de ancho (16 dp a cada lado), esquinas de 12 dp, fondo del color
 * *texto* y el mensaje en 14 sp del color *fondo*, así en modo oscuro se ve al revés (clara con
 * letra oscura). Es el Snackbar del `Scaffold` de la app, con el diseño de Figma.
 */
@Composable
fun AvisoAbajo(datos: SnackbarData) {
    val colores = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(colores.onBackground, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(AVISO_ABAJO)
    ) {
        Text(datos.visuals.message, color = colores.background, fontSize = 14.sp)
    }
}
