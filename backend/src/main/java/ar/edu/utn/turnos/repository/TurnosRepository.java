package ar.edu.utn.turnos.repository;

import ar.edu.utn.turnos.domain.EstadoTurno;
import ar.edu.utn.turnos.domain.Modelo.*;
import ar.edu.utn.turnos.dto.Solicitudes.*;
import ar.edu.utn.turnos.service.ReglaException;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class TurnosRepository {
  private final JdbcTemplate db;

  public TurnosRepository(JdbcTemplate db) {
    this.db = db;
  }

  public long agendaId() {
    return db.queryForObject("SELECT id FROM agenda WHERE activo ORDER BY id LIMIT 1", Long.class);
  }

  public long bloquearAgenda() {
    return db.queryForObject(
        "SELECT id FROM agenda WHERE activo ORDER BY id LIMIT 1 FOR UPDATE", Long.class);
  }

  public List<Servicio> servicios(boolean activos) {
    return db.query(
        "SELECT s.* FROM servicio s JOIN agenda a ON a.profesional_id=s.profesional_id WHERE a.id=?"
            + " "
            + (activos ? "AND s.activo " : "")
            + "ORDER BY s.id",
        SERVICIO,
        agendaId());
  }

  public Servicio servicio(long id) {
    return servicios(false).stream()
        .filter(s -> s.id() == id)
        .findFirst()
        .orElseThrow(() -> ReglaException.noExiste("El servicio no existe."));
  }

  public Servicio guardarServicio(Long id, ServicioDatos d) {
    long agenda = bloquearAgenda();
    if (id == null)
      id =
          db.queryForObject(
              "INSERT INTO"
                  + " servicio(nombre,descripcion,duracion_minutos,precio,activo,profesional_id)"
                  + " SELECT ?,?,?,?,?,profesional_id FROM agenda WHERE id=? RETURNING id",
              Long.class,
              d.nombre().strip(),
              d.descripcion(),
              d.duracionMinutos(),
              d.precio(),
              d.activo(),
              agenda);
    else {
      servicio(id);
      db.update(
          "UPDATE servicio SET nombre=?,descripcion=?,duracion_minutos=?,precio=?,activo=? WHERE"
              + " id=?",
          d.nombre().strip(),
          d.descripcion(),
          d.duracionMinutos(),
          d.precio(),
          d.activo(),
          id);
    }
    return servicio(id);
  }

  public List<Paciente> pacientes(String texto) {
    String patron =
        "%"
            + texto
                .strip()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            + "%";
    return db.query(
        "SELECT * FROM paciente WHERE lower(nombre || ' ' || apellido || ' ' || telefono) LIKE ?"
            + " ORDER BY apellido,nombre,id LIMIT 200",
        PACIENTE,
        patron);
  }

  public Paciente paciente(long id) {
    return db.query("SELECT * FROM paciente WHERE id=?", PACIENTE, id).stream()
        .findFirst()
        .orElseThrow(() -> ReglaException.noExiste("El paciente no existe."));
  }

  public Paciente guardarPaciente(Long id, PacienteDatos d, String telefono) {
    if (id == null)
      id =
          db.queryForObject(
              "INSERT INTO paciente(nombre,apellido,telefono,activo) VALUES(?,?,?,?) RETURNING id",
              Long.class,
              d.nombre().strip(),
              d.apellido().strip(),
              telefono,
              d.activo());
    else {
      paciente(id);
      db.update(
          "UPDATE paciente SET nombre=?,apellido=?,telefono=?,activo=? WHERE id=?",
          d.nombre().strip(),
          d.apellido().strip(),
          telefono,
          d.activo(),
          id);
    }
    return paciente(id);
  }

  public Paciente encontrarOCrearPaciente(String nombre, String apellido, String telefono) {
    var lista =
        db.query(
            "SELECT * FROM paciente WHERE activo AND lower(nombre)=lower(?) AND"
                + " lower(apellido)=lower(?) AND telefono=? ORDER BY id LIMIT 1",
            PACIENTE,
            nombre.strip(),
            apellido.strip(),
            telefono);
    return lista.isEmpty()
        ? guardarPaciente(null, new PacienteDatos(nombre, apellido, telefono, true), telefono)
        : lista.getFirst();
  }

  public List<Franja> franjas() {
    return db
        .query(
            "SELECT * FROM agenda_config WHERE agenda_id=? AND activo",
            (r, n) ->
                new Franja(
                    r.getLong("id"),
                    DayOfWeek.valueOf(r.getString("dia_semana")),
                    r.getObject("hora_inicio", LocalTime.class),
                    r.getObject("hora_fin", LocalTime.class),
                    r.getBoolean("activo")),
            agendaId())
        .stream()
        .sorted(Comparator.comparing(Franja::diaSemana).thenComparing(Franja::horaInicio))
        .toList();
  }

  public List<Excepcion> excepciones() {
    return db.query(
        "SELECT * FROM excepcion_agenda WHERE agenda_id=? AND activo ORDER BY fecha_inicio",
        (r, n) ->
            new Excepcion(
                r.getLong("id"),
                r.getObject("fecha_inicio", LocalDate.class),
                r.getObject("fecha_fin", LocalDate.class),
                r.getString("motivo"),
                r.getBoolean("activo")),
        agendaId());
  }

  public void reemplazarFranjas(List<FranjaDatos> nuevas) {
    long agenda = bloquearAgenda();
    db.update("UPDATE agenda_config SET activo=false WHERE agenda_id=?", agenda);
    for (var f : nuevas)
      db.update(
          "INSERT INTO agenda_config(dia_semana,hora_inicio,hora_fin,agenda_id) VALUES(?,?,?,?)",
          f.diaSemana().name(),
          f.horaInicio(),
          f.horaFin(),
          agenda);
  }

  public void agregarExcepcion(ExcepcionDatos d) {
    db.update(
        "INSERT INTO excepcion_agenda(fecha_inicio,fecha_fin,motivo,agenda_id) VALUES(?,?,?,?)",
        d.fechaInicio(),
        d.fechaFin(),
        d.motivo(),
        agendaId());
  }

  public void quitarExcepcion(long id) {
    if (db.update(
            "UPDATE excepcion_agenda SET activo=false WHERE id=? AND agenda_id=? AND activo",
            id,
            agendaId())
        == 0) throw ReglaException.noExiste("La excepción no existe.");
  }

  private static final String TURNOS =
      "SELECT t.*,p.nombre paciente_nombre,p.apellido paciente_apellido,p.telefono,s.nombre"
          + " servicio_nombre FROM turno t JOIN paciente p ON p.id=t.paciente_id JOIN servicio s ON"
          + " s.id=t.servicio_id ";

  public List<Turno> turnos(OffsetDateTime desde, OffsetDateTime hasta, Long pacienteId) {
    if (pacienteId != null)
      return db.query(
          TURNOS
              + "WHERE t.agenda_id=? AND t.paciente_id=? ORDER BY t.fecha_hora_inicio DESC LIMIT"
              + " 500",
          TURNO,
          agendaId(),
          pacienteId);
    return db.query(
        TURNOS
            + "WHERE t.agenda_id=? AND t.fecha_hora_inicio>=? AND t.fecha_hora_inicio<? ORDER BY"
            + " t.fecha_hora_inicio",
        TURNO,
        agendaId(),
        desde,
        hasta);
  }

  public List<Turno> futurosActivos(OffsetDateTime ahora) {
    return db.query(
        TURNOS
            + "WHERE t.agenda_id=? AND t.estado IN ('PENDIENTE','CONFIRMADO') AND"
            + " t.fecha_hora_fin>?",
        TURNO,
        agendaId(),
        ahora);
  }

  public Turno turno(long id) {
    return db.query(TURNOS + "WHERE t.id=? AND t.agenda_id=?", TURNO, id, agendaId()).stream()
        .findFirst()
        .orElseThrow(() -> ReglaException.noExiste("El turno no existe."));
  }

  public boolean seSolapa(OffsetDateTime inicio, OffsetDateTime fin, Long excluir) {
    return Boolean.TRUE.equals(
        db.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM turno WHERE agenda_id=? AND estado IN"
                + " ('PENDIENTE','CONFIRMADO') AND fecha_hora_inicio<? AND fecha_hora_fin>? AND"
                + " id<>?)",
            Boolean.class,
            agendaId(),
            fin,
            inicio,
            excluir == null ? -1 : excluir));
  }

  public Turno insertarTurno(
      long servicio,
      long paciente,
      OffsetDateTime inicio,
      OffsetDateTime fin,
      String observaciones,
      boolean recordatorio) {
    long id =
        db.queryForObject(
            "INSERT INTO"
                + " turno(agenda_id,servicio_id,paciente_id,fecha_hora_inicio,fecha_hora_fin,observaciones,acepta_recordatorio_whatsapp)"
                + " VALUES(?,?,?,?,?,?,?) RETURNING id",
            Long.class,
            agendaId(),
            servicio,
            paciente,
            inicio,
            fin,
            observaciones,
            recordatorio);
    return turno(id);
  }

  public Turno cambiarEstado(long id, EstadoTurno estado) {
    db.update("UPDATE turno SET estado=? WHERE id=?", estado.name(), id);
    return turno(id);
  }

  public Turno reprogramar(long id, OffsetDateTime inicio, OffsetDateTime fin) {
    db.update(
        "UPDATE turno SET fecha_hora_inicio=?,fecha_hora_fin=?,recordatorio_enviado=false WHERE"
            + " id=?",
        inicio,
        fin,
        id);
    return turno(id);
  }

  public void cerrarVencidos() {
    db.queryForObject("SELECT fn_cerrar_turnos_vencidos()", Long.class);
    db.update(
        "UPDATE aviso_whatsapp a SET descartado=true FROM turno t WHERE a.turno_id=t.id AND"
            + " t.estado='CANCELADO' AND a.tipo<>'CANCELADO' AND a.enviado_en IS NULL");
  }

  public List<Turno> recordatorios(OffsetDateTime ahora) {
    return db.query(
        TURNOS
            + "WHERE t.agenda_id=? AND t.estado='CONFIRMADO' AND t.acepta_recordatorio_whatsapp AND"
            + " NOT t.recordatorio_enviado AND t.fecha_hora_inicio>? AND t.fecha_hora_inicio<=?"
            + " ORDER BY t.fecha_hora_inicio",
        TURNO,
        agendaId(),
        ahora,
        ahora.plusHours(48));
  }

  public void marcarEnviado(long id) {
    db.update("UPDATE turno SET recordatorio_enviado=true WHERE id=?", id);
  }

  public void insertarMensaje(MensajeDatos d, String telefono) {
    db.update(
        "INSERT INTO mensaje_paciente(agenda_id,nombre,telefono,referencia,contenido)"
            + " VALUES(?,?,?,?,?)",
        agendaId(),
        d.nombre().strip(),
        telefono,
        d.referencia() == null ? null : d.referencia().strip(),
        d.contenido().strip());
  }

  public List<MensajePaciente> mensajes() {
    return db.query(
        "SELECT * FROM mensaje_paciente WHERE agenda_id=? ORDER BY leido,fecha_creacion DESC,id"
            + " DESC LIMIT 500",
        (r, n) ->
            new MensajePaciente(
                r.getLong("id"),
                r.getString("nombre"),
                r.getString("telefono"),
                r.getString("referencia"),
                r.getString("contenido"),
                r.getObject("fecha_creacion", OffsetDateTime.class),
                r.getBoolean("leido")),
        agendaId());
  }

  public void marcarMensaje(long id) {
    if (db.update(
            "UPDATE mensaje_paciente SET leido=true WHERE id=? AND agenda_id=?", id, agendaId())
        == 0) throw ReglaException.noExiste("El mensaje no existe.");
  }

  public void insertarAviso(long turnoId, String tipo, String telefono, String mensaje) {
    // Un aviso anterior sin enviar deja de ser vigente cuando cambia el turno.
    db.update(
        "UPDATE aviso_whatsapp SET descartado=true WHERE turno_id=? AND enviado_en IS NULL",
        turnoId);
    db.update(
        "INSERT INTO aviso_whatsapp(turno_id,tipo,telefono,mensaje) VALUES(?,?,?,?)",
        turnoId,
        tipo,
        telefono,
        mensaje);
  }

  public List<AvisoWhatsapp> avisos(Long turnoId, boolean enviados) {
    return db.query(
        "SELECT a.* FROM aviso_whatsapp a JOIN turno t ON t.id=a.turno_id WHERE t.agenda_id=? AND"
            + " NOT a.descartado AND (a.enviado_en IS NOT NULL)=? AND a.turno_id=COALESCE(CAST(? AS"
            + " bigint),a.turno_id) ORDER BY a.id DESC LIMIT 500",
        (r, n) ->
            new AvisoWhatsapp(
                r.getLong("id"),
                r.getLong("turno_id"),
                r.getString("tipo"),
                r.getString("telefono"),
                r.getString("mensaje"),
                r.getObject("fecha_creacion", OffsetDateTime.class),
                r.getObject("enviado_en", OffsetDateTime.class)),
        agendaId(),
        enviados,
        turnoId);
  }

  public void marcarAviso(long id) {
    if (db.update(
            "UPDATE aviso_whatsapp a SET enviado_en=COALESCE(a.enviado_en,now()) FROM turno t WHERE"
                + " a.turno_id=t.id AND t.agenda_id=? AND a.id=? AND NOT a.descartado",
            agendaId(),
            id)
        == 0)
      throw ReglaException.conflicto(
          "El aviso ya no está vigente. Actualizá los avisos del turno.");
  }

  private static final RowMapper<Servicio> SERVICIO =
      (r, n) ->
          new Servicio(
              r.getLong("id"),
              r.getString("nombre"),
              r.getString("descripcion"),
              r.getInt("duracion_minutos"),
              r.getBigDecimal("precio"),
              r.getBoolean("activo"));
  private static final RowMapper<Paciente> PACIENTE =
      (r, n) ->
          new Paciente(
              r.getLong("id"),
              r.getString("nombre"),
              r.getString("apellido"),
              r.getString("telefono"),
              r.getBoolean("activo"),
              fecha(r, "fecha_creacion"));
  private static final RowMapper<Turno> TURNO =
      (r, n) ->
          new Turno(
              r.getLong("id"),
              fecha(r, "fecha_hora_inicio"),
              fecha(r, "fecha_hora_fin"),
              EstadoTurno.valueOf(r.getString("estado")),
              r.getString("observaciones"),
              r.getBoolean("acepta_recordatorio_whatsapp"),
              r.getBoolean("recordatorio_enviado"),
              r.getLong("paciente_id"),
              r.getString("paciente_nombre"),
              r.getString("paciente_apellido"),
              r.getString("telefono"),
              r.getLong("servicio_id"),
              r.getString("servicio_nombre"),
              fecha(r, "fecha_actualizacion"));

  private static OffsetDateTime fecha(ResultSet r, String c) throws SQLException {
    return r.getObject(c, OffsetDateTime.class);
  }
}
