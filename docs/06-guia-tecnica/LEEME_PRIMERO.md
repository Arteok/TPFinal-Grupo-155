# Inicio rápido

1. Instalá Java 21, Node.js 22.12 o superior y PostgreSQL compatible.
2. Seguí la [guía de ejecución local](docs/DESPLIEGUE.md) para crear la base `turnos_155` y completar tu archivo `.env`.
3. Desde la raíz, iniciá el backend en PowerShell:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\Iniciar-Backend.ps1"
```

4. Esperá a que arranque. En otra terminal abierta en la raíz:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

5. Abrí http://localhost:5173. Para el panel profesional usá el acceso configurado en `.env`.

Flyway prepara el esquema automáticamente. Para probar la reserva, los mensajes y los avisos de WhatsApp, seguí el [recorrido de aceptación](docs/CAMBIOS_12_NOVIEMBRE.md).
