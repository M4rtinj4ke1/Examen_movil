package com.example.evaluacion2.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Utilidades de fechas. La app guarda las fechas como texto "yyyy-MM-dd" (igual que el microservicio).
 * Se usa SimpleDateFormat porque funciona desde Android 7 (minSdk 24); java.time requiere Android 8.
 * Los cálculos se hacen en UTC para que el cambio de horario no altere los días.
 */
object Fechas {

    private const val FORMATO = "yyyy-MM-dd"
    private val REGEX_FECHA = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val REGEX_HORA = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    private const val MILIS_POR_DIA = 86_400_000L

    private fun formatoUtc() = SimpleDateFormat(FORMATO, Locale.US).apply {
        isLenient = false // rechaza fechas como 2026-02-30
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun esValida(texto: String?): Boolean =
        texto != null && REGEX_FECHA.matches(texto) &&
                runCatching { formatoUtc().parse(texto) }.getOrNull() != null

    fun esHoraValida(texto: String?): Boolean = texto != null && REGEX_HORA.matches(texto)

    // Fecha de hoy según el reloj del teléfono
    fun hoy(): String = SimpleDateFormat(FORMATO, Locale.US).format(Date())

    // El DatePicker de Material 3 entrega la fecha elegida en milisegundos UTC
    fun desdeMillis(millis: Long): String = formatoUtc().format(Date(millis))

    fun aMillis(texto: String?): Long? =
        if (esValida(texto)) formatoUtc().parse(texto!!)?.time else null

    /** Días desde [desde] hasta [hasta] (negativo si [hasta] es anterior). null si alguna fecha no es válida. */
    fun diasEntre(desde: String?, hasta: String?): Long? {
        val a = aMillis(desde) ?: return null
        val b = aMillis(hasta) ?: return null
        return (b - a) / MILIS_POR_DIA
    }

    // "2026-12-20" -> "20-12-2026" (formato chileno para mostrar en pantalla)
    fun legible(texto: String?): String =
        if (esValida(texto)) texto!!.split("-").reversed().joinToString("-") else "Sin fecha"
}
