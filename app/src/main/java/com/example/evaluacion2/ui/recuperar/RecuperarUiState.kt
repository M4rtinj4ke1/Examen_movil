package com.example.evaluacion2.ui.recuperar

// Pasos del flujo de recuperación de contraseña
enum class PasoRecuperacion { SOLICITAR, RESTABLECER, LISTO }

data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.SOLICITAR,
    val correo: String = "",
    // Código que "llegó por correo" (simulado: el caso prohíbe enviar correos reales)
    val codigoRecibido: String? = null,
    val codigo: String = "",
    val nuevaClave: String = "",
    val confirmacion: String = "",
    val correoError: String? = null,
    val codigoError: String? = null,
    val nuevaClaveError: String? = null,
    val confirmacionError: String? = null,
    val errorGeneral: String? = null,
    val mensaje: String? = null,
    val cargando: Boolean = false
)
