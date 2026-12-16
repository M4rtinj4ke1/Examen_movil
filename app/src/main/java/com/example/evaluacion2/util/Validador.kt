package com.example.evaluacion2.util

/**
 * Reglas de validación de los formularios de usuario.
 * Están separadas de la UI (y de Android) para poder reutilizarlas en varios ViewModels
 * y probarlas con pruebas unitarias simples.
 * Cada función devuelve el mensaje de error, o null si el valor es válido.
 */
object Validador {

    // Mismas reglas que el microservicio (Bean Validation), para avisar antes de enviar
    private val REGEX_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MENSAJE_CLAVE = "Mínimo 8 caracteres, con una mayúscula y un número"

    fun nombre(valor: String): String? = when {
        valor.isBlank() -> "El nombre es obligatorio"
        valor.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
        valor.trim().length > 80 -> "El nombre no puede superar 80 caracteres"
        else -> null
    }

    fun correo(valor: String): String? = when {
        valor.isBlank() -> "El correo es obligatorio"
        !REGEX_CORREO.matches(valor.trim()) -> "El correo no es válido"
        else -> null
    }

    // Para el login solo se exige que no esté vacía (la regla completa es al crearla)
    fun claveIngresada(valor: String): String? =
        if (valor.isBlank()) "La contraseña es obligatoria" else null

    fun claveNueva(valor: String): String? = when {
        valor.isBlank() -> "La contraseña es obligatoria"
        valor.length < 8 || valor.none { it.isUpperCase() } || valor.none { it.isDigit() } -> MENSAJE_CLAVE
        else -> null
    }

    fun confirmacion(clave: String, confirmacion: String): String? = when {
        confirmacion.isBlank() -> "Repite la contraseña"
        clave != confirmacion -> "Las contraseñas no coinciden"
        else -> null
    }

    fun obligatorio(valor: String, mensaje: String): String? =
        if (valor.isBlank()) mensaje else null

    fun codigo(valor: String): String? = when {
        valor.isBlank() -> "El código es obligatorio"
        !Regex("^\\d{6}$").matches(valor.trim()) -> "El código tiene 6 dígitos"
        else -> null
    }

    // ---------- Campos de evento, seguimiento y resultado ----------

    // Fecha opcional: si viene, debe tener formato aaaa-mm-dd y existir
    fun fechaOpcional(valor: String): String? = when {
        valor.isBlank() -> null
        !Fechas.esValida(valor.trim()) -> "Fecha no válida (aaaa-mm-dd)"
        else -> null
    }

    fun fechaObligatoria(valor: String, mensaje: String = "La fecha es obligatoria"): String? =
        if (valor.isBlank()) mensaje else fechaOpcional(valor)

    // La fecha no puede ser posterior a hoy (para acciones ya realizadas)
    fun fechaNoFutura(valor: String, hoy: String): String? =
        fechaObligatoria(valor) ?: if ((Fechas.diasEntre(hoy, valor.trim()) ?: 0) > 0) "La fecha no puede ser futura" else null

    // La fecha final debe ser igual o posterior a la inicial
    fun rangoFechas(inicio: String, fin: String, mensaje: String): String? = when {
        fin.isBlank() -> null
        fechaOpcional(fin) != null -> fechaOpcional(fin)
        inicio.isBlank() -> "Primero indica la fecha de inicio"
        (Fechas.diasEntre(inicio.trim(), fin.trim()) ?: 0) < 0 -> mensaje
        else -> null
    }

    fun horario(valor: String): String? = when {
        valor.isBlank() -> null
        !Fechas.esHoraValida(valor.trim()) -> "Usa el formato HH:mm (ej. 09:30)"
        else -> null
    }

    // Número entero opcional entre 0 y un máximo
    fun enteroOpcional(valor: String, campo: String, maximo: Int = 1_000_000): String? =
        if (valor.isBlank()) null else enteroObligatorio(valor, campo, maximo)

    fun enteroObligatorio(valor: String, campo: String, maximo: Int = 1_000_000): String? {
        if (valor.isBlank()) return "Este campo es obligatorio"
        val numero = valor.trim().toIntOrNull()
        return when {
            numero == null || numero < 0 -> "$campo debe ser un número entero (0 o más)"
            numero > maximo -> "$campo no puede superar $maximo"
            else -> null
        }
    }

    fun textoMinimo(valor: String, minimo: Int, campo: String): String? = when {
        valor.isBlank() -> "$campo es obligatorio"
        valor.trim().length < minimo -> "$campo debe tener al menos $minimo caracteres"
        else -> null
    }

    // Nivel de seguridad de la contraseña (0 a 4), para la barra animada del registro
    fun fortaleza(clave: String): Int = listOf(
        clave.length >= 8,
        clave.any { it.isUpperCase() },
        clave.any { it.isDigit() },
        clave.any { !it.isLetterOrDigit() }
    ).count { it }
}
