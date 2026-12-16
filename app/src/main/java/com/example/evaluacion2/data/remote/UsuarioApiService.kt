package com.example.evaluacion2.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints del microservicio api-usuarios (Spring Boot, puerto 8081)
interface UsuarioApiService {

    // ---------- Autenticación (públicos) ----------

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<UsuarioDto>

    @POST("api/auth/registro")
    suspend fun registrar(@Body body: RegistroRequest): Response<UsuarioDto>

    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body body: RecuperarRequest): Response<RecuperarResponse>

    @POST("api/auth/restablecer")
    suspend fun restablecer(@Body body: RestablecerRequest): Response<MensajeResponse>

    // ---------- Usuarios ----------
    // X-Usuario-Id: id de quien hace la petición; el servidor valida sus permisos según su rol

    @GET("api/usuarios")
    suspend fun listar(@Query("rol") rol: String? = null): Response<List<UsuarioDto>>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(
        @Header("X-Usuario-Id") solicitanteId: Int,
        @Path("id") id: Int,
        @Body body: PerfilRequest
    ): Response<UsuarioDto>

    @PUT("api/usuarios/{id}/clave")
    suspend fun cambiarClave(
        @Header("X-Usuario-Id") solicitanteId: Int,
        @Path("id") id: Int,
        @Body body: CambioClaveRequest
    ): Response<MensajeResponse>

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(
        @Header("X-Usuario-Id") solicitanteId: Int,
        @Path("id") id: Int,
        @Body body: CambioRolRequest
    ): Response<UsuarioDto>

    @PUT("api/usuarios/{id}/estado")
    suspend fun cambiarEstado(
        @Header("X-Usuario-Id") solicitanteId: Int,
        @Path("id") id: Int,
        @Body body: CambioEstadoRequest
    ): Response<UsuarioDto>

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(
        @Header("X-Usuario-Id") solicitanteId: Int,
        @Path("id") id: Int
    ): Response<Unit>
}
