package com.example.evaluacion2.data.remote

import com.google.gson.Gson
import retrofit2.Response

/**
 * Excepciones propias de la app al hablar con los microservicios.
 * Son específicas para que el ViewModel sepa qué mensaje mostrar en cada caso.
 */

// El servidor respondió con error (400, 401, 403, 404, 409...). "errores" trae el mensaje de cada campo
class ApiException(
    val codigo: Int,
    mensaje: String,
    val errores: Map<String, String> = emptyMap()
) : Exception(mensaje) {

    companion object {
        // Lee el cuerpo de error del GlobalExceptionHandler. Si no se puede leer, usa un mensaje genérico
        fun desde(response: Response<*>): ApiException {
            val error = try {
                response.errorBody()?.string()?.let { Gson().fromJson(it, ErrorResponse::class.java) }
            } catch (e: Exception) {
                null
            }
            val mensaje = error?.mensaje ?: mensajePorCodigo(response.code())
            return ApiException(response.code(), mensaje, error?.errores.orEmpty())
        }

        fun mensajePorCodigo(codigo: Int): String = when (codigo) {
            400 -> "Hay datos inválidos"
            401 -> "Credenciales incorrectas"
            403 -> "No tienes permiso para esta acción"
            404 -> "No se encontró el recurso"
            409 -> "El registro ya existe"
            else -> "Error del servidor ($codigo)"
        }
    }
}

// No se pudo conectar (microservicio apagado, sin internet, timeout)
class SinConexionException(causa: Throwable) :
    Exception("No se pudo conectar con el servidor. Revisa que el microservicio esté encendido", causa)
