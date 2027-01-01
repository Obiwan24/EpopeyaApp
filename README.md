<div align="center">

<img src="mobile/composeApp/src/commonMain/composeResources/drawable/logo.jpeg" alt="EpopeyaApp Logo" width="110" />

# EpopeyaApp

### Gestión integral de equipos de pádel en liga · **Zero-Login** & **Offline-First**

[![Java](https://img.shields.io/badge/Backend-Java%2017%20%2B%20Spring%20Boot%204-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](backend/pom.xml)
[![Kotlin Multiplatform](https://img.shields.io/badge/Mobile-Kotlin%20Multiplatform-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](mobile/composeApp/build.gradle.kts)
[![Compose Multiplatform](https://img.shields.io/badge/UI-Compose%20Multiplatform%20(Android%20%2B%20iOS)-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/App.kt)
[![Architecture](https://img.shields.io/badge/Arquitectura-Zero--Login%20%7C%20Offline--First-C5A059?style=for-the-badge)](#arquitectura-offline-first-y-zero-login)

</div>

---

## 🎯 ¿Qué problema resuelve?

Organizar un equipo amateur o federado de pádel durante una liga suele convertirse en un caos semanal repartido entre grupos de WhatsApp, notas sueltas y hojas de cálculo:

| Problema habitual en la liga | Cómo lo resuelve **EpopeyaApp** |
| :--- | :--- |
| **Mensajes infinitos para saber quién puede jugar** | Encuesta de **Disponibilidad** por jornada: cada jugador marca *Sí / No* y el capitán ve al instante quién falta por contestar. |
| **Debates eternos para cuadrar fecha como visitante** | Módulo de **Votos de Fecha**: el capitán carga las opciones del rival y el equipo vota las que mejor le encajan hasta fijar la ganadora. |
| **Dudas de última hora sobre quién está convocado** | Flujo de **Convocatoria en 2 pasos**: el capitán asigna las 3 parejas y cada jugador confirma su asistencia para aparecer en el acta oficial de la jornada. |
| **Pérdida de cobertura en clubes o pistas indoor** | Diseño **Offline-First**: cualquier acción (votar, confirmar, apuntar resultados) funciona sin red, guarda en local y avisa con un mensaje emergente hasta sincronizarse automáticamente. |
| **Fricción de registros, contraseñas y datos sensibles** | Sistema **Zero-Login**: el capitán crea al jugador (solo nombre, apellidos, fecha de nacimiento y posición) y le pasa un código único (ej. `EPOP-7K4M`). Sin contraseñas, emails ni datos sensibles y personales. |
| **Jornadas aplazadas por lluvia difíciles de seguir** | **Calendario por temporada** con 3 bloques claros: incidencias activas (lluvia/aplazamientos), jornadas futuras y jornadas finalizadas con su marcador global. |

---

## ⚙️ ¿Cómo funciona la aplicación?

### 1. Acceso Zero-Login (Entrega personalizada al cliente)

La aplicación se entrega preconfigurada para el equipo del cliente (`app.cliente.nombre-equipo`, sin pantallas de creación de equipos):

```mermaid
flowchart LR
    A[Entrega de la App al Equipo] --> B{¿Primer usuario\nen abrirla?}
    B -- "Sí (Equipo sin inicializar)" --> C[Introduce sus datos de jugador]
    C --> D[Recibe automáticamente rol CAPITAN + Código]
    D --> E[Crea al resto de jugadores y comparte sus códigos]
    B -- "No (Ya hay Capitán)" --> G[Jugador introduce su código ej. EPOP-7K4M]
    E --> G
    G --> H[Descarga snapshot y guarda sesión permanente]
    H --> I[Acceso directo al Menú Principal]
    I -. "En Mi Perfil (Capitán)" .-> J[Ceder Capitanía a otro jugador]
    J -. "Ex-capitán pasa a JUGADOR\ny elegido hereda rol CAPITAN" .-> I
```

- **Capitán (`CAPITAN`)**: asignado automáticamente al primero que estrena la aplicación. Gestiona la plantilla, crea jornadas y calendarios, registra incidencias, asigna convocatorias, cierra votaciones, introduce resultados y puede **ceder la capitanía** en cualquier momento desde **Mi Perfil** a otro jugador creado (pasando entonces a rol `JUGADOR` mientras el elegido hereda todos los permisos de `CAPITAN`).
- **Jugador (`JUGADOR`)**: consulta el calendario y actas, responde disponibilidad, vota fechas como visitante, confirma/anula su convocatoria y consulta estadísticas y su perfil.

---

### 2. Ciclo de vida de una Jornada

```mermaid
flowchart TD
    J1["1. Calendario de Temporada\n(Fechas previstas o rango)"] --> J2["2. Encuesta de Disponibilidad\n(¿Quién puede jugar?)"]
    J2 --> J3{"¿Jugamos como\nvisitante?"}
    J3 -- Sí --> J4["3. Votos de Fecha\n(Votación y fecha ganadora)"]
    J3 -- No --> J5
    J4 --> J5["4. Convocatoria\n(3 partidos · 2 jugadores por partido)"]
    J5 --> J6["5. Confirmación individual\n(Confirmar / Borrarme)"]
    J6 --> J7["6. Acta en Jornadas\n(Parejas confirmadas, rivales y marcadores)"]
    J7 --> J8["7. Estadísticas automáticas\n(Partidos, sets, juegos, disponibilidad)"]
```

---

### 3. Pantallas y Módulos

| Módulo | Pantalla en App | Funcionalidades principales |
| :--- | :--- | :--- |
| **Calendario** | [`CalendarioScreen.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/CalendarioScreen.kt) | Vista por temporada (`2026/2027`, etc.) con filtros y bloques por estado: **Pendientes con incidencias** (lluvia, pistas inundadas, aplazamientos), **Futuras pendientes** y **Finalizadas** (con marcador global `2 - 1` y sets). |
| **Jornadas** | [`JornadasScreen.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/JornadasScreen.kt) | Diseño adaptativo (maestro-detalle en tablet/iPad y tarjetas desplegables en móvil) con los 3 partidos, parejas confirmadas, rivales, resultados y marcado de *No Presentado (N.P.)*. |
| **Convocatoria** | [`ConvocatoriaScreen.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/ConvocatoriaScreen.kt) | Creación de jornada con sus 3 partidos, asignación o sustitución de jugadores por puesto y botón para que cada convocado **confirme o se borre**. |
| **Disponibilidad** | [`DisponibilidadScreen.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/DisponibilidadScreen.kt) | Consulta previa por jornada (*Sí puedo* / *No puedo*), estado de toda la plantilla y cierre/reapertura de encuesta por el capitán. |
| **Votos Fecha** | [`EleccionesFechaScreen.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/EleccionesFechaScreen.kt) | Votación múltiple de fechas propuestas por el club rival cuando se juega fuera de casa, barra de progreso de votos y fijado automático de fecha ganadora. |
| **Jugadores** | [`JugadoresScreen.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/JugadoresScreen.kt) | Plantilla con **edad calculada automáticamente** desde la fecha de nacimiento, posición (`Drive`, `Revés`, `Ambos`) y copia rápida del código de acceso para el capitán. |
| **Estadísticas** | [`EstadisticasYPerfilScreens.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/EstadisticasYPerfilScreens.kt) | Ranking interno calculado de forma determinista: veces disponible, veces convocado, partidos ganados/perdidos, porcentaje de victorias, sets y juegos ganados. |
| **Clasificación & Perfil** | [`EstadisticasYPerfilScreens.kt`](mobile/composeApp/src/commonMain/kotlin/com/epopeya/padel/ui/screens/EstadisticasYPerfilScreens.kt) | Enlace directo a la clasificación oficial de la liga, edición de datos personales, **cesión de capitanía a otro jugador**, copia del código propio, configuración de URL del servidor y estado de cola offline. |

---

## 🏗️ Arquitectura Offline-First y Zero-Login

```mermaid
sequenceDiagram
    participant UI as Compose UI (Android / iOS)
    participant Engine as LocalTeamEngine + Persistencia Local
    participant Net as NetworkMonitor
    participant API as Backend Java (/api/v1/sync)

    UI->>Engine: Ejecuta acción (ej. votar fecha / confirmar convocatoria)
    Engine->>Engine: Aplica cambio local inmediato y guarda en cola Outbox
    Engine->>Net: ¿Hay conexión a red?
    alt Sin red o fallo al contactar servidor
        Engine-->>UI: Muestra aviso emergente ("Sin conexión a red...")
        Note over Engine,API: El cambio queda en cola y se reintenta al recuperar cobertura
    else Con conexión
        Engine->>API: POST /api/v1/sync/push (cabecera X-Access-Code + UUIDs)
        API-->>Engine: Confirma mutaciones idempotentes + devuelve Snapshot actualizado
        Engine-->>UI: Estado reconciliado ("En línea")
    end
```

### Pilares técnicos
- **Identificadores `UUID` en cliente y servidor**: permiten crear jugadores, jornadas, partidos, convocatorias y votos sin cobertura sin colisiones al sincronizar.
- **Idempotencia en Backend**: la tabla `mutaciones_procesadas` ([`MutacionProcesada.java`](backend/src/main/java/com/example/epopeyaap/model/entity/MutacionProcesada.java)) garantiza que un reintento por corte de red nunca duplique votos, jugadores ni resultados.
- **Aislamiento multi-equipo desde el día 1**: todas las entidades pertenecen a un `Equipo`, dejando el terreno preparado para escalar a ligas completas.

---

## 📂 Estructura del Monorepo

```text
EpopeyaApp/
├── backend/                               # Servidor API REST (Java 17 + Spring Boot 4 + Maven)
│   ├── Dockerfile                         # Build multi-stage para despliegue (Render / Railway)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/example/epopeyaap/
│       │   ├── config/                    # AccessCodeInterceptor, AccessContext, CORS
│       │   ├── controller/                # Health, Onboarding y SyncController
│       │   ├── dto/                       # Contratos JSON de Onboarding y Sync (push/snapshot)
│       │   ├── enums/                     # Rol, Posicion, EstadoJornada, EstadoPartido, TipoMutacion
│       │   ├── model/entity/              # Equipo, Jugador, Jornada, Partido, Convocatoria, etc.
│       │   ├── repository/                # Spring Data JPA Repositories
│       │   └── service/                   # OnboardingService, SnapshotService, SyncService
│       └── test/                          # Tests de integración (servicio + MockMvc HTTP)
│
└── mobile/                                # App Nativa KMP (Android + iOS, móvil y tablet)
    ├── composeApp/src/
    │   ├── commonMain/kotlin/com/epopeya/padel/
    │   │   ├── model/Models.kt            # DTOs compartidos, mutaciones y cálculo de edad/fechas
    │   │   ├── network/EpopeyaApiClient.kt
    │   │   ├── platform/                  # Expect/Actual (SQLite/File, red, portapapeles, navegador)
    │   │   ├── sync/                      # LocalTeamEngine & OfflineSyncRepository
    │   │   └── ui/                        # Tema Epopeya y pantallas Compose adaptativas
    │   ├── androidMain/                   # Driver SQLite + ConnectivityManager
    │   ├── iosMain/                       # Almacenamiento atómico + NWPathMonitor + UIViewController
    │   └── commonTest/                    # Tests unitarios del motor Offline-First
    ├── androidApp/                        # Punto de entrada Android
    └── iosApp/                            # Proyecto Xcode (Epopeya Padel.app)
```

---

## 🚀 Puesta en marcha en local

### 1. Arrancar el Backend Java (`backend/`)

En desarrollo local **no necesita configuración adicional** (usa H2 persistente en modo PostgreSQL en `backend/target/localdb/`). En producción basta con definir `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.

```bash
cd backend
./mvnw spring-boot:run
```

Comprobación rápida de salud: `GET http://localhost:8080/api/v1/health`

Ejecutar los tests de integración del servidor:
```bash
cd backend
./mvnw test
```

### 2. Ejecutar la App Móvil (`mobile/`)

- **Android (Teléfono o Tablet)** desde Android Studio (abriendo la carpeta `mobile/`) o por consola:
  ```bash
  cd mobile
  ./gradlew :androidApp:assembleDebug
  ```
  > En emulador Android la app apunta por defecto a `http://10.0.2.2:8080`. En móvil físico se puede cambiar la IP desde **"Configurar servidor"** en la pantalla inicial o en **Mi Perfil**.

- **iOS / iPadOS** desde Android Studio (con la configuración `iosApp` ya incluida) o Xcode (`mobile/iosApp/iosApp.xcodeproj`):
  ```bash
  cd mobile
  ./gradlew :composeApp:compileKotlinIosArm64 :composeApp:iosSimulatorArm64Test
  ```

---

## 🔮 Posibles Mejoras Futuras (Roadmap)

Pensando en la evolución del proyecto hacia una plataforma completa de ligas de pádel:

1. **Escalar a Ligas Completas Multi-Equipo**:
   - Añadir entidades `Liga`, `Division` y `Grupo` por encima de `Equipo` (aprovechando que toda la app ya filtra por `equipoId`).
   - Cruzar actas oficiales entre dos equipos registrados para que la pareja visitante y los resultados se validen entre ambos capitanes.
   - Clasificación automática en tiempo real dentro de la propia app (puntos, diferencia de partidos, sets y juegos) sin depender de enlaces externos.
2. **Notificaciones Push Inteligentes**:
   - Avisos automáticos (FCM / APNs) cuando el capitán publique una convocatoria, abra una encuesta de disponibilidad o registre una suspensión por lluvia.
   - Recordatorios automáticos 24h antes de que cierre una encuesta a quienes aún no hayan respondido.
3. **Compartir Alineaciones y Actas en 1 toque**:
   - Generación de tarjeta/texto formateado listo para pegar en WhatsApp con el orden de parejas, pistas y horarios de la jornada, o exportación en PDF del acta final.
4. **Historial de Parejas y Química en Pista**:
   - Estadísticas por pareja (ej. porcentaje de victorias jugando juntos *Carlos + Laura*) para ayudar al capitán a decidir alineaciones óptimas en jornadas clave.
5. **Integración con Calendario del Dispositivo e Inmutabilidad de Temporadas**:
   - Botón *"Añadir al calendario"* (Google Calendar / Apple Calendar) en cada jornada y partido confirmado.
   - Cierre histórico de temporadas pasadas en modo solo lectura para conservar el palmarés del club año a año.
6. **Soporte Multi-Equipo para Jugadores y Roles Intermedios**:
   - Permitir que un mismo dispositivo guarde varios códigos de acceso (ej. jugador que compite en dos categorías o capitán que gestiona Equipo A y Equipo B) y añadir rol de **Subcapitán**.
