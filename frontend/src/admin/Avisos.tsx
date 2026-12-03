import { useEffect, useState } from 'react';
import { MessageCircle, RefreshCw, Check } from 'lucide-react';
import { api, fechaLarga, mensaje } from '../api';
import { enlaceWhatsapp } from '../whatsapp';
import type { AvisoWhatsapp } from '../types';
export function Avisos({ turnoId }: { turnoId?: number }) {
  const [items, setItems] = useState<AvisoWhatsapp[]>([]);
  const [enviados, setEnviados] = useState(false);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [version, setVersion] = useState(0);
  useEffect(() => {
    let live = true;
    setLoading(true);
    setError('');
    api<AvisoWhatsapp[]>(
      `/admin/avisos?enviados=${enviados}${turnoId ? `&turnoId=${turnoId}` : ''}`,
    )
      .then((d) => {
        if (live) setItems(d);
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
  }, [turnoId, enviados, version]);
  async function marcar(id: number) {
    if (busy || !confirm('¿Confirmás que ya enviaste este aviso por WhatsApp?')) return;
    setBusy(true);
    setError('');
    try {
      await api(`/admin/avisos/${id}/enviado`, 'POST');
      setVersion((v) => v + 1);
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      {!turnoId && (
        <div className="section-title">
          <div>
            <h2>Avisos por WhatsApp</h2>
            <p className="muted">Confirmaciones, reprogramaciones y otros cambios de turno.</p>
          </div>
          <button
            className="button secondary"
            disabled={loading}
            onClick={() => setVersion((v) => v + 1)}
          >
            <RefreshCw size={16} />
            Actualizar
          </button>
        </div>
      )}
      <div className="notice">
        El cambio ya está guardado. Abrí WhatsApp, revisá y enviá el mensaje; después marcá el aviso
        como enviado. Podés retomarlo en «Avisos WhatsApp».
      </div>
      {!turnoId && (
        <label className="checkbox">
          <input
            type="checkbox"
            checked={enviados}
            onChange={(e) => setEnviados(e.target.checked)}
          />
          Ver enviados
        </label>
      )}
      {error && (
        <div role="alert" className="alert">
          {error}
        </div>
      )}
      {loading ? (
        <p role="status">Cargando avisos…</p>
      ) : items.length === 0 ? (
        <div className="empty">
          <Check size={28} />
          <p>{enviados ? 'No hay avisos enviados.' : 'No hay avisos pendientes.'}</p>
        </div>
      ) : (
        <div className="reminder-list">
          {items.map((a) => (
            <article className="card message-card" key={a.id}>
              <div className="section-title">
                <strong>
                  Turno #{a.turnoId} · {a.tipo.toLowerCase()}
                </strong>
                <span className="badge">
                  {a.enviadoEn ? 'Enviado manualmente' : 'Pendiente de envío'}
                </span>
              </div>
              <small>
                {a.telefono} · {fechaLarga(a.fechaCreacion)}
              </small>
              <p className="message-text">{a.mensaje}</p>
              {a.enviadoEn ? (
                <small>Marcado como enviado: {fechaLarga(a.enviadoEn)}</small>
              ) : (
                <div className="form-actions">
                  <a
                    className="button secondary"
                    href={enlaceWhatsapp(a.telefono, a.mensaje)}
                    target="_blank"
                    rel="noreferrer"
                  >
                    <MessageCircle size={16} />
                    Abrir WhatsApp
                  </a>
                  <button className="button" disabled={busy} onClick={() => void marcar(a.id)}>
                    <Check size={16} />
                    Marcar enviado
                  </button>
                </div>
              )}
            </article>
          ))}
        </div>
      )}
    </>
  );
}
