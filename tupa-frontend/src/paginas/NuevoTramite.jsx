import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api, dinero, esExonerado, plazo, peso } from '../api.js';
import { useAuth, useAviso } from '../auth.jsx';
import Icono from '../componentes/Icono.jsx';

const PASOS = ['Interesado', 'Petición', 'Archivos', 'Confirmar'];
const EXT = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'zip', 'rar'];
const MAX_MB = 50;
const extension = (nombre) => nombre.split('.').pop().toLowerCase();

// Registro del trámite en 4 pasos (RF-03, RF-04, RF-13, RF-14)
export default function NuevoTramite() {
  const { usuario } = useAuth();
  const aviso = useAviso();
  const nav = useNavigate();
  const [params] = useSearchParams();
  const [paso, setPaso] = useState(1);
  const [facultades, setFacultades] = useState([]);
  const [categorias, setCategorias] = useState([]);
  const [procedimientos, setProcedimientos] = useState([]);
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [creado, setCreado] = useState(null);
  const [archivos, setArchivos] = useState({});           // id de requisito -> File
  const [f, setF] = useState({
    facultadId: usuario.facultadId ? String(usuario.facultadId) : '', carreraId: usuario.carreraId ? String(usuario.carreraId) : '',
    telefono: usuario.telefono || '', direccion: usuario.direccion || '', correo: usuario.correo || '', autoriza: false,
    categoriaId: '', procedimientoId: '', tipoDocumento: 'Solicitud', numeroDocumento: '', aclaracion: '', clavePago: '', robot: false,
  });

  useEffect(() => {
    Promise.all([api('/facultades'), api('/categorias'), api('/procedimientos')])
      .then(([fac, cat, pro]) => {
        setFacultades(fac); setCategorias(cat); setProcedimientos(pro);
        const elegido = pro.find((p) => String(p.id) === params.get('proc'));
        if (elegido) setF((x) => ({ ...x, categoriaId: String(elegido.categoriaId), procedimientoId: String(elegido.id) }));
        else if (cat.length) {
          const sinPago = cat.find((c) => {
            const suyos = pro.filter((p) => p.categoriaId === c.id);
            return suyos.length > 0 && suyos.every((p) => Number(p.costo) === 0);
          });
          setF((x) => ({ ...x, categoriaId: String((sinPago || cat[0]).id) }));
        }
      })
      .catch((e) => setError(e.message));
  }, [params]);

  const p = useMemo(() => procedimientos.find((x) => String(x.id) === f.procedimientoId), [procedimientos, f.procedimientoId]);
  const deCategoria = procedimientos.filter((x) => String(x.categoriaId) === f.categoriaId);
  const carreras = (facultades.find((x) => String(x.id) === f.facultadId) || { carreras: [] }).carreras;
  const cambiar = (campo) => (e) => setF({ ...f, [campo]: e.type === 'change' && e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  const elegidos = p ? p.requisitos.filter((r) => archivos[r.id] && EXT.includes(extension(archivos[r.id].name))) : [];
  const total = elegidos.reduce((a, r) => a + archivos[r.id].size, 0);

  function elegirArchivo(r, archivo) {
    const copia = { ...archivos };
    if (archivo) copia[r.id] = archivo; else delete copia[r.id];
    setArchivos(copia);
    setError('');
  }

  function validar(n) {
    if (n === 1) {
      if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(f.correo.trim())) return 'Escribe un correo electrónico válido.';
      if (!/^\d{9}$/.test(f.telefono.trim())) return 'El teléfono móvil debe tener 9 dígitos.';
      if (!f.autoriza) return 'Debes autorizar las notificaciones para continuar.';
    }
    if (n === 2 && !p) return 'Elige el trámite que vas a realizar.';
    if (n === 3) {
      let suma = 0;
      for (const r of p.requisitos) {
        const a = archivos[r.id];
        if (!a) return `Falta adjuntar: ${r.descripcion}. Sin documentos el trámite no será atendido.`;
        if (!EXT.includes(extension(a.name))) return `"${a.name}" no es un formato permitido (${EXT.join(', ')}).`;
        suma += a.size;
      }
      if (suma > MAX_MB * 1048576) return `Los archivos superan el máximo de ${MAX_MB} MB.`;
      if (f.aclaracion.trim().length < 10) return 'Aclara tu petición e indica el destino del documento (mínimo 10 caracteres).';
      if (!esExonerado(p) && !/^\d{4,10}$/.test(f.clavePago.trim())) return 'Ingresa la clave de pago que figura en tu voucher (solo números).';
      if (!f.robot) return 'Marca la casilla "No soy un robot" para continuar.';
    }
    return '';
  }

  function siguiente() {
    const e = validar(paso);
    setError(e);
    if (!e) setPaso(paso + 1);
  }

  async function guardar(ev) {
    ev.preventDefault();
    const e = validar(1) || validar(2) || validar(3);
    if (e) return setError(e);
    const datos = new FormData();
    datos.append('procedimientoId', p.id);
    datos.append('tipoDocumento', f.tipoDocumento);
    if (f.numeroDocumento.trim()) datos.append('numeroDocumento', f.numeroDocumento.trim());
    datos.append('aclaracion', f.aclaracion.trim());
    if (!esExonerado(p)) datos.append('clavePago', f.clavePago.trim());
    datos.append('telefono', f.telefono.trim());
    if (f.direccion.trim()) datos.append('direccion', f.direccion.trim());
    datos.append('correo', f.correo.trim());
    if (f.facultadId) datos.append('facultadId', f.facultadId);
    if (f.carreraId) datos.append('carreraId', f.carreraId);
    p.requisitos.forEach((r) => { datos.append('requisitoIds', r.id); datos.append('archivos', archivos[r.id]); });
    setEnviando(true);
    setError('');
    try {
      const t = await api('/tramites', { metodo: 'POST', formData: datos });
      setCreado(t);
      aviso('Trámite registrado: ' + t.codigo);
      window.dispatchEvent(new Event('tupa-notificaciones'));
    } catch (err) { setError(err.message); } finally { setEnviando(false); }
  }

  if (creado) {
    return (
      <section>
        <h1>Nuevo trámite</h1>
        <div className="tarjeta exito">
          <div className="check-grande"><Icono n="check" s={30} /></div>
          <h2>Trámite registrado</h2>
          <p>Anota tu número de expediente:</p>
          <div className="cod">{creado.codigo}</div>
          <p className="ayuda">Te avisaremos de cada cambio de estado en la campanita de notificaciones.</p>
          <button className="btn" onClick={() => nav('/seguimiento?cod=' + creado.codigo)}>Ver seguimiento</button>{' '}
          <button className="btn-sec" onClick={() => nav('/')}>Ir al inicio</button>
        </div>
      </section>
    );
  }

  const filas = p ? [
    ['Código, DNI o RUC', usuario.codigo], ['Nombres', usuario.nombres],
    ['Facultad', (facultades.find((x) => String(x.id) === f.facultadId) || {}).nombre || '—'],
    ['Carrera', (carreras.find((x) => String(x.id) === f.carreraId) || {}).nombre || '—'],
    ['Teléfono', f.telefono], ['Correo', f.correo], ['Categoría', (categorias.find((x) => String(x.id) === f.categoriaId) || {}).nombre],
    ['Trámite', p.nombre], ['Costo y plazo', `${esExonerado(p) ? 'Exonerado de pago' : dinero(p.costo)} · ${plazo(p.plazoDias)}`],
    ['Documento', f.tipoDocumento + (f.numeroDocumento ? ' ' + f.numeroDocumento : '')], ['Aclaración', f.aclaracion],
    ['Archivos', p.requisitos.map((r) => archivos[r.id] && archivos[r.id].name).filter(Boolean).join(', ')],
    ...(!esExonerado(p) ? [['Clave de pago', f.clavePago]] : []),
  ] : [];

  return (
    <section>
      <h1>Nuevo trámite</h1>
      <div className="aviso-pago"><b>Antes de empezar:</b> si tu trámite tiene costo, primero realiza el pago y ten a la mano tu <b>voucher</b> y tu <b>clave de pago</b>. Si no tiene costo, elige la categoría <b>Trámites exonerados de pago</b>.</div>
      <ol className="pasos" aria-label="Pasos del trámite">
        {PASOS.map((t, i) => (
          <li key={t} className={i + 1 < paso ? 'hecho' : i + 1 === paso ? 'actual' : ''} aria-current={i + 1 === paso ? 'step' : undefined}>
            <span className="num">{i + 1 < paso ? '✓' : i + 1}</span>{t}
          </li>
        ))}
      </ol>
      <form className="tarjeta formulario" onSubmit={guardar} noValidate>
        {paso === 1 && (
          <div className="paso-panel">
            <h2>Datos del interesado</h2>
            <div className="filas">
              <div><label htmlFor="t-doc">Código de estudiante, DNI o RUC</label><input id="t-doc" value={usuario.codigo} readOnly /></div>
              <div><label htmlFor="t-nombre">Nombres y apellidos</label><input id="t-nombre" value={usuario.nombres} readOnly /></div>
            </div>
            <p className="ayuda">Estos datos vienen de tu cuenta. Si no son correctos, comunícate con la Mesa de Partes.</p>
            <div className="filas">
              <div><label htmlFor="t-facultad">Facultad</label>
                <select id="t-facultad" value={f.facultadId} onChange={(e) => setF({ ...f, facultadId: e.target.value, carreraId: '' })}>
                  <option value="">Selecciona…</option>{facultades.map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}</select></div>
              <div><label htmlFor="t-carrera">Carrera profesional</label>
                <select id="t-carrera" value={f.carreraId} onChange={cambiar('carreraId')} disabled={!f.facultadId}>
                  <option value="">Selecciona…</option>{carreras.map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}</select></div>
            </div>
            <div className="filas">
              <div><label htmlFor="t-tel">Teléfono móvil</label><input id="t-tel" value={f.telefono} onChange={cambiar('telefono')} inputMode="tel" placeholder="9 dígitos" /></div>
              <div><label htmlFor="t-dir">Dirección (opcional)</label><input id="t-dir" maxLength={200} value={f.direccion} onChange={cambiar('direccion')} placeholder="Calle, número, distrito" /></div>
            </div>
            <label htmlFor="t-correo">Correo electrónico de contacto</label>
            <input id="t-correo" maxLength={120} type="email" value={f.correo} onChange={cambiar('correo')} placeholder="nombre@correo.com" />
            <label className="check"><input type="checkbox" checked={f.autoriza} onChange={cambiar('autoriza')} /> Autorizo que la UNSAAC me notifique sobre este trámite (los avisos llegan a la campanita del sistema).</label>
          </div>
        )}
        {paso === 2 && (
          <div className="paso-panel">
            <h2>Datos de la petición</h2>
            <label htmlFor="t-cat">Categoría (la misma por la que pagaste)</label>
            <select id="t-cat" value={f.categoriaId} onChange={(e) => setF({ ...f, categoriaId: e.target.value, procedimientoId: '' })}>
              {categorias.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}</select>
            <fieldset className="lista-tramites"><legend>Trámites disponibles (elige uno)</legend>
              {deCategoria.map((x) => (
                <label key={x.id} className={'opcion' + (String(x.id) === f.procedimientoId ? ' sel' : '')}>
                  <input type="radio" name="tramite" value={x.id} checked={String(x.id) === f.procedimientoId} onChange={() => { setF({ ...f, procedimientoId: String(x.id), clavePago: '' }); setArchivos({}); }} /> {x.nombre}
                  <small>{esExonerado(x) ? <span className="exo">Exonerado de pago</span> : dinero(x.costo)}</small>
                </label>
              ))}
            </fieldset>
            {p && <div className="info">Oficina: <b>{p.oficina}</b> · Costo: <b>{esExonerado(p) ? 'Exonerado' : dinero(p.costo)}</b> · Plazo: <b>{plazo(p.plazoDias)}</b></div>}
            <label htmlFor="t-solicito">Solicito</label>
            <input id="t-solicito" value={p ? p.nombre : ''} readOnly placeholder="Se completa al elegir el trámite" />
            <div className="filas">
              <div><label htmlFor="t-tdoc">Tipo de documento</label>
                <select id="t-tdoc" value={f.tipoDocumento} onChange={cambiar('tipoDocumento')}><option>Solicitud</option><option>Carta</option><option>Oficio</option><option>Informe</option></select></div>
              <div><label htmlFor="t-ndoc">Número de documento (opcional)</label><input id="t-ndoc" value={f.numeroDocumento} onChange={cambiar('numeroDocumento')} placeholder="Ej. 001-2026" /></div>
            </div>
          </div>
        )}
        {paso === 3 && p && (
          <div className="paso-panel">
            <h2>Archivo digital</h2>
            <p className="ayuda">Obligatorio: voucher de pago (si tiene costo) y los requisitos del trámite. PDF, DOC, DOCX, XLS, XLSX, ZIP o RAR; máximo 50 MB en total. Usa nombres cortos, sin tildes ni símbolos. <b>Si no adjuntas documentos, el trámite no será atendido.</b></p>
            {p.requisitos.map((r) => {
              const a = archivos[r.id];
              const valido = a && EXT.includes(extension(a.name));
              return (
                <div key={r.id} className={'req-fila' + (valido ? ' listo' : a ? ' malo' : '')}>
                  <span className="nombre">{r.descripcion}</span>
                  <span className="archivo">{a ? <>{valido && <span className="vcheck">✓ </span>}{a.name} ({peso(a.size)})</> : 'Sin archivo'}</span>
                  <input type="file" id={'arch-' + r.id} onChange={(e) => { elegirArchivo(r, e.target.files[0]); e.target.value = ''; }} />
                  <label className="subir" htmlFor={'arch-' + r.id}>Elegir archivo</label>
                  {a && <button type="button" className="quitar" aria-label="Quitar archivo" title="Quitar archivo" onClick={() => elegirArchivo(r, null)}>×</button>}
                </div>
              );
            })}
            <div className="medidor">
              <div className="medidor-barra"><div style={{ width: Math.min(100, (elegidos.length / Math.max(1, p.requisitos.length)) * 100) + '%' }} /></div>
              <span>{elegidos.length} de {p.requisitos.length} archivos · {total ? peso(total) : '0 KB'} de {MAX_MB} MB</span>
            </div>
            <label htmlFor="t-aclara">Aclara tu petición e indica el destino del documento <small>(máx. 180 caracteres)</small></label>
            <textarea id="t-aclara" rows="3" maxLength={180} value={f.aclaracion} onChange={cambiar('aclaracion')} placeholder="Ej. Para la Dirección de Escuela de Ingeniería Informática, para postular a prácticas" />
            <div className={'contador-car' + (f.aclaracion.length >= 160 ? ' alto' : '')}>{f.aclaracion.length} / 180</div>
            {!esExonerado(p) && (
              <div><label htmlFor="t-clave">Clave de pago <small>(figura en tu voucher)</small></label>
                <input id="t-clave" value={f.clavePago} onChange={cambiar('clavePago')} inputMode="numeric" placeholder="Ej. 49625" />
                <details className="ayuda-clave"><summary>¿Dónde encuentro mi clave de pago?</summary>Está en el comprobante (voucher) que recibes al pagar. Puede verse distinta según el medio de pago.</details></div>
            )}
            <label className="check robot"><input type="checkbox" checked={f.robot} onChange={cambiar('robot')} /> No soy un robot</label>
          </div>
        )}
        {paso === 4 && (
          <div className="paso-panel">
            <h2>Confirmar datos</h2>
            <p className="ayuda">Revisa tu información. Si algo está mal, vuelve al paso correspondiente.</p>
            <dl className="resumen-lista">{filas.map(([k, v]) => <div key={k} style={{ display: 'contents' }}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
          </div>
        )}
        {error && <p className="error" role="alert" style={{ whiteSpace: 'pre-line' }}>{error}</p>}
        <div className="botones">
          {paso > 1 && <button type="button" className="btn-sec" onClick={() => { setError(''); setPaso(paso - 1); }}>Anterior</button>}
          {paso < 4 && <button type="button" className="btn" onClick={siguiente}>Siguiente</button>}
          {paso === 4 && <button type="submit" className="btn" disabled={enviando}>{enviando ? 'Guardando…' : 'Guardar trámite'}</button>}
        </div>
      </form>
    </section>
  );
}
