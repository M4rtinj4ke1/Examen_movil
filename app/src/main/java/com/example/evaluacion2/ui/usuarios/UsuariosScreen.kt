package com.example.evaluacion2.ui.usuarios

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.UsuarioDto
import com.example.evaluacion2.ui.components.SelectorOpciones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsuariosScreen(
    navController: NavController,
    admin: Usuario,
    viewModel: UsuariosViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.cargar() }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.onMensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Usuarios y roles") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::cargar) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        if (estado.cargando && estado.usuarios.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(estado.usuarios, key = { it.id }) { u ->
                    TarjetaUsuario(
                        usuario = u,
                        esUnoMismo = u.id == admin.id,
                        onRol = { rol -> viewModel.cambiarRol(admin, u.id, rol) },
                        onActivo = { activo -> viewModel.cambiarEstado(admin, u.id, activo) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaUsuario(
    usuario: UsuarioDto,
    esUnoMismo: Boolean,
    onRol: (Rol) -> Unit,
    onActivo: (Boolean) -> Unit
) {
    // Una cuenta desactivada se ve atenuada (el color cambia con transición)
    val fondo by animateColorAsState(
        if (usuario.activo) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        label = "fondoUsuario"
    )
    val rolActual = runCatching { Rol.desde(usuario.rol) }.getOrNull()

    Card(
        colors = CardDefaults.cardColors(containerColor = fondo),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(usuario.correo, style = MaterialTheme.typography.bodySmall)
                    Text(
                        listOfNotNull(usuario.area, usuario.zona).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(checked = usuario.activo, onCheckedChange = onActivo, enabled = !esUnoMismo)
                    Text(if (usuario.activo) "Activa" else "Inactiva", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (esUnoMismo) {
                Text(
                    "Tu cuenta: ${rolActual?.etiqueta ?: usuario.rol} (no puedes cambiar tu propio rol)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                SelectorOpciones(
                    etiqueta = "Rol",
                    icono = Icons.Default.Badge,
                    valor = rolActual?.etiqueta ?: usuario.rol,
                    opciones = Rol.entries.map { it.etiqueta },
                    error = null,
                    onSeleccion = { etiqueta -> Rol.entries.first { it.etiqueta == etiqueta }.let(onRol) },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
