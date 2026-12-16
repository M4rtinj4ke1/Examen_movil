package com.example.evaluacion2.ui.registro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.ui.components.CampoTexto
import com.example.evaluacion2.ui.components.SelectorOpciones
import com.example.evaluacion2.ui.sesion.UsuarioOpciones
import com.example.evaluacion2.util.Validador

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(
    navController: NavController,
    viewModel: RegistroViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()

    // Cuenta creada: aviso y vuelta al login
    if (estado.registroExitoso) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("¡Cuenta creada!") },
            text = {
                Text("Tu cuenta quedó con el rol ${Rol.EJECUTIVO.etiqueta}. Un administrador puede asignarte otro rol. Ya puedes iniciar sesión.")
            },
            confirmButton = {
                TextButton(onClick = { navController.popBackStack() }) { Text("Ir a iniciar sesión") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear cuenta") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CampoTexto(
                valor = estado.nombre, onCambio = viewModel::onNombreChange,
                etiqueta = "Nombre completo", icono = Icons.Default.Person,
                error = estado.nombreError, valido = Validador.nombre(estado.nombre) == null
            )
            CampoTexto(
                valor = estado.correo, onCambio = viewModel::onCorreoChange,
                etiqueta = "Correo", icono = Icons.Default.Email,
                error = estado.correoError, valido = Validador.correo(estado.correo) == null,
                tipoTeclado = KeyboardType.Email
            )
            CampoTexto(
                valor = estado.clave, onCambio = viewModel::onClaveChange,
                etiqueta = "Contraseña", icono = Icons.Default.Lock,
                error = estado.claveError, esClave = true
            )

            BarraFortaleza(nivel = estado.fortalezaClave, visible = estado.clave.isNotEmpty())

            CampoTexto(
                valor = estado.confirmacion, onCambio = viewModel::onConfirmacionChange,
                etiqueta = "Repetir contraseña", icono = Icons.Default.LockReset,
                error = estado.confirmacionError, esClave = true
            )
            SelectorOpciones(
                etiqueta = "Área", icono = Icons.Default.Business, valor = estado.area,
                opciones = UsuarioOpciones.areas, error = estado.areaError,
                onSeleccion = viewModel::onAreaChange
            )
            SelectorOpciones(
                etiqueta = "Zona o región", icono = Icons.Default.Place, valor = estado.zona,
                opciones = UsuarioOpciones.zonas, error = estado.zonaError,
                onSeleccion = viewModel::onZonaChange
            )

            AnimatedVisibility(visible = estado.errorGeneral != null) {
                Text(estado.errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = viewModel::registrar,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                AnimatedContent(
                    targetState = estado.cargando,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "botonRegistro"
                ) { cargando ->
                    if (cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text("Registrarme")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Barra de seguridad de la contraseña: el largo y el color se animan
 * según cuántas reglas cumple (8 caracteres, mayúscula, número, símbolo).
 */
@Composable
private fun BarraFortaleza(nivel: Int, visible: Boolean) {
    val progreso by animateFloatAsState(targetValue = nivel / 4f, label = "progresoClave")
    val color by animateColorAsState(
        targetValue = when (nivel) {
            0, 1 -> Color(0xFFD32F2F)
            2 -> Color(0xFFF9A825)
            3 -> Color(0xFF7CB342)
            else -> Color(0xFF2E7D32)
        },
        label = "colorClave"
    )
    AnimatedVisibility(visible = visible) {
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            LinearProgressIndicator(
                progress = { progreso },
                color = color,
                modifier = Modifier.fillMaxWidth().height(6.dp)
            )
            Text(
                when (nivel) {
                    0, 1 -> "Contraseña débil"
                    2 -> "Contraseña regular"
                    3 -> "Contraseña buena"
                    else -> "Contraseña muy segura"
                },
                style = MaterialTheme.typography.bodySmall,
                color = color
            )
        }
    }
}
