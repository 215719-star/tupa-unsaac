import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api, guardarToken } from './api.js';

const AuthContext = createContext(null);
const Aviso = createContext(() => {});

export const useAuth = () => useContext(AuthContext);
export const useAviso = () => useContext(Aviso);

export function Proveedores({ children }) {
  const [usuario, setUsuario] = useState(() => {
    try { return JSON.parse(sessionStorage.getItem('tupa_usuario')); } catch { return null; }
  });
  const [mensaje, setMensaje] = useState('');

  const entrar = useCallback((respuesta) => {
    guardarToken(respuesta.token);
    sessionStorage.setItem('tupa_usuario', JSON.stringify(respuesta.usuario));
    setUsuario(respuesta.usuario);
  }, []);

  const salir = useCallback(() => {
    guardarToken(null);
    sessionStorage.removeItem('tupa_usuario');
    setUsuario(null);
  }, []);

  const login = useCallback(async (codigo, clave) => entrar(await api('/auth/login', { metodo: 'POST', cuerpo: { codigo, clave } })), [entrar]);
  const registrar = useCallback(async (datos) => entrar(await api('/auth/registro', { metodo: 'POST', cuerpo: datos })), [entrar]);

  useEffect(() => {
    window.addEventListener('tupa-sesion-vencida', salir);
    return () => window.removeEventListener('tupa-sesion-vencida', salir);
  }, [salir]);

  useEffect(() => {
    if (!mensaje) return undefined;
    const t = setTimeout(() => setMensaje(''), 3500);
    return () => clearTimeout(t);
  }, [mensaje]);

  const valor = useMemo(() => ({ usuario, login, registrar, salir }), [usuario, login, registrar, salir]);
  return (
    <AuthContext.Provider value={valor}>
      <Aviso.Provider value={setMensaje}>
        {children}
        {mensaje && <div className="toast" role="status">{mensaje}</div>}
      </Aviso.Provider>
    </AuthContext.Provider>
  );
}
