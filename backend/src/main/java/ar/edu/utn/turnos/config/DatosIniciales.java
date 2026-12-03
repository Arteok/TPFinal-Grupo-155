package ar.edu.utn.turnos.config;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DatosIniciales implements ApplicationRunner {
  private final JdbcTemplate db;
  private final PasswordEncoder encoder;
  private final String email, password, nombre, apellido;
  private final boolean demo;

  public DatosIniciales(
      JdbcTemplate db,
      PasswordEncoder encoder,
      @Value("${app.bootstrap.email}") String email,
      @Value("${app.bootstrap.password}") String password,
      @Value("${app.bootstrap.nombre}") String nombre,
      @Value("${app.bootstrap.apellido}") String apellido,
      @Value("${app.bootstrap.demo}") boolean demo) {
    this.db = db;
    this.encoder = encoder;
    this.email = email;
    this.password = password;
    this.nombre = nombre;
    this.apellido = apellido;
    this.demo = demo;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    db.execute("LOCK TABLE profesional IN EXCLUSIVE MODE");
    if (db.queryForObject("SELECT count(*) FROM profesional", Long.class) > 0) return;
    if (password.length() < 12 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
      throw new IllegalStateException(
          "Primer inicio: configurá ADMIN_EMAIL y ADMIN_PASSWORD (mínimo 12 caracteres).");
    long p =
        db.queryForObject(
            "INSERT INTO profesional(nombre,apellido,email,password_hash) VALUES(?,?,?,?) RETURNING"
                + " id",
            Long.class,
            nombre,
            apellido,
            email.strip().toLowerCase(Locale.ROOT),
            encoder.encode(password));
    long a =
        db.queryForObject(
            "INSERT INTO agenda(profesional_id) VALUES(?) RETURNING id", Long.class, p);
    if (demo) {
      for (var dia : List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"))
        db.update(
            "INSERT INTO agenda_config(dia_semana,hora_inicio,hora_fin,agenda_id)"
                + " VALUES(?,'09:00','18:00',?)",
            dia,
            a);
      db.update(
          "INSERT INTO servicio(nombre,descripcion,duracion_minutos,precio,profesional_id)"
              + " VALUES(?,?,?,?,?)",
          "Consulta podológica",
          "Evaluación y cuidado preventivo de los pies.",
          30,
          15000,
          p);
      db.update(
          "INSERT INTO servicio(nombre,descripcion,duracion_minutos,precio,profesional_id)"
              + " VALUES(?,?,?,?,?)",
          "Tratamiento podológico",
          "Atención integral según la evaluación profesional.",
          60,
          25000,
          p);
    }
  }
}
