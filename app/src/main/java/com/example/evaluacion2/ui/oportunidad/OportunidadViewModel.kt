package com.example.evaluacion2.ui.oportunidad

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.evaluacion2.data.local.AppDatabase
import com.example.evaluacion2.data.local.LocalidadDao
import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.local.OrganizacionEntity
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.UsuarioDto
import com.example.evaluacion2.data.repository.OportunidadRepository
import com.example.evaluacion2.data.repository.SeguimientoRepository
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.util.Fechas
import com.example.evaluacion2.util.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// @JvmOverloads: Android crea el ViewModel solo con Application (usa los repositorios reales);
// en las pruebas unitarias se le pasan repositorios simulados con MockK.
class OportunidadViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: OportunidadRepository = OportunidadRepository(
        AppDatabase.getDatabase(application).oportunidadDao()
    ),
    private val usuarioRepository: UsuarioRepository = UsuarioRepository(
        AppDatabase.getDatabase(application).sesionDao()
    ),
    private val seguimientoRepository: SeguimientoRepository = AppDatabase.getDatabase(application).let {
        SeguimientoRepository(it.seguimientoDao(), it.resultadoDao())
    },
    private val localidadDao: LocalidadDao = AppDatabase.getDatabase(application).localidadDao()
) : AndroidViewModel(application) {

    // Lista de oportunidades para la pantalla de la lista (se actualiza sola)
    val oportunidades: StateFlow<List<OportunidadEntity>> = repository.oportunidades
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Usuario con sesión iniciada: decide qué puede ver y hacer
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    // Solo las oportunidades que el rol puede ver (Marketing ve solo las confirmadas).
    // combine: se recalcula cuando cambia la lista o el usuario
    val visibles: StateFlow<List<OportunidadEntity>> =
        combine(repository.oportunidades, _usuario) { lista, usuario ->
            usuario?.filtrarVisibles(lista) ?: emptyList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Búsqueda y filtros de la lista
    private val _filtro = MutableStateFlow(FiltroOportunidades())
    val filtro: StateFlow<FiltroOportunidades> = _filtro.asStateFlow()

    // Resultado de aplicar el filtro a las oportunidades visibles
    val filtradas: StateFlow<List<OportunidadEntity>> =
        combine(visibles, _filtro, _usuario) { lista, filtro, usuario ->
            filtro.aplicar(lista, usuario?.id, Fechas.hoy())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Usuarios a los que se puede asignar una oportunidad (ejecutivos y supervisores activos)
    private val _responsables = MutableStateFlow<List<UsuarioDto>>(emptyList())
    val responsables: StateFlow<List<UsuarioDto>> = _responsables.asStateFlow()

    // Regiones y comunas (Room, cargadas desde el JSON de assets)
    val regiones: StateFlow<List<String>> = localidadDao.obtenerRegiones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _comunas = MutableStateFlow<List<String>>(emptyList())
    val comunas: StateFlow<List<String>> = _comunas.asStateFlow()

    // Estado del formulario: la pantalla lo observa
    private val _estado = MutableStateFlow(OportunidadUiState())
    val estado: StateFlow<OportunidadUiState> = _estado.asStateFlow()

    init {
        // Al iniciar, sincronizamos las oportunidades desde la API en MySQL
        refrescar()
    }

    // Lo llama la navegación cada vez que cambia la sesión
    fun establecerUsuario(usuario: Usuario?) {
        _usuario.value = usuario
        if (usuario?.puedeAsignarResponsable() == true) cargarResponsables()
    }

    fun cargarResponsables() {
        viewModelScope.launch {
            usuarioRepository.listarUsuarios().onSuccess { lista ->
                _responsables.value = lista.filter {
                    it.activo && (it.rol == Rol.EJECUTIVO.name || it.rol == Rol.SUPERVISOR.name)
                }
            }
        }
    }

    // Sincroniza manualmente la lista con la API REST
    fun refrescar() {
        viewModelScope.launch {
            repository.refrescarDesdeApi()
        }
    }

    // ---------- Filtros ----------

    fun onFiltroChange(nuevo: FiltroOportunidades) {
        _filtro.value = nuevo
    }

    fun limpiarFiltros() {
        _filtro.update { FiltroOportunidades(texto = it.texto, orden = it.orden) }
    }

    // ---------- Formulario ----------

    // Deja el formulario vacío (para crear una oportunidad nueva). La fecha de detección es hoy
    fun nuevaOportunidad() {
        _estado.value = OportunidadUiState(fechaDeteccion = Fechas.hoy())
        _comunas.value = emptyList()
    }

    // Carga una oportunidad existente en el formulario (para editarla)
    fun cargarOportunidad(id: Int) {
        viewModelScope.launch {
            val o = repository.obtenerPorId(id) ?: return@launch
            _estado.value = OportunidadUiState(
                id = o.id,
                nombre = o.nombre,
                tipo = o.tipo,
                descripcion = o.descripcion,
                fuente = o.fuente,
                prioridad = o.prioridad,
                potencial = o.potencial,
                estado = o.estado,
                estadoOriginal = o.estado,
                observaciones = o.observaciones,
                fotoUri = o.fotoUri?.let { Uri.parse(it) },
                latitud = o.latitud,
                longitud = o.longitud,
                responsableId = o.responsableId,
                responsableNombre = o.responsableNombre,
                responsableIdOriginal = o.responsableId,
                fechaDeteccion = o.fechaDeteccion.orEmpty(),
                fechaEvento = o.fechaEvento.orEmpty(),
                fechaTermino = o.fechaTermino.orEmpty(),
                horario = o.horario.orEmpty(),
                region = o.region.orEmpty(),
                comuna = o.comuna.orEmpty(),
                organizacionId = o.organizacionId,
                organizacionNombre = o.organizacionNombre.orEmpty(),
                publicoObjetivo = o.publicoObjetivo.orEmpty(),
                publicoEsperado = o.publicoEsperado?.toString().orEmpty(),
                condiciones = o.condiciones.orEmpty(),
                costoReferencial = o.costoReferencial?.toString().orEmpty()
            )
            cargarComunas(o.region.orEmpty())
        }
    }

    // Cada vez que el usuario escribe, se actualiza el campo y se borra su error
    fun onNombreChange(valor: String) = _estado.update { it.copy(nombre = valor, nombreError = null) }
    fun onTipoChange(valor: String) = _estado.update { it.copy(tipo = valor, tipoError = null) }
    fun onDescripcionChange(valor: String) = _estado.update { it.copy(descripcion = valor, descripcionError = null) }
    fun onFuenteChange(valor: String) = _estado.update { it.copy(fuente = valor, fuenteError = null) }
    fun onPrioridadChange(valor: String) = _estado.update { it.copy(prioridad = valor, prioridadError = null) }
    fun onPotencialChange(valor: String) = _estado.update { it.copy(potencial = valor, potencialError = null) }
    fun onEstadoChange(valor: String) = _estado.update { it.copy(estado = valor) }
    fun onObservacionesChange(valor: String) = _estado.update { it.copy(observaciones = valor) }

    fun onFotoChange(uri: Uri?) = _estado.update { it.copy(fotoUri = uri) }

    fun onUbicacionChange(latitud: Double, longitud: Double) =
        _estado.update { it.copy(latitud = latitud, longitud = longitud) }

    // null = dejar la oportunidad sin responsable
    fun onResponsableChange(responsable: UsuarioDto?) =
        _estado.update { it.copy(responsableId = responsable?.id, responsableNombre = responsable?.nombre) }

    fun onErrorPermisoMostrado() = _estado.update { it.copy(errorPermiso = null) }

    // Datos del evento
    fun onFechaEventoChange(valor: String) = _estado.update { it.copy(fechaEvento = valor, fechaEventoError = null, fechaTerminoError = null) }
    fun onFechaTerminoChange(valor: String) = _estado.update { it.copy(fechaTermino = valor, fechaTerminoError = null) }
    fun onHorarioChange(valor: String) = _estado.update { it.copy(horario = valor, horarioError = null) }
    fun onComunaChange(valor: String) = _estado.update { it.copy(comuna = valor) }
    fun onPublicoObjetivoChange(valor: String) = _estado.update { it.copy(publicoObjetivo = valor) }
    fun onCondicionesChange(valor: String) = _estado.update { it.copy(condiciones = valor) }

    // Solo se aceptan dígitos en los campos numéricos
    fun onPublicoEsperadoChange(valor: String) =
        _estado.update { it.copy(publicoEsperado = valor.filter(Char::isDigit), publicoEsperadoError = null) }

    fun onCostoChange(valor: String) =
        _estado.update { it.copy(costoReferencial = valor.filter(Char::isDigit), costoError = null) }

    // Al cambiar la región se limpia la comuna y se cargan las comunas de esa región
    fun onRegionChange(valor: String) {
        _estado.update { it.copy(region = valor, comuna = "") }
        viewModelScope.launch { cargarComunas(valor) }
    }

    // Al elegir una organización, si la oportunidad aún no tiene ubicación se copia la de la organización
    fun onOrganizacionChange(organizacion: OrganizacionEntity?) {
        val actual = _estado.value
        _estado.update {
            it.copy(organizacionId = organizacion?.id, organizacionNombre = organizacion?.nombre.orEmpty())
        }
        if (organizacion != null && actual.region.isBlank() && organizacion.region.isNotBlank()) {
            _estado.update { it.copy(region = organizacion.region, comuna = organizacion.comuna) }
            viewModelScope.launch { cargarComunas(organizacion.region) }
        }
    }

    private suspend fun cargarComunas(region: String) {
        _comunas.value = if (region.isBlank()) emptyList() else localidadDao.obtenerComunasPorRegion(region).first()
    }

    // Revisa los campos obligatorios y el formato de los opcionales. Devuelve true si todo está bien
    fun validarFormulario(): Boolean {
        val e = _estado.value
        val validado = e.copy(
            nombreError = if (e.nombre.isBlank()) "El nombre es obligatorio" else null,
            tipoError = if (e.tipo.isBlank()) "Selecciona un tipo de oportunidad" else null,
            descripcionError = if (e.descripcion.isBlank()) "La descripción es obligatoria" else null,
            fuenteError = if (e.fuente.isBlank()) "La fuente de información es obligatoria" else null,
            prioridadError = if (e.prioridad.isBlank()) "Selecciona una prioridad" else null,
            potencialError = when {
                e.potencial.isBlank() -> "Selecciona el potencial comercial"
                e.potencial !in OportunidadOpciones.potenciales -> "Potencial no válido"
                else -> null
            },
            fechaEventoError = Validador.fechaOpcional(e.fechaEvento),
            fechaTerminoError = Validador.rangoFechas(
                e.fechaEvento, e.fechaTermino, "La fecha de término no puede ser anterior al inicio"
            ),
            horarioError = Validador.horario(e.horario),
            publicoEsperadoError = Validador.enteroOpcional(e.publicoEsperado, "El público esperado", 500_000),
            costoError = Validador.enteroOpcional(e.costoReferencial, "El costo", 100_000_000)
        )
        _estado.value = validado
        return listOf(
            validado.nombreError, validado.tipoError, validado.descripcionError,
            validado.fuenteError, validado.prioridadError, validado.potencialError,
            validado.fechaEventoError, validado.fechaTerminoError, validado.horarioError,
            validado.publicoEsperadoError, validado.costoError
        ).all { it == null }
    }

    // Valida y guarda: si el id es 0 crea una nueva, y si no, modifica la existente
    fun guardar() {
        if (!validarFormulario()) return
        val usuarioActual = _usuario.value
        val e = _estado.value
        val hoy = Fechas.hoy()

        // Un ejecutivo que crea una oportunidad sin responsable queda como responsable
        val (respId, respNombre) =
            if (e.responsableId == null && e.id == 0 && usuarioActual is Ejecutivo)
                usuarioActual.id to usuarioActual.nombre
            else e.responsableId to e.responsableNombre

        val oportunidad = OportunidadEntity(
            id = e.id,
            nombre = e.nombre.trim(),
            tipo = e.tipo,
            descripcion = e.descripcion.trim(),
            fuente = e.fuente.trim(),
            prioridad = e.prioridad,
            potencial = e.potencial,
            estado = e.estado,
            observaciones = e.observaciones.trim(),
            fotoUri = e.fotoUri?.toString(),
            latitud = e.latitud,
            longitud = e.longitud,
            responsableId = respId,
            responsableNombre = respNombre,
            fechaDeteccion = e.fechaDeteccion.ifBlank { hoy },
            fechaEvento = e.fechaEvento.trim().ifBlank { null },
            fechaTermino = e.fechaTermino.trim().ifBlank { null },
            horario = e.horario.trim().ifBlank { null },
            region = e.region.ifBlank { null },
            comuna = e.comuna.ifBlank { null },
            organizacionId = e.organizacionId,
            organizacionNombre = e.organizacionNombre.ifBlank { null },
            publicoObjetivo = e.publicoObjetivo.ifBlank { null },
            publicoEsperado = e.publicoEsperado.toIntOrNull(),
            condiciones = e.condiciones.trim().ifBlank { null },
            costoReferencial = e.costoReferencial.toIntOrNull(),
            fechaActualizacion = hoy
        )

        // Se revisa el permiso también en la lógica (no solo ocultando botones en la UI)
        val permitido = when {
            usuarioActual == null -> true // sin sesión cargada (pruebas)
            e.id == 0 -> usuarioActual.puedeCrearOportunidad()
            else -> usuarioActual.puedeEditar(oportunidad.copy(responsableId = e.responsableIdOriginal))
        }
        if (!permitido) {
            _estado.update { it.copy(errorPermiso = "Tu rol no permite guardar esta oportunidad") }
            return
        }

        val nombreUsuario = usuarioActual?.nombre ?: "Sistema"
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            if (e.id == 0) {
                // Al crearla queda registrado en el historial su estado inicial
                val guardada = repository.insertar(oportunidad).getOrNull()
                if (guardada != null && guardada.id != 0) {
                    seguimientoRepository.registrarCambioEstado(guardada.id, nombreUsuario, null, e.estado, hoy)
                }
            } else {
                repository.actualizar(oportunidad)
                // Si el estado cambió, se registra en el historial
                if (e.estadoOriginal != null && e.estadoOriginal != e.estado) {
                    seguimientoRepository.registrarCambioEstado(e.id, nombreUsuario, e.estadoOriginal, e.estado, hoy)
                }
            }
            _estado.update { it.copy(guardando = false, guardadoExitosamente = true) }
        }
    }

    // Elimina la oportunidad que se está editando y avisa a la pantalla para que vuelva a la lista
    fun eliminar() {
        val id = _estado.value.id
        if (id == 0) return
        viewModelScope.launch {
            val oportunidad = repository.obtenerPorId(id) ?: return@launch
            val usuarioActual = _usuario.value
            if (usuarioActual != null && !usuarioActual.puedeEliminar(oportunidad)) {
                _estado.update { it.copy(errorPermiso = "Tu rol no permite eliminar oportunidades") }
                return@launch
            }
            repository.eliminar(oportunidad)
            seguimientoRepository.eliminarDeOportunidad(id)
            _estado.update { it.copy(guardadoExitosamente = true) }
        }
    }

    // La pantalla llama esto después de volver a la lista
    fun onGuardadoConsumido() {
        _estado.update { it.copy(guardadoExitosamente = false) }
    }

    fun eliminarOportunidad(oportunidad: OportunidadEntity) {
        val usuarioActual = _usuario.value
        if (usuarioActual != null && !usuarioActual.puedeEliminar(oportunidad)) {
            _estado.update { it.copy(errorPermiso = "Tu rol no permite eliminar oportunidades") }
            return
        }
        viewModelScope.launch {
            repository.eliminar(oportunidad)
            seguimientoRepository.eliminarDeOportunidad(oportunidad.id)
        }
    }
}
