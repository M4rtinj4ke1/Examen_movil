package com.example.evaluacion2.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Acción de seguimiento de una oportunidad (Caso 007D, módulo de seguimiento e historial).
 * También se registran automáticamente los cambios de estado (esCambioEstado = true),
 * así el historial muestra todo lo que pasó con la oportunidad.
 */
@Entity(tableName = "seguimientos", indices = [Index("oportunidadId")])
data class SeguimientoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val oportunidadId: Int,
    val usuarioNombre: String,
    val tipoAccion: String,
    val fecha: String,                 // "yyyy-MM-dd"
    val resultado: String,
    val proximaAccion: String = "",
    val fechaProxima: String? = null,  // fecha del próximo seguimiento (para alertas)
    val observaciones: String = "",
    val esCambioEstado: Boolean = false
)
