<div align="center">

<img src="mobile/composeApp/src/commonMain/composeResources/drawable/logo.jpeg" alt="EpopeyaApp Logo" width="110" />

# 🎾 EpopeyaApp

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
| **Fricción de registros, contraseñas y datos sensibles** | Sistema **Zero-Login**: el capitán crea al jugador (solo nombre, apellidos, fecha de nacimiento y posición) y le pasa un código único (ej. `EPOP-7K4M`). Sin contraseñas ni emails. |
| **Jornadas aplazadas por lluvia difíciles de seguir** | **Calendario por temporada** con 3 bloques claros: incidencias activas (lluvia/aplazamientos), jornadas futuras y jornadas finalizadas con su marcador global. |

---

## ⚙️ ¿Cómo funciona la aplicación?

### 1. Acceso Zero-Login (Onboarding en segundos)

```mermaid
flowchart LR

    A[Inicio en App] --> B{¿Tienes código?}

    B -- "Crear nuevo equipo" --> C[Capitán introduce equipo y sus datos]

    C --> D[Backend genera Equipo + Código Capitán]

    D --> E[Alta de plantilla desde Jugadores]

    E --> F[Comparte código único a cada jugador]

    B -- "Tengo un código" --> G[Jugador introduce su código ej. EPOP-7K4M]

    F --> G

    G --> H[Descarga snapshot y guarda sesión permanente]
