import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Icono from './Icono.jsx';

// El menú de cada rol, agrupado por secciones
const MENUS = {
  USUARIO: [
    ['General', [['/', 'Inicio', 'casa'], ['/consulta', 'Consultar TUPA', 'buscar'], ['/ayuda', 'Ayuda', 'ayuda']]],
    ['Trámites', [['/nuevo', 'Nuevo trámite', 'nuevo'], ['/mis-tramites', 'Mis trámites', 'lista'], ['/seguimiento', 'Seguimiento', 'ruta'], ['/resumen', 'Mi resumen', 'grafico']]],
  ],
  OFICINA: [['Oficina', [['/bandeja', 'Bandeja de trámites', 'bandeja'], ['/reportes', 'Reportes', 'grafico'], ['/consulta', 'Consultar TUPA', 'buscar']]]],
  ADMIN: [['Administración', [['/mantenimiento', 'Mantenimiento', 'ajustes'], ['/bandeja', 'Bandeja de trámites', 'bandeja'],
    ['/reportes', 'Reportes', 'grafico'], ['/consulta', 'Consultar TUPA', 'buscar']]]],
};
const ROLES = { USUARIO: 'Solicitante', OFICINA: 'Personal de oficina', ADMIN: 'Administrador' };

export default function Layout() {
  const { usuario, salir } = useAuth();
  const nav = useNavigate();
  const ubicacion = useLocation();
  const [abierto, setAbierto] = useState(false);
  const [sinLeer, setSinLeer] = useState(0);
  const [cuenta, setCuenta] = useState(false);
  // El menú se adapta al ancho de la ventana: completo, solo iconos o escondido (celular)
  const [ancho, setAncho] = useState(() => window.innerWidth);
  const [corto, setCorto] = useState(() => { try { return localStorage.getItem('tupa_menu') === 'corto'; } catch { return false; } });
  const movil = ancho <= 600;
  const medio = !movil && ancho <= 1150;
  const encogido = !movil && (medio ? !abierto : corto);
  function alternarMenu() {
    if (movil || medio) return setAbierto(!abierto);
    setCorto(!corto);
    try { localStorage.setItem('tupa_menu', corto ? 'largo' : 'corto'); } catch { /* sin almacenamiento */ }
  }
  useEffect(() => {
    const medir = () => setAncho(window.innerWidth);
    window.addEventListener('resize', medir);
    return () => window.removeEventListener('resize', medir);
  }, []);
  useEffect(() => {
    if (!abierto) return undefined;
    const tecla = (e) => { if (e.key === 'Escape') setAbierto(false); };
    document.addEventListener('keydown', tecla);
    return () => document.removeEventListener('keydown', tecla);
  }, [abierto]);
  const menu = MENUS[usuario.rol];
  const titulo = (menu.flatMap(([, x]) => x).find(([ruta]) => ruta === ubicacion.pathname) || [null, ''])[1] || ({ '/notificaciones': 'Notificaciones', '/perfil': 'Mi perfil' }[ubicacion.pathname] || '');

  // El menú de la cuenta se cierra con Escape o al hacer clic fuera
  useEffect(() => {
    if (!cuenta) return undefined;
    const fuera = (e) => { if (e.type === 'keydown' ? e.key === 'Escape' : !e.target.closest('.cuenta')) setCuenta(false); };
    document.addEventListener('keydown', fuera);
    document.addEventListener('click', fuera);
    return () => { document.removeEventListener('keydown', fuera); document.removeEventListener('click', fuera); };
  }, [cuenta]);

  // RF-07: contador de notificaciones sin leer (se actualiza al cambiar de pantalla y cada 30 s)
  useEffect(() => {
    if (usuario.rol !== 'USUARIO') return undefined;
    let activo = true;
    const cargar = () => api('/notificaciones/no-leidas').then((r) => { if (activo) setSinLeer(r.cantidad); }).catch(() => {});
    cargar();
    const t = setInterval(cargar, 30000);
    window.addEventListener('tupa-notificaciones', cargar);
    return () => { activo = false; clearInterval(t); window.removeEventListener('tupa-notificaciones', cargar); };
  }, [usuario.rol, ubicacion.pathname]);

  useEffect(() => { setAbierto(false); setCuenta(false); window.scrollTo(0, 0); }, [ubicacion.pathname]);

  const nombre = usuario.nombres.split(' ').slice(0, 2).join(' ');
  const inicial = usuario.nombres.charAt(0).toUpperCase();
  const detalle = usuario.oficina || usuario.carrera || ROLES[usuario.rol];
  return (
    <div>
      <header className="cabecera">
        <button className="icono-btn boton-menu" aria-label={movil ? 'Abrir menú' : encogido ? 'Ampliar menú' : 'Encoger menú'}
          aria-expanded={movil ? abierto : !encogido} onClick={alternarMenu}>☰</button>
        <div className="marca"><img className="marca-oficial" src="/unsaac-logo-blanco.png" alt="Universidad Nacional de San Antonio Abad del Cusco" /><img className="marca-img" src="/logo.png" alt="Escudo UNSAAC" />
          <span className="marca-sistema"><b>TUPA</b><small>Trámite documentario</small></span></div>
        <div className="cab-der">
          {usuario.rol === 'USUARIO' && (
            <button className="icono-btn campana" aria-label={'Notificaciones' + (sinLeer ? ` (${sinLeer} sin leer)` : '')} onClick={() => nav('/notificaciones')}>
              <Icono n="campana" s={22} />{sinLeer > 0 && <span className="punto">{sinLeer}</span>}
            </button>
          )}
          <div className="cuenta">
            <button className="cuenta-btn" aria-haspopup="true" aria-expanded={cuenta} aria-label="Mi cuenta" onClick={() => setCuenta(!cuenta)}>
              <span className="avatar">{inicial}</span>
              <span className="cuenta-txt"><b>{nombre}</b><small>{ROLES[usuario.rol]}</small></span>
              <Icono n="abajo" s={16} />
            </button>
            {cuenta && (
              <div className="cuenta-menu">
                <div className="cuenta-datos"><b>{usuario.nombres}</b><small>{usuario.codigo} · {detalle}</small></div>
                <NavLink to="/perfil"><Icono n="persona" s={18} />Mi perfil y contraseña</NavLink>
                <button type="button" onClick={salir}><Icono n="salir" s={18} />Cerrar sesión</button>
              </div>
            )}
          </div>
        </div>
      </header>
      <div className="cuerpo">
        {abierto && (movil || medio) && <div className="fondo-menu" onClick={() => setAbierto(false)} />}
        <aside className={'lateral' + (movil && abierto ? ' abierto' : '') + (encogido ? ' encogido' : '') + (medio && abierto ? ' flotante' : '')}>
          <div className="lateral-int">
            <nav aria-label="Menú principal">
              {menu.map(([seccion, enlaces]) => (
                <div key={seccion} className="grupo">
                  <span className="grupo-t">{seccion}</span>
                  {enlaces.map(([ruta, texto, icono]) => (
                    <NavLink key={ruta} to={ruta} end title={texto} onClick={() => setAbierto(false)} className={({ isActive }) => (isActive ? 'activo' : '')} style={{ display: 'flex' }}>
                      <Icono n={icono} /><span>{texto}</span>
                    </NavLink>
                  ))}
                </div>
              ))}
            </nav>
          </div>
        </aside>
        <div className="contenido">
          <main>
            <div className="migas">TUPA UNSAAC  ›  {titulo}</div>
            <Outlet />
          </main>
        </div>
      </div>
    </div>
  );
}
