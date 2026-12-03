package ar.edu.utn.turnos.dto;

import ar.edu.utn.turnos.domain.EstadoTurno;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public final class Solicitudes {
  private Solicitudes() {}

  public record ServicioDatos(
      @NotBlank @Size(max = 120) String nombre,
      @Size(max = 500) String descripcion,
      @Min(5) @Max(480) int duracionMinutos,
      @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal precio,
      boolean activo) {}

  public record PacienteDatos(
      @NotBlank @Size(max = 100) String nombre,
      @NotBlank @Size(max = 100) String apellido,
      @NotBlank @Size(max = 50) String telefono,
      boolean activo) {}

  public record ReservaPublica(
      @Positive long servicioId,
      @NotNull OffsetDateTime fechaHoraInicio,
      @NotBlank @Size(max = 100) String nombre,
      @NotBlank @Size(max = 100) String apellido,
      @NotBlank @Size(max = 50) String telefono,
      boolean aceptaRecordatorioWhatsapp) {}

  public record TurnoNuevo(
      @Positive long servicioId,
      @Positive long pacienteId,
      @NotNull OffsetDateTime fechaHoraInicio,
      @Size(max = 500) String observaciones,
      boolean aceptaRecordatorioWhatsapp) {}

  public record MensajeDatos(
      @NotBlank @Size(max = 100) String nombre,
      @NotBlank @Size(max = 50) String telefono,
      @Size(max = 80) String referencia,
      @NotBlank @Size(max = 1000) String contenido) {}

  public record CambioEstado(@NotNull EstadoTurno estado) {}

  public record Reprogramacion(@NotNull OffsetDateTime fechaHoraInicio) {}

  public record FranjaDatos(
      @NotNull DayOfWeek diaSemana, @NotNull LocalTime horaInicio, @NotNull LocalTime horaFin) {}

  public record AgendaDatos(@NotNull @Size(max = 28) List<@NotNull @Valid FranjaDatos> franjas) {}

  public record ExcepcionDatos(
      @NotNull LocalDate fechaInicio,
      @NotNull LocalDate fechaFin,
      @Size(max = 255) String motivo) {}
}
