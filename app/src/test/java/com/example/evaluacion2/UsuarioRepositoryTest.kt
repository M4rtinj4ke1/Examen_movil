package com.example.evaluacion2

import com.example.evaluacion2.data.local.SesionDao
import com.example.evaluacion2.data.local.SesionEntity
import com.example.evaluacion2.data.model.Administrador
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.MensajeResponse
import com.example.evaluacion2.data.remote.RecuperarResponse
import com.example.evaluacion2.data.remote.SinConexionException
import com.example.evaluacion2.data.remote.UsuarioApiService
import com.example.evaluacion2.data.remote.UsuarioDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import com.example.evaluacion2.data.repository.UsuarioRepository

/**
 * Pruebas del repositorio de usuarios: se mockean el UsuarioApiService (Retrofit)
 * y el SesionDao (Room). Se prueba la conversión de respuestas y errores.
 */
class UsuarioRepositoryTest {

    private val dao: SesionDao = mockk(relaxed = true)
    private val api: UsuarioApiService = mockk()
    private lateinit var repository: UsuarioRepository

    private val dtoEjecutivo = UsuarioDto(7, "Elena Ejecutiva", "e@agencia.cl", "EJECUTIVO", "Comercial", "RM", true)
    private val admin = Administrador(1, "Ana", "admin@agencia.cl", "Administración", "RM")

    // Respuesta de error con el JSON del GlobalExceptionHandler
    private fun <T> errorJson(codigo: Int, json: String): Response<T> =
        Response.error(codigo, json.toResponseBody("application/json".toMediaType()))

    @Before
    fun setUp() {
        every { dao.observar() } returns flowOf(null)
        repository = UsuarioRepository(dao, api)
    }

    @Test
    fun `login correcto guarda la sesion en Room`() = runTest {
        coEvery { api.login(any()) } returns Response.success(dtoEjecutivo)

        val resultado = repository.login(" e@agencia.cl ", "Demo1234")

        assertTrue(resultado.getOrNull() is Ejecutivo)
        coVerify { api.login(match { it.correo == "e@agencia.cl" }) }
        coVerify { dao.guardar(match { it.usuarioId == 7 && it.rol == "EJECUTIVO" }) }
    }

    @Test
    fun `login incorrecto devuelve ApiException con el mensaje del servidor`() = runTest {
        coEvery { api.login(any()) } returns errorJson(401, """{"status":401,"mensaje":"Correo o contraseña incorrectos","errores":{}}""")

        val error = repository.login("e@agencia.cl", "mala").exceptionOrNull() as ApiException

        assertEquals(401, error.codigo)
        assertEquals("Correo o contraseña incorrectos", error.message)
        coVerify(exactly = 0) { dao.guardar(any()) }
    }

    @Test
    fun `sin conexion devuelve SinConexionException`() = runTest {
        coEvery { api.login(any()) } throws IOException("timeout")
        assertTrue(repository.login("e@agencia.cl", "x").exceptionOrNull() is SinConexionException)
    }

    @Test
    fun `error de validacion trae el mensaje de cada campo`() = runTest {
        coEvery { api.registrar(any()) } returns errorJson(
            400, """{"status":400,"mensaje":"Hay campos con errores","errores":{"correo":"El correo no es válido"}}"""
        )
        val error = repository.registrar("Ana", "x", "Demo1234", "Comercial", "RM").exceptionOrNull() as ApiException
        assertEquals("El correo no es válido", error.errores["correo"])
    }

    @Test
    fun `error sin cuerpo JSON usa un mensaje segun el codigo`() = runTest {
        coEvery { api.registrar(any()) } returns errorJson(409, "texto plano")
        val error = repository.registrar("Ana", "a@b.cl", "Demo1234", "Comercial", "RM").exceptionOrNull() as ApiException
        assertEquals("El registro ya existe", error.message)
    }

    @Test
    fun `registro correcto devuelve el usuario sin iniciar sesion`() = runTest {
        coEvery { api.registrar(any()) } returns Response.success(201, dtoEjecutivo)
        assertTrue(repository.registrar("Elena", "e@agencia.cl", "Demo1234", "Comercial", "RM").getOrNull() is Ejecutivo)
        coVerify(exactly = 0) { dao.guardar(any()) }
    }

    @Test
    fun `recuperacion y restablecimiento`() = runTest {
        coEvery { api.recuperar(any()) } returns Response.success(RecuperarResponse("ok", "123456"))
        coEvery { api.restablecer(any()) } returns Response.success(MensajeResponse("Contraseña actualizada"))

        assertEquals("123456", repository.solicitarRecuperacion("e@agencia.cl").getOrNull()?.codigoDemo)
        assertEquals("Contraseña actualizada", repository.restablecerClave("e@agencia.cl", " 123456 ", "Nueva1234").getOrNull())
        coVerify { api.restablecer(match { it.codigo == "123456" }) }
    }

    @Test
    fun `actualizar perfil envia el id en el encabezado y actualiza la sesion`() = runTest {
        val ejecutivo = Ejecutivo(7, "Elena", "e@agencia.cl", "Comercial", "RM")
        coEvery { api.actualizarPerfil(7, 7, any()) } returns Response.success(dtoEjecutivo.copy(nombre = "Elena E."))

        assertEquals("Elena E.", repository.actualizarPerfil(ejecutivo, "Elena E.", "Comercial", "RM").getOrNull()?.nombre)
        coVerify { dao.guardar(match { it.nombre == "Elena E." }) }
    }

    @Test
    fun `cambiar clave, rol y estado`() = runTest {
        coEvery { api.cambiarClave(1, 1, any()) } returns Response.success(MensajeResponse("Contraseña actualizada"))
        coEvery { api.cambiarRol(1, 7, any()) } returns Response.success(dtoEjecutivo.copy(rol = "SUPERVISOR"))
        coEvery { api.cambiarEstado(1, 7, any()) } returns Response.success(dtoEjecutivo.copy(activo = false))

        assertEquals("Contraseña actualizada", repository.cambiarClave(admin, "Demo1234", "Nueva1234").getOrNull())
        assertEquals("SUPERVISOR", repository.cambiarRol(admin, 7, Rol.SUPERVISOR).getOrNull()?.rol)
        assertEquals(false, repository.cambiarEstado(admin, 7, false).getOrNull()?.activo)
        coVerify { api.cambiarRol(1, 7, match { it.rol == "SUPERVISOR" }) }
    }

    @Test
    fun `listar usuarios filtra por rol`() = runTest {
        coEvery { api.listar("EJECUTIVO") } returns Response.success(listOf(dtoEjecutivo))
        assertEquals(1, repository.listarUsuarios(Rol.EJECUTIVO).getOrNull()?.size)
    }

    @Test
    fun `la sesion se lee de Room y se cierra`() = runTest {
        every { dao.observar() } returns flowOf(SesionEntity(1, 7, "Elena", "e@agencia.cl", "EJECUTIVO", "Comercial", "RM"))
        val repo = UsuarioRepository(dao, api)
        assertTrue(repo.sesion.first() is Ejecutivo)

        repository.cerrarSesion()
        coVerify { dao.cerrar() }
    }

    @Test
    fun `sesion vacia es null`() = runTest {
        assertNull(repository.sesion.first())
    }
}
