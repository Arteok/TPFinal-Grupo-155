package ar.edu.utn.turnos.service;

import ar.edu.utn.turnos.domain.EstadoTurno;
import ar.edu.utn.turnos.domain.Modelo.*;
import ar.edu.utn.turnos.dto.Solicitudes.*;
import ar.edu.utn.turnos.repository.TurnosRepository;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TurnosService {
  private final TurnosRepository repo;
  private final Clock clock;
  private final ZoneId zona;

  public TurnosService(
      TurnosRepository repo, Clock clock, @Value("${app.zona-horaria}") String zona) {
    this.repo = repo;
    this.clock = clock;
    this.zona = ZoneId.of(zona);
  }

  public String zonaHoraria() {
    return zona.getId();
  }

  public OffsetDateTime ahora() {
    return OffsetDateTime.now(clock);
  }

  public List<OffsetDateTime> disponibilidad(long servicioId, LocalDate fecha) {
    return disponibilidad(servicioId, fecha, null);
  }

  public List<OffsetDateTime> disponibilidad(long servicioId, LocalDate fecha, Long excluir) {
    validarFecha(fecha);
    var s = servicioActivo(servicioId);
    if (estaBloqueado(fecha)) return List.of();
    var existentes =
        repo.turnos(
            fecha.atStartOfDay(zona).toOffsetDateTime(),
            fecha.plusDays(1).atStartOfDay(zona).toOffsetDateTime(),
            null);
    var horarios = new TreeSet<OffsetDateTime>();
    for (var f : repo.franjas()) {
      if (f.diaSemana() != fecha.getDayOfWeek()) continue;
      for (var h = primerHorario(f.horaInicio());
          !h.plusMinutes(s.duracionMinutos()).isBefore(h)
              && !h.plusMinutes(s.duracionMinutos()).isAfter(f.horaFin());
          h = h.plusMinutes(30)) {
        var inicio = fecha.atTime(h).atZone(zona).toOffsetDateTime();
        var fin = inicio.plusMinutes(s.duracionMinutos());
        if (inicio.isAfter(ahora())
            && existentes.stream()
                .noneMatch(
                    t ->
                        !Objects.equals(t.id(), excluir)
                            && t.estado().ocupaHorario()
                            && t.fechaHoraInicio().isBefore(fin)
                            && t.fechaHoraFin().isAfter(inicio))) horarios.add(inicio);
        if (h.plusMinutes(30).isBefore(h)) break;
      }
    }
    return List.copyOf(horarios);
  }

  @Transactional
  public Turno reservar(ReservaPublica d) {
    repo.bloquearAgenda();
    var s = servicioActivo(d.servicioId());
    var fin = validarHorario(s, d.fechaHoraInicio(), null);
    var p =
        repo.encontrarOCrearPaciente(d.nombre(), d.apellido(), normalizarTelefono(d.telefono()));
    return repo.insertarTurno(
        s.id(), p.id(), d.fechaHoraInicio(), fin, null, d.aceptaRecordatorioWhatsapp());
  }

  @Transactional
  public Turno crearTurno(TurnoNuevo d) {
    repo.bloquearAgenda();
    var p = repo.paciente(d.pacienteId());
    if (!p.activo()) throw ReglaException.conflicto("El paciente está inactivo.");
    var s = servicioActivo(d.servicioId());
    var fin = validarHorario(s, d.fechaHoraInicio(), null);
    var creado =
        repo.insertarTurno(
            s.id(),
            p.id(),
            d.fechaHoraInicio(),
            fin,
            d.observaciones(),
            d.aceptaRecordatorioWhatsapp());
    registrarAviso(creado, "REGISTRADO", null);
    return creado;
  }

  @Transactional
  public Turno cambiarEstado(long id, EstadoTurno nuevo) {
    repo.bloquearAgenda();
    var t = repo.turno(id);
    if (!t.estado().puedeCambiarA(nuevo))
      throw ReglaException.conflicto("La transición de estado no está permitida.");
    if (nuevo == EstadoTurno.CONFIRMADO
        && t.estado() != EstadoTurno.CONFIRMADO
        && !t.fechaHoraFin().isAfter(ahora()))
      throw ReglaException.conflicto("Una reserva vencida ya no puede confirmarse.");
    if ((nuevo == EstadoTurno.REALIZADO || nuevo == EstadoTurno.AUSENTE)
        && t.fechaHoraInicio().isAfter(ahora()))
      throw ReglaException.conflicto("Todavía no llegó la hora de este turno.");
    var cambiado = repo.cambiarEstado(id, nuevo);
    if (t.estado() != nuevo) registrarAviso(cambiado, nuevo.name(), null);
    return cambiado;
  }

  @Transactional
  public Turno reprogramar(long id, OffsetDateTime inicio) {
    repo.bloquearAgenda();
    var t = repo.turno(id);
    if (!t.estado().ocupaHorario())
      throw ReglaException.conflicto("Sólo se reprograman turnos pendientes o confirmados.");
    var cambiado =
        repo.reprogramar(id, inicio, validarHorario(servicioActivo(t.servicioId()), inicio, id));
    if (!t.fechaHoraInicio().toInstant().equals(inicio.toInstant()))
      registrarAviso(cambiado, "REPROGRAMADO", t.fechaHoraInicio());
    return cambiado;
  }

  @Transactional
  public Servicio guardarServicio(Long id, ServicioDatos d) {
    return repo.guardarServicio(id, d);
  }

  @Transactional
  public Paciente guardarPaciente(Long id, PacienteDatos d) {
    repo.bloquearAgenda();
    return repo.guardarPaciente(id, d, normalizarTelefono(d.telefono()));
  }

  @Transactional
  public void guardarFranjas(List<FranjaDatos> nuevas) {
    repo.bloquearAgenda();
    for (int i = 0; i < nuevas.size(); i++) {
      var a = nuevas.get(i);
      if (!a.horaFin().isAfter(a.horaInicio())
          || a.horaInicio().getSecond() != 0
          || a.horaFin().getSecond() != 0
          || a.horaInicio().getNano() != 0
          || a.horaFin().getNano() != 0)
        throw ReglaException.invalido(
            "Revisá el inicio y fin de cada franja; deben expresarse en minutos completos.");
      for (int j = i + 1; j < nuevas.size(); j++) {
        var b = nuevas.get(j);
        if (a.diaSemana() == b.diaSemana()
            && a.horaInicio().isBefore(b.horaFin())
            && a.horaFin().isAfter(b.horaInicio()))
          throw ReglaException.conflicto("Las franjas del mismo día no pueden superponerse.");
      }
    }
    for (var t : repo.futurosActivos(ahora()))
      if (nuevas.stream()
          .noneMatch(
              f ->
                  entra(
                      t.fechaHoraInicio(),
                      t.fechaHoraFin(),
                      f.diaSemana(),
                      f.horaInicio(),
                      f.horaFin(),
                      false)))
        throw ReglaException.conflicto(
            "La configuración deja turnos existentes fuera de horario. Reprogramalos o cancelalos"
                + " primero.");
    repo.reemplazarFranjas(nuevas);
  }

  @Transactional
  public void agregarExcepcion(ExcepcionDatos d) {
    repo.bloquearAgenda();
    if (d.fechaFin().isBefore(d.fechaInicio()))
      throw ReglaException.invalido("El fin no puede ser anterior al inicio.");
    if (repo.futurosActivos(ahora()).stream()
        .anyMatch(
            t -> {
              var f = t.fechaHoraInicio().atZoneSameInstant(zona).toLocalDate();
              return !f.isBefore(d.fechaInicio()) && !f.isAfter(d.fechaFin());
            }))
      throw ReglaException.conflicto(
          "Hay turnos en esas fechas. Reprogramalos o cancelalos antes de bloquearlas.");
    repo.agregarExcepcion(d);
  }

  @Transactional
  public void quitarExcepcion(long id) {
    repo.bloquearAgenda();
    repo.quitarExcepcion(id);
  }

  @Transactional
  public void marcarRecordatorio(long id) {
    repo.bloquearAgenda();
    var t = repo.turno(id);
    if (t.estado() != EstadoTurno.CONFIRMADO
        || !t.aceptaRecordatorioWhatsapp()
        || !t.fechaHoraInicio().isAfter(ahora()))
      throw ReglaException.conflicto("Este turno no admite recordatorios.");
    repo.marcarEnviado(id);
  }

  @Scheduled(fixedDelayString = "${app.cierre-intervalo-ms:60000}", initialDelay = 60000)
  @Transactional
  public void cerrarVencidos() {
    repo.bloquearAgenda();
    repo.cerrarVencidos();
  }

  private void registrarAviso(Turno t, String tipo, OffsetDateTime anterior) {
    var formato =
        java.time.format.DateTimeFormatter.ofPattern(
            "dd/MM/yyyy 'a las' HH:mm", Locale.forLanguageTag("es-AR"));
    String fecha = formato.format(t.fechaHoraInicio().atZoneSameInstant(zona));
    String detalle =
        switch (tipo) {
          case "CONFIRMADO" ->
              "Tu turno de " + t.servicioNombre() + " para el " + fecha + " quedó confirmado.";
          case "CANCELADO" ->
              "Tu turno de "
                  + t.servicioNombre()
                  + " para el "
                  + fecha
                  + " fue cancelado. Podés comunicarte con el consultorio para coordinar otro"
                  + " horario.";
          case "REPROGRAMADO" ->
              "Tu turno de "
                  + t.servicioNombre()
                  + " del "
                  + formato.format(anterior.atZoneSameInstant(zona))
                  + " fue reprogramado para el "
                  + fecha
                  + "."
                  + (t.estado() == EstadoTurno.PENDIENTE
                      ? " Sigue pendiente de confirmación."
                      : " Queda confirmado.");
          case "REALIZADO" ->
              "Registramos como realizado tu turno de "
                  + t.servicioNombre()
                  + " del "
                  + fecha
                  + ". Gracias por tu visita.";
          case "AUSENTE" ->
              "Registramos tu ausencia al turno de "
                  + t.servicioNombre()
                  + " del "
                  + fecha
                  + ". Comunicate con el consultorio si necesitás coordinar otro horario.";
          default ->
              "Registramos tu solicitud de turno de "
                  + t.servicioNombre()
                  + " para el "
                  + fecha
                  + ". Está pendiente de confirmación.";
        };
    repo.insertarAviso(
        t.id(),
        tipo,
        t.telefono(),
        "Hola "
            + t.pacienteNombre()
            + ". "
            + detalle
            + " Referencia #"
            + t.id()
            + ". Horario del consultorio (Ushuaia).");
  }

  @Transactional
  public void marcarAviso(long id) {
    repo.bloquearAgenda();
    repo.marcarAviso(id);
  }

  @Transactional
  public void recibirMensaje(MensajeDatos d) {
    repo.insertarMensaje(d, normalizarTelefono(d.telefono()));
  }

  @Transactional
  public void marcarMensaje(long id) {
    repo.marcarMensaje(id);
  }

  private Servicio servicioActivo(long id) {
    var s = repo.servicio(id);
    if (!s.activo()) throw ReglaException.conflicto("El servicio está inactivo.");
    return s;
  }

  private OffsetDateTime validarHorario(Servicio s, OffsetDateTime inicio, Long excluir) {
    var fecha = inicio.atZoneSameInstant(zona).toLocalDate();
    validarFecha(fecha);
    if (!inicio.isAfter(ahora()))
      throw ReglaException.invalido("La reserva debe ser para un horario futuro.");
    var fin = inicio.plusMinutes(s.duracionMinutos());
    if (estaBloqueado(fecha))
      throw ReglaException.conflicto("La agenda está bloqueada para esa fecha.");
    if (repo.franjas().stream()
        .noneMatch(f -> entra(inicio, fin, f.diaSemana(), f.horaInicio(), f.horaFin(), true)))
      throw ReglaException.conflicto(
          "El turno completo debe entrar en una franja y comenzar en un horario disponible.");
    if (repo.seSolapa(inicio, fin, excluir))
      throw ReglaException.conflicto("Ese horario ya está ocupado. Elegí otro.");
    return fin;
  }

  private boolean entra(
      OffsetDateTime inicio,
      OffsetDateTime fin,
      DayOfWeek dia,
      LocalTime desde,
      LocalTime hasta,
      boolean alinear) {
    var a = inicio.atZoneSameInstant(zona);
    var b = fin.atZoneSameInstant(zona);
    return a.getDayOfWeek() == dia
        && a.toLocalDate().equals(b.toLocalDate())
        && !a.toLocalTime().isBefore(desde)
        && !b.toLocalTime().isAfter(hasta)
        && (!alinear || (a.getMinute() % 30 == 0 && a.getSecond() == 0 && a.getNano() == 0));
  }

  private LocalTime primerHorario(LocalTime inicio) {
    int minutos = inicio.getHour() * 60 + inicio.getMinute();
    int alineado = ((minutos + 29) / 30) * 30;
    // Una franja que empieza después de 23:30 no tiene inicios posibles.
    return alineado >= 1440 ? LocalTime.MAX : LocalTime.of(alineado / 60, alineado % 60);
  }

  private void validarFecha(LocalDate f) {
    var hoy = LocalDate.now(clock.withZone(zona));
    if (f.isBefore(hoy) || f.isAfter(hoy.plusDays(180)))
      throw ReglaException.invalido("Elegí una fecha entre hoy y los próximos 180 días.");
  }

  private boolean estaBloqueado(LocalDate f) {
    return repo.excepciones().stream()
        .anyMatch(e -> !f.isBefore(e.fechaInicio()) && !f.isAfter(e.fechaFin()));
  }

  public static String normalizarTelefono(String telefono) {
    if (!telefono.matches("[+0-9() .-]+"))
      throw ReglaException.invalido("El teléfono contiene caracteres inválidos.");
    var digitos = telefono.replaceAll("[^0-9]", "");
    if (digitos.length() < 8 || digitos.length() > 15)
      throw ReglaException.invalido("El teléfono debe tener entre 8 y 15 dígitos.");
    return digitos;
  }
}
