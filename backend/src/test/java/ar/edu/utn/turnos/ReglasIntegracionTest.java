package ar.edu.utn.turnos;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.turnos.domain.EstadoTurno;
import ar.edu.utn.turnos.dto.Solicitudes.*;
import ar.edu.utn.turnos.repository.TurnosRepository;
import ar.edu.utn.turnos.service.*;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
    properties = {
      "app.bootstrap.demo=true",
      "app.bootstrap.email=test@example.com",
      "app.bootstrap.password=Solo-para-pruebas-2026"
    })
@AutoConfigureMockMvc
class ReglasIntegracionTest {
  static final EmbeddedPostgres PG = iniciar();

  static EmbeddedPostgres iniciar() {
    try {
      return EmbeddedPostgres.builder()
          .setPort(0)
          .setServerConfig("unix_socket_directories", "")
          .start();
    } catch (IOException e) {
      throw new ExceptionInInitializerError(e);
    }
  }

  @DynamicPropertySource
  static void postgres(DynamicPropertyRegistry r) {
    r.add("spring.datasource.url", () -> PG.getJdbcUrl("postgres", "postgres"));
    r.add("spring.datasource.username", () -> "postgres");
    r.add("spring.datasource.password", () -> "");
  }

  @Autowired TurnosService service;
  @Autowired TurnosRepository repo;
  @Autowired JdbcTemplate db;
  @Autowired MockMvc mvc;
  long servicio;
  OffsetDateTime lunes;

  @BeforeEach
  void preparar() {
    db.update("DELETE FROM aviso_whatsapp");
    db.update("DELETE FROM mensaje_paciente");
    db.update("DELETE FROM turno");
    db.update("DELETE FROM paciente");
    db.update("DELETE FROM excepcion_agenda");
    db.update("DELETE FROM agenda_config");
    db.update("UPDATE servicio SET activo=true,duracion_minutos=30");
    servicio = repo.servicios(true).getFirst().id();
    lunes =
        LocalDate.now(ZoneId.of(service.zonaHoraria()))
            .plusDays(2)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
            .atTime(9, 0)
            .atZone(ZoneId.of(service.zonaHoraria()))
            .toOffsetDateTime();
    service.guardarFranjas(
        List.of(new FranjaDatos(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(18, 0))));
  }

  ReservaPublica reserva(OffsetDateTime inicio) {
    return new ReservaPublica(servicio, inicio, "Ana", "Prueba", "+54 9 2901 123456", true);
  }

  @Test
  void calculaFinYDisponibilidad() {
    var t = service.reservar(reserva(lunes));
    assertThat(t.fechaHoraFin().toInstant()).isEqualTo(lunes.plusMinutes(30).toInstant());
    assertThat(service.disponibilidad(servicio, lunes.toLocalDate()))
        .noneMatch(s -> s.toInstant().equals(lunes.plusMinutes(15).toInstant()));
  }

  @Test
  void rechazaSolapamiento() {
    db.update("UPDATE servicio SET duracion_minutos=60 WHERE id=?", servicio);
    service.reservar(reserva(lunes));
    assertThatThrownBy(() -> service.reservar(reserva(lunes.plusMinutes(30))))
        .isInstanceOf(ReglaException.class)
        .hasMessageContaining("ocupado");
  }

  @Test
  void permiteContiguos() {
    service.reservar(reserva(lunes));
    assertThat(service.reservar(reserva(lunes.plusMinutes(30)))).isNotNull();
  }

  @Test
  void rechazaFueraDeFranja() {
    for (var h :
        List.of(lunes.minusMinutes(15), lunes.withHour(17).withMinute(45), lunes.plusMinutes(7)))
      assertThatThrownBy(() -> service.reservar(reserva(h))).isInstanceOf(ReglaException.class);
  }

  @Test
  void rechazaPasadoYLejano() {
    assertThatThrownBy(() -> service.reservar(reserva(lunes.minusYears(1))))
        .isInstanceOf(ReglaException.class);
    assertThatThrownBy(() -> service.reservar(reserva(lunes.plusYears(1))))
        .isInstanceOf(ReglaException.class);
  }

  @Test
  void excepcionBloquea() {
    service.agregarExcepcion(
        new ExcepcionDatos(lunes.toLocalDate(), lunes.toLocalDate(), "Sin atención"));
    assertThat(service.disponibilidad(servicio, lunes.toLocalDate())).isEmpty();
    assertThatThrownBy(() -> service.reservar(reserva(lunes))).isInstanceOf(ReglaException.class);
  }

  @Test
  void noInvalidaReservasExistentes() {
    service.reservar(reserva(lunes));
    assertThatThrownBy(() -> service.guardarFranjas(List.of())).isInstanceOf(ReglaException.class);
    assertThatThrownBy(
            () ->
                service.agregarExcepcion(
                    new ExcepcionDatos(lunes.toLocalDate(), lunes.toLocalDate(), null)))
        .isInstanceOf(ReglaException.class);
    assertThat(repo.franjas()).hasSize(1);
  }

  @Test
  void noSuperponeFranjas() {
    assertThatThrownBy(
            () ->
                service.guardarFranjas(
                    List.of(
                        new FranjaDatos(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                        new FranjaDatos(
                            DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(13, 0)))))
        .isInstanceOf(ReglaException.class);
  }

  @Test
  void cancelacionLiberaYTerminalNoSeReabre() {
    var t = service.reservar(reserva(lunes));
    service.cambiarEstado(t.id(), EstadoTurno.CANCELADO);
    assertThatThrownBy(() -> service.reprogramar(t.id(), lunes.plusHours(1)))
        .isInstanceOf(ReglaException.class);
    assertThatThrownBy(() -> service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO))
        .isInstanceOf(ReglaException.class);
    assertThat(service.reservar(reserva(lunes)).id()).isNotEqualTo(t.id());
  }

  @Test
  void reprogramacionConservaEstado() {
    var t = service.reservar(reserva(lunes));
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    service.marcarRecordatorio(t.id());
    var nuevo = service.reprogramar(t.id(), lunes.plusHours(1));
    assertThat(nuevo.estado()).isEqualTo(EstadoTurno.CONFIRMADO);
    assertThat(nuevo.recordatorioEnviado()).isFalse();
    assertThat(nuevo.fechaHoraFin().toInstant()).isEqualTo(lunes.plusMinutes(90).toInstant());
  }

  @Test
  void descuentaElPropioTurno() {
    var t = service.reservar(reserva(lunes));
    assertThat(service.disponibilidad(servicio, lunes.toLocalDate(), t.id()))
        .anyMatch(s -> s.toInstant().equals(lunes.plusMinutes(30).toInstant()));
    assertThat(service.reprogramar(t.id(), lunes.plusMinutes(30)).fechaHoraInicio().toInstant())
        .isEqualTo(lunes.plusMinutes(30).toInstant());
  }

  @Test
  void filtraRecordatorios() {
    var fecha = LocalDate.now(ZoneId.of(service.zonaHoraria())).plusDays(1);
    service.guardarFranjas(
        List.of(new FranjaDatos(fecha.getDayOfWeek(), LocalTime.of(9, 0), LocalTime.of(18, 0))));
    var inicio = fecha.atTime(9, 0).atZone(ZoneId.of(service.zonaHoraria())).toOffsetDateTime();
    var t = service.reservar(reserva(inicio));
    assertThat(repo.recordatorios(service.ahora())).isEmpty();
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    assertThat(repo.recordatorios(service.ahora())).extracting(x -> x.id()).containsExactly(t.id());
    service.marcarRecordatorio(t.id());
    assertThat(repo.recordatorios(service.ahora())).isEmpty();
    var otro =
        service.reservar(
            new ReservaPublica(
                servicio, inicio.plusHours(1), "Otro", "Paciente", "5492901123457", false));
    service.cambiarEstado(otro.id(), EstadoTurno.CONFIRMADO);
    assertThat(repo.recordatorios(service.ahora())).isEmpty();
  }

  @Test
  void pacientePorCoincidenciaCompleta() {
    var a = service.reservar(reserva(lunes));
    var b = service.reservar(reserva(lunes.plusHours(1)));
    assertThat(a.pacienteId()).isEqualTo(b.pacienteId());
    var c =
        service.reservar(
            new ReservaPublica(
                servicio, lunes.plusHours(2), "Otro", "Familiar", "5492901123456", false));
    assertThat(c.pacienteId()).isNotEqualTo(a.pacienteId());
    assertThatThrownBy(() -> TurnosService.normalizarTelefono("abc123"))
        .isInstanceOf(ReglaException.class);
  }

  @Test
  void servicioInactivo() {
    service.guardarServicio(
        servicio, new ServicioDatos("Inactivo", null, 30, BigDecimal.ZERO, false));
    assertThatThrownBy(() -> service.reservar(reserva(lunes))).isInstanceOf(ReglaException.class);
  }

  @Test
  void cierreIdempotenteConNotaLarga() {
    var t = service.reservar(reserva(lunes));
    service.reprogramar(t.id(), lunes.plusHours(1));
    assertThat(repo.avisos(null, false)).hasSize(1);
    db.update(
        "UPDATE turno SET fecha_hora_inicio=now()-interval '2 hours',fecha_hora_fin=now()-interval"
            + " '1 hour',observaciones=? WHERE id=?",
        "x".repeat(500),
        t.id());
    service.cerrarVencidos();
    service.cerrarVencidos();
    var r = repo.turno(t.id());
    assertThat(r.estado()).isEqualTo(EstadoTurno.CANCELADO);
    assertThat(r.observaciones()).hasSize(500).contains("Cerrado automaticamente");
    assertThat(repo.avisos(null, false)).isEmpty();
  }

  @Test
  void triggerValidaEstado() {
    var t = service.reservar(reserva(lunes));
    assertThatThrownBy(() -> db.update("UPDATE turno SET estado='AUSENTE' WHERE id=?", t.id()))
        .isInstanceOf(org.springframework.dao.DataAccessException.class);
  }

  @Test
  void noAusenteAntesDeHora() {
    var t = service.reservar(reserva(lunes));
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    assertThatThrownBy(() -> service.cambiarEstado(t.id(), EstadoTurno.AUSENTE))
        .isInstanceOf(ReglaException.class);
  }

  @Test
  void doceReservasConcurrentes() throws Exception {
    try (var pool = Executors.newFixedThreadPool(12)) {
      var inicio = new CountDownLatch(1);
      var tareas = new ArrayList<Future<Boolean>>();
      for (int i = 0; i < 12; i++)
        tareas.add(
            pool.submit(
                () -> {
                  inicio.await();
                  try {
                    service.reservar(reserva(lunes));
                    return true;
                  } catch (ReglaException e) {
                    return false;
                  }
                }));
      inicio.countDown();
      int exitos = 0;
      for (var f : tareas) if (f.get(20, TimeUnit.SECONDS)) exitos++;
      assertThat(exitos).isEqualTo(1);
      assertThat(db.queryForObject("SELECT count(*) FROM turno", Integer.class)).isEqualTo(1);
      assertThat(db.queryForObject("SELECT count(*) FROM paciente", Integer.class)).isEqualTo(1);
    }
  }

  @Test
  void seguridadYLogin() throws Exception {
    mvc.perform(get("/api/admin/pacientes")).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/public/reservas").contentType("application/json").content("{}"))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/auth/sesion"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.csrfToken").isNotEmpty())
        .andExpect(jsonPath("$.autenticado").value(false));
    mvc.perform(
            post("/api/auth/login")
                .with(csrf())
                .param("email", "test@example.com")
                .param("password", "Solo-para-pruebas-2026"))
        .andExpect(status().isOk());
    mvc.perform(
            post("/api/auth/login")
                .with(csrf())
                .param("email", "test@example.com")
                .param("password", "incorrecta"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void reservaPublicaFiltraYValida() throws Exception {
    String json =
        "{\"servicioId\":%d,\"fechaHoraInicio\":\"%s\",\"nombre\":\"Ana\",\"apellido\":\"Prueba\",\"telefono\":\"5492901123456\",\"aceptaRecordatorioWhatsapp\":true}"
            .formatted(servicio, lunes);
    mvc.perform(
            post("/api/public/reservas").with(csrf()).contentType("application/json").content(json))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.estado").value("PENDIENTE"))
        .andExpect(jsonPath("$.telefono").doesNotExist())
        .andExpect(jsonPath("$.pacienteId").doesNotExist());
    mvc.perform(
            post("/api/admin/servicios")
                .with(user("profesional").roles("PROFESIONAL"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"nombre\":\"\",\"duracionMinutos\":-1,\"precio\":-1}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void busquedaEscapaCaracteresEspeciales() {
    var especial =
        service.guardarPaciente(
            null, new PacienteDatos("Ana\\Sur_100%", "Prueba", "5492901123456", true));
    service.guardarPaciente(null, new PacienteDatos("AnaNormal", "Prueba", "5492901123457", true));
    for (var texto : List.of("\\", "_", "%")) {
      assertThat(repo.pacientes(texto)).extracting(p -> p.id()).containsExactly(especial.id());
    }
  }

  @Test
  void concurrenciaConIniciosDistintosSuperpuestos() throws Exception {
    db.update("UPDATE servicio SET duracion_minutos=60 WHERE id=?", servicio);
    try (var pool = Executors.newFixedThreadPool(12)) {
      var inicio = new CountDownLatch(1);
      var tareas = new ArrayList<Future<Boolean>>();
      for (int i = 0; i < 12; i++) {
        var horario = lunes.plusMinutes((i % 2) * 30);
        tareas.add(
            pool.submit(
                () -> {
                  inicio.await();
                  try {
                    service.reservar(reserva(horario));
                    return true;
                  } catch (ReglaException e) {
                    return false;
                  }
                }));
      }
      inicio.countDown();
      int exitos = 0;
      for (var f : tareas) if (f.get(20, TimeUnit.SECONDS)) exitos++;
      assertThat(exitos).isEqualTo(1);
      assertThat(db.queryForObject("SELECT count(*) FROM turno", Integer.class)).isEqualTo(1);
    }
  }

  @Test
  void reprogramacionFallidaConservaDatos() {
    var original = service.reservar(reserva(lunes));
    service.cambiarEstado(original.id(), EstadoTurno.CONFIRMADO);
    service.marcarRecordatorio(original.id());
    service.reservar(reserva(lunes.plusHours(1)));
    assertThatThrownBy(() -> service.reprogramar(original.id(), lunes.plusHours(1)))
        .isInstanceOf(ReglaException.class);
    var conservado = repo.turno(original.id());
    assertThat(conservado.fechaHoraInicio().toInstant()).isEqualTo(lunes.toInstant());
    assertThat(conservado.estado()).isEqualTo(EstadoTurno.CONFIRMADO);
    assertThat(conservado.recordatorioEnviado()).isTrue();
  }

  @Test
  void respetaCierreYRecesoEntreFranjas() {
    service.guardarFranjas(
        List.of(
            new FranjaDatos(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0)),
            new FranjaDatos(DayOfWeek.MONDAY, LocalTime.of(14, 0), LocalTime.of(18, 0))));
    assertThat(service.reservar(reserva(lunes.plusMinutes(150))).fechaHoraFin().toInstant())
        .isEqualTo(lunes.plusHours(3).toInstant());
    assertThatThrownBy(() -> service.reservar(reserva(lunes.plusMinutes(165))))
        .isInstanceOf(ReglaException.class);
    assertThatThrownBy(() -> service.reservar(reserva(lunes.plusHours(3))))
        .isInstanceOf(ReglaException.class);
    assertThat(service.reservar(reserva(lunes.plusHours(5)))).isNotNull();
  }

  @Test
  void mismoInstanteEnUtcNoDuplicaReserva() {
    service.reservar(reserva(lunes));
    assertThatThrownBy(() -> service.reservar(reserva(lunes.withOffsetSameInstant(ZoneOffset.UTC))))
        .isInstanceOf(ReglaException.class);
  }

  @Test
  void grillaMediaHoraInclusoFranjaDesalineada() {
    service.guardarFranjas(
        List.of(new FranjaDatos(DayOfWeek.MONDAY, LocalTime.of(9, 15), LocalTime.of(12, 0))));
    var libres = service.disponibilidad(servicio, lunes.toLocalDate());
    assertThat(libres)
        .hasSize(5)
        .allMatch(h -> h.atZoneSameInstant(ZoneId.of(service.zonaHoraria())).getMinute() % 30 == 0);
    assertThat(libres.getFirst().toInstant()).isEqualTo(lunes.plusMinutes(30).toInstant());
    assertThatThrownBy(() -> service.reservar(reserva(lunes.plusMinutes(15))))
        .isInstanceOf(ReglaException.class);
    var t = service.reservar(reserva(lunes.plusMinutes(30)));
    assertThatThrownBy(() -> service.reprogramar(t.id(), lunes.plusMinutes(75)))
        .isInstanceOf(ReglaException.class);
  }

  @Test
  void conservaReservasPreviasFueraDeGrilla() {
    var t = service.reservar(reserva(lunes));
    db.update(
        "UPDATE turno SET fecha_hora_inicio=?,fecha_hora_fin=? WHERE id=?",
        lunes.plusMinutes(15),
        lunes.plusMinutes(45),
        t.id());
    assertThat(service.disponibilidad(servicio, lunes.toLocalDate()))
        .noneMatch(
            h ->
                h.toInstant().equals(lunes.toInstant())
                    || h.toInstant().equals(lunes.plusMinutes(30).toInstant()));
    assertThat(service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO).estado())
        .isEqualTo(EstadoTurno.CONFIRMADO);
  }

  @Test
  void avisosPersistenYNoSeMarcanAlConsultarlos() {
    var t = service.reservar(reserva(lunes));
    assertThat(repo.avisos(null, false)).isEmpty();
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    var a = repo.avisos(t.id(), false).getFirst();
    assertThat(a.tipo()).isEqualTo("CONFIRMADO");
    assertThat(a.mensaje()).contains("confirmado", "09:00", "#" + t.id());
    assertThat(a.enviadoEn()).isNull();
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    assertThat(repo.avisos(null, false)).hasSize(1);
    service.marcarAviso(a.id());
    service.marcarAviso(a.id());
    assertThat(repo.avisos(null, false)).isEmpty();
    assertThat(repo.avisos(null, true)).hasSize(1).allMatch(x -> x.enviadoEn() != null);
    service.reprogramar(t.id(), lunes.plusHours(1));
    var repro = repo.avisos(null, false).getFirst();
    assertThat(repro.mensaje()).contains("09:00", "10:00", "Queda confirmado");
    service.cambiarEstado(t.id(), EstadoTurno.CANCELADO);
    assertThat(repo.avisos(null, false)).hasSize(1).allMatch(x -> x.tipo().equals("CANCELADO"));
    assertThatThrownBy(() -> service.marcarAviso(repro.id())).isInstanceOf(ReglaException.class);
    assertThat(repo.avisos(null, true)).hasSize(1);
  }

  @Test
  void falloNoCreaAvisoYReprogramacionPendienteEsClara() {
    var t =
        service.reservar(
            new ReservaPublica(servicio, lunes, "Ana", "Prueba", "5492901123456", false));
    service.reservar(reserva(lunes.plusHours(1)));
    assertThatThrownBy(() -> service.reprogramar(t.id(), lunes.plusHours(1)))
        .isInstanceOf(ReglaException.class);
    assertThat(repo.avisos(null, false)).isEmpty();
    service.reprogramar(t.id(), lunes.plusHours(2));
    assertThat(repo.avisos(t.id(), false).getFirst().mensaje())
        .contains("Sigue pendiente de confirmación");
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    assertThat(repo.avisos(t.id(), false)).hasSize(1);
    assertThat(repo.recordatorios(service.ahora())).isEmpty();
  }

  @Test
  void mensajesPrivadosValidacionYLecturaPersistente() throws Exception {
    String body =
        """
{"nombre":"Paciente Prueba","telefono":"+54 9 2901 123456","referencia":"#23","contenido":"Cambiar turno <script>alert(1)</script>"}
""";
    mvc.perform(post("/api/public/mensajes").contentType("application/json").content(body))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/api/public/mensajes").with(csrf()).contentType("application/json").content(body))
        .andExpect(status().isCreated())
        .andExpect(content().string(""));
    var m = repo.mensajes().getFirst();
    assertThat(m.telefono()).isEqualTo("5492901123456");
    assertThat(m.leido()).isFalse();
    assertThat(db.queryForObject("SELECT count(*) FROM turno", Integer.class)).isZero();
    mvc.perform(get("/api/admin/mensajes")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/public/mensajes")).andExpect(status().isMethodNotAllowed());
    mvc.perform(get("/api/admin/mensajes").with(user("profesional").roles("PROFESIONAL")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].referencia").value("#23"));
    mvc.perform(
            post("/api/admin/mensajes/" + m.id() + "/leido")
                .with(user("profesional").roles("PROFESIONAL"))
                .with(csrf()))
        .andExpect(status().isNoContent());
    assertThat(repo.mensajes().getFirst().leido()).isTrue();
    for (String invalido :
        List.of(
            body.replace("Paciente Prueba", " "),
            body.replace("+54 9 2901 123456", "abc"),
            body.replace("Cambiar turno <script>alert(1)</script>", "x".repeat(1001))))
      mvc.perform(
              post("/api/public/mensajes")
                  .with(csrf())
                  .contentType("application/json")
                  .content(invalido))
          .andExpect(status().isBadRequest());
  }

  @Test
  void avisosRequierenSesionYCsrf() throws Exception {
    var t = service.reservar(reserva(lunes));
    service.cambiarEstado(t.id(), EstadoTurno.CONFIRMADO);
    var a = repo.avisos(t.id(), false).getFirst();
    mvc.perform(get("/api/admin/avisos")).andExpect(status().isUnauthorized());
    mvc.perform(
            post("/api/admin/avisos/" + a.id() + "/enviado")
                .with(user("profesional").roles("PROFESIONAL")))
        .andExpect(status().isForbidden());
    mvc.perform(
            get("/api/admin/avisos")
                .param("turnoId", String.valueOf(t.id()))
                .with(user("profesional").roles("PROFESIONAL")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].tipo").value("CONFIRMADO"));
    mvc.perform(
            post("/api/admin/avisos/" + a.id() + "/enviado")
                .with(user("profesional").roles("PROFESIONAL"))
                .with(csrf()))
        .andExpect(status().isNoContent());
  }

  static Stream<Arguments> transiciones() {
    return Arrays.stream(EstadoTurno.values())
        .flatMap(
            a ->
                Arrays.stream(EstadoTurno.values())
                    .map(
                        b ->
                            Arguments.of(
                                a,
                                b,
                                a == b
                                    || a == EstadoTurno.PENDIENTE
                                        && (b == EstadoTurno.CONFIRMADO
                                            || b == EstadoTurno.CANCELADO)
                                    || a == EstadoTurno.CONFIRMADO
                                        && Set.of(
                                                EstadoTurno.CANCELADO,
                                                EstadoTurno.REALIZADO,
                                                EstadoTurno.AUSENTE)
                                            .contains(b))));
  }

  @ParameterizedTest
  @MethodSource("transiciones")
  void matrizDeEstados(EstadoTurno a, EstadoTurno b, boolean permite) {
    assertThat(a.puedeCambiarA(b)).isEqualTo(permite);
  }
}
