package com.univalle.clasificados.ui.componentes

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.univalle.clasificados.R
import com.univalle.clasificados.model.Categoria
import com.univalle.clasificados.model.Ciudad
import com.univalle.clasificados.ui.theme.ClasificadosTheme
import com.univalle.clasificados.util.FechaFiltro
import com.univalle.clasificados.util.FiltrosAnuncios
import com.univalle.clasificados.util.OrdenFiltro
import com.univalle.clasificados.util.Validador
import com.univalle.clasificados.viewmodel.HojaFiltrosUiState

/** Forma de la hoja: esquinas superiores de 28 dp (Figma, pantalla 06). */
private val FormaHoja = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Forma de los campos de precio: esquinas de 12 dp. */
private val FormaCampo = RoundedCornerShape(12.dp)

/** Etiqueta de la hoja inferior, para las pruebas automáticas (HU-17). */
const val HOJA_FILTROS = "hoja_filtros"

/**
 * Hoja inferior «Filtros» (pantallas 06 y 06b de Figma; HU-17 · Filtrar y ordenar el listado;
 * RF-18, RF-19, RF-20). Sube desde abajo sobre el listado con el fondo oscurecido y muestra:
 * - el asa (36 × 4 dp), «Filtros» (20 sp) y «Limpiar» en azul;
 * - Categoría, Ubicación, Precio (COP) con «Mín» y «Máx», Fecha de publicación y Ordenar por;
 * - el botón «Aplicar filtros».
 *
 * Con el precio mínimo mayor que el máximo (06b), los dos campos se ven con borde *error* de
 * 1,5 dp y debajo el mensaje de la sección 1.5. Los precios solo aceptan dígitos (hasta 10, como
 * en Publicar) y se ven con punto de miles (aprobado por Oscar). Lo elegido se aplica solo al
 * tocar «Aplicar filtros»; cerrar la hoja de otra forma no cambia el listado.
 *
 * @param conTodasLasCategorias agrega «Todas las categorías» a la lista de categorías (03b).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaFiltros(
    hoja: HojaFiltrosUiState,
    conTodasLasCategorias: Boolean,
    alCambiar: (FiltrosAnuncios) -> Unit,
    alLimpiar: () -> Unit,
    alAplicar: () -> Unit,
    alCerrar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val extra = ClasificadosTheme.colores
    val filtros = hoja.borrador

    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = FormaHoja,
        containerColor = colores.surface,
        scrimColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .background(extra.borde, RoundedCornerShape(2.dp))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 32.dp)
                .testTag(HOJA_FILTROS),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.filtros_titulo),
                    color = colores.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                // Zona táctil de 48 dp (RNF-12) alrededor de «Limpiar».
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button, onClick = alLimpiar),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        stringResource(R.string.filtros_limpiar),
                        color = colores.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Categoría: en la 03b la primera opción es «Todas las categorías».
            val todasCategorias = stringResource(R.string.filtros_todas_categorias)
            val categorias: List<Categoria?> =
                if (conTodasLasCategorias) listOf(null) + Categoria.entries else Categoria.entries
            Selector(
                etiqueta = stringResource(R.string.filtros_categoria),
                texto = filtros.categoria?.nombre ?: todasCategorias,
                opciones = categorias.map { it?.nombre ?: todasCategorias },
                seleccionada = categorias.indexOf(filtros.categoria),
                alElegir = { alCambiar(filtros.copy(categoria = categorias[it])) }
            )

            val todasCiudades = stringResource(R.string.filtros_todas_ciudades)
            val ciudades: List<Ciudad?> = listOf(null) + Ciudad.entries
            Selector(
                etiqueta = stringResource(R.string.filtros_ubicacion),
                texto = filtros.ciudad?.nombre ?: todasCiudades,
                opciones = ciudades.map { it?.nombre ?: todasCiudades },
                seleccionada = ciudades.indexOf(filtros.ciudad),
                alElegir = { alCambiar(filtros.copy(ciudad = ciudades[it])) }
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.filtros_precio),
                    color = colores.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CampoPrecio(
                        valor = filtros.precioMinimo,
                        ejemplo = stringResource(R.string.filtros_precio_minimo),
                        conError = hoja.errorPrecio != null,
                        alCambiar = { alCambiar(filtros.copy(precioMinimo = Validador.limpiarPrecio(it))) },
                        modifier = Modifier.weight(1f)
                    )
                    CampoPrecio(
                        valor = filtros.precioMaximo,
                        ejemplo = stringResource(R.string.filtros_precio_maximo),
                        conError = hoja.errorPrecio != null,
                        alCambiar = { alCambiar(filtros.copy(precioMaximo = Validador.limpiarPrecio(it))) },
                        modifier = Modifier.weight(1f)
                    )
                }
                hoja.errorPrecio?.let { Text(it, color = colores.error, fontSize = 12.sp) }
            }

            Selector(
                etiqueta = stringResource(R.string.filtros_fecha),
                texto = filtros.fecha.texto,
                opciones = FechaFiltro.entries.map { it.texto },
                seleccionada = filtros.fecha.ordinal,
                alElegir = { alCambiar(filtros.copy(fecha = FechaFiltro.entries[it])) }
            )
            Selector(
                etiqueta = stringResource(R.string.filtros_orden),
                texto = filtros.orden.texto,
                opciones = OrdenFiltro.entries.map { it.texto },
                seleccionada = filtros.orden.ordinal,
                alElegir = { alCambiar(filtros.copy(orden = OrdenFiltro.entries[it])) }
            )

            BotonPrincipal(texto = stringResource(R.string.filtros_aplicar), cargando = false, alTocar = alAplicar)
        }
    }
}

/**
 * Campo «Mín» o «Máx» de la pantalla 06: caja de 48 dp, esquinas de 12 dp, texto de 15 sp desde
 * 14 dp a la izquierda y teclado numérico. Con error (06b), borde *error* de 1,5 dp.
 */
@Composable
private fun CampoPrecio(
    valor: String,
    ejemplo: String,
    conError: Boolean,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = MaterialTheme.colorScheme
    val extra = ClasificadosTheme.colores
    val borde = if (conError) BorderStroke(1.5.dp, colores.error) else BorderStroke(1.dp, extra.borde)
    BasicTextField(
        value = valor,
        onValueChange = alCambiar,
        modifier = modifier.semantics { contentDescription = ejemplo },
        singleLine = true,
        textStyle = TextStyle(color = colores.onSurface, fontSize = 15.sp),
        cursorBrush = SolidColor(colores.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = PuntosDeMiles,
        decorationBox = { campo ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(FormaCampo)
                    .background(colores.surface)
                    .border(borde, FormaCampo)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (valor.isEmpty()) Text(ejemplo, color = extra.textoSecundario, fontSize = 15.sp)
                campo()
            }
        }
    )
}

/**
 * Muestra los dígitos del precio con punto de miles mientras se escribe («500000» se ve
 * «500.000», RN-21), sin cambiar lo que se guarda, que sigue siendo solo dígitos.
 */
private val PuntosDeMiles = VisualTransformation { texto ->
    val digitos = texto.text
    val n = digitos.length
    // Hay un punto después del dígito i cuando faltan múltiplos de 3 dígitos para el final.
    fun hayPuntoDespues(i: Int) = i < n - 1 && (n - 1 - i) % 3 == 0
    val conPuntos = buildString {
        digitos.forEachIndexed { i, c ->
            append(c)
            if (hayPuntoDespues(i)) append('.')
        }
    }
    val mapeo = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int =
            offset + (0 until offset).count { hayPuntoDespues(it) }

        override fun transformedToOriginal(offset: Int): Int {
            var original = 0
            var transformado = 0
            while (original < n && transformado < offset) {
                transformado += if (hayPuntoDespues(original)) 2 else 1
                original++
            }
            return original.coerceAtMost(n)
        }
    }
    TransformedText(AnnotatedString(conPuntos), mapeo)
}
