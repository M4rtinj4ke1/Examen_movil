package com.example.evaluacion2.ui.alertas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.model.Alerta
import com.example.evaluacion2.data.model.CategoriaAlerta
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.repository.OportunidadRepository
import com.example.evaluacion2.data.repository.SeguimientoRepository
import com.example.evaluacion2.util.Fechas
import com.example.evaluacion2.util.GeneradorAlertas
import com.example.evaluacion2.util.Indicadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Alertas y recordatorios internos (Caso 007D): eventos próximos, seguimientos atrasados,
 * propuestas sin respuesta, oportunidades sin contacto e información incompleta.
 * Se recalculan solas cada vez que cambian las oportunidades o los seguimientos en Room.
 */
class AlertasViewModel @JvmOverloads constructor(
    application: Application,
    oportunidadRepository: OportunidadRepository = OportunidadRepository(
        AppDatabase.getDatabase(application).oportunidadDao()
    ),
    seguimientoRepository: SeguimientoRepository = AppDatabase.getDatabase(application).let {
        SeguimientoRepository(it.seguimientoDao(), it.resultadoDao())
    }
) : AndroidViewModel(application) {

    private val _usuario = MutableStateFlow<Usuario?>(null)

    // Oportunidades de interés para el usuario (polimorfismo: cada rol decide cuáles)
    private val deInteres = combine(oportunidadRepository.oportunidades, _usuario) { lista, usuario ->
        if (usuario == null) emptyList() else lista.filter { usuario.recibeAlertasDe(it) }
    }

    // Todas las alertas del usuario, ordenadas por urgencia
    val alertas: StateFlow<List<Alerta>> =
        combine(deInteres, seguimientoRepository.todos) { oportunidades, seguimientos ->
            GeneradorAlertas.generar(oportunidades, seguimientos, Fechas.hoy())
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Categoría elegida en los filtros (null = todas)
    private val _categoria = MutableStateFlow<CategoriaAlerta?>(null)
    val categoria: StateFlow<CategoriaAlerta?> = _categoria.asStateFlow()

    val alertasFiltradas: StateFlow<List<Alerta>> =
        combine(alertas, _categoria) { lista, cat -> if (cat == null) lista else lista.filter { it.categoria == cat } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cantidad de alertas urgentes (para el contador del menú)
    val urgentes: StateFlow<Int> = alertas.map { lista -> lista.count { it.urgencia >= 2 } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Indicadores generales de las oportunidades del usuario
    val indicadores: StateFlow<Indicadores> = deInteres.map { GeneradorAlertas.indicadores(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GeneradorAlertas.indicadores(emptyList()))

    fun establecerUsuario(usuario: Usuario?) {
        _usuario.value = usuario
    }

    fun onCategoriaChange(categoria: CategoriaAlerta?) {
        _categoria.value = categoria
    }
}
