package com.example.evaluacion2.data.remote

import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario

// Objetos que viajan en JSON entre la app y el microservicio api-usuarios

// Respuesta del servidor con los datos públicos del usuario (sin contraseña)
data class UsuarioDto(
    val id: Int,
    val nombre: String,
    val correo: String,
    val rol: String,
    val area: String?,
    val zona: String?,
    val activo: Boolean = true
) {
    // Convierte el DTO en la subclase de Usuario que corresponde a su rol
    fun toUsuario(): Usuario =
        Usuario.crear(id, nombre, correo, Rol.desde(rol), area.orEmpty(), zona.orEmpty())
}

data class LoginRequest(val correo: String, val clave: String)

data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val clave: String,
    val area: String,
    val zona: String
)

data class RecuperarRequest(val correo: String)

data class RestablecerRequest(val correo: String, val codigo: String, val nuevaClave: String)

data class PerfilRequest(val nombre: String, val area: String, val zona: String)

data class CambioClaveRequest(val claveActual: String, val claveNueva: String)

data class CambioRolRequest(val rol: String)

data class CambioEstadoRequest(val activo: Boolean)

// El servidor no envía correos reales (lo prohíbe el caso): devuelve el código para simularlo
data class RecuperarResponse(val mensaje: String, val codigoDemo: String)

data class MensajeResponse(val mensaje: String)

// Formato de error del GlobalExceptionHandler del microservicio
data class ErrorResponse(
    val status: Int,
    val mensaje: String,
    val errores: Map<String, String>?
)
