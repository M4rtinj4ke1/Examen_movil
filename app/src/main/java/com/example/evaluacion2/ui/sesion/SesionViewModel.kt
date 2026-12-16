package com.example.evaluacion2.ui.sesion

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Estados posibles de la sesión. sealed: el "when" obliga a manejar los 3 casos
sealed class EstadoSesion {
    data object Cargando : EstadoSesion()                   // todavía se está leyendo Room
    data object SinSesion : EstadoSesion()                  // hay que mostrar el login
    data class Activa(val usuario: Usuario) : EstadoSesion()
}

/**
 * ViewModel compartido por toda la app: sabe quién inició sesión.
 * Observa la tabla "sesion" de Room, así al iniciar o cerrar sesión
 * todas las pantallas se actualizan solas.
 */
class SesionViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    )
) : AndroidViewModel(application) {

    val estado: StateFlow<EstadoSesion> = repository.sesion
        .map { usuario -> if (usuario == null) EstadoSesion.SinSesion else EstadoSesion.Activa(usuario) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoSesion.Cargando)

    fun cerrarSesion() {
        viewModelScope.launch { repository.cerrarSesion() }
    }
}
