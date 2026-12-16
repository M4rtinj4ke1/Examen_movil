package com.example.evaluacion2.ui.perfil

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.util.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PerfilViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    // Carga los datos actuales del usuario en el formulario
    fun cargar(usuario: Usuario) =
        _estado.update { it.copy(nombre = usuario.nombre, area = usuario.area, zona = usuario.zona) }

    fun onNombreChange(v: String) = _estado.update { it.copy(nombre = v, nombreError = null, mensaje = null) }
    fun onAreaChange(v: String) = _estado.update { it.copy(area = v, areaError = null, mensaje = null) }
    fun onZonaChange(v: String) = _estado.update { it.copy(zona = v, zonaError = null, mensaje = null) }
    fun onClaveActualChange(v: String) = _estado.update { it.copy(claveActual = v, claveActualError = null) }
    fun onClaveNuevaChange(v: String) = _estado.update { it.copy(claveNueva = v, claveNuevaError = null) }
    fun onConfirmacionChange(v: String) = _estado.update { it.copy(confirmacion = v, confirmacionError = null) }
    fun alternarCambioClave() = _estado.update { it.copy(mostrarCambioClave = !it.mostrarCambioClave) }
    fun onMensajeMostrado() = _estado.update { it.copy(mensaje = null, error = null) }

    fun guardarPerfil(usuario: Usuario) {
        val e = _estado.value
        val validado = e.copy(
            nombreError = Validador.nombre(e.nombre),
            areaError = Validador.obligatorio(e.area, "Selecciona un área"),
            zonaError = Validador.obligatorio(e.zona, "Selecciona una zona")
        )
        _estado.value = validado
        if (listOf(validado.nombreError, validado.areaError, validado.zonaError).any { it != null }) return

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null) }
            // El repositorio actualiza el servidor y la sesión en Room: el menú muestra el nombre nuevo
            repository.actualizarPerfil(usuario, e.nombre, e.area, e.zona)
                .onSuccess { _estado.update { it.copy(guardando = false, mensaje = "Perfil actualizado") } }
                .onFailure { error ->
                    _estado.update {
                        val campos = (error as? ApiException)?.errores.orEmpty()
                        it.copy(guardando = false, error = error.message, nombreError = campos["nombre"])
                    }
                }
        }
    }

    fun cambiarClave(usuario: Usuario) {
        val e = _estado.value
        val validado = e.copy(
            claveActualError = Validador.claveIngresada(e.claveActual),
            claveNuevaError = Validador.claveNueva(e.claveNueva),
            confirmacionError = Validador.confirmacion(e.claveNueva, e.confirmacion)
        )
        _estado.value = validado
        if (listOf(validado.claveActualError, validado.claveNuevaError, validado.confirmacionError).any { it != null }) return

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null) }
            repository.cambiarClave(usuario, e.claveActual, e.claveNueva)
                .onSuccess { msg ->
                    _estado.update {
                        it.copy(guardando = false, mensaje = msg, mostrarCambioClave = false,
                            claveActual = "", claveNueva = "", confirmacion = "")
                    }
                }
                .onFailure { error ->
                    _estado.update {
                        // 401: la contraseña actual no coincide -> error en ese campo
                        if (error is ApiException && error.codigo == 401) it.copy(guardando = false, claveActualError = error.message)
                        else it.copy(guardando = false, error = error.message)
                    }
                }
        }
    }
}
