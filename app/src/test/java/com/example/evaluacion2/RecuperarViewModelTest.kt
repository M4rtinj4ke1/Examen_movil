package com.example.evaluacion2

import android.app.Application
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.RecuperarResponse
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.ui.recuperar.PasoRecuperacion
import com.example.evaluacion2.ui.recuperar.RecuperarViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarViewModelTest {

    private val app: Application = mockk(relaxed = true)
    private val repository: UsuarioRepository = mockk(relaxed = true)
    private lateinit var vm: RecuperarViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = RecuperarViewModel(app, repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun irAlPaso2() {
        coEvery { repository.solicitarRecuperacion("e@agencia.cl") } returns
                Result.success(RecuperarResponse("Código generado", "654321"))
        vm.onCorreoChange("e@agencia.cl")
        vm.solicitarCodigo()
    }

    @Test
    fun `correo invalido no pide codigo`() {
        vm.onCorreoChange("malo")
        vm.solicitarCodigo()
        assertEquals("El correo no es válido", vm.estado.value.correoError)
        coVerify(exactly = 0) { repository.solicitarRecuperacion(any()) }
    }

    @Test
    fun `codigo solicitado pasa al paso 2 y muestra el correo simulado`() {
        irAlPaso2()
        assertEquals(PasoRecuperacion.RESTABLECER, vm.estado.value.paso)
        assertEquals("654321", vm.estado.value.codigoRecibido)
    }

    @Test
    fun `correo inexistente muestra el error en el campo`() {
        coEvery { repository.solicitarRecuperacion(any()) } returns
                Result.failure(ApiException(404, "No existe una cuenta con ese correo"))
        vm.onCorreoChange("x@agencia.cl")
        vm.solicitarCodigo()
        assertEquals("No existe una cuenta con ese correo", vm.estado.value.correoError)
        assertEquals(PasoRecuperacion.SOLICITAR, vm.estado.value.paso)
    }

    @Test
    fun `el codigo solo acepta 6 digitos`() {
        vm.onCodigoChange("12a34567")
        assertEquals("123456", vm.estado.value.codigo)
    }

    @Test
    fun `restablecer valida los campos antes de llamar al servidor`() {
        irAlPaso2()
        vm.restablecer()
        assertEquals("El código es obligatorio", vm.estado.value.codigoError)
        assertEquals("La contraseña es obligatoria", vm.estado.value.nuevaClaveError)
        coVerify(exactly = 0) { repository.restablecerClave(any(), any(), any()) }
    }

    @Test
    fun `restablecer correcto termina el flujo`() {
        irAlPaso2()
        coEvery { repository.restablecerClave("e@agencia.cl", "654321", "Nueva1234") } returns
                Result.success("Contraseña actualizada")
        vm.onCodigoChange("654321")
        vm.onNuevaClaveChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")

        vm.restablecer()

        assertEquals(PasoRecuperacion.LISTO, vm.estado.value.paso)
        assertEquals("Contraseña actualizada", vm.estado.value.mensaje)
    }

    @Test
    fun `codigo incorrecto se muestra en el campo del codigo`() {
        irAlPaso2()
        coEvery { repository.restablecerClave(any(), any(), any()) } returns
                Result.failure(ApiException(401, "El código es incorrecto o ya venció"))
        vm.onCodigoChange("111111")
        vm.onNuevaClaveChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")

        vm.restablecer()

        assertEquals("El código es incorrecto o ya venció", vm.estado.value.codigoError)
        assertEquals(PasoRecuperacion.RESTABLECER, vm.estado.value.paso)
    }

    @Test
    fun `volver a pedir codigo reinicia el flujo manteniendo el correo`() {
        irAlPaso2()
        vm.volverAPedirCodigo()
        assertEquals(PasoRecuperacion.SOLICITAR, vm.estado.value.paso)
        assertEquals("e@agencia.cl", vm.estado.value.correo)
    }
}
