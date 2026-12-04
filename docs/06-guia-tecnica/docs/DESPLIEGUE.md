# Ejecución local y publicación

La modalidad del proyecto es ejecutar **Java, Node.js y PostgreSQL instalados en la PC**.

## 1. Comprobar los programas en Windows

Abrí PowerShell y ejecutá:

```powershell
java --version
javac --version
node --version
npm --version
```

Requisitos: JDK 21 (incluye javac), Node.js 22.12 o superior y PostgreSQL 17 o compatible. No hace falta instalar Gradle por separado: el proyecto trae Gradle Wrapper y descarga su distribución al primer uso.

## 2. Crear la base local del proyecto

Usar la instalación local de PostgreSQL y una base exclusiva para el sistema.

### Desde SQL Shell (psql)

Abrí SQL Shell (psql) desde el menú de Windows y conectate con un usuario administrador a la base `postgres` del servidor local. La contraseña solicitada es la del usuario administrador configurado al instalar PostgreSQL.

Ejecutá estas instrucciones una por una:

```sql
CREATE ROLE turnos_155 LOGIN;
\password turnos_155
CREATE DATABASE turnos_155 OWNER turnos_155;
```

El comando `\password` solicita dos veces una contraseña nueva sin mostrarla. Elegí una para el usuario del proyecto y luego colocala en `DB_PASSWORD` del archivo `.env`.

También se incluye `database/crear_base_local.sql`, con esas instrucciones. Se detiene si los recursos ya existen y no elimina datos.

### Desde pgAdmin

Como alternativa al SQL Shell:

1. Conectate al servidor PostgreSQL local con tu usuario administrador.
2. En **Login/Group Roles → Create → Login/Group Role**, crear `turnos_155`, asignarle una contraseña en Definition y habilitar **Can login** en Privileges.
3. En **Databases → Create → Database**, crear `turnos_155` y elegir como propietario al usuario `turnos_155`.

Si ya creaste esos recursos, reutilizalos con sus credenciales. No hay una contraseña predeterminada del proyecto ni del administrador PostgreSQL.

## 3. Configurar el proyecto

Abrí PowerShell en la carpeta local:

```powershell
Copy-Item .env.example .env
notepad .env
```

Si ya existe `.env`, editalo sin reemplazar tus valores. Completá:

- `DB_URL=jdbc:postgresql://localhost:5432/turnos_155`
- `DB_USER=turnos_155`
- `DB_PASSWORD`: contraseña elegida para el usuario de PostgreSQL.
- `ADMIN_EMAIL`: email de acceso de la profesional.
- `ADMIN_PASSWORD`: contraseña de acceso a la aplicación, de al menos 12 caracteres.
- `ADMIN_NOMBRE` y `ADMIN_APELLIDO`.

El usuario de PostgreSQL y el acceso de la profesional son distintos. El archivo `.env` está excluido de Git. Usá valores simples sin comillas ni expansión de variables.

`DEMO_DATA=true` crea dos servicios ficticios y franjas de lunes a viernes de 09 a 18 únicamente en la primera inicialización. Con `false`, los servicios y horarios se cargan desde el panel. Los datos iniciales y la contraseña de la profesional se aplican una vez; cambiar sus variables después no modifica el usuario existente.

## 4. Iniciar el backend

Desde la raíz, en la primera terminal:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\Iniciar-Backend.ps1"
```

Dejá esa terminal abierta. El script carga las variables y ejecuta Gradle. Flyway crea y versiona las tablas al arrancar; no ejecutar `schema.sql` manualmente sobre esta base.

API: http://localhost:8080/api. Salud del backend: http://localhost:8080/actuator/health.

Si la base usa otro puerto, cambiar `DB_URL`. Para ejecutar la API en otro puerto, configurar `PORT` en `.env` y ajustar también el destino del proxy en `frontend/vite.config.ts`.

## 5. Iniciar el frontend

En otra terminal, desde la raíz del proyecto:

```powershell
cd frontend
npm ci
npm run dev
```

Abrir http://localhost:5173. Vite dirige `/api` al backend y mantiene la sesión bajo el mismo origen. En «Acceso profesional» usá ADMIN_EMAIL y ADMIN_PASSWORD.

Para detenerlos: Ctrl+C en cada terminal. Los datos quedan guardados en tu instalación local de PostgreSQL.

## Linux/macOS

Con los mismos requisitos, completar `.env`, ejecutar `bash scripts/iniciar-backend.sh` y, en otra terminal, `cd frontend`, `npm ci`, `npm run dev`.

## Pruebas y construcción

```powershell
cd backend
.\gradlew.bat test
.\gradlew.bat bootJar
cd ..\frontend
npm ci
npm run build
```

Las pruebas crean un PostgreSQL temporal separado de la base local; no la usan ni la borran. Requieren descargar dependencias la primera vez. En Linux no ejecutarlas como root. El reporte JUnit queda en `backend/build/reports/tests/test/index.html`.

## Publicación prevista: Railway y Vercel

La publicación sigue pendiente de realizarse y verificarse en las cuentas del equipo.

### Backend en Railway

Seleccionar el directorio raíz **backend** y el constructor **Railpack** para Java/Gradle. Configurar:

- `RAILPACK_JDK_VERSION=21`
- Build command: `bash gradlew bootJar --no-daemon`
- Start command: `java -jar build/libs/gestion-turnos-0.1.0.jar`
- Healthcheck: `/actuator/health`

Usar la base PostgreSQL administrada del proveedor y sus credenciales en DB_URL, DB_USER y DB_PASSWORD. DB_URL requiere formato JDBC `jdbc:postgresql://HOST:PUERTO/BASE`; una URL `postgres://` no se usa directamente. Definir las credenciales iniciales antes del primer arranque y `DEMO_DATA=false`. Con HTTPS usar `COOKIE_SECURE=true`.

Referencia oficial: [Java en Railpack](https://railpack.com/languages/java/) y [comandos de construcción e inicio](https://docs.railway.com/builds/build-and-start-commands).

### Frontend en Vercel

Directorio frontend; build `npm run build`; salida dist. Se recomienda configurar un rewrite `/api/:path*` al dominio HTTPS del backend, dejando VITE_API_URL vacío, para conservar las sesiones bajo el mismo origen.

Si se elige VITE_API_URL con una API en otro origen, configurar CORS_ORIGINS con el origen exacto, COOKIE_SECURE=true y COOKIE_SAME_SITE=none. Algunos navegadores bloquean cookies de terceros; por eso se recomienda el proxy del mismo origen.

El despliegue, los backups y la validación con la profesional deben comprobarse antes de la entrega final.
