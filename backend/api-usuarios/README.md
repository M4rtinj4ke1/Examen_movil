# api-usuarios

Microservicio REST en **Spring Boot** para usuarios, roles y autenticación de la app móvil *Radar Corporativo* (DSY1105, Caso 007D).

## Tecnologías
- Java 21 · Spring Boot · Spring Web MVC · Spring Data JPA (Hibernate) · Bean Validation · Lombok
- Cifrado de contraseñas con **BCrypt** (`spring-security-crypto`)
- Base de datos: **MySQL** (perfil por defecto) o **H2** en archivo (perfil `h2`)

## Estructura
```
controller/   AuthController (login, registro, recuperación) · UsuarioController (CRUD y roles)
service/      UsuarioService        → reglas de negocio y permisos por rol
repository/   UsuarioRepository     → JpaRepository
model/        Usuario (entidad JPA, tabla "usuarios") · Rol (enum)
dto/          Dtos                  → records de entrada y salida con validaciones (@NotBlank, @Email, @Pattern)
exception/    ApiException (abstracta) y sus subclases por código HTTP + GlobalExceptionHandler
config/       SeguridadConfig (BCrypt) · DatosIniciales (un usuario de prueba por rol)
```

## Roles
`ADMINISTRADOR`, `SUPERVISOR`, `EJECUTIVO`, `MARKETING`. Toda cuenta registrada parte como `EJECUTIVO`, y solo un administrador puede cambiar su rol.

Usuarios de prueba que se crean solos (contraseña `Demo1234`): `admin@agencia.cl`, `supervisor@agencia.cl`, `ejecutivo@agencia.cl`, `marketing@agencia.cl`.

## Endpoints – base `http://localhost:8081`

| Método | Endpoint | Respuesta |
|---|---|---|
| POST | `/api/auth/login` | 200 + usuario · 401 credenciales incorrectas · 403 cuenta desactivada |
| POST | `/api/auth/registro` | 201 + usuario · 400 validación · 409 correo duplicado |
| POST | `/api/auth/recuperar` | 200 + `codigoDemo` (simula el correo) · 404 correo inexistente |
| POST | `/api/auth/restablecer` | 200 · 401 código incorrecto o vencido (vence a los 15 minutos) |
| GET | `/api/usuarios?rol=EJECUTIVO` | 200 + lista (filtro opcional) |
| GET | `/api/usuarios/{id}` | 200 o 404 |
| PUT | `/api/usuarios/{id}` | Perfil (propio o administrador) · 200 / 403 |
| PUT | `/api/usuarios/{id}/clave` | Contraseña (solo la propia, pide la actual) · 200 / 401 / 403 |
| PUT | `/api/usuarios/{id}/rol` | Solo ADMINISTRADOR · 200 / 403 |
| PUT | `/api/usuarios/{id}/estado` | Activa o desactiva una cuenta (solo ADMINISTRADOR) · 200 / 403 |
| DELETE | `/api/usuarios/{id}` | Solo ADMINISTRADOR · 204 / 403 / 404 |

Las rutas `PUT` y `DELETE` de `/api/usuarios` requieren el encabezado `X-Usuario-Id` con el id de quien hace la petición.

Formato de error (igual en todos los endpoints):
```json
{ "status": 400, "mensaje": "Hay campos con errores", "errores": { "correo": "El correo no es válido" } }
```

Ejemplo de registro:
```json
{ "nombre": "Elena Ejecutiva", "correo": "elena@agencia.cl", "clave": "Demo1234", "area": "Comercial", "zona": "Valparaíso" }
```

## Cómo ejecutar
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"   # o cualquier JDK 21+

# Opción A: H2 (no requiere instalar nada; datos en ./data)
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"

# Opción B: MySQL (XAMPP encendido en el puerto 3306; la BD usuarios_db se crea sola)
.\mvnw.cmd spring-boot:run
```
El servidor escucha en `0.0.0.0:8081`, así que el emulador Android lo alcanza en `http://10.0.2.2:8081/`.

## Pruebas
```powershell
.\mvnw.cmd test
```
- `UsuarioServiceTest`: pruebas unitarias del servicio con JUnit 5 y Mockito (el repositorio se simula).
- `UsuariosApplicationTests`: levanta el contexto con H2 en memoria y verifica que se crean los 4 usuarios de prueba.

## Integrantes
- Martin Jaque
- Liza Micele
