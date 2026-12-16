package com.example.evaluacion2

import android.app.Application
import com.example.evaluacion2.data.model.Administrador
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.UsuarioDto
import com.example.evaluacion2.data.repository.UsuarioRepository
import com.example.evaluacion2.ui.perfil.PerfilViewModel
import com.example.evaluacion2.ui.sesion.EstadoSesion
import com.example.evaluacion2.ui.sesion.SesionViewModel
import com.example.evaluacion2.ui.usuarios.UsuariosViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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

// Pruebas del perfil, de la gestión de usuarios (administrador) y del estado de la sesión
@OptIn(ExperimentalCoroutinesApi::class)
class PerfilYUsuariosViewModelTest {

    private val app: Application = mockk(relaxed = true)
    private val repository: UsuarioRepository = mockk(relaxed = true)
    private val ejecutivo = Ejecutivo(7, "Elena Ejecutiva", "e@agencia.cl", "Comercial", "RM")
    private val admin = Administrador(1, "Ana Admin", "admin@agencia.cl", "Administración", "RM")
    private val dto = UsuarioDto(7, "Elena Ejecutiva", "e@agencia.cl", "EJECUTIVO", "Comercial", "RM", true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ---------- Perfil ----------

    @Test
    fun `cargar llena el formulario con los datos del usuario`() {
        val vm = PerfilViewModel(app, repository)
        vm.cargar(ejecutivo)
        assertEquals("Elena Ejecutiva", vm.estado.value.nombre)
        assertEquals("Comercial", vm.estado.value.area)
    }

    @Test
    fun `guardar perfil invalido no llama al servidor`() {
        val vm = PerfilViewModel(app, repository)
        vm.onNombreChange("A")
        vm.guardarPerfil(ejecutivo)
        assertEquals("El nombre debe tener al menos 3 caracteres", vm.estado.value.nombreError)
        assertEquals("Selecciona un área", vm.estado.value.areaError)
        coVerify(exactly = 0) { repository.actualizarPerfil(any(), any(), any(), any()) }
    }

    @Test
    fun `guardar perfil correcto muestra mensaje`() {
        coEvery { repository.actualizarPerfil(ejecutivo, "Elena E.", "Comercial", "RM") } returns Result.success(ejecutivo)
        val vm = PerfilViewModel(app, repository)
        vm.cargar(ejecutivo)
        vm.onNombreChange("Elena E.")

        vm.guardarPerfil(ejecutivo)

        assertEquals("Perfil actualizado", vm.estado.value.mensaje)
        vm.onMensajeMostrado()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun `cambiar clave con la actual incorrecta marca ese campo`() {
        coEvery { repository.cambiarClave(any(), any(), any()) } returns
                Result.failure(ApiException(401, "La contraseña actual no es correcta"))
        val vm = PerfilViewModel(app, repository)
        vm.alternarCambioClave()
        assertTrue(vm.estado.value.mostrarCambioClave)
        vm.onClaveActualChange("mala")
        vm.onClaveNuevaChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")

        vm.cambiarClave(ejecutivo)

        assertEquals("La contraseña actual no es correcta", vm.estado.value.claveActualError)
    }

    @Test
    fun `cambiar clave correcto limpia los campos y cierra la seccion`() {
        coEvery { repository.cambiarClave(ejecutivo, "Demo1234", "Nueva1234") } returns Result.success("Contraseña actualizada")
        val vm = PerfilViewModel(app, repository)
        vm.alternarCambioClave()
        vm.onClaveActualChange("Demo1234")
        vm.onClaveNuevaChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")

        vm.cambiarClave(ejecutivo)

        val e = vm.estado.value
        assertEquals("Contraseña actualizada", e.mensaje)
        assertFalse(e.mostrarCambioClave)
        assertEquals("", e.claveNueva)
    }

    // ---------- Usuarios (administrador) ----------

    @Test
    fun `admin carga usuarios y cambia un rol`() {
        coEvery { repository.listarUsuarios(any()) } returns Result.success(listOf(dto))
        coEvery { repository.cambiarRol(admin, 7, Rol.SUPERVISOR) } returns Result.success(dto.copy(rol = "SUPERVISOR"))
        val vm = UsuariosViewModel(app, repository)

        vm.cargar()
        vm.cambiarRol(admin, 7, Rol.SUPERVISOR)

        assertEquals("SUPERVISOR", vm.estado.value.usuarios.first().rol)
        assertEquals("Rol actualizado a Supervisor comercial", vm.estado.value.mensaje)
    }

    @Test
    fun `admin desactiva una cuenta`() {
        coEvery { repository.listarUsuarios(any()) } returns Result.success(listOf(dto))
        coEvery { repository.cambiarEstado(admin, 7, false) } returns Result.success(dto.copy(activo = false))
        val vm = UsuariosViewModel(app, repository)
        vm.cargar()

        vm.cambiarEstado(admin, 7, false)

        assertFalse(vm.estado.value.usuarios.first().activo)
        assertEquals("Cuenta desactivada", vm.estado.value.mensaje)
    }

    @Test
    fun `un rol sin permiso no puede cambiar roles`() {
        val vm = UsuariosViewModel(app, repository)
        vm.cambiarRol(ejecutivo, 1, Rol.EJECUTIVO)
        vm.cambiarEstado(ejecutivo, 1, false)
        coVerify(exactly = 0) { repository.cambiarRol(any(), any(), any()) }
        coVerify(exactly = 0) { repository.cambiarEstado(any(), any(), any()) }
        assertEquals("No tienes permiso para cambiar cuentas", vm.estado.value.mensaje)
    }

    @Test
    fun `error al cargar usuarios se muestra como mensaje`() {
        coEvery { repository.listarUsuarios(any()) } returns Result.failure(ApiException(500, "Error interno del servidor"))
        val vm = UsuariosViewModel(app, repository)
        vm.cargar()
        assertEquals("Error interno del servidor", vm.estado.value.mensaje)
        assertFalse(vm.estado.value.cargando)
    }

    // ---------- Sesión ----------

    @Test
    fun `la sesion cambia de SinSesion a Activa y se puede cerrar`() {
        val sesion = MutableStateFlow<Usuario?>(null)
        every { repository.sesion } returns sesion
        val vm = SesionViewModel(app, repository)

        assertEquals(EstadoSesion.SinSesion, vm.estado.value)
        sesion.value = ejecutivo
        assertEquals(EstadoSesion.Activa(ejecutivo), vm.estado.value)

        vm.cerrarSesion()
        coVerify { repository.cerrarSesion() }
    }
}
