package com.example.evaluacion2.ui.oportunidad
import android.net.Uri

// "Foto" del formulario: lo que hay escrito y los errores de cada campo
data class OportunidadUiState(
    val id: Int = 0,
    val nombre: String = "",
    val tipo: String = "",
    val descripcion: String = "",
    val fuente: String = "",
    val prioridad: String = "",
    val potencial: String = "",
    val estado: String = "Evento identificado",
    val observaciones: String = "",
    val fotoUri: Uri? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    // Responsable interno asignado (null = sin asignar)
    val responsableId: Int? = null,
    val responsableNombre: String? = null,
    // Responsable que tenía al abrirla (para revisar si el ejecutivo puede editarla)
    val responsableIdOriginal: Int? = null,
    // Mensaje cuando el rol no tiene permiso para la acción
    val errorPermiso: String? = null,
    // Estado que tenía al abrirla: si cambia, se registra en el historial
    val estadoOriginal: String? = null,
    // ---------- Datos del evento (texto tal como lo escribe el usuario; se convierte al guardar) ----------
    val fechaDeteccion: String = "",
    val fechaEvento: String = "",
    val fechaTermino: String = "",
    val horario: String = "",
    val region: String = "",
    val comuna: String = "",
    val organizacionId: Int? = null,
    val organizacionNombre: String = "",
    val publicoObjetivo: String = "",
    val publicoEsperado: String = "",
    val condiciones: String = "",
    val costoReferencial: String = "",
    val fechaEventoError: String? = null,
    val fechaTerminoError: String? = null,
    val horarioError: String? = null,
    val publicoEsperadoError: String? = null,
    val costoError: String? = null,
    // Un error en null significa que el campo está bien
    val nombreError: String? = null,
    val tipoError: String? = null,
    val descripcionError: String? = null,
    val fuenteError: String? = null,
    val prioridadError: String? = null,
    val potencialError: String? = null,
    val guardando: Boolean = false,
    val guardadoExitosamente: Boolean = false
)