package com.example.evaluacion2.data.model

// Los 4 roles de la app (Caso 007D). El nombre (name) coincide con el enum Rol del microservicio
enum class Rol(val etiqueta: String) {
    ADMINISTRADOR("Administrador"),
    SUPERVISOR("Supervisor comercial"),
    EJECUTIVO("Ejecutivo comercial"),
    MARKETING("Marketing y comunicaciones");

    companion object {
        // Convierte el texto que llega de la API o de Room en un Rol.
        // Lanza una excepción si el texto no corresponde a ningún rol
        fun desde(texto: String): Rol =
            entries.firstOrNull { it.name == texto }
                ?: throw IllegalArgumentException("Rol desconocido: $texto")
    }
}
