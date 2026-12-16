package com.example.evaluacion2

import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.data.local.SeguimientoEntity
import com.example.evaluacion2.data.model.Alerta
import com.example.evaluacion2.data.model.CategoriaAlerta
import com.example.evaluacion2.util.GeneradorAlertas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas de las alertas internas: se usa una fecha fija como "hoy" para que el resultado no dependa del día
class GeneradorAlertasTest {

    private val hoy = "2026-12-15"

    private fun op(id: Int, estado: String = "Contacto realizado", fecha: String? = "2026-12-01") = OportunidadEntity(
        id = id, nombre = "Op $id", tipo = "Feria empresarial", descripcion = "d", fuente = "Web",
        prioridad = "Media", potencial = "Medio", estado = estado, observaciones = "",
        fechaEvento = fecha, region = "Valparaíso", organizacionNombre = "Org", responsableId = 7
    )

    private fun seg(id: Int, oportunidadId: Int, fecha: String, proxima: String?, cambioEstado: Boolean = false) =
        SeguimientoEntity(
            id = id, oportunidadId = oportunidadId, usuarioNombre = "Elena", tipoAccion = "Llamada",
            fecha = fecha, resultado = "Conversamos", proximaAccion = if (proxima != null) "Enviar propuesta" else "",
            fechaProxima = proxima, esCambioEstado = cambioEstado
        )

    private fun generar(ops: List<OportunidadEntity>, segs: List<SeguimientoEntity> = emptyList()) =
        GeneradorAlertas.generar(ops, segs, hoy)

    @Test
    fun `evento dentro de 14 dias genera alerta con urgencia segun cercania`() {
        val alertas = generar(listOf(op(1, fecha = "2026-12-17"), op(2, fecha = "2026-12-25"), op(3, fecha = "2027-01-30")))
        val eventos = alertas.filterIsInstance<Alerta.EventoProximo>()

        assertEquals(listOf(1, 2), eventos.map { it.oportunidadId }.sorted())
        assertEquals(3, eventos.first { it.oportunidadId == 1 }.urgencia)
        assertEquals("Evento en 10 días", eventos.first { it.oportunidadId == 2 }.titulo)
    }

    @Test
    fun `evento de hoy y de manana tienen titulo especial`() {
        val alertas = generar(listOf(op(1, fecha = hoy), op(2, fecha = "2026-12-16"))).filterIsInstance<Alerta.EventoProximo>()
        assertEquals(setOf("El evento es hoy", "El evento es mañana"), alertas.map { it.titulo }.toSet())
    }

    @Test
    fun `se usa el ultimo seguimiento para detectar atrasos`() {
        val segs = listOf(
            seg(1, 1, "2026-12-01", "2026-12-05"),      // antiguo y vencido
            seg(2, 1, "2026-12-10", "2026-12-17"),      // el más reciente: en 2 días
            seg(3, 2, "2026-12-01", "2026-12-12"),      // vencido hace 3 días
            seg(4, 2, "2026-12-14", null, cambioEstado = true) // los cambios de estado no cuentan
        )
        val alertas = generar(listOf(op(1), op(2)), segs)

        val proximo = alertas.filterIsInstance<Alerta.SeguimientoProximo>().single()
        assertEquals(1, proximo.oportunidadId)
        assertEquals(2L, proximo.diasRestantes)

        val atrasado = alertas.filterIsInstance<Alerta.SeguimientoAtrasado>().single()
        assertEquals(2, atrasado.oportunidadId)
        assertEquals("Seguimiento atrasado 3 días", atrasado.titulo)
        assertEquals(3, atrasado.urgencia)
    }

    @Test
    fun `alertas por estado de la gestion`() {
        val alertas = generar(listOf(op(1, estado = "Propuesta enviada"), op(2, estado = "Evento identificado")))
        assertTrue(alertas.any { it is Alerta.PropuestaSinRespuesta && it.oportunidadId == 1 })
        assertTrue(alertas.any { it is Alerta.SinContacto && it.oportunidadId == 2 })
    }

    @Test
    fun `informacion incompleta indica que falta`() {
        val incompleta = op(1).copy(fechaEvento = null, region = null, organizacionNombre = null, responsableId = null)
        val alerta = generar(listOf(incompleta)).filterIsInstance<Alerta.InformacionIncompleta>().single()
        assertEquals(listOf("fecha del evento", "región", "organización", "responsable"), alerta.faltantes)
        assertEquals(CategoriaAlerta.DATOS, alerta.categoria)
    }

    @Test
    fun `oportunidades cerradas no generan alertas y se ordenan por urgencia`() {
        val alertas = generar(listOf(
            op(1, estado = "Oportunidad descartada", fecha = "2026-12-16"),
            op(2, estado = "Evento identificado", fecha = "2026-12-16")
        ))
        assertTrue(alertas.none { it.oportunidadId == 1 })
        assertEquals(alertas.sortedByDescending { it.urgencia }, alertas)
        assertTrue(alertas.first() is Alerta.EventoProximo)
    }

    @Test
    fun `indicadores generales`() {
        val ind = GeneradorAlertas.indicadores(listOf(
            op(1, estado = "Participación confirmada"), op(2, estado = "Activación realizada"),
            op(3, estado = "Oportunidad descartada"), op(4, estado = "Contacto realizado")
        ))
        assertEquals(4, ind.total)
        assertEquals(2, ind.activas)
        assertEquals(2, ind.confirmadas)
        assertEquals(66, ind.tasaConfirmacion)
        assertEquals(1, ind.porEstado["Contacto realizado"])
        assertEquals(0, GeneradorAlertas.indicadores(emptyList()).tasaConfirmacion)
    }
}
