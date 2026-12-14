package com.univalle.clasificados.ui.navegacion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.univalle.clasificados.data.Avisos
import com.univalle.clasificados.ui.componentes.AvisoAbajo
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.univalle.clasificados.ui.componentes.BarraInferior
import com.univalle.clasificados.ui.componentes.BotonPublicar
import com.univalle.clasificados.ui.pantallas.AjustesScreen
import com.univalle.clasificados.ui.pantallas.BienvenidaScreen
import com.univalle.clasificados.ui.pantallas.ConfirmacionScreen
import com.univalle.clasificados.ui.pantallas.DetalleScreen
import com.univalle.clasificados.ui.pantallas.InicioScreen
import com.univalle.clasificados.ui.pantallas.InicioSesionScreen
import com.univalle.clasificados.ui.pantallas.ListadoCategoriaScreen
import com.univalle.clasificados.ui.pantallas.TodasCategoriasScreen
import com.univalle.clasificados.ui.pantallas.MisAnunciosScreen
import com.univalle.clasificados.ui.pantallas.PublicarScreen
import com.univalle.clasificados.ui.pantallas.RegistroScreen
import com.univalle.clasificados.ui.pantallas.ResultadosBusquedaScreen
import com.univalle.clasificados.viewmodel.EstadoSesion
import com.univalle.clasificados.viewmodel.PublicarViewModel
import com.univalle.clasificados.viewmodel.SesionViewModel

/**
 * Carcasa de la aplicación: Scaffold, NavHost y reglas de sesión (HU-03).
 * - Arranca en la pantalla 00 · Bienvenida. Cuando [SesionViewModel] termina de revisar la
 *   sesión, va a Inicio (hay sesión, RF-02) o a Inicio de sesión (no hay, RF-02) y quita la
 *   bienvenida de la pila para que «atrás» no vuelva a ella.
 * - Protege las rutas (RF-09): si no hay sesión y la pantalla no es pública, lleva a Inicio de sesión.
 * - El aviso de abajo «Sin conexión a internet…» (05c, HU-21) sale encima del botón Publicar en
 *   las pantallas con barra, y abajo en las demás.
 * - La barra inferior y el botón flotante «Publicar» solo se ven en las pantallas privadas.
 *   El botón flota sobre el contenido; las listas con scroll dejan EspacioBotonPublicar al final.
 *
 * @param sesionViewModel estado de la sesión, compartido por toda la app.
 */
@Composable
fun NavegacionApp(sesionViewModel: SesionViewModel = viewModel()) {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val estadoSesion by sesionViewModel.estado.collectAsStateWithLifecycle()
    val conBarra = rutaActual in Rutas.CON_BARRA

    // Formulario de Publicar compartido por sus cuatro pasos y por toda la app mientras esté abierta.
    val publicarViewModel: PublicarViewModel = viewModel()

    // Aviso de abajo de toda la app (pantalla 05c; HU-21): los ViewModels lo piden con Avisos.
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        Avisos.avisos.collect { mensaje ->
            avisos.currentSnackbarData?.dismiss()
            avisos.showSnackbar(mensaje)
        }
    }

    LaunchedEffect(estadoSesion, rutaActual) {
        aplicarReglasDeSesion(navController, estadoSesion, rutaActual)
    }

    // Navega a una pestaña sin apilar pantallas repetidas y conservando el estado de cada una.
    // «Inicio» siempre vuelve a la pantalla 03, aunque se esté en Todas las categorías o en un listado.
    val irA: (String) -> Unit = { ruta ->
        if (ruta == Rutas.INICIO) {
            navController.popBackStack(Rutas.INICIO, inclusive = false)
        } else {
            navController.navigate(ruta) {
                popUpTo(Rutas.INICIO) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(avisos) { AvisoAbajo(it) } },
        bottomBar = {
            if (conBarra) BarraInferior(rutaActual = Rutas.pestanaDe(rutaActual), alSeleccionar = irA)
        },
        floatingActionButton = {
            if (conBarra) {
                // El Scaffold deja 16 dp sobre la barra; se baja 9 dp para quedar a 7 dp como en Figma.
                Box(Modifier.offset(y = 9.dp)) {
                    BotonPublicar(alTocar = { irA(Rutas.PUBLICAR) })
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Rutas.BIENVENIDA
        ) {
            // La bienvenida ocupa toda la pantalla (su fondo va detrás de la barra de estado).
            composable(Rutas.BIENVENIDA) {
                // El segundo mínimo cuenta desde que la 00 aparece, no desde que abre la app.
                LaunchedEffect(Unit) { sesionViewModel.contarTiempoBienvenida() }
                BienvenidaScreen()
            }
            composable(Rutas.INICIO_SESION) {
                Box(Modifier.padding(innerPadding)) {
                    InicioSesionScreen(alRegistrarse = { navController.navigate(Rutas.REGISTRO) })
                }
            }
            composable(Rutas.REGISTRO) {
                Box(Modifier.padding(innerPadding)) {
                    RegistroScreen(alVolver = { navController.popBackStack() })
                }
            }
            composable(Rutas.INICIO) {
                // HU-24: el encabezado azul de Inicio va detrás de la barra de estado; solo se respeta la barra inferior.
                Box(Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
                    InicioScreen(
                        alAbrirCategoria = { navController.navigate(Rutas.listado(it.id)) },
                        alVerTodas = { navController.navigate(Rutas.TODAS_CATEGORIAS) },
                        alBuscar = { navController.navigate(Rutas.busqueda(it)) },
                        alAbrirAnuncio = { navController.navigate(Rutas.detalle(it.id)) }
                    )
                }
            }
            composable(Rutas.TODAS_CATEGORIAS) {
                Box(Modifier.padding(innerPadding)) {
                    TodasCategoriasScreen(
                        alAbrirCategoria = { navController.navigate(Rutas.listado(it.id)) },
                        alVolver = { navController.popBackStack() }
                    )
                }
            }
            // Pantalla 03b · Resultados de búsqueda desde Inicio (HU-15).
            composable(Rutas.BUSQUEDA) {
                Box(Modifier.padding(innerPadding)) {
                    ResultadosBusquedaScreen(
                        alVolver = { navController.popBackStack() },
                        alAbrirAnuncio = { navController.navigate(Rutas.detalle(it.id)) }
                    )
                }
            }
            composable(Rutas.LISTADO_CATEGORIA) {
                Box(Modifier.padding(innerPadding)) {
                    ListadoCategoriaScreen(
                        alVolver = { navController.popBackStack() },
                        alAbrirAnuncio = { navController.navigate(Rutas.detalle(it.id)) }
                    )
                }
            }
            // El detalle ocupa toda la pantalla: sus fotos van detrás de la barra de estado (Figma 07)
            // y la pantalla se encarga de dejar libres las barras del sistema (RNF-10).
            composable(Rutas.DETALLE) {
                DetalleScreen(alVolver = { navController.popBackStack() })
            }
            // El borrador vive en un ViewModel de la actividad: se conserva al salir de Publicar (HU-12).
            composable(Rutas.PUBLICAR) {
                Box(Modifier.padding(innerPadding)) {
                    PublicarScreen(
                        viewModel = publicarViewModel,
                        alSalir = { navController.popBackStack() },
                        // Confirmación reemplaza a Publicar: «atrás» ya no vuelve al formulario.
                        alPublicar = { id ->
                            navController.navigate(Rutas.confirmacion(id)) {
                                popUpTo(Rutas.PUBLICAR) { inclusive = true }
                            }
                        }
                    )
                }
            }
            // Pantalla 12: «Ver anuncio» abre el detalle dejando solo Inicio detrás, así «atrás» desde
            // el detalle lleva a Inicio (acordado con Oscar). «Volver al inicio» y «atrás» van a Inicio.
            composable(Rutas.CONFIRMACION) { entrada ->
                val anuncioId = entrada.arguments?.getString(Rutas.ARG_ANUNCIO).orEmpty()
                Box(Modifier.padding(innerPadding)) {
                    ConfirmacionScreen(
                        alVerAnuncio = {
                            navController.navigate(Rutas.detalle(anuncioId)) {
                                popUpTo(Rutas.INICIO) { inclusive = false }
                            }
                        },
                        alVolverInicio = { navController.popBackStack(Rutas.INICIO, inclusive = false) }
                    )
                }
            }
            // Pantallas 14 y 14b · Editar anuncio (HU-19): el mismo formulario de Publicar con un
            // ViewModel propio de esta pantalla, así el borrador de Publicar no se toca y el de
            // edición se borra al salir sin guardar (aprobado por Oscar). Al guardar vuelve a Mis anuncios.
            composable(Rutas.EDITAR) { entrada ->
                val anuncioId = entrada.arguments?.getString(Rutas.ARG_ANUNCIO).orEmpty()
                val editarViewModel: PublicarViewModel = viewModel()
                LaunchedEffect(anuncioId) { editarViewModel.cargarParaEditar(anuncioId) }
                Box(Modifier.padding(innerPadding)) {
                    PublicarScreen(
                        viewModel = editarViewModel,
                        alSalir = { navController.popBackStack() },
                        alGuardar = { navController.popBackStack() }
                    )
                }
            }
            composable(Rutas.MIS_ANUNCIOS) {
                Box(Modifier.padding(innerPadding)) {
                    MisAnunciosScreen(
                        alAbrirAnuncio = { navController.navigate(Rutas.detalle(it.id)) },
                        alEditar = { navController.navigate(Rutas.editar(it.id)) }
                    )
                }
            }
            composable(Rutas.AJUSTES) { Box(Modifier.padding(innerPadding)) { AjustesScreen() } }
        }
    }
}

/**
 * Decide a dónde mover al usuario según la sesión (RF-01, RF-02, RF-09 y RN-04).
 * - Desde la bienvenida: a Inicio si hay sesión, si no a Inicio de sesión.
 * - Sin sesión en una pantalla privada: a Inicio de sesión.
 * - Con sesión en Inicio de sesión o Registro (acaba de entrar o de crear su cuenta): a Inicio.
 * En todos los casos se limpia la pila de navegación para que «atrás» no regrese.
 */
private fun aplicarReglasDeSesion(
    navController: NavHostController,
    estado: EstadoSesion,
    rutaActual: String?
) {
    if (estado == EstadoSesion.VERIFICANDO || rutaActual == null) return
    val destino = when {
        rutaActual == Rutas.BIENVENIDA ->
            if (estado == EstadoSesion.CON_SESION) Rutas.INICIO else Rutas.INICIO_SESION
        estado == EstadoSesion.SIN_SESION && rutaActual !in Rutas.PUBLICAS -> Rutas.INICIO_SESION
        estado == EstadoSesion.CON_SESION &&
            (rutaActual == Rutas.INICIO_SESION || rutaActual == Rutas.REGISTRO) -> Rutas.INICIO
        else -> return
    }
    navController.navigate(destino) {
        popUpTo(navController.graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
