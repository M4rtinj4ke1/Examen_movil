package com.example.evaluacion2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario

/**
 * Sesión del usuario guardada en Room (almacenamiento LOCAL).
 * Siempre hay como máximo una fila (id = 1). Permite mantener la sesión abierta
 * al cerrar la app, sin volver a pedir la contraseña.
 * Los usuarios en sí viven en el microservicio (almacenamiento EXTERNO).
 */
@Entity(tableName = "sesion")
data class SesionEntity(
    @PrimaryKey val id: Int = 1,
    val usuarioId: Int,
    val nombre: String,
    val correo: String,
    val rol: String,
    val area: String,
    val zona: String
) {
    fun toUsuario(): Usuario =
        Usuario.crear(usuarioId, nombre, correo, Rol.desde(rol), area, zona)

    companion object {
        fun desde(usuario: Usuario) = SesionEntity(
            usuarioId = usuario.id,
            nombre = usuario.nombre,
            correo = usuario.correo,
            rol = usuario.rol.name,
            area = usuario.area,
            zona = usuario.zona
        )
    }
}
