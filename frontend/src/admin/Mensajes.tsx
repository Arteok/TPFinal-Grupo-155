import { useEffect, useState } from 'react';
import { MessageCircle, RefreshCw, Check } from 'lucide-react';
import { api, fechaLarga, mensaje } from '../api';
import { enlaceWhatsapp } from '../whatsapp';
import type { MensajePaciente } from '../types';
export function Mensajes() {
  const [items, setItems] = useState<MensajePaciente[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function cargar() {
    setLoading(true);
    setError('');
    try {
      setItems(await api<MensajePaciente[]>('/admin/mensajes'));
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => {
    void cargar();
  }, []);
  async function leer(id: number) {
    setBusy(true);
    setError('');
    try {
      await api(`/admin/mensajes/${id}/leido`, 'POST');
      await cargar();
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
          <h2>Mensajes de pacientes</h2>
          <p className="muted">
            {items.filter((m) => !m.leido).length} sin leer · Los cambios de turno se realizan desde
            la agenda.
          </p>
        </div>
        <button className="button secondary" disabled={loading} onClick={() => void cargar()}>
          <RefreshCw size={16} />
          Actualizar
        </button>
      </div>
      {error && (
        <div role="alert" className="alert">
          {error}
        </div>
      )}
      {loading ? (
        <p role="status">Cargando mensajes…</p>
      ) : items.length === 0 ? (
        <div className="empty">
          <MessageCircle size={30} />
          <h3>No hay mensajes recibidos.</h3>
        </div>
      ) : (
        <div className="reminder-list">
          {items.map((m) => (
            <article className={`card message-card ${!m.leido ? 'unread' : ''}`} key={m.id}>
              <div className="section-title">
                <h3>{m.nombre}</h3>
                <span className="badge">{m.leido ? 'Leído' : 'Sin leer'}</span>
              </div>
              <small>
                {m.telefono} · {fechaLarga(m.fechaCreacion)}
              </small>
              {m.referencia && (
                <p>
                  <strong>Referencia informada:</strong> {m.referencia}
                </p>
              )}
              <p className="message-text">{m.contenido}</p>
              <div className="form-actions">
                <a
                  className="button secondary"
                  href={enlaceWhatsapp(
                    m.telefono,
                    `Hola ${m.nombre}, recibimos tu mensaje en el consultorio de Podología${m.referencia ? ` (referencia ${m.referencia})` : ''}. `,
                  )}
                  target="_blank"
                  rel="noreferrer"
                >
                  <MessageCircle size={16} />
                  Responder por WhatsApp
                </a>
                {!m.leido && (
                  <button className="button" disabled={busy} onClick={() => void leer(m.id)}>
                    <Check size={16} />
                    Marcar leído
                  </button>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
    </>
  );
}
