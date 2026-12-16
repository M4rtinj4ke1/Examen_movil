package com.example.evaluacion2

import android.app.Application
import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.local.ResultadoDao
import com.example.evaluacion2.data.local.ResultadoEntity
import com.example.evaluacion2.data.local.SeguimientoDao
import com.example.evaluacion2.data.local.SeguimientoEntity
import com.example.evaluacion2.data.model.Alerta
import com.example.evaluacion2.data.model.CategoriaAlerta
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.model.Supervisor
import com.example.evaluacion2.data.repository.OportunidadRepository
import com.example.evaluacion2.data.repository.SeguimientoRepository
import com.example.evaluacion2.ui.alertas.AlertasViewModel
import com.example.evaluacion2.ui.seguimiento.ResultadoViewModel
import com.example.evaluacion2.ui.seguimiento.SeguimientoViewModel
import com.example.evaluacion2.util.Fechas
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Pruebas del seguimiento (historial), del resultado de la activación y de las alertas
@OptIn(ExperimentalCoroutinesApi::class)
class SeguimientoYResultadoTest {

    private val app: Application = mockk(relaxed = true)
    private val repository: SeguimientoRepository = mockk(relaxed = true)
    private val oportunidadRepository: OportunidadRepository = mockk(relaxed = true)
    private val hoy = Fechas.hoy()
    private val ejecutivo = Ejecutivo(7, "Elena Ejecutiva", "e@agencia.cl", "Comercial", "RM")

    private val oportunidad = OportunidadEntity(
        id = 4, nombre = "Feria Laboral", tipo = "Feria empresarial", descripcion = "d", fuente = "Web",
        prioridad = "Alta", potencial = "Alto", estado = "Participación confirmada", observaciones = ""
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ---------- Seguimiento ----------

    private fun seguimientoVm() = SeguimientoViewModel(app, repository)

    @Test
    fun `nuevo seguimiento parte con la fecha de hoy`() {
        val vm = seguimientoVm()
        vm.nuevo(4)
        assertEquals(hoy, vm.estado.value.fecha)
        assertEquals(4, vm.estado.value.oportunidadId)
    }

    @Test
    fun `seguimiento vacio marca errores y no guarda`() {
        val vm = seguimientoVm()
        vm.nuevo(4)
        vm.onFechaChange("")
        vm.guardar(ejecutivo)

        val e = vm.estado.value
        assertEquals("Selecciona el tipo de acción", e.tipoAccionError)
        assertEquals("La fecha es obligatoria", e.fechaError)
        assertEquals("El resultado es obligatorio", e.resultadoError)
        coVerify(exactly = 0) { repository.guardar(any()) }
    }

    @Test
    fun `la proxima accion necesita descripcion y fecha posterior`() {
        val vm = seguimientoVm()
        vm.nuevo(4)
        vm.onTipoAccionChange("Llamada")
        vm.onResultadoChange("Pidió la propuesta")
        vm.onProximaAccionChange("Enviar propuesta")

        assertFalse(vm.validar(hoy = "2026-12-15"))
        assertEquals("Indica la fecha de la próxima acción", vm.estado.value.fechaProximaError)

        vm.onFechaChange("2026-12-15")
        vm.onFechaProximaChange("2026-12-10")
        assertFalse(vm.validar(hoy = "2026-12-15"))
        assertEquals("Debe ser igual o posterior a la fecha de la acción", vm.estado.value.fechaProximaError)

        vm.onProximaAccionChange("")
        vm.onFechaProximaChange("2026-12-20")
        assertFalse(vm.validar(hoy = "2026-12-15"))
        assertEquals("Describe la próxima acción", vm.estado.value.proximaAccionError)
    }

    @Test
    fun `la fecha de la accion no puede ser futura`() {
        val vm = seguimientoVm()
        vm.nuevo(4)
        vm.onFechaChange("2026-12-20")
        vm.validar(hoy = "2026-12-15")
        assertEquals("La fecha no puede ser futura", vm.estado.value.fechaError)
    }

    @Test
    fun `seguimiento valido se guarda con el nombre del usuario`() {
        val vm = seguimientoVm()
        vm.nuevo(4)
        vm.onTipoAccionChange("Envío de propuesta")
        vm.onResultadoChange("  Propuesta enviada por correo  ")
        vm.onProximaAccionChange("Llamar para confirmar")
        vm.onFechaProximaChange("2099-01-10")
        vm.onObservacionesChange("Sin obs")

        vm.guardar(ejecutivo)

        coVerify {
            repository.guardar(match {
                it.oportunidadId == 4 && it.usuarioNombre == "Elena Ejecutiva" && it.tipoAccion == "Envío de propuesta" &&
                        it.resultado == "Propuesta enviada por correo" && it.fechaProxima == "2099-01-10" && !it.esCambioEstado
            })
        }
        assertTrue(vm.estado.value.guardado)
        vm.onGuardadoConsumido()
        assertFalse(vm.estado.value.guardado)
    }

    @Test
    fun `cargar un seguimiento existente llena el formulario`() {
        coEvery { repository.obtener(9) } returns SeguimientoEntity(
            9, 4, "Elena", "Reunión", "2026-12-01", "Buena reunión", "Enviar propuesta", "2026-12-05", "obs"
        )
        val vm = seguimientoVm()
        vm.cargar(9)
        assertEquals("Reunión", vm.estado.value.tipoAccion)
        assertEquals("2026-12-05", vm.estado.value.fechaProxima)
    }

    @Test
    fun `los cambios de estado automaticos no se pueden eliminar`() {
        val vm = seguimientoVm()
        val cambio = SeguimientoEntity(1, 4, "Sistema", "Cambio de estado", hoy, "x", esCambioEstado = true)
        val accion = SeguimientoEntity(2, 4, "Elena", "Llamada", hoy, "Conversamos")

        assertFalse(vm.eliminar(cambio))
        assertTrue(vm.eliminar(accion))
        coVerify(exactly = 1) { repository.eliminar(accion) }
    }

    // ---------- Resultado ----------

    private fun resultadoVm() = ResultadoViewModel(app, repository, oportunidadRepository)

    private fun llenarResultado(vm: ResultadoViewModel) {
        vm.onFechaChange("2026-12-01")
        vm.onEstadoFinalChange("Activación realizada")
        vm.onAsistentesChange("300")
        vm.onContactosChange("80")
        vm.onInteresadosChange("50")
        vm.onInscripcionesChange("20")
        vm.onEvaluacionChange(4)
    }

    @Test
    fun `resultado vacio marca todos los errores`() {
        coEvery { repository.obtenerResultado(4) } returns null
        val vm = resultadoVm()
        vm.cargar(4)
        assertEquals(hoy, vm.estado.value.fechaRealizacion)

        assertFalse(vm.validar())
        val e = vm.estado.value
        assertEquals("Selecciona el estado final", e.estadoFinalError)
        assertEquals("Este campo es obligatorio", e.asistentesError)
        assertEquals("Califica la activación de 1 a 5", e.evaluacionError)
    }

    @Test
    fun `los numeros del resultado deben ser coherentes`() {
        val vm = resultadoVm()
        llenarResultado(vm)
        vm.onContactosChange("400")
        vm.onInscripcionesChange("60")

        assertFalse(vm.validar(hoy = "2026-12-15"))
        assertEquals("No puede superar a los asistentes", vm.estado.value.contactosError)
        assertEquals("No puede superar a los interesados", vm.estado.value.inscripcionesError)
    }

    @Test
    fun `guardar resultado actualiza el estado de la oportunidad y el historial`() {
        coEvery { repository.obtenerResultado(4) } returns null
        coEvery { oportunidadRepository.obtenerPorId(4) } returns oportunidad
        coEvery { oportunidadRepository.actualizar(any()) } returns Result.success(Unit)
        val vm = resultadoVm()
        vm.cargar(4)
        llenarResultado(vm)

        vm.guardar(ejecutivo)

        coVerify { repository.guardarResultado(match { it.oportunidadId == 4 && it.asistentes == 300 && it.evaluacion == 4 }) }
        coVerify { oportunidadRepository.actualizar(match { it.id == 4 && it.estado == "Activación realizada" }) }
        coVerify {
            repository.registrarCambioEstado(4, "Elena Ejecutiva", "Participación confirmada", "Activación realizada", any())
        }
        assertTrue(vm.estado.value.guardado)
    }

    @Test
    fun `editar un resultado existente lo carga en el formulario`() {
        coEvery { repository.obtenerResultado(4) } returns ResultadoEntity(
            4, "2026-12-01", "Activación realizada", 300, 80, 50, 20, 5, "Llevar más folletos", ""
        )
        val vm = resultadoVm()
        vm.cargar(4)
        assertEquals("300", vm.estado.value.asistentes)
        assertEquals(5, vm.estado.value.evaluacion)
    }

    @Test
    fun `tasa de conversion del resultado`() {
        assertEquals(40, ResultadoEntity(4, hoy, "Activación realizada", 300, 80, 50, 20, 4).tasaConversion())
        assertEquals(0, ResultadoEntity(4, hoy, "Activación cancelada", 0, 0, 0, 0, 1).tasaConversion())
    }

    // ---------- Repositorio de seguimiento ----------

    @Test
    fun `repositorio registra cambios de estado y borra todo al eliminar la oportunidad`() = runTest {
        val seguimientoDao: SeguimientoDao = mockk(relaxed = true)
        val resultadoDao: ResultadoDao = mockk(relaxed = true)
        val repo = SeguimientoRepository(seguimientoDao, resultadoDao)

        repo.registrarCambioEstado(4, "Elena", null, "Evento identificado", "2026-12-15")
        repo.registrarCambioEstado(4, "Elena", "Evento identificado", "Contacto realizado", "2026-12-16")
        coVerify { seguimientoDao.insertar(match { it.esCambioEstado && it.resultado == "Oportunidad registrada como \"Evento identificado\"" }) }
        coVerify { seguimientoDao.insertar(match { it.resultado == "Estado cambiado de \"Evento identificado\" a \"Contacto realizado\"" }) }

        repo.guardar(SeguimientoEntity(0, 4, "Elena", "Llamada", "2026-12-15", "ok ok"))
        repo.guardar(SeguimientoEntity(5, 4, "Elena", "Llamada", "2026-12-15", "ok ok"))
        coVerify { seguimientoDao.actualizar(match { it.id == 5 }) }

        repo.eliminarDeOportunidad(4)
        coVerify { seguimientoDao.eliminarPorOportunidad(4) }
        coVerify { resultadoDao.eliminar(4) }
    }

    // ---------- Alertas ----------

    @Test
    fun `alertas segun el rol y filtro por categoria`() {
        val conFechaCercana = oportunidad.copy(id = 1, estado = "Evento identificado", fechaEvento = hoy, responsableId = 7)
        val deOtro = oportunidad.copy(id = 2, estado = "Evento identificado", fechaEvento = hoy, responsableId = 99)
        every { oportunidadRepository.oportunidades } returns MutableStateFlow(listOf(conFechaCercana, deOtro))
        every { repository.todos } returns MutableStateFlow(emptyList())
        val vm = AlertasViewModel(app, oportunidadRepository, repository)

        // El ejecutivo solo recibe alertas de sus oportunidades (polimorfismo: recibeAlertasDe)
        vm.establecerUsuario(ejecutivo)
        assertTrue(vm.alertas.value.all { it.oportunidadId == 1 })
        assertTrue(vm.alertas.value.any { it is Alerta.EventoProximo })
        assertTrue(vm.urgentes.value >= 1)

        // El supervisor recibe las de todo el equipo
        vm.establecerUsuario(Supervisor(2, "Sergio", "s@agencia.cl", "Comercial", "RM"))
        assertEquals(setOf(1, 2), vm.alertas.value.map { it.oportunidadId }.toSet())

        vm.onCategoriaChange(CategoriaAlerta.GESTION)
        assertEquals(CategoriaAlerta.GESTION, vm.categoria.value)

        // Sin sesión no hay alertas
        vm.establecerUsuario(null)
        assertTrue(vm.alertas.value.isEmpty())
    }
}
