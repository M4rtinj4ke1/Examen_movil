package com.example.evaluacion2.ui.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Badge
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Usuario

// Opción del menú: se muestra solo si el rol del usuario tiene permiso
private data class OpcionMenu(
    val titulo: String,
    val descripcion: String,
    val icono: ImageVector,
    val ruta: String,
    val visible: Boolean,
    val contador: Int = 0
)

// Menú principal: las opciones cambian según el rol (permisos polimórficos de Usuario)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    navController: NavController,
    usuario: Usuario,
    onCerrarSesion: () -> Unit,
    // Cantidad de alertas urgentes (se muestra como contador en la opción "Alertas")
    alertasUrgentes: Int = 0
) {
    var confirmarSalida by remember { mutableStateOf(false) }

    val opciones = listOf(
        OpcionMenu(
            "Oportunidades",
            if (usuario.puedeCrearOportunidad()) "Registra, prioriza y da seguimiento" else "Consulta las participaciones confirmadas",
            Icons.Default.TrackChanges, "lista", visible = true
        ),
        OpcionMenu(
            "Alertas y recordatorios", "Eventos próximos, seguimientos atrasados e indicadores",
            Icons.Default.NotificationsActive, "alertas", visible = true, contador = alertasUrgentes
        ),
        OpcionMenu(
            "Organizaciones y contactos", "Empresas, municipalidades e instituciones",
            Icons.Default.Business, "organizaciones", usuario.puedeGestionarOrganizaciones()
        ),
        OpcionMenu(
            "Feriados de Chile", "Planifica activaciones según el calendario (API externa)",
            Icons.Default.Event, "feriados", visible = true
        ),
        OpcionMenu(
            "Usuarios y roles", "Asigna roles y activa o desactiva cuentas",
            Icons.Default.ManageAccounts, "usuarios", usuario.puedeGestionarUsuarios()
        ),
        OpcionMenu(
            "Mi perfil", "Datos personales y contraseña",
            Icons.Default.Person, "perfil", visible = true
        )
    ).filter { it.visible }

    // Animación de entrada: las tarjetas aparecen una tras otra
    var mostrar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mostrar = true }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Quieres cerrar tu sesión?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    onCerrarSesion()
                }) { Text("Cerrar sesión") }
            },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Radar Corporativo") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { confirmarSalida = true }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado con el usuario y su rol
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(usuario.iniciales(), color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleMedium)
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text("Hola, ${usuario.nombre.substringBefore(" ")}",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(usuario.rol.etiqueta, style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary)
                        Text(usuario.zona, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            opciones.forEachIndexed { indice, opcion ->
                AnimatedVisibility(
                    visible = mostrar,
                    enter = fadeIn(tween(300, delayMillis = indice * 80)) +
                            slideInVertically(tween(300, delayMillis = indice * 80)) { it / 2 }
                ) {
                    TarjetaOpcion(opcion) { navController.navigate(opcion.ruta) }
                }
            }
        }
    }
}

@Composable
private fun TarjetaOpcion(opcion: OpcionMenu, onClick: () -> Unit) {
    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(opcion.icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(opcion.titulo, style = MaterialTheme.typography.titleMedium)
                Text(opcion.descripcion, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (opcion.contador > 0) {
                Badge(modifier = Modifier.padding(end = 8.dp)) { Text("${opcion.contador}") }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
