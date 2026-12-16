package com.example.evaluacion2.ui.recuperar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.evaluacion2.ui.components.CampoTexto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecuperarScreen(
    navController: NavController,
    viewModel: RecuperarViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recuperar contraseña") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        // Cada paso entra deslizándose desde la derecha
        AnimatedContent(
            targetState = estado.paso,
            transitionSpec = { slideInHorizontally { it } togetherWith slideOutHorizontally { -it } },
            label = "pasoRecuperacion",
            modifier = Modifier.padding(innerPadding)
        ) { paso ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (paso) {
                    PasoRecuperacion.SOLICITAR -> {
                        Text(
                            "Ingresa el correo de tu cuenta y te enviaremos un código de 6 dígitos.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        CampoTexto(
                            valor = estado.correo, onCambio = viewModel::onCorreoChange,
                            etiqueta = "Correo", icono = Icons.Default.Email,
                            error = estado.correoError, tipoTeclado = KeyboardType.Email
                        )
                        BotonConCarga("Enviar código", estado.cargando, viewModel::solicitarCodigo)
                    }

                    PasoRecuperacion.RESTABLECER -> {
                        // Simulación del correo recibido (aviso interno, sin enviar correos reales)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MarkEmailRead, contentDescription = null)
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text("Correo simulado para ${estado.correo}", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "Tu código es ${estado.codigoRecibido.orEmpty()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Vence en 15 minutos", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        CampoTexto(
                            valor = estado.codigo, onCambio = viewModel::onCodigoChange,
                            etiqueta = "Código de 6 dígitos", icono = Icons.Default.Key,
                            error = estado.codigoError, tipoTeclado = KeyboardType.Number
                        )
                        CampoTexto(
                            valor = estado.nuevaClave, onCambio = viewModel::onNuevaClaveChange,
                            etiqueta = "Nueva contraseña", icono = Icons.Default.Lock,
                            error = estado.nuevaClaveError, esClave = true
                        )
                        CampoTexto(
                            valor = estado.confirmacion, onCambio = viewModel::onConfirmacionChange,
                            etiqueta = "Repetir contraseña", icono = Icons.Default.LockReset,
                            error = estado.confirmacionError, esClave = true
                        )
                        BotonConCarga("Cambiar contraseña", estado.cargando, viewModel::restablecer)
                        TextButton(onClick = viewModel::volverAPedirCodigo) { Text("Pedir un código nuevo") }
                    }

                    PasoRecuperacion.LISTO -> {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle, contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(80.dp)
                            )
                            Text(estado.mensaje.orEmpty(), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                            Button(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Volver a iniciar sesión")
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = estado.errorGeneral != null) {
                    Text(estado.errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BotonConCarga(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        if (cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        else Text(texto)
    }
}
