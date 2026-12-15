import { useCallback, useEffect, useState } from 'react';
import { api, dinero } from '../api.js';
import { useAuth, useAviso } from '../auth.jsx';
import Mensaje from '../componentes/Mensaje.jsx';

const PESTANAS = [['procedimientos', 'Procedimientos'], ['categorias', 'Categorías'], ['oficinas', 'Oficinas'], ['personal', 'Personal']];

// Módulos de mantenimiento (solo administrador)
export default function Mantenimiento() {
  const [pestana, setPestana] = useState('procedimientos');
  return (
    <section>
      <h1>Mantenimiento</h1>
      <p className="sub">Administra los procedimientos del TUPA, sus requisitos, las oficinas y el personal.</p>
      <div className="chips" role="tablist">
        {PESTANAS.map(([id, texto]) => (
          <button key={id} role="tab" aria-selected={pestana === id} className={'chip' + (pestana === id ? ' activo' : '')} onClick={() => setPestana(id)}>{texto}</button>
        ))}
      </div>
      {pestana === 'procedimientos' && <Procedimientos />}
      {pestana === 'categorias' && <ListaNombres ruta="/mantenimiento/categorias" singular="categoría" />}
      {pestana === 'oficinas' && <ListaNombres ruta="/mantenimiento/oficinas" singular="oficina" />}
      {pestana === 'personal' && <Personal />}
    </section>
  );
}

// ---------- Categorías y oficinas (misma pantalla) ----------
function ListaNombres({ ruta, singular }) {
  const aviso = useAviso();
  const [lista, setLista] = useState(null);
  const [nuevo, setNuevo] = useState('');
  const [editando, setEditando] = useState(null);
  const [error, setError] = useState('');
  const cargar = useCallback(() => api(ruta).then(setLista).catch((e) => setError(e.message)), [ruta]);
  useEffect(() => { setLista(null); setError(''); cargar(); }, [cargar]);

  async function ejecutar(promesa, texto) {
    setError('');
    try { await promesa; aviso(texto); setNuevo(''); setEditando(null); await cargar(); } catch (e) { setError(e.message); }
  }

  return (
    <div className="tarjeta">
      <h2>{singular === 'oficina' ? 'Oficinas' : 'Categorías'}</h2>
      <form className="fila-form" onSubmit={(e) => { e.preventDefault(); ejecutar(api(ruta, { metodo: 'POST', cuerpo: { nombre: nuevo } }), `Se creó la ${singular}`); }}>
        <input value={nuevo} onChange={(e) => setNuevo(e.target.value)} placeholder={`Nombre de la nueva ${singular}`} aria-label={`Nombre de la nueva ${singular}`} />
        <button className="btn" type="submit">Agregar</button>
      </form>
      <Mensaje texto={error} />
      <div className="tabla-caja">
        <table className="tabla">
          <thead><tr><th>Nombre</th><th></th></tr></thead>
          <tbody>
            {lista === null && <tr><td colSpan="2">Cargando…</td></tr>}
            {(lista || []).map((x) => (
              <tr key={x.id}>
                <td>{editando && editando.id === x.id
                  ? <input value={editando.nombre} onChange={(e) => setEditando({ ...editando, nombre: e.target.value })} aria-label="Nuevo nombre" />
                  : x.nombre}</td>
                <td style={{ whiteSpace: 'nowrap' }}>
                  {editando && editando.id === x.id ? (
                    <>
                      <button className="btn peq" onClick={() => ejecutar(api(`${ruta}/${x.id}`, { metodo: 'PUT', cuerpo: { nombre: editando.nombre } }), 'Cambios guardados')}>Guardar</button>{' '}
                      <button className="btn-sec peq" onClick={() => setEditando(null)}>Cancelar</button>
                    </>
                  ) : (
                    <>
                      <button className="btn-sec peq" onClick={() => setEditando({ id: x.id, nombre: x.nombre })}>Editar</button>{' '}
                      <button className="btn-obs btn-sec peq" onClick={() => { if (window.confirm(`¿Eliminar la ${singular} "${x.nombre}"?`)) ejecutar(api(`${ruta}/${x.id}`, { metodo: 'DELETE' }), `Se eliminó la ${singular}`); }}>Eliminar</button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

// ---------- Procedimientos y requisitos ----------
const FORM_VACIO = { id: null, nombre: '', categoriaId: '', oficinaId: '', costo: '0', plazoDias: '3', activo: true, requisitos: '' };

function Procedimientos() {
  const aviso = useAviso();
  const [lista, setLista] = useState(null);
  const [categorias, setCategorias] = useState([]);
  const [oficinas, setOficinas] = useState([]);
  const [form, setForm] = useState(null);
  const [error, setError] = useState('');

  const cargar = useCallback(() => api('/mantenimiento/procedimientos').then(setLista).catch((e) => setError(e.message)), []);
  useEffect(() => {
    cargar();
    api('/categorias').then(setCategorias).catch(() => {});
    api('/oficinas').then(setOficinas).catch(() => {});
  }, [cargar]);

  const nuevo = () => { setError(''); setForm({ ...FORM_VACIO, categoriaId: String(categorias[0]?.id || ''), oficinaId: String(oficinas[0]?.id || '') }); };
  const editar = (p) => {
    setError('');
    setForm({ id: p.id, nombre: p.nombre, categoriaId: String(p.categoriaId), oficinaId: String(p.oficinaId), costo: String(p.costo), plazoDias: String(p.plazoDias), activo: p.activo, requisitos: p.requisitos.map((r) => r.descripcion).join('\n') });
  };
  const cambiar = (campo) => (e) => setForm({ ...form, [campo]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  async function guardar(e) {
    e.preventDefault();
    setError('');
    const cuerpo = {
      categoriaId: Number(form.categoriaId), oficinaId: Number(form.oficinaId), nombre: form.nombre.trim(),
      costo: Number(form.costo), plazoDias: Number(form.plazoDias), activo: form.activo,
      requisitos: form.requisitos.split('\n').map((x) => x.trim()).filter(Boolean),
    };
    try {
      await api(form.id ? '/mantenimiento/procedimientos/' + form.id : '/mantenimiento/procedimientos', { metodo: form.id ? 'PUT' : 'POST', cuerpo });
      aviso('Procedimiento guardado');
      setForm(null);
      await cargar();
    } catch (err) { setError(err.message); }
  }

  async function activar(p) {
    try { await api(`/mantenimiento/procedimientos/${p.id}/activo`, { metodo: 'PUT', cuerpo: { activo: !p.activo } }); await cargar(); }
    catch (err) { setError(err.message); }
  }

  return (
    <div className="tarjeta">
      <div className="cab-seccion"><h2>Procedimientos del TUPA</h2>{!form && <button className="btn peq" onClick={nuevo}>Nuevo procedimiento</button>}</div>
      {form && (
        <form className="formulario sub-form" onSubmit={guardar} noValidate>
          <h3>{form.id ? 'Editar procedimiento' : 'Nuevo procedimiento'}</h3>
          <label htmlFor="m-nombre">Nombre</label>
          <input id="m-nombre" value={form.nombre} onChange={cambiar('nombre')} />
          <div className="filas">
            <div><label htmlFor="m-cat">Categoría</label>
              <select id="m-cat" value={form.categoriaId} onChange={cambiar('categoriaId')}>{categorias.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}</select></div>
            <div><label htmlFor="m-ofi">Oficina responsable</label>
              <select id="m-ofi" value={form.oficinaId} onChange={cambiar('oficinaId')}>{oficinas.map((o) => <option key={o.id} value={o.id}>{o.nombre}</option>)}</select></div>
          </div>
          <div className="filas">
            <div><label htmlFor="m-costo">Costo (S/, 0 = exonerado)</label><input id="m-costo" type="number" min="0" step="0.01" value={form.costo} onChange={cambiar('costo')} /></div>
            <div><label htmlFor="m-plazo">Plazo (días hábiles)</label><input id="m-plazo" type="number" min="1" max="365" value={form.plazoDias} onChange={cambiar('plazoDias')} /></div>
          </div>
          <label htmlFor="m-req">Requisitos (uno por línea)</label>
          <textarea id="m-req" rows="5" value={form.requisitos} onChange={cambiar('requisitos')} placeholder={'Solicitud\nCopia de DNI\nVoucher de pago'} />
          <label className="check"><input type="checkbox" checked={form.activo} onChange={cambiar('activo')} /> Disponible para los usuarios</label>
          <Mensaje texto={error} />
          <div className="botones"><button type="button" className="btn-sec" onClick={() => setForm(null)}>Cancelar</button><button type="submit" className="btn">Guardar</button></div>
        </form>
      )}
      {!form && <Mensaje texto={error} />}
      <div className="tabla-caja">
        <table className="tabla">
          <thead><tr><th>Procedimiento</th><th>Oficina</th><th>Costo</th><th>Plazo</th><th>Estado</th><th></th></tr></thead>
          <tbody>
            {lista === null && <tr><td colSpan="6">Cargando…</td></tr>}
            {(lista || []).map((p) => (
              <tr key={p.id}>
                <td><b>{p.nombre}</b><div className="peq-txt">{p.categoria} · {p.requisitos.length} requisitos</div></td>
                <td>{p.oficina}</td><td>{Number(p.costo) === 0 ? 'Exonerado' : dinero(p.costo)}</td><td>{p.plazoDias} días</td>
                <td><span className={'etq ' + (p.activo ? 'Aprobado' : 'Registrado')}>{p.activo ? 'Activo' : 'Inactivo'}</span></td>
                <td style={{ whiteSpace: 'nowrap' }}>
                  <button className="btn-sec peq" onClick={() => editar(p)}>Editar</button>{' '}
                  <button className="btn-sec peq" onClick={() => activar(p)}>{p.activo ? 'Desactivar' : 'Activar'}</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

// ---------- Personal de oficina y administradores ----------
function Personal() {
  const aviso = useAviso();
  const { usuario } = useAuth();
  const [lista, setLista] = useState(null);
  const [oficinas, setOficinas] = useState([]);
  const [form, setForm] = useState(null);
  const [error, setError] = useState('');
  const cargar = useCallback(() => api('/mantenimiento/personal').then(setLista).catch((e) => setError(e.message)), []);
  useEffect(() => { cargar(); api('/oficinas').then(setOficinas).catch(() => {}); }, [cargar]);
  const cambiar = (campo) => (e) => setForm({ ...form, [campo]: e.target.value });

  async function crear(e) {
    e.preventDefault();
    setError('');
    try {
      await api('/mantenimiento/personal', { metodo: 'POST', cuerpo: { ...form, oficinaId: form.rol === 'OFICINA' ? Number(form.oficinaId) : null } });
      aviso('Cuenta creada');
      setForm(null);
      await cargar();
    } catch (err) { setError(err.message); }
  }

  async function activar(u) {
    setError('');
    try { await api(`/mantenimiento/personal/${u.id}/activo`, { metodo: 'PUT', cuerpo: { activo: !u.activo } }); await cargar(); }
    catch (err) { setError(err.message); }
  }

  return (
    <div className="tarjeta">
      <div className="cab-seccion"><h2>Personal de oficina y administradores</h2>
        {!form && <button className="btn peq" onClick={() => { setError(''); setForm({ codigo: '', nombres: '', correo: '', clave: '', rol: 'OFICINA', oficinaId: String(oficinas[0]?.id || '') }); }}>Nueva cuenta</button>}</div>
      {form && (
        <form className="formulario sub-form" onSubmit={crear} noValidate>
          <h3>Nueva cuenta de personal</h3>
          <div className="filas">
            <div><label htmlFor="p-codigo">Código o DNI</label><input id="p-codigo" value={form.codigo} onChange={cambiar('codigo')} inputMode="numeric" /></div>
            <div><label htmlFor="p-nombres">Nombres y apellidos</label><input id="p-nombres" maxLength={150} value={form.nombres} onChange={cambiar('nombres')} /></div>
          </div>
          <div className="filas">
            <div><label htmlFor="p-correo">Correo</label><input id="p-correo" maxLength={120} type="email" value={form.correo} onChange={cambiar('correo')} /></div>
            <div><label htmlFor="p-clave">Contraseña inicial (mínimo 8)</label><input id="p-clave" type="password" value={form.clave} onChange={cambiar('clave')} autoComplete="new-password" /></div>
          </div>
          <div className="filas">
            <div><label htmlFor="p-rol">Rol</label><select id="p-rol" value={form.rol} onChange={cambiar('rol')}><option value="OFICINA">Personal de oficina</option><option value="ADMIN">Administrador</option></select></div>
            {form.rol === 'OFICINA' && <div><label htmlFor="p-ofi">Oficina</label><select id="p-ofi" value={form.oficinaId} onChange={cambiar('oficinaId')}>{oficinas.map((o) => <option key={o.id} value={o.id}>{o.nombre}</option>)}</select></div>}
          </div>
          <Mensaje texto={error} />
          <div className="botones"><button type="button" className="btn-sec" onClick={() => setForm(null)}>Cancelar</button><button type="submit" className="btn">Crear cuenta</button></div>
        </form>
      )}
      {!form && <Mensaje texto={error} />}
      <div className="tabla-caja">
        <table className="tabla">
          <thead><tr><th>Nombre</th><th>Código</th><th>Rol</th><th>Oficina</th><th>Estado</th><th></th></tr></thead>
          <tbody>
            {lista === null && <tr><td colSpan="6">Cargando…</td></tr>}
            {(lista || []).map((u) => (
              <tr key={u.id}>
                <td>{u.nombres}<div className="peq-txt">{u.correo}</div></td><td>{u.codigo}</td><td>{u.rol === 'ADMIN' ? 'Administrador' : 'Oficina'}</td><td>{u.oficina || '—'}</td>
                <td><span className={'etq ' + (u.activo ? 'Aprobado' : 'Registrado')}>{u.activo ? 'Activo' : 'Inactivo'}</span></td>
                <td><button className="btn-sec peq" disabled={u.codigo === usuario.codigo} title={u.codigo === usuario.codigo ? 'No puedes desactivar tu propia cuenta' : undefined} onClick={() => activar(u)}>{u.activo ? 'Desactivar' : 'Activar'}</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
