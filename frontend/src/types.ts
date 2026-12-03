export interface Servicio {
  id: number;
  nombre: string;
  descripcion: string | null;
  duracionMinutos: number;
  precio: number;
  activo: boolean;
}
export interface Paciente {
  id: number;
  nombre: string;
  apellido: string;
  telefono: string;
  activo: boolean;
  fechaCreacion: string;
}
export type Estado = 'PENDIENTE' | 'CONFIRMADO' | 'CANCELADO' | 'REALIZADO' | 'AUSENTE';
export interface Turno {
  id: number;
  fechaHoraInicio: string;
  fechaHoraFin: string;
  estado: Estado;
  observaciones: string | null;
  pacienteId: number;
  pacienteNombre: string;
  pacienteApellido: string;
  telefono: string;
  servicioId: number;
  servicioNombre: string;
  aceptaRecordatorioWhatsapp: boolean;
  recordatorioEnviado: boolean;
}
export interface Reserva {
  id: number;
  fechaHoraInicio: string;
  fechaHoraFin: string;
  estado: Estado;
  servicioNombre: string;
}
export interface Franja {
  id?: number;
  diaSemana: string;
  horaInicio: string;
  horaFin: string;
}
export interface Excepcion {
  id: number;
  fechaInicio: string;
  fechaFin: string;
  motivo: string | null;
}
export interface Agenda {
  zonaHoraria: string;
  franjas: Franja[];
  excepciones: Excepcion[];
}
export interface Sesion {
  autenticado: boolean;
  email: string;
  csrfToken: string;
  zonaHoraria: string;
}

export interface MensajePaciente {
  id: number;
  nombre: string;
  telefono: string;
  referencia: string | null;
  contenido: string;
  fechaCreacion: string;
  leido: boolean;
}
export interface AvisoWhatsapp {
  id: number;
  turnoId: number;
  tipo: string;
  telefono: string;
  mensaje: string;
  fechaCreacion: string;
  enviadoEn: string | null;
}
