import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAviso } from '../auth.jsx';

const COL = { Registrado: '#9a8f8b', 'En revisión': '#1f5fa8', Observado: '#d08a00', Aprobado: '#5aa36f', Finalizado: '#2f7d4f' };
const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'setiembre', 'octubre', 'noviembre', 'diciembre'];
const nombreMes = (k) => { const [a, m] = k.split('-'); return MESES[Number(m) - 1] + ' ' + a; };

function Barras({ datos, vacio }) {
  const max = Math.max(1, ...datos.map((d) => d.cantidad));
  if (!datos.length) return <p className="vacio">{vacio}</p>;
  return datos.map((d) => (
    <div className="barra-fila" key={d.nombre}>
      <span>{d.nombre}</span><div className="pista"><div className="rell" style={{ width: (d.cantidad / max) * 100 + '%' }} /></div><b>{d.cantidad}</b>
    </div>
  ));
}

// RF-10: reportes por estado, procedimiento, oficina y mes; descarga en CSV
export default function Reportes() {
  const aviso = useAviso();
  const [r, setR] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api('/reportes/resumen').then(setR).catch((e) => setError(e.message)); }, []);

  async function descargar() {
    try {
      const res = await api('/reportes/tramites.csv', { crudo: true });
      const url = URL.createObjectURL(await res.blob());
      const a = document.createElement('a');
      a.href = url; a.download = 'reporte-tramites.csv'; a.click();
      URL.revokeObjectURL(url);
      aviso('Reporte descargado');
    } catch (e) { setError(e.message); }
  }

  if (error) return <section><h1>Reportes y estadísticas</h1><p className="error" role="alert">{error}</p></section>;
  if (!r) return <section><h1>Reportes y estadísticas</h1><p className="vacio">Cargando…</p></section>;

  let acum = 0;
  const trozos = Object.keys(COL).map((e) => {
    const a = acum; const b = acum + (r.total ? (r.porEstado[e] / r.total) * 100 : 0); acum = b;
    return `${COL[e]} ${a}% ${b}%`;
  });
  return (
    <section>
      <div className="cab-seccion"><h1>Reportes y estadísticas</h1><button className="btn-sec peq" onClick={descargar}>Descargar CSV</button></div>
      <div className="stats">
        {[['', 'Total de trámites', r.total], ['rev', 'En revisión', r.porEstado['En revisión']], ['obs', 'Observados', r.porEstado.Observado], ['ok', 'Finalizados', r.porEstado.Finalizado]]
          .map(([k, t, n]) => <div key={t} className={'stat ' + k}><b>{n}</b><span>{t}</span></div>)}
      </div>
      <div className="dos-col">
        <div className="tarjeta"><h2>Trámites por procedimiento</h2><Barras datos={r.porProcedimiento} vacio="Aún no hay trámites." /></div>
        <div className="tarjeta"><h2>Trámites por estado</h2>
          <div className="dona-caja">
            <div className="dona" style={{ background: r.total ? `conic-gradient(${trozos.join(',')})` : '#e9e4e1' }}><div className="dona-centro">{r.total}</div></div>
            <div className="leyenda">{Object.keys(COL).map((e) => <div key={e}><i style={{ background: COL[e] }} />{e}: <b>{r.porEstado[e]}</b></div>)}</div>
          </div>
        </div>
      </div>
      <div className="dos-col">
        <div className="tarjeta"><h2>Trámites por oficina</h2><Barras datos={r.porOficina} vacio="Aún no hay trámites." /></div>
        <div className="tarjeta"><h2>Trámites por mes</h2><Barras datos={r.porMes.map((m) => ({ nombre: nombreMes(m.nombre), cantidad: m.cantidad }))} vacio="Aún no hay trámites." /></div>
      </div>
    </section>
  );
}
