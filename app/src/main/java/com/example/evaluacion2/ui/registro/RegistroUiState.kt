package com.example.evaluacion2.ui.registro

import com.example.evaluacion2.util.Validador

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val area: String = "",
    val zona: String = "",
    // null = el campo está bien
    val nombreError: String? = null,
    val correoError: String? = null,
    val claveError: String? = null,
    val confirmacionError: String? = null,
    val areaError: String? = null,
    val zonaError: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val registroExitoso: Boolean = false
) {
    // Nivel 0-4 para la barra de seguridad de la contraseña
    val fortalezaClave: Int get() = Validador.fortaleza(clave)
}
