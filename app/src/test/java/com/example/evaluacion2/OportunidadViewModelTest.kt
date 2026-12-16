package com.example.evaluacion2

import android.app.Application
import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.model.Marketing
import com.example.evaluacion2.data.model.Supervisor
import com.example.evaluacion2.data.remote.UsuarioDto
import com.example.evaluacion2.data.repository.OportunidadRepository
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.data.repository.SeguimientoRepository
import com.example.evaluacion2.data.local.LocalidadDao
import com.example.evaluacion2.data.local.OrganizacionEntity
import com.example.evaluacion2.util.Fechas
import com.example.evaluacion2.ui.oportunidad.OportunidadViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Pruebas del ViewModel de oportunidades: validaciones del formulario y llamadas al repositorio
@OptIn(ExperimentalCoroutinesApi::class)
class OportunidadViewModelTest {

    private val app: Application = mockk(relaxed = true)
    private val repository: OportunidadRepository = mockk(relaxed = true)
    private val usuarioRepository: UsuarioRepository = mockk(relaxed = true)
    private val seguimientoRepository: SeguimientoRepository = mockk(relaxed = true)
    private val localidadDao: LocalidadDao = mockk(relaxed = true)
    private lateinit var vm: OportunidadViewModel

    private val existente = OportunidadEntity(
        id = 4, nombre = "Feria Costanera", tipo = "Feria empresarial", descripcion = "Stand",
        fuente = "Web", prioridad = "Alta", potencial = "Alto",
        estado = "Contacto pendiente", observaciones = "Llamar"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.oportunidades } returns flowOf(emptyList())
        coEvery { repository.refrescarDesdeApi() } returns Result.success(Unit)
        // La API asigna el id 99 a las oportunidades nuevas
        coEvery { repository.insertar(any()) } answers { Result.success(firstArg<OportunidadEntity>().copy(id = 99)) }
        coEvery { repository.actualizar(any()) } returns Result.success(Unit)
        coEvery { usuarioRepository.listarUsuarios(any()) } returns Result.success(emptyList())
        every { localidadDao.obtenerRegiones() } returns flowOf(listOf("Valparaíso", "Región Metropolitana"))
        every { localidadDao.obtenerComunasPorRegion("Valparaíso") } returns flowOf(listOf("Valparaíso", "Viña del Mar"))
        every { localidadDao.obtenerComunasPorRegion("Región Metropolitana") } returns flowOf(listOf("Santiago"))
        vm = OportunidadViewModel(app, repository, usuarioRepository, seguimientoRepository, localidadDao)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun llenarFormularioValido() {
        vm.onNombreChange("  Expo Pyme  ")
        vm.onTipoChange("Feria empresarial")
        vm.onDescripcionChange("Stand de beneficios")
        vm.onFuenteChange("Municipalidad")
        vm.onPrioridadChange("Media")
        vm.onPotencialChange("Medio")
        vm.onEstadoChange("Contacto pendiente")
        vm.onObservacionesChange("Sin obs")
    }

    @Test
    fun `al crearse sincroniza con la API`() {
        coVerify(exactly = 1) { repository.refrescarDesdeApi() }
    }

    @Test
    fun `refrescar vuelve a llamar a la API`() {
        vm.refrescar()
        coVerify(exactly = 2) { repository.refrescarDesdeApi() }
    }

    @Test
    fun `formulario vacio marca todos los campos obligatorios`() {
        assertFalse(vm.validarFormulario())
        val e = vm.estado.value
        assertEquals("El nombre es obligatorio", e.nombreError)
        assertEquals("Selecciona un tipo de oportunidad", e.tipoError)
        assertEquals("La descripción es obligatoria", e.descripcionError)
        assertEquals("La fuente de información es obligatoria", e.fuenteError)
        assertEquals("Selecciona una prioridad", e.prioridadError)
        assertEquals("Selecciona el potencial comercial", e.potencialError)
    }

    @Test
    fun `potencial fuera de las opciones es invalido`() {
        llenarFormularioValido()
        vm.onPotencialChange("Altísimo")

        assertFalse(vm.validarFormulario())
        assertEquals("Potencial no válido", vm.estado.value.potencialError)
    }

    @Test
    fun `escribir en un campo limpia su error`() {
        vm.validarFormulario()
        llenarFormularioValido()
        val e = vm.estado.value
        assertNull(e.nombreError); assertNull(e.tipoError); assertNull(e.descripcionError)
        assertNull(e.fuenteError); assertNull(e.prioridadError); assertNull(e.potencialError)
    }

    @Test
    fun `guardar una nueva llama a insertar con los textos recortados`() {
        llenarFormularioValido()
        vm.onUbicacionChange(-33.41, -70.60)
        vm.onFotoChange(null)

        vm.guardar()

        coVerify {
            repository.insertar(match {
                it.id == 0 && it.nombre == "Expo Pyme" && it.latitud == -33.41 && it.longitud == -70.60
            })
        }
        assertTrue(vm.estado.value.guardadoExitosamente)
        assertFalse(vm.estado.value.guardando)
    }

    @Test
    fun `guardar con formulario invalido no llama al repositorio`() {
        vm.guardar()
        coVerify(exactly = 0) { repository.insertar(any()) }
        coVerify(exactly = 0) { repository.actualizar(any()) }
    }

    @Test
    fun `cargar una existente llena el formulario y guardar la actualiza`() {
        coEvery { repository.obtenerPorId(4) } returns existente

        vm.cargarOportunidad(4)
        assertEquals("Feria Costanera", vm.estado.value.nombre)
        assertEquals(4, vm.estado.value.id)

        vm.onNombreChange("Feria Costanera 2026")
        vm.guardar()

        coVerify { repository.actualizar(match { it.id == 4 && it.nombre == "Feria Costanera 2026" }) }
    }

    @Test
    fun `cargar un id inexistente no cambia el formulario`() {
        coEvery { repository.obtenerPorId(99) } returns null
        vm.cargarOportunidad(99)
        assertEquals(0, vm.estado.value.id)
    }

    @Test
    fun `eliminar la oportunidad cargada`() {
        coEvery { repository.obtenerPorId(4) } returns existente
        vm.cargarOportunidad(4)

        vm.eliminar()

        coVerify { repository.eliminar(existente) }
        assertTrue(vm.estado.value.guardadoExitosamente)
    }

    @Test
    fun `eliminar sin oportunidad cargada no hace nada`() {
        vm.eliminar()
        coVerify(exactly = 0) { repository.eliminar(any()) }
    }

    @Test
    fun `eliminar desde la lista llama al repositorio`() {
        vm.eliminarOportunidad(existente)
        coVerify { repository.eliminar(existente) }
    }

    @Test
    fun `nueva oportunidad y guardado consumido reinician el estado`() {
        llenarFormularioValido()
        vm.guardar()
        vm.onGuardadoConsumido()
        assertFalse(vm.estado.value.guardadoExitosamente)

        vm.nuevaOportunidad()
        assertEquals("", vm.estado.value.nombre)
    }

    // ---------- Permisos por rol ----------

    private val ejecutivo = Ejecutivo(7, "Elena Ejecutiva", "e@agencia.cl", "Comercial", "RM")
    private val supervisor = Supervisor(2, "Sergio Supervisor", "s@agencia.cl", "Comercial", "RM")
    private val marketing = Marketing(9, "Mario Marketing", "m@agencia.cl", "Marketing", "RM")

    @Test
    fun `ejecutivo que crea sin responsable queda asignado`() {
        vm.establecerUsuario(ejecutivo)
        llenarFormularioValido()

        vm.guardar()

        coVerify { repository.insertar(match { it.responsableId == 7 && it.responsableNombre == "Elena Ejecutiva" }) }
    }

    @Test
    fun `marketing no puede crear oportunidades`() {
        vm.establecerUsuario(marketing)
        llenarFormularioValido()

        vm.guardar()

        coVerify(exactly = 0) { repository.insertar(any()) }
        assertEquals("Tu rol no permite guardar esta oportunidad", vm.estado.value.errorPermiso)
        vm.onErrorPermisoMostrado()
        assertNull(vm.estado.value.errorPermiso)
    }

    @Test
    fun `ejecutivo no puede editar una oportunidad asignada a otro`() {
        coEvery { repository.obtenerPorId(4) } returns existente.copy(responsableId = 99, responsableNombre = "Otro")
        vm.establecerUsuario(ejecutivo)
        vm.cargarOportunidad(4)

        vm.guardar()

        coVerify(exactly = 0) { repository.actualizar(any()) }
        assertEquals("Tu rol no permite guardar esta oportunidad", vm.estado.value.errorPermiso)
    }

    @Test
    fun `supervisor asigna responsable y carga la lista de responsables`() {
        coEvery { usuarioRepository.listarUsuarios(any()) } returns Result.success(
            listOf(
                UsuarioDto(7, "Elena Ejecutiva", "e@agencia.cl", "EJECUTIVO", "Comercial", "RM", true),
                UsuarioDto(9, "Mario Marketing", "m@agencia.cl", "MARKETING", "Marketing", "RM", true),
                UsuarioDto(8, "Inactivo", "i@agencia.cl", "EJECUTIVO", "Comercial", "RM", false)
            )
        )
        coEvery { repository.obtenerPorId(4) } returns existente
        vm.establecerUsuario(supervisor)

        // Solo ejecutivos o supervisores activos pueden ser responsables
        assertEquals(listOf(7), vm.responsables.value.map { it.id })

        vm.cargarOportunidad(4)
        vm.onResponsableChange(vm.responsables.value.first())
        vm.guardar()

        coVerify { repository.actualizar(match { it.id == 4 && it.responsableId == 7 }) }
    }

    @Test
    fun `ejecutivo no puede eliminar oportunidades`() {
        coEvery { repository.obtenerPorId(4) } returns existente
        vm.establecerUsuario(ejecutivo)
        vm.cargarOportunidad(4)

        vm.eliminar()
        vm.eliminarOportunidad(existente)

        coVerify(exactly = 0) { repository.eliminar(any()) }
        assertEquals("Tu rol no permite eliminar oportunidades", vm.estado.value.errorPermiso)
    }

    // ---------- Datos del evento, historial y filtros ----------

    @Test
    fun `nueva oportunidad parte con la fecha de deteccion de hoy`() {
        vm.nuevaOportunidad()
        assertEquals(Fechas.hoy(), vm.estado.value.fechaDeteccion)
    }

    @Test
    fun `fechas y numeros invalidos del evento marcan error`() {
        llenarFormularioValido()
        vm.onFechaEventoChange("2026-12-20")
        vm.onFechaTerminoChange("2026-12-10")
        vm.onHorarioChange("25:99")
        vm.onPublicoEsperadoChange("999999")

        assertFalse(vm.validarFormulario())
        val e = vm.estado.value
        assertEquals("La fecha de término no puede ser anterior al inicio", e.fechaTerminoError)
        assertEquals("Usa el formato HH:mm (ej. 09:30)", e.horarioError)
        assertEquals("El público esperado no puede superar 500000", e.publicoEsperadoError)
    }

    @Test
    fun `los campos numericos solo aceptan digitos`() {
        vm.onPublicoEsperadoChange("1.2a00")
        vm.onCostoChange("$ 150.000")
        assertEquals("1200", vm.estado.value.publicoEsperado)
        assertEquals("150000", vm.estado.value.costoReferencial)
    }

    @Test
    fun `guardar envia los datos del evento y registra el estado inicial en el historial`() {
        llenarFormularioValido()
        vm.onFechaEventoChange("2026-12-20")
        vm.onHorarioChange("10:30")
        vm.onRegionChange("Valparaíso")
        vm.onComunaChange("Viña del Mar")
        vm.onPublicoEsperadoChange("800")
        vm.onCostoChange("150000")

        vm.guardar()

        coVerify {
            repository.insertar(match {
                it.fechaEvento == "2026-12-20" && it.horario == "10:30" && it.region == "Valparaíso" &&
                        it.comuna == "Viña del Mar" && it.publicoEsperado == 800 && it.costoReferencial == 150000 &&
                        it.fechaActualizacion == Fechas.hoy()
            })
        }
        coVerify { seguimientoRepository.registrarCambioEstado(99, "Sistema", null, "Contacto pendiente", any()) }
    }

    @Test
    fun `cambiar el estado al editar queda en el historial`() {
        coEvery { repository.obtenerPorId(4) } returns existente
        vm.establecerUsuario(supervisor)
        vm.cargarOportunidad(4)
        vm.onEstadoChange("Propuesta enviada")

        vm.guardar()

        coVerify {
            seguimientoRepository.registrarCambioEstado(4, "Sergio Supervisor", "Contacto pendiente", "Propuesta enviada", any())
        }
    }

    @Test
    fun `editar sin cambiar el estado no agrega historial`() {
        coEvery { repository.obtenerPorId(4) } returns existente
        vm.cargarOportunidad(4)
        vm.onObservacionesChange("Nueva observación")

        vm.guardar()

        coVerify(exactly = 0) { seguimientoRepository.registrarCambioEstado(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `al cambiar la region se cargan sus comunas y se limpia la comuna`() {
        vm.onRegionChange("Valparaíso")
        vm.onComunaChange("Viña del Mar")
        vm.onRegionChange("Región Metropolitana")

        assertEquals("", vm.estado.value.comuna)
        assertEquals(listOf("Santiago"), vm.comunas.value)
    }

    @Test
    fun `elegir organizacion copia su ubicacion si la oportunidad no tiene`() {
        val org = OrganizacionEntity(3, "Municipalidad de Viña", "Municipalidad", "Público", "Viña del Mar", "Valparaíso", "", "")
        vm.onOrganizacionChange(org)

        val e = vm.estado.value
        assertEquals(3, e.organizacionId)
        assertEquals("Municipalidad de Viña", e.organizacionNombre)
        assertEquals("Valparaíso", e.region)
        assertEquals("Viña del Mar", e.comuna)

        vm.onOrganizacionChange(null)
        assertEquals("", vm.estado.value.organizacionNombre)
    }

    @Test
    fun `eliminar borra tambien el historial`() {
        coEvery { repository.obtenerPorId(4) } returns existente
        vm.cargarOportunidad(4)

        vm.eliminar()

        coVerify { repository.eliminar(existente) }
        coVerify { seguimientoRepository.eliminarDeOportunidad(4) }
    }

    @Test
    fun `cambiar y limpiar filtros`() {
        vm.onFiltroChange(vm.filtro.value.copy(texto = "feria", prioridad = "Alta", soloMias = true))
        assertEquals(2, vm.filtro.value.activos)

        vm.limpiarFiltros()

        assertEquals(0, vm.filtro.value.activos)
        assertEquals("feria", vm.filtro.value.texto) // la búsqueda escrita se mantiene
    }
}
