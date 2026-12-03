import { useState } from 'react';
import type { FormEvent } from 'react';
import { MessageCircle, CheckCircle2 } from 'lucide-react';
import { api, mensaje } from './api';
import { Modal } from './Modal';
export function Contacto({ referencia = '' }: { referencia?: string }) {
  const [abierto, setAbierto] = useState(false);
  const [busy, setBusy] = useState(false);
  const [enviado, setEnviado] = useState(false);
  const [error, setError] = useState('');
  async function enviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (busy) return;
    const f = new FormData(e.currentTarget);
    setBusy(true);
    setError('');
    try {
      await api('/public/mensajes', 'POST', Object.fromEntries(f));
      setEnviado(true);
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <section className="public-note contact-note">
        <MessageCircle size={22} />
        <div>
          <strong>Tu tiempo también importa.</strong>
          <p>
            ¿Necesitás cancelar, cambiar tu turno o hacer una consulta? Escribile a la profesional.
          </p>
        </div>
        <button
          className="button secondary"
          onClick={() => {
            setAbierto(true);
            setEnviado(false);
            setError('');
          }}
        >
          Enviar mensaje
        </button>
      </section>
      {abierto && (
        <Modal
          titulo="Mensaje a la profesional"
          cerrar={() => {
            if (!busy) setAbierto(false);
          }}
        >
          {enviado ? (
            <div role="status">
              <CheckCircle2 size={30} />
              <h3>Tu mensaje fue recibido.</h3>
              <p>
                La profesional lo verá en su panel y podrá contactarte por WhatsApp. El envío no
                cancela ni cambia tu turno automáticamente.
              </p>
              <button className="button full" onClick={() => setAbierto(false)}>
                Entendido
              </button>
            </div>
          ) : (
            <>
              <p>
                Contanos qué necesitás. La profesional revisará tu mensaje antes de realizar cambios
                en tu turno.
              </p>
              {error && (
                <div role="alert" className="alert">
                  {error}
                </div>
              )}
              <form onSubmit={enviar}>
                <label>
                  Nombre y apellido
                  <input name="nombre" autoComplete="name" maxLength={100} required />
                </label>
                <label>
                  Teléfono de contacto
                  <input
                    name="telefono"
                    type="tel"
                    autoComplete="tel"
                    placeholder="Ej.: +54 9 2901 123456"
                    maxLength={50}
                    required
                  />
                  <small>
                    Incluí código de país y área para que podamos responderte por WhatsApp.
                  </small>
                </label>
                <label>
                  Referencia del turno (opcional)
                  <input
                    name="referencia"
                    defaultValue={referencia}
                    maxLength={80}
                    placeholder="Ej.: #12 o fecha y horario"
                  />
                </label>
                <label>
                  Mensaje
                  <textarea
                    name="contenido"
                    maxLength={1000}
                    rows={5}
                    required
                    placeholder="Quisiera cambiar mi turno…"
                  />
                </label>
                <button className="button full" disabled={busy}>
                  {busy ? 'Enviando…' : 'Enviar mensaje'}
                </button>
              </form>
            </>
          )}
        </Modal>
      )}
    </>
  );
}
