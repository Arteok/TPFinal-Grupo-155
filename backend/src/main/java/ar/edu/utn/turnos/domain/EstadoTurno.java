package ar.edu.utn.turnos.domain;

public enum EstadoTurno {
  PENDIENTE,
  CONFIRMADO,
  CANCELADO,
  REALIZADO,
  AUSENTE;

  public boolean ocupaHorario() {
    return this == PENDIENTE || this == CONFIRMADO;
  }

  public boolean puedeCambiarA(EstadoTurno siguiente) {
    return this == siguiente
        || (this == PENDIENTE && (siguiente == CONFIRMADO || siguiente == CANCELADO))
        || (this == CONFIRMADO
            && (siguiente == REALIZADO || siguiente == AUSENTE || siguiente == CANCELADO));
  }
}
