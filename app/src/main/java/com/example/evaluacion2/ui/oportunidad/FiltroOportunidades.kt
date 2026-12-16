package com.example.evaluacion2.ui.oportunidad

import com.example.evaluacion2.data.local.OportunidadEntity
import com.example.evaluacion2.util.Fechas

/**
 * Búsqueda y filtros de la lista de oportunidades (Caso 007D, módulo de búsqueda y filtros):
 * por nombre u organización, estado, prioridad, tipo, región, responsable y fecha del evento.
 * Es una clase de datos inmutable con la lógica separada de la pantalla, para poder probarla.
 */
data class FiltroOportunidades(
    val texto: String = "",
    val estado: String = TODOS_ESTADOS,
    val prioridad: String = TODAS,
    val tipo: String = TODOS_TIPOS,
    val region: String = TODAS_REGIONES,
    val soloMias: Boolean = false,
    val periodo: Periodo = Periodo.TODOS,
    val orden: Orden = Orden.RECIENTES
) {
    enum class Periodo(val etiqueta: String) {
        TODOS("Cualquier fecha"),
        PROXIMOS_7("Próximos 7 días"),
        PROXIMOS_30("Próximos 30 días"),
        PASADOS("Ya realizados"),
        SIN_FECHA("Sin fecha")
    }

    enum class Orden(val etiqueta: String) {
        RECIENTES("Más recientes"),
        FECHA_EVENTO("Fecha del evento"),
        PRIORIDAD("Prioridad")
    }

    // Cantidad de filtros activos (se muestra en el botón "Filtros")
    val activos: Int
        get() = listOf(
            estado != TODOS_ESTADOS, prioridad != TODAS, tipo != TODOS_TIPOS,
            region != TODAS_REGIONES, soloMias, periodo != Periodo.TODOS
        ).count { it }

    fun aplicar(lista: List<OportunidadEntity>, usuarioId: Int?, hoy: String): List<OportunidadEntity> {
        val busqueda = texto.trim().lowercase()
        val filtradas = lista.filter { op ->
            (busqueda.isEmpty() || listOfNotNull(op.nombre, op.organizacionNombre, op.comuna, op.tipo)
                .any { it.lowercase().contains(busqueda) }) &&
                    (estado == TODOS_ESTADOS || op.estado == estado) &&
                    (prioridad == TODAS || op.prioridad == prioridad) &&
                    (tipo == TODOS_TIPOS || op.tipo == tipo) &&
                    (region == TODAS_REGIONES || op.region == region) &&
                    (!soloMias || (usuarioId != null && op.responsableId == usuarioId)) &&
                    cumplePeriodo(op, hoy)
        }
        return when (orden) {
            Orden.RECIENTES -> filtradas.sortedByDescending { it.id }
            // Las que no tienen fecha quedan al final
            Orden.FECHA_EVENTO -> filtradas.sortedWith(compareBy(nullsLast()) { it.fechaEvento })
            Orden.PRIORIDAD -> filtradas.sortedBy { OportunidadOpciones.prioridades.indexOf(it.prioridad).let { i -> if (i < 0) 99 else i } }
        }
    }

    private fun cumplePeriodo(op: OportunidadEntity, hoy: String): Boolean {
        val dias = Fechas.diasEntre(hoy, op.fechaEvento)
        return when (periodo) {
            Periodo.TODOS -> true
            Periodo.PROXIMOS_7 -> dias != null && dias in 0..7
            Periodo.PROXIMOS_30 -> dias != null && dias in 0..30
            Periodo.PASADOS -> dias != null && dias < 0
            Periodo.SIN_FECHA -> dias == null
        }
    }

    companion object {
        const val TODOS_ESTADOS = "Todos los estados"
        const val TODAS = "Todas"
        const val TODOS_TIPOS = "Todos los tipos"
        const val TODAS_REGIONES = "Todas las regiones"
    }
}
