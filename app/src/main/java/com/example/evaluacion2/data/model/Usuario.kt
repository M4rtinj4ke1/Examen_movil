package com.example.evaluacion2.data.model

import com.example.evaluacion2.data.local.OportunidadEntity

/**
 * Usuario de la app (POO).
 *
 * - Clase abstracta: no se puede crear un "Usuario" genérico, siempre es uno de los 4 roles.
 * - Herencia: Administrador, Supervisor, Ejecutivo y Marketing heredan los datos comunes.
 * - Polimorfismo: cada subclase sobreescribe (override) los permisos. La UI solo pregunta
 *   usuario.puedeEditar(op) y Kotlin ejecuta la versión del rol real, sin if/when por rol en las pantallas.
 */
abstract class Usuario(
    val id: Int,
    val nombre: String,
    val correo: String,
    val area: String,
    val zona: String
) {
    abstract val rol: Rol

    // Texto que se muestra en el perfil explicando qué puede hacer el rol
    abstract fun descripcionPermisos(): String

    // Permisos por defecto (los más comunes). Las subclases los cambian según su rol
    open fun puedeVerOportunidad(oportunidad: OportunidadEntity): Boolean = true
    open fun puedeCrearOportunidad(): Boolean = true
    open fun puedeEditar(oportunidad: OportunidadEntity): Boolean = false
    open fun puedeEliminar(oportunidad: OportunidadEntity): Boolean = false
    open fun puedeAsignarResponsable(): Boolean = false
    open fun puedeGestionarOrganizaciones(): Boolean = true
    open fun puedeGestionarUsuarios(): Boolean = false

    // Qué oportunidades generan alertas para este usuario (por defecto, las que puede ver)
    open fun recibeAlertasDe(oportunidad: OportunidadEntity): Boolean = puedeVerOportunidad(oportunidad)

    // Método común que usa el permiso polimórfico de cada subclase
    fun filtrarVisibles(oportunidades: List<OportunidadEntity>): List<OportunidadEntity> =
        oportunidades.filter { puedeVerOportunidad(it) }

    // Iniciales para el avatar del menú (ej. "Elena Ejecutiva" -> "EE")
    fun iniciales(): String =
        nombre.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }

    companion object {
        // Estado que puede ver el rol Marketing
        const val ESTADO_CONFIRMADA = "Participación confirmada"

        // Fábrica: crea la subclase correcta según el rol
        fun crear(id: Int, nombre: String, correo: String, rol: Rol, area: String, zona: String): Usuario =
            when (rol) {
                Rol.ADMINISTRADOR -> Administrador(id, nombre, correo, area, zona)
                Rol.SUPERVISOR -> Supervisor(id, nombre, correo, area, zona)
                Rol.EJECUTIVO -> Ejecutivo(id, nombre, correo, area, zona)
                Rol.MARKETING -> Marketing(id, nombre, correo, area, zona)
            }
    }
}

// Administrador: control total, además gestiona usuarios y roles
class Administrador(id: Int, nombre: String, correo: String, area: String, zona: String) :
    Usuario(id, nombre, correo, area, zona) {
    override val rol = Rol.ADMINISTRADOR
    override fun descripcionPermisos() =
        "Gestiona usuarios y roles, y puede crear, editar, asignar y eliminar cualquier oportunidad."
    override fun puedeEditar(oportunidad: OportunidadEntity) = true
    override fun puedeEliminar(oportunidad: OportunidadEntity) = true
    override fun puedeAsignarResponsable() = true
    override fun puedeGestionarUsuarios() = true
}

// Supervisor comercial: revisa todo el trabajo del equipo, asigna responsables, valida o descarta
class Supervisor(id: Int, nombre: String, correo: String, area: String, zona: String) :
    Usuario(id, nombre, correo, area, zona) {
    override val rol = Rol.SUPERVISOR
    override fun descripcionPermisos() =
        "Ve todas las oportunidades del equipo, asigna responsables, cambia prioridades y puede validar, descartar o eliminar."
    override fun puedeEditar(oportunidad: OportunidadEntity) = true
    override fun puedeEliminar(oportunidad: OportunidadEntity) = true
    override fun puedeAsignarResponsable() = true
}

// Ejecutivo comercial: registra oportunidades y edita solo las suyas (o las que aún no tienen responsable)
class Ejecutivo(id: Int, nombre: String, correo: String, area: String, zona: String) :
    Usuario(id, nombre, correo, area, zona) {
    override val rol = Rol.EJECUTIVO
    override fun descripcionPermisos() =
        "Registra oportunidades, organizaciones y contactos. Solo edita las oportunidades que tiene asignadas o sin responsable."
    override fun puedeEditar(oportunidad: OportunidadEntity) =
        oportunidad.responsableId == null || oportunidad.responsableId == id

    // El ejecutivo solo recibe alertas de sus oportunidades y de las que no tienen responsable
    override fun recibeAlertasDe(oportunidad: OportunidadEntity) = puedeEditar(oportunidad)
}

// Marketing y comunicaciones: solo consulta las oportunidades confirmadas para preparar material
class Marketing(id: Int, nombre: String, correo: String, area: String, zona: String) :
    Usuario(id, nombre, correo, area, zona) {
    override val rol = Rol.MARKETING
    override fun descripcionPermisos() =
        "Consulta las oportunidades con participación confirmada para preparar materiales. No crea ni modifica registros."
    override fun puedeVerOportunidad(oportunidad: OportunidadEntity) =
        oportunidad.estado == ESTADO_CONFIRMADA
    override fun puedeCrearOportunidad() = false
    override fun puedeGestionarOrganizaciones() = false
}
