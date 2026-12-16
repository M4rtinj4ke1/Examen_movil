package com.example.evaluacion2

import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.ui.oportunidad.FiltroOportunidades
import com.example.evaluacion2.util.Fechas
import com.example.evaluacion2.util.Validador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas de fechas, validaciones de evento y búsqueda/filtros de oportunidades (lógica pura)
class FechasYFiltrosTest {

    private val hoy = "2026-12-15"

    private fun op(
        id: Int, nombre: String, estado: String = "Evento identificado", prioridad: String = "Media",
        tipo: String = "Feria empresarial", region: String? = null, comuna: String? = null,
        fecha: String? = null, responsableId: Int? = null, organizacion: String? = null
    ) = OportunidadEntity(
        id = id, nombre = nombre, tipo = tipo, descripcion = "d", fuente = "Web", prioridad = prioridad,
        potencial = "Medio", estado = estado, observaciones = "", region = region, comuna = comuna,
        fechaEvento = fecha, responsableId = responsableId, organizacionNombre = organizacion
    )

    private val lista = listOf(
        op(1, "Feria Laboral Viña", region = "Valparaíso", comuna = "Viña del Mar", fecha = "2026-12-18", prioridad = "Alta", responsableId = 7),
        op(2, "Jornada Municipal", tipo = "Actividad municipal", region = "Región Metropolitana", fecha = "2027-01-10", organizacion = "Municipalidad de Maipú"),
        op(3, "Expo Pyme", estado = "Propuesta enviada", fecha = "2026-11-30", prioridad = "Baja"),
        op(4, "Activación sin fecha", prioridad = "Alta")
    )

    // ---------- Fechas ----------

    @Test
    fun `fechas validas e invalidas`() {
        assertTrue(Fechas.esValida("2026-02-28"))
        assertFalse(Fechas.esValida("2026-02-30"))
        assertFalse(Fechas.esValida("20-12-2026"))
        assertFalse(Fechas.esValida(null))
    }

    @Test
    fun `dias entre fechas y formato legible`() {
        assertEquals(5L, Fechas.diasEntre("2026-12-15", "2026-12-20"))
        assertEquals(-15L, Fechas.diasEntre("2026-12-15", "2026-11-30"))
        assertEquals(17L, Fechas.diasEntre("2026-12-30", "2027-01-16"))
        assertNull(Fechas.diasEntre("2026-12-15", null))
        assertEquals("20-12-2026", Fechas.legible("2026-12-20"))
        assertEquals("Sin fecha", Fechas.legible(""))
    }

    @Test
    fun `conversion con milisegundos del calendario`() {
        val millis = Fechas.aMillis("2026-12-20")!!
        assertEquals("2026-12-20", Fechas.desdeMillis(millis))
    }

    @Test
    fun `horas validas`() {
        assertTrue(Fechas.esHoraValida("09:30"))
        assertTrue(Fechas.esHoraValida("23:59"))
        assertFalse(Fechas.esHoraValida("24:00"))
        assertFalse(Fechas.esHoraValida("9:30"))
    }

    // ---------- Validaciones de evento, seguimiento y resultado ----------

    @Test
    fun `validaciones de fechas`() {
        assertNull(Validador.fechaOpcional(""))
        assertEquals("Fecha no válida (aaaa-mm-dd)", Validador.fechaOpcional("2026-13-01"))
        assertEquals("La fecha es obligatoria", Validador.fechaObligatoria(""))
        assertEquals("La fecha no puede ser futura", Validador.fechaNoFutura("2026-12-16", hoy))
        assertNull(Validador.fechaNoFutura("2026-12-15", hoy))
        assertEquals("Primero indica la fecha de inicio", Validador.rangoFechas("", "2026-12-20", "x"))
        assertEquals("Mal", Validador.rangoFechas("2026-12-20", "2026-12-19", "Mal"))
        assertNull(Validador.rangoFechas("2026-12-20", "2026-12-20", "Mal"))
        assertNull(Validador.rangoFechas("2026-12-20", "", "Mal"))
    }

    @Test
    fun `validaciones numericas y de texto`() {
        assertNull(Validador.enteroOpcional("", "El costo"))
        assertEquals("El costo debe ser un número entero (0 o más)", Validador.enteroOpcional("-5", "El costo"))
        assertEquals("El costo no puede superar 100", Validador.enteroOpcional("101", "El costo", 100))
        assertEquals("Este campo es obligatorio", Validador.enteroObligatorio("", "Asistentes"))
        assertNull(Validador.enteroObligatorio("40", "Asistentes"))
        assertEquals("Usa el formato HH:mm (ej. 09:30)", Validador.horario("9.30"))
        assertNull(Validador.horario(""))
        assertEquals("El resultado debe tener al menos 5 caracteres", Validador.textoMinimo("ok", 5, "El resultado"))
        assertEquals("El resultado es obligatorio", Validador.textoMinimo(" ", 5, "El resultado"))
    }

    // ---------- Búsqueda y filtros ----------

    private fun ids(filtro: FiltroOportunidades, usuarioId: Int? = null) = filtro.aplicar(lista, usuarioId, hoy).map { it.id }

    @Test
    fun `sin filtros muestra todas, las mas recientes primero`() {
        assertEquals(listOf(4, 3, 2, 1), ids(FiltroOportunidades()))
        assertEquals(0, FiltroOportunidades().activos)
    }

    @Test
    fun `busca por nombre, organizacion o comuna sin importar mayusculas`() {
        assertEquals(listOf(1), ids(FiltroOportunidades(texto = "viña")))
        assertEquals(listOf(2), ids(FiltroOportunidades(texto = "MAIPÚ")))
        assertEquals(listOf(3), ids(FiltroOportunidades(texto = "expo")))
    }

    @Test
    fun `filtra por estado, prioridad, tipo y region`() {
        assertEquals(listOf(3), ids(FiltroOportunidades(estado = "Propuesta enviada")))
        assertEquals(listOf(4, 1), ids(FiltroOportunidades(prioridad = "Alta")))
        assertEquals(listOf(2), ids(FiltroOportunidades(tipo = "Actividad municipal")))
        assertEquals(listOf(1), ids(FiltroOportunidades(region = "Valparaíso")))
        assertEquals(1, FiltroOportunidades(region = "Valparaíso").activos)
    }

    @Test
    fun `filtra por responsable`() {
        assertEquals(listOf(1), ids(FiltroOportunidades(soloMias = true), usuarioId = 7))
        assertEquals(emptyList<Int>(), ids(FiltroOportunidades(soloMias = true), usuarioId = null))
    }

    @Test
    fun `filtra por fecha del evento`() {
        assertEquals(listOf(1), ids(FiltroOportunidades(periodo = FiltroOportunidades.Periodo.PROXIMOS_7)))
        assertEquals(listOf(2, 1), ids(FiltroOportunidades(periodo = FiltroOportunidades.Periodo.PROXIMOS_30)))
        assertEquals(listOf(3), ids(FiltroOportunidades(periodo = FiltroOportunidades.Periodo.PASADOS)))
        assertEquals(listOf(4), ids(FiltroOportunidades(periodo = FiltroOportunidades.Periodo.SIN_FECHA)))
    }

    @Test
    fun `ordena por fecha del evento y por prioridad`() {
        assertEquals(listOf(3, 1, 2, 4), ids(FiltroOportunidades(orden = FiltroOportunidades.Orden.FECHA_EVENTO)))
        assertEquals(listOf(1, 4), ids(FiltroOportunidades(orden = FiltroOportunidades.Orden.PRIORIDAD)).take(2).sorted())
        assertEquals(3, ids(FiltroOportunidades(orden = FiltroOportunidades.Orden.PRIORIDAD)).last())
    }
}
