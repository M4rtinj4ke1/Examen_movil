package com.example.evaluacion2.ui.perfil

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.ui.components.CampoTexto
import com.example.evaluacion2.ui.components.SelectorOpciones
import com.example.evaluacion2.ui.sesion.UsuarioOpciones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    navController: NavController,
    usuario: Usuario,
    viewModel: PerfilViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(usuario.id) { viewModel.cargar(usuario) }

    // Mensajes de éxito o error como Snackbar
    LaunchedEffect(estado.mensaje, estado.error) {
        val texto = estado.mensaje ?: estado.error
        if (texto != null) {
            snackbar.showSnackbar(texto)
            viewModel.onMensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi perfil") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tarjeta del rol: la descripción viene del método polimórfico de cada subclase
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            usuario.iniciales(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(usuario.correo, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            usuario.rol.etiqueta,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(usuario.descripcionPermisos(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text("Datos personales", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            CampoTexto(
                valor = estado.nombre, onCambio = viewModel::onNombreChange,
                etiqueta = "Nombre", icono = Icons.Default.Person, error = estado.nombreError
            )
            SelectorOpciones(
                etiqueta = "Área", icono = Icons.Default.Business, valor = estado.area,
                opciones = UsuarioOpciones.areas, error = estado.areaError, onSeleccion = viewModel::onAreaChange
            )
            SelectorOpciones(
                etiqueta = "Zona o región", icono = Icons.Default.Place, valor = estado.zona,
                opciones = UsuarioOpciones.zonas, error = estado.zonaError, onSeleccion = viewModel::onZonaChange
            )
            Button(
                onClick = { viewModel.guardarPerfil(usuario) },
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (estado.guardando) "Guardando..." else "Guardar cambios") }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Sección plegable de cambio de contraseña: la flecha gira y el contenido se expande
            val giroFlecha by animateFloatAsState(if (estado.mostrarCambioClave) 180f else 0f, label = "flecha")
            OutlinedButton(onClick = viewModel::alternarCambioClave, modifier = Modifier.fillMaxWidth()) {
                Text("Cambiar contraseña")
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(giroFlecha))
            }
            AnimatedVisibility(
                visible = estado.mostrarCambioClave,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CampoTexto(
                        valor = estado.claveActual, onCambio = viewModel::onClaveActualChange,
                        etiqueta = "Contraseña actual", icono = Icons.Default.Lock,
                        error = estado.claveActualError, esClave = true
                    )
                    CampoTexto(
                        valor = estado.claveNueva, onCambio = viewModel::onClaveNuevaChange,
                        etiqueta = "Contraseña nueva", icono = Icons.Default.LockReset,
                        error = estado.claveNuevaError, esClave = true
                    )
                    CampoTexto(
                        valor = estado.confirmacion, onCambio = viewModel::onConfirmacionChange,
                        etiqueta = "Repetir contraseña nueva", icono = Icons.Default.LockReset,
                        error = estado.confirmacionError, esClave = true
                    )
                    Button(
                        onClick = { viewModel.cambiarClave(usuario) },
                        enabled = !estado.guardando,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Actualizar contraseña") }
                }
            }
        }
    }
}
