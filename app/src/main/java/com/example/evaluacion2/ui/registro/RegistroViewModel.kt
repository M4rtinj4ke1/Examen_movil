package com.example.evaluacion2.ui.registro

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.util.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegistroViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    // Al escribir se actualiza el campo y se limpia solo SU error
    fun onNombreChange(v: String) = _estado.update { it.copy(nombre = v, nombreError = null, errorGeneral = null) }
    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, correoError = null, errorGeneral = null) }
    fun onClaveChange(v: String) = _estado.update { it.copy(clave = v, claveError = null, errorGeneral = null) }
    fun onConfirmacionChange(v: String) = _estado.update { it.copy(confirmacion = v, confirmacionError = null) }
    fun onAreaChange(v: String) = _estado.update { it.copy(area = v, areaError = null) }
    fun onZonaChange(v: String) = _estado.update { it.copy(zona = v, zonaError = null) }

    // Valida todos los campos y marca el error de cada uno
    fun validar(): Boolean {
        val e = _estado.value
        val validado = e.copy(
            nombreError = Validador.nombre(e.nombre),
            correoError = Validador.correo(e.correo),
            claveError = Validador.claveNueva(e.clave),
            confirmacionError = Validador.confirmacion(e.clave, e.confirmacion),
            areaError = Validador.obligatorio(e.area, "Selecciona un área"),
            zonaError = Validador.obligatorio(e.zona, "Selecciona una zona")
        )
        _estado.value = validado
        return listOf(
            validado.nombreError, validado.correoError, validado.claveError,
            validado.confirmacionError, validado.areaError, validado.zonaError
        ).all { it == null }
    }

    fun registrar() {
        if (!validar() || _estado.value.cargando) return
        val e = _estado.value
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            repository.registrar(e.nombre, e.correo, e.clave, e.area, e.zona)
                .onSuccess { _estado.update { it.copy(cargando = false, registroExitoso = true) } }
                .onFailure { error -> _estado.update { aplicarError(it.copy(cargando = false), error) } }
        }
    }

    // Lleva los errores del servidor a cada campo (ej. correo duplicado -> campo correo)
    private fun aplicarError(estado: RegistroUiState, error: Throwable): RegistroUiState {
        if (error !is ApiException) return estado.copy(errorGeneral = error.message)
        if (error.codigo == 409) return estado.copy(correoError = error.message)
        val campos = error.errores
        return estado.copy(
            nombreError = campos["nombre"] ?: estado.nombreError,
            correoError = campos["correo"] ?: estado.correoError,
            claveError = campos["clave"] ?: estado.claveError,
            areaError = campos["area"] ?: estado.areaError,
            zonaError = campos["zona"] ?: estado.zonaError,
            errorGeneral = if (campos.isEmpty()) error.message else null
        )
    }
}
