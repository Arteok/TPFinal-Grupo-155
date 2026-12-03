package ar.edu.utn.turnos.domain;

import java.math.BigDecimal;
import java.time.*;

public final class Modelo {
  private Modelo() {}

  public record Servicio(
      long id,
      String nombre,
      String descripcion,
      int duracionMinutos,
      BigDecimal precio,
      boolean activo) {}

  public record Paciente(
      long id,
      String nombre,
      String apellido,
      String telefono,
      boolean activo,
      OffsetDateTime fechaCreacion) {}

  public record Franja(
      long id, DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFin, boolean activo) {}

  public record Excepcion(
      long id, LocalDate fechaInicio, LocalDate fechaFin, String motivo, boolean activo) {}

  public record MensajePaciente(
      long id,
      String nombre,
      String telefono,
      String referencia,
      String contenido,
      OffsetDateTime fechaCreacion,
      boolean leido) {}

  public record AvisoWhatsapp(
      long id,
      long turnoId,
      String tipo,
      String telefono,
      String mensaje,
      OffsetDateTime fechaCreacion,
      OffsetDateTime enviadoEn) {}

  public record Turno(
      long id,
      OffsetDateTime fechaHoraInicio,
      OffsetDateTime fechaHoraFin,
      EstadoTurno estado,
      String observaciones,
      boolean aceptaRecordatorioWhatsapp,
      boolean recordatorioEnviado,
      long pacienteId,
      String pacienteNombre,
      String pacienteApellido,
      String telefono,
      long servicioId,
      String servicioNombre,
      OffsetDateTime fechaActualizacion) {}
}
