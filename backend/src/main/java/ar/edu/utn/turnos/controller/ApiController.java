package ar.edu.utn.turnos.controller;

import ar.edu.utn.turnos.domain.Modelo.*;
import ar.edu.utn.turnos.dto.Solicitudes.*;
import ar.edu.utn.turnos.repository.TurnosRepository;
import ar.edu.utn.turnos.service.*;
import jakarta.validation.Valid;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApiController {
  private final TurnosService service;
  private final TurnosRepository repo;

  public ApiController(TurnosService service, TurnosRepository repo) {
    this.service = service;
    this.repo = repo;
  }

  @GetMapping("/auth/sesion")
  public Map<String, Object> sesion(Authentication auth, CsrfToken csrf) {
    boolean ok =
        auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    return Map.of(
        "autenticado",
        ok,
        "email",
        ok ? auth.getName() : "",
        "csrfToken",
        csrf.getToken(),
        "zonaHoraria",
        service.zonaHoraria());
  }

  @GetMapping("/public/servicios")
  public List<Servicio> serviciosPublicos() {
    return repo.servicios(true);
  }

  @GetMapping("/public/disponibilidad")
  public List<OffsetDateTime> disponibilidad(
      @RequestParam long servicioId, @RequestParam LocalDate fecha) {
    return service.disponibilidad(servicioId, fecha);
  }

  @PostMapping("/public/reservas")
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> reservar(@Valid @RequestBody ReservaPublica d) {
    var t = service.reservar(d);
    return Map.of(
        "id",
        t.id(),
        "fechaHoraInicio",
        t.fechaHoraInicio(),
        "fechaHoraFin",
        t.fechaHoraFin(),
        "estado",
        t.estado(),
        "servicioNombre",
        t.servicioNombre());
  }

  @PostMapping("/public/mensajes")
  @ResponseStatus(HttpStatus.CREATED)
  public void recibirMensaje(@Valid @RequestBody MensajeDatos d) {
    service.recibirMensaje(d);
  }

  @GetMapping("/admin/mensajes")
  public List<MensajePaciente> mensajes() {
    return repo.mensajes();
  }

  @PostMapping("/admin/mensajes/{id}/leido")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void leerMensaje(@PathVariable long id) {
    service.marcarMensaje(id);
  }

  @GetMapping("/admin/avisos")
  public List<AvisoWhatsapp> avisos(
      @RequestParam(required = false) Long turnoId,
      @RequestParam(defaultValue = "false") boolean enviados) {
    return repo.avisos(turnoId, enviados);
  }

  @PostMapping("/admin/avisos/{id}/enviado")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void enviarAviso(@PathVariable long id) {
    service.marcarAviso(id);
  }

  @GetMapping("/admin/disponibilidad")
  public List<OffsetDateTime> disponibilidadAdmin(
      @RequestParam long servicioId,
      @RequestParam LocalDate fecha,
      @RequestParam(required = false) Long excluirTurnoId) {
    if (excluirTurnoId != null) repo.turno(excluirTurnoId);
    return service.disponibilidad(servicioId, fecha, excluirTurnoId);
  }

  @GetMapping("/admin/servicios")
  public List<Servicio> servicios() {
    return repo.servicios(false);
  }

  @PostMapping("/admin/servicios")
  @ResponseStatus(HttpStatus.CREATED)
  public Servicio crearServicio(@Valid @RequestBody ServicioDatos d) {
    return service.guardarServicio(null, d);
  }

  @PutMapping("/admin/servicios/{id}")
  public Servicio editarServicio(@PathVariable long id, @Valid @RequestBody ServicioDatos d) {
    return service.guardarServicio(id, d);
  }

  @GetMapping("/admin/pacientes")
  public List<Paciente> pacientes(@RequestParam(defaultValue = "") String q) {
    if (q.length() > 100) throw ReglaException.invalido("La búsqueda es demasiado larga.");
    return repo.pacientes(q);
  }

  @PostMapping("/admin/pacientes")
  @ResponseStatus(HttpStatus.CREATED)
  public Paciente crearPaciente(@Valid @RequestBody PacienteDatos d) {
    return service.guardarPaciente(null, d);
  }

  @PutMapping("/admin/pacientes/{id}")
  public Paciente editarPaciente(@PathVariable long id, @Valid @RequestBody PacienteDatos d) {
    return service.guardarPaciente(id, d);
  }

  @GetMapping("/admin/agenda")
  public Map<String, Object> agenda() {
    return Map.of(
        "zonaHoraria",
        service.zonaHoraria(),
        "franjas",
        repo.franjas(),
        "excepciones",
        repo.excepciones());
  }

  @PutMapping("/admin/agenda/franjas")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void guardarFranjas(@Valid @RequestBody AgendaDatos d) {
    service.guardarFranjas(d.franjas());
  }

  @PostMapping("/admin/agenda/excepciones")
  @ResponseStatus(HttpStatus.CREATED)
  public void excepcion(@Valid @RequestBody ExcepcionDatos d) {
    service.agregarExcepcion(d);
  }

  @DeleteMapping("/admin/agenda/excepciones/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void quitarExcepcion(@PathVariable long id) {
    service.quitarExcepcion(id);
  }

  @GetMapping("/admin/turnos")
  public List<Turno> turnos(
      @RequestParam(required = false) LocalDate desde,
      @RequestParam(required = false) LocalDate hasta,
      @RequestParam(required = false) Long pacienteId) {
    var zona = ZoneId.of(service.zonaHoraria());
    if (desde == null) desde = service.ahora().atZoneSameInstant(zona).toLocalDate();
    if (hasta == null) hasta = desde;
    if (hasta.isBefore(desde) || hasta.isAfter(desde.plusDays(366)))
      throw ReglaException.invalido("El rango debe ser de hasta un año.");
    return repo.turnos(
        desde.atStartOfDay(zona).toOffsetDateTime(),
        hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime(),
        pacienteId);
  }

  @PostMapping("/admin/turnos")
  @ResponseStatus(HttpStatus.CREATED)
  public Turno crearTurno(@Valid @RequestBody TurnoNuevo d) {
    return service.crearTurno(d);
  }

  @PutMapping("/admin/turnos/{id}/estado")
  public Turno estado(@PathVariable long id, @Valid @RequestBody CambioEstado d) {
    return service.cambiarEstado(id, d.estado());
  }

  @PutMapping("/admin/turnos/{id}/reprogramacion")
  public Turno reprogramar(@PathVariable long id, @Valid @RequestBody Reprogramacion d) {
    return service.reprogramar(id, d.fechaHoraInicio());
  }

  @GetMapping("/admin/recordatorios")
  public List<Turno> recordatorios() {
    return repo.recordatorios(service.ahora());
  }

  @PostMapping("/admin/recordatorios/{id}/enviado")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void marcar(@PathVariable long id) {
    service.marcarRecordatorio(id);
  }
}
