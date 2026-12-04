# API REST

Base local: http://localhost:8080/api. Fechas de turnos ISO 8601 con offset. Todas las escrituras requieren X-CSRF-TOKEN; conservar cookie de sesión.

| Método | Ruta | Función |
|---|---|---|
| GET | /auth/sesion | Autenticación, email, zona y token CSRF. Público. |
| POST | /auth/login | Formulario email/password. |
| POST | /auth/logout | Cerrar sesión. |
| GET | /public/servicios | Servicios activos. |
| GET | /public/disponibilidad?servicioId=1&fecha=AAAA-MM-DD | Horarios disponibles. |
| POST | /public/reservas | Reserva pendiente, sin exponer datos del paciente en respuesta. |
| POST | /public/mensajes | nombre, telefono, referencia opcional y contenido; crea mensaje sin respuesta con datos privados. |
| GET | /admin/mensajes | Últimos 500, no leídos primero. |
| POST | /admin/mensajes/{id}/leido | Marca lectura. |
| GET | /admin/avisos?enviados=false&turnoId=1 | Avisos vigentes; turnoId opcional; enviados=true para enviados. |
| POST | /admin/avisos/{id}/enviado | Declara envío manual; rechaza avisos reemplazados. |
| GET | /admin/disponibilidad?servicioId=1&fecha=AAAA-MM-DD&excluirTurnoId=1 | Reprogramar descontando el propio turno. |
| GET / POST | /admin/servicios | Listar y crear. |
| PUT | /admin/servicios/{id} | Editar/desactivar. |
| GET / POST | /admin/pacientes | Buscar con ?q=texto y crear. |
| PUT | /admin/pacientes/{id} | Editar/baja lógica. |
| GET | /admin/agenda | Franjas y excepciones. |
| PUT | /admin/agenda/franjas | Reemplazar con {franjas:[...]}. |
| POST | /admin/agenda/excepciones | Bloquear rango inclusivo de fechas. |
| DELETE | /admin/agenda/excepciones/{id} | Baja lógica. |
| GET | /admin/turnos?desde=AAAA-MM-DD&hasta=AAAA-MM-DD | Rango inclusivo, hasta 367 días de calendario. |
| GET | /admin/turnos?pacienteId=1 | Últimos 500 del paciente. |
| POST | /admin/turnos | Alta con pacienteId y servicioId. |
| PUT | /admin/turnos/{id}/estado | {estado:"CONFIRMADO"}, etc. |
| PUT | /admin/turnos/{id}/reprogramacion | {fechaHoraInicio:"..."}. |
| GET | /admin/recordatorios | Confirmados próximos con consentimiento y no enviados. |
| POST | /admin/recordatorios/{id}/enviado | Marcar envío manual. |

Reserva pública: servicioId, fechaHoraInicio, nombre, apellido, telefono y aceptaRecordatorioWhatsapp. Datos de servicios: nombre, descripcion, duracionMinutos, precio y activo. Pacientes: nombre, apellido, telefono y activo.

Primero hacer GET /auth/sesion, leer csrfToken y conservar la cookie. Enviarlo como X-CSRF-TOKEN en POST/PUT/DELETE. Después de login o logout volver a consultar la sesión. Login usa application/x-www-form-urlencoded; demás escrituras JSON.

400: datos inválidos. 401: sesión/credenciales. 403: CSRF/permisos. 404: recurso. 409: conflicto de reglas. Los errores controlados tienen mensaje. Salud fuera de /api: /actuator/health.
