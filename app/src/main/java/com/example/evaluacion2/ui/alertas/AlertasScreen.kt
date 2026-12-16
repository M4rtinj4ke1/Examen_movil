package com.example.evaluacion2.ui.alertas

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.evaluacion2.data.model.Alerta
import com.example.evaluacion2.data.model.CategoriaAlerta
import com.example.evaluacion2.ui.components.colorEstado
import com.example.evaluacion2.ui.components.colorUrgencia
import com.example.evaluacion2.util.Indicadores

// Alertas internas e indicadores generales (Caso 007D: módulo de alertas y recordatorios)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertasScreen(
    navController: NavController,
    viewModel: AlertasViewModel
) {
    val alertas by viewModel.alertas.collectAsState()
    val filtradas by viewModel.alertasFiltradas.collectAsState()
    val categoria by viewModel.categoria.collectAsState()
    val indicadores by viewModel.indicadores.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alertas y recordatorios") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { PanelIndicadores(indicadores) }

            // Filtro por categoría, con el número de alertas de cada una
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = categoria == null,
                        onClick = { viewModel.onCategoriaChange(null) },
                        label = { Text("Todas (${alertas.size})") }
                    )
                    CategoriaAlerta.entries.forEach { cat ->
                        FilterChip(
                            selected = categoria == cat,
                            onClick = { viewModel.onCategoriaChange(cat) },
                            label = { Text("${cat.etiqueta} (${alertas.count { it.categoria == cat }})") }
                        )
                    }
                }
            }

            if (filtradas.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.secondary)
                        Text("No tienes alertas pendientes", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            items(filtradas, key = { "${it::class.simpleName}-${it.oportunidadId}" }) { alerta ->
                TarjetaAlerta(
                    alerta = alerta,
                    modifier = Modifier.animateItem(),
                    onClick = { navController.navigate("detalle/${alerta.oportunidadId}") }
                )
            }
        }
    }
}

@Composable
private fun PanelIndicadores(indicadores: Indicadores) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Indicadores generales", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Cifra("Total", indicadores.total, Modifier.weight(1f))
                Cifra("Activas", indicadores.activas, Modifier.weight(1f))
                Cifra("Confirmadas", indicadores.confirmadas, Modifier.weight(1f))
            }
            Text("Tasa de confirmación: ${indicadores.tasaConfirmacion} %", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(
                progress = { indicadores.tasaConfirmacion / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp)
            )
            // Barras por estado (proporción de oportunidades en cada etapa)
            indicadores.porEstado.entries.sortedByDescending { it.value }.forEach { (estado, cantidad) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(estado, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .width((120 * cantidad / maxOf(indicadores.total, 1)).dp)
                            .height(8.dp)
                            .background(colorEstado(estado), MaterialTheme.shapes.small)
                    )
                    Text(" $cantidad", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun Cifra(titulo: String, valor: Int, modifier: Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
            .padding(10.dp)
    ) {
        Text("$valor", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(titulo, style = MaterialTheme.typography.labelSmall)
    }
}

// Ícono de cada tipo de alerta: "when" sobre la sealed class (el compilador obliga a cubrir todos los tipos)
private fun iconoDe(alerta: Alerta): ImageVector = when (alerta) {
    is Alerta.EventoProximo -> Icons.Default.Event
    is Alerta.SeguimientoAtrasado -> Icons.Default.WarningAmber
    is Alerta.SeguimientoProximo -> Icons.Default.Schedule
    is Alerta.PropuestaSinRespuesta -> Icons.Default.HourglassBottom
    is Alerta.SinContacto -> Icons.Default.ContactPage
    is Alerta.InformacionIncompleta -> Icons.Default.ReportProblem
}

@Composable
private fun TarjetaAlerta(alerta: Alerta, modifier: Modifier, onClick: () -> Unit) {
    val color = colorUrgencia(alerta.urgencia)
    // Las alertas urgentes "laten" para llamar la atención
    val latido = rememberInfiniteTransition(label = "latidoAlerta")
    val escala by latido.animateFloat(
        initialValue = 1f,
        targetValue = if (alerta.urgencia >= 3) 1.2f else 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "escalaIcono"
    )

    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
            // Franja de color según la urgencia
            Box(Modifier.width(6.dp).fillMaxHeight().background(color))
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (alerta.urgencia >= 3) Icons.Default.NotificationsActive else iconoDe(alerta),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.scale(escala)
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(alerta.titulo, style = MaterialTheme.typography.titleSmall)
                    Text(alerta.detalle, style = MaterialTheme.typography.bodySmall)
                    Text(alerta.categoria.etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
