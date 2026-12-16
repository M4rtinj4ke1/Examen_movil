package com.example.evaluacion2.util

import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.local.SeguimientoEntity
import com.example.evaluacion2.data.model.Alerta

// Resumen numérico para el supervisor (Caso 007D: indicadores generales)
data class Indicadores(
    val total: Int,
    val activas: Int,
    val confirmadas: Int,
    val descartadas: Int,
    val porEstado: Map<String, Int>
) {
    // Porcentaje de oportunidades cerradas (confirmadas o descartadas) que terminaron confirmadas
    val tasaConfirmacion: Int
        get() = if (confirmadas + descartadas == 0) 0 else confirmadas * 100 / (confirmadas + descartadas)
}

/**
 * Calcula las alertas a partir de las oportunidades y sus seguimientos.
 * Es lógica pura (sin Android ni base de datos): recibe la fecha de hoy como parámetro
 * para poder probarla con cualquier fecha.
 */
object GeneradorAlertas {

    const val DIAS_EVENTO_PROXIMO = 14
    const val DIAS_SEGUIMIENTO_PROXIMO = 3

    // Estados en los que la oportunidad ya no necesita gestión
    val ESTADOS_CERRADOS = setOf(
        "Oportunidad descartada", "Activación realizada", "Activación cancelada", "Oportunidad cerrada"
    )
    private val ESTADOS_CONFIRMADOS = setOf("Participación confirmada", "Activación realizada")
    private val ESTADOS_SIN_RESPUESTA = setOf("Propuesta enviada", "En espera de respuesta")
    private val ESTADOS_SIN_CONTACTO = setOf("Evento identificado", "Contacto pendiente")

    fun generar(
        oportunidades: List<OportunidadEntity>,
        seguimientos: List<SeguimientoEntity>,
        hoy: String
    ): List<Alerta> {
        // Último seguimiento con próxima acción programada de cada oportunidad
        val ultimoSeguimiento = seguimientos
            .filter { !it.esCambioEstado && !it.fechaProxima.isNullOrBlank() }
            .groupBy { it.oportunidadId }
            .mapValues { (_, lista) -> lista.maxWith(compareBy({ it.fecha }, { it.id })) }

        return oportunidades
            .filter { it.estado !in ESTADOS_CERRADOS }
            .flatMap { op -> alertasDe(op, ultimoSeguimiento[op.id], hoy) }
            .sortedByDescending { it.urgencia }
    }

    private fun alertasDe(op: OportunidadEntity, seguimiento: SeguimientoEntity?, hoy: String): List<Alerta> {
        val alertas = mutableListOf<Alerta>()

        // Evento dentro de los próximos 14 días
        Fechas.diasEntre(hoy, op.fechaEvento)?.let { dias ->
            if (dias in 0..DIAS_EVENTO_PROXIMO) alertas.add(Alerta.EventoProximo(op.id, op.nombre, dias, op.fechaEvento!!))
        }

        // Próxima acción de seguimiento vencida o cercana
        if (seguimiento != null) {
            val dias = Fechas.diasEntre(hoy, seguimiento.fechaProxima)
            val accion = seguimiento.proximaAccion.ifBlank { seguimiento.tipoAccion }
            when {
                dias == null -> Unit
                dias < 0 -> alertas.add(Alerta.SeguimientoAtrasado(op.id, op.nombre, -dias, accion))
                dias <= DIAS_SEGUIMIENTO_PROXIMO -> alertas.add(Alerta.SeguimientoProximo(op.id, op.nombre, dias, accion))
            }
        }

        // Estado de la gestión
        when (op.estado) {
            in ESTADOS_SIN_RESPUESTA -> alertas.add(Alerta.PropuestaSinRespuesta(op.id, op.nombre))
            in ESTADOS_SIN_CONTACTO -> alertas.add(Alerta.SinContacto(op.id, op.nombre))
        }

        // Datos clave que faltan
        val faltantes = listOfNotNull(
            "fecha del evento".takeIf { op.fechaEvento.isNullOrBlank() },
            "región".takeIf { op.region.isNullOrBlank() },
            "organización".takeIf { op.organizacionNombre.isNullOrBlank() },
            "responsable".takeIf { op.responsableId == null }
        )
        if (faltantes.isNotEmpty()) alertas.add(Alerta.InformacionIncompleta(op.id, op.nombre, faltantes))

        return alertas
    }

    fun indicadores(oportunidades: List<OportunidadEntity>): Indicadores = Indicadores(
        total = oportunidades.size,
        activas = oportunidades.count { it.estado !in ESTADOS_CERRADOS },
        confirmadas = oportunidades.count { it.estado in ESTADOS_CONFIRMADOS },
        descartadas = oportunidades.count { it.estado == "Oportunidad descartada" },
        porEstado = oportunidades.groupingBy { it.estado }.eachCount()
    )
}
