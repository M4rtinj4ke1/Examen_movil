package cl.duoc.usuarios.model;

/**
 * Los 4 perfiles de la app (definidos a partir del Caso 007D).
 * Se guardan en la BD como texto (EnumType.STRING) para que sean legibles.
 */
public enum Rol {
    ADMINISTRADOR,  // gestiona usuarios y roles
    SUPERVISOR,     // supervisor comercial: asigna responsables, valida o descarta
    EJECUTIVO,      // ejecutivo comercial: registra y gestiona sus oportunidades
    MARKETING       // marketing y comunicaciones: consulta oportunidades confirmadas
}
