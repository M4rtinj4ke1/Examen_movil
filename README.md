# Radar Corporativo

App móvil Android (Kotlin + Jetpack Compose) para identificar, registrar, priorizar y dar seguimiento a oportunidades de activación corporativa: eventos, ferias, organizaciones, contactos y resultados.

Proyecto de **DSY1105 – Desarrollo de Aplicaciones Móviles**, Evaluación Final Transversal (Caso 007D: *Gestión móvil de oportunidades y activaciones corporativas*).

## Integrantes

- Martin Jaque
- Liza Micele

## Repositorios

El proyecto está en **2 repositorios**:

| Repositorio | Contenido |
|---|---|
| https://github.com/M4rtinj4ke1/Examen_movil (este repo) | App móvil (`app/`) y microservicio de usuarios en [`backend/api-usuarios`](backend/api-usuarios) (Spring Boot, puerto 8081) |
| https://github.com/lizatamara/api-oportunidades | Microservicio de oportunidades (Spring Boot, puerto 8080) |

## Roles de usuario

Los roles salen del Caso 007D. Los permisos se implementan con **herencia y polimorfismo**: `Usuario` es una clase abstracta y cada rol es una subclase que sobreescribe sus permisos (`data/model/Usuario.kt`).

| Rol | Permisos |
|---|---|
| **Administrador** | Gestiona usuarios (cambia roles, activa o desactiva cuentas) y tiene control total sobre las oportunidades |
| **Supervisor comercial** | Ve todas las oportunidades, asigna responsables, cambia prioridades, valida, descarta o elimina |
| **Ejecutivo comercial** | Registra oportunidades, organizaciones y contactos. Solo edita las oportunidades que tiene asignadas o que no tienen responsable |
| **Marketing y comunicaciones** | Solo consulta las oportunidades con *Participación confirmada*. No crea ni modifica registros |

Cuentas de prueba (todas con la contraseña `Demo1234`): `admin@agencia.cl`, `supervisor@agencia.cl`, `ejecutivo@agencia.cl`, `marketing@agencia.cl`. Todos los datos son ficticios.

## Funcionalidades

- **Cuenta de usuario** (microservicio api-usuarios):
  - Inicio de sesión
  - Registro (toda cuenta nueva parte como Ejecutivo)
  - Recuperación de contraseña con un código de 6 dígitos que vence en 15 minutos
  - Modificación del perfil y de la contraseña
- **Sesión persistente** en Room: la sesión se mantiene al cerrar la app y se cierra desde el menú.
- **Menú según el rol**: cada usuario ve solo las opciones que le permite su rol.
- **Usuarios y roles** (solo Administrador): cambiar el rol y activar o desactivar cuentas.
- **Oportunidades y eventos**:
  - CRUD completo sincronizado con el microservicio api-oportunidades, con respaldo local en Room
  - Datos del evento: fecha de inicio y término (calendario Material 3), horario, región y comuna, organización responsable, público objetivo y esperado, condiciones y costo referencial ficticio
  - Responsable interno asignado a cada oportunidad
  - Fecha de detección y de última actualización
- **Búsqueda y filtros**:
  - Búsqueda por nombre, organización o comuna
  - Filtros por estado, prioridad, tipo, región, fecha del evento (próximos 7 o 30 días, realizados, sin fecha) y "solo asignadas a mí"
  - Orden por más recientes, fecha del evento o prioridad
- **Seguimiento e historial**:
  - Registro de acciones (llamada, reunión, envío de propuesta, etc.) con resultado y próxima acción programada
  - Los cambios de estado quedan registrados solos en el historial de cada oportunidad
- **Alertas y recordatorios internos**:
  - Eventos en los próximos 14 días, seguimientos atrasados o próximos, propuestas sin respuesta, oportunidades sin contacto e información incompleta
  - Contador de alertas urgentes en el menú
  - Indicadores generales: total, activas, confirmadas, tasa de confirmación y cantidad por estado
- **Resultado de la activación**: asistentes, contactos generados, interesados, inscripciones, evaluación de 1 a 5 estrellas y aprendizajes. Al guardarlo, la oportunidad pasa a "Activación realizada" o "Activación cancelada"
- **Organizaciones y contactos**: CRUD con Room, selección de región y comuna, validación de correo y teléfono.
- **Feriados de Chile**: consumo de una API externa con Retrofit, con el filtro "Próximos / Todo el año".
- **Recursos nativos**: cámara (foto de evidencia) y GPS (coordenadas del lugar de la oportunidad).
- **Formularios validados** campo por campo, con ícono, color y mensaje de error. La validación está en los ViewModels y en `util/Validador.kt`, no en la UI.
- **Animaciones**:
  - Transiciones entre pantallas
  - Logo animado en el inicio y en el login
  - Tarjetas del menú que entran en cascada
  - Barra de seguridad de la contraseña
  - Indicadores de carga en los botones
  - Colores de prioridad
  - Pasos deslizantes en la recuperación de contraseña
  - Panel de filtros que se despliega, tarjetas que se reordenan al filtrar (`animateItem`)
  - Pestañas del detalle con fundido, alertas urgentes que "laten" y estrellas que rebotan

## Arquitectura

**MVVM**: pantallas Compose (`ui`) → ViewModel (`StateFlow`) → Repository → Retrofit (`data/remote`) y Room (`data/local`).

```
backend/api-usuarios/ Microservicio de usuarios (Spring Boot): roles, login, registro, recuperación y perfil
data/model/       Usuario (abstracta) + Administrador, Supervisor, Ejecutivo, Marketing · Rol
                  Alerta (sealed class) + EventoProximo, SeguimientoAtrasado, SeguimientoProximo, PropuestaSinRespuesta, SinContacto, InformacionIncompleta
data/local/       Room: entidades, DAOs, AppDatabase (versión 5, con migraciones) y SesionEntity
data/remote/      Retrofit: OportunidadApiService, UsuarioApiService (microservicios) y FeriadoApiService (API externa)
                  ApiException / SinConexionException: errores específicos de red
data/repository/  Lógica de acceso a datos (API + Room)
ui/               Pantallas Compose + ViewModel + UiState por módulo
ui/sesion/        SesionViewModel (estado de sesión: Cargando / SinSesion / Activa) y pantalla de inicio
ui/components/    Componentes reutilizables (CampoTexto, SelectorOpciones, foto, ubicación)
util/             Validador (reglas de validación), Fechas (formato y cálculo de días) y GeneradorAlertas (alertas e indicadores)
ui/seguimiento/   Historial: SeguimientoViewModel, ResultadoViewModel y sus formularios
ui/alertas/       AlertasViewModel y pantalla de alertas e indicadores
```

**Almacenamiento local y externo:**

- **Externo (MySQL de los microservicios)**: los datos compartidos por todo el equipo, que son las cuentas, los roles y las oportunidades.
- **Local (Room)**:
  - La sesión activa.
  - Una copia de las oportunidades, para consultarlas con conexión inestable.
  - El historial de seguimientos y los resultados de activación: son registros de trabajo del ejecutivo en terreno y deben estar disponibles sin conexión.
  - Las organizaciones, los contactos y las regiones o comunas.

## Endpoints utilizados

### Microservicio api-usuarios (Spring Boot + JPA) – `http://10.0.2.2:8081/`

| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Inicia sesión (401 si las credenciales son incorrectas, 403 si la cuenta está desactivada) |
| POST | `/api/auth/registro` | Crea una cuenta con rol Ejecutivo (201; 409 si el correo ya existe) |
| POST | `/api/auth/recuperar` | Genera un código de recuperación (simula el envío del correo) |
| POST | `/api/auth/restablecer` | Cambia la contraseña con el código |
| GET | `/api/usuarios?rol=` | Lista los usuarios, con un filtro opcional por rol |
| GET | `/api/usuarios/{id}` | Obtiene un usuario |
| PUT | `/api/usuarios/{id}` | Modifica el perfil (el propio usuario o un administrador) |
| PUT | `/api/usuarios/{id}/clave` | Cambia la contraseña (solo el propio usuario) |
| PUT | `/api/usuarios/{id}/rol` | Cambia el rol (solo Administrador) |
| PUT | `/api/usuarios/{id}/estado` | Activa o desactiva una cuenta (solo Administrador) |
| DELETE | `/api/usuarios/{id}` | Elimina un usuario (solo Administrador) |

Las operaciones protegidas envían el encabezado `X-Usuario-Id`, y el servidor valida el rol de quien hace la petición.

### Microservicio api-oportunidades (Spring Boot + JPA) – `http://10.0.2.2:8080/`

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/oportunidades` | Lista todas las oportunidades (más nuevas primero) |
| GET | `/api/oportunidades/{id}` | Obtiene una oportunidad por id |
| POST | `/api/oportunidades` | Crea una oportunidad (201 Created) |
| PUT | `/api/oportunidades/{id}` | Actualiza una oportunidad, incluidos el responsable y los datos del evento |
| DELETE | `/api/oportunidades/{id}` | Elimina una oportunidad (204 No Content) |

### API externa – `https://api.boostr.cl/`

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/holidays.json` | Feriados de Chile del año (fecha, nombre, tipo, irrenunciable) |

## Pasos para ejecutar

### 1. Microservicios (los dos deben estar encendidos)
1. `api-usuarios` viene en este repo (`backend/api-usuarios`). `api-oportunidades` se clona aparte:
   ```powershell
   git clone https://github.com/lizatamara/api-oportunidades.git
   ```
2. Usar Java 21 o superior (por ejemplo, el JBR de Android Studio):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   ```
3. En **una terminal por microservicio**, entrar a su carpeta (`backend\api-usuarios` y `api-oportunidades`) y levantar el servicio:
   - Con **H2** (no requiere instalar nada):
     ```powershell
     .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
     ```
   - Con **MySQL** (XAMPP encendido en el puerto 3306):
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```
4. Verificar en el navegador: `http://localhost:8081/api/usuarios` y `http://localhost:8080/api/oportunidades`.

### 2. App móvil
1. Abrir este proyecto en Android Studio y sincronizar Gradle. En el laboratorio de Duoc, si Gradle no descarga dependencias, reemplazar `settings.gradle.kts` por el contenido de `docs/settings-laboratorio.gradle.kts.txt` (usa los espejos de aliyun).
2. Ejecutar en un **emulador** (la app usa `10.0.2.2` para llegar al `localhost` del PC).
   Para un teléfono físico, cambiar `BASE_URL` y `USUARIOS_URL` en `RetrofitClient.kt` por la IP local del PC.
3. Iniciar sesión con una de las cuentas de prueba, o crear una cuenta nueva.

> `targetSdk = 36`: Android 17 (API 37) bloquea por defecto el acceso a la red local sin el permiso `ACCESS_LOCAL_NETWORK`.

## Levantar todo en un PC del laboratorio (Duoc)

Los proyectos se clonan en el **Escritorio** (`C:\Users\<usuario>\Desktop`). Los comandos usan `$env:USERPROFILE\Desktop`, así que sirven para cualquier usuario.

### 1. Clonar los 2 repositorios (PowerShell)
```powershell
cd "$env:USERPROFILE\Desktop"
git clone https://github.com/M4rtinj4ke1/Examen_movil.git
git clone https://github.com/lizatamara/api-oportunidades.git
```

### 2. Revisar Java 21+ (el de Android Studio)
```powershell
Test-Path "C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
```
Si responde `True`, usar esa ruta en los pasos siguientes. Si responde `False`, abrir Android Studio → **File → Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** y copiar la ruta que aparece ahí.

### 3. Terminal 1: microservicio de usuarios (puerto 8081)
```powershell
cd "$env:USERPROFILE\Desktop\Examen_movil\backend\api-usuarios"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```
Esperar a que aparezca `Started UsuariosApplication` y **dejar la ventana abierta**.

### 4. Terminal 2: microservicio de oportunidades (puerto 8080)
```powershell
cd "$env:USERPROFILE\Desktop\api-oportunidades"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```
Esperar a que aparezca `Started OportunidadesApplication` y **dejar la ventana abierta**.

### 5. Comprobar en el navegador
- `http://localhost:8081/api/usuarios`: 4 usuarios de prueba
- `http://localhost:8080/api/oportunidades`: lista (puede estar vacía)

### 6. App en Android Studio
1. **File → Open** → `Desktop\Examen_movil`.
2. Si Gradle no logra descargar dependencias en la red del laboratorio, copiar el contenido de `docs\settings-laboratorio.gradle.kts.txt` dentro de `settings.gradle.kts` (usa los espejos de aliyun) y sincronizar de nuevo.
3. Encender un emulador y ejecutar ▶ **Run**.
4. Iniciar sesión con `admin@agencia.cl` / `Demo1234`.

> La primera vez en un PC nuevo, Maven y Gradle tardan varios minutos en descargar las dependencias. Para detener un microservicio: **Ctrl + C** en su ventana.

## Pruebas unitarias

- Herramientas: **JUnit 4**, **MockK** y **kotlinx-coroutines-test**.
- Ubicación: `app/src/test/java/com/example/evaluacion2/`
- Se mockean los `ApiService` (Retrofit) y los `DAO` (Room), así que las pruebas no dependen de la red ni de la base de datos.
- Qué se prueba:
  - Validaciones, fechas, búsqueda y filtros (`ValidadorTest`, `FechasYFiltrosTest`)
  - Alertas e indicadores (`GeneradorAlertasTest`)
  - Seguimiento, resultado de activación y alertas por rol (`SeguimientoYResultadoTest`)
  - Permisos polimórficos de cada rol (`UsuarioPolimorfismoTest`)
  - Repositorios, incluida la conversión de errores HTTP en excepciones (`UsuarioRepositoryTest`, `OportunidadRepositoryTest`, etc.)
  - Todos los ViewModels: login, registro, recuperación, perfil, usuarios, sesión, oportunidades con permisos por rol, organizaciones, contactos y feriados
- Los microservicios tienen sus propias pruebas con JUnit 5 y Mockito (`UsuarioServiceTest`, `OportunidadServiceTest`).

```powershell
.\gradlew testDebugUnitTest                   # ejecutar pruebas
.\gradlew createDebugUnitTestCoverageReport   # reporte: app/build/reports/coverage/test/debug/index.html
```

## APK firmado

- APK: [`apk/Evaluacion2-release.apk`](apk/Evaluacion2-release.apk)
- Llave: [`keystore/evaluacion2.jks`](keystore/evaluacion2.jks) (alias `evaluacion2`, RSA 2048, validez 10.000 días)
- Configuración: `signingConfigs` en `app/build.gradle.kts`, que lee `keystore.properties`

Cómo se generó:
```powershell
keytool -genkeypair -v -keystore keystore\evaluacion2.jks -alias evaluacion2 -keyalg RSA -keysize 2048 -validity 10000
.\gradlew assembleRelease
apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
```

![APK firmado](docs/apk-firmado.png)

Firmarlo de forma manual desde Android Studio:

1. **Build → Generate Signed App Bundle or APK… → APK → Next**
2. **Key store path → Choose existing…** → `keystore/evaluacion2.jks`
3. Datos de la llave (los mismos de `keystore.properties`):

| Campo | Valor |
|---|---|
| Key store password | `Duoc2026Movil` |
| Key alias | `evaluacion2` |
| Key password | `Duoc2026Movil` |

4. **Next → release → Create**. El APK queda en `app/release/app-release.apk`.

> Proyecto académico: el `.jks` y `keystore.properties` se incluyen porque lo exige la evaluación. En un proyecto real no se suben al repositorio.

## Planificación y trabajo colaborativo

- Trello: https://trello.com/invite/b/6aa9b125e035f77e79c4f9ad/ATTI4ceaa2ef355991dccf825eee48be43920FFE88AF/evparcial2

![Tablero de Trello](docs/trello.png)

Commits por integrante:
- App: https://github.com/M4rtinj4ke1/Examen_movil/graphs/contributors
- api-oportunidades: https://github.com/lizatamara/api-oportunidades/graphs/contributors

| Integrante | Aportes principales |
|---|---|
| Martin Jaque | Login y roles (herencia y polimorfismo), registro, recuperación y perfil · microservicio `api-usuarios` · datos del evento, seguimiento, historial, alertas y resultado de activación · identidad visual · pruebas unitarias · APK firmado y README |
| Liza Micele | Microservicio `api-oportunidades` (CRUD inicial) · conexión de la app con el microservicio vía Retrofit · CRUD de organizaciones y contactos · filtros y eliminación de oportunidades · pruebas de interfaz gráfica (Compose UI Test) |
