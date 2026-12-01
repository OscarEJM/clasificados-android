package com.univalle.clasificados.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.univalle.clasificados.R
import com.univalle.clasificados.model.Ciudad
import com.univalle.clasificados.ui.componentes.CampoTexto
import com.univalle.clasificados.ui.componentes.Selector
import com.univalle.clasificados.viewmodel.PublicarUiState
import com.univalle.clasificados.viewmodel.PublicarViewModel

/**
 * Paso 4 · Ubicación y contacto (pantallas 11 y 11b de Figma; HU-14 · Publicar anuncio:
 * ubicación, contacto y confirmación; RF-25).
 *
 * - «Ciudad *»: caja con la flecha hacia abajo que abre la lista de las 10 ciudades (sección 1.4).
 * - «Email *»: correo de contacto, prellenado con el de la cuenta (aprobado por Oscar).
 * - «Teléfono (opcional)»: prellenado con el del registro si existe (RN-11), con la ayuda de la 1.5.
 *
 * Los errores aparecen al tocar «Publicar anuncio». Mientras se publica (11b) los campos no se
 * pueden cambiar. Si la publicación falla, el mensaje se ve debajo de los campos en color *error*
 * (Figma no tiene pantalla para ese caso).
 */
@Composable
fun PasoUbicacion(estado: PublicarUiState, viewModel: PublicarViewModel) {
    val habilitado = !estado.publicando
    TituloPaso(stringResource(R.string.publicar_p4_titulo), stringResource(R.string.publicar_p4_subtitulo))
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val ciudad = estado.borrador.ciudad
        Selector(
            etiqueta = stringResource(R.string.publicar_campo_ciudad),
            texto = ciudad?.nombre ?: stringResource(R.string.publicar_campo_ciudad_ejemplo),
            esEjemplo = ciudad == null,
            opciones = Ciudad.entries.map { it.nombre },
            seleccionada = ciudad?.ordinal ?: -1,
            alElegir = { viewModel.elegirCiudad(Ciudad.entries[it]) },
            error = estado.errorCiudad,
            habilitado = habilitado
        )
        CampoTexto(
            etiqueta = stringResource(R.string.publicar_campo_correo),
            valor = estado.borrador.correo,
            alCambiar = viewModel::alCambiarCorreo,
            ejemplo = stringResource(R.string.publicar_campo_correo_ejemplo),
            icono = R.drawable.ic_correo,
            error = estado.errorCorreo,
            tipoTeclado = KeyboardType.Email,
            habilitado = habilitado
        )
        CampoTexto(
            etiqueta = stringResource(R.string.publicar_campo_telefono),
            valor = estado.borrador.telefono,
            alCambiar = viewModel::alCambiarTelefono,
            ejemplo = stringResource(R.string.publicar_campo_telefono_ejemplo),
            icono = R.drawable.ic_telefono,
            ayuda = stringResource(R.string.publicar_campo_telefono_ayuda),
            tipoTeclado = KeyboardType.Phone,
            habilitado = habilitado
        )
        estado.errorPublicar?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
    }
}
