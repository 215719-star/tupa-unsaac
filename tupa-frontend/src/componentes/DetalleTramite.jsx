import { useEffect, useRef, useState } from 'react';
import Etq from './Etq.jsx';
import Visor from './Visor.jsx';
import { api, dinero } from '../api.js';
import { useAviso } from '../auth.jsx';

const VISTAS = [['tiempo', 'Línea de tiempo'], ['tabla', 'Tabla'], ['grafico', 'Gráfico'], ['documentos', 'Documentos']];
// En qué paso del camino está el trámite según su situación
const PASO_ACTUAL = { Registrado: 1, 'En revisión': 1, Observado: 0, Aprobado: 2, Finalizado: 3 };
const pasoDe = (detalle) => (/^(Trámite registrado|Documento corregido|Observado)/.test(detalle) ? 0
  : detalle.startsWith('Aprobado') ? 2 : detalle.startsWith('Finalizado') ? 3 : 1);

// Ventana de seguimiento de un expediente. Si es del usuario, permite volver a subir los documentos observados.
export default function DetalleTramite({ tramite, vistaInicial = 'tiempo', esDueno, alCambiar, onCerrar }) {
  const aviso = useAviso();
  const [vista, setVista] = useState(vistaInicial);
  const [nodo, setNodo] = useState(PASO_ACTUAL[tramite.estado] ?? 1);
  const [visto, setVisto] = useState(null);
  const [error, setError] = useState('');
  const cerrarRef = useRef(null);

  useEffect(() => { cerrarRef.current?.focus(); }, []);
  useEffect(() => {
    const tecla = (e) => { if (e.key === 'Escape' && !visto) onCerrar(); };
    document.addEventListener('keydown', tecla);
    return () => document.removeEventListener('keydown', tecla);
  }, [onCerrar, visto]);

  async function subsanar(doc, archivo) {
    if (!archivo) return;
    setError('');
    const total = tramite.documentos.reduce((a, d) => a + (d.id === doc.id ? archivo.size : d.tamanoBytes), 0);
    if (total > 50 * 1048576) return setError('Los archivos superan el máximo de 50 MB en total');
    const f = new FormData();
    f.append('archivo', archivo);
    try {
      const nuevo = await api('/documentos/' + doc.id + '/subsanar', { metodo: 'POST', formData: f });
      aviso('Documento enviado de nuevo');
      alCambiar(nuevo);
    } catch (e) { setError(e.message); }
  }

  const actual = PASO_ACTUAL[tramite.estado] ?? 1;
  const pasos = [['Solicitante', tramite.solicitante], ['Oficina responsable', tramite.oficina], ['Aprobación', tramite.oficina], ['Entrega', 'Documento listo para recoger']];
  const observados = tramite.documentos.filter((d) => d.estado === 'Observado').length;
  const movimientos = tramite.historial;
  const delNodo = movimientos.filter((h) => pasoDe(h.detalle) === nodo);

  return (
    <div className="seg" role="dialog" aria-modal="true" aria-labelledby="seg-titulo" onClick={(e) => { if (e.target === e.currentTarget) onCerrar(); }}>
      <div className="seg-caja">
        <div className="seg-cab">
          <h2 id="seg-titulo">Seguimiento del trámite</h2>
          <Etq e={tramite.estado} />
          <button ref={cerrarRef} className="icono-cerrar" aria-label="Cerrar" onClick={onCerrar}>×</button>
        </div>
        <div className="seg-cuerpo">
          <dl className="seg-datos">
            <div><dt>Expediente</dt><dd>{tramite.codigo}</dd></div>
            <div><dt>Interesado</dt><dd>{tramite.solicitante} ({tramite.codigoSolicitante})</dd></div>
            <div><dt>Trámite</dt><dd>{tramite.procedimiento}</dd></div>
            <div><dt>Oficina</dt><dd>{tramite.oficina}</dd></div>
            <div><dt>Clave de pago</dt><dd>{tramite.clavePago || '—'}</dd></div>
            <div><dt>Costo</dt><dd>{Number(tramite.costo) === 0 ? 'Exonerado de pago' : dinero(tramite.costo)}</dd></div>
            <div><dt>Movimientos</dt><dd>{movimientos.length} {movimientos.length === 1 ? 'registrado' : 'registrados'}</dd></div>
            <div><dt>Fecha de registro</dt><dd>{tramite.fecha}</dd></div>
            <div className="ancho"><dt>Asunto</dt><dd>{tramite.aclaracion}</dd></div>
          </dl>
          {esDueno && observados > 0 && (
            <div className="seg-alerta">
              <span>Tienes {observados === 1 ? 'un documento observado' : observados + ' documentos observados'}.</span>
              {vista !== 'documentos' && <button className="btn peq" onClick={() => setVista('documentos')}>Corregir ahora</button>}
            </div>
          )}
          <div className="chips" role="tablist" aria-label="Vistas del seguimiento">
            {VISTAS.map(([v, t]) => <button key={v} role="tab" aria-selected={vista === v} className={'chip' + (vista === v ? ' activo' : '')} onClick={() => setVista(v)}>{t}</button>)}
          </div>

          {vista === 'tiempo' && (
            <ul className="tl">
              {[...movimientos].reverse().map((h, i) => (
                <li key={i} className={h.detalle.startsWith('Observado') ? 'obs' : ''}>{h.detalle}{i === 0 && <span className="ultimo">Último</span>}<small>{h.fecha}</small></li>
              ))}
            </ul>
          )}
          {vista === 'tabla' && (
            <div className="tabla-caja"><table className="tabla">
              <thead><tr><th>#</th><th>Fecha</th><th>Movimiento</th><th>Situación</th></tr></thead>
              <tbody>{movimientos.map((h, i) => <tr key={i}><td>{i + 1}</td><td>{h.fecha}</td><td>{h.detalle}</td><td><Etq e={h.estado} /></td></tr>)}</tbody>
            </table></div>
          )}
          {vista === 'grafico' && (
            <>
              <p className="ayuda">Haz clic en un paso para ver sus movimientos.</p>
              <ol className="ruta">
                {pasos.map(([t, sub], i) => (
                  <li key={t} className={(i === actual ? 'aqui' : i < actual || (tramite.estado === 'Observado' && i === 1) ? 'visitado' : '') + (i === actual && tramite.estado === 'Observado' ? ' obs' : '')}>
                    <button type="button" aria-pressed={nodo === i} onClick={() => setNodo(i)}>
                      <b>{t}</b><span>{sub}</span>{i === actual && <em>Está aquí</em>}
                    </button>
                  </li>
                ))}
              </ol>
              <ul className="ruta-detalle">
                {delNodo.length === 0 && <li>El trámite todavía no tiene movimientos en este paso.</li>}
                {delNodo.map((h, i) => <li key={i}>{h.detalle}<small>{h.fecha}</small></li>)}
              </ul>
            </>
          )}
          {vista === 'documentos' && (
            <>
              {error && <p className="error" role="alert">{error}</p>}
              <div className="tabla-caja">
                <table className="tabla">
                  <thead><tr><th>Documento</th><th>Estado</th><th></th></tr></thead>
                  <tbody>
                    {tramite.documentos.map((d) => (
                      <tr key={d.id}>
                        <td>
                          {d.nombre}
                          <div className="peq-txt">{d.archivo}</div>
                          {d.observacion && <div className="obs-nota">Observación: {d.observacion}</div>}
                        </td>
                        <td><Etq e={d.estado} /></td>
                        <td>
                          <button className="btn-sec peq" onClick={() => setVisto(d)}>Ver</button>{' '}
                          {esDueno && d.estado === 'Observado' && (
                            <>
                              <input type="file" className="archivo-oculto" id={'sub-' + d.id} onChange={(e) => { subsanar(d, e.target.files[0]); e.target.value = ''; }} />
                              <label className="btn peq subsanar" htmlFor={'sub-' + d.id} style={{ margin: 0 }}>Subir de nuevo</label>
                            </>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </div>
        <div className="seg-pie">
          <button className="btn-sec" onClick={onCerrar}>Cerrar</button>
          <button className="btn" onClick={() => window.print()}>Imprimir</button>
        </div>
      </div>
      {visto && <Visor doc={visto} tramite={tramite} onCerrar={() => setVisto(null)} />}
    </div>
  );
}
