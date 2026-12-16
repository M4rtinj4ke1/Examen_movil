package com.example.evaluacion2.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.SinConexionException
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.util.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    )
) : AndroidViewModel(application) {

    // Estado de la pantalla: la pantalla lo observa
    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    // Al escribir se actualiza el campo y se borran los errores
    fun onCorreoChange(valor: String) =
        _estado.update { it.copy(correo = valor, correoError = null, loginError = null) }

    fun onClaveChange(valor: String) =
        _estado.update { it.copy(clave = valor, claveError = null, loginError = null) }

    // Valida los campos (Validador) antes de llamar al microservicio
    fun validar(): Boolean {
        val e = _estado.value
        val correoError = Validador.correo(e.correo)
        val claveError = Validador.claveIngresada(e.clave)
        _estado.update { it.copy(correoError = correoError, claveError = claveError) }
        return correoError == null && claveError == null
    }

    /**
     * Inicia sesión contra api-usuarios. Si es correcto, el repositorio guarda la sesión en Room
     * y la navegación cambia sola al menú (la observa SesionViewModel).
     */
    fun iniciarSesion() {
        if (!validar() || _estado.value.cargando) return
        val e = _estado.value
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, loginError = null) }
            val resultado = repository.login(e.correo, e.clave)
            _estado.update { actual ->
                resultado.fold(
                    onSuccess = { actual.copy(cargando = false, clave = "") },
                    onFailure = { error -> actual.copy(cargando = false, loginError = mensajeDeError(error)) }
                )
            }
        }
    }

    // Traduce cada excepción a un mensaje claro para el usuario
    private fun mensajeDeError(error: Throwable): String = when (error) {
        is ApiException -> error.message ?: "No se pudo iniciar sesión"
        is SinConexionException -> error.message!!
        else -> "Ocurrió un error inesperado"
    }
}
