import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import TablaTramites from '../componentes/TablaTramites.jsx';
import { enRango } from '../fechas.js';

// Los trámites que presentó el usuario, del más reciente al más antiguo
export default function MisTramites() {
  const [mios, setMios] = useState(null);
  const [error, setError] = useState('');
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');
  const [abierto, setAbierto] = useState(null);

  const cargar = useCallback(() => api('/tramites/mis').then(setMios).catch((e) => { setError(e.message); setMios([]); }), []);
  useEffect(() => { cargar(); }, [cargar]);

  const visibles = (mios || []).filter((t) => enRango(t.fecha, desde, hasta));
  function alCambiar(nuevo) {
    setAbierto((a) => ({ ...a, tramite: nuevo }));
    cargar();
    window.dispatchEvent(new Event('tupa-notificaciones'));
  }

  return (
    <section>
      <div className="cab-seccion">
        <div><h1>Mis trámites</h1><p className="sub">Los trámites que presentaste, del más reciente al más antiguo.</p></div>
        <Link to="/nuevo" className="btn">+ Registrar trámite</Link>
      </div>
      <div className="tarjeta filtros-fecha">
        <div><label htmlFor="m-desde">Desde</label><input id="m-desde" type="date" value={desde} max={hasta || undefined} onChange={(e) => setDesde(e.target.value)} /></div>
        <div><label htmlFor="m-hasta">Hasta</label><input id="m-hasta" type="date" value={hasta} min={desde || undefined} onChange={(e) => setHasta(e.target.value)} /></div>
        <button className="btn-sec" disabled={!desde && !hasta} onClick={() => { setDesde(''); setHasta(''); }}>Limpiar</button>
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      <p className="estado" role="status">{mios ? `${visibles.length} ${visibles.length === 1 ? 'trámite' : 'trámites'}` : ''}</p>
      {mios === null && <div className="tarjeta vacio">Cargando…</div>}
      {mios && visibles.length === 0 && (
        <div className="tarjeta vacio"><b>{mios.length === 0 ? 'Aún no tienes trámites' : 'No tienes trámites en estas fechas'}</b><br />
          {mios.length === 0 ? 'Registra el primero con el botón de arriba.' : 'Cambia las fechas o limpia el filtro.'}</div>
      )}
      <TablaTramites tramites={visibles} abierto={abierto} setAbierto={setAbierto} alCambiar={alCambiar} onCerrar={() => setAbierto(null)} />
    </section>
  );
}
