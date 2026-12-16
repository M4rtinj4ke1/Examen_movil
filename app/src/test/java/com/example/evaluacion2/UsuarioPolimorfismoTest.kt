package com.example.evaluacion2

import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.local.SesionEntity
import com.example.evaluacion2.data.model.Administrador
import com.example.evaluacion2.data.model.Ejecutivo
import com.example.evaluacion2.data.model.Marketing
import com.example.evaluacion2.data.model.Rol
import com.example.evaluacion2.data.model.Supervisor
import com.example.evaluacion2.data.model.Usuario
import com.example.evaluacion2.data.remote.UsuarioDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de herencia y polimorfismo: la misma llamada (puedeEditar, puedeVer...)
 * da un resultado distinto según la subclase real del usuario.
 */
class UsuarioPolimorfismoTest {

    private fun crear(rol: Rol, id: Int = 1): Usuario =
        Usuario.crear(id, "Ana Pérez", "ana@agencia.cl", rol, "Comercial", "Valparaíso")

    private fun oportunidad(estado: String = "Evento identificado", responsableId: Int? = null) = OportunidadEntity(
        id = 1, nombre = "Feria", tipo = "Feria empresarial", descripcion = "d", fuente = "Web",
        prioridad = "Alta", potencial = "Alto", estado = estado, observaciones = "", responsableId = responsableId
    )

    @Test
    fun `la fabrica crea la subclase correcta para cada rol`() {
        assertTrue(crear(Rol.ADMINISTRADOR) is Administrador)
        assertTrue(crear(Rol.SUPERVISOR) is Supervisor)
        assertTrue(crear(Rol.EJECUTIVO) is Ejecutivo)
        assertTrue(crear(Rol.MARKETING) is Marketing)
        Rol.entries.forEach { assertEquals(it, crear(it).rol) }
    }

    @Test
    fun `solo el administrador gestiona usuarios`() {
        val resultados = Rol.entries.associateWith { crear(it).puedeGestionarUsuarios() }
        assertEquals(mapOf(
            Rol.ADMINISTRADOR to true, Rol.SUPERVISOR to false, Rol.EJECUTIVO to false, Rol.MARKETING to false
        ), resultados)
    }

    @Test
    fun `administrador y supervisor asignan responsables y eliminan`() {
        val op = oportunidad()
        listOf(Rol.ADMINISTRADOR, Rol.SUPERVISOR).map(::crear).forEach {
            assertTrue(it.puedeAsignarResponsable())
            assertTrue(it.puedeEliminar(op))
            assertTrue(it.puedeEditar(op))
        }
    }

    @Test
    fun `ejecutivo edita solo las suyas o sin responsable`() {
        val ejecutivo = crear(Rol.EJECUTIVO, id = 7)
        assertTrue(ejecutivo.puedeEditar(oportunidad(responsableId = null)))
        assertTrue(ejecutivo.puedeEditar(oportunidad(responsableId = 7)))
        assertFalse(ejecutivo.puedeEditar(oportunidad(responsableId = 8)))
        assertFalse(ejecutivo.puedeEliminar(oportunidad(responsableId = 7)))
        assertFalse(ejecutivo.puedeAsignarResponsable())
        assertTrue(ejecutivo.puedeCrearOportunidad())
    }

    @Test
    fun `marketing solo ve las confirmadas y no crea ni edita`() {
        val marketing = crear(Rol.MARKETING)
        val lista = listOf(
            oportunidad(estado = "Propuesta enviada"),
            oportunidad(estado = Usuario.ESTADO_CONFIRMADA)
        )
        assertEquals(listOf(Usuario.ESTADO_CONFIRMADA), marketing.filtrarVisibles(lista).map { it.estado })
        assertFalse(marketing.puedeCrearOportunidad())
        assertFalse(marketing.puedeEditar(lista[1]))
        assertFalse(marketing.puedeGestionarOrganizaciones())
        // Los demás roles ven todas
        assertEquals(2, crear(Rol.EJECUTIVO).filtrarVisibles(lista).size)
    }

    @Test
    fun `cada rol tiene su propia descripcion de permisos`() {
        val descripciones = Rol.entries.map { crear(it).descripcionPermisos() }.toSet()
        assertEquals(4, descripciones.size)
    }

    @Test
    fun `iniciales del nombre`() {
        assertEquals("AP", crear(Rol.EJECUTIVO).iniciales())
    }

    @Test
    fun `conversion entre DTO, sesion de Room y usuario`() {
        val dto = UsuarioDto(5, "Sergio S", "s@agencia.cl", "SUPERVISOR", null, "RM", true)
        val usuario = dto.toUsuario()
        assertTrue(usuario is Supervisor)
        assertEquals("", usuario.area)

        val sesion = SesionEntity.desde(usuario)
        assertEquals("SUPERVISOR", sesion.rol)
        val recuperado = sesion.toUsuario()
        assertTrue(recuperado is Supervisor)
        assertEquals(5, recuperado.id)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rol desconocido lanza excepcion`() {
        Rol.desde("JEFE")
    }

    @Test
    fun `cada rol recibe alertas de distintas oportunidades`() {
        val propia = oportunidad(responsableId = 7)
        val ajena = oportunidad(responsableId = 8)
        val confirmada = oportunidad(estado = Usuario.ESTADO_CONFIRMADA, responsableId = 8)

        val ejecutivo = crear(Rol.EJECUTIVO, id = 7)
        assertTrue(ejecutivo.recibeAlertasDe(propia))
        assertFalse(ejecutivo.recibeAlertasDe(ajena))

        assertTrue(crear(Rol.SUPERVISOR).recibeAlertasDe(ajena))

        val marketing = crear(Rol.MARKETING)
        assertFalse(marketing.recibeAlertasDe(ajena))
        assertTrue(marketing.recibeAlertasDe(confirmada))
    }
}
