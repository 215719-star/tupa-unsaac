import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Mensaje from '../componentes/Mensaje.jsx';

const VACIO = { tipoDocumento: 'CODIGO', codigo: '', nombres: '', correo: '', telefono: '', facultadId: '', carreraId: '', clave: '', clave2: '' };

// Logo oficial de la universidad y nombre del sistema
function Marca() {
  return (
    <div className="login-marca">
      <img className="login-logo" src="/unsaac-logo.png" alt="Universidad Nacional de San Antonio Abad del Cusco" />
      <div className="login-titulo">TUPA UNSAAC</div>
    </div>
  );
}

export default function Login() {
  const { login, registrar } = useAuth();
  const [modo, setModo] = useState('ingresar');
  const [codigo, setCodigo] = useState('');
  const [clave, setClave] = useState('');
  const [f, setF] = useState(VACIO);
  const [facultades, setFacultades] = useState([]);
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    if (modo === 'registro' && facultades.length === 0) api('/facultades').then(setFacultades).catch(() => {});
  }, [modo, facultades.length]);

  const cambiar = (campo) => (e) => setF({ ...f, [campo]: e.target.value, ...(campo === 'facultadId' ? { carreraId: '' } : {}) });
  const carreras = (facultades.find((x) => String(x.id) === String(f.facultadId)) || { carreras: [] }).carreras;

  async function ingresar(e) {
    e.preventDefault();
    setError('');
    setEnviando(true);
    try { await login(codigo.trim(), clave); } catch (err) { setError(err.message); } finally { setEnviando(false); }
  }

  async function crearCuenta(e) {
    e.preventDefault();
    setError('');
    if (f.clave !== f.clave2) return setError('Las contraseñas no coinciden.');
    setEnviando(true);
    try {
      await registrar({
        codigo: f.codigo.trim(), tipoDocumento: f.tipoDocumento, nombres: f.nombres.trim(), correo: f.correo.trim(),
        telefono: f.telefono.trim(), clave: f.clave,
        facultadId: f.facultadId ? Number(f.facultadId) : null, carreraId: f.carreraId ? Number(f.carreraId) : null,
      });
    } catch (err) { setError(err.message); } finally { setEnviando(false); }
  }

  return (
    <section className="login">
      <div className="login-centro">
        {modo === 'ingresar' ? (
          <form className="login-caja" onSubmit={ingresar}>
            <Marca />
            <h2>Iniciar sesión</h2>
            <p className="login-ayuda">Gestiona tus trámites del TUPA en un solo lugar.</p>
            <label htmlFor="login-codigo">Código de alumno, DNI o RUC</label>
            <input id="login-codigo" value={codigo} onChange={(e) => setCodigo(e.target.value)} placeholder="Ej. 215719" autoComplete="username" inputMode="numeric" required />
            <label htmlFor="login-clave">Contraseña</label>
            <input id="login-clave" type="password" value={clave} onChange={(e) => setClave(e.target.value)} placeholder="Contraseña" autoComplete="current-password" required />
            <Mensaje texto={error} />
            <button type="submit" className="btn grande" disabled={enviando}>{enviando ? 'Ingresando…' : 'Ingresar'}</button>
            <p className="nota" style={{ marginTop: '1rem', textAlign: 'center' }}>
              ¿No tienes cuenta? <button type="button" className="enlace" onClick={() => { setError(''); setModo('registro'); }}>Crear cuenta</button>
            </p>
          </form>
        ) : (
          <form className="login-caja ancha" onSubmit={crearCuenta}>
            <Marca />
            <h2>Crear cuenta</h2>
            <p className="login-ayuda">Regístrate para solicitar y seguir tus trámites.</p>
            <div className="filas">
              <div><label htmlFor="r-tipo">Tipo de documento</label>
                <select id="r-tipo" value={f.tipoDocumento} onChange={cambiar('tipoDocumento')}>
                  <option value="CODIGO">Código de estudiante</option><option value="DNI">DNI</option><option value="RUC">RUC</option><option value="EXTRANJERO">Extranjero</option>
                </select></div>
              <div><label htmlFor="r-codigo">Número (6 a 11 dígitos)</label>
                <input id="r-codigo" value={f.codigo} onChange={cambiar('codigo')} inputMode="numeric" required /></div>
            </div>
            <label htmlFor="r-nombres">Nombres y apellidos</label>
            <input id="r-nombres" maxLength={150} value={f.nombres} onChange={cambiar('nombres')} required />
            <div className="filas">
              <div><label htmlFor="r-correo">Correo electrónico</label><input id="r-correo" maxLength={120} type="email" value={f.correo} onChange={cambiar('correo')} required /></div>
              <div><label htmlFor="r-tel">Teléfono móvil</label><input id="r-tel" value={f.telefono} onChange={cambiar('telefono')} inputMode="tel" placeholder="9 dígitos" /></div>
            </div>
            <div className="filas">
              <div><label htmlFor="r-fac">Facultad</label>
                <select id="r-fac" value={f.facultadId} onChange={cambiar('facultadId')}><option value="">Selecciona…</option>
                  {facultades.map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}</select></div>
              <div><label htmlFor="r-car">Carrera profesional</label>
                <select id="r-car" value={f.carreraId} onChange={cambiar('carreraId')} disabled={!f.facultadId}><option value="">Selecciona…</option>
                  {carreras.map((x) => <option key={x.id} value={x.id}>{x.nombre}</option>)}</select></div>
            </div>
            <div className="filas">
              <div><label htmlFor="r-clave">Contraseña (mínimo 8 caracteres)</label><input id="r-clave" type="password" value={f.clave} onChange={cambiar('clave')} autoComplete="new-password" required /></div>
              <div><label htmlFor="r-clave2">Repite la contraseña</label><input id="r-clave2" type="password" value={f.clave2} onChange={cambiar('clave2')} autoComplete="new-password" required /></div>
            </div>
            <Mensaje texto={error} />
            <button type="submit" className="btn grande" disabled={enviando}>{enviando ? 'Creando cuenta…' : 'Crear cuenta'}</button>
            <p className="nota" style={{ marginTop: '1rem', textAlign: 'center' }}>
              ¿Ya tienes cuenta? <button type="button" className="enlace" onClick={() => { setError(''); setModo('ingresar'); }}>Iniciar sesión</button>
            </p>
          </form>
        )}
      </div>
    </section>
  );
}
