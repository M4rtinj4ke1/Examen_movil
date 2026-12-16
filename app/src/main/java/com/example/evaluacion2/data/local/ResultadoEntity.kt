package com.example.evaluacion2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resultado ficticio de una activación (Caso 007D, punto 28).
 * Una oportunidad tiene como máximo un resultado: por eso la clave es el id de la oportunidad.
 */
@Entity(tableName = "resultados")
data class ResultadoEntity(
    @PrimaryKey val oportunidadId: Int,
    val fechaRealizacion: String,      // "yyyy-MM-dd"
    val estadoFinal: String,           // "Activación realizada" o "Activación cancelada"
    val asistentes: Int,
    val contactosGenerados: Int,
    val interesados: Int,
    val inscripciones: Int,
    val evaluacion: Int,               // 1 a 5 estrellas
    val aprendizajes: String = "",
    val observaciones: String = ""
) {
    // Porcentaje de interesados que terminó inscribiéndose
    fun tasaConversion(): Int =
        if (interesados == 0) 0 else (inscripciones * 100) / interesados
}
