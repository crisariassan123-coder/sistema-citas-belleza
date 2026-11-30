# Sistema de citas · Salón de belleza

[![CI](https://github.com/crisariassan123-coder/sistema-citas-belleza/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/crisariassan123-coder/sistema-citas-belleza/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/crisariassan123-coder/sistema-citas-belleza?label=versión)](https://github.com/crisariassan123-coder/sistema-citas-belleza/releases)
![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-336791)
![Licencia](https://img.shields.io/badge/licencia-MIT-blue)

Sistema web para un salón de belleza atendido por una sola persona. Las clientas agendan su cita en línea, en cuatro pasos y desde el celular, según la **disponibilidad real** de la dueña. Ella administra desde un panel privado su agenda, servicios, horario, días inhábiles y vacaciones.

## Capturas

| Página de inicio | Reserva por pasos |
|---|---|
| ![Página de inicio](docs/capturas/inicio.png) | ![Calendario de la reserva](docs/capturas/reserva.png) |

| Confirmación con WhatsApp | Agenda de la dueña |
|---|---|
| ![Confirmación de la cita](docs/capturas/confirmacion.png) | ![Agenda del día](docs/capturas/agenda.png) |

## Funcionalidades

**Sitio público (clienta)**
- Página de inicio con el horario de hoy, servicios destacados, ubicación en Google Maps y contacto por WhatsApp.
- Catálogo de servicios con duración y precio.
- Reserva en 4 pasos (servicio → día → hora → datos) con un calendario que distingue días con espacio, cerrados y llenos.
- Confirmación con botón para enviar el resumen de la cita por WhatsApp a la dueña.

**Panel de la dueña**
- Inicio de sesión con contraseña cifrada (BCrypt).
- Alta, edición y desactivación de servicios.
- Horario semanal por día, incluidos los días que no trabaja.
- Bloqueo de un día completo, vacaciones por rango de fechas u horas específicas, con aviso si ya hay citas en ese periodo.
- Agenda del día y de la semana: confirmar, completar o cancelar citas, y escribirle a la clienta por WhatsApp con un mensaje según el estado.
- Configuración del nombre del salón, WhatsApp, dirección y reglas de reserva (anticipación mínima, intervalo entre horarios y días máximos).

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java 25, Spring Boot 4, Spring MVC, Spring Security, Spring Data JPA (Hibernate) |
| Vistas | Thymeleaf, Bootstrap 5, JavaScript sin frameworks (`fetch` a la API) |
| Base de datos | PostgreSQL 17, migraciones con Flyway |
| Pruebas | JUnit 5, MockMvc, AssertJ (110 pruebas) |
| Infraestructura | Docker Compose, GitHub Actions (CI en cada Pull Request) |
| Diseño | Figma: guía de estilo, wireframes y prototipo navegable |

## Arquitectura

Monolito en capas organizado por módulos de negocio. Cada módulo tiene su controlador, servicio, repositorio y entidades.

```mermaid
flowchart LR
    C[Clienta<br/>navegador] -->|HTML| W[Controladores<br/>Thymeleaf]
    C -->|JSON fetch| A[API de<br/>disponibilidad]
    D[Dueña<br/>panel /admin] -->|HTML + Spring Security| W
    W --> S[Servicios<br/>reglas de negocio]
    A --> S
    S --> R[Repositorios<br/>Spring Data JPA]
    R --> P[(PostgreSQL)]
    F[Flyway] -.migraciones.-> P
```

| Paquete | Responsabilidad |
|---|---|
| `usuario` | Cuenta de la dueña e inicio de sesión |
| `servicio` | Catálogo de servicios |
| `horario` | Horario semanal |
| `bloqueo` | Días inhábiles, vacaciones y horas bloqueadas |
| `disponibilidad` | Cálculo de horarios libres y calendario mensual (API JSON) |
| `cita` | Reserva, confirmación, agenda y estados de las citas |
| `configuracion` | Datos del salón y reglas de reserva |
| `web` | Páginas públicas y datos comunes a todas las vistas |

El modelo de datos tiene 7 tablas; el detalle está en el [diagrama entidad-relación](docs/diagrama-er.md).

## Decisiones técnicas destacadas

- **Sin citas empalmadas, aun con reservas simultáneas.** Además de validar en Java, PostgreSQL tiene una restricción de exclusión (`EXCLUDE USING gist` sobre `tsrange`) que rechaza cualquier cita activa que se traslape con otra. Al guardar se vuelve a calcular la disponibilidad en el servidor, y si dos clientas confirman el mismo horario al mismo tiempo, la base de datos rechaza la segunda.
- **Cálculo de disponibilidad como función pura.** `CalculadoraHorarios` no depende de Spring ni de la base de datos: recibe horario, citas, bloqueos y reglas, y devuelve las horas libres. Así la lógica central se prueba con pruebas unitarias de milisegundos.
- **Zona horaria explícita.** Un `Clock` configurado en `America/Mexico_City` decide qué día es "hoy". En un servidor en UTC, a las 6 p. m. de Toluca ya sería el día siguiente. En las pruebas se reemplaza por un reloj fijo para que los resultados no dependan de la fecha.
- **Reglas de estado en un solo lugar.** Las transiciones permitidas (pendiente → confirmada → completada, o cancelada) viven en el `enum EstadoCita`. La entidad rechaza cambios inválidos y la vista muestra solo los botones permitidos.
- **Consultas eficientes.** La agenda usa `JOIN FETCH` para traer clienta y servicio en una sola consulta y evitar el problema N+1. `open-in-view` está desactivado; las vistas reciben objetos ya armados dentro de la transacción.
- **Configuración sin tocar código.** El nombre del salón, el WhatsApp y las reglas de reserva se leen de la base de datos. Un `@ControllerAdvice` comparte el nombre con todas las páginas.
- **Privacidad en la confirmación.** La confirmación usa un atributo *flash*: se muestra una sola vez y no expone el identificador de la cita en la URL.

## Cómo ejecutarlo en local

**Requisitos:** Java 25 y Docker Desktop.

1. Copiar las variables de entorno y definir las contraseñas de la base de datos y de la dueña:
   ```bash
   cp .env.example .env
   ```
2. Levantar PostgreSQL:
   ```bash
   docker compose up -d
   ```
3. Arrancar la aplicación (Flyway crea las tablas y la cuenta de la dueña se crea al iniciar):
   ```bash
   ./mvnw spring-boot:run        # Linux / macOS / Git Bash
   mvnw.cmd spring-boot:run      # Windows
   ```
4. Abrir http://localhost:8080. El panel está en http://localhost:8080/admin con el usuario y la contraseña definidos en `.env`.

**Pruebas:** con la base de datos levantada, `./mvnw test` (o `mvnw.cmd test` en Windows).

## Metodología

Desarrollo individual con **Scrumban**:

- Sprints semanales administrados como *milestones* y tablero en GitHub Projects.
- Requisitos como historias de usuario con criterios de aceptación ([HU-01 a HU-17](docs/requisitos.md)).
- Diseño en Figma antes de programar ([guía de estilo y prototipo](docs/diseno/README.md)).
- Git Flow simplificado: una rama `feature/*` por historia, Pull Requests hacia `develop` revisados por el CI, y versiones estables en `main` con etiqueta (`v1.0.0`).
- Conventional Commits (`feat:`, `fix:`, `docs:`).

| Sprint | Entrega |
|---|---|
| 0 | Diseño en Figma, requisitos, modelo de datos, proyecto base con Docker y CI |
| 1 | Inicio y cierre de sesión de la dueña |
| 2 | Servicios y horario semanal |
| 3 | Bloqueos y cálculo de horarios disponibles |
| 4 | Reserva por pasos, confirmación y página de inicio |
| 5 | Agenda, estados de las citas, WhatsApp y configuración |

## Autor

**Cristian Serafin Arias Sánchez** · Desarrollador Full-Stack Junior · Toluca, Estado de México

- GitHub: [@crisariassan123-coder](https://github.com/crisariassan123-coder)

## Licencia

Distribuido bajo la [licencia MIT](LICENSE).
