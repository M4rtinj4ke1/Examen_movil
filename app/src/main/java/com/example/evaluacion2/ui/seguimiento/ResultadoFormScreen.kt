package com.example.evaluacion2.ui.seguimiento

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.ui.components.CampoFecha
import com.example.evaluacion2.ui.components.CampoTexto
import com.example.evaluacion2.ui.components.SelectorOpciones
import com.example.evaluacion2.ui.components.TituloSeccion
import com.example.evaluacion2.ui.oportunidad.OportunidadOpciones

// Formulario del resultado de una activación (datos ficticios)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultadoFormScreen(
    navController: NavController,
    viewModel: ResultadoViewModel,
    usuario: Usuario?,
    oportunidadId: Int
) {
    val estado by viewModel.estado.collectAsState()

    LaunchedEffect(oportunidadId) { viewModel.cargar(oportunidadId) }
    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            viewModel.onGuardadoConsumido()
            navController.popBackStack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resultado de la activación") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CampoFecha(
                valor = estado.fechaRealizacion, onCambio = viewModel::onFechaChange,
                etiqueta = "Fecha de realización", error = estado.fechaError
            )
            SelectorOpciones(
                etiqueta = "Estado final", icono = Icons.Default.EventAvailable, valor = estado.estadoFinal,
                opciones = OportunidadOpciones.estadosFinales, error = estado.estadoFinalError,
                onSeleccion = viewModel::onEstadoFinalChange
            )

            TituloSeccion("Números de la activación")
            CampoTexto(
                valor = estado.asistentes, onCambio = viewModel::onAsistentesChange, etiqueta = "Asistentes estimados",
                icono = Icons.Default.Groups, error = estado.asistentesError, tipoTeclado = KeyboardType.Number
            )
            CampoTexto(
                valor = estado.contactosGenerados, onCambio = viewModel::onContactosChange, etiqueta = "Contactos generados",
                icono = Icons.Default.ContactPhone, error = estado.contactosError, tipoTeclado = KeyboardType.Number
            )
            CampoTexto(
                valor = estado.interesados, onCambio = viewModel::onInteresadosChange, etiqueta = "Personas interesadas",
                icono = Icons.Default.ThumbUp, error = estado.interesadosError, tipoTeclado = KeyboardType.Number
            )
            CampoTexto(
                valor = estado.inscripciones, onCambio = viewModel::onInscripcionesChange, etiqueta = "Inscripciones",
                icono = Icons.Default.HowToReg, error = estado.inscripcionesError, tipoTeclado = KeyboardType.Number
            )

            TituloSeccion("Evaluación general")
            // Estrellas: la seleccionada "rebota" con una animación de resorte
            Row {
                (1..5).forEach { i ->
                    val escala by animateFloatAsState(
                        targetValue = if (i == estado.evaluacion) 1.3f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "estrella$i"
                    )
                    IconButton(onClick = { viewModel.onEvaluacionChange(i) }) {
                        Icon(
                            if (i <= estado.evaluacion) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "$i estrellas",
                            tint = Color(0xFFF4A259),
                            modifier = Modifier.scale(escala)
                        )
                    }
                }
            }
            estado.evaluacionError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            OutlinedTextField(
                value = estado.aprendizajes, onValueChange = viewModel::onAprendizajesChange,
                label = { Text("Aprendizajes para futuras activaciones") },
                leadingIcon = { Icon(Icons.Default.Lightbulb, contentDescription = null) },
                minLines = 2, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = estado.observaciones, onValueChange = viewModel::onObservacionesChange,
                label = { Text("Observaciones del equipo") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                minLines = 2, modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { viewModel.guardar(usuario) },
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) { Text(if (estado.guardando) "Guardando..." else "Guardar resultado") }
        }
    }
}
