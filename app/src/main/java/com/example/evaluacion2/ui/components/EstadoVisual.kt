package com.example.evaluacion2.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Color de cada prioridad (rojo = alta, amarillo = media, verde = baja)
fun colorPrioridad(prioridad: String): Color = when (prioridad) {
    "Alta" -> Color(0xFFD32F2F)
    "Media" -> Color(0xFFF9A825)
    else -> Color(0xFF388E3C)
}

// Color de cada estado de la gestión, agrupados por etapa
fun colorEstado(estado: String): Color = when (estado) {
    "Participación confirmada", "Activación realizada" -> Color(0xFF2E7D32)
    "Oportunidad descartada", "Activación cancelada", "Oportunidad cerrada" -> Color(0xFF757575)
    "Propuesta enviada", "En espera de respuesta" -> Color(0xFF1565C0)
    "Requiere seguimiento", "Información incompleta" -> Color(0xFFEF6C00)
    else -> Color(0xFF6A1B9A) // etapas iniciales: identificado, contacto, evaluación
}

// Color según la urgencia de una alerta (3 alta, 2 media, 1 baja)
fun colorUrgencia(urgencia: Int): Color = when (urgencia) {
    3 -> Color(0xFFD32F2F)
    2 -> Color(0xFFF9A825)
    else -> Color(0xFF1565C0)
}

/** Etiqueta redondeada con el estado; el color cambia con una transición suave. */
@Composable
fun EtiquetaEstado(estado: String, modifier: Modifier = Modifier) {
    val color by animateColorAsState(colorEstado(estado), label = "colorEstado")
    Text(
        estado,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = modifier
            .background(color, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}
