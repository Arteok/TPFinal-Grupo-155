# Backend

API REST Java 21, Spring Boot, Gradle y PostgreSQL. Flyway versiona el esquema. Spring JDBC implementa la capa Repository.

Desde la raíz: `scripts/Iniciar-Backend.ps1` o `bash scripts/iniciar-backend.sh`. Construir con `./gradlew bootJar` y probar con `./gradlew test`; en Windows usar `.\gradlew.bat`.

Migraciones: `src/main/resources/db/migration`. V1 conserva el esquema aprobado; V2 corrige el cierre de pendientes con observaciones largas y V3 agrega mensajes de pacientes y avisos manuales de WhatsApp.

Ver [README](../README.md), [API](../docs/06-guia-tecnica/docs/API.md) y [pruebas](../docs/PRUEBAS.md).
