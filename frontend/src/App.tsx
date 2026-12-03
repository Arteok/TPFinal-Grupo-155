import { useState, useEffect } from 'react';
import { Footprints, ArrowUpRight } from 'lucide-react';
import { Publica } from './Publica';
import { Admin } from './Admin';
export default function App() {
  const [admin, setAdmin] = useState(location.hash.startsWith('#admin'));
  useEffect(() => {
    const fn = () => setAdmin(location.hash.startsWith('#admin'));
    window.addEventListener('hashchange', fn);
    return () => window.removeEventListener('hashchange', fn);
  }, []);
  return (
    <div className="app">
      <header className="site-header">
        <a className="brand" href="#">
          <span className="brand-icon">
            <Footprints size={23} />
          </span>
          <span>
            Podología<span className="brand-sub">CUIDADO Y BIENESTAR</span>
          </span>
        </a>
        <a className="button professional-access" href={admin ? '#' : '#admin'}>
          {admin ? 'Reservar un turno' : 'Acceso profesional'}
          <ArrowUpRight size={16} />
        </a>
      </header>
      {admin ? <Admin /> : <Publica />}
      <footer className="site-footer">
        <span>Podología · Gestión de turnos</span>
      </footer>
    </div>
  );
}
