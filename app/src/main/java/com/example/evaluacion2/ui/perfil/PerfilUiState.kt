package com.example.evaluacion2.ui.perfil

data class PerfilUiState(
    // Datos del perfil (editables)
    val nombre: String = "",
    val area: String = "",
    val zona: String = "",
    val nombreError: String? = null,
    val areaError: String? = null,
    val zonaError: String? = null,
    // Cambio de contraseña
    val claveActual: String = "",
    val claveNueva: String = "",
    val confirmacion: String = "",
    val claveActualError: String? = null,
    val claveNuevaError: String? = null,
    val confirmacionError: String? = null,
    val mostrarCambioClave: Boolean = false,
    // Estado general
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
)
