package com.example.evaluacion2

import android.app.Application
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.SinConexionException
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.ui.registro.RegistroViewModel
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    private val app: Application = mockk(relaxed = true)
    private val repository: UsuarioRepository = mockk(relaxed = true)
    private lateinit var vm: RegistroViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = RegistroViewModel(app, repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun llenarValido() {
        vm.onNombreChange("Elena Ejecutiva")
        vm.onCorreoChange("elena@agencia.cl")
        vm.onClaveChange("Demo1234")
        vm.onConfirmacionChange("Demo1234")
        vm.onAreaChange("Comercial")
        vm.onZonaChange("Valparaíso")
    }

    @Test
    fun `formulario vacio marca el error de cada campo`() {
        vm.registrar()
        val e = vm.estado.value
        assertEquals("El nombre es obligatorio", e.nombreError)
        assertEquals("El correo es obligatorio", e.correoError)
        assertEquals("La contraseña es obligatoria", e.claveError)
        assertEquals("Repite la contraseña", e.confirmacionError)
        assertEquals("Selecciona un área", e.areaError)
        assertEquals("Selecciona una zona", e.zonaError)
        coVerify(exactly = 0) { repository.registrar(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `contrasenas distintas no se envian`() {
        llenarValido()
        vm.onConfirmacionChange("Otra1234")
        assertFalse(vm.validar())
        assertEquals("Las contraseñas no coinciden", vm.estado.value.confirmacionError)
    }

    @Test
    fun `registro correcto`() {
        coEvery { repository.registrar(any(), any(), any(), any(), any()) } returns
                Result.success(Ejecutivo(9, "Elena Ejecutiva", "elena@agencia.cl", "Comercial", "Valparaíso"))
        llenarValido()

        vm.registrar()

        assertTrue(vm.estado.value.registroExitoso)
        assertFalse(vm.estado.value.cargando)
        coVerify { repository.registrar("Elena Ejecutiva", "elena@agencia.cl", "Demo1234", "Comercial", "Valparaíso") }
    }

    @Test
    fun `correo duplicado se muestra en el campo correo`() {
        coEvery { repository.registrar(any(), any(), any(), any(), any()) } returns
                Result.failure(ApiException(409, "Ya existe una cuenta con ese correo"))
        llenarValido()

        vm.registrar()

        assertEquals("Ya existe una cuenta con ese correo", vm.estado.value.correoError)
    }

    @Test
    fun `errores de validacion del servidor van a cada campo`() {
        coEvery { repository.registrar(any(), any(), any(), any(), any()) } returns
                Result.failure(ApiException(400, "Hay campos con errores", mapOf("nombre" to "Nombre inválido")))
        llenarValido()

        vm.registrar()

        assertEquals("Nombre inválido", vm.estado.value.nombreError)
        assertNull(vm.estado.value.errorGeneral)
    }

    @Test
    fun `sin conexion muestra error general`() {
        coEvery { repository.registrar(any(), any(), any(), any(), any()) } returns
                Result.failure(SinConexionException(IOException()))
        llenarValido()

        vm.registrar()

        assertEquals(SinConexionException(IOException()).message, vm.estado.value.errorGeneral)
    }

    @Test
    fun `la fortaleza de la clave se calcula en el estado`() {
        vm.onClaveChange("Demo1234!")
        assertEquals(4, vm.estado.value.fortalezaClave)
    }
}
