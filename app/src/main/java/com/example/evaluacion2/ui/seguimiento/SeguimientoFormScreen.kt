package com.example.evaluacion2.ui.seguimiento

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.TaskAlt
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.ui.components.CampoFecha
import com.example.evaluacion2.ui.components.CampoTexto
import com.example.evaluacion2.ui.components.SelectorOpciones
import com.example.evaluacion2.ui.components.TituloSeccion
import com.example.evaluacion2.ui.oportunidad.OportunidadOpciones

// Formulario para registrar (seguimientoId = -1) o editar una acción de seguimiento
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeguimientoFormScreen(
    navController: NavController,
    viewModel: SeguimientoViewModel,
    usuario: Usuario?,
    oportunidadId: Int,
    seguimientoId: Int
) {
    val estado by viewModel.estado.collectAsState()

    LaunchedEffect(seguimientoId) {
        if (seguimientoId == -1) viewModel.nuevo(oportunidadId) else viewModel.cargar(seguimientoId)
    }
    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            viewModel.onGuardadoConsumido()
            navController.popBackStack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (seguimientoId == -1) "Registrar seguimiento" else "Editar seguimiento") },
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
            TituloSeccion("Acción realizada")
            SelectorOpciones(
                etiqueta = "Tipo de acción", icono = Icons.Default.Checklist, valor = estado.tipoAccion,
                opciones = OportunidadOpciones.tiposAccion, error = estado.tipoAccionError,
                onSeleccion = viewModel::onTipoAccionChange
            )
            CampoFecha(
                valor = estado.fecha, onCambio = viewModel::onFechaChange,
                etiqueta = "Fecha de la acción", error = estado.fechaError
            )
            CampoTexto(
                valor = estado.resultado, onCambio = viewModel::onResultadoChange,
                etiqueta = "Resultado (qué se logró)", icono = Icons.Default.TaskAlt,
                error = estado.resultadoError, valido = estado.resultado.trim().length >= 5
            )

            TituloSeccion("Próximo paso (opcional)")
            Text(
                "Si programas una próxima acción, la app te avisará en Alertas cuando se acerque o se atrase.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CampoTexto(
                valor = estado.proximaAccion, onCambio = viewModel::onProximaAccionChange,
                etiqueta = "Próxima acción", icono = Icons.Default.Update,
                error = estado.proximaAccionError
            )
            CampoFecha(
                valor = estado.fechaProxima, onCambio = viewModel::onFechaProximaChange,
                etiqueta = "Fecha de la próxima acción", error = estado.fechaProximaError
            )
            OutlinedTextField(
                value = estado.observaciones,
                onValueChange = viewModel::onObservacionesChange,
                label = { Text("Observaciones") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { viewModel.guardar(usuario) },
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Crossfade(targetState = estado.guardando, label = "guardarSeguimiento") { guardando ->
                    Text(if (guardando) "Guardando..." else "Guardar seguimiento")
                }
            }
        }
    }
}
