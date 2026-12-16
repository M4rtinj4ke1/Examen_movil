package com.example.evaluacion2.ui.oportunidad

// Opciones que puede elegir el usuario en el formulario
object OportunidadOpciones {
    val tipos = listOf(
        "Evento corporativo",
        "Feria empresarial",
        "Actividad municipal",
        "Jornada de beneficios",
        "Feria institucional",
        "Actividad de trabajadores",
        "Activación comercial",
        "Otra instancia relevante"
    )
    val prioridades = listOf("Alta", "Media", "Baja")
    val potenciales = listOf("Alto", "Medio", "Bajo")
    val estados = listOf(
        "Evento identificado",
        "Contacto pendiente",
        "Contacto realizado",
        "Propuesta enviada",
        "En espera de respuesta",
        "Participación confirmada",
        "Oportunidad descartada",
        // Estados adicionales sugeridos por el caso para mejorar la trazabilidad
        "En evaluación",
        "Requiere seguimiento",
        "Activación realizada",
        "Activación cancelada",
        "Oportunidad cerrada"
    )
    val publicosObjetivo = listOf(
        "Trabajadores", "Familias", "Público general", "Estudiantes", "Adultos mayores", "Socios o afiliados"
    )
    // Tipos de acción de seguimiento (Caso 007D)
    val tiposAccion = listOf(
        "Investigación inicial", "Búsqueda de contacto", "Primer contacto", "Envío de presentación",
        "Envío de propuesta", "Solicitud de antecedentes", "Reunión", "Llamada", "Seguimiento",
        "Recepción de respuesta", "Confirmación", "Cierre"
    )
    val estadosFinales = listOf("Activación realizada", "Activación cancelada")
}