import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import Layout from './componentes/Layout.jsx';
import Login from './paginas/Login.jsx';
import Inicio from './paginas/Inicio.jsx';
import Consulta from './paginas/Consulta.jsx';
import NuevoTramite from './paginas/NuevoTramite.jsx';
import Seguimiento from './paginas/Seguimiento.jsx';
import Notificaciones from './paginas/Notificaciones.jsx';
import Ayuda from './paginas/Ayuda.jsx';
import MisTramites from './paginas/MisTramites.jsx';
import Perfil from './paginas/Perfil.jsx';
import Resumen from './paginas/Resumen.jsx';
import Bandeja from './paginas/Bandeja.jsx';
import Reportes from './paginas/Reportes.jsx';
import Mantenimiento from './paginas/Mantenimiento.jsx';

// Página inicial de cada rol
export const inicioDe = (rol) => (rol === 'USUARIO' ? '/' : rol === 'ADMIN' ? '/mantenimiento' : '/bandeja');

function Protegida({ roles, children }) {
  const { usuario } = useAuth();
  if (!usuario) return <Navigate to="/ingreso" replace />;
  if (roles && !roles.includes(usuario.rol)) return <Navigate to={inicioDe(usuario.rol)} replace />;
  return children;
}

export default function App() {
  const { usuario } = useAuth();
  return (
    <Routes>
      <Route path="/ingreso" element={usuario ? <Navigate to={inicioDe(usuario.rol)} replace /> : <Login />} />
      <Route element={<Protegida><Layout /></Protegida>}>
        <Route index element={<Protegida roles={['USUARIO']}><Inicio /></Protegida>} />
        <Route path="consulta" element={<Consulta />} />
        <Route path="nuevo" element={<Protegida roles={['USUARIO']}><NuevoTramite /></Protegida>} />
        <Route path="seguimiento" element={<Protegida roles={['USUARIO']}><Seguimiento /></Protegida>} />
        <Route path="mis-tramites" element={<Protegida roles={['USUARIO']}><MisTramites /></Protegida>} />
        <Route path="resumen" element={<Protegida roles={['USUARIO']}><Resumen /></Protegida>} />
        <Route path="ayuda" element={<Protegida roles={['USUARIO']}><Ayuda /></Protegida>} />
        <Route path="perfil" element={<Perfil />} />
        <Route path="notificaciones" element={<Protegida roles={['USUARIO']}><Notificaciones /></Protegida>} />
        <Route path="bandeja" element={<Protegida roles={['OFICINA', 'ADMIN']}><Bandeja /></Protegida>} />
        <Route path="reportes" element={<Protegida roles={['OFICINA', 'ADMIN']}><Reportes /></Protegida>} />
        <Route path="mantenimiento" element={<Protegida roles={['ADMIN']}><Mantenimiento /></Protegida>} />
      </Route>
      <Route path="*" element={<Navigate to={usuario ? inicioDe(usuario.rol) : '/ingreso'} replace />} />
    </Routes>
  );
}
