package com.example.evaluacion2.ui.usuarios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.UsuarioDto
import com.example.evaluacion2.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsuariosUiState(
    val usuarios: List<UsuarioDto> = emptyList(),
    val cargando: Boolean = false,
    val mensaje: String? = null
)

/** Gestión de usuarios (solo ADMINISTRADOR): cambiar rol y activar o desactivar cuentas. */
class UsuariosViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(UsuariosUiState())
    val estado: StateFlow<UsuariosUiState> = _estado.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            repository.listarUsuarios()
                .onSuccess { lista -> _estado.update { it.copy(cargando = false, usuarios = lista) } }
                .onFailure { e -> _estado.update { it.copy(cargando = false, mensaje = e.message) } }
        }
    }

    fun cambiarRol(admin: Usuario, usuarioId: Int, rol: Rol) {
        // Validación local antes de llamar al servidor (el servidor también lo valida)
        if (!admin.puedeGestionarUsuarios()) {
            _estado.update { it.copy(mensaje = "No tienes permiso para cambiar roles") }
            return
        }
        viewModelScope.launch {
            repository.cambiarRol(admin, usuarioId, rol)
                .onSuccess { actualizado -> reemplazar(actualizado, "Rol actualizado a ${rol.etiqueta}") }
                .onFailure { e -> _estado.update { it.copy(mensaje = e.message) } }
        }
    }

    fun cambiarEstado(admin: Usuario, usuarioId: Int, activo: Boolean) {
        if (!admin.puedeGestionarUsuarios()) {
            _estado.update { it.copy(mensaje = "No tienes permiso para cambiar cuentas") }
            return
        }
        viewModelScope.launch {
            repository.cambiarEstado(admin, usuarioId, activo)
                .onSuccess { actualizado ->
                    reemplazar(actualizado, if (activo) "Cuenta activada" else "Cuenta desactivada")
                }
                .onFailure { e -> _estado.update { it.copy(mensaje = e.message) } }
        }
    }

    fun onMensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    // Reemplaza el usuario modificado en la lista para que la tarjeta se actualice
    private fun reemplazar(actualizado: UsuarioDto, mensaje: String) =
        _estado.update { e ->
            e.copy(
                usuarios = e.usuarios.map { if (it.id == actualizado.id) actualizado else it },
                mensaje = mensaje
            )
        }
}
