package com.example.evaluacion2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// @Entity le dice a Room que esta clase es una tabla llamada "oportunidades"
@Entity(tableName = "oportunidades")
data class OportunidadEntity(
    // Número único de cada oportunidad. Room lo asigna solo (1, 2, 3...)
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val tipo: String,
    val descripcion: String,
    val fuente: String,
    val prioridad: String,
    val potencial: String,
    val estado: String,
    val observaciones: String,
    // Foto de evidencia (dirección de la imagen guardada) y ubicación. Null = no se registró
    val fotoUri: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    // Responsable interno: id y nombre del usuario del microservicio api-usuarios. Null = sin asignar
    val responsableId: Int? = null,
    val responsableNombre: String? = null,
    // ---------- Datos del evento (todos opcionales: si faltan, la app genera una alerta de "información incompleta") ----------
    // Las fechas se guardan como texto "yyyy-MM-dd" (mismo formato que el microservicio)
    val fechaDeteccion: String? = null,
    val fechaEvento: String? = null,
    val fechaTermino: String? = null,
    val horario: String? = null,          // "HH:mm"
    val region: String? = null,
    val comuna: String? = null,
    val organizacionId: Int? = null,      // organización registrada en Room
    val organizacionNombre: String? = null,
    val publicoObjetivo: String? = null,
    val publicoEsperado: Int? = null,     // cantidad estimada de asistentes
    val condiciones: String? = null,
    val costoReferencial: Int? = null,    // costo ficticio en pesos
    val fechaActualizacion: String? = null
)
