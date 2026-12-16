package com.example.evaluacion2.data.repository

import com.example.evaluacion2.data.local.SesionDao
import com.example.evaluacion2.data.local.SesionEntity
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.ApiException
import com.example.evaluacion2.data.remote.CambioClaveRequest
import com.example.evaluacion2.data.remote.CambioEstadoRequest
import com.example.evaluacion2.data.remote.CambioRolRequest
import com.example.evaluacion2.data.remote.LoginRequest
import com.example.evaluacion2.data.remote.PerfilRequest
import com.example.evaluacion2.data.remote.RecuperarRequest
import com.example.evaluacion2.data.remote.RecuperarResponse
import com.example.evaluacion2.data.remote.RegistroRequest
import com.example.evaluacion2.data.remote.RestablecerRequest
import com.example.evaluacion2.data.remote.RetrofitClient
import com.example.evaluacion2.data.remote.SinConexionException
import com.example.evaluacion2.data.remote.UsuarioApiService
import com.example.evaluacion2.data.remote.UsuarioDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.Response
import java.io.IOException

/**
 * Repositorio de usuarios:
 * - Externo: microservicio api-usuarios (cuentas, roles, contraseñas).
 * - Local: Room guarda la sesión activa (tabla "sesion") para no pedir login cada vez.
 * Todas las operaciones devuelven Result: éxito con el dato, o falla con una excepción específica.
 */
class UsuarioRepository(
    private val sesionDao: SesionDao,
    // Por constructor para reemplazarlo por un mock (MockK) en las pruebas
    private val api: UsuarioApiService = RetrofitClient.usuarioApiService
) {

    // Usuario con sesión iniciada (o null). Se actualiza solo al iniciar o cerrar sesión
    val sesion: Flow<Usuario?> = sesionDao.observar().map { it?.toUsuario() }

    suspend fun login(correo: String, clave: String): Result<Usuario> =
        ejecutar { api.login(LoginRequest(correo.trim(), clave)) }
            .map { guardarSesion(it.toUsuario()) }

    suspend fun registrar(
        nombre: String, correo: String, clave: String, area: String, zona: String
    ): Result<Usuario> =
        ejecutar { api.registrar(RegistroRequest(nombre.trim(), correo.trim(), clave, area, zona)) }
            .map { it.toUsuario() }

    suspend fun solicitarRecuperacion(correo: String): Result<RecuperarResponse> =
        ejecutar { api.recuperar(RecuperarRequest(correo.trim())) }

    suspend fun restablecerClave(correo: String, codigo: String, nuevaClave: String): Result<String> =
        ejecutar { api.restablecer(RestablecerRequest(correo.trim(), codigo.trim(), nuevaClave)) }
            .map { it.mensaje }

    // Actualiza el perfil en el servidor y también la sesión local, para que el menú muestre el nombre nuevo
    suspend fun actualizarPerfil(usuario: Usuario, nombre: String, area: String, zona: String): Result<Usuario> =
        ejecutar { api.actualizarPerfil(usuario.id, usuario.id, PerfilRequest(nombre.trim(), area, zona)) }
            .map { guardarSesion(it.toUsuario()) }

    suspend fun cambiarClave(usuario: Usuario, claveActual: String, claveNueva: String): Result<String> =
        ejecutar { api.cambiarClave(usuario.id, usuario.id, CambioClaveRequest(claveActual, claveNueva)) }
            .map { it.mensaje }

    suspend fun listarUsuarios(rol: Rol? = null): Result<List<UsuarioDto>> =
        ejecutar { api.listar(rol?.name) }

    suspend fun cambiarRol(admin: Usuario, usuarioId: Int, rol: Rol): Result<UsuarioDto> =
        ejecutar { api.cambiarRol(admin.id, usuarioId, CambioRolRequest(rol.name)) }

    suspend fun cambiarEstado(admin: Usuario, usuarioId: Int, activo: Boolean): Result<UsuarioDto> =
        ejecutar { api.cambiarEstado(admin.id, usuarioId, CambioEstadoRequest(activo)) }

    suspend fun cerrarSesion() = sesionDao.cerrar()

    private suspend fun guardarSesion(usuario: Usuario): Usuario {
        sesionDao.guardar(SesionEntity.desde(usuario))
        return usuario
    }

    /**
     * Ejecuta una llamada a la API y convierte el resultado:
     * - 2xx con cuerpo -> Result.success
     * - 4xx/5xx -> ApiException con el mensaje del servidor
     * - sin conexión -> SinConexionException
     */
    private suspend fun <T> ejecutar(llamada: suspend () -> Response<T>): Result<T> =
        try {
            val response = llamada()
            val body = response.body()
            if (response.isSuccessful && body != null) Result.success(body)
            else Result.failure(ApiException.desde(response))
        } catch (e: IOException) {
            Result.failure(SinConexionException(e))
        }
}
