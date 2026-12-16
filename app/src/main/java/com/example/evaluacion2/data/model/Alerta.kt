package com.example.evaluacion2.data.model

import com.example.evaluacion2.util.Fechas

// Grupos de alertas para filtrar en la pantalla
enum class CategoriaAlerta(val etiqueta: String) {
    EVENTOS("Eventos próximos"),
    SEGUIMIENTOS("Seguimientos"),
    GESTION("Gestión pendiente"),
    DATOS("Datos incompletos")
}

/**
 * Aviso interno de la app (Caso 007D, módulo de alertas y recordatorios).
 * sealed class: solo existen estos tipos de alerta, y cada uno define su propio
 * título, detalle y urgencia (polimorfismo). La pantalla las muestra todas igual.
 */
sealed class Alerta(val oportunidadId: Int, val nombreOportunidad: String) {
    abstract val categoria: CategoriaAlerta
    abstract val titulo: String
    abstract val detalle: String
    // 3 = alta, 2 = media, 1 = baja. Se usa para ordenar y para el color
    abstract val urgencia: Int

    class EventoProximo(id: Int, nombre: String, val diasRestantes: Long, val fecha: String) : Alerta(id, nombre) {
        override val categoria = CategoriaAlerta.EVENTOS
        override val titulo get() = when (diasRestantes) {
            0L -> "El evento es hoy"
            1L -> "El evento es mañana"
            else -> "Evento en $diasRestantes días"
        }
        override val detalle get() = "$nombreOportunidad · ${Fechas.legible(fecha)}"
        override val urgencia get() = if (diasRestantes <= 3) 3 else 2
    }

    class SeguimientoAtrasado(id: Int, nombre: String, val diasAtraso: Long, val accion: String) : Alerta(id, nombre) {
        override val categoria = CategoriaAlerta.SEGUIMIENTOS
        override val titulo get() = "Seguimiento atrasado $diasAtraso ${if (diasAtraso == 1L) "día" else "días"}"
        override val detalle get() = "$nombreOportunidad · Pendiente: $accion"
        override val urgencia = 3
    }

    class SeguimientoProximo(id: Int, nombre: String, val diasRestantes: Long, val accion: String) : Alerta(id, nombre) {
        override val categoria = CategoriaAlerta.SEGUIMIENTOS
        override val titulo get() = if (diasRestantes == 0L) "Seguimiento para hoy" else "Seguimiento en $diasRestantes días"
        override val detalle get() = "$nombreOportunidad · $accion"
        override val urgencia = 2
    }

    class PropuestaSinRespuesta(id: Int, nombre: String) : Alerta(id, nombre) {
        override val categoria = CategoriaAlerta.GESTION
        override val titulo = "Propuesta sin respuesta"
        override val detalle get() = "$nombreOportunidad · Haz seguimiento con la organización"
        override val urgencia = 2
    }

    class SinContacto(id: Int, nombre: String) : Alerta(id, nombre) {
        override val categoria = CategoriaAlerta.GESTION
        override val titulo = "Oportunidad sin contacto"
        override val detalle get() = "$nombreOportunidad · Aún no se contacta a la organización"
        override val urgencia = 1
    }

    class InformacionIncompleta(id: Int, nombre: String, val faltantes: List<String>) : Alerta(id, nombre) {
        override val categoria = CategoriaAlerta.DATOS
        override val titulo = "Información incompleta"
        override val detalle get() = "$nombreOportunidad · Falta: ${faltantes.joinToString(", ")}"
        override val urgencia = 1
    }
}
