import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { enRango } from '../fechas.js';

const TIPOS = [['', 'Todas'], ['nuevas', 'Sin leer'], ['obs', 'Observaciones'], ['estado', 'Cambios de estado']];
const esDeTipo = (n, t) => !t || (t === 'nuevas' ? !n.leida : t === 'obs' ? n.mensaje.includes('observado') : n.mensaje.includes('cambió a'));

// RF-07: avisos cuando cambia el estado del trámite
export default function Notificaciones() {
  const [lista, setLista] = useState(null);
  const [error, setError] = useState('');
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');
  const [tipo, setTipo] = useState('');
  const cargar = useCallback(() => api('/notificaciones').then(setLista).catch((e) => { setError(e.message); setLista([]); }), []);
  useEffect(() => { cargar(); }, [cargar]);

  async function leerTodas() {
    await api('/notificaciones/leer-todas', { metodo: 'PUT' });
    await cargar();
    window.dispatchEvent(new Event('tupa-notificaciones'));
  }
  async function leer(n) {
    if (n.leida) return;
    await api('/notificaciones/' + n.id + '/leida', { metodo: 'PUT' });
    await cargar();
    window.dispatchEvent(new Event('tupa-notificaciones'));
  }

  const visibles = (lista || []).filter((n) => enRango(n.fecha, desde, hasta) && esDeTipo(n, tipo));

  return (
    <section>
      <div className="cab-seccion"><h1>Notificaciones</h1><button className="btn-sec peq" onClick={leerTodas}>Marcar todas como leídas</button></div>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="tarjeta filtros-fecha">
        <div><label htmlFor="n-desde">Desde</label><input id="n-desde" type="date" value={desde} onChange={(e) => setDesde(e.target.value)} /></div>
        <div><label htmlFor="n-hasta">Hasta</label><input id="n-hasta" type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} /></div>
        <div><label htmlFor="n-tipo">Tipo</label><select id="n-tipo" value={tipo} onChange={(e) => setTipo(e.target.value)}>{TIPOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      </div>
      <ul className="notifs">
        {lista === null && <li>Cargando…</li>}
        {lista && visibles.length === 0 && <li>{lista.length === 0 ? 'No tienes notificaciones.' : 'No hay notificaciones con esos filtros.'}</li>}
        {visibles.map((n) => (
          <li key={n.id} className={n.leida ? '' : 'nueva'} onClick={() => leer(n)}>
            <span className="pt"></span>
            <div><b>{n.mensaje}</b><small>{n.fecha}{n.tramiteCodigo && <> · <Link to={'/seguimiento?cod=' + n.tramiteCodigo}>Ver trámite</Link></>}</small></div>
          </li>
        ))}
      </ul>
    </section>
  );
}
