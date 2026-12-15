import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth, useAviso } from '../auth.jsx';
import Mensaje from '../componentes/Mensaje.jsx';

const VACIO = { actual: '', nueva: '', repetida: '' };

// Datos de la cuenta que inició sesión y cambio de contraseña
export default function Perfil() {
  const { usuario } = useAuth();
  const aviso = useAviso();
  const [datos, setDatos] = useState(usuario);
  const [f, setF] = useState(VACIO);
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);
  useEffect(() => { api('/auth/yo').then(setDatos).catch(() => {}); }, []);
  const cambiar = (campo) => (e) => setF({ ...f, [campo]: e.target.value });

  async function guardar(e) {
    e.preventDefault();
    setError('');
    if (f.nueva.length < 8) return setError('La contraseña nueva debe tener al menos 8 caracteres.');
    if (f.nueva !== f.repetida) return setError('Las contraseñas nuevas no coinciden.');
    setEnviando(true);
    try {
      await api('/auth/clave', { metodo: 'PUT', cuerpo: { actual: f.actual, nueva: f.nueva } });
      setF(VACIO);
      aviso('Contraseña actualizada');
    } catch (err) { setError(err.message); } finally { setEnviando(false); }
  }

  const filas = [['Nombres y apellidos', datos.nombres], ['Código, DNI o RUC', datos.codigo], ['Correo', datos.correo], ['Teléfono', datos.telefono],
    ['Dirección', datos.direccion], ['Facultad', datos.facultad], ['Carrera', datos.carrera], ['Oficina', datos.oficina]].filter(([, v]) => v);

  return (
    <section>
      <h1>Mi perfil</h1>
      <p className="sub">Los datos de tu cuenta.</p>
      <div className="dos-col">
        <div className="tarjeta">
          <h2>Mis datos</h2>
          <dl className="resumen-lista">{filas.map(([k, v]) => <div key={k} style={{ display: 'contents' }}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
        </div>
        <form className="tarjeta" onSubmit={guardar} noValidate>
          <h2>Cambiar contraseña</h2>
          <label htmlFor="c-actual">Contraseña actual</label>
          <input id="c-actual" type="password" autoComplete="current-password" value={f.actual} onChange={cambiar('actual')} />
          <label htmlFor="c-nueva">Contraseña nueva (mínimo 8 caracteres)</label>
          <input id="c-nueva" type="password" autoComplete="new-password" value={f.nueva} onChange={cambiar('nueva')} />
          <label htmlFor="c-repetida">Repite la contraseña nueva</label>
          <input id="c-repetida" type="password" autoComplete="new-password" value={f.repetida} onChange={cambiar('repetida')} />
          <Mensaje texto={error} />
          <button className="btn grande" type="submit" disabled={enviando}>{enviando ? 'Guardando…' : 'Guardar contraseña'}</button>
        </form>
      </div>
    </section>
  );
}
