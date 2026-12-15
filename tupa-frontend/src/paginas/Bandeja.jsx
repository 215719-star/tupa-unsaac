import { useCallback, useEffect, useState } from 'react';
import { api, dinero } from '../api.js';
import { useAviso } from '../auth.jsx';
import Etq from '../componentes/Etq.jsx';
import Icono from '../componentes/Icono.jsx';
import Visor from '../componentes/Visor.jsx';

const ESTADOS = ['', 'Registrado', 'En revisión', 'Observado', 'Aprobado', 'Finalizado'];

// RF-08, RF-09, RF-15, RF-16: la oficina revisa los trámites, valida u observa documentos y cambia el estado
export default function Bandeja() {
  const [lista, setLista] = useState(null);
  const [estado, setEstado] = useState('');
  const [texto, setTexto] = useState('');
  const [error, setError] = useState('');
  const [abierto, setAbierto] = useState(null);

  const cargar = useCallback(() => api('/bandeja').then((r) => { setLista(r); setError(''); }).catch((e) => { setError(e.message); setLista([]); }), []);
  useEffect(() => { cargar(); }, [cargar]);

  const cuenta = (e) => (lista || []).filter((t) => t.estado === e).length;
  const q = texto.trim().toLowerCase();
  const visibles = (lista || []).filter((t) => (!estado || t.estado === estado) &&
    (!q || t.codigo.toLowerCase().includes(q) || t.solicitante.toLowerCase().includes(q)));
  const actual = abierto && (lista || []).find((t) => t.id === abierto);

  function actualizado(t) {
    setLista((l) => l.map((x) => (x.id === t.id ? t : x)));
  }

  return (
    <section>
      <h1>Bandeja de trámites</h1>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="stats">
        {[['', 'Total de trámites', (lista || []).length], ['rev', 'En revisión', cuenta('En revisión')], ['obs', 'Observados', cuenta('Observado')], ['ok', 'Finalizados', cuenta('Finalizado')]]
          .map(([k, t, n]) => <div key={t} className={'stat ' + k}><b>{n}</b><span>{t}</span></div>)}
      </div>
      <div className="barra-filtros">
        <div className="buscador corto"><Icono n="buscar" />
          <input value={texto} onChange={(e) => setTexto(e.target.value)} placeholder="Buscar por código o solicitante" aria-label="Buscar trámite" /></div>
        <div className="chips">
          {ESTADOS.map((e) => <button key={e} className={'chip' + (e === estado ? ' activo' : '')} onClick={() => setEstado(e)}>{e || 'Todos'}</button>)}
        </div>
      </div>
      <div className="tabla-caja">
        <table className="tabla">
          <thead><tr><th>Expediente</th><th>Procedimiento</th><th>Solicitante</th><th>Fecha</th><th>Estado</th><th></th></tr></thead>
          <tbody>
            {lista === null && <tr><td colSpan="6">Cargando…</td></tr>}
            {lista && visibles.length === 0 && <tr><td colSpan="6">No hay trámites con esos filtros.</td></tr>}
            {visibles.map((t) => (
              <tr key={t.id}>
                <td><b>{t.codigo}</b></td><td>{t.procedimiento}</td><td>{t.solicitante}</td><td>{t.fecha}</td><td><Etq e={t.estado} /></td>
                <td><button className="btn-sec peq" onClick={() => setAbierto(t.id)}>Revisar</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {actual && <Revision tramite={actual} alActualizar={actualizado} onCerrar={() => setAbierto(null)} />}
    </section>
  );
}

function Revision({ tramite: t, alActualizar, onCerrar }) {
  const aviso = useAviso();
  const [mensaje, setMensaje] = useState({ texto: '', ok: false });
  const [observando, setObservando] = useState(null);
  const [motivo, setMotivo] = useState('');
  const [visto, setVisto] = useState(null);
  const faltan = t.documentos.filter((d) => d.estado !== 'Validado').length;
  const cerrado = t.estado === 'Aprobado' || t.estado === 'Finalizado';

  useEffect(() => {
    const tecla = (e) => { if (e.key === 'Escape' && !visto) onCerrar(); };
    document.addEventListener('keydown', tecla);
    return () => document.removeEventListener('keydown', tecla);
  }, [onCerrar, visto]);

  async function accion(ruta, cuerpo) {
    setMensaje({ texto: '', ok: false });
    try {
      const nuevo = await api(ruta, { metodo: 'PUT', cuerpo });
      alActualizar(nuevo);
      setObservando(null);
      setMotivo('');
      aviso(`Expediente ${nuevo.codigo}: ${nuevo.estado}`);
    } catch (e) { setMensaje({ texto: e.message, ok: false }); }
  }

  return (
    <>
      <div className="drawer-fondo" onClick={onCerrar} />
      <aside className="drawer" aria-label="Revisión del trámite">
        <button className="cerrar" aria-label="Cerrar" onClick={onCerrar}>×</button>
        <h2>{t.codigo}</h2>
        <p className="peq-txt"><b>{t.procedimiento}</b> · {t.oficina}</p>
        <div className="persona">
          <b>{t.solicitante}</b> ({t.codigoSolicitante})<br />{t.facultad}<br />{t.correo} · {t.telefono}<br />
          {t.clavePago && <>Clave de pago: <b>{t.clavePago}</b> · </>}Costo: <b>{Number(t.costo) === 0 ? 'Exonerado' : dinero(t.costo)}</b><br />
          {t.tipoDocumento}{t.numeroDocumento ? ' ' + t.numeroDocumento : ''} · {t.aclaracion}
        </div>
        <p><Etq e={t.estado} /></p>
        <h3>Revisión de documentos</h3>
        {t.documentos.map((d) => (
          <div className="doc-fila" key={d.id}>
            <span className="n">{d.nombre}<small>{d.archivo}</small></span>
            <Etq e={d.estado} />
            <button className="btn-sec peq" onClick={() => setVisto(d)}>Ver</button>
            {!cerrado && (
              <>
                <button className="btn btn-ok peq" disabled={d.estado === 'Validado'} onClick={() => accion('/documentos/' + d.id + '/validar')}>Validar</button>
                <button className="btn-obs btn-sec peq" onClick={() => { setObservando(d.id); setMotivo(''); }}>Observar</button>
              </>
            )}
            {d.observacion && <div className="obs-nota">Observación: {d.observacion}</div>}
            {observando === d.id && (
              <div className="obs-form">
                <label htmlFor="obs-motivo">Motivo de la observación</label>
                <textarea id="obs-motivo" rows="2" autoFocus value={motivo} onChange={(e) => setMotivo(e.target.value)} placeholder="Ej. La copia no es legible. Súbela nuevamente en PDF." />
                <button className="btn peq" style={{ margin: 0 }} onClick={() => accion('/documentos/' + d.id + '/observar', { motivo })}>Confirmar observación</button>{' '}
                <button className="btn-sec peq" onClick={() => setObservando(null)}>Cancelar</button>
              </div>
            )}
          </div>
        ))}
        {mensaje.texto && <p className={'error' + (mensaje.ok ? ' ok' : '')} role="alert">{mensaje.texto}</p>}
        {!cerrado && <p className="ayuda">{faltan === 0 ? 'Todos los documentos están validados: ya puedes aprobar el trámite.'
          : `Para aprobar falta validar ${faltan} ${faltan === 1 ? 'documento' : 'documentos'}.`}</p>}
        {t.estado === 'Finalizado' ? <p className="fin-ok">✓ Trámite finalizado: el documento está listo para recoger.</p> : (
          <div className="acc-final">
            <button className="btn" disabled={cerrado || faltan > 0} onClick={() => accion('/tramites/' + t.id + '/estado', { estado: 'Aprobado' })}>Aprobar trámite</button>
            <button className="btn-sec" disabled={t.estado !== 'Aprobado'} onClick={() => accion('/tramites/' + t.id + '/estado', { estado: 'Finalizado' })}>Finalizar</button>
          </div>
        )}
        <h3 style={{ marginTop: '1.4rem' }}>Recorrido</h3>
        <ul className="tl">{t.historial.map((h, i) => <li key={i} className={h.detalle.startsWith('Observado') ? 'obs' : ''}>{h.detalle}<small>{h.fecha}</small></li>)}</ul>
      </aside>
      {visto && <Visor doc={visto} tramite={t} onCerrar={() => setVisto(null)} />}
    </>
  );
}
