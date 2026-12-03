import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Plus, Pencil, Search } from 'lucide-react';
import { api, dinero, fechaLarga, mensaje } from '../api';
import type { Paciente, Servicio, Turno } from '../types';
import { Modal } from '../Modal';
export function Catalogos({ tipo }: { tipo: 'servicios' | 'pacientes' }) {
  const servicio = tipo === 'servicios';
  const [items, setItems] = useState<(Servicio | Paciente)[]>([]),
    [modal, setModal] = useState<Servicio | Paciente | 'nuevo'>(),
    [q, setQ] = useState(''),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false),
    [loading, setLoading] = useState(true),
    [version, setVersion] = useState(0),
    [historial, setHistorial] = useState<{ paciente: Paciente; turnos: Turno[] }>();
  useEffect(() => {
    let live = true;
    setLoading(true);
    const timer = setTimeout(() => {
      api<(Servicio | Paciente)[]>(`/admin/${tipo}${servicio ? '' : `?q=${encodeURIComponent(q)}`}`)
        .then((d) => {
          if (live) setItems(d);
        })
        .catch((e) => {
          if (live) setError(mensaje(e));
        })
        .finally(() => {
          if (live) setLoading(false);
        });
    }, 200);
    return () => {
      live = false;
      clearTimeout(timer);
    };
  }, [tipo, servicio, q, version]);
  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!modal || busy) return;
    const f = new FormData(e.currentTarget);
    const d = servicio
      ? {
          nombre: f.get('nombre'),
          descripcion: f.get('descripcion'),
          duracionMinutos: Number(f.get('duracionMinutos')),
          precio: f.get('precio'),
          activo: f.get('activo') === 'on',
        }
      : {
          nombre: f.get('nombre'),
          apellido: f.get('apellido'),
          telefono: f.get('telefono'),
          activo: f.get('activo') === 'on',
        };
    setBusy(true);
    setError('');
    try {
      await api(
        `/admin/${tipo}${modal === 'nuevo' ? '' : `/${modal.id}`}`,
        modal === 'nuevo' ? 'POST' : 'PUT',
        d,
      );
      setModal(undefined);
      setVersion((v) => v + 1);
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  async function verHistorial(p: Paciente) {
    try {
      setHistorial({ paciente: p, turnos: await api<Turno[]>(`/admin/turnos?pacienteId=${p.id}`) });
    } catch (e) {
      setError(mensaje(e));
    }
  }
  const s = modal && modal !== 'nuevo' && servicio ? (modal as Servicio) : undefined,
    p = modal && modal !== 'nuevo' && !servicio ? (modal as Paciente) : undefined;
  return (
    <>
      <div className="section-title">
        <div>
          <h2>{servicio ? 'Servicios del consultorio' : 'Mis pacientes'}</h2>
          <p className="muted">
            {servicio
              ? 'Administrá la atención que ofrecés, sus tiempos y valores.'
              : 'Datos de contacto e historial de atención.'}
          </p>
        </div>
        <button
          className="button"
          onClick={() => {
            setError('');
            setModal('nuevo');
          }}
        >
          <Plus size={17} />
          {servicio ? 'Nuevo servicio' : 'Nuevo paciente'}
        </button>
      </div>
      {!servicio && (
        <div className="search-box">
          <Search size={18} />
          <input
            aria-label="Buscar pacientes"
            value={q}
            maxLength={100}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Buscar por nombre, apellido o teléfono"
          />
        </div>
      )}
      {error && !modal && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      {loading ? (
        <p role="status">Cargando…</p>
      ) : items.length === 0 ? (
        <div className="empty">No se encontraron {tipo}.</div>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Nombre</th>
                {servicio ? (
                  <>
                    <th>Duración</th>
                    <th>Precio</th>
                  </>
                ) : (
                  <th>Teléfono</th>
                )}
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
                  <td>
                    <strong>
                      {servicio ? item.nombre : `${(item as Paciente).apellido}, ${item.nombre}`}
                    </strong>
                    {servicio && <small>{(item as Servicio).descripcion}</small>}
                  </td>
                  {servicio ? (
                    <>
                      <td>{(item as Servicio).duracionMinutos} min</td>
                      <td>{dinero((item as Servicio).precio)}</td>
                    </>
                  ) : (
                    <td>{(item as Paciente).telefono}</td>
                  )}
                  <td>
                    <span className={`badge ${item.activo ? 'CONFIRMADO' : 'CANCELADO'}`}>
                      {item.activo ? 'Activo' : 'Inactivo'}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button
                        onClick={() => {
                          setError('');
                          setModal(item);
                        }}
                      >
                        <Pencil size={13} />
                        Editar
                      </button>
                      {!servicio && (
                        <button onClick={() => void verHistorial(item as Paciente)}>
                          Ver historial
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {modal && (
        <Modal
          titulo={`${modal === 'nuevo' ? 'Crear' : 'Editar'} ${servicio ? 'servicio' : 'paciente'}`}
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
            <label>
              Nombre
              <input
                name="nombre"
                defaultValue={s?.nombre ?? p?.nombre}
                maxLength={servicio ? 120 : 100}
                required
              />
            </label>
            {servicio ? (
              <>
                <label>
                  Descripción
                  <textarea
                    name="descripcion"
                    defaultValue={s?.descripcion ?? ''}
                    maxLength={500}
                  />
                </label>
                <div className="form-grid">
                  <label>
                    Duración (minutos)
                    <input
                      name="duracionMinutos"
                      type="number"
                      min={5}
                      max={480}
                      required
                      defaultValue={s?.duracionMinutos ?? 30}
                    />
                  </label>
                  <label>
                    Precio (ARS)
                    <input
                      name="precio"
                      type="number"
                      min={0}
                      step="0.01"
                      max={9999999999.99}
                      required
                      defaultValue={s?.precio ?? 0}
                    />
                  </label>
                </div>
              </>
            ) : (
              <>
                <label>
                  Apellido
                  <input name="apellido" defaultValue={p?.apellido} maxLength={100} required />
                </label>
                <label>
                  Teléfono
                  <input
                    name="telefono"
                    type="tel"
                    defaultValue={p?.telefono}
                    maxLength={50}
                    required
                  />
                </label>
              </>
            )}
            <label className="checkbox">
              <input
                name="activo"
                type="checkbox"
                defaultChecked={modal === 'nuevo' || modal.activo}
              />
              {servicio ? 'Servicio disponible para reservas' : 'Paciente activo'}
            </label>
            <button className="button full" disabled={busy}>
              {busy ? 'Guardando…' : 'Guardar cambios'}
            </button>
          </form>
        </Modal>
      )}
      {historial && (
        <Modal
          titulo={`Historial de ${historial.paciente.nombre}`}
          cerrar={() => setHistorial(undefined)}
        >
          <p className="muted">Se muestran hasta los últimos 500 turnos.</p>
          {historial.turnos.length === 0 ? (
            <p>No hay turnos registrados.</p>
          ) : (
            <div className="history-list">
              {historial.turnos.map((t) => (
                <div className="history-item" key={t.id}>
                  <strong>{t.servicioNombre}</strong>
                  <span>{fechaLarga(t.fechaHoraInicio)}</span>
                  <span className={`badge ${t.estado}`}>{t.estado.toLowerCase()}</span>
                </div>
              ))}
            </div>
          )}
        </Modal>
      )}
    </>
  );
}
