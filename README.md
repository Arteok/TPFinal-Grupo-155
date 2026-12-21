# Sistema de gestión de turnos

Trabajo Final Integrador · Tecnicatura Universitaria en Programación · UTN  
**Grupo 155:** Bruno Ludueña y Pablo Mariasch · **Tutor:** Sergio Andrés Antonini

Aplicación web para un consultorio podológico independiente. La profesional puede configurar su agenda semanal y las excepciones, administrar servicios y pacientes y gestionar los turnos. Los pacientes consultan disponibilidad, solicitan un turno sin crear una cuenta y pueden enviar un mensaje al consultorio.

## Alcance

- La reserva nace pendiente. El panel permite confirmar, reprogramar, cancelar y registrar atención o ausencia. El sistema cierra las reservas pendientes vencidas.
- Los turnos nuevos empiezan a la hora o a la media hora. El servicio debe entrar completo en una franja disponible y no superponerse con otro turno activo. El backend comprueba la disponibilidad al guardar la reserva.
- El panel profesional requiere iniciar sesión. Los mensajes del formulario público se consultan desde ese panel.
- La profesional puede abrir WhatsApp con un texto preparado para avisar cambios en un turno o enviar recordatorios aceptados por el paciente. El envío es manual y el sistema registra el marcado, sin verificar la entrega.
- El sistema contempla una profesional y una agenda. Pagos en línea e historia clínica quedan fuera del alcance.

## Tecnologías

React, TypeScript y Vite para la interfaz. Java 21, Spring Boot y Gradle para la API. PostgreSQL para los datos y Flyway para aplicar las migraciones.

## Ejecución local en Windows

Requisitos: JDK 21, Node.js 22.12 o superior y PostgreSQL. Creá la base y el usuario del proyecto según la [guía de instalación](docs/06-guia-tecnica/docs/DESPLIEGUE.md). Desde la raíz, copiá `.env.example` como `.env` si todavía no existe y completá los datos de conexión y de acceso profesional. Flyway crea las tablas al iniciar.

En la primera terminal, desde la raíz:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\scripts\Iniciar-Backend.ps1"
```

En una segunda terminal, desde la raíz:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Abrí [la aplicación local](http://localhost:5173/). El backend escucha en el puerto 8080. El acceso profesional inicial se configura en `.env`.

## Documentación y entrega

- [Propuesta y relevamiento](docs/Trabajo%20Final%20IntegradorV2.md) · [Módulos](docs/MODULOS.md) · [Modelo de datos](docs/DER_Actualizado.md).
- [API](docs/06-guia-tecnica/docs/API.md) · [Instalación y despliegue](docs/06-guia-tecnica/docs/DESPLIEGUE.md) · [Pruebas](docs/PRUEBAS.md).

- [Video de presentación en YouTube](https://www.youtube.com/watch?v=bKt_CPMPAyk)
- [Informe final en PDF](docs/Informe_Grupo_155.pdf)
- [Aplicación web en Vercel](https://tpfinal-grupo-155-frontend.vercel.app/#)

## Capturas del prototipo

Estas imágenes muestran una versión anterior de la interfaz. La captura de configuración todavía muestra intervalos de 15 minutos. La versión actual ofrece inicios cada 30 minutos y agrega mensajería y avisos en el panel profesional.

- [Selección de servicio](docs/capturas/01-reserva-servicios.png)
- [Reserva desde el celular](docs/capturas/02-reserva-movil.png)
- [Confirmación de solicitud](docs/capturas/03-reserva-registrada.png)
- [Panel profesional de turnos](docs/capturas/04-panel-turnos.png)
- [Configuración de horarios](docs/capturas/05-configuracion.png)