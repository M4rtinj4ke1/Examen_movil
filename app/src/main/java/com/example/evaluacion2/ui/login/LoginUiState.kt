package com.example.evaluacion2.ui.login

// "Foto" de la pantalla de login: lo escrito, los errores y si está cargando
data class LoginUiState(
    val correo: String = "",
    val clave: String = "",
    val correoError: String? = null,
    val claveError: String? = null,
    val loginError: String? = null,
    val cargando: Boolean = false
)
