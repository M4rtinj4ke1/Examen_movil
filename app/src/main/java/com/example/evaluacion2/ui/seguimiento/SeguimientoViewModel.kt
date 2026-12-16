package com.example.evaluacion2.ui.seguimiento

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.local.SeguimientoEntity
import com.example.evaluacion2.data.model.Usuario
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
 * Seguimiento e historial de una oportunidad (Caso 007D, módulos de seguimiento e historial).
 * - historial: acciones registradas y cambios de estado, lo más reciente primero.
 * - formulario: registrar o editar una acción, con su próxima acción programada (genera alertas).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SeguimientoViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: SeguimientoRepository = AppDatabase.getDatabase(application).let {
        SeguimientoRepository(it.seguimientoDao(), it.resultadoDao())
    }
) : AndroidViewModel(application) {

    // Oportunidad cuyo historial se está mirando
    private val _oportunidadId = MutableStateFlow(0)

    // flatMapLatest: cuando cambia la oportunidad, deja de observar la anterior y observa la nueva
    val historial: StateFlow<List<SeguimientoEntity>> = _oportunidadId
        .flatMapLatest { id -> repository.historial(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _estado = MutableStateFlow(SeguimientoUiState())
    val estado: StateFlow<SeguimientoUiState> = _estado.asStateFlow()

    fun observarOportunidad(oportunidadId: Int) {
        _oportunidadId.value = oportunidadId
    }

    // Formulario nuevo: la fecha de la acción parte en hoy
    fun nuevo(oportunidadId: Int) {
        _estado.value = SeguimientoUiState(oportunidadId = oportunidadId, fecha = Fechas.hoy())
    }

    fun cargar(id: Int) {
        viewModelScope.launch {
            val s = repository.obtener(id) ?: return@launch
            _estado.value = SeguimientoUiState(
                id = s.id, oportunidadId = s.oportunidadId, tipoAccion = s.tipoAccion, fecha = s.fecha,
                resultado = s.resultado, proximaAccion = s.proximaAccion, fechaProxima = s.fechaProxima.orEmpty(),
                observaciones = s.observaciones
            )
        }
    }

    fun onTipoAccionChange(v: String) = _estado.update { it.copy(tipoAccion = v, tipoAccionError = null) }
    fun onFechaChange(v: String) = _estado.update { it.copy(fecha = v, fechaError = null, fechaProximaError = null) }
    fun onResultadoChange(v: String) = _estado.update { it.copy(resultado = v, resultadoError = null) }
    fun onProximaAccionChange(v: String) = _estado.update { it.copy(proximaAccion = v, proximaAccionError = null, fechaProximaError = null) }
    fun onFechaProximaChange(v: String) = _estado.update { it.copy(fechaProxima = v, fechaProximaError = null, proximaAccionError = null) }
    fun onObservacionesChange(v: String) = _estado.update { it.copy(observaciones = v) }

    fun validar(hoy: String = Fechas.hoy()): Boolean {
        val e = _estado.value
        val validado = e.copy(
            tipoAccionError = when {
                e.tipoAccion.isBlank() -> "Selecciona el tipo de acción"
                e.tipoAccion !in OportunidadOpciones.tiposAccion -> "Tipo de acción no válido"
                else -> null
            },
            // La acción ya se realizó, así que no puede tener fecha futura
            fechaError = Validador.fechaNoFutura(e.fecha, hoy),
            resultadoError = Validador.textoMinimo(e.resultado, 5, "El resultado"),
            // Si se programa una próxima acción, debe tener descripción y fecha (y viceversa)
            proximaAccionError = if (e.proximaAccion.isBlank() && e.fechaProxima.isNotBlank())
                "Describe la próxima acción" else null,
            fechaProximaError = when {
                e.proximaAccion.isNotBlank() && e.fechaProxima.isBlank() -> "Indica la fecha de la próxima acción"
                else -> Validador.rangoFechas(e.fecha, e.fechaProxima, "Debe ser igual o posterior a la fecha de la acción")
            }
        )
        _estado.value = validado
        return listOf(
            validado.tipoAccionError, validado.fechaError, validado.resultadoError,
            validado.proximaAccionError, validado.fechaProximaError
        ).all { it == null }
    }

    fun guardar(usuario: Usuario?) {
        if (!validar() || _estado.value.guardando) return
        val e = _estado.value
        val seguimiento = SeguimientoEntity(
            id = e.id,
            oportunidadId = e.oportunidadId,
            usuarioNombre = usuario?.nombre ?: "Sin usuario",
            tipoAccion = e.tipoAccion,
            fecha = e.fecha.trim(),
            resultado = e.resultado.trim(),
            proximaAccion = e.proximaAccion.trim(),
            fechaProxima = e.fechaProxima.trim().ifBlank { null },
            observaciones = e.observaciones.trim()
        )
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            repository.guardar(seguimiento)
            _estado.update { it.copy(guardando = false, guardado = true) }
        }
    }

    // Los cambios de estado automáticos no se pueden borrar (son la trazabilidad de la gestión)
    fun eliminar(seguimiento: SeguimientoEntity): Boolean {
        if (seguimiento.esCambioEstado) return false
        viewModelScope.launch { repository.eliminar(seguimiento) }
        return true
    }

    fun onGuardadoConsumido() = _estado.update { it.copy(guardado = false) }
}
