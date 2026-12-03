import { useState, useEffect } from 'react';
import type { FormEvent } from 'react';
import {
  CalendarDays,
  Users,
  BriefcaseMedical,
  SlidersHorizontal,
  MessageCircle,
  LogOut,
  LockKeyhole,
} from 'lucide-react';
import { api, sesion, mensaje } from './api';
import type { Sesion } from './types';
import { AgendaTurnos } from './admin/AgendaTurnos';
import { Catalogos } from './admin/Catalogos';
import { ConfigAgenda } from './admin/ConfigAgenda';
import { Mensajes } from './admin/Mensajes';
import { Avisos } from './admin/Avisos';
import { Recordatorios } from './admin/Recordatorios';
const tabs = [
  { id: 'turnos', label: 'Turnos', icon: CalendarDays },
  { id: 'pacientes', label: 'Pacientes', icon: Users },
  { id: 'servicios', label: 'Servicios', icon: BriefcaseMedical },
  { id: 'agenda', label: 'Configuración', icon: SlidersHorizontal },
  { id: 'mensajes', label: 'Mensajes', icon: MessageCircle },
  { id: 'avisos', label: 'Avisos WhatsApp', icon: MessageCircle },
  { id: 'recordatorios', label: 'Recordatorios', icon: MessageCircle },
];
export function Admin() {
  const [auth, setAuth] = useState<Sesion>(),
    [tab, setTab] = useState('turnos'),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false);
  useEffect(() => {
    let live = true;
    sesion()
      .then((s) => {
        if (live) setAuth(s);
      })
      .catch((e) => {
        if (live) setError(mensaje(e));
      });
    return () => {
      live = false;
    };
  }, []);
  async function login(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    setBusy(true);
    setError('');
    try {
      await api(
        '/auth/login',
        'POST',
        new URLSearchParams({ email: String(f.get('email')), password: String(f.get('password')) }),
      );
      setAuth(await sesion());
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  async function logout() {
    setBusy(true);
    try {
      await api('/auth/logout', 'POST');
      setAuth(await sesion());
      setTab('turnos');
    } catch (e) {
      setError(mensaje(e));
    } finally {
      setBusy(false);
    }
  }
  if (!auth?.autenticado)
    return (
      <main className="login-main">
        <div className="card login-card">
          <span className="login-icon">
            <LockKeyhole size={25} />
          </span>
          <span className="eyebrow">ACCESO PROFESIONAL</span>
          <h1>
            Tu consultorio,
            <br />
            <em>en un solo lugar.</em>
          </h1>
          <p className="muted">Ingresá para administrar tu agenda y tus pacientes.</p>
          {error && (
            <div role="alert" className="alert">
              {error}
            </div>
          )}
          <form onSubmit={login}>
            <label>
              Email
              <input name="email" type="email" autoComplete="username" maxLength={150} required />
            </label>
            <label>
              Contraseña
              <input name="password" type="password" autoComplete="current-password" required />
            </label>
            <button className="button full" disabled={busy}>
              {busy ? 'Ingresando…' : 'Ingresar'}
            </button>
          </form>
        </div>
      </main>
    );
  return (
    <main className="admin-main">
      <div className="admin-heading">
        <div>
          <span className="eyebrow">ESPACIO PROFESIONAL</span>
          <h1>Mi consultorio</h1>
          <span className="muted">{auth.email}</span>
        </div>
        <button className="button secondary" disabled={busy} onClick={logout}>
          <LogOut size={16} />
          Cerrar sesión
        </button>
      </div>
      {error && (
        <div role="alert" className="alert">
          {error}
        </div>
      )}
      <nav className="admin-tabs" aria-label="Administración">
        {tabs.map((t) => (
          <button key={t.id} className={tab === t.id ? 'active' : ''} onClick={() => setTab(t.id)}>
            <t.icon size={18} />
            {t.label}
          </button>
        ))}
      </nav>
      <section className="admin-content" key={tab}>
        {tab === 'turnos' && <AgendaTurnos />}
        {(tab === 'servicios' || tab === 'pacientes') && <Catalogos tipo={tab} />}
        {tab === 'agenda' && <ConfigAgenda />}
        {tab === 'mensajes' && <Mensajes />}
        {tab === 'avisos' && <Avisos />}
        {tab === 'recordatorios' && <Recordatorios />}
      </section>
    </main>
  );
}
