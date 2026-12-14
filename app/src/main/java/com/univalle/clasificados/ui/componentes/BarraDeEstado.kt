package com.univalle.clasificados.ui.componentes

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.univalle.clasificados.ui.theme.ClasificadosTheme

/**
 * Cuántas pantallas con fondo azul detrás de la barra de estado se están mostrando ahora. Al pasar
 * de una a otra (por ejemplo de 00 · Bienvenida a Inicio) las dos se ven un momento a la vez, y la
 * que se va no debe devolver los íconos oscuros mientras la otra sigue en pantalla (HU-24).
 * Solo se usa desde el hilo principal.
 */
private var pantallasConIconosClaros = 0

/**
 * Pone blancos los íconos de la barra de estado mientras se ve una pantalla con fondo azul detrás
 * de ella (00 · Bienvenida, HU-03, y el encabezado de Inicio, HU-24). Cuando ya no queda ninguna de
 * esas pantallas, los íconos vuelven al color del tema: oscuros en claro y blancos en oscuro.
 *
 * @param activo `false` cuando el fondo azul ya no está detrás de la barra de estado, por ejemplo
 * cuando el encabezado de Inicio subió al desplazarse (HU-25): los íconos vuelven al color del tema.
 */
@Composable
fun IconosClarosEnBarraDeEstado(activo: Boolean = true) {
    val vista = LocalView.current
    if (vista.isInEditMode) return
    val oscuro = ClasificadosTheme.colores.oscuro
    DisposableEffect(vista, oscuro, activo) {
        val ventana = (vista.context as? Activity)?.window
        if (!activo || ventana == null) return@DisposableEffect onDispose { }
        val controlador = WindowCompat.getInsetsController(ventana, vista)
        pantallasConIconosClaros++
        controlador.isAppearanceLightStatusBars = false
        onDispose {
            pantallasConIconosClaros--
            if (pantallasConIconosClaros == 0) controlador.isAppearanceLightStatusBars = !oscuro
        }
    }
}
