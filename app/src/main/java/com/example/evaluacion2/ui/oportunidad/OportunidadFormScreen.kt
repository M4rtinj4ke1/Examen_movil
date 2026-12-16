package com.example.evaluacion2.ui.oportunidad

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import com.example.evaluacion2.ui.components.SeccionUbicacion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.evaluacion2.ui.components.SeccionFoto
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.input.KeyboardType
import com.example.evaluacion2.data.local.OrganizacionEntity
import com.example.evaluacion2.ui.components.CampoFecha
import com.example.evaluacion2.ui.components.CampoTexto
import com.example.evaluacion2.ui.components.TituloSeccion
import com.example.evaluacion2.util.Fechas

// Formulario para crear (oportunidadId = -1) o editar una oportunidad
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OportunidadFormScreen(
    navController: NavController,
    viewModel: OportunidadViewModel,
    oportunidadId: Int,
    // Organizaciones registradas en Room (vienen del OrganizacionViewModel)
    organizaciones: List<OrganizacionEntity> = emptyList()
) {
    // La pantalla "mira" el estado del ViewModel y se redibuja sola
    val estado by viewModel.estado.collectAsState()
    val usuario by viewModel.usuario.collectAsState()
    val responsables by viewModel.responsables.collectAsState()
    val oportunidades by viewModel.oportunidades.collectAsState()
    val regiones by viewModel.regiones.collectAsState()
    val comunas by viewModel.comunas.collectAsState()
    var mostrarConfirmacion by remember { mutableStateOf(false) }

    // Aviso cuando el rol no tiene permiso (la lógica lo revisa en el ViewModel)
    estado.errorPermiso?.let { mensaje ->
        AlertDialog(
            onDismissRequest = viewModel::onErrorPermisoMostrado,
            title = { Text("Acción no permitida") },
            text = { Text(mensaje) },
            confirmButton = { TextButton(onClick = viewModel::onErrorPermisoMostrado) { Text("Entendido") } }
        )
    }

    // Al entrar: formulario vacío (nueva) o cargar los datos (editar)
    LaunchedEffect(oportunidadId) {
        if (oportunidadId == -1) viewModel.nuevaOportunidad()
        else viewModel.cargarOportunidad(oportunidadId)
    }

    // Cuando se guarda bien, vuelve a la lista
    LaunchedEffect(estado.guardadoExitosamente) {
        if (estado.guardadoExitosamente) {
            viewModel.onGuardadoConsumido()
            navController.popBackStack()
        }
    }

    // Confirmación antes de eliminar
    if (mostrarConfirmacion) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacion = false },
            title = { Text("Eliminar oportunidad") },
            text = { Text("¿Seguro que quieres eliminarla? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    mostrarConfirmacion = false
                    viewModel.eliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfirmacion = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (oportunidadId == -1) "Nueva oportunidad" else "Editar oportunidad")
                },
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
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TituloSeccion("Datos de la oportunidad")
            if (estado.fechaDeteccion.isNotBlank()) {
                Text(
                    "Detectada el ${Fechas.legible(estado.fechaDeteccion)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Cada campo muestra su error en rojo si el ViewModel lo marcó
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = viewModel::onNombreChange,
                label = { Text("Nombre de la oportunidad") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                isError = estado.nombreError != null,
                supportingText = { Text(estado.nombreError ?: "") },
                modifier = Modifier.fillMaxWidth()
            )

            CampoSelector(
                etiqueta = "Tipo de oportunidad",
                icono = Icons.Default.Menu,
                valor = estado.tipo,
                opciones = OportunidadOpciones.tipos,
                error = estado.tipoError,
                onSeleccion = viewModel::onTipoChange
            )

            OutlinedTextField(
                value = estado.descripcion,
                onValueChange = viewModel::onDescripcionChange,
                label = { Text("Descripción") },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                minLines = 3,
                isError = estado.descripcionError != null,
                supportingText = { Text(estado.descripcionError ?: "") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estado.fuente,
                onValueChange = viewModel::onFuenteChange,
                label = { Text("Fuente de información") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                isError = estado.fuenteError != null,
                supportingText = { Text(estado.fuenteError ?: "") },
                modifier = Modifier.fillMaxWidth()
            )

            // ---------- Datos del evento (Caso 007D, módulo de eventos) ----------
            TituloSeccion("Datos del evento")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoFecha(
                    valor = estado.fechaEvento,
                    onCambio = viewModel::onFechaEventoChange,
                    etiqueta = "Fecha de inicio",
                    error = estado.fechaEventoError,
                    modifier = Modifier.weight(1f)
                )
                CampoFecha(
                    valor = estado.fechaTermino,
                    onCambio = viewModel::onFechaTerminoChange,
                    etiqueta = "Fecha de término",
                    error = estado.fechaTerminoError,
                    modifier = Modifier.weight(1f)
                )
            }
            CampoTexto(
                valor = estado.horario,
                onCambio = viewModel::onHorarioChange,
                etiqueta = "Horario (HH:mm)",
                icono = Icons.Default.Schedule,
                error = estado.horarioError,
                valido = estado.horario.isNotBlank() && Fechas.esHoraValida(estado.horario)
            )

            val sinOrganizacion = "Sin organización"
            CampoSelector(
                etiqueta = if (organizaciones.isEmpty()) "Organización (registra una en Organizaciones)" else "Organización responsable",
                icono = Icons.Default.Business,
                valor = estado.organizacionNombre.ifBlank { sinOrganizacion },
                opciones = listOf(sinOrganizacion) + organizaciones.map { it.nombre },
                error = null,
                onSeleccion = { nombre -> viewModel.onOrganizacionChange(organizaciones.firstOrNull { it.nombre == nombre }) }
            )
            CampoSelector(
                etiqueta = "Región",
                icono = Icons.Default.Map,
                valor = estado.region,
                opciones = regiones,
                error = null,
                onSeleccion = viewModel::onRegionChange
            )
            CampoSelector(
                etiqueta = if (estado.region.isBlank()) "Comuna (elige primero la región)" else "Comuna",
                icono = Icons.Default.Place,
                valor = estado.comuna,
                opciones = comunas,
                error = null,
                onSeleccion = viewModel::onComunaChange
            )
            CampoSelector(
                etiqueta = "Público objetivo",
                icono = Icons.Default.People,
                valor = estado.publicoObjetivo,
                opciones = OportunidadOpciones.publicosObjetivo,
                error = null,
                onSeleccion = viewModel::onPublicoObjetivoChange
            )
            CampoTexto(
                valor = estado.publicoEsperado,
                onCambio = viewModel::onPublicoEsperadoChange,
                etiqueta = "Público esperado (asistentes)",
                icono = Icons.Default.Groups,
                error = estado.publicoEsperadoError,
                tipoTeclado = KeyboardType.Number
            )
            CampoTexto(
                valor = estado.costoReferencial,
                onCambio = viewModel::onCostoChange,
                etiqueta = "Costo referencial ficticio ($)",
                icono = Icons.Default.AttachMoney,
                error = estado.costoError,
                tipoTeclado = KeyboardType.Number
            )
            OutlinedTextField(
                value = estado.condiciones,
                onValueChange = viewModel::onCondicionesChange,
                label = { Text("Condiciones y requisitos de participación") },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            TituloSeccion("Gestión")
            CampoSelector(
                etiqueta = "Prioridad",
                icono = Icons.Default.Warning,
                valor = estado.prioridad,
                opciones = OportunidadOpciones.prioridades,
                error = estado.prioridadError,
                onSeleccion = viewModel::onPrioridadChange
            )

            CampoSelector(
                etiqueta = "Potencial comercial",
                icono = Icons.Default.Star,
                valor = estado.potencial,
                opciones = OportunidadOpciones.potenciales,
                error = estado.potencialError,
                onSeleccion = viewModel::onPotencialChange
            )

            CampoSelector(
                etiqueta = "Estado de gestión",
                icono = Icons.Default.CheckCircle,
                valor = estado.estado,
                opciones = OportunidadOpciones.estados,
                error = null,
                onSeleccion = viewModel::onEstadoChange
            )

            // Responsable interno: solo supervisor y administrador pueden asignarlo
            if (usuario?.puedeAsignarResponsable() == true) {
                val sinAsignar = "Sin asignar"
                CampoSelector(
                    etiqueta = "Responsable",
                    icono = Icons.Default.AssignmentInd,
                    valor = estado.responsableNombre ?: sinAsignar,
                    opciones = listOf(sinAsignar) + responsables.map { it.nombre },
                    error = null,
                    onSeleccion = { nombre ->
                        viewModel.onResponsableChange(responsables.firstOrNull { it.nombre == nombre })
                    }
                )
            } else if (estado.responsableNombre != null) {
                Text(
                    "Responsable: ${estado.responsableNombre}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OutlinedTextField(
                value = estado.observaciones,
                onValueChange = viewModel::onObservacionesChange,
                label = { Text("Observaciones (opcional)") },
                leadingIcon = { Icon(Icons.Default.Create, contentDescription = null) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            TituloSeccion("Evidencia")
            // Recurso nativo 1: cámara (foto de evidencia)
            SeccionFoto(
                uri = estado.fotoUri,
                onFotoCapturada = viewModel::onFotoChange
            )

            // Recurso nativo 2: ubicación (lugar de la oportunidad)
            SeccionUbicacion(
                latitud = estado.latitud,
                longitud = estado.longitud,
                onUbicacionObtenida = viewModel::onUbicacionChange
            )

            Button(
                onClick = { viewModel.guardar() },
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth()
            ) {
                // El texto del botón cambia con un fundido suave al guardar
                Crossfade(targetState = estado.guardando, label = "textoGuardar") { guardando ->
                    Text(if (guardando) "Guardando..." else "Guardar")
                }
            }

            // Eliminar: solo aparece al editar una oportunidad que ya existe
            val puedeEliminar = usuario?.let { u ->
                oportunidades.find { it.id == oportunidadId }?.let(u::puedeEliminar)
            } ?: false
            if (oportunidadId != -1 && puedeEliminar) {
                OutlinedButton(
                    onClick = { mostrarConfirmacion = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Eliminar oportunidad", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

// Campo con lista desplegable para elegir una opción (se reutiliza 4 veces)
@Composable
private fun CampoSelector(
    etiqueta: String,
    icono: ImageVector,
    valor: String,
    opciones: List<String>,
    error: String?,
    onSeleccion: (String) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(icono, contentDescription = null) },
            trailingIcon = {
                Icon(
                    if (expandido) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
            },
            isError = error != null,
            supportingText = { Text(error ?: "") },
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente que recibe el clic para abrir la lista
        Box(modifier = Modifier.matchParentSize().clickable { expandido = true })

        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        onSeleccion(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}