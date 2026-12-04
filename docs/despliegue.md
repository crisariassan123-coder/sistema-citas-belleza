# Despliegue en Render + Neon

Guía para publicar el sistema en internet con planes gratuitos:

| Pieza | Servicio | Plan |
|---|---|---|
| Aplicación (contenedor Docker) | [Render](https://render.com) | Free: 512 MB de RAM; se duerme tras 15 min sin visitas |
| Base de datos PostgreSQL | [Neon](https://neon.com) | Free: 1 GB por proyecto, sin expiración |

Ambos deben estar en la **misma región** (aquí: AWS US East, Virginia) para que la conexión sea rápida.

## 1. Base de datos en Neon

1. Crear un proyecto (`salon-citas`, PostgreSQL 17, región *AWS US East 1 (N. Virginia)*).
2. Abrir **Connect** y **desactivar *Connection pooling***. Flyway necesita una conexión directa mientras aplica las migraciones; la aplicación ya usa su propio pool (HikariCP).
3. Tomar de la cadena de conexión el **host**, la **base de datos**, el **usuario** y la **contraseña**.

Las tablas no se crean a mano: Flyway aplica las migraciones al arrancar la aplicación.

## 2. Servicio web en Render

1. **New → Web Service** → elegir el repositorio.
2. Configuración:
   - **Branch:** `main` (solo se publican versiones estables).
   - **Runtime / Language:** Docker (Render detecta el `Dockerfile`).
   - **Region:** Virginia (US East), la misma que Neon.
   - **Instance type:** Free.
3. Variables de entorno (**Environment**):

| Variable | Valor | Descripción |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<host-de-neon>/neondb?sslmode=require` | Reemplaza la URL local de `application.properties`; Neon exige conexión cifrada |
| `DB_USER` | `neondb_owner` | Usuario de Neon |
| `DB_PASSWORD` | *(secreto)* | Contraseña de Neon |
| `ADMIN_USUARIO` | `admin` | Usuario del panel de la dueña |
| `ADMIN_PASSWORD` | *(secreto)* | Contraseña del panel; debe ser distinta a la de desarrollo |
| `ADMIN_NOMBRE` | Nombre de la dueña | Se muestra en el panel |

Los valores secretos se escriben solo en Render; nunca se suben al repositorio.

4. **Create Web Service**. La primera compilación tarda varios minutos (descarga las dependencias de Maven).

## 3. Comprobar

- La URL pública tiene la forma `https://<nombre>.onrender.com`.
- En los registros (*Logs*) de Render deben aparecer las migraciones de Flyway y el mensaje de que se creó la cuenta de la dueña.
- Entrar a `/admin` con `ADMIN_USUARIO` y `ADMIN_PASSWORD`, y configurar servicios, horario y datos del salón.

## Notas

- **Primera visita lenta:** en el plan gratuito Render apaga el servicio tras 15 minutos sin tráfico; la siguiente visita lo enciende y tarda alrededor de un minuto.
- **Memoria:** el `Dockerfile` limita la memoria de Java (`JAVA_TOOL_OPTIONS`) para caber en los 512 MB del plan gratuito.
- **Puerto y HTTPS:** la aplicación lee el puerto de la variable `PORT` que asigna Render y respeta las cabeceras `X-Forwarded-*` de su proxy (`server.forward-headers-strategy=framework`).
- **Nuevas versiones:** cada merge a `main` vuelve a desplegar automáticamente.
- **Conexiones a Neon:** el pool de conexiones (HikariCP) no deja conexiones abiertas en reposo (`minimum-idle=0`) y cierra las que llevan 1 minuto sin usarse (`idle-timeout`). Sin esto, una aplicación siempre encendida mantendría despierta la base de datos y agotaría las horas de cómputo gratuitas de Neon; al llegar a ese límite, Neon suspende la base hasta el mes siguiente.

## Sitio de la clienta (producción)

El plan gratuito sirve para la demostración del portafolio, pero no para un negocio real: tras 15 minutos sin visitas, la siguiente clienta espera alrededor de un minuto a que el sitio despierte. Para el salón se usa:

| Pieza | Plan | Costo aproximado |
|---|---|---|
| Render | **Starter** (512 MB, siempre encendido) | 7 USD al mes |
| Neon | Free (1 GB y 100 horas de cómputo por proyecto al mes) | 0 USD |
| Dominio propio (opcional) | Se conecta en Render → *Settings* → *Custom Domains* | 10 a 20 USD al año |

Recomendaciones:

- **Separar la demo del sitio real:** dos servicios en Render y dos proyectos en Neon. La demo usa `SALON_DEMO=true` y datos de prueba; el sitio de la clienta usa `SALON_DEMO=false` (o no define la variable) y sus datos reales.
- **No configurar un *Health Check Path* que consulte la base de datos** (por ejemplo `/`): Render lo visitaría cada pocos segundos y Neon nunca se apagaría. Basta con dejarlo vacío; Render revisa que el puerto responda.
- **Revisar el consumo de Neon** en su consola (*Usage*) durante el primer mes.
- Activar la **verificación en dos pasos** en Render, Neon y GitHub, porque las cuentas administran datos de clientas reales.
