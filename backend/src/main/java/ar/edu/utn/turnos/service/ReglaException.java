package ar.edu.utn.turnos.service;

import org.springframework.http.HttpStatus;

public class ReglaException extends RuntimeException {
  private final HttpStatus status;

  public ReglaException(HttpStatus status, String mensaje) {
    super(mensaje);
    this.status = status;
  }

  public HttpStatus status() {
    return status;
  }

  public static ReglaException conflicto(String mensaje) {
    return new ReglaException(HttpStatus.CONFLICT, mensaje);
  }

  public static ReglaException invalido(String mensaje) {
    return new ReglaException(HttpStatus.BAD_REQUEST, mensaje);
  }

  public static ReglaException noExiste(String mensaje) {
    return new ReglaException(HttpStatus.NOT_FOUND, mensaje);
  }
}
