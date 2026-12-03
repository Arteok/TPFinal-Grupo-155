import { useState, useEffect } from 'react';
import type { FormEvent } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  Check,
  CheckCircle2,
  CalendarDays,
  Clock3,
  ShieldCheck,
  Footprints,
} from 'lucide-react';
import { Contacto } from './Contacto';
import { api, hoy, hora, fechaLarga, dinero, mensaje } from './api';
import type { Servicio, Reserva } from './types';
export function Publica() {
  const [servicios, setServicios] = useState<Servicio[]>([]),
    [servicio, setServicio] = useState<Servicio>();
  const [paso, setPaso] = useState(0),
    [fecha, setFecha] = useState(hoy()),
    [horarios, setHorarios] = useState<string[]>([]),
    [seleccion, setSeleccion] = useState('');
  const [error, setError] = useState(''),
    [cargando, setCargando] = useState(true),
    [guardando, setGuardando] = useState(false),
    [reserva, setReserva] = useState<Reserva>();
  useEffect(() => {
    let live = true;
    api<Servicio[]>('/public/servicios')
      .then((d) => {
        if (live) setServicios(d);
      })
      .catch((e) => {
        if (live) setError(mensaje(e));
      })
      .finally(() => {
        if (live) setCargando(false);
      });
    return () => {
      live = false;
    };
  }, []);
  useEffect(() => {
    if (paso !== 1 || !servicio || !fecha) return;
    let live = true;
    setCargando(true);
    setSeleccion('');
    setError('');
    api<string[]>(`/public/disponibilidad?servicioId=${servicio.id}&fecha=${fecha}`)
      .then((d) => {
        if (live) setHorarios(d);
      })
      .catch((e) => {
        if (live) {
          setHorarios([]);
          setError(mensaje(e));
        }
      })
      .finally(() => {
        if (live) setCargando(false);
      });
    return () => {
      live = false;
    };
  }, [paso, servicio, fecha]);
  function cambiarPaso(p: number) {
    setError('');
    setPaso(p);
  }
  async function reservar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!servicio || !seleccion || guardando) return;
    const f = new FormData(e.currentTarget);
    setGuardando(true);
    setError('');
    try {
      setReserva(
        await api<Reserva>('/public/reservas', 'POST', {
          servicioId: servicio.id,
          fechaHoraInicio: seleccion,
          nombre: f.get('nombre'),
          apellido: f.get('apellido'),
          telefono: f.get('telefono'),
          aceptaRecordatorioWhatsapp: f.get('recordatorio') === 'on',
        }),
      );
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setGuardando(false);
    }
  }
  if (reserva)
    return (
      <main className="success-page">
        <div className="success-icon">
          <CheckCircle2 size={44} />
        </div>
        <span className="eyebrow">RESERVA REGISTRADA</span>
        <h1>Tu turno está solicitado.</h1>
        <p>La profesional revisará tu solicitud y confirmará el turno.</p>
        <div className="card receipt">
          <strong>{reserva.servicioNombre}</strong>
          <span>{fechaLarga(reserva.fechaHoraInicio)}</span>
          <span className="badge PENDIENTE">Pendiente de confirmación</span>
          <small>Referencia #{reserva.id}</small>
        </div>
        <button
          className="button"
          onClick={() => {
            setReserva(undefined);
            setServicio(undefined);
            setPaso(0);
          }}
        >
          Volver al inicio
        </button>
        <Contacto referencia={`#${reserva.id}`} />
      </main>
    );
  return (
    <main className="public-main">
      <section className="hero">
        <span className="eyebrow">
          <span className="small-dot" />
          RESERVÁ ONLINE
        </span>
        <h1>
          Un momento para
          <br />
          cuidar <em>tus pasos.</em>
        </h1>
        <p>
          Elegí el servicio y encontrá el horario que mejor se adapte a vos. Reservar es simple.
        </p>
        <span className="hero-note">
          <ShieldCheck size={17} />
          Sin crear una cuenta
        </span>
      </section>
      <section className="booking" aria-label="Reserva de turnos">
        <nav className="steps" aria-label="Pasos de la reserva">
          {['Servicio', 'Fecha y horario', 'Tus datos'].map((s, i) => (
            <div
              key={s}
              className={`step ${paso === i ? 'current' : ''} ${paso > i ? 'complete' : ''}`}
            >
              <span>{paso > i ? <Check size={15} /> : i + 1}</span>
              {s}
            </div>
          ))}
        </nav>
        {error && (
          <div className="alert" role="alert">
            {error}
          </div>
        )}
        {paso === 0 && (
          <>
            <div className="section-title">
              <div>
                <span className="eyebrow">01 / ELEGÍ TU ATENCIÓN</span>
                <h2>¿Qué servicio necesitás?</h2>
              </div>
              <span className="muted">Duración y valor orientativo</span>
            </div>
            {cargando ? (
              <p role="status">Cargando servicios…</p>
            ) : servicios.length === 0 ? (
              <div className="empty">No hay servicios disponibles en este momento.</div>
            ) : (
              <div className="service-grid">
                {servicios.map((s) => (
                  <button
                    key={s.id}
                    className={`service-card ${servicio?.id === s.id ? 'selected' : ''}`}
                    onClick={() => setServicio(s)}
                    aria-pressed={servicio?.id === s.id}
                  >
                    <div className="service-top">
                      <span className="service-symbol">
                        <Footprints size={23} />
                      </span>
                      <span className="radio-mark">
                        {servicio?.id === s.id && <Check size={13} />}
                      </span>
                    </div>
                    <h3>{s.nombre}</h3>
                    <p>{s.descripcion}</p>
                    <div className="service-bottom">
                      <span>
                        <Clock3 size={15} />
                        {s.duracionMinutos} min
                      </span>
                      <strong>{dinero(s.precio)}</strong>
                    </div>
                  </button>
                ))}
              </div>
            )}
            <div className="booking-actions">
              <span className="muted">El pago se realiza en el consultorio.</span>
              <button className="button" disabled={!servicio} onClick={() => cambiarPaso(1)}>
                Elegir horario
                <ArrowRight size={17} />
              </button>
            </div>
          </>
        )}
        {paso === 1 && (
          <>
            <div className="section-title">
              <div>
                <span className="eyebrow">02 / ENCONTRÁ TU MOMENTO</span>
                <h2>Fecha y horario</h2>
              </div>
            </div>
            <div className="date-layout">
              <div className="card date-picker">
                <CalendarDays size={24} />
                <label>
                  Fecha de atención
                  <input
                    type="date"
                    min={hoy()}
                    value={fecha}
                    required
                    onChange={(e) => setFecha(e.target.value)}
                  />
                </label>
                <p className="muted">
                  {servicio?.nombre} · {servicio?.duracionMinutos} min
                </p>
              </div>
              <div>
                <h3>Horarios disponibles</h3>
                {cargando ? (
                  <p role="status">Consultando disponibilidad…</p>
                ) : horarios.length === 0 ? (
                  <div className="empty">No hay horarios disponibles. Probá con otra fecha.</div>
                ) : (
                  <div className="slots">
                    {horarios.map((h) => (
                      <button
                        key={h}
                        className={`slot ${seleccion === h ? 'selected' : ''}`}
                        onClick={() => setSeleccion(h)}
                        aria-pressed={seleccion === h}
                      >
                        {hora(h)}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            </div>
            <div className="booking-actions">
              <button className="button ghost" onClick={() => cambiarPaso(0)}>
                <ArrowLeft size={17} />
                Volver
              </button>
              <button
                className="button"
                disabled={!seleccion || cargando}
                onClick={() => cambiarPaso(2)}
              >
                Continuar
                <ArrowRight size={17} />
              </button>
            </div>
          </>
        )}
        {paso === 2 && (
          <>
            <div className="section-title">
              <div>
                <span className="eyebrow">03 / YA CASI ESTÁ</span>
                <h2>Completá tus datos</h2>
              </div>
            </div>
            <div className="summary-strip">
              <CalendarDays size={20} />
              <div>
                <strong>{servicio?.nombre}</strong>
                <span>{fechaLarga(seleccion)}</span>
              </div>
            </div>
            <form onSubmit={reservar}>
              <div className="form-grid">
                <label>
                  Nombre
                  <input name="nombre" autoComplete="given-name" maxLength={100} required />
                </label>
                <label>
                  Apellido
                  <input name="apellido" autoComplete="family-name" maxLength={100} required />
                </label>
                <label className="span-2">
                  Teléfono
                  <input
                    name="telefono"
                    aria-label="Teléfono"
                    type="tel"
                    autoComplete="tel"
                    placeholder="Ej.: +54 9 2901 123456"
                    maxLength={50}
                    required
                  />
                  <small>Incluí código de país y área para recibir avisos por WhatsApp.</small>
                </label>
              </div>
              <label className="checkbox">
                <input type="checkbox" name="recordatorio" />
                <span>Acepto recibir un recordatorio de este turno por WhatsApp.</span>
              </label>
              <p className="muted">
                Usaremos este teléfono para avisarte por WhatsApp si tu turno se confirma, cambia o
                se cancela. La solicitud quedará pendiente hasta que la profesional la confirme.
              </p>
              <div className="booking-actions">
                <button type="button" className="button ghost" onClick={() => cambiarPaso(1)}>
                  <ArrowLeft size={17} />
                  Volver
                </button>
                <button className="button" disabled={guardando}>
                  {guardando ? 'Registrando…' : 'Solicitar turno'}
                  <Check size={17} />
                </button>
              </div>
            </form>
          </>
        )}
      </section>
      <Contacto />
    </main>
  );
}
