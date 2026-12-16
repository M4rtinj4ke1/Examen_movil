package com.example.evaluacion2.ui.seguimiento

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.local.ResultadoEntity
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.repository.OportunidadRepository
import com.example.evaluacion2.data.repository.SeguimientoRepository
import com.example.evaluacion2.ui.oportunidad.OportunidadOpciones
import com.example.evaluacion2.util.Fechas
import com.example.evaluacion2.util.Validador
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Resultado de la activación (Caso 007D, punto 28). Al guardarlo, la oportunidad pasa al
 * estado final elegido ("Activación realizada" o "Activación cancelada") y queda en el historial.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ResultadoViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: SeguimientoRepository = AppDatabase.getDatabase(application).let {
        SeguimientoRepository(it.seguimientoDao(), it.resultadoDao())
    },
    private val oportunidadRepository: OportunidadRepository = OportunidadRepository(
        AppDatabase.getDatabase(application).oportunidadDao()
    )
) : AndroidViewModel(application) {

    private val _oportunidadId = MutableStateFlow(0)

    // Resultado guardado de la oportunidad que se está mirando (null si aún no tiene)
    val resultado: StateFlow<ResultadoEntity?> = _oportunidadId
        .flatMapLatest { id -> repository.resultado(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _estado = MutableStateFlow(ResultadoUiState())
    val estado: StateFlow<ResultadoUiState> = _estado.asStateFlow()

    fun observarOportunidad(oportunidadId: Int) {
        _oportunidadId.value = oportunidadId
    }

    // Abre el formulario: si ya había un resultado lo carga para editarlo
    fun cargar(oportunidadId: Int) {
        viewModelScope.launch {
            val r = repository.obtenerResultado(oportunidadId)
            _estado.value = if (r == null) ResultadoUiState(oportunidadId = oportunidadId, fechaRealizacion = Fechas.hoy())
            else ResultadoUiState(
                oportunidadId = r.oportunidadId, fechaRealizacion = r.fechaRealizacion, estadoFinal = r.estadoFinal,
                asistentes = r.asistentes.toString(), contactosGenerados = r.contactosGenerados.toString(),
                interesados = r.interesados.toString(), inscripciones = r.inscripciones.toString(),
                evaluacion = r.evaluacion, aprendizajes = r.aprendizajes, observaciones = r.observaciones
            )
        }
    }

    private fun digitos(v: String) = v.filter(Char::isDigit)

    fun onFechaChange(v: String) = _estado.update { it.copy(fechaRealizacion = v, fechaError = null) }
    fun onEstadoFinalChange(v: String) = _estado.update { it.copy(estadoFinal = v, estadoFinalError = null) }
    fun onAsistentesChange(v: String) = _estado.update { it.copy(asistentes = digitos(v), asistentesError = null) }
    fun onContactosChange(v: String) = _estado.update { it.copy(contactosGenerados = digitos(v), contactosError = null) }
    fun onInteresadosChange(v: String) = _estado.update { it.copy(interesados = digitos(v), interesadosError = null) }
    fun onInscripcionesChange(v: String) = _estado.update { it.copy(inscripciones = digitos(v), inscripcionesError = null) }
    fun onEvaluacionChange(v: Int) = _estado.update { it.copy(evaluacion = v, evaluacionError = null) }
    fun onAprendizajesChange(v: String) = _estado.update { it.copy(aprendizajes = v) }
    fun onObservacionesChange(v: String) = _estado.update { it.copy(observaciones = v) }

    fun validar(hoy: String = Fechas.hoy()): Boolean {
        val e = _estado.value
        val asistentes = e.asistentes.toIntOrNull()
        val interesados = e.interesados.toIntOrNull()
        val validado = e.copy(
            fechaError = Validador.fechaNoFutura(e.fechaRealizacion, hoy),
            estadoFinalError = if (e.estadoFinal !in OportunidadOpciones.estadosFinales) "Selecciona el estado final" else null,
            asistentesError = Validador.enteroObligatorio(e.asistentes, "La cantidad de asistentes"),
            // Reglas de coherencia entre los números
            contactosError = Validador.enteroObligatorio(e.contactosGenerados, "La cantidad de contactos")
                ?: if (asistentes != null && e.contactosGenerados.toInt() > asistentes) "No puede superar a los asistentes" else null,
            interesadosError = Validador.enteroObligatorio(e.interesados, "La cantidad de interesados")
                ?: if (asistentes != null && e.interesados.toInt() > asistentes) "No puede superar a los asistentes" else null,
            inscripcionesError = Validador.enteroObligatorio(e.inscripciones, "La cantidad de inscripciones")
                ?: if (interesados != null && e.inscripciones.toInt() > interesados) "No puede superar a los interesados" else null,
            evaluacionError = if (e.evaluacion !in 1..5) "Califica la activación de 1 a 5" else null
        )
        _estado.value = validado
        return listOf(
            validado.fechaError, validado.estadoFinalError, validado.asistentesError, validado.contactosError,
            validado.interesadosError, validado.inscripcionesError, validado.evaluacionError
        ).all { it == null }
    }

    fun guardar(usuario: Usuario?) {
        if (!validar() || _estado.value.guardando) return
        val e = _estado.value
        val resultado = ResultadoEntity(
            oportunidadId = e.oportunidadId,
            fechaRealizacion = e.fechaRealizacion.trim(),
            estadoFinal = e.estadoFinal,
            asistentes = e.asistentes.toInt(),
            contactosGenerados = e.contactosGenerados.toInt(),
            interesados = e.interesados.toInt(),
            inscripciones = e.inscripciones.toInt(),
            evaluacion = e.evaluacion,
            aprendizajes = e.aprendizajes.trim(),
            observaciones = e.observaciones.trim()
        )
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            repository.guardarResultado(resultado)

            // La oportunidad queda con el estado final y el cambio se registra en el historial
            val oportunidad = oportunidadRepository.obtenerPorId(e.oportunidadId)
            if (oportunidad != null && oportunidad.estado != e.estadoFinal) {
                val hoy = Fechas.hoy()
                oportunidadRepository.actualizar(oportunidad.copy(estado = e.estadoFinal, fechaActualizacion = hoy))
                repository.registrarCambioEstado(
                    oportunidad.id, usuario?.nombre ?: "Sistema", oportunidad.estado, e.estadoFinal, hoy
                )
            }
            _estado.update { it.copy(guardando = false, guardado = true) }
        }
    }

    fun onGuardadoConsumido() = _estado.update { it.copy(guardado = false) }
}
