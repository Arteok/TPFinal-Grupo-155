import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Plus, RefreshCw, CalendarClock } from 'lucide-react';
import { api, hoy, hora, mensaje } from '../api';
import type { Estado, Turno, Servicio, Paciente } from '../types';
import { Avisos } from './Avisos';
import { Modal } from '../Modal';
export function AgendaTurnos() {
  const [fecha, setFecha] = useState(hoy()),
    [turnos, setTurnos] = useState<Turno[]>([]),
    [version, setVersion] = useState(0),
    [error, setError] = useState(''),
    [loading, setLoading] = useState(true),
    [busy, setBusy] = useState(false),
    [avisoTurno, setAvisoTurno] = useState<number>();
  const [modal, setModal] = useState<Turno | 'nuevo'>(),
    [servicios, setServicios] = useState<Servicio[]>([]),
    [pacientes, setPacientes] = useState<Paciente[]>([]),
    [busquedaPaciente, setBusquedaPaciente] = useState(''),
    [pacienteId, setPacienteId] = useState(''),
    [cargandoPacientes, setCargandoPacientes] = useState(false),
    [servicioId, setServicioId] = useState(''),
    [nuevaFecha, setNuevaFecha] = useState(hoy()),
    [slots, setSlots] = useState<string[]>([]),
    [slot, setSlot] = useState(''),
    [slotsLoading, setSlotsLoading] = useState(false);
  useEffect(() => {
    let live = true;
    setLoading(true);
    api<Turno[]>(`/admin/turnos?desde=${fecha}&hasta=${fecha}`)
      .then((d) => {
        if (live) setTurnos(d);
      })
      .catch((e) => {
        if (live) setError(mensaje(e));
      })
      .finally(() => {
        if (live) setLoading(false);
      });
    return () => {
      live = false;
    };
  }, [fecha, version]);
  useEffect(() => {
    if (!modal) return;
    let live = true;
    setSlot('');
    setSlots([]);
    setError('');
    api<Servicio[]>('/admin/servicios')
      .then((d) => {
        if (live) setServicios(d.filter((x) => x.activo));
      })
      .catch((e) => {
        if (live) setError(mensaje(e));
      });
    if (modal !== 'nuevo') setServicioId(String(modal.servicioId));
    return () => {
      live = false;
    };
  }, [modal]);
  useEffect(() => {
    if (modal !== 'nuevo') return;
    let live = true;
    setPacienteId('');
    setPacientes([]);
    setCargandoPacientes(true);
    const timer = setTimeout(() => {
      api<Paciente[]>(`/admin/pacientes?q=${encodeURIComponent(busquedaPaciente)}`)
        .then((d) => {
          if (live) setPacientes(d.filter((p) => p.activo));
        })
        .catch((e) => {
          if (live) setError(mensaje(e));
        })
        .finally(() => {
          if (live) setCargandoPacientes(false);
        });
    }, 200);
    return () => {
      live = false;
      clearTimeout(timer);
    };
  }, [modal, busquedaPaciente]);
  useEffect(() => {
    if (!modal || !servicioId || !nuevaFecha) return;
    let live = true;
    setSlot('');
    setSlots([]);
    setError('');
    setSlotsLoading(true);
    api<string[]>(
      `/admin/disponibilidad?servicioId=${servicioId}&fecha=${nuevaFecha}${modal !== 'nuevo' ? `&excluirTurnoId=${modal.id}` : ''}`,
    )
      .then((d) => {
        if (live) setSlots(d);
      })
      .catch((e) => {
        if (live) setError(mensaje(e));
      })
      .finally(() => {
        if (live) setSlotsLoading(false);
      });
    return () => {
      live = false;
    };
  }, [modal, servicioId, nuevaFecha]);
  async function estado(t: Turno, estado: Estado) {
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      await api(`/admin/turnos/${t.id}/estado`, 'PUT', { estado });
      setAvisoTurno(t.id);
      setVersion((v) => v + 1);
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!modal || !slot || busy) return;
    const f = new FormData(e.currentTarget);
    setBusy(true);
    setError('');
    try {
      let actualizado: Turno;
      if (modal === 'nuevo')
        actualizado = await api<Turno>('/admin/turnos', 'POST', {
          pacienteId: Number(f.get('pacienteId')),
          servicioId: Number(servicioId),
          fechaHoraInicio: slot,
          observaciones: f.get('observaciones'),
          aceptaRecordatorioWhatsapp: f.get('recordatorio') === 'on',
        });
      else
        actualizado = await api<Turno>(`/admin/turnos/${modal.id}/reprogramacion`, 'PUT', {
          fechaHoraInicio: slot,
        });
      setAvisoTurno(actualizado.id);
      setModal(undefined);
      setFecha(nuevaFecha);
      setVersion((v) => v + 1);
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <div className="section-title">
        <div>
          <h2>Agenda de turnos</h2>
          <p className="muted">Consultá y organizá la atención de cada día.</p>
        </div>
        <button
          className="button"
          onClick={() => {
            setServicioId('');
            setBusquedaPaciente('');
            setPacientes([]);
            setPacienteId('');
            setNuevaFecha(fecha);
            setModal('nuevo');
          }}
        >
          <Plus size={17} />
          Nuevo turno
        </button>
      </div>
      <div className="toolbar">
        <label>
          Fecha
          <input
            type="date"
            aria-label="Filtrar por fecha"
            value={fecha}
            required
            onChange={(e) => {
              if (e.target.value) setFecha(e.target.value);
            }}
          />
        </label>
        <button
          className="icon-button"
          aria-label="Actualizar turnos"
          onClick={() => setVersion((v) => v + 1)}
        >
          <RefreshCw size={18} />
        </button>
        <span className="muted">
          {turnos.length} turno{turnos.length !== 1 ? 's' : ''}
        </span>
      </div>
      {error && !modal && (
        <div role="alert" className="alert">
          {error}
        </div>
      )}
      {loading ? (
        <p role="status">Cargando turnos…</p>
      ) : turnos.length === 0 ? (
        <div className="empty">
          <CalendarClock size={30} />
          <h3>Una agenda por completar</h3>
          <p>No hay turnos registrados para esta fecha.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Horario</th>
                <th>Paciente</th>
                <th>Servicio</th>
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {turnos.map((t) => (
                <tr key={t.id}>
                  <td>
                    <strong>{hora(t.fechaHoraInicio)}</strong>
                    <small>hasta {hora(t.fechaHoraFin)}</small>
                  </td>
                  <td>
                    <strong>
                      {t.pacienteNombre} {t.pacienteApellido}
                    </strong>
                    <small>{t.telefono}</small>
                  </td>
                  <td>
                    {t.servicioNombre}
                    {t.observaciones && <small>{t.observaciones}</small>}
                  </td>
                  <td>
                    <span className={`badge ${t.estado}`}>{t.estado.toLowerCase()}</span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button disabled={busy} onClick={() => setAvisoTurno(t.id)}>
                        Avisos WhatsApp
                      </button>
                      {t.estado === 'PENDIENTE' && (
                        <button disabled={busy} onClick={() => void estado(t, 'CONFIRMADO')}>
                          Confirmar
                        </button>
                      )}
                      {(t.estado === 'PENDIENTE' || t.estado === 'CONFIRMADO') && (
                        <>
                          <button
                            disabled={busy}
                            onClick={() => {
                              setNuevaFecha(fecha);
                              setModal(t);
                            }}
                          >
                            Reprogramar
                          </button>
                          <button
                            className="danger-text"
                            disabled={busy}
                            onClick={() => {
                              if (confirm('¿Cancelar este turno?')) void estado(t, 'CANCELADO');
                            }}
                          >
                            Cancelar
                          </button>
                        </>
                      )}
                      {t.estado === 'CONFIRMADO' && new Date(t.fechaHoraInicio) <= new Date() && (
                        <>
                          <button disabled={busy} onClick={() => void estado(t, 'REALIZADO')}>
                            Realizado
                          </button>
                          <button disabled={busy} onClick={() => void estado(t, 'AUSENTE')}>
                            Ausente
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {avisoTurno && (
        <Modal titulo="Avisar al paciente" cerrar={() => setAvisoTurno(undefined)}>
          <Avisos turnoId={avisoTurno} />
          <button className="button ghost full" onClick={() => setAvisoTurno(undefined)}>
            Continuar y enviar más tarde
          </button>
        </Modal>
      )}
      {modal && (
        <Modal
          titulo={modal === 'nuevo' ? 'Nuevo turno' : 'Reprogramar turno'}
          cerrar={() => {
            if (!busy) setModal(undefined);
          }}
        >
          {error && (
            <div role="alert" className="alert">
              {error}
            </div>
          )}
          <form onSubmit={guardar}>
            {modal === 'nuevo' ? (
              <>
                <label>
                  Buscar paciente
                  <input
                    aria-label="Buscar paciente para el turno"
                    type="search"
                    maxLength={100}
                    placeholder="Buscar por nombre, apellido o teléfono"
                    value={busquedaPaciente}
                    onChange={(e) => setBusquedaPaciente(e.target.value)}
                  />
                </label>
                <label>
                  Paciente
                  <select
                    name="pacienteId"
                    aria-label="Paciente"
                    required
                    value={pacienteId}
                    disabled={cargandoPacientes}
                    onChange={(e) => setPacienteId(e.target.value)}
                  >
                    <option value="" disabled>
                      Seleccionar paciente
                    </option>
                    {pacientes.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.apellido}, {p.nombre} · {p.telefono}
                      </option>
                    ))}
                  </select>
                  {!cargandoPacientes && pacientes.length === 0 && (
                    <small>No se encontraron pacientes activos con esa búsqueda.</small>
                  )}
                  <small>Podés dar de alta un paciente desde la pestaña Pacientes.</small>
                </label>
                <label>
                  Servicio
                  <select
                    aria-label="Servicio"
                    required
                    value={servicioId}
                    onChange={(e) => setServicioId(e.target.value)}
                  >
                    <option value="" disabled>
                      Seleccionar servicio
                    </option>
                    {servicios.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.nombre}
                      </option>
                    ))}
                  </select>
                </label>
              </>
            ) : (
              <p>
                {modal.pacienteNombre} {modal.pacienteApellido} · {modal.servicioNombre}
              </p>
            )}
            <label>
              Nueva fecha
              <input
                type="date"
                min={hoy()}
                required
                value={nuevaFecha}
                onChange={(e) => setNuevaFecha(e.target.value)}
              />
            </label>
            <label>
              Horario disponible
              <select
                aria-label="Horario disponible"
                required
                disabled={slotsLoading}
                value={slot}
                onChange={(e) => setSlot(e.target.value)}
              >
                <option value="">{slotsLoading ? 'Consultando…' : 'Elegir horario'}</option>
                {slots.map((s) => (
                  <option key={s} value={s}>
                    {hora(s)}
                  </option>
                ))}
              </select>
            </label>
            {!slotsLoading && servicioId && slots.length === 0 && (
              <p className="muted">No hay horarios libres para esta fecha.</p>
            )}
            {modal === 'nuevo' && (
              <>
                <label>
                  Observaciones
                  <textarea name="observaciones" maxLength={500} />
                </label>
                <label className="checkbox">
                  <input type="checkbox" name="recordatorio" />
                  El paciente acepta recordatorios por WhatsApp.
                </label>
              </>
            )}
            <button
              className="button full"
              disabled={
                busy ||
                !slot ||
                slotsLoading ||
                (modal === 'nuevo' && (!pacienteId || cargandoPacientes))
              }
            >
              {busy ? 'Guardando…' : 'Guardar turno'}
            </button>
          </form>
        </Modal>
      )}
    </>
  );
}
