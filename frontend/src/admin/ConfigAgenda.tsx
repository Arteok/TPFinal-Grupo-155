import { useState, useEffect } from 'react';
import type { FormEvent } from 'react';
import { Plus, Trash2, Save } from 'lucide-react';
import { api, dias, mensaje } from '../api';
import type { Agenda, Franja } from '../types';
export function ConfigAgenda() {
  const [agenda, setAgenda] = useState<Agenda>(),
    [franjas, setFranjas] = useState<Franja[]>([]),
    [error, setError] = useState(''),
    [ok, setOk] = useState(''),
    [busy, setBusy] = useState(false);
  async function cargar(reemplazarFranjas = true) {
    const d = await api<Agenda>('/admin/agenda');
    setAgenda(d);
    if (reemplazarFranjas) setFranjas(d.franjas);
  }
  const representarFranjas = (lista: Franja[]) =>
    JSON.stringify(
      lista.map((f) => [f.diaSemana, f.horaInicio.slice(0, 5), f.horaFin.slice(0, 5)]),
    );
  const hayCambios = agenda && representarFranjas(franjas) !== representarFranjas(agenda.franjas);
  useEffect(() => {
    cargar().catch((e) => setError(mensaje(e)));
  }, []);
  function editar(i: number, key: keyof Franja, value: string) {
    setFranjas((f) => f.map((v, n) => (n === i ? { ...v, [key]: value } : v)));
    setOk('');
  }
  async function guardar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setBusy(true);
    setError('');
    setOk('');
    try {
      await api('/admin/agenda/franjas', 'PUT', {
        franjas: franjas.map((f) => ({
          diaSemana: f.diaSemana,
          horaInicio: f.horaInicio,
          horaFin: f.horaFin,
        })),
      });
      await cargar();
      setOk('Horarios guardados.');
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  async function excepcion(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget,
      f = new FormData(form);
    setBusy(true);
    setError('');
    setOk('');
    try {
      await api('/admin/agenda/excepciones', 'POST', {
        fechaInicio: f.get('desde'),
        fechaFin: f.get('hasta'),
        motivo: f.get('motivo'),
      });
      await cargar(false);
      form.reset();
      setOk('Excepción registrada.');
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  async function eliminar(id: number) {
    setBusy(true);
    setError('');
    try {
      await api(`/admin/agenda/excepciones/${id}`, 'DELETE');
      await cargar(false);
      setOk('Excepción eliminada.');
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
          <h2>Configuración de agenda</h2>
          <p className="muted">
            Definí tus días de atención y las fechas en las que no estarás disponible.
          </p>
        </div>
      </div>
      {error && (
        <div role="alert" className="alert">
          {error}
        </div>
      )}
      {ok && (
        <div role="status" className="notice">
          {ok}
        </div>
      )}
      {!agenda ? (
        <p>Cargando configuración…</p>
      ) : (
        <div className="config-grid">
          <section className="card">
            <h3>Horarios de atención</h3>
            <p className="muted">
              Se ofrecen inicios de turno cada 15 minutos. Podés agregar más de una franja por día.
            </p>
            {hayCambios && (
              <div className="notice" role="status">
                Tenés cambios de horarios sin guardar.
              </div>
            )}
            <form onSubmit={guardar}>
              <fieldset disabled={busy}>
                <div className="schedule-list">
                  {franjas.map((f, i) => (
                    <div className="schedule-row" key={i}>
                      <label>
                        Día
                        <select
                          value={f.diaSemana}
                          onChange={(e) => editar(i, 'diaSemana', e.target.value)}
                        >
                          {Object.entries(dias).map(([k, v]) => (
                            <option key={k} value={k}>
                              {v}
                            </option>
                          ))}
                        </select>
                      </label>
                      <label>
                        Desde
                        <input
                          type="time"
                          required
                          value={f.horaInicio.slice(0, 5)}
                          onChange={(e) => editar(i, 'horaInicio', e.target.value)}
                        />
                      </label>
                      <label>
                        Hasta
                        <input
                          type="time"
                          required
                          value={f.horaFin.slice(0, 5)}
                          onChange={(e) => editar(i, 'horaFin', e.target.value)}
                        />
                      </label>
                      <button
                        type="button"
                        className="icon-button danger-text"
                        aria-label={`Quitar franja ${i + 1}`}
                        onClick={() => setFranjas((v) => v.filter((_, n) => n !== i))}
                      >
                        <Trash2 size={17} />
                      </button>
                    </div>
                  ))}
                </div>
                {franjas.length === 0 && (
                  <p className="muted">Sin franjas no habrá horarios disponibles para reservar.</p>
                )}
                <div className="form-actions">
                  <button
                    className="button secondary"
                    type="button"
                    disabled={busy || franjas.length >= 28}
                    onClick={() =>
                      setFranjas((v) => [
                        ...v,
                        { diaSemana: 'MONDAY', horaInicio: '09:00', horaFin: '18:00' },
                      ])
                    }
                  >
                    <Plus size={16} />
                    Agregar franja
                  </button>
                  <button className="button" disabled={busy}>
                    <Save size={16} />
                    Guardar
                  </button>
                </div>
              </fieldset>
            </form>
          </section>
          <section className="card">
            <h3>Excepciones de agenda</h3>
            <p className="muted">
              Vacaciones, feriados o días sin atención. Ambas fechas están incluidas.
            </p>
            <form onSubmit={excepcion}>
              <fieldset disabled={busy}>
                <div className="form-grid">
                  <label>
                    Desde
                    <input type="date" name="desde" required />
                  </label>
                  <label>
                    Hasta
                    <input type="date" name="hasta" required />
                  </label>
                </div>
                <label>
                  Motivo
                  <input name="motivo" maxLength={255} placeholder="Ej.: vacaciones" />
                </label>
                <button className="button secondary" disabled={busy}>
                  <Plus size={16} />
                  Bloquear fechas
                </button>
              </fieldset>
            </form>
            <div className="exception-list">
              {agenda.excepciones.length === 0 && (
                <p className="muted">No hay excepciones registradas.</p>
              )}
              {agenda.excepciones.map((e) => (
                <div key={e.id} className="exception-item">
                  <div>
                    <strong>{e.motivo || 'Sin atención'}</strong>
                    <small>
                      {e.fechaInicio} al {e.fechaFin}
                    </small>
                  </div>
                  <button
                    className="icon-button danger-text"
                    aria-label={`Eliminar excepción ${e.motivo ?? e.fechaInicio}`}
                    disabled={busy}
                    onClick={() => void eliminar(e.id)}
                  >
                    <Trash2 size={17} />
                  </button>
                </div>
              ))}
            </div>
          </section>
        </div>
      )}
    </>
  );
}
