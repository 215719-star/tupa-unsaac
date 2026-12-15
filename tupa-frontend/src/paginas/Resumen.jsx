import { useEffect, useState } from 'react';
import { api } from '../api.js';

const ESTADOS = [['Registrado', '#9b9194'], ['En revisión', '#1f5fa8'], ['Observado', '#c97b00'], ['Aprobado', '#5aa877'], ['Finalizado', '#2f7d4f']];
const MESES = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Setiembre', 'Octubre', 'Noviembre', 'Diciembre'];
const dia = (f) => Date.UTC(+f.slice(6, 10), +f.slice(3, 5) - 1, +f.slice(0, 2));

// Resumen personal: cuántos trámites tiene el usuario, en qué estado y cuánto demoran
export default function Resumen() {
  const [mios, setMios] = useState(null);
  const [error, setError] = useState('');
  const [anio, setAnio] = useState('');
  const [mes, setMes] = useState('');
  useEffect(() => { api('/tramites/mis').then(setMios).catch((e) => { setError(e.message); setMios([]); }); }, []);

  const anios = [...new Set((mios || []).map((t) => t.fecha.slice(6, 10)))].sort().reverse();
  const lista = (mios || []).filter((t) => (!anio || t.fecha.slice(6, 10) === anio) && (!mes || t.fecha.slice(3, 5) === mes));
  const de = (...e) => lista.filter((t) => e.includes(t.estado)).length;
  const demoras = lista.filter((t) => t.estado === 'Finalizado').map((t) => {
    const fin = [...t.historial].reverse().find((h) => h.detalle.startsWith('Finalizado'));
    return fin ? Math.round((dia(fin.fecha) - dia(t.fecha)) / 86400000) : null;
  }).filter((d) => d !== null);
  const promedio = demoras.length ? Math.round((demoras.reduce((a, b) => a + b, 0) / demoras.length) * 10) / 10 : null;
  const porTipo = Object.entries(lista.reduce((m, t) => ({ ...m, [t.procedimiento]: (m[t.procedimiento] || 0) + 1 }), {})).sort((a, b) => b[1] - a[1]);
  const mayor = Math.max(1, ...porTipo.map(([, n]) => n));
  const tarjetas = [['', 'Solicitudes', lista.length, 'en el periodo'], ['rev', 'En proceso', de('Registrado', 'En revisión', 'Aprobado'), 'en trámite'],
    ['obs', 'Observadas', de('Observado'), 'requieren tu atención'], ['ok', 'Finalizadas', de('Finalizado'), 'listas para recoger'],
    ['', 'Tiempo promedio', promedio === null ? '—' : promedio < 1 ? '< 1' : promedio, 'días hasta finalizar']];

  return (
    <section>
      <h1>Mi resumen</h1>
      <p className="sub">En qué estado se encuentran tus solicitudes y cuánto tiempo toman.</p>
      <div className="tarjeta filtros-fecha">
        <div><label htmlFor="r-anio">Año</label><select id="r-anio" value={anio} onChange={(e) => setAnio(e.target.value)}><option value="">Todos</option>{anios.map((a) => <option key={a}>{a}</option>)}</select></div>
        <div><label htmlFor="r-mes">Mes</label><select id="r-mes" value={mes} onChange={(e) => setMes(e.target.value)}><option value="">Todo el año</option>{MESES.map((m, i) => <option key={m} value={String(i + 1).padStart(2, '0')}>{m}</option>)}</select></div>
        <button className="btn-sec" disabled={!anio && !mes} onClick={() => { setAnio(''); setMes(''); }}>Limpiar</button>
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="stats">{tarjetas.map(([k, t, n, sub]) => <div key={t} className={'stat ' + k}><b>{n}</b><span>{t}</span><div className="peq-txt">{sub}</div></div>)}</div>
      {mios && lista.length === 0 && <div className="tarjeta vacio">No hay solicitudes en este periodo.</div>}
      {lista.length > 0 && (
        <div className="dos-col">
          <div className="tarjeta">
            <h2>Estado de mis solicitudes</h2>
            {ESTADOS.map(([e, color]) => (
              <div className="barra-fila" key={e}><span>{e}</span><div className="pista"><div className="rell" style={{ width: (de(e) / lista.length) * 100 + '%', minWidth: de(e) ? 3 : 0, background: color }} /></div><b>{de(e)}</b></div>
            ))}
          </div>
          <div className="tarjeta">
            <h2>Por tipo de trámite</h2>
            {porTipo.map(([nombre, n]) => (
              <div className="barra-fila" key={nombre}><span>{nombre}</span><div className="pista"><div className="rell" style={{ width: (n / mayor) * 100 + '%' }} /></div><b>{n}</b></div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
}
