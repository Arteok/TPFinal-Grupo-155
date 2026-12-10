# Pruebas y validación del sistema

## Reglas comprobadas

Las pruebas de integración se ejecutan con PostgreSQL temporal y datos ficticios. El [reporte JUnit del 12/11/2026](evidencias/junit-resumen.xml) registra **57 pruebas, sin fallos, errores ni omisiones**. Es evidencia de esa ejecución.

| Regla | Qué se comprueba |
| --- | --- |
| Disponibilidad | Respeta las franjas, los recesos y las excepciones. Los nuevos turnos empiezan a la hora o a la media hora. Los turnos anteriores siguen ocupando su intervalo. |
| Concurrencia | Se envían 12 solicitudes en paralelo. Se registra una sola reserva tanto con el mismo inicio como con inicios distintos que se superponen. |
| Estados | Se verifica la matriz de transiciones. Cancelar libera el horario, reprogramar conserva el estado y el cierre automático cancela pendientes vencidos. |
| Acceso profesional | Inicio de sesión, protección de escrituras y acceso restringido a mensajes y avisos. La reserva pública filtra datos privados en la respuesta. |
| Mensajes y avisos | Los mensajes y su estado de lectura se conservan. Se comprueban los textos y el estado de los avisos, incluido el descarte de los pendientes obsoletos y el marcado manual. |
| Migración | El paso de V2 a V3 conserva un paciente y un turno existentes al incorporar mensajes y avisos. |

En la revisión técnica de la interfaz se comprobó la compilación y se registraron ocho recorridos de componentes conectados a la API y a PostgreSQL. Cubrieron la presentación básica, la reserva, el formulario de contacto, la bandeja de mensajes y los avisos al confirmar, reprogramar o cancelar. Esos recorridos no acreditan el aspecto visual de la versión web ni el envío o la recepción real por WhatsApp.

## Repetir las comprobaciones

En Windows, desde la raíz:

```powershell
cd backend
.\gradlew.bat test
cd ..\frontend
npm.cmd ci
npm.cmd run build
```

El reporte queda en `backend/build/reports/tests/test/index.html`. La compilación del frontend verifica que el proyecto se pueda construir. Para el recorrido manual, seguí la [guía de aceptación](06-guia-tecnica/docs/CAMBIOS_12_NOVIEMBRE.md#recorrido-de-aceptación-local).

Antes de la entrega, conviene repetir ese recorrido con datos ficticios en la versión que se vaya a presentar. Registrar el resultado de la prueba en navegador y móvil, el envío manual a un número de prueba y la validación con la profesional cuando se realicen.
