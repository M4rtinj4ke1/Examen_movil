package com.example.evaluacion2.ui.navegacion

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.ui.contacto.ContactoFormScreen
import com.example.evaluacion2.ui.contacto.ContactoViewModel
import com.example.evaluacion2.ui.feriado.FeriadoViewModel
import com.example.evaluacion2.ui.feriado.FeriadosScreen
import com.example.evaluacion2.ui.login.LoginScreen
import com.example.evaluacion2.ui.menu.MenuScreen
import com.example.evaluacion2.ui.oportunidad.DetalleOportunidadScreen
import com.example.evaluacion2.ui.oportunidad.ListaOportunidadesScreen
import com.example.evaluacion2.ui.oportunidad.OportunidadFormScreen
import com.example.evaluacion2.ui.oportunidad.OportunidadViewModel
import com.example.evaluacion2.ui.organizacion.DetalleOrganizacionScreen
import com.example.evaluacion2.ui.organizacion.ListaOrganizacionesScreen
import com.example.evaluacion2.ui.organizacion.OrganizacionFormScreen
import com.example.evaluacion2.ui.organizacion.OrganizacionViewModel
import com.example.evaluacion2.ui.perfil.PerfilScreen
import com.example.evaluacion2.ui.recuperar.RecuperarScreen
import com.example.evaluacion2.ui.registro.RegistroScreen
import com.example.evaluacion2.ui.sesion.EstadoSesion
import com.example.evaluacion2.ui.sesion.InicioScreen
import com.example.evaluacion2.ui.sesion.SesionViewModel
import com.example.evaluacion2.ui.usuarios.UsuariosScreen
import com.example.evaluacion2.ui.alertas.AlertasScreen
import com.example.evaluacion2.ui.alertas.AlertasViewModel
import com.example.evaluacion2.ui.seguimiento.ResultadoFormScreen
import com.example.evaluacion2.ui.seguimiento.ResultadoViewModel
import com.example.evaluacion2.ui.seguimiento.SeguimientoFormScreen
import com.example.evaluacion2.ui.seguimiento.SeguimientoViewModel

// Pantallas a las que se puede entrar sin sesión
private val RUTAS_PUBLICAS = setOf("inicio", "login", "registro", "recuperar")

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    // Sesión compartida por toda la app (se lee de Room)
    val sesionViewModel: SesionViewModel = viewModel()
    val estadoSesion by sesionViewModel.estado.collectAsState()
    val usuario: Usuario? = (estadoSesion as? EstadoSesion.Activa)?.usuario

    // ViewModels compartidos por las pantallas de cada módulo
    val oportunidadViewModel: OportunidadViewModel = viewModel()
    val organizacionViewModel: OrganizacionViewModel = viewModel()
    val contactoViewModel: ContactoViewModel = viewModel()
    val seguimientoViewModel: SeguimientoViewModel = viewModel()
    val resultadoViewModel: ResultadoViewModel = viewModel()
    val alertasViewModel: AlertasViewModel = viewModel()
    val alertasUrgentes by alertasViewModel.urgentes.collectAsState()
    val organizaciones by organizacionViewModel.organizaciones.collectAsState()

    // Los ViewModels de oportunidades y alertas necesitan saber quién es el usuario para aplicar sus permisos
    LaunchedEffect(usuario) {
        oportunidadViewModel.establecerUsuario(usuario)
        alertasViewModel.establecerUsuario(usuario)
    }

    // Control de sesión: la navegación reacciona sola al iniciar o cerrar sesión
    LaunchedEffect(estadoSesion) {
        val rutaActual = navController.currentBackStackEntry?.destination?.route
        when (estadoSesion) {
            is EstadoSesion.Cargando -> Unit
            is EstadoSesion.Activa ->
                if (rutaActual == null || rutaActual in RUTAS_PUBLICAS) irA(navController, "menu")
            is EstadoSesion.SinSesion ->
                if (rutaActual == null || rutaActual !in RUTAS_PUBLICAS || rutaActual == "inicio") irA(navController, "login")
        }
    }

    NavHost(
        navController = navController,
        startDestination = "inicio",
        enterTransition = {
            slideInHorizontally(initialOffsetX = { it }) + fadeIn()
        },
        exitTransition = {
            slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut()
        },
        popEnterTransition = {
            slideInHorizontally(initialOffsetX = { -it / 3 }) + fadeIn()
        },
        popExitTransition = {
            slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        }
    ) {

        // ---------- Sin sesión ----------
        composable("inicio") { InicioScreen() }

        composable("login") { LoginScreen(navController) }

        composable("registro") { RegistroScreen(navController) }

        composable("recuperar") { RecuperarScreen(navController) }

        // ---------- Con sesión (si no hay usuario, no se dibuja nada: la navegación lo envía al login) ----------

        composable("menu") {
            usuario?.let {
                MenuScreen(navController, it, onCerrarSesion = sesionViewModel::cerrarSesion, alertasUrgentes = alertasUrgentes)
            }
        }

        composable("perfil") {
            usuario?.let { PerfilScreen(navController, it) }
        }

        composable("usuarios") {
            // Doble control: además de ocultar la opción del menú, la pantalla exige el permiso
            usuario?.takeIf { it.puedeGestionarUsuarios() }?.let { UsuariosScreen(navController, it) }
        }

        // Módulo de oportunidades
        composable("lista") {
            ListaOportunidadesScreen(navController, oportunidadViewModel)
        }

        composable(
            route = "detalle/{id}",
            arguments = listOf(navArgument("id") {
                type = NavType.IntType
            })
        ) { backStackEntry ->

            val id = backStackEntry.arguments?.getInt("id") ?: -1

            DetalleOportunidadScreen(
                navController,
                oportunidadViewModel,
                seguimientoViewModel,
                resultadoViewModel,
                id
            )
        }

        composable(
            route = "form/{id}",
            arguments = listOf(navArgument("id") {
                type = NavType.IntType
            })
        ) { backStackEntry ->

            val id = backStackEntry.arguments?.getInt("id") ?: -1

            OportunidadFormScreen(
                navController,
                oportunidadViewModel,
                id,
                organizaciones
            )
        }

        // Seguimiento de una oportunidad (seguimientoId = -1 para uno nuevo)
        composable(
            route = "seguimientoForm/{oportunidadId}/{seguimientoId}",
            arguments = listOf(
                navArgument("oportunidadId") { type = NavType.IntType },
                navArgument("seguimientoId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            SeguimientoFormScreen(
                navController,
                seguimientoViewModel,
                usuario,
                backStackEntry.arguments?.getInt("oportunidadId") ?: -1,
                backStackEntry.arguments?.getInt("seguimientoId") ?: -1
            )
        }

        // Resultado de la activación
        composable(
            route = "resultado/{oportunidadId}",
            arguments = listOf(navArgument("oportunidadId") { type = NavType.IntType })
        ) { backStackEntry ->
            ResultadoFormScreen(
                navController,
                resultadoViewModel,
                usuario,
                backStackEntry.arguments?.getInt("oportunidadId") ?: -1
            )
        }

        // Alertas, recordatorios internos e indicadores
        composable("alertas") {
            AlertasScreen(navController, alertasViewModel)
        }

        // API externa: feriados de Chile
        composable("feriados") {
            val feriadoViewModel: FeriadoViewModel = viewModel()
            FeriadosScreen(navController, feriadoViewModel)
        }

        // Módulo de organizaciones
        composable("organizaciones") {
            ListaOrganizacionesScreen(
                navController,
                organizacionViewModel
            )
        }

        composable(
            route = "organizacionForm/{id}",
            arguments = listOf(navArgument("id") {
                type = NavType.IntType
            })
        ) { backStackEntry ->

            val id = backStackEntry.arguments?.getInt("id") ?: -1

            OrganizacionFormScreen(
                navController,
                organizacionViewModel,
                id
            )
        }

        composable(
            route = "detalleOrganizacion/{id}",
            arguments = listOf(navArgument("id") {
                type = NavType.IntType
            })
        ) { backStackEntry ->

            val id = backStackEntry.arguments?.getInt("id") ?: -1

            DetalleOrganizacionScreen(
                navController,
                organizacionViewModel,
                contactoViewModel,
                id
            )
        }

        // Módulo de contactos
        composable(
            route = "contactoForm/{contactoId}/{organizacionId}",
            arguments = listOf(
                navArgument("contactoId") {
                    type = NavType.IntType
                },
                navArgument("organizacionId") {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->

            val contactoId =
                backStackEntry.arguments?.getInt("contactoId") ?: -1

            val organizacionId =
                backStackEntry.arguments?.getInt("organizacionId") ?: -1

            ContactoFormScreen(
                navController,
                contactoViewModel,
                contactoId,
                organizacionId
            )
        }
    }
}

// Navega a una ruta borrando todo el historial (no se puede "volver" al login o al menú anterior)
private fun irA(navController: NavHostController, ruta: String) {
    navController.navigate(ruta) {
        popUpTo(navController.graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
