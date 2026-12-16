package com.example.evaluacion2.ui.seguimiento

// Formulario de una acción de seguimiento
data class SeguimientoUiState(
    val id: Int = 0,
    val oportunidadId: Int = 0,
    val tipoAccion: String = "",
    val fecha: String = "",
    val resultado: String = "",
    val proximaAccion: String = "",
    val fechaProxima: String = "",
    val observaciones: String = "",
    val tipoAccionError: String? = null,
    val fechaError: String? = null,
    val resultadoError: String? = null,
    val proximaAccionError: String? = null,
    val fechaProximaError: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false
)

// Formulario del resultado de la activación (los números se escriben como texto y se validan al guardar)
data class ResultadoUiState(
    val oportunidadId: Int = 0,
    val fechaRealizacion: String = "",
    val estadoFinal: String = "",
    val asistentes: String = "",
    val contactosGenerados: String = "",
    val interesados: String = "",
    val inscripciones: String = "",
    val evaluacion: Int = 0,
    val aprendizajes: String = "",
    val observaciones: String = "",
    val fechaError: String? = null,
    val estadoFinalError: String? = null,
    val asistentesError: String? = null,
    val contactosError: String? = null,
    val interesadosError: String? = null,
    val inscripcionesError: String? = null,
    val evaluacionError: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false
)
