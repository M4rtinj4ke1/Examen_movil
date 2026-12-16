package com.example.evaluacion2.ui.recuperar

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

/**
 * Recuperación de contraseña en 2 pasos:
 * 1. SOLICITAR: el usuario ingresa su correo y el microservicio genera un código de 6 dígitos.
 * 2. RESTABLECER: ingresa el código y la nueva contraseña.
 */
class RecuperarViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, correoError = null, errorGeneral = null) }
    fun onCodigoChange(v: String) =
        _estado.update { it.copy(codigo = v.filter(Char::isDigit).take(6), codigoError = null, errorGeneral = null) }
    fun onNuevaClaveChange(v: String) = _estado.update { it.copy(nuevaClave = v, nuevaClaveError = null) }
    fun onConfirmacionChange(v: String) = _estado.update { it.copy(confirmacion = v, confirmacionError = null) }

    fun solicitarCodigo() {
        val e = _estado.value
        val correoError = Validador.correo(e.correo)
        if (correoError != null) {
            _estado.update { it.copy(correoError = correoError) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            repository.solicitarRecuperacion(e.correo)
                .onSuccess { r ->
                    _estado.update {
                        it.copy(cargando = false, paso = PasoRecuperacion.RESTABLECER,
                            codigoRecibido = r.codigoDemo, mensaje = r.mensaje)
                    }
                }
                .onFailure { error ->
                    _estado.update {
                        // 404: el correo no existe -> se muestra en el mismo campo
                        if (error is ApiException && error.codigo == 404) it.copy(cargando = false, correoError = error.message)
                        else it.copy(cargando = false, errorGeneral = error.message)
                    }
                }
        }
    }

    fun restablecer() {
        val e = _estado.value
        val validado = e.copy(
            codigoError = Validador.codigo(e.codigo),
            nuevaClaveError = Validador.claveNueva(e.nuevaClave),
            confirmacionError = Validador.confirmacion(e.nuevaClave, e.confirmacion)
        )
        _estado.value = validado
        if (listOf(validado.codigoError, validado.nuevaClaveError, validado.confirmacionError).any { it != null }) return

        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            repository.restablecerClave(e.correo, e.codigo, e.nuevaClave)
                .onSuccess { msg -> _estado.update { it.copy(cargando = false, paso = PasoRecuperacion.LISTO, mensaje = msg) } }
                .onFailure { error ->
                    _estado.update {
                        // 401: código incorrecto o vencido -> se muestra en el campo del código
                        if (error is ApiException && error.codigo == 401) it.copy(cargando = false, codigoError = error.message)
                        else it.copy(cargando = false, errorGeneral = error.message)
                    }
                }
        }
    }

    // Volver al paso 1 (por ejemplo, para pedir un código nuevo)
    fun volverAPedirCodigo() =
        _estado.update { RecuperarUiState(correo = it.correo) }
}
