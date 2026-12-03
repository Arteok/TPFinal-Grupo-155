package ar.edu.utn.turnos;

import static org.assertj.core.api.Assertions.*;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class MigracionV3Test {
  @Test
  void actualizaBaseV2SinPerderTurnosNiPacientes() throws Exception {
    try (var pg =
        EmbeddedPostgres.builder()
            .setPort(0)
            .setServerConfig("unix_socket_directories", "")
            .start()) {
      String url = pg.getJdbcUrl("postgres", "postgres");
      Flyway.configure().dataSource(url, "postgres", "").target("2").load().migrate();
      try (var c = pg.getPostgresDatabase().getConnection();
          var sql = c.createStatement()) {
        sql.execute(
            "INSERT INTO profesional(id,nombre,apellido,email,password_hash)"
                + " VALUES(1,'Profesional','Prueba','migracion@example.com','hash-de-prueba')");
        sql.execute("INSERT INTO agenda(id,profesional_id) VALUES(1,1)");
        sql.execute(
            "INSERT INTO paciente(id,nombre,apellido,telefono)"
                + " VALUES(1,'Paciente','Existente','5492901111111')");
        sql.execute(
            "INSERT INTO servicio(id,nombre,duracion_minutos,precio,profesional_id)"
                + " VALUES(1,'Consulta',30,0,1)");
        sql.execute(
            "INSERT INTO"
                + " turno(id,agenda_id,paciente_id,servicio_id,fecha_hora_inicio,fecha_hora_fin)"
                + " VALUES(1,1,1,1,'2027-01-04 09:15:00-03','2027-01-04 09:45:00-03')");
      }
      var resultado = Flyway.configure().dataSource(url, "postgres", "").load().migrate();
      assertThat(resultado.migrationsExecuted).isEqualTo(1);
      try (var c = pg.getPostgresDatabase().getConnection();
          var sql = c.createStatement()) {
        try (var fila =
            sql.executeQuery(
                "SELECT p.nombre,t.estado,extract(minute from t.fecha_hora_inicio) minuto FROM"
                    + " turno t JOIN paciente p ON p.id=t.paciente_id WHERE t.id=1")) {
          assertThat(fila.next()).isTrue();
          assertThat(fila.getString("nombre")).isEqualTo("Paciente");
          assertThat(fila.getString("estado")).isEqualTo("PENDIENTE");
          assertThat(fila.getInt("minuto")).isEqualTo(15);
        }
        for (String tabla : new String[] {"mensaje_paciente", "aviso_whatsapp"}) {
          try (var fila = sql.executeQuery("SELECT count(*) FROM " + tabla)) {
            fila.next();
            assertThat(fila.getLong(1)).isZero();
          }
        }
      }
    }
  }
}
