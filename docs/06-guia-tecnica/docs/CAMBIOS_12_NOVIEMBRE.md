# Cambios solicitados durante la prueba local — 12/11/2026

- [x] Inicios cada media hora (:00/:30), en disponibilidad pública, alta y reprogramación; validación en backend.
- [x] Quitar el texto horario del pie y centrar «Podología · Gestión de turnos».
- [x] Podología con P mayúscula en la marca.
- [x] Acceso profesional como botón visible.
- [x] Panel público «Enviar mensaje», disponible también después de reservar.
- [x] Bandeja profesional «Mensajes», lectura persistente y respuesta manual por WhatsApp.
- [x] Avisos manuales tras acciones administrativas, con texto preparado; reprogramación incluye horario anterior/nuevo y estado real.
- [x] Pendientes y enviados persistentes en «Avisos WhatsApp», recuperables al recargar.
- [x] Recordatorios opcionales mantenidos como flujo separado.
- [x] Migración V3 aditiva, sin modificar V1/V2 ni borrar turnos existentes.

Para iniciar el sistema, seguí la [guía de ejecución local](DESPLIEGUE.md). Flyway aplica V3 al iniciar con la base configurada.

## Recorrido de aceptación local

- Reservá un turno y comprobá que los horarios terminen en :00 o :30.
- Enviá un mensaje, ingresá al panel y comprobá que aparezca en Mensajes. Marcalo leído y recargá.
- Confirmá el turno: se abre «Avisar al paciente». Revisá destinatario y texto, abrí WhatsApp y enviá. Recién después usá «Marcar enviado».
- Reprogramá y revisá que el aviso muestre el horario anterior y el nuevo. Cancelá y comprobá el texto de cancelación.
- Cerrá el aviso sin enviarlo y comprobá que persista en Avisos WhatsApp al recargar. Si volvés a cambiar el turno, sólo queda pendiente su último aviso.
- Los mensajes no cambian turnos automáticamente. Las respuestas se envían por WhatsApp, no regresan al formulario del sitio.

No se requiere Docker, correo saliente, cuenta de Meta ni conexión a GitHub para ejecutarlo localmente.
