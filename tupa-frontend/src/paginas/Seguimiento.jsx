import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import TablaTramites from '../componentes/TablaTramites.jsx';
import Icono from '../componentes/Icono.jsx';

const ESTADOS = ['Registrado', 'En revisión', 'Observado', 'Aprobado', 'Finalizado'];
const anio = (t) => t.fecha.slice(6, 10);
// RF-06: consulta del estado y recorrido del trámite; RF-17: solo los trámites del usuario
export default function Seguimiento() {
  const [params, setParams] = useSearchParams();
  const [abierto, setAbierto] = useState(null);      // { tramite, vista }
  const [mensaje, setMensaje] = useState('');
  const [mios, setMios] = useState(null);
  const [texto, setTexto] = useState('');
  const [filtroAnio, setFiltroAnio] = useState('');
  const [filtroEstado, setFiltroEstado] = useState('');

  const cargarMios = useCallback(() => api('/tramites/mis').then(setMios).catch((e) => { setMensaje(e.message); setMios([]); }), []);
  useEffect(() => { cargarMios(); }, [cargarMios]);

  // Los enlaces de Inicio y de las notificaciones llegan con ?cod=EXP-...
  useEffect(() => {
    const c = params.get('cod');
    if (!c) return;
    api('/tramites/seguimiento/' + encodeURIComponent(c))
      .then((t) => { setMensaje(''); setAbierto({ tramite: t, vista: 'tiempo' }); })
      .catch((e) => setMensaje(e.message));
  }, [params]);

  const q = texto.trim().toLowerCase();
  const visibles = (mios || []).filter((t) => (!filtroAnio || anio(t) === filtroAnio) && (!filtroEstado || t.estado === filtroEstado) &&
    (!q || [t.codigo, t.procedimiento, t.aclaracion || ''].some((x) => x.toLowerCase().includes(q))));
  const anios = [...new Set((mios || []).map(anio))].sort().reverse();

  function cerrar() { setAbierto(null); if (params.get('cod')) setParams({}); }
  function alCambiar(nuevo) {
    setAbierto((a) => ({ ...a, tramite: nuevo }));
    cargarMios();
    window.dispatchEvent(new Event('tupa-notificaciones'));
  }

  return (
    <section>
      <h1>Seguimiento de trámites</h1>
      <p className="sub">Mira en qué oficina está cada uno de tus expedientes. Solo aparecen los trámites que presentaste.</p>

      <div className="tarjeta filtros-seg">
        <div>
          <label htmlFor="s-buscar">Buscar en tus trámites</label>
          <div className="buscador"><Icono n="buscar" />
            <input id="s-buscar" value={texto} onChange={(e) => setTexto(e.target.value)} placeholder="N.º de expediente o asunto"
              onKeyDown={(e) => { if (e.key === 'Enter' && visibles.length === 1) setAbierto({ tramite: visibles[0], vista: 'tiempo' }); }} /></div>
        </div>
        <div>
          <label htmlFor="s-anio">Año</label>
          <select id="s-anio" value={filtroAnio} onChange={(e) => setFiltroAnio(e.target.value)}>
            <option value="">Todos</option>{anios.map((a) => <option key={a}>{a}</option>)}</select>
        </div>
        <div>
          <label htmlFor="s-estado">Situación</label>
          <select id="s-estado" value={filtroEstado} onChange={(e) => setFiltroEstado(e.target.value)}>
            <option value="">Todas</option>{ESTADOS.map((e) => <option key={e}>{e}</option>)}</select>
        </div>
      </div>

      <p className="estado" role="status">{mensaje || (mios ? `${visibles.length} ${visibles.length === 1 ? 'trámite' : 'trámites'}` : '')}</p>
      {mios === null && <div className="tarjeta vacio">Cargando…</div>}
      {mios && mios.length === 0 && <div className="tarjeta vacio">Aún no tienes trámites registrados.</div>}
      {mios && mios.length > 0 && visibles.length === 0 && <div className="tarjeta vacio">Ningún trámite coincide con esos filtros.</div>}
      <TablaTramites tramites={visibles} abierto={abierto} setAbierto={setAbierto} alCambiar={alCambiar} onCerrar={cerrar} />
    </section>
  );
}
