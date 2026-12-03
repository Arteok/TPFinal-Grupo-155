import { useState, useEffect } from 'react';
import { MessageCircle, Check, RefreshCw } from 'lucide-react';
import { api, fechaLarga, mensaje } from '../api';
import { enlaceWhatsapp } from '../whatsapp';
import type { Turno } from '../types';
export function Recordatorios() {
  const [items, setItems] = useState<Turno[]>([]),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false),
    [loading, setLoading] = useState(true);
  async function cargar() {
    setLoading(true);
    try {
      setItems(await api<Turno[]>('/admin/recordatorios'));
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => {
    void cargar();
  }, []);
  async function marcar(t: Turno) {
    if (!confirm('¿Confirmás que ya enviaste este recordatorio?')) return;
    setBusy(true);
    setError('');
    try {
      await api(`/admin/recordatorios/${t.id}/enviado`, 'POST');
      await cargar();
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  function enlace(t: Turno) {
    const text = `Hola ${t.pacienteNombre}, te recordamos tu turno de ${t.servicioNombre} el ${fechaLarga(t.fechaHoraInicio)}. Si necesitás cambiarlo, comunicate con el consultorio.`;
    return enlaceWhatsapp(t.telefono, text);
  }
  return (
    <>
      <div className="section-title">
        <div>
          <h2>Recordatorios pendientes</h2>
          <p className="muted">
            Turnos confirmados de las próximas 48 horas, con aceptación del paciente.
          </p>
        </div>
        <button className="button secondary" disabled={loading} onClick={() => void cargar()}>
          <RefreshCw size={16} />
          Actualizar
        </button>
      </div>
      <div className="notice">
        El envío es manual: abrí WhatsApp, enviá el mensaje y después marcá el recordatorio como
        enviado.
      </div>
      {error && (
        <div role="alert" className="alert">
          {error}
        </div>
      )}
      {loading ? (
        <p role="status">Cargando recordatorios…</p>
      ) : items.length === 0 ? (
        <div className="empty">
          <MessageCircle size={30} />
          <h3>Todo al día</h3>
          <p>No hay recordatorios pendientes.</p>
        </div>
      ) : (
        <div className="reminder-list">
          {items.map((t) => (
            <article className="card reminder-card" key={t.id}>
              <div>
                <h3>
                  {t.pacienteNombre} {t.pacienteApellido}
                </h3>
                <p>
                  {t.servicioNombre} · {fechaLarga(t.fechaHoraInicio)}
                </p>
                <small>{t.telefono}</small>
              </div>
              <div className="form-actions">
                <a className="button secondary" href={enlace(t)} target="_blank" rel="noreferrer">
                  <MessageCircle size={16} />
                  Abrir WhatsApp
                </a>
                <button className="button" disabled={busy} onClick={() => void marcar(t)}>
                  <Check size={16} />
                  Marcar enviado
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
    </>
  );
}
