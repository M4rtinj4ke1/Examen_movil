package com.example.evaluacion2

import android.app.Application
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.SinConexionException
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.ui.login.LoginViewModel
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
import org.junit.Before
import org.junit.Test
import java.io.IOException

// Pruebas del login: validación de campos y respuesta del microservicio (simulado con MockK)
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val app: Application = mockk(relaxed = true)
    private val repository: UsuarioRepository = mockk(relaxed = true)
    private lateinit var vm: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = LoginViewModel(app, repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `campos vacios muestran error en cada campo y no llaman al servidor`() {
        vm.iniciarSesion()

        assertEquals("El correo es obligatorio", vm.estado.value.correoError)
        assertEquals("La contraseña es obligatoria", vm.estado.value.claveError)
        coVerify(exactly = 0) { repository.login(any(), any()) }
    }

    @Test
    fun `correo con formato invalido`() {
        vm.onCorreoChange("admin")
        vm.onClaveChange("Demo1234")
        assertFalse(vm.validar())
        assertEquals("El correo no es válido", vm.estado.value.correoError)
    }

    @Test
    fun `login correcto limpia la clave y termina la carga`() {
        coEvery { repository.login("e@agencia.cl", "Demo1234") } returns
                Result.success(Ejecutivo(7, "Elena", "e@agencia.cl", "Comercial", "RM"))
        vm.onCorreoChange("e@agencia.cl")
        vm.onClaveChange("Demo1234")

        vm.iniciarSesion()

        val e = vm.estado.value
        assertFalse(e.cargando)
        assertNull(e.loginError)
        assertEquals("", e.clave)
    }

    @Test
    fun `credenciales incorrectas muestran el mensaje del servidor`() {
        coEvery { repository.login(any(), any()) } returns
                Result.failure(ApiException(401, "Correo o contraseña incorrectos"))
        vm.onCorreoChange("e@agencia.cl")
        vm.onClaveChange("mala")

        vm.iniciarSesion()

        assertEquals("Correo o contraseña incorrectos", vm.estado.value.loginError)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun `sin conexion muestra aviso del servidor apagado`() {
        coEvery { repository.login(any(), any()) } returns Result.failure(SinConexionException(IOException()))
        vm.onCorreoChange("e@agencia.cl")
        vm.onClaveChange("Demo1234")

        vm.iniciarSesion()

        assertEquals(SinConexionException(IOException()).message, vm.estado.value.loginError)
    }

    @Test
    fun `error inesperado muestra mensaje generico`() {
        coEvery { repository.login(any(), any()) } returns Result.failure(IllegalStateException())
        vm.onCorreoChange("e@agencia.cl")
        vm.onClaveChange("Demo1234")

        vm.iniciarSesion()

        assertEquals("Ocurrió un error inesperado", vm.estado.value.loginError)
    }

    @Test
    fun `escribir en un campo limpia su error`() {
        vm.iniciarSesion() // genera errores
        vm.onCorreoChange("a")
        vm.onClaveChange("b")

        assertNull(vm.estado.value.correoError)
        assertNull(vm.estado.value.claveError)
    }
}
