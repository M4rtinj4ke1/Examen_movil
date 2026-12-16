package com.example.evaluacion2.ui.oportunidad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.ui.components.EtiquetaEstado
import com.example.evaluacion2.ui.components.ImagenInteligente
import com.example.evaluacion2.ui.components.SelectorOpciones
import com.example.evaluacion2.ui.components.colorPrioridad
import com.example.evaluacion2.util.Fechas

// Lista de oportunidades con búsqueda y filtros (la lógica de filtrado está en FiltroOportunidades)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaOportunidadesScreen(
    navController: NavController,
    viewModel: OportunidadViewModel
) {
    val visibles by viewModel.visibles.collectAsState()
    val filtradas by viewModel.filtradas.collectAsState()
    val filtro by viewModel.filtro.collectAsState()
    val regiones by viewModel.regiones.collectAsState()
    val usuario by viewModel.usuario.collectAsState()
    var mostrarFiltros by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Oportunidades") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al menú")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refrescar) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar con el servidor")
                    }
                    // El contador muestra cuántos filtros están activos
                    IconButton(onClick = { mostrarFiltros = !mostrarFiltros }) {
                        BadgedBox(badge = { if (filtro.activos > 0) Badge { Text("${filtro.activos}") } }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filtros")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            // Botón "+": abre el formulario vacío (-1 significa "nueva"). Solo si el rol puede crear
            if (usuario?.puedeCrearOportunidad() == true) {
                FloatingActionButton(onClick = { navController.navigate("form/-1") }) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar oportunidad")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Buscador por nombre, organización, comuna o tipo
            item {
                OutlinedTextField(
                    value = filtro.texto,
                    onValueChange = { viewModel.onFiltroChange(filtro.copy(texto = it)) },
                    label = { Text("Buscar por nombre, organización o comuna") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filtro.texto.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onFiltroChange(filtro.copy(texto = "")) }) {
                                Icon(Icons.Default.Clear, contentDescription = "Borrar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Panel de filtros: se despliega con animación
            item {
                AnimatedVisibility(
                    visible = mostrarFiltros,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    PanelFiltros(
                        filtro = filtro,
                        regiones = regiones,
                        mostrarSoloMias = usuario?.puedeCrearOportunidad() == true,
                        onCambio = viewModel::onFiltroChange,
                        onLimpiar = viewModel::limpiarFiltros
                    )
                }
            }

            item {
                Text(
                    "${filtradas.size} de ${visibles.size} oportunidades",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (filtradas.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            when {
                                visibles.isEmpty() && usuario?.puedeCrearOportunidad() == false -> "No hay participaciones confirmadas"
                                visibles.isEmpty() -> "No hay oportunidades registradas"
                                else -> "No se encontraron oportunidades con estos filtros"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (visibles.isNotEmpty()) {
                            TextButton(onClick = {
                                viewModel.limpiarFiltros()
                                viewModel.onFiltroChange(viewModel.filtro.value.copy(texto = ""))
                            }) { Text("Limpiar búsqueda y filtros") }
                        }
                    }
                }
            }

            // animateItem: las tarjetas se desplazan suavemente al filtrar u ordenar
            items(filtradas, key = { it.id }) { oportunidad ->
                TarjetaOportunidad(
                    oportunidad = oportunidad,
                    modifier = Modifier.animateItem(),
                    onClick = { navController.navigate("detalle/${oportunidad.id}") }
                )
            }
        }
    }
}

@Composable
private fun PanelFiltros(
    filtro: FiltroOportunidades,
    regiones: List<String>,
    mostrarSoloMias: Boolean,
    onCambio: (FiltroOportunidades) -> Unit,
    onLimpiar: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SelectorOpciones(
                etiqueta = "Estado", icono = Icons.Default.CheckCircle, valor = filtro.estado,
                opciones = listOf(FiltroOportunidades.TODOS_ESTADOS) + OportunidadOpciones.estados,
                error = null, onSeleccion = { onCambio(filtro.copy(estado = it)) }
            )
            SelectorOpciones(
                etiqueta = "Tipo", icono = Icons.Default.Category, valor = filtro.tipo,
                opciones = listOf(FiltroOportunidades.TODOS_TIPOS) + OportunidadOpciones.tipos,
                error = null, onSeleccion = { onCambio(filtro.copy(tipo = it)) }
            )
            SelectorOpciones(
                etiqueta = "Región", icono = Icons.Default.Map, valor = filtro.region,
                opciones = listOf(FiltroOportunidades.TODAS_REGIONES) + regiones,
                error = null, onSeleccion = { onCambio(filtro.copy(region = it)) }
            )
            SelectorOpciones(
                etiqueta = "Fecha del evento", icono = Icons.Default.DateRange, valor = filtro.periodo.etiqueta,
                opciones = FiltroOportunidades.Periodo.entries.map { it.etiqueta },
                error = null,
                onSeleccion = { e -> onCambio(filtro.copy(periodo = FiltroOportunidades.Periodo.entries.first { it.etiqueta == e })) }
            )
            SelectorOpciones(
                etiqueta = "Ordenar por", icono = Icons.AutoMirrored.Filled.Sort, valor = filtro.orden.etiqueta,
                opciones = FiltroOportunidades.Orden.entries.map { it.etiqueta },
                error = null,
                onSeleccion = { e -> onCambio(filtro.copy(orden = FiltroOportunidades.Orden.entries.first { it.etiqueta == e })) }
            )

            Text("Prioridad", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(FiltroOportunidades.TODAS) + OportunidadOpciones.prioridades).forEach { prioridad ->
                    FilterChip(
                        selected = filtro.prioridad == prioridad,
                        onClick = { onCambio(filtro.copy(prioridad = prioridad)) },
                        label = { Text(prioridad) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (mostrarSoloMias) {
                    FilterChip(
                        selected = filtro.soloMias,
                        onClick = { onCambio(filtro.copy(soloMias = !filtro.soloMias)) },
                        label = { Text("Solo asignadas a mí") }
                    )
                }
                if (filtro.activos > 0) {
                    TextButton(onClick = onLimpiar) { Text("Limpiar filtros") }
                }
            }
        }
    }
}

@Composable
private fun TarjetaOportunidad(oportunidad: OportunidadEntity, modifier: Modifier, onClick: () -> Unit) {
    // El color de la prioridad cambia con una transición suave al editarla
    val colorIndicador by animateColorAsState(colorPrioridad(oportunidad.prioridad), label = "colorPrioridad")

    Card(modifier = modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            // Foto de evidencia (o ícono de cámara si no tiene)
            ImagenInteligente(uri = oportunidad.fotoUri?.toUri(), modifier = Modifier.size(64.dp))

            Column(modifier = Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(oportunidad.nombre, style = MaterialTheme.typography.titleMedium)
                Text(oportunidad.tipo, style = MaterialTheme.typography.bodySmall)
                EtiquetaEstado(oportunidad.estado)
                if (!oportunidad.fechaEvento.isNullOrBlank()) {
                    DatoConIcono(Icons.Default.CalendarMonth, Fechas.legible(oportunidad.fechaEvento))
                }
                if (!oportunidad.comuna.isNullOrBlank() || !oportunidad.region.isNullOrBlank()) {
                    DatoConIcono(Icons.Default.Place, listOfNotNull(oportunidad.comuna, oportunidad.region).joinToString(", "))
                }
                if (!oportunidad.organizacionNombre.isNullOrBlank()) {
                    DatoConIcono(Icons.Default.Business, oportunidad.organizacionNombre)
                }
                Text(
                    "Responsable: ${oportunidad.responsableNombre ?: "Sin asignar"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Punto de color según la prioridad
            Box(modifier = Modifier.size(14.dp).background(colorIndicador, CircleShape))
        }
    }
}

@Composable
private fun DatoConIcono(icono: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(14.dp))
        Text(texto, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 4.dp))
    }
}
