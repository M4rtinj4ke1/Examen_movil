package com.example.evaluacion2.ui.oportunidad

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.local.ResultadoEntity
import com.example.evaluacion2.data.local.SeguimientoEntity
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.ui.components.EtiquetaEstado
import com.example.evaluacion2.ui.components.ImagenInteligente
import com.example.evaluacion2.ui.components.colorPrioridad
import com.example.evaluacion2.ui.seguimiento.ResultadoViewModel
import com.example.evaluacion2.ui.seguimiento.SeguimientoViewModel
import com.example.evaluacion2.util.Fechas
import java.text.NumberFormat
import java.util.Locale

// Estados en los que ya se puede registrar el resultado de la activación
private val ESTADOS_CON_RESULTADO = setOf("Participación confirmada", "Activación realizada", "Activación cancelada")

/**
 * Detalle de una oportunidad en 3 pestañas: información (evento y gestión),
 * historial (seguimientos y cambios de estado) y resultado de la activación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleOportunidadScreen(
    navController: NavController,
    viewModel: OportunidadViewModel,
    seguimientoViewModel: SeguimientoViewModel,
    resultadoViewModel: ResultadoViewModel,
    oportunidadId: Int
) {
    val oportunidades by viewModel.oportunidades.collectAsState()
    val usuario by viewModel.usuario.collectAsState()
    val historial by seguimientoViewModel.historial.collectAsState()
    val resultado by resultadoViewModel.resultado.collectAsState()
    val oportunidad = oportunidades.find { it.id == oportunidadId }
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    // Empieza a observar el historial y el resultado de esta oportunidad
    LaunchedEffect(oportunidadId) {
        seguimientoViewModel.observarOportunidad(oportunidadId)
        resultadoViewModel.observarOportunidad(oportunidadId)
    }

    if (confirmarEliminar && oportunidad != null) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar oportunidad") },
            text = { Text("Se eliminará también su historial y resultado. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    viewModel.eliminarOportunidad(oportunidad)
                    navController.popBackStack()
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de oportunidad") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (oportunidad != null && usuario?.puedeEditar(oportunidad) == true) {
                        IconButton(onClick = { navController.navigate("form/${oportunidad.id}") }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar oportunidad")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (oportunidad == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No se encontró esta oportunidad.")
            }
            return@Scaffold
        }

        val puedeEditar = usuario?.puedeEditar(oportunidad) == true

        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Encabezado(oportunidad)

            PrimaryTabRow(selectedTabIndex = pestana) {
                Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Información") })
                Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Historial (${historial.size})") })
                Tab(selected = pestana == 2, onClick = { pestana = 2 }, text = { Text("Resultado") })
            }

            // El contenido de cada pestaña aparece con un fundido
            AnimatedContent(
                targetState = pestana,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "pestanaDetalle"
            ) { indice ->
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (indice) {
                        0 -> PestanaInformacion(
                            oportunidad = oportunidad,
                            puedeEliminar = usuario?.puedeEliminar(oportunidad) == true,
                            onEliminar = { confirmarEliminar = true }
                        )
                        1 -> PestanaHistorial(
                            historial = historial,
                            puedeRegistrar = puedeEditar,
                            onNuevo = { navController.navigate("seguimientoForm/${oportunidad.id}/-1") },
                            onEditar = { s -> navController.navigate("seguimientoForm/${oportunidad.id}/${s.id}") },
                            onEliminar = { s -> seguimientoViewModel.eliminar(s) }
                        )
                        else -> PestanaResultado(
                            oportunidad = oportunidad,
                            resultado = resultado,
                            usuario = usuario,
                            onRegistrar = { navController.navigate("resultado/${oportunidad.id}") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Encabezado(oportunidad: OportunidadEntity) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(oportunidad.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(oportunidad.tipo, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EtiquetaEstado(oportunidad.estado)
                Box(Modifier.size(10.dp).background(colorPrioridad(oportunidad.prioridad), CircleShape))
                Text("Prioridad ${oportunidad.prioridad}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun PestanaInformacion(oportunidad: OportunidadEntity, puedeEliminar: Boolean, onEliminar: () -> Unit) {
    val pesos = NumberFormat.getCurrencyInstance(Locale("es", "CL"))

    Seccion("Evento") {
        val fechas = when {
            oportunidad.fechaEvento.isNullOrBlank() -> "Sin fecha"
            oportunidad.fechaTermino.isNullOrBlank() || oportunidad.fechaTermino == oportunidad.fechaEvento ->
                Fechas.legible(oportunidad.fechaEvento)
            else -> "${Fechas.legible(oportunidad.fechaEvento)} al ${Fechas.legible(oportunidad.fechaTermino)}"
        }
        DetalleCampo("Fecha", fechas + (oportunidad.horario?.let { " · $it hrs" } ?: ""))
        DetalleCampo("Ubicación", listOfNotNull(oportunidad.comuna, oportunidad.region).joinToString(", "))
        DetalleCampo("Organización responsable", oportunidad.organizacionNombre.orEmpty())
        DetalleCampo("Público objetivo", oportunidad.publicoObjetivo.orEmpty())
        DetalleCampo("Público esperado", oportunidad.publicoEsperado?.let { "$it asistentes" }.orEmpty())
        DetalleCampo("Costo referencial", oportunidad.costoReferencial?.let { pesos.format(it) }.orEmpty())
        DetalleCampo("Condiciones de participación", oportunidad.condiciones.orEmpty())
    }

    Seccion("Gestión") {
        DetalleCampo("Descripción", oportunidad.descripcion)
        DetalleCampo("Fuente de información", oportunidad.fuente)
        DetalleCampo("Potencial comercial", oportunidad.potencial)
        DetalleCampo("Responsable", oportunidad.responsableNombre ?: "Sin asignar")
        DetalleCampo("Detectada", Fechas.legible(oportunidad.fechaDeteccion))
        DetalleCampo("Última actualización", Fechas.legible(oportunidad.fechaActualizacion))
        DetalleCampo("Observaciones", oportunidad.observaciones)
    }

    Seccion("Evidencia") {
        ImagenInteligente(uri = oportunidad.fotoUri?.toUri(), modifier = Modifier.fillMaxWidth().height(200.dp))
        DetalleCampo(
            "Coordenadas",
            if (oportunidad.latitud != null && oportunidad.longitud != null)
                "%.5f, %.5f".format(oportunidad.latitud, oportunidad.longitud) else ""
        )
    }

    if (puedeEliminar) {
        Button(
            onClick = onEliminar,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Eliminar oportunidad")
        }
    }
}

@Composable
private fun PestanaHistorial(
    historial: List<SeguimientoEntity>,
    puedeRegistrar: Boolean,
    onNuevo: () -> Unit,
    onEditar: (SeguimientoEntity) -> Unit,
    onEliminar: (SeguimientoEntity) -> Unit
) {
    val hoy = Fechas.hoy()
    if (puedeRegistrar) {
        Button(onClick = onNuevo, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Registrar seguimiento")
        }
    }
    if (historial.isEmpty()) {
        Text("Aún no hay acciones registradas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    // Línea de tiempo: lo más reciente arriba
    historial.forEach { s ->
        val atrasado = (Fechas.diasEntre(hoy, s.fechaProxima) ?: 0) < 0
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (s.esCambioEstado) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!s.esCambioEstado && puedeRegistrar) Modifier.clickable { onEditar(s) } else Modifier)
        ) {
            Row(Modifier.padding(12.dp)) {
                Icon(
                    if (s.esCambioEstado) Icons.Default.SwapHoriz else Icons.Default.TaskAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.tipoAccion, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${Fechas.legible(s.fecha)} · ${s.usuarioNombre}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(s.resultado, style = MaterialTheme.typography.bodyMedium)
                    if (s.proximaAccion.isNotBlank()) {
                        Text(
                            "Próxima acción: ${s.proximaAccion} (${Fechas.legible(s.fechaProxima)})" +
                                    if (atrasado) " · ATRASADA" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (atrasado) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (s.observaciones.isNotBlank()) {
                        Text(s.observaciones, style = MaterialTheme.typography.bodySmall)
                    }
                }
                // Los cambios de estado no se borran: son la trazabilidad de la gestión
                if (!s.esCambioEstado && puedeRegistrar) {
                    IconButton(onClick = { onEliminar(s) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar seguimiento")
                    }
                }
            }
        }
    }
}

@Composable
private fun PestanaResultado(
    oportunidad: OportunidadEntity,
    resultado: ResultadoEntity?,
    usuario: Usuario?,
    onRegistrar: () -> Unit
) {
    val habilitado = oportunidad.estado in ESTADOS_CON_RESULTADO
    val puedeRegistrar = habilitado && usuario?.puedeEditar(oportunidad) == true

    if (resultado == null) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.tertiary)
            Text(
                if (habilitado) "Aún no se registra el resultado de esta activación."
                else "El resultado se registra cuando la participación está confirmada.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    } else {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaEstado(resultado.estadoFinal)
                    Spacer(Modifier.width(8.dp))
                    Text(Fechas.legible(resultado.fechaRealizacion), style = MaterialTheme.typography.labelMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Indicador("Asistentes", resultado.asistentes.toString(), Modifier.weight(1f))
                    Indicador("Contactos", resultado.contactosGenerados.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Indicador("Interesados", resultado.interesados.toString(), Modifier.weight(1f))
                    Indicador("Inscripciones", resultado.inscripciones.toString(), Modifier.weight(1f))
                }
                Text("Conversión: ${resultado.tasaConversion()} % de los interesados se inscribió")
                Row {
                    (1..5).forEach { i ->
                        Icon(
                            if (i <= resultado.evaluacion) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = Color(0xFFF4A259)
                        )
                    }
                }
                HorizontalDivider()
                DetalleCampo("Aprendizajes", resultado.aprendizajes)
                DetalleCampo("Observaciones", resultado.observaciones)
            }
        }
    }

    if (puedeRegistrar) {
        OutlinedButton(onClick = onRegistrar, modifier = Modifier.fillMaxWidth()) {
            Text(if (resultado == null) "Registrar resultado" else "Editar resultado")
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(titulo, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            contenido()
        }
    }
}

@Composable
private fun DetalleCampo(etiqueta: String, valor: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor.ifBlank { "Sin información" }, style = MaterialTheme.typography.bodyLarge)
    }
}
